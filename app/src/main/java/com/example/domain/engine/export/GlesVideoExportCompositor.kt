package com.example.domain.engine.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.Surface
import com.example.domain.engine.ColorGradingEngine
import com.example.domain.engine.MediaProbeHelper
import com.example.domain.model.LumetriColorGrade
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs

/**
 * Zero-copy hardware-accelerated OpenGL ES 2.0 export compositor.
 *
 * Decodes source video clips via MediaCodec straight into an external OES GPU texture,
 * applies crop/transform/Lumetri color grading/chroma-key/vignette on the GPU without per-frame
 * CPU YUV->RGB pixel loops or per-frame Bitmap allocations, blends an optional single reusable
 * Canvas overlay Bitmap for text/charts/maps/borders/VFX, and submits directly to the
 * MediaCodec encoder Surface via EGLExt.eglPresentationTimeANDROID.
 */
class GlesVideoExportCompositor(
    private val context: Context,
    private val outWidth: Int,
    private val outHeight: Int
) {
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var oesProgram = 0
    private var rgbaProgram = 0

    // OES program locations
    private var oesPosLoc = -1
    private var oesTexLoc = -1
    private var oesMvpLoc = -1
    private var oesStLoc = -1
    private var oesColorMatLoc = -1
    private var oesColorOffLoc = -1
    private var oesAlphaLoc = -1
    private var oesChromaEnabledLoc = -1
    private var oesChromaStrengthLoc = -1
    private var oesVignetteLoc = -1
    private var oesGlowLoc = -1
    private var oesResolutionLoc = -1

    // RGBA 2D overlay program locations
    private var rgbaPosLoc = -1
    private var rgbaTexLoc = -1
    private var rgbaTexSamplerLoc = -1

    private var overlayTexId = 0
    private var overlayTexInitialized = false

    private val vertexBuf: FloatBuffer
    private val texCoordOesBuf: FloatBuffer
    private val texCoordOverlayBuf: FloatBuffer
    private val mvpMatrix = FloatArray(16)
    private val orthoProj = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val colorMat4 = FloatArray(16)
    private val colorOff4 = FloatArray(4)

    private val videoDecoders = LinkedHashMap<String, GlesOesVideoDecoder>(4, 0.75f, true)
    private val failedUris = mutableSetOf<String>()

    var isReady: Boolean = false
        private set

    init {
        val quadCoords = floatArrayOf(
            -1f, -1f, 0f,
            1f, -1f, 0f,
            -1f, 1f, 0f,
            1f, 1f, 0f
        )
        vertexBuf = ByteBuffer.allocateDirect(quadCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(quadCoords); position(0) }

        // Matches TOP-LEFT = (-1, -1) under orthoM(0, W, H, 0) where y=-1 maps near top=0:
        // SurfaceTexture uses standard OpenGL bottom-left (0,0) and stMatrix flips Y natively.
        val oesCoords = floatArrayOf(
            0f, 1f,
            1f, 1f,
            0f, 0f,
            1f, 0f
        )
        texCoordOesBuf = ByteBuffer.allocateDirect(oesCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(oesCoords); position(0) }

        // Overlay fullscreen quad (-1..1 in standard GL NDC: y=+1 is top -> row 0 of Bitmap -> v=0)
        val overlayCoords = floatArrayOf(
            0f, 1f,
            1f, 1f,
            0f, 0f,
            1f, 0f
        )
        texCoordOverlayBuf = ByteBuffer.allocateDirect(overlayCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(overlayCoords); position(0) }
    }

    fun initialize(encoderInputSurface: Surface): Boolean {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return false
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return false

            val configAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL_RECORDABLE_ANDROID, 1,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) {
                EGL14.eglTerminate(display)
                return false
            }
            val config = configs[0] ?: return false

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val contextEgl = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (contextEgl == null || contextEgl == EGL14.EGL_NO_CONTEXT) {
                EGL14.eglTerminate(display)
                return false
            }

            val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
            val surfaceEgl = EGL14.eglCreateWindowSurface(display, config, encoderInputSurface, surfaceAttribs, 0)
            if (surfaceEgl == null || surfaceEgl == EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroyContext(display, contextEgl)
                EGL14.eglTerminate(display)
                return false
            }

            if (!EGL14.eglMakeCurrent(display, surfaceEgl, surfaceEgl, contextEgl)) {
                EGL14.eglDestroySurface(display, surfaceEgl)
                EGL14.eglDestroyContext(display, contextEgl)
                EGL14.eglTerminate(display)
                return false
            }

            eglDisplay = display
            eglContext = contextEgl
            eglSurface = surfaceEgl

            if (!compileShaders()) {
                release()
                return false
            }

            val texIds = IntArray(1)
            GLES20.glGenTextures(1, texIds, 0)
            overlayTexId = texIds[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            Matrix.orthoM(orthoProj, 0, 0f, outWidth.toFloat(), outHeight.toFloat(), 0f, -1f, 1f)
            GLES20.glViewport(0, 0, outWidth, outHeight)
            isReady = true
            true
        } catch (_: Throwable) {
            release()
            false
        }
    }

    fun renderFrame(
        clipKey: String,
        uriString: String,
        sourceTimeMs: Long,
        posXNorm: Float,
        posYNorm: Float,
        scale: Float,
        rotationDeg: Float,
        alpha: Float,
        anchorX: Float,
        anchorY: Float,
        mergedGrade: LumetriColorGrade,
        vignetteStrength: Float,
        glowStrength: Float = 0f,
        overlayBitmap: Bitmap?,
        ptsNs: Long
    ): Boolean {
        if (!isReady || uriString in failedUris) return false

        val decoder = obtainDecoder(clipKey, uriString) ?: run {
            failedUris.add(clipKey)
            return false
        }

        if (!decoder.decodeToSurfaceTexture(sourceTimeMs)) {
            return false
        }

        makeCurrent()
        GLES20.glViewport(0, 0, outWidth, outHeight)
        GLES20.glClearColor(0.0392f, 0.0471f, 0.0706f, 1.0f) // #0A0C12
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // 1. Draw GPU-decoded OES video quad with center-crop, transform, Lumetri color grading & chroma-key
        val dispW = decoder.displayWidth.coerceAtLeast(1)
        val dispH = decoder.displayHeight.coerceAtLeast(1)
        val srcAspect = dispW.toFloat() / dispH.toFloat()
        val dstAspect = outWidth.toFloat() / outHeight.toFloat()
        val fillScaleX = if (srcAspect > dstAspect) srcAspect / dstAspect else 1f
        val fillScaleY = if (srcAspect < dstAspect) dstAspect / srcAspect else 1f

        val hw = (outWidth * 0.5f) * fillScaleX
        val hh = (outHeight * 0.5f) * fillScaleY
        val pivotX = (anchorX - 0.5f) * outWidth
        val pivotY = (anchorY - 0.5f) * outHeight
        val cx = outWidth * 0.5f + posXNorm * outWidth
        val cy = outHeight * 0.5f + posYNorm * outHeight

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx + pivotX, cy + pivotY, 0f)
        if (abs(rotationDeg) > 0.02f) {
            Matrix.rotateM(modelMatrix, 0, rotationDeg, 0f, 0f, 1f)
        }
        Matrix.scaleM(modelMatrix, 0, scale, scale, 1f)
        Matrix.translateM(modelMatrix, 0, -pivotX, -pivotY, 0f)
        Matrix.scaleM(modelMatrix, 0, hw, hh, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, orthoProj, 0, modelMatrix, 0)

        loadAndroidColorMatrix(ColorGradingEngine.buildAndroidColorMatrix(mergedGrade))

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        GLES20.glUseProgram(oesProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, decoder.oesTexId)

        GLES20.glUniformMatrix4fv(oesMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(oesStLoc, 1, false, decoder.stMatrix, 0)
        GLES20.glUniformMatrix4fv(oesColorMatLoc, 1, false, colorMat4, 0)
        GLES20.glUniform4fv(oesColorOffLoc, 1, colorOff4, 0)
        GLES20.glUniform1f(oesAlphaLoc, alpha.coerceIn(0f, 1f))
        GLES20.glUniform1f(oesChromaEnabledLoc, if (mergedGrade.chromaKeyEnabled) 1f else 0f)
        GLES20.glUniform1f(oesChromaStrengthLoc, mergedGrade.chromaKeyStrength)
        GLES20.glUniform1f(oesVignetteLoc, vignetteStrength.coerceIn(0f, 1f))
        GLES20.glUniform1f(oesGlowLoc, glowStrength.coerceIn(0f, 1f))
        GLES20.glUniform2f(oesResolutionLoc, outWidth.toFloat(), outHeight.toFloat())

        vertexBuf.position(0)
        GLES20.glEnableVertexAttribArray(oesPosLoc)
        GLES20.glVertexAttribPointer(oesPosLoc, 3, GLES20.GL_FLOAT, false, 0, vertexBuf)

        texCoordOesBuf.position(0)
        GLES20.glEnableVertexAttribArray(oesTexLoc)
        GLES20.glVertexAttribPointer(oesTexLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordOesBuf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(oesPosLoc)
        GLES20.glDisableVertexAttribArray(oesTexLoc)

        // 2. Blend pre-rendered transparent overlay bitmap (Text, Charts, Maps, VFX, Images, Borders) if present
        if (overlayBitmap != null && !overlayBitmap.isRecycled) {
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA) // Android Bitmaps are premultiplied
            GLES20.glUseProgram(rgbaProgram)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            if (!overlayTexInitialized) {
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, overlayBitmap, 0)
                overlayTexInitialized = true
            } else {
                GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, overlayBitmap)
            }
            GLES20.glUniform1i(rgbaTexSamplerLoc, 0)

            vertexBuf.position(0)
            GLES20.glEnableVertexAttribArray(rgbaPosLoc)
            GLES20.glVertexAttribPointer(rgbaPosLoc, 3, GLES20.GL_FLOAT, false, 0, vertexBuf)

            texCoordOverlayBuf.position(0)
            GLES20.glEnableVertexAttribArray(rgbaTexLoc)
            GLES20.glVertexAttribPointer(rgbaTexLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordOverlayBuf)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(rgbaPosLoc)
            GLES20.glDisableVertexAttribArray(rgbaTexLoc)
        }

        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsNs)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        return true
    }

    /**
     * Renders a frame when no active GPU video clip covers the playhead (e.g. image/title/map intro
     * or gap between video segments), keeping EGLSurface ownership intact for the entire export.
     */
    fun renderOverlayOnlyFrame(
        overlayBitmap: Bitmap?,
        ptsNs: Long
    ): Boolean {
        if (!isReady) return false
        makeCurrent()
        GLES20.glViewport(0, 0, outWidth, outHeight)
        GLES20.glClearColor(0.0392f, 0.0471f, 0.0706f, 1.0f) // #0A0C12
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        if (overlayBitmap != null && !overlayBitmap.isRecycled) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUseProgram(rgbaProgram)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            if (!overlayTexInitialized) {
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, overlayBitmap, 0)
                overlayTexInitialized = true
            } else {
                GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, overlayBitmap)
            }
            GLES20.glUniform1i(rgbaTexSamplerLoc, 0)

            vertexBuf.position(0)
            GLES20.glEnableVertexAttribArray(rgbaPosLoc)
            GLES20.glVertexAttribPointer(rgbaPosLoc, 3, GLES20.GL_FLOAT, false, 0, vertexBuf)

            texCoordOverlayBuf.position(0)
            GLES20.glEnableVertexAttribArray(rgbaTexLoc)
            GLES20.glVertexAttribPointer(rgbaTexLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordOverlayBuf)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(rgbaPosLoc)
            GLES20.glDisableVertexAttribArray(rgbaTexLoc)
        }

        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsNs)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        return true
    }

    private fun obtainDecoder(clipKey: String, uriString: String): GlesOesVideoDecoder? {
        videoDecoders[clipKey]?.let { existing ->
            if (existing.uriString == uriString) return existing
            existing.release()
            videoDecoders.remove(clipKey)
        }
        if (videoDecoders.size >= 2) {
            val eldest = videoDecoders.entries.firstOrNull()
            if (eldest != null) {
                eldest.value.release()
                videoDecoders.remove(eldest.key)
            }
        }
        makeCurrent()
        val dec = GlesOesVideoDecoder(context, uriString)
        return if (dec.open()) {
            videoDecoders[clipKey] = dec
            dec
        } else {
            dec.release()
            null
        }
    }

    private fun makeCurrent() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && EGL14.eglGetCurrentContext() != eglContext) {
            EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }
    }

    private fun loadAndroidColorMatrix(cm: ColorMatrix) {
        val a = cm.array
        // Column-major 4x4 for GLSL mat4 * vec4
        colorMat4[0] = a[0]; colorMat4[1] = a[5]; colorMat4[2] = a[10]; colorMat4[3] = a[15]
        colorMat4[4] = a[1]; colorMat4[5] = a[6]; colorMat4[6] = a[11]; colorMat4[7] = a[16]
        colorMat4[8] = a[2]; colorMat4[9] = a[7]; colorMat4[10] = a[12]; colorMat4[11] = a[17]
        colorMat4[12] = a[3]; colorMat4[13] = a[8]; colorMat4[14] = a[13]; colorMat4[15] = a[18]

        colorOff4[0] = a[4] / 255f
        colorOff4[1] = a[9] / 255f
        colorOff4[2] = a[14] / 255f
        colorOff4[3] = a[19] / 255f
    }

    private fun compileShaders(): Boolean {
        oesProgram = buildProgram(OES_VERTEX_SHADER, OES_FRAGMENT_SHADER)
        if (oesProgram == 0) return false
        oesPosLoc = GLES20.glGetAttribLocation(oesProgram, "aPosition")
        oesTexLoc = GLES20.glGetAttribLocation(oesProgram, "aTexCoord")
        oesMvpLoc = GLES20.glGetUniformLocation(oesProgram, "uMvpMatrix")
        oesStLoc = GLES20.glGetUniformLocation(oesProgram, "uStMatrix")
        oesColorMatLoc = GLES20.glGetUniformLocation(oesProgram, "uColorMatrix")
        oesColorOffLoc = GLES20.glGetUniformLocation(oesProgram, "uColorOffset")
        oesAlphaLoc = GLES20.glGetUniformLocation(oesProgram, "uAlpha")
        oesChromaEnabledLoc = GLES20.glGetUniformLocation(oesProgram, "uChromaEnabled")
        oesChromaStrengthLoc = GLES20.glGetUniformLocation(oesProgram, "uChromaStrength")
        oesVignetteLoc = GLES20.glGetUniformLocation(oesProgram, "uVignette")
        oesGlowLoc = GLES20.glGetUniformLocation(oesProgram, "uGlow")
        oesResolutionLoc = GLES20.glGetUniformLocation(oesProgram, "uResolution")

        rgbaProgram = buildProgram(RGBA_VERTEX_SHADER, RGBA_FRAGMENT_SHADER)
        if (rgbaProgram == 0) return false
        rgbaPosLoc = GLES20.glGetAttribLocation(rgbaProgram, "aPosition")
        rgbaTexLoc = GLES20.glGetAttribLocation(rgbaProgram, "aTexCoord")
        rgbaTexSamplerLoc = GLES20.glGetUniformLocation(rgbaProgram, "uTexture")
        return true
    }

    private fun buildProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        if (vs == 0) return 0
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        if (fs == 0) {
            GLES20.glDeleteShader(vs)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != GLES20.GL_TRUE) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun release() {
        isReady = false
        videoDecoders.values.forEach { runCatching { it.release() } }
        videoDecoders.clear()

        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            runCatching {
                makeCurrent()
                if (overlayTexId != 0) {
                    GLES20.glDeleteTextures(1, intArrayOf(overlayTexId), 0)
                    overlayTexId = 0
                }
                if (oesProgram != 0) {
                    GLES20.glDeleteProgram(oesProgram)
                    oesProgram = 0
                }
                if (rgbaProgram != 0) {
                    GLES20.glDeleteProgram(rgbaProgram)
                    rgbaProgram = 0
                }
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            }
            if (eglSurface != EGL14.EGL_NO_SURFACE) {
                runCatching { EGL14.eglDestroySurface(eglDisplay, eglSurface) }
                eglSurface = EGL14.EGL_NO_SURFACE
            }
            if (eglContext != EGL14.EGL_NO_CONTEXT) {
                runCatching { EGL14.eglDestroyContext(eglDisplay, eglContext) }
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            runCatching { EGL14.eglTerminate(eglDisplay) }
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }

    companion object {
        private const val EGL_RECORDABLE_ANDROID = 0x3142

        private const val OES_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uStMatrix;
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
                vTexCoord = (uStMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
            }
        """

        private const val OES_FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTexCoord;
            uniform samplerExternalOES sTexture;
            uniform mat4 uColorMatrix;
            uniform vec4 uColorOffset;
            uniform float uAlpha;
            uniform float uChromaEnabled;
            uniform float uChromaStrength;
            uniform float uVignette;
            uniform float uGlow;
            uniform vec2 uResolution;

            void main() {
                vec4 col = texture2D(sTexture, vTexCoord);
                vec4 graded = clamp(uColorMatrix * col + uColorOffset, 0.0, 1.0);
                float outAlpha = graded.a * uAlpha;
                if (uChromaEnabled > 0.5) {
                    float maxRb = max(graded.r, graded.b);
                    float greenDom = graded.g - maxRb;
                    float lowT = clamp(0.42 - uChromaStrength * 0.34, 0.03, 0.38);
                    float kAlpha = 1.0 - smoothstep(lowT, lowT + 0.14, greenDom);
                    if (kAlpha < 1.0) {
                        graded.g = min(graded.g, maxRb + 0.047);
                    }
                    outAlpha *= kAlpha;
                }
                vec2 normUv = (gl_FragCoord.xy / max(uResolution, vec2(1.0))) - vec2(0.5);
                if (uGlow > 0.02) {
                    float glowDist = length(normUv) * 1.45;
                    float glowAmt = clamp(1.0 - glowDist, 0.0, 1.0) * (uGlow * 0.22);
                    graded.rgb = 1.0 - (1.0 - graded.rgb) * (1.0 - vec3(glowAmt));
                }
                if (uVignette > 0.02) {
                    float aspect = uResolution.x / max(uResolution.y, 1.0);
                    vec2 d = vec2(normUv.x * max(aspect, 1.0), normUv.y * max(1.0 / max(aspect, 0.1), 1.0));
                    float dist = length(d) / 0.72;
                    float vigAlpha = smoothstep(0.45, 1.0, dist) * (uVignette * 0.745);
                    graded.rgb *= (1.0 - clamp(vigAlpha, 0.0, 0.86));
                }
                gl_FragColor = vec4(graded.rgb, clamp(outAlpha, 0.0, 1.0));
            }
        """

        private const val RGBA_VERTEX_SHADER = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = aPosition;
                vTexCoord = aTexCoord;
            }
        """

        private const val RGBA_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoord;
            uniform sampler2D uTexture;
            void main() {
                gl_FragColor = texture2D(uTexture, vTexCoord);
            }
        """
    }
}

/**
 * Hardware MediaCodec decoder writing straight to an external GL_TEXTURE_EXTERNAL_OES SurfaceTexture.
 * Uses zero CPU YUV conversion and zero per-frame Bitmaps.
 */
private class GlesOesVideoDecoder(
    private val context: Context,
    val uriString: String
) {
    var oesTexId: Int = 0
        private set
    var displayWidth: Int = 1280
        private set
    var displayHeight: Int = 720
        private set
    val stMatrix = FloatArray(16)

    private var surfaceTexture: SurfaceTexture? = null
    private var decoderSurface: Surface? = null
    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private val bufferInfo = MediaCodec.BufferInfo()
    private val frameSyncObj = Object()
    @Volatile
    private var frameAvailable = false

    private var srcDurationMs = 0L
    private var sawInputEos = false
    private var sawOutputEos = false
    private var lastDecodedPtsUs = -1_000_000L

    fun open(): Boolean {
        return try {
            val ext = MediaExtractor()
            if (!MediaProbeHelper.setExtractorDataSource(context, ext, uriString)) {
                ext.release()
                return false
            }
            var chosenIdx = -1
            var chosenFmt: MediaFormat? = null
            for (i in 0 until ext.trackCount) {
                val fmt = ext.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    chosenIdx = i
                    chosenFmt = fmt
                    break
                }
            }
            if (chosenIdx < 0 || chosenFmt == null) {
                ext.release()
                return false
            }
            ext.selectTrack(chosenIdx)
            srcDurationMs = if (chosenFmt.containsKey(MediaFormat.KEY_DURATION)) {
                (chosenFmt.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(0L)
            } else 0L
            val rot = if (chosenFmt.containsKey(MediaFormat.KEY_ROTATION)) chosenFmt.getInteger(MediaFormat.KEY_ROTATION) else 0
            val rawW = chosenFmt.getInteger(MediaFormat.KEY_WIDTH).coerceAtLeast(16)
            val rawH = chosenFmt.getInteger(MediaFormat.KEY_HEIGHT).coerceAtLeast(16)
            if (rot % 180 != 0) {
                displayWidth = rawH
                displayHeight = rawW
            } else {
                displayWidth = rawW
                displayHeight = rawH
            }

            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            oesTexId = tex[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            val st = SurfaceTexture(oesTexId)
            st.setOnFrameAvailableListener {
                synchronized(frameSyncObj) {
                    frameAvailable = true
                    frameSyncObj.notifyAll()
                }
            }
            val surf = Surface(st)
            val mime = chosenFmt.getString(MediaFormat.KEY_MIME) ?: run {
                surf.release(); st.release(); ext.release(); return false
            }
            val dec = MediaCodec.createDecoderByType(mime)
            dec.configure(chosenFmt, surf, null, 0)
            dec.start()

            surfaceTexture = st
            decoderSurface = surf
            extractor = ext
            codec = dec
            true
        } catch (_: Throwable) {
            release()
            false
        }
    }

    fun decodeToSurfaceTexture(targetMs: Long): Boolean {
        val ext = extractor ?: return false
        val dec = codec ?: return false
        val st = surfaceTexture ?: return false

        val clampedMs = if (srcDurationMs > 0L) targetMs.coerceIn(0L, (srcDurationMs - 1L).coerceAtLeast(0L)) else targetMs.coerceAtLeast(0L)
        val targetUs = clampedMs * 1000L

        if (lastDecodedPtsUs >= 0L && abs(targetUs - lastDecodedPtsUs) <= 18_000L) {
            // Re-use already latched OES texture frame on GPU with zero decode cost!
            return true
        }

        if (lastDecodedPtsUs < 0L || targetUs < lastDecodedPtsUs - 50_000L || targetUs - lastDecodedPtsUs > 2_200_000L) {
            runCatching {
                ext.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                dec.flush()
                sawInputEos = false
                sawOutputEos = false
                lastDecodedPtsUs = -1L
            }.onFailure { return false }
        }

        var gotNewFrame = false
        var iterations = 0
        while (iterations++ < 240) {
            if (!sawInputEos) {
                val inIdx = dec.dequeueInputBuffer(4_000L)
                if (inIdx >= 0) {
                    val inBuf = dec.getInputBuffer(inIdx)
                    if (inBuf != null) {
                        val size = ext.readSampleData(inBuf, 0)
                        if (size < 0) {
                            dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            dec.queueInputBuffer(inIdx, 0, size, ext.sampleTime, 0)
                            ext.advance()
                        }
                    }
                }
            }

            val outIdx = dec.dequeueOutputBuffer(bufferInfo, 5_000L)
            if (outIdx >= 0) {
                val ptsUs = bufferInfo.presentationTimeUs
                val isEos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                val doRender = (bufferInfo.size > 0) && (ptsUs >= targetUs - 20_000L || isEos)
                if (doRender) {
                    synchronized(frameSyncObj) { frameAvailable = false }
                }
                dec.releaseOutputBuffer(outIdx, doRender)
                if (doRender) {
                    if (awaitAndLatchFrame(st)) {
                        lastDecodedPtsUs = ptsUs
                        gotNewFrame = true
                    }
                    if (ptsUs >= targetUs - 16_000L || isEos) break
                }
                if (isEos) {
                    sawOutputEos = true
                    break
                }
            } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && sawOutputEos) {
                break
            }
        }
        return gotNewFrame || lastDecodedPtsUs >= 0L
    }

    private fun awaitAndLatchFrame(st: SurfaceTexture): Boolean {
        synchronized(frameSyncObj) {
            val deadline = System.currentTimeMillis() + 180L
            while (!frameAvailable) {
                val rem = deadline - System.currentTimeMillis()
                if (rem <= 0L) break
                try {
                    frameSyncObj.wait(rem)
                } catch (_: InterruptedException) {
                    return false
                }
            }
            if (!frameAvailable) return false
            frameAvailable = false
        }
        st.updateTexImage()
        st.getTransformMatrix(stMatrix)
        return true
    }

    fun release() {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        codec = null
        runCatching { extractor?.release() }
        extractor = null
        runCatching { decoderSurface?.release() }
        decoderSurface = null
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
        if (oesTexId != 0) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(oesTexId), 0) }
            oesTexId = 0
        }
    }
}
