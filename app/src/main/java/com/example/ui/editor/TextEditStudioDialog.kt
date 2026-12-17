package com.example.ui.editor

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.CustomFontManager
import com.example.domain.model.PresetCatalog
import com.example.domain.model.StudioFontOption
import com.example.domain.model.StudioTextAlign
import com.example.domain.model.TextLayerConfig
import com.example.domain.model.TextLiveEffect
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
import kotlin.math.sin

@Composable
fun TextEditStudioDialog(
    clip: TimelineClip,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onApply: (TextLayerConfig) -> Unit,
    onAddNewTextClip: (() -> Unit)? = null
) {
    val initialCfg = remember(clip.id) { clip.textConfig ?: TextLayerConfig() }
    var draft by remember(clip.id) { mutableStateOf(initialCfg) }

    val infiniteTransition = rememberInfiniteTransition(label = "text_studio_live")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = StudioObsidian,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, AmberDocumentary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = AmberDocumentary, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (isBangla) "টেক্সট ও লাইভ স্টাইল এডিটর" else "Text & Live Style Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        if (onAddNewTextClip != null) {
                            OutlinedButton(
                                onClick = {
                                    onApply(draft)
                                    onAddNewTextClip()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = CyanPlayhead, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBangla) "নতুন" else "New", color = CyanPlayhead, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("text_studio_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                        }
                    }

                    // Live Animated Mini Preview Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A111F), Color(0xFF131D33), Color(0xFF090D16))
                                )
                            )
                            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiveTextDialogPreview(cfg = draft, phase = animPhase)
                    }

                    // Scrollable editing controls
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.text,
                            onValueChange = { draft = draft.copy(text = it) },
                            label = { Text(if (isBangla) "মূল হেডলাইন / টেক্সট (একাধিক লাইন লিখুন)" else "Headline Text (Multi-line)") },
                            singleLine = false,
                            minLines = 2,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanPlayhead,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("text_studio_headline_input")
                        )

                        OutlinedTextField(
                            value = draft.subtitle,
                            onValueChange = { draft = draft.copy(subtitle = it) },
                            label = { Text(if (isBangla) "সাবটাইটেল / তথ্য (ঐচ্ছিক)" else "Subtitle / Note (Optional)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberDocumentary,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("text_studio_subtitle_input")
                        )

                        // Live Motion Text Effects
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanPlayhead, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isBangla) "লাইভ টেক্সট ইফেক্ট (${TextLiveEffect.entries.size})" else "Live Text Effects",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPlayhead,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TextLiveEffect.entries, key = { it.name }) { effect ->
                                val active = draft.liveEffect == effect
                                FilterChip(
                                    selected = active,
                                    onClick = { draft = draft.copy(liveEffect = effect) },
                                    label = {
                                        Text(
                                            text = if (isBangla) effect.labelBn else effect.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanPlayhead.copy(alpha = 0.22f),
                                        selectedLabelColor = CyanPlayhead
                                    ),
                                    modifier = Modifier.testTag("live_effect_${effect.name}")
                                )
                            }
                        }

                        // 34+ Big Headline & Animated Text Style Presets
                        Text(
                            text = if (isBangla) "প্রিমিয়াম বড় টেক্সট ও লাইভ স্টাইল (${PresetCatalog.textStylePresets.size})" else "Headline & Live Styles (${PresetCatalog.textStylePresets.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberDocumentary,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PresetCatalog.textStylePresets, key = { it.id }) { preset ->
                                val selected = draft.stylePresetId == preset.id
                                val family = remember(preset.fontId) {
                                    CustomFontManager.resolveComposeFontFamily(preset.fontId, null)
                                }
                                Surface(
                                    onClick = { draft = PresetCatalog.applyTextStylePreset(draft, preset) },
                                    color = if (preset.backgroundPill) Color(preset.pillColorHex) else if (selected) CyanPlayhead.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) AmberDocumentary else StudioBorder),
                                    modifier = Modifier.testTag("dialog_style_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (isBangla) "অআ · Aa" else "Aa · PRO",
                                            fontFamily = family,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color(preset.textColorHex)
                                        )
                                        Text(
                                            text = if (isBangla) preset.nameBn else preset.nameEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) AmberDocumentary else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Fonts
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StudioFontOption.entries, key = { it.id }) { font ->
                                val selected = draft.customFontPath == null && draft.fontId == font.id
                                Surface(
                                    onClick = { draft = draft.copy(fontId = font.id, customFontPath = null, customFontName = null) },
                                    color = if (selected) CyanPlayhead.copy(alpha = 0.2f) else StudioSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) CyanPlayhead else StudioBorder)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(font.previewSample, fontFamily = font.family, color = TextPrimary, fontSize = 13.sp)
                                        Text(font.displayName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }

                        // Font Size + Alignment
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBangla) "সাইজ: ${draft.fontSizeSp.toInt()}sp" else "Size: ${draft.fontSizeSp.toInt()}sp",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioTextAlign.entries.forEach { align ->
                                    val active = draft.textAlign == align
                                    val alignIcon = when (align) {
                                        StudioTextAlign.LEFT -> Icons.Default.FormatAlignLeft
                                        StudioTextAlign.CENTER -> Icons.Default.FormatAlignCenter
                                        StudioTextAlign.RIGHT -> Icons.Default.FormatAlignRight
                                    }
                                    Surface(
                                        onClick = { draft = draft.copy(textAlign = align) },
                                        color = if (active) CyanPlayhead.copy(alpha = 0.22f) else StudioSurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (active) CyanPlayhead else StudioBorder),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                            Icon(alignIcon, contentDescription = align.labelEn, tint = if (active) CyanPlayhead else TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Slider(
                            value = draft.fontSizeSp,
                            onValueChange = { draft = draft.copy(fontSizeSp = it) },
                            valueRange = 14f..58f,
                            colors = SliderDefaults.colors(thumbColor = CyanPlayhead, activeTrackColor = CyanPlayhead)
                        )

                        // Gradient, Karaoke & Pill toggles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (isBangla) "গ্রেডিয়েন্ট" else "Gradient", style = MaterialTheme.typography.labelSmall, color = AmberDocumentary)
                                Switch(
                                    checked = draft.useGradient,
                                    onCheckedChange = { draft = draft.copy(useGradient = it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = AmberDocumentary)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (isBangla) "কারাওকে" else "Karaoke", style = MaterialTheme.typography.labelSmall, color = CyanPlayhead)
                                Switch(
                                    checked = draft.karaokeHighlight,
                                    onCheckedChange = { draft = draft.copy(karaokeHighlight = it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = CyanPlayhead)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (isBangla) "বক্স" else "Pill", style = MaterialTheme.typography.labelSmall, color = EmeraldAudio)
                                Switch(
                                    checked = draft.backgroundPill,
                                    onCheckedChange = { draft = draft.copy(backgroundPill = it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = EmeraldAudio)
                                )
                            }
                        }

                        // Color Swatch Strip
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PresetCatalog.textColorSwatches, key = { it }) { hex ->
                                val selectedHex = if (draft.useGradient) draft.gradientStartHex else draft.textColorHex
                                val active = (selectedHex and 0x00FFFFFFL) == (hex and 0x00FFFFFFL)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (active) 2.5.dp else 1.dp, if (active) AmberDocumentary else Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable {
                                            draft = if (draft.useGradient) {
                                                draft.copy(gradientStartHex = hex, textColorHex = hex)
                                            } else {
                                                draft.copy(textColorHex = hex)
                                            }
                                        }
                                )
                            }
                        }
                    }

                    // Bottom Action Row (48.dp touch targets)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { draft = initialCfg },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBangla) "রিসেট" else "Reset", color = TextSecondary)
                        }
                        Button(
                            onClick = { onApply(draft) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("text_studio_apply_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBangla) "সেভ ও প্রয়োগ করুন" else "Save & Apply",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTextDialogPreview(
    cfg: TextLayerConfig,
    phase: Float
) {
    val fontFamily = CustomFontManager.resolveComposeFontFamily(cfg.fontId, cfg.customFontPath)
    val mainColor = Color(cfg.textColorHex)
    val accentColor = Color(cfg.accentColorHex)
    val textAlign = when (cfg.textAlign) {
        StudioTextAlign.LEFT -> TextAlign.Start
        StudioTextAlign.CENTER -> TextAlign.Center
        StudioTextAlign.RIGHT -> TextAlign.End
    }

    val rawText = cfg.text.ifBlank { "আপনার টেক্সট এখানে লিখুন" }
    val displayText = if (cfg.liveEffect == TextLiveEffect.TYPEWRITER_CURSOR) {
        val len = ((rawText.length * phase).roundToInt()).coerceIn(1, rawText.length)
        val cursor = if (((phase * 6f).toInt() % 2) == 0) "▌" else ""
        rawText.take(len) + cursor
    } else rawText

    val flickerAlpha = when (cfg.liveEffect) {
        TextLiveEffect.NEON_FLICKER -> {
            val s = sin(phase * 18.84f)
            if (s < -0.78f) 0.52f else 1f
        }
        TextLiveEffect.PULSE_GLOW -> 0.85f + 0.15f * sin(phase * 6.283f)
        else -> 1f
    }

    val jitterX = if (cfg.liveEffect == TextLiveEffect.GLITCH_RGB && abs(sin(phase * 25.13f)) > 0.72f) {
        (sin(phase * 57f) * 4f).roundToInt()
    } else 0
    val bounceY = if (cfg.liveEffect == TextLiveEffect.WAVE_BOUNCE) {
        (sin(phase * 12.566f) * 4f).roundToInt()
    } else 0

    val previewSize = (cfg.fontSizeSp * 0.78f).coerceIn(14f, 34f).sp
    val brush = when {
        cfg.liveEffect == TextLiveEffect.SHIMMER_SWEEP -> {
            val c1 = if (cfg.useGradient) Color(cfg.gradientStartHex) else mainColor
            val c2 = if (cfg.useGradient) Color(cfg.gradientEndHex) else accentColor
            val x = phase * 320f
            Brush.linearGradient(
                colors = listOf(c1, Color.White, c2, c1),
                start = Offset(x - 140f, 0f),
                end = Offset(x + 140f, 80f)
            )
        }
        cfg.useGradient && !cfg.karaokeHighlight -> {
            Brush.linearGradient(listOf(Color(cfg.gradientStartHex), Color(cfg.gradientEndHex)))
        }
        else -> null
    }

    val annotated = if (cfg.karaokeHighlight) {
        val words = displayText.split(" ")
        val activeIdx = (words.size * phase).toInt().coerceIn(0, words.size)
        buildAnnotatedString {
            words.forEachIndexed { idx, w ->
                withStyle(
                    SpanStyle(
                        color = if (idx <= activeIdx) accentColor else mainColor.copy(alpha = 0.65f),
                        fontWeight = if (idx == activeIdx) FontWeight.Bold else FontWeight.SemiBold
                    )
                ) { append(w) }
                if (idx < words.lastIndex) append(" ")
            }
        }
    } else {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(displayText) }
        }
    }

    val effShadowRadius = when (cfg.liveEffect) {
        TextLiveEffect.PULSE_GLOW -> (cfg.shadowRadius.coerceAtLeast(10f)) * (0.85f + 0.5f * abs(sin(phase * 6.283f)))
        TextLiveEffect.NEON_FLICKER -> cfg.shadowRadius.coerceAtLeast(16f)
        else -> cfg.shadowRadius
    }
    val shadow = if (effShadowRadius > 0.2f) {
        Shadow(Color(cfg.shadowColorHex), Offset(0f, 3f), effShadowRadius)
    } else null

    val cardModifier = if (cfg.backgroundPill) {
        Modifier
            .clip(RoundedCornerShape(cfg.pillCornerDp.coerceIn(0f, 24f).dp))
            .background(Color(cfg.pillColorHex))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(cfg.pillCornerDp.coerceIn(0f, 24f).dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    } else Modifier

    Box(
        modifier = cardModifier
            .alpha(flickerAlpha)
            .offset { IntOffset(jitterX, bounceY) }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                if (cfg.liveEffect == TextLiveEffect.SHADOW_3D_POP) {
                    for (step in 3 downTo 1) {
                        Text(
                            text = displayText,
                            textAlign = textAlign,
                            maxLines = 2,
                            modifier = Modifier.offset(x = (step * 1.5f).dp, y = (step * 1.5f).dp),
                            style = TextStyle(
                                color = Color(cfg.shadowColorHex).copy(alpha = 0.85f),
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = previewSize
                            )
                        )
                    }
                }
                if (cfg.liveEffect == TextLiveEffect.GLITCH_RGB) {
                    Text(
                        text = displayText,
                        textAlign = textAlign,
                        maxLines = 2,
                        modifier = Modifier.offset(x = (-2).dp, y = (-1).dp),
                        style = TextStyle(
                            color = Color(0xCC00E5FF),
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = previewSize
                        )
                    )
                    Text(
                        text = displayText,
                        textAlign = textAlign,
                        maxLines = 2,
                        modifier = Modifier.offset(x = 2.dp, y = 1.dp),
                        style = TextStyle(
                            color = Color(0xCCFF2E93),
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = previewSize
                        )
                    )
                }
                if (cfg.strokeWidthPx > 0.2f) {
                    Text(
                        text = displayText,
                        textAlign = textAlign,
                        maxLines = 2,
                        style = TextStyle(
                            color = Color(cfg.strokeColorHex),
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = previewSize,
                            drawStyle = Stroke(width = cfg.strokeWidthPx * 1.3f, join = StrokeJoin.Round)
                        )
                    )
                }
                Text(
                    text = annotated,
                    textAlign = textAlign,
                    maxLines = 2,
                    style = if (brush != null) {
                        TextStyle(brush = brush, fontFamily = fontFamily, fontSize = previewSize, shadow = shadow)
                    } else {
                        TextStyle(color = mainColor, fontFamily = fontFamily, fontSize = previewSize, shadow = shadow)
                    }
                )
            }
            if (cfg.subtitle.isNotBlank()) {
                Text(
                    text = cfg.subtitle,
                    fontFamily = fontFamily,
                    fontSize = (cfg.fontSizeSp * 0.42f).coerceIn(10f, 16f).sp,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}
