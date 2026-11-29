package com.example.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.map.MapCameraEasing
import com.example.domain.map.MapCameraKeyframe
import com.example.domain.map.MapLatLon
import com.example.domain.map.MapPresetCatalog
import com.example.domain.map.MapPresetCategory
import com.example.domain.map.MapProjectionMode
import com.example.domain.map.MapRegionLayer
import com.example.domain.map.MapRegionRevealStyle
import com.example.domain.map.MapRouteLayer
import com.example.domain.map.MapRouteStyle
import com.example.domain.map.MapRouteTipIcon
import com.example.domain.map.MapThemeStyle
import com.example.domain.map.UniversalMapConfig
import com.example.domain.map.WorldCartographyData
import com.example.ui.theme.AmberDocumentary
import com.example.ui.theme.CyanPlayhead
import com.example.ui.theme.EmeraldAudio
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun MapPresetsTab(
    isBangla: Boolean,
    onApplyPreset: (UniversalMapConfig) -> Unit
) {
    var selectedCat by remember { mutableStateOf<MapPresetCategory?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isBangla) "সিনেমাটিক ম্যাপ অ্যানিমেশন প্রিসেট" else "Documentary Map Presets",
            style = MaterialTheme.typography.labelLarge,
            color = AmberDocumentary,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text(if (isBangla) "সব" else "All", fontSize = 11.sp) }
                )
            }
            items(MapPresetCategory.entries, key = { it.name }) { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(if (isBangla) cat.labelBn else cat.labelEn, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberDocumentary,
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        val filtered = remember(selectedCat) {
            if (selectedCat == null) MapPresetCatalog.presets
            else MapPresetCatalog.presets.filter { it.category == selectedCat }
        }
        filtered.forEach { preset ->
            Surface(
                onClick = { onApplyPreset(preset.config) },
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, null, tint = AmberDocumentary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isBangla) preset.titleBn else preset.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = preset.descriptionBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = CyanPlayhead.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (preset.config.projectionMode == MapProjectionMode.GLOBE_3D) "3D" else "2D",
                            color = CyanPlayhead,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapCameraTab(
    draft: UniversalMapConfig,
    scrubFrac: Float,
    liveLat: Float,
    liveLon: Float,
    liveZoom: Float,
    liveRot: Float,
    liveTilt: Float,
    isBangla: Boolean,
    onUpdateLiveView: (lat: Float, lon: Float, zoom: Float, rot: Float, tilt: Float) -> Unit,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onUpdateDraft(draft.copy(title = it)) },
                label = { Text(if (isBangla) "শিরোনাম" else "Map Title", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1.2f)
            )
            OutlinedTextField(
                value = draft.subtitle,
                onValueChange = { onUpdateDraft(draft.copy(subtitle = it)) },
                label = { Text(if (isBangla) "উপ-শিরোনাম" else "Subtitle", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }

        // 2D vs 3D Globe + Theme Styles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MapProjectionMode.entries.forEach { mode ->
                val sel = draft.projectionMode == mode
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateDraft(draft.copy(projectionMode = mode)) },
                    leadingIcon = { Icon(if (mode == MapProjectionMode.GLOBE_3D) Icons.Default.Public else Icons.Default.Explore, null, modifier = Modifier.size(15.dp)) },
                    label = { Text(if (isBangla) mode.labelBn else mode.labelEn, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanPlayhead,
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = if (isBangla) "ম্যাপ থিম ও ডিজাইন" else "Map Style Theme",
            style = MaterialTheme.typography.labelMedium,
            color = AmberDocumentary,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(MapThemeStyle.entries, key = { it.name }) { st ->
                FilterChip(
                    selected = draft.themeStyle == st,
                    onClick = { onUpdateDraft(draft.copy(themeStyle = st)) },
                    label = { Text(if (isBangla) st.labelBn else st.labelEn, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(st.accentHex),
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        // Camera Presets (Strictly Smooth EASE_IN_OUT — no unwanted zoom-out!)
        Text(
            text = if (isBangla) "কুইক ক্যামেরা অ্যানিমেশন প্রিসেট" else "Camera Path Presets",
            style = MaterialTheme.typography.labelMedium,
            color = CyanPlayhead,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateDraft(
                            draft.copy(
                                keyframes = listOf(
                                    MapCameraKeyframe("cz1", "দূর", 0f, liveLat, liveLon, 1.2f, 0f, 0f, MapCameraEasing.EASE_IN_OUT),
                                    MapCameraKeyframe("cz2", "ফোকাস জুম", 0.85f, liveLat, liveLon, 5.4f, 0f, 18f, MapCameraEasing.EASE_IN_OUT)
                                )
                            )
                        )
                    },
                    label = { Text(if (isBangla) "সিনেম্যাটিক জুম" else "Cinematic Zoom", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateDraft(
                            draft.copy(
                                projectionMode = MapProjectionMode.GLOBE_3D,
                                keyframes = listOf(
                                    MapCameraKeyframe("orb1", "পশ্চিম", 0f, 24f, liveLon - 55f, 1.5f, 0f, 8f, MapCameraEasing.LINEAR),
                                    MapCameraKeyframe("orb2", "অরবিট", 1f, 24f, liveLon + 65f, 1.7f, 0f, 14f, MapCameraEasing.EASE_IN_OUT)
                                )
                            )
                        )
                    },
                    label = { Text(if (isBangla) "৩ডি গ্লোব রোটেট" else "3D Orbit", fontSize = 11.sp) }
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateDraft(
                            draft.copy(
                                keyframes = listOf(
                                    MapCameraKeyframe("pan1", "বাম", 0f, liveLat, liveLon - 18f, 3.2f, -4f, 15f, MapCameraEasing.EASE_IN_OUT),
                                    MapCameraKeyframe("pan2", "ডান প্যান", 1f, liveLat, liveLon + 18f, 3.4f, 4f, 20f, MapCameraEasing.EASE_IN_OUT)
                                )
                            )
                        )
                    },
                    label = { Text(if (isBangla) "ক্যামেরা প্যান ও টিল্ট" else "Pan & Tilt", fontSize = 11.sp) }
                )
            }
        }

        // Direct Camera Sliders & Unlimited Duration (up to 60 min / 3600s)
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = if (isBangla) "ক্যামেরা পজিশন, জুম, রোটেট ও টিল্ট" else "Camera Transform",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberDocumentary,
                    fontWeight = FontWeight.Bold
                )
                MapCompactSlider("জুম (Zoom)", liveZoom, 0.8f..12f, "%.1fx".format(liveZoom)) {
                    onUpdateLiveView(liveLat, liveLon, it, liveRot, liveTilt)
                }
                MapCompactSlider("রোটেট (Rotate)", liveRot, -180f..180f, "${liveRot.toInt()}°") {
                    onUpdateLiveView(liveLat, liveLon, liveZoom, it, liveTilt)
                }
                MapCompactSlider("টিল্ট (3D Tilt)", liveTilt, 0f..60f, "${liveTilt.toInt()}°") {
                    onUpdateLiveView(liveLat, liveLon, liveZoom, liveRot, it)
                }

                val durSec = (draft.durationMs / 1000f).coerceIn(2f, 3600f)
                val maxSliderSec = if (durSec > 300f) 3600f else 300f
                MapCompactSlider(
                    if (isBangla) "ডিউরেশন (Duration)" else "Duration",
                    durSec,
                    2f..maxSliderSec,
                    formatMapSec(durSec)
                ) {
                    onUpdateDraft(draft.copy(durationMs = (it * 1000L).toLong()))
                }
                // Instant duration presets & extend buttons (up to 60m)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val quickDurs = listOf(
                        8L to "8s", 15L to "15s", 30L to "30s", 60L to "1m",
                        180L to "3m", 300L to "5m", 600L to "10m", 1800L to "30m"
                    )
                    items(quickDurs, key = { it.first }) { (sec, lbl) ->
                        val targetMs = sec * 1000L
                        FilterChip(
                            selected = kotlin.math.abs(draft.durationMs - targetMs) < 900L,
                            onClick = { onUpdateDraft(draft.copy(durationMs = targetMs)) },
                            label = { Text(lbl, fontSize = 10.sp) },
                            modifier = Modifier.height(26.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                val next = (draft.durationMs + 60_000L).coerceAtMost(3_600_000L)
                                onUpdateDraft(draft.copy(durationMs = next))
                            },
                            label = { Text("+১মি", fontSize = 10.sp, color = EmeraldAudio) },
                            modifier = Modifier.height(26.dp)
                        )
                    }
                }

                MapCompactSlider("স্পিড (Speed)", draft.speedMultiplier, 0.25f..2.5f, "%.2fx".format(draft.speedMultiplier)) {
                    onUpdateDraft(draft.copy(speedMultiplier = it))
                }
            }
        }

        // Keyframes list
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBangla) "ক্যামেরা কী-ফ্রেম পাথ (${draft.keyframes.size})" else "Camera Keyframes (${draft.keyframes.size})",
                style = MaterialTheme.typography.labelMedium,
                color = CyanPlayhead,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = {
                    val newKf = MapCameraKeyframe(
                        label = "KF@${(scrubFrac * 100).toInt()}%",
                        timeFraction = scrubFrac.coerceIn(0f, 1f),
                        centerLat = liveLat,
                        centerLon = liveLon,
                        zoom = liveZoom,
                        rotationDeg = liveRot,
                        tiltDeg = liveTilt,
                        easing = MapCameraEasing.EASE_IN_OUT
                    )
                    val merged = (draft.keyframes.filterNot { kotlin.math.abs(it.timeFraction - scrubFrac) < 0.04f } + newKf)
                        .sortedBy { it.timeFraction }
                    onUpdateDraft(draft.copy(keyframes = merged))
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(if (isBangla) "কী-ফ্রেম যোগ" else "+ Keyframe", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        draft.keyframes.sortedBy { it.timeFraction }.forEachIndexed { idx, kf ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${idx + 1} ${kf.label} (${(kf.timeFraction * 100).toInt()}%) · ${"%.1f".format(kf.zoom)}x",
                        fontSize = 11.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Lat ${"%.1f".format(kf.centerLat)}°, Lon ${"%.1f".format(kf.centerLon)}° · ${kf.easing.labelBn}",
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                }
                Surface(
                    onClick = {
                        val nextEasing = MapCameraEasing.entries[(kf.easing.ordinal + 1) % MapCameraEasing.entries.size]
                        val updated = draft.keyframes.map { if (it.id == kf.id) it.copy(easing = nextEasing) else it }
                        onUpdateDraft(draft.copy(keyframes = updated))
                    },
                    color = Color(0xFF132238),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(kf.easing.name.take(5), fontSize = 9.sp, color = CyanPlayhead, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                }
                if (draft.keyframes.size > 1) {
                    IconButton(
                        onClick = { onUpdateDraft(draft.copy(keyframes = draft.keyframes.filterNot { it.id == kf.id })) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, "Remove Keyframe", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Documentary & Educational HUD Toggles
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isBangla) "ডকুমেন্টারি ও শিক্ষামূলক HUD" else "Documentary & Educational HUD",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldAudio,
                    fontWeight = FontWeight.Bold
                )
                MapCompactSwitch(if (isBangla) "ফোকাস স্পটলাইট (বাকি বিশ্ব হালকা ডার্ক)" else "Focus Spotlight Dimming", draft.focusSpotlightDim) {
                    onUpdateDraft(draft.copy(focusSpotlightDim = it))
                }
                MapCompactSwitch(if (isBangla) "রঙ পরিচিতি বক্স (Legend Box)" else "Auto Legend Box", draft.showLegendBox) {
                    onUpdateDraft(draft.copy(showLegendBox = it))
                }
                MapCompactSwitch(if (isBangla) "ইতিহাস সাল কাউন্টার (Year HUD)" else "Historical Year Counter", draft.showHistoricalYearHud) {
                    onUpdateDraft(draft.copy(showHistoricalYearHud = it))
                }
                if (draft.showHistoricalYearHud) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("শুরু সাল: ${draft.startYear}", fontSize = 11.sp, color = AmberDocumentary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { onUpdateDraft(draft.copy(startYear = draft.startYear - 50)) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(26.dp)) { Text("-50", fontSize = 10.sp) }
                            OutlinedButton(onClick = { onUpdateDraft(draft.copy(startYear = draft.startYear + 50)) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(26.dp)) { Text("+50", fontSize = 10.sp) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("শেষ সাল: ${draft.endYear}", fontSize = 11.sp, color = CyanPlayhead, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { onUpdateDraft(draft.copy(endYear = draft.endYear - 50)) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(26.dp)) { Text("-50", fontSize = 10.sp) }
                            OutlinedButton(onClick = { onUpdateDraft(draft.copy(endYear = draft.endYear + 50)) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp), modifier = Modifier.height(26.dp)) { Text("+50", fontSize = 10.sp) }
                        }
                    }
                }
                MapCompactSwitch(if (isBangla) "অক্ষাংশ/দ্রাঘিমাংশ গ্রিড" else "Lat/Lon Grid", draft.showGraticuleGrid) {
                    onUpdateDraft(draft.copy(showGraticuleGrid = it))
                }
                MapCompactSwitch(if (isBangla) "দেশের সীমানা ও নাম" else "Country Borders & Names", draft.showCountryBorders) {
                    onUpdateDraft(draft.copy(showCountryBorders = it, showCountryNames = it))
                }
                MapCompactSwitch(if (isBangla) "কোর্ডিনেট, কম্পাস ও স্কেলবার" else "Coordinates & Compass HUD", draft.showCoordinatesHud) {
                    onUpdateDraft(draft.copy(showCoordinatesHud = it, showCompassRose = it, showScaleBar = it))
                }
            }
        }
    }
}

@Composable
internal fun MapRegionsTab(
    draft: UniversalMapConfig,
    isBangla: Boolean,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterCat by remember { mutableIntStateOf(0) } // 0=All, 1=BD Divs, 2=Countries, 3=Historical
    val totalSec = (draft.durationMs / 1000f).coerceAtLeast(1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isBangla) "দেশ, বাংলাদেশ বিভাগ, ও ঐতিহাসিক সাম্রাজ্য (${WorldCartographyData.selectableRegions.size}+)" else "Countries, Divisions & Empires (${WorldCartographyData.selectableRegions.size}+)",
            style = MaterialTheme.typography.labelLarge,
            color = AmberDocumentary,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val cats = listOf(
                0 to (if (isBangla) "সব" else "All"),
                1 to (if (isBangla) "বাংলাদেশ বিভাগ" else "BD Divisions"),
                2 to (if (isBangla) "বিশ্বের দেশ" else "Countries"),
                3 to (if (isBangla) "ঐতিহাসিক সাম্রাজ্য" else "Historical")
            )
            items(cats, key = { it.first }) { (idx, lbl) ->
                FilterChip(
                    selected = filterCat == idx,
                    onClick = { filterCat = idx },
                    label = { Text(lbl, fontSize = 10.sp) },
                    modifier = Modifier.height(28.dp)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = CyanPlayhead, modifier = Modifier.size(16.dp)) },
            placeholder = { Text(if (isBangla) "দেশ, বিভাগ বা সাম্রাজ্য খুঁজুন (উদা: ঢাকা, ব্রাজিল, তুরস্ক)..." else "Search 175+ regions...", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth()
        )

        val candidates = remember(searchQuery, filterCat) {
            WorldCartographyData.selectableRegions.filter { reg ->
                val catOk = when (filterCat) {
                    1 -> reg.id.startsWith("div_") || reg.id == "bgd"
                    2 -> !reg.isHistorical && !reg.id.startsWith("div_")
                    3 -> reg.isHistorical
                    else -> true
                }
                val qOk = searchQuery.isBlank() || reg.nameBn.contains(searchQuery, true) || reg.nameEn.contains(searchQuery, true)
                catOk && qOk
            }.take(30)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(candidates, key = { it.id }) { reg ->
                val already = draft.regions.any { it.regionId == reg.id }
                FilterChip(
                    selected = already,
                    onClick = {
                        if (!already) {
                            val newReg = MapRegionLayer(
                                regionId = reg.id,
                                customLabel = reg.nameBn,
                                fillColorHex = if (reg.isHistorical) 0xFFD97706L else 0xFF10B981L,
                                borderColorHex = 0xFFFFB300L,
                                borderDrawAnimated = true,
                                territoryExpansion = reg.isHistorical,
                                revealStyle = if (reg.isHistorical) MapRegionRevealStyle.TERRITORY_EXPAND else MapRegionRevealStyle.BORDER_THEN_FILL
                            )
                            onUpdateDraft(draft.copy(regions = draft.regions + newReg))
                        }
                    },
                    label = { Text("+ ${if (isBangla) reg.nameBn else reg.nameEn}", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAudio,
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        if (draft.regions.size >= 2) {
            OutlinedButton(
                onClick = {
                    val count = draft.regions.size
                    val staggered = draft.regions.mapIndexed { idx, r ->
                        val sf = (idx.toFloat() / count.toFloat()).coerceIn(0f, 0.9f)
                        r.copy(startFrac = sf, endFrac = 1.0f)
                    }
                    onUpdateDraft(draft.copy(regions = staggered))
                },
                border = BorderStroke(1.dp, EmeraldAudio),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth().height(32.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = EmeraldAudio, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (isBangla) "ধাপে ধাপে সাজান (Auto-Stagger: ১ ➔ ২ ➔ ৩)" else "Auto-Stagger Regions Sequentially", fontSize = 11.sp, color = EmeraldAudio)
            }
        }

        draft.regions.forEach { reg ->
            val def = WorldCartographyData.selectableRegions.firstOrNull { it.id == reg.regionId }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(reg.borderColorHex).copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = def?.nameBn ?: reg.regionId,
                            color = AmberDocumentary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        IconButton(
                            onClick = { onUpdateDraft(draft.copy(regions = draft.regions.filterNot { it.id == reg.id })) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, "Delete Region", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedTextField(
                        value = reg.customLabel,
                        onValueChange = { lbl ->
                            onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == reg.id) it.copy(customLabel = lbl) else it }))
                        },
                        label = { Text(if (isBangla) "কাস্টম নাম" else "Label", fontSize = 10.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MapRegionRevealStyle.entries, key = { it.name }) { rs ->
                            FilterChip(
                                selected = reg.revealStyle == rs,
                                onClick = {
                                    onUpdateDraft(draft.copy(regions = draft.regions.map {
                                        if (it.id == reg.id) it.copy(revealStyle = rs, territoryExpansion = rs == MapRegionRevealStyle.TERRITORY_EXPAND) else it
                                    }))
                                },
                                label = { Text(if (isBangla) rs.labelBn else rs.labelEn, fontSize = 10.sp) },
                                modifier = Modifier.height(26.dp)
                            )
                        }
                    }
                    MapColorSwatchRow(selectedHex = reg.fillColorHex) { hex ->
                        onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == reg.id) it.copy(fillColorHex = hex, borderColorHex = hex) else it }))
                    }
                    MapCompactSlider(if (isBangla) "রঙের স্বচ্ছতা" else "Opacity", reg.fillOpacity, 0.1f..0.85f, "${(reg.fillOpacity * 100).toInt()}%") { op ->
                        onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == reg.id) it.copy(fillOpacity = op) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শুরু সময়" else "Start Time", reg.startFrac, 0f..0.95f, formatMapSec(reg.startFrac * totalSec)) { sf ->
                        onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == reg.id) it.copy(startFrac = sf, endFrac = maxOf(sf + 0.05f, it.endFrac)) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শেষ সময়" else "End Time", reg.endFrac, 0.05f..1f, formatMapSec(reg.endFrac * totalSec)) { ef ->
                        onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == reg.id) it.copy(endFrac = maxOf(it.startFrac + 0.05f, ef)) else it }))
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapRoutesTab(
    draft: UniversalMapConfig,
    selectedRouteId: String?,
    isBangla: Boolean,
    onSelectRouteForTap: (String) -> Unit,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    val totalSec = (draft.durationMs / 1000f).coerceAtLeast(1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBangla) "অ্যানিমেটেড রুট, যুদ্ধ ও বাণিজ্য পথ" else "Animated Routes & Frontlines",
                style = MaterialTheme.typography.labelLarge,
                color = CyanPlayhead,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = {
                    val newRt = MapRouteLayer(
                        name = if (isBangla) "রুট ${draft.routes.size + 1}" else "Route ${draft.routes.size + 1}",
                        waypoints = listOf(MapLatLon(23.81f, 90.41f), MapLatLon(22.35f, 91.78f)),
                        routeStyle = MapRouteStyle.ARMY_ADVANCE,
                        tipIcon = MapRouteTipIcon.ARROW,
                        colorHex = 0xFFFFB300L
                    )
                    onUpdateDraft(draft.copy(routes = draft.routes + newRt))
                    onSelectRouteForTap(newRt.id)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(if (isBangla) "নতুন রুট" else "+ Route", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (draft.routes.size >= 2) {
            OutlinedButton(
                onClick = {
                    val count = draft.routes.size
                    val staggered = draft.routes.mapIndexed { idx, rt ->
                        val sf = (idx.toFloat() / count.toFloat()).coerceIn(0f, 0.85f)
                        val ef = ((idx + 1.2f) / count.toFloat()).coerceIn(sf + 0.1f, 1.0f)
                        rt.copy(startFrac = sf, endFrac = ef)
                    }
                    onUpdateDraft(draft.copy(routes = staggered))
                },
                border = BorderStroke(1.dp, CyanPlayhead),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth().height(32.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = CyanPlayhead, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (isBangla) "ধাপে ধাপে রুট চালান (Auto-Stagger)" else "Auto-Stagger Routes", fontSize = 11.sp, color = CyanPlayhead)
            }
        }

        draft.routes.forEach { rt ->
            val isTarget = selectedRouteId == rt.id
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (isTarget) 1.5.dp else 1.dp, Color(rt.colorHex).copy(alpha = if (isTarget) 0.9f else 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Route, null, tint = Color(rt.colorHex), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("${rt.name} (${rt.waypoints.size} পয়েন্ট)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onSelectRouteForTap(rt.id) },
                            border = BorderStroke(1.dp, if (isTarget) AmberDocumentary else StudioBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text(if (isTarget) "ম্যাপে ট্যাপ চালু" else "ম্যাপে পয়েন্ট যোগ", fontSize = 9.sp, color = if (isTarget) AmberDocumentary else CyanPlayhead)
                        }
                        IconButton(
                            onClick = { onUpdateDraft(draft.copy(routes = draft.routes.filterNot { it.id == rt.id })) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, "Delete Route", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedTextField(
                        value = rt.name,
                        onValueChange = { n ->
                            onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(name = n) else it }))
                        },
                        label = { Text(if (isBangla) "রুটের নাম" else "Route Name", fontSize = 10.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MapRouteStyle.entries, key = { it.name }) { st ->
                            FilterChip(
                                selected = rt.routeStyle == st,
                                onClick = {
                                    onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(routeStyle = st) else it }))
                                },
                                label = { Text(if (isBangla) st.labelBn else st.labelEn, fontSize = 10.sp) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MapRouteTipIcon.entries, key = { it.name }) { ic ->
                            FilterChip(
                                selected = rt.tipIcon == ic,
                                onClick = {
                                    onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(tipIcon = ic) else it }))
                                },
                                label = { Text(if (isBangla) ic.labelBn else ic.labelEn, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AmberDocumentary, selectedLabelColor = StudioObsidian, labelColor = TextSecondary)
                            )
                        }
                    }

                    MapColorSwatchRow(selectedHex = rt.colorHex) { hex ->
                        onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(colorHex = hex) else it }))
                    }

                    MapCompactSlider(if (isBangla) "শুরু সময়" else "Start", rt.startFrac, 0f..0.90f, formatMapSec(rt.startFrac * totalSec)) { sf ->
                        onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(startFrac = sf, endFrac = maxOf(sf + 0.08f, it.endFrac)) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শেষ সময়" else "End", rt.endFrac, 0.10f..1f, formatMapSec(rt.endFrac * totalSec)) { ef ->
                        onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(endFrac = maxOf(it.startFrac + 0.08f, ef)) else it }))
                    }
                    if (rt.waypoints.size > 2) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(waypoints = it.waypoints.dropLast(1)) else it }))
                            },
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth().height(30.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(if (isBangla) "শেষ ওয়েপয়েন্ট মুছুন" else "Remove Last Waypoint", fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
