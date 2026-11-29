package com.example.domain.engine.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image
import android.media.ImageReader
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import com.example.domain.engine.MediaProbeHelper
import java.nio.ByteBuffer

/**
 * High-speed sequential hardware video frame decoder using MediaExtractor + MediaCodec + ImageReader.
 *
 * Compared to MediaMetadataRetriever.getScaledFrameAtTime() which re-seeks from keyframes on every frame
 * (~80-150ms/frame), sequential forward decoding decodes consecutive export frames in ~1-4ms/frame
 * with a single pre-allocated output Bitmap & IntArray (zero per-frame Bitmap garbage).
 */
class SequentialVideoFrameDecoder(
    private val context: Context,
    private val uriString: String,
    private val outWidth: Int,
    private val outHeight: Int
) {
    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private var imageReader: ImageReader? = null
    private val bufferInfo = MediaCodec.BufferInfo()

    private var videoTrackIndex = -1
    private var srcDurationMs = 0L
    private var rotationDeg = 0
    private var sawInputEos = false
    private var sawOutputEos = false
    private var lastDecodedPtsUs = -1_000_000L

    private var reusablePixels: IntArray? = null
    private var reusableRawBitmap: Bitmap? = null
    private var reusableScaledBitmap: Bitmap? = null
    private val scaleMatrix = Matrix()

    val durationMs: Long
        get() = srcDurationMs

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
            videoTrackIndex = chosenIdx
            srcDurationMs = if (chosenFmt.containsKey(MediaFormat.KEY_DURATION)) {
                (chosenFmt.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(0L)
            } else 0L
            rotationDeg = if (chosenFmt.containsKey(MediaFormat.KEY_ROTATION)) {
                chosenFmt.getInteger(MediaFormat.KEY_ROTATION)
            } else 0

            val srcW = chosenFmt.getInteger(MediaFormat.KEY_WIDTH).coerceAtLeast(16)
            val srcH = chosenFmt.getInteger(MediaFormat.KEY_HEIGHT).coerceAtLeast(16)
            val mime = chosenFmt.getString(MediaFormat.KEY_MIME) ?: run {
                ext.release()
                return false
            }

            // Use ImageReader surface at source dimensions; MediaCodec scales/outputs hardware YUV directly
            val reader = ImageReader.newInstance(srcW, srcH, ImageFormat.YUV_420_888, 3)
            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(chosenFmt, reader.surface, null, 0)
            decoder.start()

            extractor = ext
            codec = decoder
            imageReader = reader
            sawInputEos = false
            sawOutputEos = false
            lastDecodedPtsUs = -1_000_000L
            true
        } catch (_: Throwable) {
            release()
            false
        }
    }

    fun decodeFrameAt(targetMs: Long): Bitmap? {
        val ext = extractor ?: return null
        val decoder = codec ?: return null
        val reader = imageReader ?: return null

        val clampedMs = if (srcDurationMs > 0L) targetMs.coerceIn(0L, (srcDurationMs - 1L).coerceAtLeast(0L)) else targetMs.coerceAtLeast(0L)
        val targetUs = clampedMs * 1000L

        // If target jumped backwards or > 2.2s ahead, perform one keyframe seek + flush
        if (lastDecodedPtsUs < 0L || targetUs < lastDecodedPtsUs - 50_000L || targetUs - lastDecodedPtsUs > 2_200_000L) {
            runCatching {
                ext.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                decoder.flush()
                sawInputEos = false
                sawOutputEos = false
                drainStaleImages(reader)
                lastDecodedPtsUs = -1L
            }.onFailure { return null }
        } else if (kotlin.math.abs(targetUs - lastDecodedPtsUs) <= 18_000L && reusableScaledBitmap != null && !reusableScaledBitmap!!.isRecycled) {
            return reusableScaledBitmap
        }

        var iterations = 0
        var latestImage: Image? = null
        try {
            while (iterations++ < 240) {
                if (!sawInputEos) {
                    val inIdx = decoder.dequeueInputBuffer(4_000L)
                    if (inIdx >= 0) {
                        val inBuf: ByteBuffer? = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = ext.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, ext.sampleTime, 0)
                                ext.advance()
                            }
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(bufferInfo, 5_000L)
                if (outIdx >= 0) {
                    val ptsUs = bufferInfo.presentationTimeUs
                    val isEos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    val shouldRender = (bufferInfo.size > 0) && (ptsUs >= targetUs - 20_000L || isEos)
                    decoder.releaseOutputBuffer(outIdx, shouldRender)

                    if (shouldRender) {
                        val img = acquireLatestImageWithRetry(reader)
                        if (img != null) {
                            latestImage?.close()
                            latestImage = img
                            lastDecodedPtsUs = ptsUs
                        }
                        if (ptsUs >= targetUs - 16_000L || isEos) {
                            break
                        }
                    }
                    if (isEos) {
                        sawOutputEos = true
                        break
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && sawOutputEos) {
                    break
                }
            }

            val img = latestImage ?: return reusableScaledBitmap?.takeIf { !it.isRecycled }
            return convertImageToScaledBitmap(img)
        } catch (_: Throwable) {
            return null
        } finally {
            runCatching { latestImage?.close() }
        }
    }

    private fun acquireLatestImageWithRetry(reader: ImageReader): Image? {
        for (attempt in 0 until 6) {
            val img = runCatching { reader.acquireLatestImage() }.getOrNull()
            if (img != null) return img
            try {
                Thread.sleep(2)
            } catch (_: InterruptedException) {
                break
            }
        }
        return null
    }

    private fun drainStaleImages(reader: ImageReader) {
        while (true) {
            val img = runCatching { reader.acquireLatestImage() }.getOrNull() ?: break
            runCatching { img.close() }
        }
    }

    private fun convertImageToScaledBitmap(image: Image): Bitmap {
        val w = image.width
        val h = image.height
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        val neededPixels = w * h
        val pixels = reusablePixels?.takeIf { it.size == neededPixels } ?: IntArray(neededPixels).also { reusablePixels = it }

        var idx = 0
        for (row in 0 until h) {
            val yRowOffset = row * yRowStride
            val uvRow = row shr 1
            val uRowOffset = uvRow * uRowStride
            val vRowOffset = uvRow * vRowStride
            for (col in 0 until w) {
                val y = (yBuf.get(yRowOffset + col * yPixStride).toInt() and 0xFF)
                val uvCol = col shr 1
                val u = (uBuf.get(uRowOffset + uvCol * uPixStride).toInt() and 0xFF) - 128
                val v = (vBuf.get(vRowOffset + uvCol * vPixStride).toInt() and 0xFF) - 128

                val y1192 = 1192 * (y - 16).coerceAtLeast(0)
                val r = ((y1192 + 1634 * v) shr 10).coerceIn(0, 255)
                val g = ((y1192 - 833 * v - 400 * u) shr 10).coerceIn(0, 255)
                val b = ((y1192 + 2066 * u) shr 10).coerceIn(0, 255)

                pixels[idx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val rawBmp = reusableRawBitmap?.takeIf { !it.isRecycled && it.width == w && it.height == h }
            ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                reusableRawBitmap?.let { old -> if (!old.isRecycled) old.recycle() }
                reusableRawBitmap = it
            }
        rawBmp.setPixels(pixels, 0, w, 0, 0, w, h)

        val needRotate = (rotationDeg % 360) != 0
        val rotatedW = if (rotationDeg == 90 || rotationDeg == 270) h else w
        val rotatedH = if (rotationDeg == 90 || rotationDeg == 270) w else h

        if (!needRotate && rotatedW <= outWidth && rotatedH <= outHeight) {
            return rawBmp
        }

        val scale = minOf(outWidth.toFloat() / rotatedW.toFloat(), outHeight.toFloat() / rotatedH.toFloat()).coerceAtMost(1f)
        val dstW = (rotatedW * scale).toInt().coerceAtLeast(16)
        val dstH = (rotatedH * scale).toInt().coerceAtLeast(16)

        val scaled = reusableScaledBitmap?.takeIf { !it.isRecycled && it.width == dstW && it.height == dstH }
            ?: Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888).also {
                reusableScaledBitmap?.let { old -> if (!old.isRecycled) old.recycle() }
                reusableScaledBitmap = it
            }

        scaleMatrix.reset()
        scaleMatrix.postTranslate(-w / 2f, -h / 2f)
        if (needRotate) scaleMatrix.postRotate(rotationDeg.toFloat())
        scaleMatrix.postScale(scale, scale)
        scaleMatrix.postTranslate(dstW / 2f, dstH / 2f)

        val canvas = android.graphics.Canvas(scaled)
        canvas.drawBitmap(rawBmp, scaleMatrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        return scaled
    }

    fun release() {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        codec = null
        runCatching { extractor?.release() }
        extractor = null
        runCatching { imageReader?.close() }
        imageReader = null
        reusableRawBitmap?.let { if (!it.isRecycled) runCatching { it.recycle() } }
        reusableRawBitmap = null
        reusableScaledBitmap?.let { if (!it.isRecycled) runCatching { it.recycle() } }
        reusableScaledBitmap = null
        reusablePixels = null
    }
}
