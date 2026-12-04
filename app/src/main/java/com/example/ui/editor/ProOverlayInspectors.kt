package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ComparisonChartConfig
import com.example.domain.model.InvestigativeDocConfig
import com.example.domain.model.InvestigativeDocStyle
import com.example.domain.model.InvestigativeStyleCategory
import com.example.domain.model.InvestigativeToolType
import com.example.domain.model.PresetCatalog
import com.example.domain.model.TimelineClip
import com.example.domain.model.TransitionType
import com.example.domain.model.VfxConfig
import com.example.domain.model.VfxEffectType
import com.example.ui.theme.AmberDocumentary
import com.example.ui.theme.CyanPlayhead
import com.example.ui.theme.EmeraldAudio
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TransitionStudioInspector(
    clip: TimelineClip?,
    isBangla: Boolean,
    onUpdateClip: (String, (TimelineClip) -> TimelineClip) -> Unit,
    onApplyTransitionToAll: (TransitionType, Long, TransitionType, Long) -> Unit
) {
    if (clip == null) {
        Text(
            text = if (isBangla) "ট্রানজিশন সেট করতে টাইমলাইনে যেকোনো ক্লিপ সিলেক্ট করুন" else "Select any timeline clip to configure transitions",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        return
    }

    // Start (Entry) Transition
    Text(
        text = if (isBangla) "শুরুর ট্রানজিশন (Start / In)" else "Start Transition (In)",
        style = MaterialTheme.typography.labelMedium,
        color = AmberDocumentary,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TransitionType.entries, key = { "in_${it.name}" }) { tr ->
            FilterChip(
                selected = clip.transitionIn == tr,
                onClick = { onUpdateClip(clip.id) { it.copy(transitionIn = tr) } },
                label = { Text(if (isBangla) tr.labelBn else tr.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberDocumentary,
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextSecondary
                )
            )
        }
    }
    if (clip.transitionIn != TransitionType.NONE) {
        InspectorSlider(
            label = if (isBangla) "শুরুর সময়কাল" else "Start Duration",
            value = clip.transitionInDurationMs.toFloat(),
            range = 200f..2500f,
            valueText = "%.2fs".format(clip.transitionInDurationMs / 1000f)
        ) { ms ->
            onUpdateClip(clip.id) { it.copy(transitionInDurationMs = ms.toLong()) }
        }
    }

    // End (Exit) Transition
    Text(
        text = if (isBangla) "শেষের ট্রানজিশন (End / Out)" else "End Transition (Out)",
        style = MaterialTheme.typography.labelMedium,
        color = CyanPlayhead,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TransitionType.entries, key = { "out_${it.name}" }) { tr ->
            FilterChip(
                selected = clip.transitionOut == tr,
                onClick = { onUpdateClip(clip.id) { it.copy(transitionOut = tr) } },
                label = { Text(if (isBangla) tr.labelBn else tr.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanPlayhead,
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextSecondary
                )
            )
        }
    }
    if (clip.transitionOut != TransitionType.NONE) {
        InspectorSlider(
            label = if (isBangla) "শেষের সময়কাল" else "End Duration",
            value = clip.transitionOutDurationMs.toFloat(),
            range = 200f..2500f,
            valueText = "%.2fs".format(clip.transitionOutDurationMs / 1000f)
        ) { ms ->
            onUpdateClip(clip.id) { it.copy(transitionOutDurationMs = ms.toLong()) }
        }
    }

    Button(
        onClick = {
            onApplyTransitionToAll(
                clip.transitionIn,
                clip.transitionInDurationMs,
                clip.transitionOut,
                clip.transitionOutDurationMs
            )
        },
        colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary.copy(alpha = 0.2f), contentColor = AmberDocumentary),
        border = BorderStroke(1.dp, AmberDocumentary.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isBangla) "সব ভিডিও ক্লিপে প্রয়োগ করুন" else "Apply to All Video Clips",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VfxStudioInspector(
    clip: TimelineClip?,
    previewDraftClip: TimelineClip? = null,
    isBangla: Boolean,
    onAddVfxClip: (VfxEffectType) -> Unit,
    onPreviewVfxEffect: (VfxEffectType) -> Unit = onAddVfxClip,
    onUpdatePreviewDraft: ((TimelineClip) -> TimelineClip) -> Unit = {},
    onCommitPreviewDraft: () -> Unit = {},
    onDiscardPreviewDraft: () -> Unit = {},
    onUpdateClip: (String, (TimelineClip) -> TimelineClip) -> Unit
) {
    val activeVfxClip = clip?.takeIf { it.vfxConfig != null } ?: previewDraftClip?.takeIf { it.vfxConfig != null }
    val isPreviewMode = clip?.vfxConfig == null && previewDraftClip?.vfxConfig != null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isBangla) "হলিউড VFX লেয়ার (১২+ ইফেক্ট)" else "Hollywood VFX Layers",
            style = MaterialTheme.typography.labelMedium,
            color = CyanPlayhead,
            fontWeight = FontWeight.Bold
        )
        Surface(
            onClick = { onAddVfxClip(activeVfxClip?.vfxConfig?.effectType ?: VfxEffectType.VOLUMETRIC_GOD_RAYS) },
            color = CyanPlayhead.copy(alpha = 0.16f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.65f))
        ) {
            Text(
                text = if (isBangla) "+ নতুন VFX লেয়ার" else "+ New VFX Layer",
                style = MaterialTheme.typography.labelSmall,
                color = CyanPlayhead,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }

    if (isPreviewMode && activeVfxClip != null) {
        PreviewDraftActionBanner(
            title = activeVfxClip.title,
            isBangla = isBangla,
            onCommit = onCommitPreviewDraft,
            onDiscard = onDiscardPreviewDraft
        )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(VfxEffectType.entries.filter { it != VfxEffectType.NONE }, key = { it.name }) { effect ->
            val active = activeVfxClip?.vfxConfig?.effectType == effect
            FilterChip(
                selected = active,
                onClick = {
                    if (clip != null && clip.vfxConfig != null) {
                        onUpdateClip(clip.id) {
                            it.copy(
                                title = effect.labelBn,
                                vfxConfig = (it.vfxConfig ?: VfxConfig()).copy(effectType = effect)
                            )
                        }
                    } else {
                        onPreviewVfxEffect(effect)
                    }
                },
                label = { Text(if (isBangla) effect.labelBn else effect.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanPlayhead,
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextPrimary
                )
            )
        }
    }

    if (activeVfxClip?.vfxConfig != null) {
        val vfx = activeVfxClip.vfxConfig
        InspectorSlider(
            label = if (isBangla) "VFX তীব্রতা (Intensity)" else "VFX Intensity",
            value = vfx.intensity,
            range = 0.05f..1f,
            valueText = "${(vfx.intensity * 100).toInt()}%"
        ) { next ->
            if (isPreviewMode) {
                onUpdatePreviewDraft { it.copy(vfxConfig = vfx.copy(intensity = next)) }
            } else {
                onUpdateClip(activeVfxClip.id) { it.copy(vfxConfig = vfx.copy(intensity = next)) }
            }
        }
        InspectorSlider(
            label = if (isBangla) "VFX গতি (Speed)" else "VFX Speed",
            value = vfx.speed,
            range = 0.3f..2.5f,
            valueText = "%.1fx".format(vfx.speed)
        ) { next ->
            if (isPreviewMode) {
                onUpdatePreviewDraft { it.copy(vfxConfig = vfx.copy(speed = next)) }
            } else {
                onUpdateClip(activeVfxClip.id) { it.copy(vfxConfig = vfx.copy(speed = next)) }
            }
        }
    }
}

@Composable
private fun PreviewDraftActionBanner(
    title: String,
    isBangla: Boolean,
    onCommit: () -> Unit,
    onDiscard: () -> Unit
) {
    Surface(
        color = Color(0xFF102033),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_draft_action_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBangla) "প্রিভিউ মোড: $title" else "Previewing: $title",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPlayhead,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBangla) "টাইমলাইনে এখনো যুক্ত হয়নি — পছন্দ হলে যোগ করুন" else "Not added to timeline yet",
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onDiscard,
                color = Color(0xFF2B131C),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFFF4D6D).copy(alpha = 0.65f)),
                modifier = Modifier.testTag("preview_draft_discard_btn")
            ) {
                Text(
                    text = if (isBangla) "বাদ দিন" else "Discard",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6B86),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            Surface(
                onClick = onCommit,
                color = EmeraldAudio,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("preview_draft_commit_btn")
            ) {
                Text(
                    text = if (isBangla) "✓ যোগ করুন" else "✓ Add",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StudioObsidian,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun OverlayProInspector(
    clip: TimelineClip?,
    previewDraftClip: TimelineClip? = null,
    isBangla: Boolean,
    onAddChart: (Int) -> Unit,
    onAddInvestigativeTool: (InvestigativeToolType) -> Unit,
    onAddInvestigativeStyle: (InvestigativeDocStyle) -> Unit = {},
    onApplyInvestigativeStyle: (String, InvestigativeDocStyle) -> Unit = { _, _ -> },
    onPreviewInvestigativeStyle: (InvestigativeDocStyle) -> Unit = onAddInvestigativeStyle,
    onPreviewInvestigativeTool: (InvestigativeToolType) -> Unit = onAddInvestigativeTool,
    onUpdatePreviewDraft: ((TimelineClip) -> TimelineClip) -> Unit = {},
    onCommitPreviewDraft: () -> Unit = {},
    onDiscardPreviewDraft: () -> Unit = {},
    onOpenChartStudio: () -> Unit,
    onOpenMapStudio: () -> Unit,
    onUpdateClip: (String, (TimelineClip) -> TimelineClip) -> Unit
) {
    val activeDocClip = clip?.takeIf { it.investigativeConfig != null }
        ?: previewDraftClip?.takeIf { it.investigativeConfig != null }
    val isPreviewMode = clip?.investigativeConfig == null && previewDraftClip?.investigativeConfig != null

    var selectedCategory by remember { mutableStateOf(InvestigativeStyleCategory.ALL) }
    val filteredStyles = remember(selectedCategory) {
        if (selectedCategory == InvestigativeStyleCategory.ALL) {
            InvestigativeDocStyle.entries
        } else {
            InvestigativeDocStyle.entries.filter { it.category == selectedCategory }
        }
    }

    // Prominent Pro Studio launchers + Quick Add
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onOpenChartStudio,
            color = Color(0xFF102235),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = CyanPlayhead, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBangla) "📊 কাস্টম চার্ট স্টুডিও" else "Chart Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPlayhead,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Surface(
            onClick = onOpenMapStudio,
            color = Color(0xFF0E261E),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, EmeraldAudio.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldAudio, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBangla) "🗺️ ম্যাপ স্টুডিও" else "Map Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldAudio,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (isPreviewMode && activeDocClip != null) {
        PreviewDraftActionBanner(
            title = activeDocClip.title,
            isBangla = isBangla,
            onCommit = onCommitPreviewDraft,
            onDiscard = onDiscardPreviewDraft
        )
    }

    // 28 Modern Broadcast Investigative Documentary Styles Gallery
    Surface(
        color = Color(0xFF0D1422),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, EmeraldAudio.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBangla) "অনুসন্ধানী ব্রডকাস্ট স্টাইল (${InvestigativeDocStyle.entries.size}টি প্রো থিম)" else "Investigative Broadcast Styles (${InvestigativeDocStyle.entries.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberDocumentary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = { onAddChart(0) },
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = if (isBangla) "+ নতুন চার্ট" else "+ Chart",
                        fontSize = 10.sp,
                        color = CyanPlayhead,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Category Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(InvestigativeStyleCategory.entries, key = { it.name }) { cat ->
                    val active = selectedCategory == cat
                    FilterChip(
                        selected = active,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = if (isBangla) cat.labelBn else cat.labelEn,
                                fontSize = 10.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAudio,
                            selectedLabelColor = StudioObsidian,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.height(28.dp)
                    )
                }
            }

            // Visual Style Cards Row (28 Pro Styles — Live Preview before Adding!)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredStyles, key = { it.name }) { style ->
                    val isSelected = activeDocClip?.investigativeConfig?.stylePreset == style
                    val accentColor = Color(style.defaultAccentHex)
                    Surface(
                        onClick = {
                            if (clip?.investigativeConfig != null) {
                                onApplyInvestigativeStyle(clip.id, style)
                            } else {
                                onPreviewInvestigativeStyle(style)
                            }
                        },
                        color = if (isSelected) accentColor.copy(alpha = 0.18f) else StudioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else accentColor.copy(alpha = 0.42f)
                        ),
                        modifier = Modifier
                            .width(138.dp)
                            .testTag("investigative_style_${style.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = accentColor,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = style.defaultBadge,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioObsidian,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = if (clip?.investigativeConfig != null) {
                                        if (isSelected) "✓" else if (isBangla) "বদলান" else "Apply"
                                    } else if (isSelected) {
                                        if (isBangla) "প্রিভিউ" else "Preview"
                                    } else {
                                        if (isBangla) "দেখুন" else "Try"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                            Text(
                                text = if (isBangla) style.labelBn else style.labelEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = style.defaultHeadlineBn,
                                fontSize = 9.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (clip?.investigativeConfig != null) {
                Surface(
                    onClick = {
                        val currentStyle = clip.investigativeConfig.stylePreset
                        onAddInvestigativeStyle(currentStyle)
                    },
                    color = CyanPlayhead.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBangla) "+ এই স্টাইলের আরেকটি নতুন ক্লিপ টাইমলাইনে যুক্ত করুন" else "+ Add Another New Investigative Clip",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanPlayhead,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Quick-switch / preview pills for base Investigative Documentary Tools (never duplicates clips on tap!)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(InvestigativeToolType.entries.filter { it != InvestigativeToolType.NONE }, key = { it.name }) { tool ->
            FilterChip(
                selected = activeDocClip?.investigativeConfig?.toolType == tool,
                onClick = { onPreviewInvestigativeTool(tool) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(if (isBangla) tool.labelBn else tool.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldAudio,
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextPrimary
                )
            )
        }
    }

    // Selected Clip Specific Editor: Custom Chart
    clip?.chartConfig?.let { chart ->
        ChartConfigEditor(
            clipId = clip.id,
            chart = chart,
            isBangla = isBangla,
            onOpenChartStudio = onOpenChartStudio,
            onUpdateClip = onUpdateClip
        )
    }

    // Selected or Preview Clip Specific Editor: Investigative Doc Card
    activeDocClip?.investigativeConfig?.let { doc ->
        InvestigativeConfigEditor(
            clipId = activeDocClip.id,
            doc = doc,
            isBangla = isBangla,
            onOpenMapStudio = onOpenMapStudio,
            onUpdateClip = { _, transform ->
                if (isPreviewMode) {
                    onUpdatePreviewDraft(transform)
                } else {
                    onUpdateClip(activeDocClip.id, transform)
                }
            }
        )
    }

    // Selected Clip Specific Editor: Universal Map Animation
    clip?.mapConfig?.let { mapCfg ->
        Surface(
            color = Color(0xFF0E1D2C),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "🗺️ ${mapCfg.title} (${if (mapCfg.projectionMode == com.example.domain.map.MapProjectionMode.GLOBE_3D) "3D Globe" else "2D Map"})",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberDocumentary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBangla) {
                        "${mapCfg.regions.size} অঞ্চল · ${mapCfg.routes.size} রুট · ${mapCfg.markers.size} মার্কার · ${mapCfg.keyframes.size} কী-ফ্রেম"
                    } else {
                        "${mapCfg.regions.size} Regions · ${mapCfg.routes.size} Routes · ${mapCfg.markers.size} Markers"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Button(
                    onClick = onOpenMapStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBangla) "🗺️ ইউনিভার্সাল ম্যাপ স্টুডিও-তে এডিট করুন" else "Edit in Universal Map Studio", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChartConfigEditor(
    clipId: String,
    chart: ComparisonChartConfig,
    isBangla: Boolean,
    onOpenChartStudio: () -> Unit,
    onUpdateClip: (String, (TimelineClip) -> TimelineClip) -> Unit
) {
    var selectedBarIdx by remember(clipId) { mutableIntStateOf(0) }
    val safeCount = chart.barCount.coerceIn(0, 100)
    val safeBars = chart.bars.take(safeCount)

    OutlinedTextField(
        value = chart.title,
        onValueChange = { t -> onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(title = t)) } },
        label = { Text(if (isBangla) "চার্ট শিরোনাম" else "Chart Title") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
        modifier = Modifier.fillMaxWidth()
    )

    // Graph Visualization Style Switcher
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(com.example.domain.model.ChartVisualStyle.entries, key = { it.name }) { visualStyle ->
            val active = chart.chartStyle == visualStyle
            FilterChip(
                selected = active,
                onClick = {
                    onUpdateClip(clipId) {
                        it.copy(
                            chartConfig = chart.copy(
                                chartStyle = visualStyle,
                                isHorizontal = when (visualStyle) {
                                    com.example.domain.model.ChartVisualStyle.HORIZONTAL_BAR -> true
                                    com.example.domain.model.ChartVisualStyle.VERTICAL_BAR -> false
                                    else -> chart.isHorizontal
                                }
                            )
                        )
                    }
                },
                label = { Text(if (isBangla) visualStyle.labelBn else visualStyle.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanPlayhead,
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextSecondary
                )
            )
        }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(com.example.domain.model.ChartPaletteTheme.entries, key = { it.name }) { theme ->
            val active = chart.paletteTheme == theme
            FilterChip(
                selected = active,
                onClick = {
                    val recolored = safeBars.mapIndexed { idx, item ->
                        item.copy(colorHex = theme.colors[idx % theme.colors.size])
                    }
                    onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(paletteTheme = theme, bars = recolored)) }
                },
                label = { Text(if (isBangla) theme.labelBn else theme.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(theme.colors.first()),
                    selectedLabelColor = StudioObsidian,
                    labelColor = TextSecondary
                )
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                if (safeBars.size < 100) {
                    val idx = safeBars.size + 1
                    val palette = chart.paletteTheme.colors
                    val added = safeBars + com.example.domain.model.ChartBarItem(
                        label = if (isBangla) "ডেটা $idx" else "Item $idx",
                        value = 50f,
                        colorHex = palette[(idx - 1) % palette.size]
                    )
                    onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(barCount = added.size, bars = added)) }
                    selectedBarIdx = added.lastIndex
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1.2f)
        ) {
            Text(if (isBangla) "+ ১টি ডেটা যোগ (${safeBars.size})" else "+ Add Item (${safeBars.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = {
                onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(barCount = 0, bars = emptyList())) }
            },
            border = BorderStroke(1.dp, Color(0xFFFF4D6D).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(0.8f)
        ) {
            Text(if (isBangla) "সব মুছুন (০)" else "Clear (0)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF4D6D))
        }
    }

    val clampedIdx = selectedBarIdx.coerceIn(0, (safeBars.size - 1).coerceAtLeast(0))
    val activeBar = safeBars.getOrNull(clampedIdx)
    if (activeBar != null) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((0 until safeBars.size).toList()) { idx ->
                FilterChip(
                    selected = clampedIdx == idx,
                    onClick = { selectedBarIdx = idx },
                    label = { Text("#${idx + 1}", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = activeBar.label,
                onValueChange = { lbl ->
                    val updated = safeBars.toMutableList()
                    updated[clampedIdx] = activeBar.copy(label = lbl)
                    onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(bars = updated, barCount = updated.size)) }
                },
                label = { Text(if (isBangla) "আইটেম #${clampedIdx + 1} নাম" else "Label") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }
        InspectorSlider(
            label = if (isBangla) "মান (${activeBar.label})" else "Value",
            value = activeBar.value,
            range = 1f..1000f,
            valueText = "${activeBar.value.toInt()}${chart.unitSuffix}"
        ) { v ->
            val updated = safeBars.toMutableList()
            updated[clampedIdx] = activeBar.copy(value = v)
            onUpdateClip(clipId) { it.copy(chartConfig = chart.copy(bars = updated, barCount = updated.size)) }
        }
    }

    Button(
        onClick = onOpenChartStudio,
        colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (isBangla) "ফুল-স্ক্রিন চার্ট ও গ্রাফ স্টুডিও খুলুন" else "Open Full Chart Studio", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InvestigativeConfigEditor(
    clipId: String,
    doc: InvestigativeDocConfig,
    isBangla: Boolean,
    onOpenMapStudio: () -> Unit,
    onUpdateClip: (String, (TimelineClip) -> TimelineClip) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = doc.badgeTag,
            onValueChange = { tag -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(badgeTag = tag.take(24))) } },
            label = { Text(if (isBangla) "ব্যাজ ট্যাগ" else "Badge Tag") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.weight(0.9f)
        )
        OutlinedTextField(
            value = doc.sourceCitation,
            onValueChange = { src -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(sourceCitation = src)) } },
            label = { Text(if (isBangla) "সূত্র / রেফারেন্স" else "Source / Citation") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.weight(1.3f)
        )
    }

    OutlinedTextField(
        value = doc.headline,
        onValueChange = { h -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(headline = h)) } },
        label = { Text(if (isBangla) "নথি শিরোনাম" else "Document Headline") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAudio, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
        modifier = Modifier.fillMaxWidth()
    )

    // Accent color picker swatches for all 28 styles
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Text(
                text = if (isBangla) "থিম রঙ:" else "Accent:",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        items(PresetCatalog.textColorSwatches, key = { it }) { hex ->
            val selected = (doc.accentHex and 0x00FFFFFFL) == (hex and 0x00FFFFFFL)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else StudioBorder, CircleShape)
                    .clickable { onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(accentHex = hex)) } }
            )
        }
    }

    if (doc.toolType == InvestigativeToolType.MAP_RADAR_ROUTE || doc.stylePreset == InvestigativeDocStyle.SATELLITE_MAP_RADAR_PRO) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(com.example.domain.model.MapRadarStyle.entries, key = { it.name }) { style ->
                FilterChip(
                    selected = doc.mapStyle == style,
                    onClick = { onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(mapStyle = style)) } },
                    label = { Text(if (isBangla) style.labelBn else style.labelEn, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(style.routeHex),
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextSecondary
                    )
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = doc.pointALabel,
                onValueChange = { a -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(pointALabel = a)) } },
                label = { Text(if (isBangla) "শুরু (A)" else "From") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = doc.pointBLabel,
                onValueChange = { b -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(pointBLabel = b)) } },
                label = { Text(if (isBangla) "গন্তব্য (B)" else "To") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = doc.distanceLabel,
            onValueChange = { d -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(distanceLabel = d)) } },
            label = { Text(if (isBangla) "দূরত্ব ব্যাজ" else "Distance Badge") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAudio, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = onOpenMapStudio,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAudio, contentColor = StudioObsidian),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBangla) "ম্যাপে ট্যাপ করে A/B/C রুট সাজান" else "Open Interactive Map Studio", fontWeight = FontWeight.Bold)
        }
    }

    if (doc.toolType == InvestigativeToolType.STAT_YEAR_COUNTER || doc.stylePreset.supportsCounter) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = doc.counterStart.toString(),
                onValueChange = { s ->
                    s.toIntOrNull()?.let { n -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(counterStart = n)) } }
                },
                label = { Text(if (isBangla) "শুরু সংখ্যা/সাল" else "Start") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = doc.counterEnd.toString(),
                onValueChange = { e ->
                    e.toIntOrNull()?.let { n -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(counterEnd = n)) } }
                },
                label = { Text(if (isBangla) "শেষ সংখ্যা/সাল" else "End") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = doc.counterPrefix,
                onValueChange = { p -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(counterPrefix = p.take(6))) } },
                label = { Text(if (isBangla) "প্রিফিক্স (৳/$)" else "Prefix") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = doc.counterSuffix,
                onValueChange = { s -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(counterSuffix = s.take(12))) } },
                label = { Text(if (isBangla) "সাফিক্স (%/সাল/কোটি)" else "Suffix") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }
    }

    OutlinedTextField(
        value = doc.bodyText,
        onValueChange = { b -> onUpdateClip(clipId) { it.copy(investigativeConfig = doc.copy(bodyText = b)) } },
        label = { Text(if (isBangla) "হাইলাইট / নথির লেখা" else "Highlight / Evidence Body") },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAudio, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun InspectorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = AmberDocumentary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberDocumentary,
                activeTrackColor = AmberDocumentary,
                inactiveTrackColor = StudioObsidian
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}
