package com.example.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.MediaProbeHelper
import com.example.domain.engine.VideoExportEngine
import com.example.domain.model.CropAspectPreset
import com.example.domain.model.CropConfig
import com.example.domain.model.TimelineClip
import com.example.ui.theme.AmberDocumentary
import com.example.ui.theme.CyanPlayhead
import com.example.ui.theme.EmeraldAudio
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class CropDragHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, LEFT, TOP, RIGHT, BOTTOM, MOVE
}

@Composable
fun CropStudioDialog(
    clip: TimelineClip,
    playheadMs: Long,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onApply: (CropConfig) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var draftCrop by remember(clip.id) { mutableStateOf(clip.cropConfig.normalized()) }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, clip.id, clip.mediaSource?.uriString, clip.mediaSource?.drawableName) {
        val src = clip.mediaSource ?: return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            when {
                src.uriString != null && src.isVideo -> {
                    runCatching {
                        val mmr = MediaMetadataRetriever()
                        if (!MediaProbeHelper.setRetrieverDataSource(context, mmr, src.uriString)) {
                            mmr.release()
                            return@runCatching null
                        }
                        try {
                            val localMs = clip.computeSourcePositionMs(playheadMs)
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                                mmr.getScaledFrameAtTime(localMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 1080, 1080)
                            } else {
                                mmr.getFrameAtTime(localMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            }
                        } finally {
                            runCatching { mmr.release() }
                        }
                    }.getOrNull()
                }
                src.uriString != null -> decodeUriImageForPreview(context, src.uriString, maxDim = 1080)
                src.drawableName != null -> {
                    val resId = VideoExportEngine.resolveDrawableId(src.drawableName)
                    BitmapFactory.decodeResource(context.resources, resId)
                }
                else -> null
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Crop, contentDescription = null, tint = AmberDocumentary, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = if (isBangla) "ভিডিও ও ছবি ক্রপ স্টুডিও" else "Video & Image Crop Studio",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                val wPct = ((draftCrop.right - draftCrop.left) * 100f).roundToInt()
                                val hPct = ((draftCrop.bottom - draftCrop.top) * 100f).roundToInt()
                                Text(
                                    text = if (isBangla) "কোণা বা ধার টেনে মাপ ঠিক করুন ($wPct% × $hPct%)" else "Drag corners or edges ($wPct% × $hPct%)",
                                    fontSize = 11.sp,
                                    color = CyanPlayhead
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                        }
                    }

                    // Interactive Crop Canvas
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF06080E)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp == null || bmp.isRecycled) {
                            CircularProgressIndicator(color = AmberDocumentary)
                        } else {
                            val boxW = constraints.maxWidth.toFloat().coerceAtLeast(10f)
                            val boxH = constraints.maxHeight.toFloat().coerceAtLeast(10f)
                            val padPx = with(density) { 14.dp.toPx() }
                            val availW = (boxW - padPx * 2f).coerceAtLeast(20f)
                            val availH = (boxH - padPx * 2f).coerceAtLeast(20f)
                            val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                            val boxAspect = availW / availH
                            val dispW = if (imgAspect > boxAspect) availW else availH * imgAspect
                            val dispH = if (imgAspect > boxAspect) availW / imgAspect else availH
                            val dispLeft = (boxW - dispW) * 0.5f
                            val dispTop = (boxH - dispH) * 0.5f

                            val latestCrop by rememberUpdatedState(draftCrop)
                            val hitRadiusPx = with(density) { 28.dp.toPx() }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(clip.id, dispLeft, dispTop, dispW, dispH, imgAspect) {
                                        var activeHandle = CropDragHandle.NONE
                                        var startCrop = latestCrop
                                        var totalDx = 0f
                                        var totalDy = 0f

                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                startCrop = latestCrop.normalized()
                                                totalDx = 0f
                                                totalDy = 0f
                                                val cl = dispLeft + startCrop.left * dispW
                                                val ct = dispTop + startCrop.top * dispH
                                                val cr = dispLeft + startCrop.right * dispW
                                                val cb = dispTop + startCrop.bottom * dispH
                                                val cmx = (cl + cr) * 0.5f
                                                val cmy = (ct + cb) * 0.5f

                                                activeHandle = when {
                                                    hypotDist(offset, Offset(cl, ct)) <= hitRadiusPx -> CropDragHandle.TOP_LEFT
                                                    hypotDist(offset, Offset(cr, ct)) <= hitRadiusPx -> CropDragHandle.TOP_RIGHT
                                                    hypotDist(offset, Offset(cl, cb)) <= hitRadiusPx -> CropDragHandle.BOTTOM_LEFT
                                                    hypotDist(offset, Offset(cr, cb)) <= hitRadiusPx -> CropDragHandle.BOTTOM_RIGHT
                                                    abs(offset.x - cl) <= hitRadiusPx && offset.y in (ct - 12f)..(cb + 12f) -> CropDragHandle.LEFT
                                                    abs(offset.x - cr) <= hitRadiusPx && offset.y in (ct - 12f)..(cb + 12f) -> CropDragHandle.RIGHT
                                                    abs(offset.y - ct) <= hitRadiusPx && offset.x in (cl - 12f)..(cr + 12f) -> CropDragHandle.TOP
                                                    abs(offset.y - cb) <= hitRadiusPx && offset.x in (cl - 12f)..(cr + 12f) -> CropDragHandle.BOTTOM
                                                    offset.x in cl..cr && offset.y in ct..cb -> CropDragHandle.MOVE
                                                    else -> CropDragHandle.NONE
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                if (activeHandle == CropDragHandle.NONE) return@detectDragGestures
                                                change.consume()
                                                totalDx += dragAmount.x / dispW
                                                totalDy += dragAmount.y / dispH

                                                val minSpan = 0.12f
                                                val targetNormAspect = startCrop.aspectPreset.aspectRatio?.let { it / imgAspect }

                                                var nl = startCrop.left
                                                var nt = startCrop.top
                                                var nr = startCrop.right
                                                var nb = startCrop.bottom

                                                when (activeHandle) {
                                                    CropDragHandle.MOVE -> {
                                                        val w = nr - nl
                                                        val h = nb - nt
                                                        nl = (startCrop.left + totalDx).coerceIn(0f, 1f - w)
                                                        nt = (startCrop.top + totalDy).coerceIn(0f, 1f - h)
                                                        nr = nl + w
                                                        nb = nt + h
                                                    }
                                                    CropDragHandle.LEFT -> {
                                                        nl = (startCrop.left + totalDx).coerceIn(0f, nr - minSpan)
                                                    }
                                                    CropDragHandle.RIGHT -> {
                                                        nr = (startCrop.right + totalDx).coerceIn(nl + minSpan, 1f)
                                                    }
                                                    CropDragHandle.TOP -> {
                                                        nt = (startCrop.top + totalDy).coerceIn(0f, nb - minSpan)
                                                    }
                                                    CropDragHandle.BOTTOM -> {
                                                        nb = (startCrop.bottom + totalDy).coerceIn(nt + minSpan, 1f)
                                                    }
                                                    CropDragHandle.TOP_LEFT -> {
                                                        nl = (startCrop.left + totalDx).coerceIn(0f, nr - minSpan)
                                                        nt = (startCrop.top + totalDy).coerceIn(0f, nb - minSpan)
                                                    }
                                                    CropDragHandle.TOP_RIGHT -> {
                                                        nr = (startCrop.right + totalDx).coerceIn(nl + minSpan, 1f)
                                                        nt = (startCrop.top + totalDy).coerceIn(0f, nb - minSpan)
                                                    }
                                                    CropDragHandle.BOTTOM_LEFT -> {
                                                        nl = (startCrop.left + totalDx).coerceIn(0f, nr - minSpan)
                                                        nb = (startCrop.bottom + totalDy).coerceIn(nt + minSpan, 1f)
                                                    }
                                                    CropDragHandle.BOTTOM_RIGHT -> {
                                                        nr = (startCrop.right + totalDx).coerceIn(nl + minSpan, 1f)
                                                        nb = (startCrop.bottom + totalDy).coerceIn(nt + minSpan, 1f)
                                                    }
                                                    CropDragHandle.NONE -> Unit
                                                }

                                                if (targetNormAspect != null && activeHandle != CropDragHandle.MOVE) {
                                                    val constrained = enforceNormalizedAspect(
                                                        nl = nl,
                                                        nt = nt,
                                                        nr = nr,
                                                        nb = nb,
                                                        normRatio = targetNormAspect,
                                                        handle = activeHandle
                                                    )
                                                    nl = constrained[0]
                                                    nt = constrained[1]
                                                    nr = constrained[2]
                                                    nb = constrained[3]
                                                }

                                                draftCrop = startCrop.copy(left = nl, top = nt, right = nr, bottom = nb).normalized()
                                            }
                                        )
                                    }
                            ) {
                                // Draw base bitmap cleanly fitted
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(dispLeft.roundToInt(), dispTop.roundToInt()),
                                    dstSize = IntSize(dispW.roundToInt(), dispH.roundToInt())
                                )

                                val cl = dispLeft + draftCrop.left * dispW
                                val ct = dispTop + draftCrop.top * dispH
                                val cr = dispLeft + draftCrop.right * dispW
                                val cb = dispTop + draftCrop.bottom * dispH
                                val cw = (cr - cl).coerceAtLeast(4f)
                                val ch = (cb - ct).coerceAtLeast(4f)

                                // Dark scrim outside crop box using EvenOdd cutout path
                                val scrimPath = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(dispLeft, dispTop, dispLeft + dispW, dispTop + dispH))
                                    addRect(Rect(cl, ct, cr, cb))
                                }
                                drawPath(scrimPath, Color.Black.copy(alpha = 0.65f))

                                // Rule-of-thirds grid
                                val gridColor = Color.White.copy(alpha = 0.35f)
                                drawLine(gridColor, Offset(cl + cw / 3f, ct), Offset(cl + cw / 3f, cb), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(cl + cw * 2f / 3f, ct), Offset(cl + cw * 2f / 3f, cb), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(cl, ct + ch / 3f), Offset(cr, ct + ch / 3f), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(cl, ct + ch * 2f / 3f), Offset(cr, ct + ch * 2f / 3f), strokeWidth = 1.dp.toPx())

                                // Crop border outline
                                drawRect(
                                    color = CyanPlayhead,
                                    topLeft = Offset(cl, ct),
                                    size = Size(cw, ch),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )

                                // Thick amber corner L-handles & edge midpoint handles
                                val handleLen = minOf(20.dp.toPx(), cw * 0.3f, ch * 0.3f)
                                val handleStroke = 3.8.dp.toPx()
                                val hc = AmberDocumentary
                                // Top-Left
                                drawLine(hc, Offset(cl, ct), Offset(cl + handleLen, ct), handleStroke, StrokeCap.Round)
                                drawLine(hc, Offset(cl, ct), Offset(cl, ct + handleLen), handleStroke, StrokeCap.Round)
                                // Top-Right
                                drawLine(hc, Offset(cr, ct), Offset(cr - handleLen, ct), handleStroke, StrokeCap.Round)
                                drawLine(hc, Offset(cr, ct), Offset(cr, ct + handleLen), handleStroke, StrokeCap.Round)
                                // Bottom-Left
                                drawLine(hc, Offset(cl, cb), Offset(cl + handleLen, cb), handleStroke, StrokeCap.Round)
                                drawLine(hc, Offset(cl, cb), Offset(cl, cb - handleLen), handleStroke, StrokeCap.Round)
                                // Bottom-Right
                                drawLine(hc, Offset(cr, cb), Offset(cr - handleLen, cb), handleStroke, StrokeCap.Round)
                                drawLine(hc, Offset(cr, cb), Offset(cr, cb - handleLen), handleStroke, StrokeCap.Round)

                                // Midpoint edge bars
                                val edgeLen = minOf(14.dp.toPx(), cw * 0.25f, ch * 0.25f)
                                val cmx = (cl + cr) * 0.5f
                                val cmy = (ct + cb) * 0.5f
                                drawLine(Color.White, Offset(cmx - edgeLen * 0.5f, ct), Offset(cmx + edgeLen * 0.5f, ct), 3.dp.toPx(), StrokeCap.Round)
                                drawLine(Color.White, Offset(cmx - edgeLen * 0.5f, cb), Offset(cmx + edgeLen * 0.5f, cb), 3.dp.toPx(), StrokeCap.Round)
                                drawLine(Color.White, Offset(cl, cmy - edgeLen * 0.5f), Offset(cl, cmy + edgeLen * 0.5f), 3.dp.toPx(), StrokeCap.Round)
                                drawLine(Color.White, Offset(cr, cmy - edgeLen * 0.5f), Offset(cr, cmy + edgeLen * 0.5f), 3.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    }

                    // Aspect Ratio Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val bmp = previewBitmap
                        val imgAspect = if (bmp != null && bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else (16f / 9f)
                        CropAspectPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = draftCrop.aspectPreset == preset,
                                onClick = {
                                    draftCrop = applyAspectPresetToCrop(draftCrop, preset, imgAspect)
                                },
                                label = {
                                    Text(if (isBangla) preset.labelBn else preset.labelEn, fontSize = 11.sp)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberDocumentary,
                                    selectedLabelColor = StudioObsidian,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }

                    // Fit vs Fill Mode + Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !draftCrop.fillFrame,
                            onClick = { draftCrop = draftCrop.copy(fillFrame = false) },
                            leadingIcon = { Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(if (isBangla) "আসল মাপ (Fit)" else "Fit Crop", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanPlayhead,
                                selectedLabelColor = StudioObsidian,
                                selectedLeadingIconColor = StudioObsidian,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = draftCrop.fillFrame,
                            onClick = { draftCrop = draftCrop.copy(fillFrame = true) },
                            leadingIcon = { Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(if (isBangla) "ফ্রেম ভরাট (Fill)" else "Fill Screen", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAudio,
                                selectedLabelColor = StudioObsidian,
                                selectedLeadingIconColor = StudioObsidian,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { draftCrop = CropConfig() },
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.height(36.dp).testTag("crop_reset_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset", tint = TextSecondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(if (isBangla) "রিসেট" else "Reset", fontSize = 11.sp, color = TextSecondary)
                        }
                    }

                    // Confirm / Cancel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("crop_cancel_button")
                        ) {
                            Text(if (isBangla) "বাতিল" else "Cancel", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onApply(draftCrop.normalized()) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("crop_apply_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBangla) "ক্রপ প্রয়োগ করুন" else "Apply Crop", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

private fun hypotDist(a: Offset, b: Offset): Float = kotlin.math.hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()

internal fun applyAspectPresetToCrop(current: CropConfig, preset: CropAspectPreset, sourceImageAspect: Float): CropConfig {
    if (preset.aspectRatio == null) {
        return current.copy(aspectPreset = preset).normalized()
    }
    val normRatio = (preset.aspectRatio / sourceImageAspect.coerceAtLeast(0.1f)).coerceIn(0.15f, 6f)
    val cx = ((current.left + current.right) * 0.5f).coerceIn(0.15f, 0.85f)
    val cy = ((current.top + current.bottom) * 0.5f).coerceIn(0.15f, 0.85f)
    var w = (current.right - current.left).coerceIn(0.25f, 1f)
    var h = w / normRatio
    if (h > 1f) {
        h = 1f
        w = (h * normRatio).coerceAtMost(1f)
    }
    if (w > 1f) {
        w = 1f
        h = (w / normRatio).coerceAtMost(1f)
    }
    val nl = (cx - w * 0.5f).coerceIn(0f, 1f - w)
    val nt = (cy - h * 0.5f).coerceIn(0f, 1f - h)
    return current.copy(
        left = nl,
        top = nt,
        right = (nl + w).coerceAtMost(1f),
        bottom = (nt + h).coerceAtMost(1f),
        aspectPreset = preset
    ).normalized()
}

private fun enforceNormalizedAspect(
    nl: Float,
    nt: Float,
    nr: Float,
    nb: Float,
    normRatio: Float,
    handle: CropDragHandle
): FloatArray {
    var l = nl
    var t = nt
    var r = nr
    var b = nb
    val minSpan = 0.12f

    when (handle) {
        CropDragHandle.LEFT, CropDragHandle.RIGHT -> {
            val w = (r - l).coerceAtLeast(minSpan)
            val h = (w / normRatio).coerceIn(minSpan, 1f)
            val adjW = (h * normRatio).coerceAtMost(1f)
            if (handle == CropDragHandle.LEFT) l = (r - adjW).coerceAtLeast(0f) else r = (l + adjW).coerceAtMost(1f)
            val cy = (t + b) * 0.5f
            t = (cy - h * 0.5f).coerceIn(0f, 1f - h)
            b = t + h
        }
        CropDragHandle.TOP, CropDragHandle.BOTTOM -> {
            val h = (b - t).coerceAtLeast(minSpan)
            val w = (h * normRatio).coerceIn(minSpan, 1f)
            val adjH = (w / normRatio).coerceAtMost(1f)
            if (handle == CropDragHandle.TOP) t = (b - adjH).coerceAtLeast(0f) else b = (t + adjH).coerceAtMost(1f)
            val cx = (l + r) * 0.5f
            l = (cx - w * 0.5f).coerceIn(0f, 1f - w)
            r = l + w
        }
        else -> {
            val rawW = (r - l).coerceAtLeast(minSpan)
            val targetH = (rawW / normRatio).coerceIn(minSpan, 1f)
            val targetW = (targetH * normRatio).coerceIn(minSpan, 1f)
            when (handle) {
                CropDragHandle.TOP_LEFT -> {
                    l = (r - targetW).coerceAtLeast(0f)
                    t = (b - targetH).coerceAtLeast(0f)
                }
                CropDragHandle.TOP_RIGHT -> {
                    r = (l + targetW).coerceAtMost(1f)
                    t = (b - targetH).coerceAtLeast(0f)
                }
                CropDragHandle.BOTTOM_LEFT -> {
                    l = (r - targetW).coerceAtLeast(0f)
                    b = (t + targetH).coerceAtMost(1f)
                }
                CropDragHandle.BOTTOM_RIGHT -> {
                    r = (l + targetW).coerceAtMost(1f)
                    b = (t + targetH).coerceAtMost(1f)
                }
                else -> Unit
            }
        }
    }
    return floatArrayOf(l, t, r, b)
}
