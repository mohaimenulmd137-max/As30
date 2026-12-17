package com.example.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect as AndroidRect
import android.graphics.RectF as AndroidRectF
import android.graphics.SurfaceTexture
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.domain.engine.AudioSynthEngine
import com.example.domain.engine.ColorGradingEngine
import com.example.domain.engine.CustomFontManager
import com.example.domain.engine.EvaluatedTransform
import com.example.domain.engine.KeyframeInterpolator
import com.example.domain.engine.MediaProbeHelper
import com.example.domain.engine.SpeedRampEngine
import com.example.domain.engine.TransitionAndChromaEngine
import com.example.domain.engine.VideoExportEngine
import com.example.domain.model.BlendModeOption
import com.example.domain.model.BorderConfig
import com.example.domain.model.BorderShapeStyle
import com.example.domain.model.ChartPaletteTheme
import com.example.domain.model.ComparisonChartConfig
import com.example.domain.model.CropConfig
import com.example.domain.model.InvestigativeDocConfig
import com.example.domain.model.InvestigativeToolType
import com.example.domain.model.LowerThirdTemplate
import com.example.domain.model.LumetriColorGrade
import com.example.domain.model.MapRadarStyle
import com.example.domain.model.MaskConfig
import com.example.domain.model.MaskShape
import com.example.domain.model.MediaSource
import com.example.domain.model.StudioFontOption
import com.example.domain.model.StudioProject
import com.example.domain.model.StudioTextAlign
import com.example.domain.model.TextLiveEffect
import com.example.domain.model.TimelineClip
import com.example.domain.model.TrackType
import com.example.domain.model.VfxConfig
import com.example.domain.model.VfxEffectType
import com.example.ui.theme.AmberDocumentary
import com.example.ui.theme.CyanPlayhead
import com.example.ui.theme.EmeraldAudio
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

@Composable
fun PreviewCanvas(
    project: StudioProject,
    playheadMs: Long,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit,
    onDirectGesture: (clipId: String, dxNorm: Float, dyNorm: Float, scale: Float, rot: Float) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    bypassAnimationPreview: Boolean = false,
    previewDraftClip: TimelineClip? = null,
    onDoubleTapTextClip: (String) -> Unit = {}
) {
    val trackLayerMap = project.trackLayers.associateBy { it.trackType }

    val activePreviewDraft = previewDraftClip?.let { draft ->
        if (playheadMs >= draft.startMs && playheadMs < draft.endMs) draft
        else draft.copy(startMs = (playheadMs - 1_200L).coerceAtLeast(0L))
    }
    val effectiveClips = if (activePreviewDraft != null) {
        project.clips + activePreviewDraft
    } else {
        project.clips
    }
    val effectiveTotalDur = maxOf(project.totalDurationMs, activePreviewDraft?.endMs ?: 0L)

    val activeAdjustment = effectiveClips
        .filter {
            it.trackType == TrackType.ADJUSTMENT &&
                !it.isHidden &&
                (trackLayerMap[it.trackType]?.isVisible != false) &&
                it.isActiveAt(playheadMs, effectiveTotalDur)
        }
        .fold(LumetriColorGrade()) { acc, c -> ColorGradingEngine.mergeAdjustmentGrades(acc, c.colorGrade) }
    val hasAdjustment = effectiveClips.any {
        it.trackType == TrackType.ADJUSTMENT &&
            !it.isHidden &&
            (trackLayerMap[it.trackType]?.isVisible != false) &&
            it.isActiveAt(playheadMs, effectiveTotalDur)
    }

    val visualClips = effectiveClips
        .filter { clip ->
            val isDraft = clip.id == previewDraftClip?.id
            val layerVisible = isDraft || (trackLayerMap[clip.trackType]?.isVisible != false)
            val videoToggleOk = clip.trackType != TrackType.VIDEO || project.videoTrackPreviewOn
            val isRenderableTrack = clip.trackType == TrackType.VIDEO ||
                clip.trackType == TrackType.GRAPHICS ||
                clip.trackType == TrackType.TEXT ||
                clip.trackType == TrackType.VFX
            isRenderableTrack && !clip.isHidden && layerVisible && videoToggleOk &&
                clip.isActiveAt(playheadMs, effectiveTotalDur)
        }
        .sortedWith(
            compareByDescending<TimelineClip> { trackLayerMap[it.trackType]?.order ?: it.trackType.defaultOrder }
                .thenByDescending { it.laneIndex }
                .thenBy { if (it.id == previewDraftClip?.id) 1 else 0 }
        )

    // Multi-octave organic handheld Camera Shake VFX calculation
    val activeShake = visualClips.firstOrNull { it.vfxConfig?.effectType == VfxEffectType.CAMERA_SHAKE }?.vfxConfig
    val shakeT = (playheadMs * 0.001f) * (activeShake?.speed ?: 1f)
    val shakeDx = if (activeShake != null) {
        (sin(shakeT * 11.3f) * 0.6f + sin(shakeT * 23.7f) * 0.4f) * 12f * activeShake.intensity
    } else 0f
    val shakeDy = if (activeShake != null) {
        (cos(shakeT * 9.7f) * 0.65f + cos(shakeT * 19.1f) * 0.35f) * 9f * activeShake.intensity
    } else 0f
    val shakeRot = if (activeShake != null) {
        (sin(shakeT * 7.9f) * 0.7f + cos(shakeT * 17.3f) * 0.3f) * 1.6f * activeShake.intensity
    } else 0f

    val activeMusic = project.clips.firstOrNull { it.trackType == TrackType.MUSIC && !it.isHidden && it.isActiveAt(playheadMs, effectiveTotalDur) }
    val activeVo = project.clips.firstOrNull { it.trackType == TrackType.VOICEOVER && !it.isHidden && it.isActiveAt(playheadMs, effectiveTotalDur) }
    val musicGain = activeMusic?.let { AudioSynthEngine.computeEffectiveAudioGain(it, project, playheadMs) } ?: 0f
    val isDucking = activeMusic != null && activeVo != null && activeMusic.audioConfig.autoDuckingEnabled

    val activeVideo = visualClips.firstOrNull { it.trackType == TrackType.VIDEO }
    val liveSpeed = activeVideo?.let {
        val norm = if (it.durationMs > 0) (playheadMs - it.startMs).toFloat() / it.durationMs else 0f
        SpeedRampEngine.evaluateEffectiveSpeedAt(it.speedRamp, norm, it.playbackSpeed)
    } ?: 1f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF07090F))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(project.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E1016))
                .border(1.dp, Color(0xFF23293A), RoundedCornerShape(14.dp))
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTapGestures { onSelectClip(null) }
                }
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            if (visualClips.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (project.videoTrackPreviewOn) "ChitraFlow Pro Canvas" else "ভিডিও প্রিভিউ অফ",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "মিডিয়া, চার্ট, ভিএফএক্স বা টেক্সট যোগ করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            val densityVal = LocalDensity.current.density
            visualClips.forEach { clip ->
                key(clip.id) {
                val xform = KeyframeInterpolator.evaluate(clip, playheadMs, bypassAnimationPreview)
                val trans = TransitionAndChromaEngine.evaluateTransition(clip, playheadMs)
                val isSelected = clip.id == selectedClipId
                val effectiveGrade = if (clip.trackType == TrackType.VIDEO && hasAdjustment) {
                    ColorGradingEngine.mergeAdjustmentGrades(clip.colorGrade, activeAdjustment)
                } else if (hasAdjustment) {
                    activeAdjustment
                } else {
                    clip.colorGrade
                }

                val densityObj = LocalDensity.current
                val maskShape = buildMaskShape(clip.maskConfig)
                val borderClipShape = buildBorderClipShape(clip.borderConfig, densityObj)
                val wipeShape = if (xform.clipWipe < 0.99f) {
                    GenericShape { sz, _ -> addRect(Rect(0f, 0f, sz.width * xform.clipWipe, sz.height)) }
                } else null
                val irisClipShape = if (trans.irisRadiusFrac < 0.99f) {
                    GenericShape { size, _ ->
                        val r = maxOf(size.width, size.height) * 0.72f * trans.irisRadiusFrac
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                    }
                } else null

                val totalBlur = maxOf(
                    if (clip.trackType == TrackType.VIDEO) effectiveGrade.blurRadius else 0f,
                    xform.blurRadius
                )
                val blurMod = if (totalBlur > 0.5f) {
                    Modifier.blur((totalBlur * 0.6f).dp)
                } else Modifier

                val applyShake = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.GRAPHICS
                val clipSpeedAtPlayhead = if (clip.durationMs > 0L) {
                    val norm = (playheadMs - clip.startMs).toFloat() / clip.durationMs.toFloat()
                    SpeedRampEngine.evaluateEffectiveSpeedAt(clip.speedRamp, norm, clip.playbackSpeed)
                } else clip.playbackSpeed.coerceIn(0.25f, 4.0f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (maskShape != null) Modifier.clip(maskShape) else Modifier)
                        .then(if (wipeShape != null) Modifier.clip(wipeShape) else Modifier)
                        .then(if (irisClipShape != null) Modifier.clip(irisClipShape) else Modifier)
                        .offset {
                            IntOffset(
                                (((xform.posX + trans.offsetXNorm) * canvasWidthPx) + if (applyShake) shakeDx else 0f).roundToInt(),
                                (((xform.posY + trans.offsetYNorm) * canvasHeightPx) + if (applyShake) shakeDy else 0f).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(xform.anchorX, xform.anchorY)
                            scaleX = xform.scale * trans.scaleMult
                            scaleY = xform.scale * trans.scaleMult
                            rotationX = xform.rotationX
                            rotationY = xform.rotationY
                            rotationZ = xform.rotation + trans.rotationDeg + if (applyShake) shakeRot else 0f
                            cameraDistance = 14f * densityVal
                            alpha = (xform.opacity * trans.alphaMult).coerceIn(0f, 1f)
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .then(
                            if (abs(xform.skewX) > 0.2f || abs(xform.skewY) > 0.2f) {
                                Modifier.drawWithContent {
                                    drawIntoCanvas { c ->
                                        c.nativeCanvas.save()
                                        c.nativeCanvas.translate(size.width * xform.anchorX, size.height * xform.anchorY)
                                        c.nativeCanvas.skew(
                                            tan(Math.toRadians(xform.skewX.toDouble())).toFloat(),
                                            tan(Math.toRadians(xform.skewY.toDouble())).toFloat()
                                        )
                                        c.nativeCanvas.translate(-size.width * xform.anchorX, -size.height * xform.anchorY)
                                    }
                                    drawContent()
                                    drawIntoCanvas { c -> c.nativeCanvas.restore() }
                                }
                            } else Modifier
                        )
                        .pointerInput(clip.id, canvasWidthPx, canvasHeightPx, project.editModeOn, previewDraftClip?.id) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                if (clip.id == previewDraftClip?.id) return@detectTransformGestures
                                onSelectClip(clip.id)
                                if (project.editModeOn) {
                                    onDirectGesture(
                                        clip.id,
                                        pan.x / canvasWidthPx,
                                        pan.y / canvasHeightPx,
                                        zoom,
                                        rotation
                                    )
                                }
                            }
                        }
                        .pointerInput(clip.id, previewDraftClip?.id, clip.textConfig != null) {
                            detectTapGestures(
                                onTap = {
                                    if (clip.id != previewDraftClip?.id) {
                                        onSelectClip(clip.id)
                                    }
                                },
                                onDoubleTap = {
                                    if (clip.id != previewDraftClip?.id && clip.textConfig != null) {
                                        onSelectClip(clip.id)
                                        onDoubleTapTextClip(clip.id)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    var knownMediaW by remember(clip.id, clip.mediaSource?.uriString, clip.mediaSource?.drawableName) {
                        mutableIntStateOf(clip.mediaSource?.sourceWidth ?: 0)
                    }
                    var knownMediaH by remember(clip.id, clip.mediaSource?.uriString, clip.mediaSource?.drawableName) {
                        mutableIntStateOf(clip.mediaSource?.sourceHeight ?: 0)
                    }
                    val activeCrop = clip.cropConfig.normalized()
                    val activeFrameSizeDp = if (
                        clip.mediaSource != null &&
                        activeCrop.isActive &&
                        !activeCrop.fillFrame &&
                        knownMediaW > 0 &&
                        knownMediaH > 0
                    ) {
                        val cropW = (activeCrop.right - activeCrop.left).coerceAtLeast(0.05f) * knownMediaW
                        val cropH = (activeCrop.bottom - activeCrop.top).coerceAtLeast(0.05f) * knownMediaH
                        val cropAspect = (cropW / cropH).coerceIn(0.15f, 8f)
                        val canvasAspect = (canvasWidthPx / canvasHeightPx.coerceAtLeast(1f)).coerceAtLeast(0.1f)
                        val fitW = if (cropAspect > canvasAspect) canvasWidthPx else canvasHeightPx * cropAspect
                        val fitH = if (cropAspect > canvasAspect) canvasWidthPx / cropAspect else canvasHeightPx
                        with(densityObj) { Pair(fitW.toDp(), fitH.toDp()) }
                    } else null

                    val frameSizeModifier = if (activeFrameSizeDp != null) {
                        Modifier.size(activeFrameSizeDp.first, activeFrameSizeDp.second)
                    } else {
                        Modifier.fillMaxSize()
                    }

                    // Inner container strictly masked inside active border shape (DstIn + Offscreen prevents TextureView & edge bleed)
                    Box(
                        modifier = frameSizeModifier
                            .then(
                                if (clip.borderConfig.style != BorderShapeStyle.NONE) {
                                    Modifier
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            val clipPath = buildBorderComposePath(clip.borderConfig, size, this)
                                            drawPath(path = clipPath, color = Color.Black, blendMode = BlendMode.DstIn)
                                        }
                                        .then(if (borderClipShape != null) Modifier.clip(borderClipShape) else Modifier)
                                } else {
                                    Modifier
                                }
                            )
                            .then(blurMod),
                        contentAlignment = Alignment.Center
                    ) {
                        // 1. Media photo / video (Hardware TextureView for smooth playback, MMR when chroma-key active)
                        clip.mediaSource?.let { src ->
                            RenderMediaSource(
                                clipId = clip.id,
                                src = src,
                                cropConfig = activeCrop,
                                playheadLocalMs = clip.computeSourcePositionMs(playheadMs),
                                isPlaying = isPlaying,
                                playbackSpeed = clipSpeedAtPlayhead,
                                colorFilter = ColorFilter.colorMatrix(ColorGradingEngine.buildComposeColorMatrix(effectiveGrade)),
                                chromaKeyEnabled = effectiveGrade.chromaKeyEnabled,
                                chromaKeyStrength = effectiveGrade.chromaKeyStrength,
                                onMediaDimensions = { w, h ->
                                    if (w > 0 && h > 0 && (knownMediaW != w || knownMediaH != h)) {
                                        knownMediaW = w
                                        knownMediaH = h
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 2. Blend tint / Chroma Key visual cue
                        if (effectiveGrade.chromaKeyEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.dp, EmeraldAudio.copy(alpha = 0.3f))
                            )
                        }
                        if (clip.blendMode != BlendModeOption.NORMAL) {
                            val tintColor = when (clip.blendMode) {
                                BlendModeOption.SCREEN -> CyanPlayhead.copy(alpha = 0.18f)
                                BlendModeOption.OVERLAY -> AmberDocumentary.copy(alpha = 0.18f)
                                BlendModeOption.MULTIPLY -> Color(0xFF0A0C12).copy(alpha = 0.35f)
                                BlendModeOption.PLUS_ADD -> Color.White.copy(alpha = 0.22f)
                                BlendModeOption.NORMAL -> Color.Transparent
                            }
                            Box(modifier = Modifier.fillMaxSize().background(tintColor))
                        }

                        // 3. 2-60 Bar Customizable Comparison Chart
                        clip.chartConfig?.let { chart ->
                            val progress = if (clip.durationMs > 0L) {
                                ((playheadMs - clip.startMs).toFloat() / (clip.durationMs * 0.45f).coerceAtLeast(600f)).coerceIn(0f, 1f)
                            } else 1f
                            ComparisonChartOverlay(
                                config = chart,
                                animProgress = if (chart.animateGrowth) progress else 1f,
                                modifier = Modifier.fillMaxSize(0.88f)
                            )
                        }

                        // 4. Investigative Documentary Graphics (Highlighter, Newspaper Loupe, Redaction, Radar Map, Counter)
                        clip.investigativeConfig?.let { doc ->
                            val progress = if (clip.durationMs > 0L) {
                                ((playheadMs - clip.startMs).toFloat() / clip.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 1f
                            InvestigativeDocOverlay(
                                config = doc,
                                progress = progress,
                                modifier = Modifier.fillMaxSize(0.86f)
                            )
                        }

                        // 4b. Universal Map Animation Studio Layer (2D World, 3D Globe, War, History, Travel, Weather)
                        clip.mapConfig?.let { mapCfg ->
                            val clipLocalMs = (playheadMs - clip.startMs).coerceAtLeast(0L)
                            val scaledMs = if (clip.durationMs > 0L) {
                                ((clipLocalMs.toFloat() / clip.durationMs.toFloat()) * mapCfg.durationMs.coerceAtLeast(1000L)).toLong()
                            } else clipLocalMs
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                            ) {
                                drawIntoCanvas { c ->
                                    com.example.domain.map.UniversalMapRenderer.renderFrame(
                                        canvas = c.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        config = mapCfg,
                                        playheadMs = scaledMs,
                                        isClipFrame = false
                                    )
                                }
                            }
                        }

                        // 5. Hollywood VFX Overlay
                        clip.vfxConfig?.let { vfx ->
                            VfxOverlayCanvas(
                                vfx = vfx,
                                playheadMs = playheadMs,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 6. Text / Documentary Lower Third Overlay with all Live Effects & Animations
                        clip.textConfig?.let {
                            TextAndLowerThirdOverlay(
                                clip = clip,
                                playheadMs = playheadMs,
                                xform = xform,
                                isSelected = isSelected,
                                canvasWidthPx = canvasWidthPx,
                                densityVal = densityVal,
                                onEditTextClip = {
                                    if (clip.id != previewDraftClip?.id) {
                                        onSelectClip(clip.id)
                                        onDoubleTapTextClip(clip.id)
                                    }
                                }
                            )
                        }
                    }

                    // 7. Geometric Border Frame Overlay aligned to active frame bounds
                    if (clip.borderConfig.style != BorderShapeStyle.NONE) {
                        BorderShapeOverlay(
                            border = clip.borderConfig,
                            modifier = frameSizeModifier
                        )
                    }

                    // Loop Glow / Glitch RGB burst overlays
                    if (xform.glowBoost > 0.05f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(AmberDocumentary.copy(alpha = (xform.glowBoost * 0.25f).coerceIn(0f, 0.4f)), Color.Transparent)
                                    )
                                )
                        )
                    }
                    if (xform.glitchIntensity > 0.08f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val rand = Random((playheadMs / 40L).toInt() + clip.id.hashCode())
                            repeat((xform.glitchIntensity * 5).toInt().coerceIn(2, 8)) { idx ->
                                val gy = rand.nextFloat() * size.height
                                val gh = 5f + rand.nextFloat() * 14f
                                drawRect(
                                    color = if (idx % 2 == 0) CyanPlayhead.copy(alpha = 0.4f) else Color(0xFFFF4D6D).copy(alpha = 0.4f),
                                    topLeft = Offset(0f, gy),
                                    size = Size(size.width, gh)
                                )
                            }
                        }
                    }

                    // Selection border for non-text overlays
                    if (isSelected && clip.textConfig == null && clip.trackType != TrackType.VIDEO && clip.trackType != TrackType.VFX) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.92f)
                                .border(1.5.dp, AmberDocumentary, RoundedCornerShape(10.dp))
                        )
                    }

                    // Transition / Animation Flash overlay
                    val totalFlash = maxOf(trans.flashAlpha, xform.flashAlpha)
                    if (totalFlash > 0.02f) {
                        val flashCol = if (trans.isWarmFlash) {
                            Color(0xFFFF821E).copy(alpha = (totalFlash * 0.72f).coerceIn(0f, 1f))
                        } else {
                            Color.White.copy(alpha = (totalFlash * 0.68f).coerceIn(0f, 1f))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(flashCol)
                        )
                    }
                }
                }
            }

            // Adjustment + Clip Lumetri Glow & Vignette pass
            val activeVideoGrade = activeVideo?.colorGrade
            val vig = maxOf(
                if (hasAdjustment) activeAdjustment.vignette else 0.10f,
                activeVideoGrade?.vignette ?: 0f
            )
            val glow = maxOf(
                if (hasAdjustment) activeAdjustment.glow else 0f,
                activeVideoGrade?.glow ?: 0f
            )
            if (glow > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = glow * 0.22f), Color.Transparent)
                        ),
                        blendMode = BlendMode.Screen
                    )
                }
            }
            if (vig > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = vig.coerceIn(0f, 0.85f))),
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }
            }

            // Safe Zone Guide Overlay + Viewfinder Corner Brackets (┌ ┐ └ ┘) matching screenshot
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 8.dp.toPx()
                val arm = 16.dp.toPx()
                val stroke = 2.dp.toPx()
                val cornerColor = Color(0xFFD2D8E6)

                // Top-Left ┌
                drawLine(cornerColor, Offset(pad, pad), Offset(pad + arm, pad), stroke, cap = StrokeCap.Round)
                drawLine(cornerColor, Offset(pad, pad), Offset(pad, pad + arm), stroke, cap = StrokeCap.Round)
                // Top-Right ┐
                drawLine(cornerColor, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), stroke, cap = StrokeCap.Round)
                drawLine(cornerColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), stroke, cap = StrokeCap.Round)
                // Bottom-Left └
                drawLine(cornerColor, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), stroke, cap = StrokeCap.Round)
                drawLine(cornerColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), stroke, cap = StrokeCap.Round)
                // Bottom-Right ┘
                drawLine(cornerColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - arm, size.height - pad), stroke, cap = StrokeCap.Round)
                drawLine(cornerColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - arm), stroke, cap = StrokeCap.Round)

                if (project.showSafeZoneGuides) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    // 90% Action Safe
                    drawRect(
                        color = Color.White.copy(alpha = 0.14f),
                        topLeft = Offset(size.width * 0.05f, size.height * 0.05f),
                        size = Size(size.width * 0.90f, size.height * 0.90f),
                        style = Stroke(width = 1f, pathEffect = dash)
                    )
                    // 80% Title Safe
                    drawRect(
                        color = AmberDocumentary.copy(alpha = 0.18f),
                        topLeft = Offset(size.width * 0.10f, size.height * 0.10f),
                        size = Size(size.width * 0.80f, size.height * 0.80f),
                        style = Stroke(width = 1f, pathEffect = dash)
                    )
                }
            }

            // Live Speed, Auto-Ducking, & Lock HUD badges
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (kotlin.math.abs(liveSpeed - 1f) > 0.08f) {
                    Surface(
                        color = Color(0xCC0A0C12),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Speed, contentDescription = null, tint = CyanPlayhead, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("%.2fx".format(liveSpeed), style = MaterialTheme.typography.labelSmall, color = CyanPlayhead)
                        }
                    }
                }
                if (isDucking) {
                    Surface(
                        color = Color(0xCC0A0C12),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAudio.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = EmeraldAudio, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("ডাক ${(musicGain * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldAudio)
                        }
                    }
                }
                val selected = project.clips.firstOrNull { it.id == selectedClipId }
                if (selected?.isLocked == true) {
                    Surface(
                        color = Color(0xCC0A0C12),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberDocumentary.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = AmberDocumentary, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("লকড", style = MaterialTheme.typography.labelSmall, color = AmberDocumentary)
                        }
                    }
                }
            }

            if (previewDraftClip != null) {
                Surface(
                    color = Color(0xD90A1424),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "প্রিভিউ · সেভ হয়নি",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPlayhead,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderMediaSource(
    clipId: String,
    src: MediaSource,
    cropConfig: CropConfig = CropConfig(),
    playheadLocalMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    colorFilter: ColorFilter,
    chromaKeyEnabled: Boolean = false,
    chromaKeyStrength: Float = 0.45f,
    onMediaDimensions: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (src.uriString != null) {
        if (src.isVideo && !chromaKeyEnabled) {
            VideoSurfacePreview(
                clipId = clipId,
                uriString = src.uriString,
                cropConfig = cropConfig,
                playheadLocalMs = playheadLocalMs,
                isPlaying = isPlaying,
                playbackSpeed = playbackSpeed,
                onVideoDimensions = onMediaDimensions,
                modifier = modifier
            )
        } else if (src.isVideo) {
            VideoFramePreview(
                uriString = src.uriString,
                cropConfig = cropConfig,
                playheadLocalMs = playheadLocalMs,
                colorFilter = colorFilter,
                chromaKeyEnabled = true,
                chromaKeyStrength = chromaKeyStrength,
                onDimensions = onMediaDimensions,
                modifier = modifier
            )
        } else if (chromaKeyEnabled || cropConfig.isActive) {
            val loadedBmp by produceState<Bitmap?>(
                initialValue = null,
                src.uriString,
                chromaKeyEnabled,
                chromaKeyStrength
            ) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val decoded = decodeUriImageForPreview(context, src.uriString, maxDim = 1440) ?: return@withContext null
                    onMediaDimensions(decoded.width, decoded.height)
                    if (chromaKeyEnabled) {
                        TransitionAndChromaEngine.applyGreenScreenChromaKey(decoded, chromaKeyStrength).also {
                            if (decoded !== it) decoded.recycle()
                        }
                    } else {
                        decoded
                    }
                }
            }
            if (loadedBmp != null && !loadedBmp!!.isRecycled) {
                CroppedBitmapImage(
                    bitmap = loadedBmp!!,
                    cropConfig = cropConfig,
                    colorFilter = colorFilter,
                    modifier = modifier
                )
            } else {
                AsyncImage(
                    model = Uri.parse(src.uriString),
                    contentDescription = src.label,
                    contentScale = if (cropConfig.isActive && !cropConfig.fillFrame) ContentScale.Fit else ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = modifier
                )
            }
        } else {
            AsyncImage(
                model = Uri.parse(src.uriString),
                contentDescription = src.label,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
    } else if (src.drawableName != null) {
        if (cropConfig.isActive) {
            val resId = VideoExportEngine.resolveDrawableId(src.drawableName)
            val drawBmp = remember(resId) {
                BitmapFactory.decodeResource(context.resources, resId)
            }
            if (drawBmp != null && !drawBmp.isRecycled) {
                LaunchedEffect(drawBmp) {
                    onMediaDimensions(drawBmp.width, drawBmp.height)
                }
                CroppedBitmapImage(
                    bitmap = drawBmp,
                    cropConfig = cropConfig,
                    colorFilter = colorFilter,
                    modifier = modifier
                )
            } else {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = src.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = modifier
                )
            }
        } else {
            Image(
                painter = painterResource(id = VideoExportEngine.resolveDrawableId(src.drawableName)),
                contentDescription = src.label,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
    } else {
        Box(modifier = modifier.background(StudioSurface))
    }
}

@Composable
private fun CroppedBitmapImage(
    bitmap: Bitmap,
    cropConfig: CropConfig,
    colorFilter: ColorFilter,
    modifier: Modifier = Modifier
) {
    val srcRect = remember { AndroidRect() }
    val dstRect = remember { AndroidRectF() }
    val paint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG) }
    val androidFilter = remember(colorFilter) { colorFilter.asAndroidColorFilter() }

    Canvas(modifier = modifier.clipToBounds()) {
        if (bitmap.isRecycled || size.width <= 1f || size.height <= 1f) return@Canvas
        computeMediaCropRects(
            srcW = bitmap.width,
            srcH = bitmap.height,
            dstW = size.width,
            dstH = size.height,
            crop = cropConfig,
            outSrc = srcRect,
            outDst = dstRect
        )
        paint.colorFilter = androidFilter
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)
        }
    }
}

internal fun decodeUriImageForPreview(context: android.content.Context, uriString: String, maxDim: Int = 1440): Bitmap? {
    return runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        val maxEdge = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxEdge / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { exifStream ->
                ExifInterface(exifStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees != 0f) {
            val mat = AndroidMatrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, mat, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } else {
            decoded
        }
    }.getOrNull()
}

internal fun computeMediaCropRects(
    srcW: Int,
    srcH: Int,
    dstW: Float,
    dstH: Float,
    crop: CropConfig,
    outSrc: AndroidRect,
    outDst: AndroidRectF
) {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0f || dstH <= 0f) {
        outSrc.set(0, 0, srcW.coerceAtLeast(1), srcH.coerceAtLeast(1))
        outDst.set(0f, 0f, dstW.coerceAtLeast(1f), dstH.coerceAtLeast(1f))
        return
    }
    val c = crop.normalized()
    val cl = (srcW * c.left).roundToInt().coerceIn(0, (srcW - 2).coerceAtLeast(0))
    val ct = (srcH * c.top).roundToInt().coerceIn(0, (srcH - 2).coerceAtLeast(0))
    val cr = (srcW * c.right).roundToInt().coerceIn((cl + 2).coerceAtMost(srcW), srcW)
    val cb = (srcH * c.bottom).roundToInt().coerceIn((ct + 2).coerceAtMost(srcH), srcH)
    val cropW = (cr - cl).coerceAtLeast(1)
    val cropH = (cb - ct).coerceAtLeast(1)
    val dstAspect = dstW / dstH

    if (!c.isActive || c.fillFrame) {
        val cropAspect = cropW.toFloat() / cropH.toFloat()
        if (cropAspect > dstAspect) {
            val fitW = (cropH * dstAspect).roundToInt().coerceIn(1, cropW)
            val left = cl + (cropW - fitW) / 2
            outSrc.set(left, ct, left + fitW, cb)
        } else {
            val fitH = (cropW / dstAspect).roundToInt().coerceIn(1, cropH)
            val top = ct + (cropH - fitH) / 2
            outSrc.set(cl, top, cr, top + fitH)
        }
        outDst.set(0f, 0f, dstW, dstH)
    } else {
        outSrc.set(cl, ct, cr, cb)
        val scale = minOf(dstW / cropW.toFloat(), dstH / cropH.toFloat())
        val dw = cropW * scale
        val dh = cropH * scale
        val dl = (dstW - dw) * 0.5f
        val dt = (dstH - dh) * 0.5f
        outDst.set(dl, dt, dl + dw, dt + dh)
    }
}

@Composable
internal fun ComparisonChartOverlay(
    config: ComparisonChartConfig,
    animProgress: Float,
    modifier: Modifier = Modifier
) {
    val activeBars = rememberChartBars(config)
    val maxVal = (activeBars.maxOfOrNull { it.value } ?: 100f).coerceAtLeast(1f)
    val paletteColors = config.paletteTheme.colors
    val resolvedStyle = if (config.chartStyle == com.example.domain.model.ChartVisualStyle.HORIZONTAL_BAR && !config.isHorizontal) {
        com.example.domain.model.ChartVisualStyle.VERTICAL_BAR
    } else {
        config.chartStyle
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEB0B101B), Color(0xE0070B14))
                )
            )
            .border(1.2.dp, CyanPlayhead.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = config.title,
                style = MaterialTheme.typography.labelLarge,
                color = AmberDocumentary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = CyanPlayhead.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, CyanPlayhead.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${activeBars.size} · ${resolvedStyle.labelBn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPlayhead,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))

        if (activeBars.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF101726))
                    .border(1.dp, CyanPlayhead.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "০টি ডেটা · স্টুডিও থেকে নিজের মতো আইটেম (+ যোগ করুন)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
            return@Column
        }

        fun barColorAt(idx: Int, itemColorHex: Long): Color =
            if (config.paletteTheme == ChartPaletteTheme.DEFAULT_MIX) Color(itemColorHex)
            else Color(paletteColors[idx % paletteColors.size])

        when (resolvedStyle) {
            com.example.domain.model.ChartVisualStyle.HORIZONTAL_BAR -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(if (activeBars.size > 24) 1.dp else 3.dp)
                ) {
                    activeBars.forEachIndexed { idx, bar ->
                        val barColor = barColorAt(idx, bar.colorHex)
                        val frac = ((bar.value / maxVal) * animProgress).coerceIn(0.03f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeBars.size <= 22) {
                                if (activeBars.size <= 14) {
                                    Text(
                                        text = "#${idx + 1}",
                                        fontSize = 7.sp,
                                        color = barColor.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(18.dp)
                                    )
                                }
                                Text(
                                    text = bar.label,
                                    fontSize = if (activeBars.size > 14) 7.sp else 9.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(56.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(0.76f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF151C2C))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(barColor.copy(alpha = 0.72f), barColor)
                                            )
                                        )
                                )
                            }
                            if (activeBars.size <= 18) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${bar.value.toInt()}${config.unitSuffix}",
                                    fontSize = 8.sp,
                                    color = barColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            com.example.domain.model.ChartVisualStyle.VERTICAL_BAR -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(if (activeBars.size > 30) 1.dp else 3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    activeBars.forEachIndexed { idx, bar ->
                        val barColor = barColorAt(idx, bar.colorHex)
                        val frac = ((bar.value / maxVal) * animProgress).coerceIn(0.04f, 1f)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (activeBars.size <= 10) {
                                Text(
                                    text = "${bar.value.toInt()}",
                                    fontSize = 7.sp,
                                    color = barColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(frac * 0.82f)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(barColor, barColor.copy(alpha = 0.65f))
                                        )
                                    )
                            )
                            if (activeBars.size <= 12) {
                                Text(
                                    text = bar.label.take(5),
                                    fontSize = 7.sp,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            com.example.domain.model.ChartVisualStyle.PIE_CIRCLE,
            com.example.domain.model.ChartVisualStyle.DONUT_RING -> {
                val isDonut = resolvedStyle == com.example.domain.model.ChartVisualStyle.DONUT_RING
                val sumValues = activeBars.sumOf { it.value.toDouble().coerceAtLeast(0.01) }.toFloat().coerceAtLeast(1f)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val d = minOf(size.width, size.height)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val strokeW = d * 0.23f
                            val arcTopLeft = Offset(cx - d / 2f + if (isDonut) strokeW / 2f else 0f, cy - d / 2f + if (isDonut) strokeW / 2f else 0f)
                            val arcSize = if (isDonut) Size(d - strokeW, d - strokeW) else Size(d, d)

                            var startAngle = -90f
                            val maxSweepTotal = 360f * animProgress.coerceIn(0.04f, 1f)
                            var sweptSoFar = 0f

                            activeBars.forEachIndexed { idx, bar ->
                                val col = barColorAt(idx, bar.colorHex)
                                val sliceFull = ((bar.value.coerceAtLeast(0.01f) / sumValues) * 360f)
                                val remainingAllowed = (maxSweepTotal - sweptSoFar).coerceAtLeast(0f)
                                val sweep = minOf(sliceFull, remainingAllowed)
                                if (sweep > 0.4f) {
                                    if (isDonut) {
                                        drawArc(
                                            color = col,
                                            startAngle = startAngle,
                                            sweepAngle = (sweep - 1.2f).coerceAtLeast(0.5f),
                                            useCenter = false,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                        )
                                    } else {
                                        drawArc(
                                            color = col,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = arcTopLeft,
                                            size = arcSize
                                        )
                                        drawArc(
                                            color = Color(0xFF0A0F1A),
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = Stroke(width = 1.6f)
                                        )
                                    }
                                }
                                startAngle += sliceFull
                                sweptSoFar += sliceFull
                            }
                        }
                        if (isDonut) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${sumValues.toInt()}${config.unitSuffix}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "মোট",
                                    fontSize = 8.sp,
                                    color = AmberDocumentary
                                )
                            }
                        }
                    }

                    // Legend column on the right
                    Column(
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        activeBars.take(8).forEachIndexed { idx, bar ->
                            val col = barColorAt(idx, bar.colorHex)
                            val pct = ((bar.value / sumValues) * 100f).toInt()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 1.5.dp)
                            ) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(col))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = bar.label,
                                    fontSize = 8.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$pct%",
                                    fontSize = 8.sp,
                                    color = col,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            com.example.domain.model.ChartVisualStyle.LINE_GRAPH,
            com.example.domain.model.ChartVisualStyle.AREA_WAVE -> {
                val isWaveArea = resolvedStyle == com.example.domain.model.ChartVisualStyle.AREA_WAVE
                val primaryCol = Color(paletteColors.first())
                val secondaryCol = Color(paletteColors[1 % paletteColors.size])
                Column(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                        val w = size.width
                        val h = size.height
                        // Subtle reference lines
                        for (g in 0..3) {
                            val gy = h * (g / 3f)
                            drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                        }

                        val pts = activeBars.mapIndexed { idx, bar ->
                            val x = if (activeBars.size == 1) w / 2f else (idx.toFloat() / (activeBars.size - 1)) * w
                            val normY = (bar.value / maxVal).coerceIn(0.03f, 1f)
                            val y = h - (normY * h * 0.88f)
                            Offset(x, y)
                        }

                        val linePath = Path()
                        val maxDrawX = w * animProgress.coerceIn(0.04f, 1f)
                        val visiblePts = pts.filter { it.x <= maxDrawX + 2f }.ifEmpty { listOf(pts.first()) }

                        if (visiblePts.size == 1) {
                            linePath.moveTo(0f, visiblePts[0].y)
                            linePath.lineTo(visiblePts[0].x, visiblePts[0].y)
                        } else {
                            linePath.moveTo(visiblePts[0].x, visiblePts[0].y)
                            for (i in 1 until visiblePts.size) {
                                val prev = visiblePts[i - 1]
                                val cur = visiblePts[i]
                                if (isWaveArea) {
                                    val midX = (prev.x + cur.x) / 2f
                                    linePath.cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                } else {
                                    linePath.lineTo(cur.x, cur.y)
                                }
                            }
                        }

                        if (isWaveArea && visiblePts.size >= 1) {
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(visiblePts.last().x, h)
                                lineTo(visiblePts.first().x, h)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    listOf(primaryCol.copy(alpha = 0.50f), primaryCol.copy(alpha = 0.04f))
                                )
                            )
                        }

                        drawPath(
                            path = linePath,
                            color = primaryCol.copy(alpha = 0.30f),
                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(listOf(primaryCol, secondaryCol)),
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        visiblePts.forEachIndexed { i, p ->
                            val dotCol = barColorAt(i, activeBars[i].colorHex)
                            drawCircle(dotCol.copy(alpha = 0.28f), radius = 9f, center = p)
                            drawCircle(dotCol, radius = 4.5f, center = p)
                            drawCircle(Color.White, radius = 1.8f, center = p)
                        }
                    }
                    // Bottom X labels
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val step = (activeBars.size / 6).coerceAtLeast(1)
                        activeBars.filterIndexed { idx, _ -> idx % step == 0 || idx == activeBars.lastIndex }.forEach { bar ->
                            Text(
                                text = bar.label.take(6),
                                fontSize = 7.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            com.example.domain.model.ChartVisualStyle.RADAR_WEB -> {
                val primaryCol = Color(paletteColors.first())
                val secondaryCol = Color(paletteColors[1 % paletteColors.size])
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(10f)
                        val spokes = activeBars.size.coerceAtLeast(3)

                        // Concentric web rings
                        for (ring in 1..3) {
                            val r = radius * (ring / 3f)
                            val ringPath = Path()
                            for (i in 0 until spokes) {
                                val ang = (-PI / 2.0) + (2.0 * PI * i / spokes)
                                val px = cx + (cos(ang) * r).toFloat()
                                val py = cy + (sin(ang) * r).toFloat()
                                if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                            }
                            ringPath.close()
                            drawPath(ringPath, Color.White.copy(alpha = 0.14f), style = Stroke(width = 1f))
                        }
                        for (i in 0 until spokes) {
                            val ang = (-PI / 2.0) + (2.0 * PI * i / spokes)
                            drawLine(
                                color = Color.White.copy(alpha = 0.14f),
                                start = Offset(cx, cy),
                                end = Offset(cx + (cos(ang) * radius).toFloat(), cy + (sin(ang) * radius).toFloat()),
                                strokeWidth = 1f
                            )
                        }

                        val polyPath = Path()
                        val pts = (0 until spokes).map { i ->
                            val item = activeBars[i % activeBars.size]
                            val frac = ((item.value / maxVal) * animProgress).coerceIn(0.08f, 1f)
                            val ang = (-PI / 2.0) + (2.0 * PI * i / spokes)
                            Offset(
                                cx + (cos(ang) * radius * frac).toFloat(),
                                cy + (sin(ang) * radius * frac).toFloat()
                            )
                        }
                        pts.forEachIndexed { i, pt ->
                            if (i == 0) polyPath.moveTo(pt.x, pt.y) else polyPath.lineTo(pt.x, pt.y)
                        }
                        polyPath.close()

                        drawPath(
                            path = polyPath,
                            brush = Brush.radialGradient(listOf(primaryCol.copy(alpha = 0.48f), secondaryCol.copy(alpha = 0.22f)))
                        )
                        drawPath(
                            path = polyPath,
                            color = primaryCol,
                            style = Stroke(width = 2.8f, join = StrokeJoin.Round)
                        )
                        pts.forEachIndexed { i, pt ->
                            val dotCol = barColorAt(i % activeBars.size, activeBars[i % activeBars.size].colorHex)
                            drawCircle(dotCol, radius = 4.5f, center = pt)
                        }
                    }
                }
            }
        }
    }
}

private fun rememberChartBars(config: ComparisonChartConfig) =
    config.bars
        .take(config.barCount.coerceIn(0, 100))
        .let { list -> if (config.sortDescending) list.sortedByDescending { it.value } else list }

private fun computeBorderInsets(border: BorderConfig, size: Size, density: Density): FloatArray {
    val strokePx = with(density) { border.thicknessDp.dp.toPx() }.coerceIn(1.5f, 36f)
    val minPad = if (border.style == BorderShapeStyle.NONE) 0f else strokePx * 0.5f
    val inset = border.insetPercent.coerceIn(0f, 0.25f)
    val ix = maxOf(size.width * inset, minPad).coerceAtMost(size.width * 0.38f)
    val iy = maxOf(size.height * inset, minPad).coerceAtMost(size.height * 0.38f)
    return floatArrayOf(ix, iy, (size.width - ix).coerceAtLeast(ix + 2f), (size.height - iy).coerceAtLeast(iy + 2f), strokePx)
}

private fun buildBorderComposePath(border: BorderConfig, size: Size, density: Density): Path {
    val (l, t, r, b, _) = computeBorderInsets(border, size, density)
    val w = (r - l).coerceAtLeast(4f)
    val h = (b - t).coerceAtLeast(4f)
    val cx = (l + r) * 0.5f
    val cy = (t + b) * 0.5f
    val cornerPx = with(density) { border.cornerRadiusDp.dp.toPx() }

    return Path().apply {
        when (border.style) {
            BorderShapeStyle.NONE -> addRect(Rect(0f, 0f, size.width, size.height))
            BorderShapeStyle.RECT_SOLID,
            BorderShapeStyle.DOUBLE_FRAME,
            BorderShapeStyle.TECH_BRACKETS -> {
                addRect(Rect(l, t, r, b))
            }
            BorderShapeStyle.ROUNDED_CINEMA -> {
                val rad = (minOf(w, h) * 0.06f + cornerPx).coerceAtMost(minOf(w, h) * 0.48f)
                addRoundRect(RoundRect(Rect(l, t, r, b), CornerRadius(rad, rad)))
            }
            BorderShapeStyle.NEON_DASHED -> {
                val rad = cornerPx.coerceAtMost(minOf(w, h) * 0.48f)
                addRoundRect(RoundRect(Rect(l, t, r, b), CornerRadius(rad, rad)))
            }
            BorderShapeStyle.CHAMFERED_OCTAGON -> {
                val cut = minOf(w, h) * 0.12f
                moveTo(l + cut, t); lineTo(r - cut, t); lineTo(r, t + cut); lineTo(r, b - cut)
                lineTo(r - cut, b); lineTo(l + cut, b); lineTo(l, b - cut); lineTo(l, t + cut)
                close()
            }
            BorderShapeStyle.DIAMOND_FRAME -> {
                moveTo(cx, t); lineTo(r, cy); lineTo(cx, b); lineTo(l, cy)
                close()
            }
            BorderShapeStyle.HEXAGON_FRAME -> {
                val rx = w * 0.48f
                val ry = h * 0.48f
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val px = cx + (rx * cos(angle)).toFloat()
                    val py = cy + (ry * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            BorderShapeStyle.CIRCLE_PORTRAIT -> {
                val rad = minOf(w, h) * 0.47f
                addOval(Rect(cx - rad, cy - rad, cx + rad, cy + rad))
            }
        }
    }
}

private fun buildBorderClipShape(border: BorderConfig, density: Density): Shape? {
    if (border.style == BorderShapeStyle.NONE) return null
    return GenericShape { size, _ ->
        addPath(buildBorderComposePath(border, size, density))
    }
}

@Composable
private fun BorderShapeOverlay(
    border: BorderConfig,
    modifier: Modifier = Modifier
) {
    val primaryCol = Color(border.colorHex)
    val secondaryCol = Color(border.secondaryColorHex)
    Canvas(modifier = modifier) {
        val (l, t, r, b, strokePx) = computeBorderInsets(border, size, this)
        val w = (r - l).coerceAtLeast(4f)
        val h = (b - t).coerceAtLeast(4f)
        val glowAlpha = (border.glowRadius / 24f).coerceIn(0f, 0.55f)
        val borderPath = buildBorderComposePath(border, size, this)

        fun strokeGlowOrSolid(drawOp: (Color, Float) -> Unit) {
            if (glowAlpha > 0.04f) {
                drawOp(primaryCol.copy(alpha = glowAlpha), strokePx * 2.4f)
            }
            drawOp(primaryCol, strokePx)
        }

        when (border.style) {
            BorderShapeStyle.NONE -> Unit
            BorderShapeStyle.RECT_SOLID,
            BorderShapeStyle.ROUNDED_CINEMA,
            BorderShapeStyle.CHAMFERED_OCTAGON,
            BorderShapeStyle.DIAMOND_FRAME,
            BorderShapeStyle.HEXAGON_FRAME,
            BorderShapeStyle.CIRCLE_PORTRAIT -> {
                strokeGlowOrSolid { col, sw ->
                    drawPath(borderPath, col, style = Stroke(sw, join = StrokeJoin.Round, cap = StrokeCap.Round))
                }
            }
            BorderShapeStyle.DOUBLE_FRAME -> {
                drawRect(primaryCol, Offset(l, t), Size(w, h), style = Stroke(strokePx))
                val innerPad = strokePx * 1.9f
                drawRect(
                    secondaryCol,
                    Offset(l + innerPad, t + innerPad),
                    Size((w - 2 * innerPad).coerceAtLeast(2f), (h - 2 * innerPad).coerceAtLeast(2f)),
                    style = Stroke(strokePx * 0.55f)
                )
            }
            BorderShapeStyle.TECH_BRACKETS -> {
                val arm = minOf(w, h) * 0.14f
                strokeGlowOrSolid { col, sw ->
                    drawLine(col, Offset(l, t), Offset(l + arm, t), sw, StrokeCap.Round)
                    drawLine(col, Offset(l, t), Offset(l, t + arm), sw, StrokeCap.Round)
                    drawLine(col, Offset(r, t), Offset(r - arm, t), sw, StrokeCap.Round)
                    drawLine(col, Offset(r, t), Offset(r, t + arm), sw, StrokeCap.Round)
                    drawLine(col, Offset(l, b), Offset(l + arm, b), sw, StrokeCap.Round)
                    drawLine(col, Offset(l, b), Offset(l, b - arm), sw, StrokeCap.Round)
                    drawLine(col, Offset(r, b), Offset(r - arm, b), sw, StrokeCap.Round)
                    drawLine(col, Offset(r, b), Offset(r, b - arm), sw, StrokeCap.Round)
                }
            }
            BorderShapeStyle.NEON_DASHED -> {
                val rad = border.cornerRadiusDp.dp.toPx().coerceAtMost(minOf(w, h) * 0.48f)
                val dash = PathEffect.dashPathEffect(floatArrayOf(strokePx * 3.5f, strokePx * 2f), 0f)
                if (glowAlpha > 0.04f) {
                    drawRoundRect(secondaryCol.copy(alpha = glowAlpha), Offset(l, t), Size(w, h), CornerRadius(rad, rad), style = Stroke(strokePx * 2.1f, pathEffect = dash))
                }
                drawRoundRect(primaryCol, Offset(l, t), Size(w, h), CornerRadius(rad, rad), style = Stroke(strokePx, pathEffect = dash))
            }
        }
    }
}

@Composable
private fun InvestigativeDocOverlay(
    config: InvestigativeDocConfig,
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (config.toolType == InvestigativeToolType.NONE) return
    val context = LocalContext.current
    val typeface = remember(context) {
        runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.hind_siliguri)
        }.getOrNull() ?: android.graphics.Typeface.DEFAULT
    }
    Canvas(modifier = modifier) {
        drawIntoCanvas { c ->
            com.example.domain.engine.InvestigativeDocRenderer.drawOverlay(
                canvas = c.nativeCanvas,
                boxW = size.width,
                boxH = size.height,
                config = config,
                progress = progress,
                typeface = typeface,
                centerOrigin = false
            )
        }
    }
}

@Composable
private fun VfxOverlayCanvas(
    vfx: VfxConfig,
    playheadMs: Long,
    modifier: Modifier = Modifier
) {
    val inten = vfx.intensity.coerceIn(0f, 1f)
    if (vfx.effectType == VfxEffectType.NONE || inten <= 0.01f) return
    val t = (playheadMs * 0.001f) * vfx.speed

    Canvas(modifier = modifier) {
        when (vfx.effectType) {
            VfxEffectType.FILM_GRAIN -> {
                val rand = Random((playheadMs / 40L).toInt())
                val count = (210 * inten).toInt().coerceIn(30, 260)
                repeat(count) {
                    val x = rand.nextFloat() * size.width
                    val y = rand.nextFloat() * size.height
                    val c = if (it % 2 == 0) Color.White.copy(alpha = 0.16f * inten) else Color.Black.copy(alpha = 0.24f * inten)
                    drawCircle(color = c, radius = 1.4f + (it % 2) * 0.6f, center = Offset(x, y))
                }
                // Subtle vintage gate-weave hairline scratch
                if (rand.nextFloat() < 0.35f) {
                    val sx = rand.nextFloat() * size.width
                    drawLine(Color.White.copy(alpha = 0.14f * inten), Offset(sx, 0f), Offset(sx + 2f, size.height), strokeWidth = 1f)
                }
            }
            VfxEffectType.ANAMORPHIC_FLARE -> {
                val fy = size.height * (0.28f + 0.09f * sin(t * 1.4f))
                val fx = size.width * (0.5f + 0.15f * cos(t * 0.8f))
                // Wide Cinema Cyan-White Lens Streak
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, CyanPlayhead.copy(alpha = 0.32f * inten), Color.White.copy(alpha = 0.65f * inten), CyanPlayhead.copy(alpha = 0.32f * inten), Color.Transparent)
                    ),
                    topLeft = Offset(0f, fy - 18f),
                    size = Size(size.width, 36f),
                    blendMode = BlendMode.Screen
                )
                // Core Radial Halation & Optical Lens Bokeh Rings
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.55f * inten), CyanPlayhead.copy(alpha = 0.25f * inten), Color.Transparent),
                        center = Offset(fx, fy),
                        radius = size.minDimension * 0.28f
                    ),
                    center = Offset(fx, fy),
                    radius = size.minDimension * 0.28f,
                    blendMode = BlendMode.Screen
                )
                drawCircle(
                    color = AmberDocumentary.copy(alpha = 0.18f * inten),
                    radius = 22f,
                    center = Offset(size.width - fx * 0.65f, fy + 24f),
                    style = Stroke(width = 4f)
                )
            }
            VfxEffectType.CHROMATIC_ABERRATION -> {
                val shift = 16f * inten
                drawRect(Color(0x55FF2244), topLeft = Offset(-shift, -2f), size = size, style = Stroke(width = 7f))
                drawRect(Color(0x5500E5FF), topLeft = Offset(shift, 2f), size = size, style = Stroke(width = 7f))
                drawCircle(Color(0x28FF2255), radius = size.maxDimension * 0.48f, center = Offset(size.width / 2f - shift * 0.5f, size.height / 2f), style = Stroke(width = 18f))
                drawCircle(Color(0x2800E5FF), radius = size.maxDimension * 0.48f, center = Offset(size.width / 2f + shift * 0.5f, size.height / 2f), style = Stroke(width = 18f))
            }
            VfxEffectType.GLITCH_TEAR -> {
                val rand = Random((playheadMs / 70L).toInt())
                repeat((8 * inten).toInt().coerceAtLeast(3)) {
                    val y = rand.nextFloat() * size.height
                    val h = 5f + rand.nextFloat() * 18f
                    val col = when (it % 3) {
                        0 -> CyanPlayhead.copy(alpha = 0.38f * inten)
                        1 -> Color(0xFFFF4D6D).copy(alpha = 0.36f * inten)
                        else -> Color.White.copy(alpha = 0.22f * inten)
                    }
                    val xOff = (rand.nextFloat() - 0.5f) * 36f * inten
                    drawRect(col, topLeft = Offset(xOff, y), size = Size(size.width * (0.65f + rand.nextFloat() * 0.35f), h))
                }
            }
            VfxEffectType.CINEMA_RAIN -> {
                val rand = Random((playheadMs / 40L).toInt())
                // Depth mist layer
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x2279B8FF).copy(alpha = 0.2f * inten))),
                    blendMode = BlendMode.Screen
                )
                repeat((60 * inten).toInt().coerceAtLeast(16)) { idx ->
                    val x = rand.nextFloat() * size.width
                    val y = rand.nextFloat() * size.height
                    val isNear = idx % 3 == 0
                    val len = if (isNear) 44f else 24f
                    drawLine(
                        color = Color(0xCCBCE3FF).copy(alpha = (if (isNear) 0.55f else 0.28f) * inten),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.28f, y + len),
                        strokeWidth = if (isNear) 2.2f else 1.2f
                    )
                }
            }
            VfxEffectType.EMBERS_SPARK -> {
                val rand = Random(42)
                repeat((36 * inten).toInt().coerceAtLeast(10)) { idx ->
                    val x = ((rand.nextFloat() + 0.09f * sin(t * 2.1f + idx)) % 1f) * size.width
                    val y = ((1f - ((rand.nextFloat() + t * (0.22f + (idx % 4) * 0.05f)) % 1f))) * size.height
                    val r = 2.5f + (idx % 4) * 1.4f
                    drawCircle(color = Color(0xFFFF6D00).copy(alpha = 0.26f * inten), radius = r * 2.6f, center = Offset(x, y), blendMode = BlendMode.Screen)
                    drawCircle(color = Color(0xFFFFCA28).copy(alpha = 0.85f * inten), radius = r, center = Offset(x, y))
                }
            }
            VfxEffectType.LIGHT_LEAK -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF8C00).copy(alpha = 0.54f * inten), Color(0xFFFF2E63).copy(alpha = 0.25f * inten), Color.Transparent),
                        center = Offset(size.width * (0.14f + 0.12f * sin(t)), size.height * (0.18f + 0.08f * cos(t * 0.7f))),
                        radius = size.maxDimension * 0.75f
                    ),
                    blendMode = BlendMode.Screen
                )
            }
            VfxEffectType.LETTERBOX_239 -> {
                val barH = size.height * 0.13f * inten
                drawRect(Color.Black, Offset.Zero, Size(size.width, barH))
                drawRect(Color.Black, Offset(0f, size.height - barH), Size(size.width, barH))
            }
            VfxEffectType.VOLUMETRIC_GOD_RAYS -> {
                val origin = Offset(size.width * 0.12f, -size.height * 0.1f)
                repeat(5) { idx ->
                    val sweep = 0.18f + idx * 0.16f + 0.04f * sin(t * 0.9f + idx)
                    val rayPath = Path().apply {
                        moveTo(origin.x, origin.y)
                        lineTo(size.width * sweep, size.height)
                        lineTo(size.width * (sweep + 0.12f), size.height)
                        close()
                    }
                    drawPath(
                        path = rayPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFE082).copy(alpha = 0.28f * inten), Color.Transparent)
                        ),
                        blendMode = BlendMode.Screen
                    )
                }
            }
            VfxEffectType.GOLD_DUST_BOKEH -> {
                val rand = Random(99)
                repeat((18 * inten).toInt().coerceAtLeast(6)) { idx ->
                    val bx = ((rand.nextFloat() + 0.05f * sin(t + idx * 1.3f)) % 1f) * size.width
                    val by = ((rand.nextFloat() + 0.04f * cos(t * 0.8f + idx)) % 1f) * size.height
                    val radius = 14f + (idx % 5) * 9f
                    val col = if (idx % 2 == 0) AmberDocumentary else CyanPlayhead
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(col.copy(alpha = 0.26f * inten), col.copy(alpha = 0.06f * inten), Color.Transparent),
                            center = Offset(bx, by),
                            radius = radius
                        ),
                        center = Offset(bx, by),
                        radius = radius,
                        blendMode = BlendMode.Screen
                    )
                }
            }
            VfxEffectType.DREAMY_HALATION -> {
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE4B5).copy(alpha = 0.34f * inten), Color(0xFFFF9E80).copy(alpha = 0.18f * inten), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.maxDimension * 0.7f
                    ),
                    blendMode = BlendMode.Screen
                )
            }
            VfxEffectType.CAMERA_SHAKE, VfxEffectType.NONE -> Unit
        }
    }
}

@Composable
private fun VideoSurfacePreview(
    clipId: String,
    uriString: String,
    cropConfig: CropConfig = CropConfig(),
    playheadLocalMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onVideoDimensions: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    key(clipId, uriString) {
        var mediaPlayer by remember(clipId, uriString) { mutableStateOf<MediaPlayer?>(null) }
        var isPrepared by remember(clipId, uriString) { mutableStateOf(false) }
        var videoW by remember(clipId, uriString) { mutableStateOf(16) }
        var videoH by remember(clipId, uriString) { mutableStateOf(9) }
        var lastAppliedSpeed by remember(clipId, uriString) { mutableStateOf(1f) }
        var lastSeekTargetMs by remember(clipId, uriString) { mutableStateOf(-1L) }
        var lastPlayingSeekWallMs by remember(clipId, uriString) { mutableStateOf(0L) }

        val latestPlayheadLocalMs by rememberUpdatedState(playheadLocalMs)
        val latestIsPlaying by rememberUpdatedState(isPlaying)
        val latestPlaybackSpeed by rememberUpdatedState(playbackSpeed)
        val latestCropConfig by rememberUpdatedState(cropConfig)

        DisposableEffect(clipId, uriString) {
            onDispose {
                runCatching {
                    mediaPlayer?.stop()
                    mediaPlayer?.release()
                }
                mediaPlayer = null
                isPrepared = false
            }
        }

        LaunchedEffect(isPlaying, isPrepared, clipId, uriString) {
            val mp = mediaPlayer ?: return@LaunchedEffect
            if (!isPrepared) return@LaunchedEffect
            if (!isPlaying) {
                runCatching {
                    if (mp.isPlaying) mp.pause()
                    val dur = mp.duration.toLong().coerceAtLeast(1L)
                    val targetMs = latestPlayheadLocalMs.coerceIn(0L, (dur - 1L).coerceAtLeast(0L))
                    seekSurfaceMp(mp, targetMs, exact = true)
                    lastSeekTargetMs = targetMs
                }
                return@LaunchedEffect
            }

            while (true) {
                runCatching {
                    val dur = mp.duration.toLong().coerceAtLeast(1L)
                    val targetMs = latestPlayheadLocalMs.coerceIn(0L, (dur - 1L).coerceAtLeast(0L))
                    val quantizedSpeed = ((latestPlaybackSpeed.coerceIn(0.25f, 3.0f) * 20f).toInt() / 20f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && abs(quantizedSpeed - lastAppliedSpeed) > 0.04f) {
                        mp.playbackParams = PlaybackParams().apply {
                            speed = quantizedSpeed
                            pitch = 1.0f
                        }
                        lastAppliedSpeed = quantizedSpeed
                    }
                    if (targetMs >= dur - 25L) {
                        if (mp.isPlaying) mp.pause()
                        seekSurfaceMp(mp, dur - 1L, exact = true)
                    } else if (!mp.isPlaying) {
                        seekSurfaceMp(mp, targetMs, exact = true)
                        lastPlayingSeekWallMs = SystemClock.elapsedRealtime()
                        mp.start()
                    } else {
                        val nowWall = SystemClock.elapsedRealtime()
                        val diff = abs(mp.currentPosition.toLong() - targetMs)
                        if (diff > 260L && (nowWall - lastPlayingSeekWallMs) > 380L) {
                            lastPlayingSeekWallMs = nowWall
                            seekSurfaceMp(mp, targetMs, exact = true)
                        }
                    }
                }
                kotlinx.coroutines.delay(180L)
            }
        }

        LaunchedEffect(playheadLocalMs, isPrepared, clipId, uriString) {
            if (latestIsPlaying) return@LaunchedEffect
            val mp = mediaPlayer ?: return@LaunchedEffect
            if (!isPrepared) return@LaunchedEffect
            val dur = runCatching { mp.duration.toLong() }.getOrDefault(1L).coerceAtLeast(1L)
            val targetMs = playheadLocalMs.coerceIn(0L, (dur - 1L).coerceAtLeast(0L))
            if (abs(targetMs - lastSeekTargetMs) >= 40L) {
                lastSeekTargetMs = targetMs
                runCatching { seekSurfaceMp(mp, targetMs, exact = false) }
            }
            kotlinx.coroutines.delay(100L)
            if (!latestIsPlaying) {
                runCatching { seekSurfaceMp(mp, targetMs, exact = true) }
            }
        }

        Box(modifier = modifier.clipToBounds()) {
            if (!isPrepared) {
                val cachedThumb = remember(uriString, playheadLocalMs / 5000L) {
                    TimelineThumbnailCache.findNearest(uriString, playheadLocalMs)
                }
                if (cachedThumb != null && !cachedThumb.isRecycled) {
                    CroppedBitmapImage(
                        bitmap = cachedThumb,
                        cropConfig = cropConfig,
                        colorFilter = ColorFilter.colorMatrix(ColorGradingEngine.buildComposeColorMatrix(LumetriColorGrade())),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (cropConfig.isActive && !cropConfig.fillFrame && videoW > 0 && videoH > 0) {
                            Modifier.clip(GenericShape { size, _ ->
                                val c = cropConfig.normalized()
                                val cropW = (c.right - c.left) * videoW
                                val cropH = (c.bottom - c.top) * videoH
                                val s = minOf(size.width / cropW.coerceAtLeast(1f), size.height / cropH.coerceAtLeast(1f))
                                val dw = (cropW * s).coerceIn(2f, size.width)
                                val dh = (cropH * s).coerceIn(2f, size.height)
                                val dl = (size.width - dw) * 0.5f
                                val dt = (size.height - dh) * 0.5f
                                addRect(Rect(dl, dt, dl + dw, dt + dh))
                            })
                        } else {
                            Modifier
                        }
                    ),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val textureView = this
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        val srcOk = MediaProbeHelper.setMediaPlayerDataSource(context, this, uriString)
                                        if (!srcOk) {
                                            release()
                                            return
                                        }
                                        setSurface(AndroidSurface(surfaceTexture))
                                        isLooping = false
                                        setVolume(0f, 0f)
                                        setOnErrorListener { _, _, _ -> true }
                                        setOnVideoSizeChangedListener { _, w, h ->
                                            if (w > 0 && h > 0) {
                                                videoW = w
                                                videoH = h
                                                onVideoDimensions(w, h)
                                                applyVideoCropTransform(textureView, textureView.width.coerceAtLeast(width), textureView.height.coerceAtLeast(height), w, h, latestCropConfig)
                                            }
                                        }
                                        setOnPreparedListener { readyMp ->
                                            isPrepared = true
                                            readyMp.setVolume(0f, 0f)
                                            videoW = readyMp.videoWidth.coerceAtLeast(16)
                                            videoH = readyMp.videoHeight.coerceAtLeast(9)
                                            onVideoDimensions(videoW, videoH)
                                            applyVideoCropTransform(textureView, textureView.width.coerceAtLeast(width), textureView.height.coerceAtLeast(height), videoW, videoH, latestCropConfig)
                                            val dur = readyMp.duration.toLong().coerceAtLeast(1L)
                                            val targetMs = latestPlayheadLocalMs.coerceIn(0L, (dur - 1L).coerceAtLeast(0L))
                                            seekSurfaceMp(readyMp, targetMs, exact = true)
                                            lastSeekTargetMs = targetMs
                                            if (latestIsPlaying && targetMs < dur - 25L) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                    val spd = latestPlaybackSpeed.coerceIn(0.25f, 3.0f)
                                                    runCatching {
                                                        readyMp.playbackParams = PlaybackParams().apply {
                                                            speed = spd
                                                            pitch = 1.0f
                                                        }
                                                        lastAppliedSpeed = spd
                                                    }
                                                }
                                                readyMp.start()
                                            }
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayer = mp
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                                applyVideoCropTransform(textureView, width, height, videoW, videoH, latestCropConfig)
                            }

                            override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                runCatching {
                                    mediaPlayer?.stop()
                                    mediaPlayer?.release()
                                }
                                mediaPlayer = null
                                isPrepared = false
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                        }
                    }
                },
                update = { tv ->
                    if (tv.width > 0 && tv.height > 0) {
                        applyVideoCropTransform(tv, tv.width, tv.height, videoW, videoH, cropConfig)
                    }
                }
            )
        }
    }
}

private fun seekSurfaceMp(mp: MediaPlayer, targetMs: Long, exact: Boolean) {
    val safeMs = targetMs.coerceAtLeast(0L)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val mode = if (exact) MediaPlayer.SEEK_CLOSEST else MediaPlayer.SEEK_CLOSEST_SYNC
        mp.seekTo(safeMs, mode)
    } else {
        mp.seekTo(safeMs.toInt())
    }
}

private fun applyVideoCropTransform(
    view: TextureView,
    viewW: Int,
    viewH: Int,
    videoW: Int,
    videoH: Int,
    cropConfig: CropConfig
) {
    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
    val c = cropConfig.normalized()
    if (!c.isActive) {
        val scaleX = videoW.toFloat() / viewW.toFloat()
        val scaleY = videoH.toFloat() / viewH.toFloat()
        val minScale = minOf(scaleX, scaleY)
        val sx = scaleX / minScale
        val sy = scaleY / minScale
        val matrix = AndroidMatrix()
        matrix.setScale(sx, sy, viewW / 2f, viewH / 2f)
        view.setTransform(matrix)
        return
    }
    val cropW = ((c.right - c.left) * videoW).coerceAtLeast(2f)
    val cropH = ((c.bottom - c.top) * videoH).coerceAtLeast(2f)
    val uniformScale = if (c.fillFrame) {
        maxOf(viewW.toFloat() / cropW, viewH.toFloat() / cropH)
    } else {
        minOf(viewW.toFloat() / cropW, viewH.toFloat() / cropH)
    }
    val fullW = videoW * uniformScale
    val fullH = videoH * uniformScale
    val sx = fullW / viewW.toFloat()
    val sy = fullH / viewH.toFloat()
    val cxNorm = (c.left + c.right) * 0.5f
    val cyNorm = (c.top + c.bottom) * 0.5f
    val dx = (0.5f - cxNorm) * fullW
    val dy = (0.5f - cyNorm) * fullH
    val matrix = AndroidMatrix()
    matrix.setScale(sx, sy, viewW / 2f, viewH / 2f)
    matrix.postTranslate(dx, dy)
    view.setTransform(matrix)
}

@Composable
private fun VideoFramePreview(
    uriString: String,
    cropConfig: CropConfig = CropConfig(),
    playheadLocalMs: Long,
    colorFilter: ColorFilter,
    chromaKeyEnabled: Boolean = false,
    chromaKeyStrength: Float = 0.45f,
    onDimensions: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val retriever = remember(uriString) {
        runCatching {
            MediaMetadataRetriever().also { mmr ->
                if (!MediaProbeHelper.setRetrieverDataSource(context, mmr, uriString)) {
                    mmr.release()
                    throw IllegalStateException("Unable to open retriever")
                }
            }
        }.getOrNull()
    }
    DisposableEffect(uriString) {
        onDispose {
            runCatching { retriever?.release() }
        }
    }

    val bucketMs = (playheadLocalMs / 180L) * 180L
    val bitmap by produceState<Bitmap?>(initialValue = null, uriString, bucketMs, chromaKeyEnabled, chromaKeyStrength) {
        val mmr = retriever ?: return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    mmr.getScaledFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 640, 640)
                } else {
                    mmr.getFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                if (frame != null && chromaKeyEnabled) {
                    val keyed = TransitionAndChromaEngine.applyGreenScreenChromaKey(frame, chromaKeyStrength)
                    frame.recycle()
                    keyed
                } else {
                    frame
                }
            }.getOrNull()
        }
    }

    val bmp = bitmap
    if (bmp != null && !bmp.isRecycled) {
        LaunchedEffect(bmp) {
            onDimensions(bmp.width, bmp.height)
        }
        CroppedBitmapImage(
            bitmap = bmp,
            cropConfig = cropConfig,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(StudioSurface))
    }
}

@Composable
private fun TextAndLowerThirdOverlay(
    clip: TimelineClip,
    playheadMs: Long,
    xform: EvaluatedTransform,
    isSelected: Boolean,
    canvasWidthPx: Float,
    densityVal: Float,
    onEditTextClip: () -> Unit = {}
) {
    val cfg = clip.textConfig ?: return
    val fontFamily = CustomFontManager.resolveComposeFontFamily(cfg.fontId, cfg.customFontPath)
    val accentColor = Color(cfg.accentColorHex)
    val mainColor = Color(cfg.textColorHex)
    val textAlignment = when (cfg.textAlign) {
        StudioTextAlign.LEFT -> TextAlign.Start
        StudioTextAlign.CENTER -> TextAlign.Center
        StudioTextAlign.RIGHT -> TextAlign.End
    }
    val colHorizontal = when (cfg.textAlign) {
        StudioTextAlign.LEFT -> Alignment.Start
        StudioTextAlign.CENTER -> Alignment.CenterHorizontally
        StudioTextAlign.RIGHT -> Alignment.End
    }

    val localMs = (playheadMs - clip.startMs).coerceAtLeast(0L)
    val progress = if (clip.durationMs > 0L) {
        (localMs.toFloat() / clip.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val loopPhase = (localMs % 2200L) / 2200f

    val baseRevealedText = if (xform.textRevealFraction < 0.999f) {
        when {
            xform.textWordMode -> {
                val words = cfg.text.split(" ")
                val keep = (words.size * xform.textRevealFraction).toInt().coerceIn(1, words.size.coerceAtLeast(1))
                words.take(keep).joinToString(" ")
            }
            xform.textLineMode -> {
                val lines = cfg.text.split("\n")
                val keep = (lines.size * xform.textRevealFraction).toInt().coerceIn(1, lines.size.coerceAtLeast(1))
                lines.take(keep).joinToString("\n")
            }
            else -> {
                val keepChars = (cfg.text.length * xform.textRevealFraction).toInt().coerceIn(0, cfg.text.length)
                cfg.text.take(keepChars)
            }
        }
    } else {
        cfg.text
    }

    val visibleText = if (cfg.liveEffect == TextLiveEffect.TYPEWRITER_CURSOR && baseRevealedText.isNotEmpty()) {
        val typeFrac = (progress / 0.65f).coerceIn(0.08f, 1f)
        val keepChars = (baseRevealedText.length * typeFrac).roundToInt().coerceIn(1, baseRevealedText.length)
        val showCursor = ((localMs / 350L) % 2L) == 0L
        if (showCursor) baseRevealedText.take(keepChars) + "▌" else baseRevealedText.take(keepChars)
    } else {
        baseRevealedText
    }

    val liveAlpha = when (cfg.liveEffect) {
        TextLiveEffect.NEON_FLICKER -> {
            val s = sin(localMs * 0.022f)
            if (s < -0.78f) 0.54f else 1f
        }
        TextLiveEffect.PULSE_GLOW -> 0.86f + 0.14f * sin(localMs * 0.0045f)
        else -> 1f
    }

    val liveOffsetX = if (cfg.liveEffect == TextLiveEffect.GLITCH_RGB && abs(sin(localMs * 0.024f)) > 0.72f) {
        (sin(localMs * 0.091f) * 5f).roundToInt()
    } else 0
    val liveOffsetY = if (cfg.liveEffect == TextLiveEffect.WAVE_BOUNCE) {
        (sin(localMs * 0.007f) * 6f).roundToInt()
    } else 0

    val gradientBrush = when {
        cfg.liveEffect == TextLiveEffect.SHIMMER_SWEEP && !cfg.karaokeHighlight -> {
            val c1 = if (cfg.useGradient) Color(cfg.gradientStartHex) else mainColor
            val c2 = if (cfg.useGradient) Color(cfg.gradientEndHex) else accentColor
            val sweepX = loopPhase * canvasWidthPx.coerceAtLeast(240f)
            Brush.linearGradient(
                colors = listOf(c1, Color.White, c2, c1),
                start = Offset(sweepX - 140f, 0f),
                end = Offset(sweepX + 140f, 90f)
            )
        }
        cfg.useGradient && !cfg.karaokeHighlight -> {
            Brush.linearGradient(listOf(Color(cfg.gradientStartHex), Color(cfg.gradientEndHex)))
        }
        else -> null
    }

    val annotatedText = if (cfg.karaokeHighlight) {
        val words = visibleText.split(" ")
        val activeWordCount = ((words.size) * progress).toInt().coerceIn(0, words.size)
        buildAnnotatedString {
            words.forEachIndexed { idx, w ->
                withStyle(
                    SpanStyle(
                        color = if (idx <= activeWordCount) accentColor else mainColor.copy(alpha = 0.68f),
                        fontWeight = if (idx == activeWordCount) FontWeight.Bold else FontWeight.SemiBold
                    )
                ) {
                    append(w)
                }
                if (idx < words.lastIndex) append(" ")
            }
        }
    } else if (xform.splitCharWave > 0.05f || cfg.liveEffect == TextLiveEffect.WAVE_BOUNCE) {
        buildAnnotatedString {
            visibleText.forEachIndexed { i, ch ->
                val wave = sin(playheadMs * 0.015f + i * 0.65f)
                withStyle(
                    SpanStyle(
                        color = mainColor.copy(alpha = (0.76f + 0.24f * wave).coerceIn(0.45f, 1f)),
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(ch)
                }
            }
        }
    } else {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(visibleText)
            }
        }
    }

    val canvasScale = (canvasWidthPx / (380f * densityVal.coerceAtLeast(1f))).coerceIn(0.62f, 2.2f)
    val fontSize = (cfg.fontSizeSp * 0.85f * canvasScale).sp
    val lineHeight = (cfg.fontSizeSp * 0.85f * canvasScale * cfg.lineHeightMult.coerceIn(0.85f, 2.2f)).sp
    val letterSpacing = (cfg.letterSpacingSp + xform.textSpacingBoostSp).sp
    val baseShadow = maxOf(cfg.shadowRadius, xform.shadowStrength * 14f)
    val effShadowRadius = when (cfg.liveEffect) {
        TextLiveEffect.PULSE_GLOW -> baseShadow.coerceAtLeast(10f) * (0.85f + 0.55f * abs(sin(localMs * 0.0045f)))
        TextLiveEffect.NEON_FLICKER -> baseShadow.coerceAtLeast(18f)
        else -> baseShadow
    }
    val shadow = if (effShadowRadius > 0.2f) {
        Shadow(
            color = Color(cfg.shadowColorHex),
            offset = Offset(0f, 3f),
            blurRadius = effShadowRadius
        )
    } else null

    val fillStyle = if (gradientBrush != null) {
        TextStyle(
            brush = gradientBrush,
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            shadow = shadow
        )
    } else {
        TextStyle(
            color = mainColor,
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            shadow = shadow
        )
    }

    val hasCard = cfg.lowerThirdTemplate != LowerThirdTemplate.NONE || cfg.backgroundPill
    val cornerShape = RoundedCornerShape(cfg.pillCornerDp.coerceIn(0f, 28f).dp)
    val borderMod = if (isSelected) {
        Modifier.border(1.5.dp, AmberDocumentary, cornerShape)
    } else Modifier

    Box(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .alpha(liveAlpha)
            .offset { IntOffset(liveOffsetX, liveOffsetY) }
            .then(borderMod)
            .then(
                if (hasCard) {
                    Modifier
                        .clip(cornerShape)
                        .background(Color(cfg.pillColorHex))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), cornerShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier.padding(6.dp)
                }
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cfg.lowerThirdTemplate == LowerThirdTemplate.DOCUMENTARY_DATE_CARD ||
                cfg.lowerThirdTemplate == LowerThirdTemplate.NEWS_LOWER_THIRD
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(horizontalAlignment = colHorizontal) {
                Box {
                    if (cfg.liveEffect == TextLiveEffect.SHADOW_3D_POP) {
                        for (step in 3 downTo 1) {
                            Text(
                                text = visibleText,
                                textAlign = textAlignment,
                                modifier = Modifier.offset(x = (step * 1.8f).dp, y = (step * 1.8f).dp),
                                style = TextStyle(
                                    color = Color(cfg.shadowColorHex).copy(alpha = 0.9f),
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSize,
                                    lineHeight = lineHeight,
                                    letterSpacing = letterSpacing
                                )
                            )
                        }
                    }
                    if (cfg.liveEffect == TextLiveEffect.GLITCH_RGB) {
                        Text(
                            text = visibleText,
                            textAlign = textAlignment,
                            modifier = Modifier.offset(x = (-2.5).dp, y = (-1).dp),
                            style = TextStyle(
                                color = Color(0xCC00E5FF),
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                letterSpacing = letterSpacing
                            )
                        )
                        Text(
                            text = visibleText,
                            textAlign = textAlignment,
                            modifier = Modifier.offset(x = 2.5.dp, y = 1.dp),
                            style = TextStyle(
                                color = Color(0xCCFF2E93),
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                letterSpacing = letterSpacing
                            )
                        )
                    }
                    if (cfg.strokeWidthPx > 0.2f) {
                        Text(
                            text = visibleText,
                            textAlign = textAlignment,
                            style = TextStyle(
                                color = Color(cfg.strokeColorHex),
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                letterSpacing = letterSpacing,
                                drawStyle = Stroke(
                                    width = cfg.strokeWidthPx * 1.4f,
                                    join = StrokeJoin.Round
                                )
                            )
                        )
                    }
                    Text(
                        text = annotatedText,
                        textAlign = textAlignment,
                        style = fillStyle
                    )
                }
                if (xform.underlineProgress > 0.02f) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xform.underlineProgress.coerceIn(0.02f, 1f))
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor)
                    )
                }
                if (cfg.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = cfg.subtitle,
                        fontFamily = fontFamily,
                        fontSize = (cfg.fontSizeSp * 0.48f * canvasScale).sp,
                        color = accentColor,
                        fontWeight = FontWeight.Medium,
                        textAlign = textAlignment
                    )
                }
            }
        }

        if (isSelected) {
            Surface(
                onClick = onEditTextClip,
                color = AmberDocumentary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-12).dp)
                    .minimumInteractiveComponentSize()
                    .testTag("preview_edit_text_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Text", tint = StudioObsidian, modifier = Modifier.size(12.dp))
                    Text("এডিট", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = StudioObsidian)
                }
            }
        }
    }
}

private fun buildMaskShape(config: MaskConfig): Shape? {
    val s = config.scale.coerceIn(0.2f, 1f)
    return when (config.shape) {
        MaskShape.NONE -> null
        MaskShape.LINEAR_TOP -> GenericShape { size, _ ->
            addRect(Rect(0f, 0f, size.width, size.height * s))
        }
        MaskShape.LINEAR_SPLIT -> GenericShape { size, _ ->
            addRect(Rect(0f, 0f, size.width * s, size.height))
        }
        MaskShape.CINEMA_BARS -> GenericShape { size, _ ->
            val bar = size.height * (1f - s) * 0.35f
            addRect(Rect(0f, bar, size.width, size.height - bar))
        }
        MaskShape.RADIAL_SPOTLIGHT -> GenericShape { size, _ ->
            val r = minOf(size.width, size.height) * 0.48f * s
            addOval(Rect(size.width / 2f - r, size.height / 2f - r, size.width / 2f + r, size.height / 2f + r))
        }
        MaskShape.FREEHAND_DIAMOND -> GenericShape { size, _ ->
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.45f * s
            val ry = size.height * 0.45f * s
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx, cy + ry)
            lineTo(cx - rx, cy)
            close()
        }
    }
}
