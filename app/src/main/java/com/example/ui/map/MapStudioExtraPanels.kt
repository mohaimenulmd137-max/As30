package com.example.ui.map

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.map.MapEducationalCard
import com.example.domain.map.MapMarkerLayer
import com.example.domain.map.MapMarkerType
import com.example.domain.map.MapTextLayer
import com.example.domain.map.UniversalMapConfig
import com.example.domain.map.WorldCartographyData
import com.example.ui.theme.AmberDocumentary
import com.example.ui.theme.CyanPlayhead
import com.example.ui.theme.EmeraldAudio
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

internal val mapColorSwatches = listOf(
    0xFFFFB300L, 0xFF00E5FFL, 0xFF2CE59BL, 0xFFFF4D6DL,
    0xFFF97316L, 0xFF38BDF8L, 0xFFA855F7L, 0xFFEF4444L,
    0xFFFACC15L, 0xFFFFFFFFL
)

internal fun formatMapSec(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    return if (total >= 60) {
        val m = total / 60
        val s = total % 60
        "${m}m ${"%02d".format(s)}s"
    } else {
        "${"%.1f".format(sec)}s"
    }
}

@Composable
internal fun MapMarkersAndTextTab(
    draft: UniversalMapConfig,
    isBangla: Boolean,
    onFocusCamera: (Float, Float) -> Unit,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    var cityQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(MapMarkerType.PIN) }
    var customPlaceName by remember { mutableStateOf("") }
    var customLatText by remember { mutableStateOf("23.81") }
    var customLonText by remember { mutableStateOf("90.41") }
    val totalSec = (draft.durationMs / 1000f).coerceAtLeast(1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isBangla) "শহর খুঁজুন, মার্কার, দুর্যোগ, তথ্য কার্ড ও টেক্সট" else "Cities, Markers, Cards & Labels",
            style = MaterialTheme.typography.labelLarge,
            color = EmeraldAudio,
            fontWeight = FontWeight.Bold
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(MapMarkerType.entries, key = { it.name }) { mt ->
                FilterChip(
                    selected = selectedType == mt,
                    onClick = { selectedType = mt },
                    label = { Text(if (isBangla) mt.labelBn else mt.labelEn, fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAudio,
                        selectedLabelColor = StudioObsidian,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        // Global City Search across 175+ locations
        OutlinedTextField(
            value = cityQuery,
            onValueChange = { cityQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = CyanPlayhead, modifier = Modifier.size(16.dp)) },
            placeholder = {
                Text(
                    if (isBangla) "বিশ্বের ১৭৫+ শহর/স্থানে খুঁজুন (ঢাকা, লন্ডন, সুয়েজ...)" else "Search 175+ world cities & landmarks...",
                    fontSize = 12.sp
                )
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanPlayhead,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        val matchedCities = remember(cityQuery) {
            WorldCartographyData.searchableCities.filter {
                cityQuery.isBlank() || it.nameBn.contains(cityQuery, true) || it.nameEn.contains(cityQuery, true) || it.countryBn.contains(cityQuery, true)
            }.take(24)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(matchedCities, key = { it.id }) { city ->
                FilterChip(
                    selected = false,
                    onClick = {
                        val color = when (selectedType) {
                            MapMarkerType.CYCLONE -> 0xFFF97316L
                            MapMarkerType.FLOOD -> 0xFF38BDF8L
                            MapMarkerType.EARTHQUAKE -> 0xFFFACC15L
                            MapMarkerType.FIRE, MapMarkerType.HEATMAP_NODE -> 0xFFFF3B30L
                            MapMarkerType.BATTLE_CLASH, MapMarkerType.ARMY_BASE -> 0xFFFF4D6DL
                            else -> 0xFFFFB300L
                        }
                        val mk = MapMarkerLayer(
                            label = if (isBangla) city.nameBn else city.nameEn,
                            subtitle = city.countryBn,
                            lat = city.lat,
                            lon = city.lon,
                            markerType = selectedType,
                            colorHex = color,
                            sizeScale = if (selectedType == MapMarkerType.HEATMAP_NODE || selectedType == MapMarkerType.CYCLONE) 1.35f else 1.0f
                        )
                        onUpdateDraft(draft.copy(markers = draft.markers + mk))
                        onFocusCamera(city.lat, city.lon)
                    },
                    leadingIcon = { Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = AmberDocumentary) },
                    label = { Text("+ ${if (isBangla) city.nameBn else city.nameEn}", fontSize = 11.sp) }
                )
            }
        }

        // Custom Place by Lat/Lon anywhere on Earth
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isBangla) "কাস্টম স্থান / অক্ষাংশ-দ্রাঘিমাংশ যোগ করুন" else "Add Custom Coordinate Location",
                    fontSize = 11.sp,
                    color = CyanPlayhead,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customPlaceName,
                        onValueChange = { customPlaceName = it },
                        placeholder = { Text(if (isBangla) "স্থানের নাম" else "Place Name", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = customLatText,
                        onValueChange = { customLatText = it },
                        placeholder = { Text("Lat", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = customLonText,
                        onValueChange = { customLonText = it },
                        placeholder = { Text("Lon", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Button(
                    onClick = {
                        val lat = customLatText.toFloatOrNull()?.coerceIn(-85f, 85f) ?: 23.81f
                        val lon = customLonText.toFloatOrNull()?.coerceIn(-180f, 180f) ?: 90.41f
                        val name = customPlaceName.trim().ifBlank { "${"%.2f".format(lat)}°, ${"%.2f".format(lon)}°" }
                        val mk = MapMarkerLayer(
                            label = name,
                            lat = lat,
                            lon = lon,
                            markerType = selectedType,
                            colorHex = 0xFF00E5FFL,
                            showCoordinates = true
                        )
                        onUpdateDraft(draft.copy(markers = draft.markers + mk))
                        onFocusCamera(lat, lon)
                        customPlaceName = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth().height(32.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isBangla) "পৃথিবীর যেকোনো স্থানে মার্কার বসান" else "Place Marker at Coordinates", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Auto-Stagger Markers header
        if (draft.markers.size >= 2) {
            OutlinedButton(
                onClick = {
                    val count = draft.markers.size
                    val staggered = draft.markers.mapIndexed { idx, mk ->
                        val sf = (idx.toFloat() / count.toFloat()).coerceIn(0f, 0.9f)
                        mk.copy(startFrac = sf, endFrac = 1.0f)
                    }
                    onUpdateDraft(draft.copy(markers = staggered))
                },
                border = BorderStroke(1.dp, EmeraldAudio),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth().height(32.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = EmeraldAudio, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (isBangla) "ধাপে ধাপে মার্কার সাজান (Auto-Stagger)" else "Auto-Stagger Markers Sequentially", fontSize = 11.sp, color = EmeraldAudio)
            }
        }

        // Markers List with exact Start/End sec timing
        draft.markers.forEach { mk ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(mk.colorHex).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${mk.markerType.labelBn} · ${mk.label}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        IconButton(
                            onClick = { onUpdateDraft(draft.copy(markers = draft.markers.filterNot { it.id == mk.id })) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, "Delete Marker", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedTextField(
                        value = mk.label,
                        onValueChange = { lbl ->
                            onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(label = lbl) else it }))
                        },
                        label = { Text(if (isBangla) "মার্কারের নাম" else "Label", fontSize = 10.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    MapColorSwatchRow(selectedHex = mk.colorHex) { hex ->
                        onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(colorHex = hex) else it }))
                    }
                    MapCompactSlider(if (isBangla) "আকার (Size)" else "Size", mk.sizeScale, 0.6f..2.2f, "%.1fx".format(mk.sizeScale)) { sc ->
                        onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(sizeScale = sc) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শুরু সময়" else "Start Time", mk.startFrac, 0f..0.95f, formatMapSec(mk.startFrac * totalSec)) { sf ->
                        onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(startFrac = sf, endFrac = maxOf(sf + 0.05f, it.endFrac)) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শেষ সময়" else "End Time", mk.endFrac, 0.05f..1f, formatMapSec(mk.endFrac * totalSec)) { ef ->
                        onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(endFrac = maxOf(it.startFrac + 0.05f, ef)) else it }))
                    }
                    MapCompactSwitch(if (isBangla) "স্থানাঙ্ক (Lat/Lon) দেখাও" else "Show Coordinates", mk.showCoordinates) { sc ->
                        onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(showCoordinates = sc) else it }))
                    }
                }
            }
        }

        // Educational Fact Cards Section
        MapEducationalCardsSection(draft = draft, totalSec = totalSec, isBangla = isBangla, onUpdateDraft = onUpdateDraft)

        // Text Callouts Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBangla) "টেক্সট লেবেল ও কলআউট (${draft.textLabels.size})" else "Text Callouts (${draft.textLabels.size})",
                style = MaterialTheme.typography.labelMedium,
                color = AmberDocumentary,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = {
                    val tx = MapTextLayer(text = if (isBangla) "নতুন নোট" else "Annotation", lat = 24f, lon = 90f)
                    onUpdateDraft(draft.copy(textLabels = draft.textLabels + tx))
                },
                border = BorderStroke(1.dp, AmberDocumentary),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Default.TextFields, null, tint = AmberDocumentary, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBangla) "+ টেক্সট" else "+ Text", fontSize = 10.sp, color = AmberDocumentary)
            }
        }
        draft.textLabels.forEach { tx ->
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = tx.text,
                            onValueChange = { next ->
                                onUpdateDraft(draft.copy(textLabels = draft.textLabels.map { if (it.id == tx.id) it.copy(text = next) else it }))
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onUpdateDraft(draft.copy(textLabels = draft.textLabels.filterNot { it.id == tx.id })) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, "Delete Text", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                        }
                    }
                    MapCompactSlider(if (isBangla) "শুরু" else "Start", tx.startFrac, 0f..0.95f, formatMapSec(tx.startFrac * totalSec)) { sf ->
                        onUpdateDraft(draft.copy(textLabels = draft.textLabels.map { if (it.id == tx.id) it.copy(startFrac = sf, endFrac = maxOf(sf + 0.05f, it.endFrac)) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শেষ" else "End", tx.endFrac, 0.05f..1f, formatMapSec(tx.endFrac * totalSec)) { ef ->
                        onUpdateDraft(draft.copy(textLabels = draft.textLabels.map { if (it.id == tx.id) it.copy(endFrac = maxOf(it.startFrac + 0.05f, ef)) else it }))
                    }
                }
            }
        }
    }
}

@Composable
private fun MapEducationalCardsSection(
    draft: UniversalMapConfig,
    totalSec: Float,
    isBangla: Boolean,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBangla) "শিক্ষামূলক তথ্য কার্ড (${draft.educationalCards.size})" else "Fact Cards (${draft.educationalCards.size})",
                style = MaterialTheme.typography.labelMedium,
                color = CyanPlayhead,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = {
                    val ec = MapEducationalCard(
                        title = if (isBangla) "নতুন তথ্য কার্ড" else "Fact Card",
                        bodyStats = if (isBangla) "গুরুত্বপূর্ণ পরিসংখ্যান বা ঐতিহাসিক নোট" else "Key statistics or historical note",
                        lat = draft.keyframes.firstOrNull()?.centerLat ?: 23.81f,
                        lon = draft.keyframes.firstOrNull()?.centerLon ?: 90.41f
                    )
                    onUpdateDraft(draft.copy(educationalCards = draft.educationalCards + ec))
                },
                border = BorderStroke(1.dp, CyanPlayhead),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = CyanPlayhead, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBangla) "+ তথ্য কার্ড" else "+ Card", fontSize = 10.sp, color = CyanPlayhead)
            }
        }

        draft.educationalCards.forEach { card ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(card.colorHex).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(card.title.ifBlank { "Info Card" }, color = Color(card.colorHex), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        IconButton(
                            onClick = { onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.filterNot { it.id == card.id })) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, "Delete Card", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedTextField(
                        value = card.title,
                        onValueChange = { t -> onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(title = t) else it })) },
                        label = { Text(if (isBangla) "কার্ড শিরোনাম" else "Card Title", fontSize = 10.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.bodyStats,
                        onValueChange = { b -> onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(bodyStats = b) else it })) },
                        label = { Text(if (isBangla) "বিস্তারিত তথ্য / পরিসংখ্যান" else "Stats / Body", fontSize = 10.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    MapColorSwatchRow(selectedHex = card.colorHex) { hex ->
                        onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(colorHex = hex) else it }))
                    }
                    MapCompactSwitch(if (isBangla) "লোকেশনে পিন লাইন দিয়ে জুড়ে দিন" else "Pin Leader Line to Map", card.attachToGeo) { g ->
                        onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(attachToGeo = g) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শুরু সময়" else "Start", card.startFrac, 0f..0.95f, formatMapSec(card.startFrac * totalSec)) { sf ->
                        onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(startFrac = sf, endFrac = maxOf(sf + 0.05f, it.endFrac)) else it }))
                    }
                    MapCompactSlider(if (isBangla) "শেষ সময়" else "End", card.endFrac, 0.05f..1f, formatMapSec(card.endFrac * totalSec)) { ef ->
                        onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == card.id) it.copy(endFrac = maxOf(it.startFrac + 0.05f, ef)) else it }))
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapLayersTab(
    draft: UniversalMapConfig,
    isBangla: Boolean,
    onUpdateDraft: (UniversalMapConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isBangla) "সব ম্যাপ লেয়ার ও সময় নিয়ন্ত্রণ" else "All Map Layers & Timing",
            style = MaterialTheme.typography.labelLarge,
            color = AmberDocumentary,
            fontWeight = FontWeight.Bold
        )
        if (draft.regions.isEmpty() && draft.routes.isEmpty() && draft.markers.isEmpty() && draft.textLabels.isEmpty() && draft.educationalCards.isEmpty()) {
            Text(
                text = if (isBangla) "এখনও কোনো লেয়ার যোগ করা হয়নি। প্রিসেট বা মার্কার/রুট ট্যাব থেকে লেয়ার যোগ করুন।" else "No layers yet. Add from Presets, Regions, Routes or Markers.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        draft.regions.forEach { r ->
            LayerToggleRow(
                title = "অঞ্চল: ${r.customLabel.ifBlank { r.regionId }} (${(r.startFrac * 100).toInt()}-${(r.endFrac * 100).toInt()}%)",
                isVisible = r.isVisible,
                accent = Color(r.borderColorHex),
                onToggleVis = { onUpdateDraft(draft.copy(regions = draft.regions.map { if (it.id == r.id) it.copy(isVisible = !it.isVisible) else it })) },
                onDelete = { onUpdateDraft(draft.copy(regions = draft.regions.filterNot { it.id == r.id })) }
            )
        }
        draft.routes.forEach { rt ->
            LayerToggleRow(
                title = "রুট: ${rt.name} (${(rt.startFrac * 100).toInt()}-${(rt.endFrac * 100).toInt()}%)",
                isVisible = rt.isVisible,
                accent = Color(rt.colorHex),
                onToggleVis = { onUpdateDraft(draft.copy(routes = draft.routes.map { if (it.id == rt.id) it.copy(isVisible = !it.isVisible) else it })) },
                onDelete = { onUpdateDraft(draft.copy(routes = draft.routes.filterNot { it.id == rt.id })) }
            )
        }
        draft.markers.forEach { mk ->
            LayerToggleRow(
                title = "${mk.markerType.labelBn}: ${mk.label}",
                isVisible = mk.isVisible,
                accent = Color(mk.colorHex),
                onToggleVis = { onUpdateDraft(draft.copy(markers = draft.markers.map { if (it.id == mk.id) it.copy(isVisible = !it.isVisible) else it })) },
                onDelete = { onUpdateDraft(draft.copy(markers = draft.markers.filterNot { it.id == mk.id })) }
            )
        }
        draft.educationalCards.forEach { ec ->
            LayerToggleRow(
                title = "তথ্য কার্ড: ${ec.title}",
                isVisible = ec.isVisible,
                accent = Color(ec.colorHex),
                onToggleVis = { onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.map { if (it.id == ec.id) it.copy(isVisible = !it.isVisible) else it })) },
                onDelete = { onUpdateDraft(draft.copy(educationalCards = draft.educationalCards.filterNot { it.id == ec.id })) }
            )
        }
        draft.textLabels.forEach { tx ->
            LayerToggleRow(
                title = "টেক্সট: ${tx.text}",
                isVisible = tx.isVisible,
                accent = Color(tx.colorHex),
                onToggleVis = { onUpdateDraft(draft.copy(textLabels = draft.textLabels.map { if (it.id == tx.id) it.copy(isVisible = !it.isVisible) else it })) },
                onDelete = { onUpdateDraft(draft.copy(textLabels = draft.textLabels.filterNot { it.id == tx.id })) }
            )
        }
    }
}

@Composable
private fun LayerToggleRow(
    title: String,
    isVisible: Boolean,
    accent: Color,
    onToggleVis: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurface)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, color = if (isVisible) TextPrimary else TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        IconButton(onClick = onToggleVis, modifier = Modifier.size(28.dp)) {
            Icon(if (isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Visibility", tint = if (isVisible) CyanPlayhead else TextMuted, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.DeleteOutline, "Delete Layer", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun MapColorSwatchRow(selectedHex: Long, onSelect: (Long) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(mapColorSwatches) { hex ->
            val sel = (hex and 0x00FFFFFFL) == (selectedHex and 0x00FFFFFFL)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else StudioBorder, CircleShape)
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
internal fun MapCompactSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Text(valueText, fontSize = 11.sp, color = AmberDocumentary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = AmberDocumentary, activeTrackColor = AmberDocumentary, inactiveTrackColor = StudioObsidian),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
internal fun MapCompactSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = CyanPlayhead)
        )
    }
}
