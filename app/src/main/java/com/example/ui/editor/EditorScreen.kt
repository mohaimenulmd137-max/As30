package com.example.ui.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.MediaProbeHelper
import com.example.domain.model.AspectRatioPreset
import com.example.domain.model.InvestigativeDocStyle
import com.example.domain.model.InvestigativeToolType
import com.example.domain.model.LowerThirdTemplate
import com.example.domain.model.TrackType
import com.example.domain.model.VfxEffectType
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

@Composable
fun EditorScreen(
    projectId: String,
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    BackHandler { onNavigateBack() }

    val project by viewModel.project.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val previewDraftClip by viewModel.previewDraftClip.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isBangla by viewModel.isBanglaUi.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val capabilityReport by viewModel.capabilityReport.collectAsStateWithLifecycle()
    val exportRecoveryRecord by viewModel.exportRecoveryRecord.collectAsStateWithLifecycle()
    val userAnimationPresets by viewModel.userAnimationPresets.collectAsStateWithLifecycle()
    val beforeAfterBypassAnim by viewModel.beforeAfterBypassAnim.collectAsStateWithLifecycle()
    val copiedKeyframe by viewModel.copiedKeyframe.collectAsStateWithLifecycle()
    val isExtractingAudio by viewModel.isExtractingAudio.collectAsStateWithLifecycle()
    val audioStatusMessage by viewModel.audioStatusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(audioStatusMessage) {
        if (audioStatusMessage != null) {
            kotlinx.coroutines.delay(3500L)
            viewModel.dismissAudioStatusMessage()
        }
    }

    var showExportDialog by remember { mutableStateOf(false) }
    var showMediaMenu by remember { mutableStateOf(false) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var showAutoDocDialog by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showFloatingAnimEditor by remember { mutableStateOf(false) }
    var isFloatingAnimMinimized by remember { mutableStateOf(false) }
    var activeToolSection by remember { mutableStateOf<ProToolSection?>(null) }
    var pendingFontClipId by remember { mutableStateOf<String?>(null) }
    var showChartStudioDialog by remember { mutableStateOf(false) }
    var showMapStudioDialog by remember { mutableStateOf(false) }
    var showUniversalMapStudio by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showTimelineSyncDialog by remember { mutableStateOf(false) }
    var showCropStudioDialog by remember { mutableStateOf(false) }
    var showTextEditDialog by remember { mutableStateOf(false) }
    var showTextPillMenu by remember { mutableStateOf(false) }
    var textEditTargetClipId by remember { mutableStateOf<String?>(null) }
    var chartStudioClipId by remember { mutableStateOf<String?>(null) }
    var mapStudioClipId by remember { mutableStateOf<String?>(null) }
    var universalMapEditClipId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val items = uris.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val mime = context.contentResolver.getType(uri) ?: ""
                val isVideoHint = when {
                    mime.startsWith("video/") -> true
                    mime.startsWith("image/") -> false
                    else -> null
                }
                uri to isVideoHint
            }
            viewModel.addMediaClips(items)
        }
    }

    val overlayImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.addGraphicOverlayUri(uri, "গ্রাফিক ওভারলে")
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.importAudioOrExtractFromVideo(uri)
        }
    }

    val videoAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.importAudioOrExtractFromVideo(uri, forceExtractAsVideo = true)
        }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetClipId = pendingFontClipId
        pendingFontClipId = null
        if (uri != null && targetClipId != null) {
            viewModel.importCustomFont(targetClipId, uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceoverRecorder.startRecording { path, dur ->
                viewModel.addAudioClip(null, "ভয়েসওভার রেকর্ড", isVoiceover = true, recordedPath = path, durationMs = dur)
            }
        }
    }

    val currentProject = project
    if (currentProject == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioObsidian),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = AmberDocumentary)
        }
        return
    }

    val selectedClip = remember(currentProject.clips, selectedClipId) {
        currentProject.clips.firstOrNull { it.id == selectedClipId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07090F))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        // 1. TOP STUDIO BAR: ← | Title | Undo | Redo | Speed | 1080p v | Tune | এক্সপোর্ট
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(36.dp).testTag("editor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = currentProject.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable { showRenameDialog = true }
                        .padding(end = 4.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                IconButton(
                    onClick = { viewModel.undo() },
                    enabled = canUndo,
                    modifier = Modifier.size(32.dp).testTag("undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) TextPrimary else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.redo() },
                    enabled = canRedo,
                    modifier = Modifier.size(32.dp).testTag("redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) TextPrimary else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Amber Speed pill
                Surface(
                    onClick = {
                        activeToolSection = if (activeToolSection == ProToolSection.SPEED) null else ProToolSection.SPEED
                    },
                    color = Color(0xFF1E1A12),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AmberDocumentary.copy(alpha = 0.55f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Speed, contentDescription = "Speed Ramp", tint = AmberDocumentary, modifier = Modifier.size(17.dp))
                    }
                }

                // 1080p v Resolution pill
                Surface(
                    onClick = { viewModel.cyclePreviewResolution() },
                    color = Color(0xFF131926),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.height(34.dp).testTag("resolution_toggle_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(currentProject.previewResolution.label, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    }
                }

                // Tune / Adjust / Settings icon
                Surface(
                    onClick = {
                        activeToolSection = if (activeToolSection == ProToolSection.COLOR) null else ProToolSection.COLOR
                    },
                    color = Color(0xFF131926),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Tune, contentDescription = "Color & Grade", tint = TextPrimary, modifier = Modifier.size(17.dp))
                    }
                }

                // Guide / Help button
                Surface(
                    onClick = { showGuideDialog = true },
                    color = Color(0xFF131926),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.size(34.dp).testTag("editor_guide_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Guide", tint = CyanPlayhead, modifier = Modifier.size(17.dp))
                    }
                }

                // Bright Amber Export Button
                Button(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = Color(0xFF0A0C12)),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp).testTag("export_button")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(if (isBangla) "এক্সপোর্ট" else "Export", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 2. QUICK ADD PILL ROW: মিডিয়া v | অডিও v | T + টেক্সট | সাবটাইটেল
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickCategoryPill(
                    icon = Icons.Default.AddPhotoAlternate,
                    label = if (isBangla) "মিডিয়া" else "Media",
                    hasArrow = true,
                    containerColor = Color(0xFF0C2224),
                    borderColor = Color(0xFF1F7A70),
                    contentColor = Color(0xFF4FD1C5),
                    tag = "pill_media",
                    onClick = { showMediaMenu = true }
                )
                DropdownMenu(
                    expanded = showMediaMenu,
                    onDismissRequest = { showMediaMenu = false },
                    containerColor = StudioSurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "ভিডিও / ছবি যোগ করুন" else "Add Video / Photo", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, null, tint = CyanPlayhead) },
                        onClick = {
                            showMediaMenu = false
                            mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "ওভারলে ছবি যোগ করুন" else "Add Overlay Image", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Default.Layers, null, tint = AmberDocumentary) },
                        onClick = {
                            showMediaMenu = false
                            overlayImagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "📊 প্রো চার্ট ও গ্রাফ স্টুডিও (০ থেকে)" else "Pro Chart & Graph Studio", color = CyanPlayhead, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.BarChart, null, tint = CyanPlayhead) },
                        onClick = {
                            showMediaMenu = false
                            viewModel.ensureChartClipForStudio()?.let {
                                chartStudioClipId = it.id
                                showChartStudioDialog = true
                            }
                            activeToolSection = ProToolSection.OVERLAY_PRO
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "🗺️ ইউনিভার্সাল ম্যাপ স্টুডিও" else "🗺️ Map Animation Studio", color = EmeraldAudio, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldAudio) },
                        onClick = {
                            showMediaMenu = false
                            universalMapEditClipId = selectedClip?.takeIf { it.mapConfig != null }?.id
                            showUniversalMapStudio = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "হলিউড VFX লেয়ার ✨" else "Hollywood VFX Layer ✨", color = Color(0xFF2DD4BF)) },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF2DD4BF)) },
                        onClick = {
                            showMediaMenu = false
                            viewModel.previewVfxEffect(VfxEffectType.VOLUMETRIC_GOD_RAYS)
                            activeToolSection = ProToolSection.VFX
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "অনুসন্ধানী ডকুমেন্টারি টুলস" else "Investigative Doc Tools", color = EmeraldAudio) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldAudio) },
                        onClick = {
                            showMediaMenu = false
                            viewModel.previewInvestigativeStyle(InvestigativeDocStyle.CLASSIFIED_DOSSIER)
                            activeToolSection = ProToolSection.OVERLAY_PRO
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "অটো ডকুমেন্টারি বিল্ডার ✨" else "Auto Documentary Builder ✨", color = AmberDocumentary, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null, tint = AmberDocumentary) },
                        onClick = {
                            showMediaMenu = false
                            showAutoDocDialog = true
                        }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                QuickCategoryPill(
                    icon = Icons.Default.MusicNote,
                    label = if (isBangla) "অডিও" else "Audio",
                    hasArrow = true,
                    containerColor = Color(0xFF281A0E),
                    borderColor = Color(0xFF9E621C),
                    contentColor = Color(0xFFF6AD55),
                    tag = "pill_audio",
                    onClick = { showAudioMenu = true }
                )
                DropdownMenu(
                    expanded = showAudioMenu,
                    onDismissRequest = { showAudioMenu = false },
                    containerColor = StudioSurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "ফাইল থেকে অডিও (MP3/WAV/M4A)" else "Audio File (MP3/WAV/M4A)", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, null, tint = AmberDocumentary) },
                        onClick = {
                            showAudioMenu = false
                            audioPickerLauncher.launch(arrayOf("audio/*", "video/*"))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "ভিডিও থেকে অডিও নিন (Extract)" else "Extract Audio from Video", color = CyanPlayhead, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, null, tint = CyanPlayhead) },
                        onClick = {
                            showAudioMenu = false
                            videoAudioPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                    val activeVideoClip = selectedClip?.takeIf { it.mediaSource?.isVideo == true }
                    if (activeVideoClip != null) {
                        DropdownMenuItem(
                            text = { Text(if (isBangla) "সিলেক্টেড ভিডিওর অডিও আলাদা করুন" else "Detach Audio from Selected Video", color = EmeraldAudio) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = EmeraldAudio) },
                            onClick = {
                                showAudioMenu = false
                                viewModel.extractAudioFromTimelineVideoClip(activeVideoClip.id)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "ভয়েসওভার রেকর্ড (Mic)" else "Record Voiceover", color = EmeraldAudio) },
                        leadingIcon = { Icon(Icons.Default.Mic, null, tint = EmeraldAudio) },
                        onClick = {
                            showAudioMenu = false
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.voiceoverRecorder.startRecording { path, dur ->
                                    viewModel.addAudioClip(null, "ভয়েসওভার রেকর্ড", isVoiceover = true, recordedPath = path, durationMs = dur)
                                }
                                activeToolSection = ProToolSection.VOLUME
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "৫২+ SFX ও মিক্সার খুলুন" else "Open 52+ SFX & Mixer", color = CyanPlayhead) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = CyanPlayhead) },
                        onClick = {
                            showAudioMenu = false
                            activeToolSection = ProToolSection.VOLUME
                        }
                    )
                }
            }

            Box(modifier = Modifier.weight(1.08f)) {
                val activeOrSelectedTextClip = selectedClip?.takeIf { it.textConfig != null }
                    ?: currentProject.clips.firstOrNull {
                        it.textConfig != null && it.isActiveAt(playheadMs, currentProject.totalDurationMs)
                    }
                QuickCategoryPill(
                    icon = null,
                    label = if (isBangla) {
                        if (activeOrSelectedTextClip != null) "✏️ টেক্সট" else "T + টেক্সট"
                    } else {
                        if (activeOrSelectedTextClip != null) "✏️ Text" else "T + Text"
                    },
                    hasArrow = activeOrSelectedTextClip != null,
                    containerColor = Color(0xFF15203E),
                    borderColor = Color(0xFF34569E),
                    contentColor = Color(0xFF8AB4F8),
                    tag = "pill_text",
                    onClick = {
                        if (activeOrSelectedTextClip != null) {
                            showTextPillMenu = true
                        } else {
                            viewModel.addTextClip(LowerThirdTemplate.NONE)
                            activeToolSection = ProToolSection.TEXT_FONT
                            textEditTargetClipId = viewModel.selectedClipId.value
                            showTextEditDialog = true
                        }
                    }
                )
                DropdownMenu(
                    expanded = showTextPillMenu,
                    onDismissRequest = { showTextPillMenu = false },
                    containerColor = StudioSurfaceElevated
                ) {
                    if (activeOrSelectedTextClip != null) {
                        DropdownMenuItem(
                            text = { Text(if (isBangla) "✏️ বর্তমান টেক্সট এডিট করুন" else "Edit Current Text", color = AmberDocumentary, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Edit, null, tint = AmberDocumentary) },
                            onClick = {
                                showTextPillMenu = false
                                viewModel.selectClip(activeOrSelectedTextClip.id)
                                activeToolSection = ProToolSection.TEXT_FONT
                                textEditTargetClipId = activeOrSelectedTextClip.id
                                showTextEditDialog = true
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (isBangla) "+ নতুন টেক্সট যোগ করুন" else "+ Add New Text", color = CyanPlayhead, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.Add, null, tint = CyanPlayhead) },
                        onClick = {
                            showTextPillMenu = false
                            viewModel.addTextClip(LowerThirdTemplate.NONE)
                            activeToolSection = ProToolSection.TEXT_FONT
                            textEditTargetClipId = viewModel.selectedClipId.value
                            showTextEditDialog = true
                        }
                    )
                }
            }

            Box(modifier = Modifier.weight(1.02f)) {
                QuickCategoryPill(
                    icon = Icons.Default.Subtitles,
                    label = if (isBangla) "সাবটাইটেল" else "Subtitles",
                    hasArrow = false,
                    containerColor = Color(0xFF0E2534),
                    borderColor = Color(0xFF1F6B8C),
                    contentColor = Color(0xFF56CCF2),
                    tag = "pill_subtitle",
                    onClick = {
                        viewModel.addTextClip(LowerThirdTemplate.DOCUMENTARY_DATE_CARD)
                        activeToolSection = ProToolSection.TEXT_FONT
                    }
                )
            }

            Box(modifier = Modifier.weight(1.12f)) {
                QuickCategoryPill(
                    icon = null,
                    label = if (isBangla) "🗺️ ম্যাপ" else "🗺️ Map",
                    hasArrow = false,
                    containerColor = Color(0xFF0E261E),
                    borderColor = EmeraldAudio.copy(alpha = 0.8f),
                    contentColor = EmeraldAudio,
                    tag = "map_animation_button",
                    onClick = {
                        universalMapEditClipId = selectedClip?.takeIf { it.mapConfig != null }?.id
                        showUniversalMapStudio = true
                    }
                )
            }
        }

        // 3. LIVE STATUS & MASTER AUDIO STRIP: ভিডিও: অন | এডিট: অন | ▶ এ পর্যন্ত (0.0s) | Speaker + Amber Slider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusTogglePill(
                icon = if (currentProject.videoTrackPreviewOn) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                label = if (currentProject.videoTrackPreviewOn) {
                    if (isBangla) "ভিডিও: অন" else "Vid: ON"
                } else {
                    if (isBangla) "ভিডিও: অফ" else "Vid: OFF"
                },
                active = currentProject.videoTrackPreviewOn,
                activeContainer = Color(0xFF0C261F),
                activeBorder = EmeraldAudio.copy(alpha = 0.55f),
                activeContent = EmeraldAudio,
                onClick = { viewModel.toggleVideoPreview() }
            )

            StatusTogglePill(
                icon = Icons.Default.Layers,
                label = if (currentProject.editModeOn) {
                    if (isBangla) "এডিট: অন" else "Edit: ON"
                } else {
                    if (isBangla) "এডিট: অফ" else "Edit: OFF"
                },
                active = currentProject.editModeOn,
                activeContainer = Color(0xFF281F10),
                activeBorder = AmberDocumentary.copy(alpha = 0.55f),
                activeContent = AmberDocumentary,
                onClick = { viewModel.toggleEditMode() }
            )

            Surface(
                onClick = { viewModel.togglePlayback() },
                color = Color(0xFF112036),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF284874)),
                modifier = Modifier.height(28.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF6BB5FF), modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${MediaProbeHelper.formatDurationReadable(playheadMs)} / ${MediaProbeHelper.formatDurationReadable(currentProject.totalDurationMs)}",
                        fontSize = 10.sp,
                        color = Color(0xFF9ECBFF),
                        maxLines = 1
                    )
                }
            }

            StatusTogglePill(
                icon = Icons.Default.Sync,
                label = if (isBangla) "সিঙ্ক চেক" else "Sync",
                active = showTimelineSyncDialog,
                activeContainer = Color(0xFF0E2630),
                activeBorder = CyanPlayhead.copy(alpha = 0.65f),
                activeContent = CyanPlayhead,
                onClick = { showTimelineSyncDialog = true }
            )

            StatusTogglePill(
                icon = Icons.Default.AutoAwesome,
                label = "VFX",
                active = activeToolSection == ProToolSection.VFX,
                activeContainer = Color(0xFF0E2630),
                activeBorder = CyanPlayhead.copy(alpha = 0.65f),
                activeContent = CyanPlayhead,
                onClick = {
                    activeToolSection = if (activeToolSection == ProToolSection.VFX) null else ProToolSection.VFX
                }
            )

            // Master Volume & Auto-Ducking Pill Slider
            Surface(
                color = Color(0xFF131926),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Master Audio", tint = CyanPlayhead, modifier = Modifier.size(13.dp))
                    Slider(
                        value = currentProject.masterVolume,
                        onValueChange = { viewModel.setMasterVolume(it) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberDocumentary,
                            activeTrackColor = AmberDocumentary,
                            inactiveTrackColor = Color(0xFF273044)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. PREVIEW CANVAS (with Corner Brackets & Safe Zone Grid)
        PreviewCanvas(
            project = currentProject,
            playheadMs = playheadMs,
            selectedClipId = selectedClipId,
            isPlaying = isPlaying,
            bypassAnimationPreview = beforeAfterBypassAnim,
            previewDraftClip = previewDraftClip,
            onSelectClip = { viewModel.selectClip(it) },
            onDirectGesture = { id, dx, dy, scale, rot ->
                viewModel.updateDirectCanvasGesture(id, dx, dy, scale, rot)
            },
            onDoubleTapTextClip = { clipId ->
                viewModel.selectClip(clipId)
                activeToolSection = ProToolSection.TEXT_FONT
                textEditTargetClipId = clipId
                showTextEditDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f)
        )

        // 5. TRANSPORT & RATIO BAR: [⤢] [▦]   [⏮] [▶/❚❚] [⏭]   [9:16 | 16:9 | 1:1]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = { showFullscreenPreview = true },
                    color = Color(0xFF151C2B),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen Preview", tint = TextPrimary, modifier = Modifier.size(19.dp))
                    }
                }
                Surface(
                    onClick = { viewModel.toggleSafeZoneGuides() },
                    color = if (currentProject.showSafeZoneGuides) Color(0xFF1F273B) else Color(0xFF151C2B),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (currentProject.showSafeZoneGuides) AmberDocumentary else StudioBorder),
                    modifier = Modifier.size(36.dp).testTag("safe_zone_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.GridOn,
                            contentDescription = "Safe Zone Grid",
                            tint = if (currentProject.showSafeZoneGuides) AmberDocumentary else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = { viewModel.stepFrame(-500L) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Back 0.5s", tint = TextPrimary, modifier = Modifier.size(22.dp))
                }
                Surface(
                    onClick = { viewModel.togglePlayback() },
                    color = Color(0xFFF3F6FC),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(width = 48.dp, height = 40.dp).testTag("play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF0A0C12),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(onClick = { viewModel.stepFrame(500L) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Forward 0.5s", tint = TextPrimary, modifier = Modifier.size(22.dp))
                }
            }

            // Segmented Aspect Ratio Pill: 9:16 | 16:9 | 1:1
            Surface(
                color = Color(0xFF121826),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AspectRatioPreset.entries.forEach { ratio ->
                        val active = currentProject.aspectRatio == ratio
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF423415) else Color.Transparent)
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) AmberDocumentary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.setAspectRatio(ratio) }
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ratio.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) AmberDocumentary else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Optional Expandable Inspector Sheet when any bottom tool is opened
        AnimatedVisibility(visible = activeToolSection != null) {
            activeToolSection?.let { section ->
                ExpandableInspectorSheet(
                    section = section,
                    selectedClip = selectedClip,
                    previewDraftClip = previewDraftClip,
                    allClips = currentProject.clips,
                    playheadMs = playheadMs,
                    isBangla = isBangla,
                    voiceoverRecorder = viewModel.voiceoverRecorder,
                    onUpdateClip = { id, fn -> viewModel.updateClip(id, transform = fn) },
                    onSelectAudioTarget = { id -> viewModel.selectClip(id) },
                    onSelectTextTarget = { id -> viewModel.selectClip(id) },
                    onOpenTextEditDialog = { clipId ->
                        textEditTargetClipId = clipId
                        showTextEditDialog = true
                    },
                    onOpenFloatingAnimEditor = {
                        showFloatingAnimEditor = true
                        isFloatingAnimMinimized = false
                    },
                    onAddKeyframe = { id -> viewModel.addKeyframeAtPlayhead(id) },
                    onSeek = { viewModel.seekTo(it) },
                    onAddVfxClip = { eff -> viewModel.addVfxClip(eff) },
                    onPreviewVfxEffect = { eff -> viewModel.previewVfxEffect(eff) },
                    onApplyTransitionToAll = { trIn, inDur, trOut, outDur ->
                        viewModel.applyTransitionToAllClips(trIn, inDur, trOut, outDur)
                    },
                    onSwitchSection = { next ->
                        if (next != activeToolSection) viewModel.discardPreviewDraft()
                        activeToolSection = next
                    },
                    onAddChart = { cnt -> viewModel.addComparisonChartClip(cnt) },
                    onAddInvestigativeTool = { t -> viewModel.addInvestigativeClip(t) },
                    onAddInvestigativeStyle = { style -> viewModel.addInvestigativeClipWithStyle(style) },
                    onApplyInvestigativeStyle = { id, style -> viewModel.applyInvestigativeStyleToClip(id, style) },
                    onPreviewInvestigativeStyle = { style -> viewModel.previewInvestigativeStyle(style) },
                    onPreviewInvestigativeTool = { tool ->
                        viewModel.previewInvestigativeStyle(
                            InvestigativeDocStyle.defaultForTool(tool),
                            overrideToolType = tool
                        )
                    },
                    onUpdatePreviewDraft = { fn -> viewModel.updatePreviewDraftClip(fn) },
                    onCommitPreviewDraft = { viewModel.commitPreviewDraftToTimeline() },
                    onDiscardPreviewDraft = { viewModel.discardPreviewDraft() },
                    onOpenChartStudio = {
                        viewModel.ensureChartClipForStudio()?.let {
                            chartStudioClipId = it.id
                            showChartStudioDialog = true
                        }
                    },
                    onOpenMapStudio = {
                        if (selectedClip?.investigativeConfig?.toolType == InvestigativeToolType.MAP_RADAR_ROUTE) {
                            mapStudioClipId = selectedClip.id
                            showMapStudioDialog = true
                        } else {
                            universalMapEditClipId = selectedClip?.takeIf { it.mapConfig != null }?.id
                            showUniversalMapStudio = true
                        }
                    },
                    onOpenCropStudio = {
                        if (selectedClip?.mediaSource != null) {
                            showCropStudioDialog = true
                        }
                    },
                    onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*", "video/*")) },
                    onPickVideoForAudio = {
                        videoAudioPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onExtractSelectedVideoAudio = { clipId ->
                        viewModel.extractAudioFromTimelineVideoClip(clipId)
                    },
                    isExtractingAudio = isExtractingAudio,
                    onImportCustomFont = { clipId ->
                        pendingFontClipId = clipId
                        fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream", "*/*"))
                    },
                    onVoiceoverRecorded = { path, dur ->
                        viewModel.addAudioClip(null, "ভয়েসওভার রেকর্ড", isVoiceover = true, recordedPath = path, durationMs = dur)
                    },
                    onUpdateSpeed = { id, spd -> viewModel.updateClipPlaybackSpeed(id, spd) },
                    onClose = {
                        viewModel.discardPreviewDraft()
                        activeToolSection = null
                    }
                )
            }
        }

        // 6. SPLIT MULTI-TRACK TIMELINE (Left Reorderable Layers + Zoom/Fit + Right Draggable/Trimmable Timeline)
        MultiTrackTimeline(
            project = currentProject,
            playheadMs = playheadMs,
            selectedClipId = selectedClipId,
            isBangla = isBangla,
            onSeek = { viewModel.seekTo(it) },
            onSelectClip = { viewModel.selectClip(it) },
            onMoveClip = { id, startMs -> viewModel.moveClipTime(id, startMs) },
            onTrimClip = { id, startMs, durMs -> viewModel.trimClip(id, startMs, durMs) },
            onMoveClipLane = { id, delta -> viewModel.moveClipLane(id, delta) },
            onDuplicateSequentially = { id -> viewModel.duplicateClipSequentially(id) },
            onDuplicateToSubLayer = { id -> viewModel.duplicateClipToSubLayer(id) },
            onPackTrackGaps = { trackType -> viewModel.packTrackSequentially(trackType) },
            onMoveTrackOrder = { type, delta -> viewModel.moveTrackOrder(type, delta) },
            onToggleTrackVisibility = { type -> viewModel.toggleTrackVisibility(type) },
            onToggleTrackLock = { type -> viewModel.toggleTrackLock(type) },
            onQuickAddTrack = { trackType ->
                when (trackType) {
                    TrackType.TEXT -> {
                        viewModel.addTextClip(LowerThirdTemplate.NONE)
                        activeToolSection = ProToolSection.TEXT_FONT
                    }
                    TrackType.GRAPHICS -> {
                        viewModel.addComparisonChartClip(0)
                        activeToolSection = ProToolSection.OVERLAY_PRO
                    }
                    TrackType.VFX -> {
                        viewModel.addVfxClip(VfxEffectType.ANAMORPHIC_FLARE)
                        activeToolSection = ProToolSection.VFX
                    }
                    TrackType.ADJUSTMENT -> {
                        viewModel.addAdjustmentLayer()
                        activeToolSection = ProToolSection.COLOR
                    }
                    TrackType.VIDEO -> mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    TrackType.VOICEOVER -> {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.voiceoverRecorder.startRecording { path, dur ->
                                viewModel.addAudioClip(null, "ভয়েসওভার রেকর্ড", isVoiceover = true, recordedPath = path, durationMs = dur)
                            }
                            activeToolSection = ProToolSection.VOLUME
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    TrackType.MUSIC -> audioPickerLauncher.launch(arrayOf("audio/*", "video/*"))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (activeToolSection == null) 0.34f else 0.22f)
        )

        // 7. BOTTOM 2x6 PRO ACTION GRID (Exact Match to Screenshot)
        BottomActionToolGrid(
            selectedClip = selectedClip,
            activeSection = activeToolSection,
            isBangla = isBangla,
            onSplit = { viewModel.splitSelectedClipAtPlayhead() },
            onDelete = { viewModel.deleteSelectedClip() },
            onDuplicate = { viewModel.duplicateSelectedClip() },
            onToggleLock = { selectedClip?.let { viewModel.toggleClipLock(it.id) } },
            onSelectSection = { sec ->
                val next = if (activeToolSection == sec) null else sec
                if (next != activeToolSection) {
                    viewModel.discardPreviewDraft()
                }
                activeToolSection = next
            },
            onQuickAddText = {
                val activeText = currentProject.clips.firstOrNull {
                    it.textConfig != null && it.isActiveAt(playheadMs, currentProject.totalDurationMs)
                } ?: currentProject.clips.firstOrNull { it.textConfig != null }
                if (activeText != null) {
                    viewModel.selectClip(activeText.id)
                } else {
                    viewModel.addTextClip(LowerThirdTemplate.NONE)
                    textEditTargetClipId = viewModel.selectedClipId.value
                    showTextEditDialog = true
                }
            }
        )
        }

        if (isExtractingAudio || audioStatusMessage != null) {
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isExtractingAudio) CyanPlayhead else EmeraldAudio),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                    .testTag("audio_extraction_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isExtractingAudio) {
                        CircularProgressIndicator(
                            color = CyanPlayhead,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBangla) "ভিডিও থেকে অডিও আলাদা করা হচ্ছে..." else "Extracting audio from video...",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPlayhead
                        )
                    } else if (audioStatusMessage != null) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = EmeraldAudio, modifier = Modifier.size(16.dp))
                        Text(
                            text = audioStatusMessage ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = { viewModel.dismissAudioStatusMessage() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        if (showFloatingAnimEditor && selectedClip != null) {
            FloatingAnimationEditor(
                clip = selectedClip,
                playheadMs = playheadMs,
                isPlaying = isPlaying,
                bypassAnimationPreview = beforeAfterBypassAnim,
                copiedKeyframe = copiedKeyframe,
                userPresets = userAnimationPresets,
                isBangla = isBangla,
                minimized = isFloatingAnimMinimized,
                onToggleMinimize = { isFloatingAnimMinimized = !isFloatingAnimMinimized },
                onUpdateClip = { fn -> viewModel.updateClip(selectedClip.id, transform = fn) },
                onSeek = { viewModel.seekTo(it) },
                onTogglePlayPause = { viewModel.togglePlayback() },
                onReplayAnimation = { durMs -> viewModel.replayClipAnimation(selectedClip.id, durMs) },
                onToggleBeforeAfter = { viewModel.toggleBeforeAfterBypassAnim() },
                onAddKeyframe = { viewModel.addKeyframeAtPlayhead(selectedClip.id) },
                onDeleteKeyframe = { kfId -> viewModel.deleteKeyframe(selectedClip.id, kfId) },
                onMoveKeyframe = { kfId, d -> viewModel.moveKeyframe(selectedClip.id, kfId, d) },
                onCopyKeyframe = { kf -> viewModel.copyKeyframe(kf) },
                onPasteKeyframe = { viewModel.pasteKeyframeAtPlayhead(selectedClip.id) },
                onUpdateKeyframeEasing = { kfId, easing -> viewModel.updateKeyframeEasing(selectedClip.id, kfId, easing) },
                onSaveUserPreset = { name, profile -> viewModel.saveUserAnimationPreset(name, profile) },
                onRenameUserPreset = { id, newName -> viewModel.renameUserAnimationPreset(id, newName) },
                onDeleteUserPreset = { id -> viewModel.deleteUserAnimationPreset(id) },
                onApplyUserPreset = { preset -> viewModel.applyUserAnimationPreset(selectedClip.id, preset) },
                onDismiss = { showFloatingAnimEditor = false },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
            )
        }

        if (showChartStudioDialog) {
            val targetClip = currentProject.clips.firstOrNull { it.id == (chartStudioClipId ?: selectedClipId) && it.chartConfig != null }
                ?: currentProject.clips.firstOrNull { it.chartConfig != null }
            val initialChart = targetClip?.chartConfig ?: com.example.domain.model.ComparisonChartConfig(
                barCount = 0,
                bars = emptyList()
            )
            ChartStudioDialog(
                initialConfig = initialChart,
                isBangla = isBangla,
                onDismiss = { showChartStudioDialog = false },
                onSave = { updatedChart ->
                    val clipId = targetClip?.id ?: viewModel.ensureChartClipForStudio()?.id
                    if (clipId != null) {
                        viewModel.updateClip(clipId) {
                            it.copy(
                                title = updatedChart.title.take(22).ifBlank { "চার্ট (${updatedChart.barCount})" },
                                chartConfig = updatedChart
                            )
                        }
                    }
                    showChartStudioDialog = false
                }
            )
        }

        if (showMapStudioDialog) {
            val targetClip = currentProject.clips.firstOrNull {
                it.id == (mapStudioClipId ?: selectedClipId) && it.investigativeConfig?.toolType == InvestigativeToolType.MAP_RADAR_ROUTE
            } ?: currentProject.clips.firstOrNull {
                it.investigativeConfig?.toolType == InvestigativeToolType.MAP_RADAR_ROUTE
            }
            val initialDoc = targetClip?.investigativeConfig ?: com.example.domain.model.InvestigativeDocConfig(
                toolType = InvestigativeToolType.MAP_RADAR_ROUTE,
                headline = "অপারেশন রুট ও রাডার ট্র্যাক",
                pointALabel = "ঢাকা",
                pointBLabel = "চট্টগ্রাম"
            )
            MapRadarStudioDialog(
                initialConfig = initialDoc,
                isBangla = isBangla,
                onDismiss = { showMapStudioDialog = false },
                onSave = { updatedDoc ->
                    val clipId = targetClip?.id ?: viewModel.ensureMapClipForStudio()?.id
                    if (clipId != null) {
                        viewModel.updateClip(clipId) {
                            it.copy(
                                title = updatedDoc.headline.take(20).ifBlank { "ম্যাপ রাডার" },
                                investigativeConfig = updatedDoc
                            )
                        }
                    }
                    showMapStudioDialog = false
                }
            )
        }

        if (showUniversalMapStudio) {
            val existingMapClip = universalMapEditClipId?.let { id ->
                currentProject.clips.firstOrNull { it.id == id && it.mapConfig != null }
            }
            com.example.ui.map.UniversalMapStudioDialog(
                initialConfig = existingMapClip?.mapConfig,
                aspectRatio = currentProject.aspectRatio,
                resolution = currentProject.previewResolution,
                isBangla = isBangla,
                onDismiss = { showUniversalMapStudio = false },
                onAddOrUpdateTimelineClip = { updatedMapConfig ->
                    viewModel.addOrUpdateMapAnimationClip(updatedMapConfig, existingMapClip?.id)
                    showUniversalMapStudio = false
                }
            )
        }

        if (showTextEditDialog) {
            val targetTextClip = currentProject.clips.firstOrNull {
                it.id == (textEditTargetClipId ?: selectedClipId) && it.textConfig != null
            } ?: currentProject.clips.firstOrNull {
                it.textConfig != null && it.isActiveAt(playheadMs, currentProject.totalDurationMs)
            } ?: currentProject.clips.firstOrNull { it.textConfig != null }
            if (targetTextClip != null) {
                TextEditStudioDialog(
                    clip = targetTextClip,
                    isBangla = isBangla,
                    onDismiss = { showTextEditDialog = false },
                    onApply = { updatedCfg ->
                        viewModel.updateClip(targetTextClip.id) {
                            it.copy(
                                title = updatedCfg.text.take(20).ifBlank { "টেক্সট" },
                                textConfig = updatedCfg
                            )
                        }
                        showTextEditDialog = false
                    },
                    onAddNewTextClip = {
                        viewModel.addTextClip(LowerThirdTemplate.NONE)
                        textEditTargetClipId = viewModel.selectedClipId.value
                        activeToolSection = ProToolSection.TEXT_FONT
                    }
                )
            }
        }

        if (showFullscreenPreview) {
            BackHandler { showFullscreenPreview = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp)
            ) {
                PreviewCanvas(
                    project = currentProject,
                    playheadMs = playheadMs,
                    selectedClipId = null,
                    isPlaying = isPlaying,
                    bypassAnimationPreview = beforeAfterBypassAnim,
                    previewDraftClip = previewDraftClip,
                    onSelectClip = {},
                    onDirectGesture = { _, _, _, _, _ -> },
                    modifier = Modifier.fillMaxSize().padding(bottom = 54.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.togglePlayback() },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlaying) "বিরতি" else "প্লে করুন", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { showFullscreenPreview = false },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = TextPrimary)
                    ) {
                        Icon(Icons.Default.Close, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("বন্ধ করুন")
                    }
                }
            }
        }
    }

    if (showExportDialog || exportState is ExportUiState.Completed) {
        ExportDialog(
            project = currentProject,
            capabilityReport = capabilityReport,
            recoveryRecord = exportRecoveryRecord,
            exportState = exportState,
            isBangla = isBangla,
            onRefreshCapabilities = { viewModel.refreshDeviceCapabilities() },
            onStartExport = { cfg -> viewModel.startExport(cfg) },
            onTogglePause = { viewModel.toggleExportPause() },
            onCancelExport = { viewModel.cancelExport() },
            onRetryExport = { viewModel.retryFailedExport() },
            onDismissRecovery = { viewModel.dismissExportRecovery() },
            onDismiss = {
                showExportDialog = false
                viewModel.dismissExportDialog()
            }
        )
    }

    if (showGuideDialog) {
        StudioGuideDialog(
            isBangla = isBangla,
            onDismiss = { showGuideDialog = false }
        )
    }

    if (showTimelineSyncDialog) {
        TimelineSyncDiagnosticsDialog(
            project = currentProject,
            playheadMs = playheadMs,
            isPlaying = isPlaying,
            isBangla = isBangla,
            onResyncAll = { viewModel.resyncAllMediaDurations() },
            onSeekTo = { ms -> viewModel.seekTo(ms) },
            onDismiss = { showTimelineSyncDialog = false }
        )
    }

    if (showCropStudioDialog && selectedClip != null && selectedClip.mediaSource != null) {
        CropStudioDialog(
            clip = selectedClip,
            playheadMs = playheadMs,
            isBangla = isBangla,
            onDismiss = { showCropStudioDialog = false },
            onApply = { updatedCrop ->
                viewModel.updateClip(selectedClip.id) { it.copy(cropConfig = updatedCrop) }
                showCropStudioDialog = false
            }
        )
    }

    if (showAutoDocDialog) {
        AutoDocumentaryBuilderDialog(
            isBangla = isBangla,
            onDismiss = { showAutoDocDialog = false },
            onGenerate = { topic, note ->
                showAutoDocDialog = false
                viewModel.generateAutoDocumentaryIntoCurrent(topic, note)
            }
        )
    }

    if (showRenameDialog) {
        var nextName by remember(currentProject.name) { mutableStateOf(currentProject.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
            containerColor = StudioSurfaceElevated,
            title = { Text(if (isBangla) "প্রজেক্টের নাম" else "Project Title", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = nextName,
                    onValueChange = { nextName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameProject(nextName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian)
                ) { Text(if (isBangla) "সেভ" else "Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text(if (isBangla) "বাতিল" else "Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun QuickCategoryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    hasArrow: Boolean,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasArrow) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun StatusTogglePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeContainer: Color,
    activeBorder: Color,
    activeContent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) activeContainer else Color(0xFF151923),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) activeBorder else StudioBorder),
        modifier = Modifier.height(28.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (active) activeContent else TextMuted, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = if (active) activeContent else TextMuted,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AutoDocumentaryBuilderDialog(
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onGenerate: (topic: String, scriptNote: String) -> Unit
) {
    var topic by remember { mutableStateOf("বাংলার অজানা ঐতিহাসিক রহস্য") }
    var scriptNote by remember { mutableStateOf("গোপন নথি ও পরিসংখ্যান বিশ্লেষণ অনুযায়ী অনুসন্ধানী প্রতিবেদন") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
        containerColor = StudioSurfaceElevated,
        title = {
            Text(
                text = if (isBangla) "অটো ডকুমেন্টারি স্টোরি বিল্ডার ✨" else "Auto Investigative Doc Builder",
                color = AmberDocumentary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBangla) "টপিক ও স্ক্রিপ্ট লিখলেই ম্যাপ রাডার, নথি হাইলাইট, ৬০-বার চার্ট, জ্যামিতিক বর্ডার ফ্রেম ও অটো-ডাকিং মিউজিকসহ সম্পূর্ণ ডকুমেন্টারি টাইমলাইন তৈরি হয়ে যাবে।" else "Enter topic & notes to auto-assemble a full multi-track documentary.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text(if (isBangla) "ডকুমেন্টারির শিরোনাম / টপিক" else "Topic") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberDocumentary, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scriptNote,
                    onValueChange = { scriptNote = it },
                    label = { Text(if (isBangla) "মূল অনুসন্ধানী নোট / স্ক্রিপ্ট" else "Investigation Summary") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPlayhead, unfocusedBorderColor = StudioBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(topic, scriptNote) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberDocumentary, contentColor = StudioObsidian),
                modifier = Modifier.testTag("confirm_auto_doc_btn")
            ) {
                Text(if (isBangla) "ডকুমেন্টারি তৈরি করুন" else "Build Documentary", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun TimelineSyncDiagnosticsDialog(
    project: com.example.domain.model.StudioProject,
    playheadMs: Long,
    isPlaying: Boolean,
    isBangla: Boolean,
    onResyncAll: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val totalStr = MediaProbeHelper.formatDurationReadable(project.totalDurationMs)
    val playheadStr = MediaProbeHelper.formatDurationReadable(playheadMs)
    val mediaClips = remember(project.clips) {
        project.clips.filter {
            it.mediaSource?.isVideo == true || it.trackType == TrackType.VOICEOVER || it.trackType == TrackType.MUSIC
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
        containerColor = StudioSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = CyanPlayhead)
                Text(
                    text = if (isBangla) "টাইমলাইন ও A/V সিঙ্ক স্ট্যাটাস" else "Timeline & A/V Sync Status",
                    color = AmberDocumentary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = StudioObsidian,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyanPlayhead.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isBangla) "মোট টাইমলাইন দৈর্ঘ্য: $totalStr (${project.clips.size} ক্লিপ)" else "Total Timeline: $totalStr (${project.clips.size} clips)",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBangla) "প্লেহেড: $playheadStr · অবস্থা: ${if (isPlaying) "চলছে (ওয়াল-ক্লক 1x)" else "বিরতি"}" else "Playhead: $playheadStr · State: ${if (isPlaying) "Playing" else "Paused"}",
                            color = CyanPlayhead,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = if (isBangla) "মাস্টার ভলিউম: ${(project.masterVolume * 100).toInt()}% · সর্বোচ্চ সীমা: ২ ঘণ্টা" else "Master Vol: ${(project.masterVolume * 100).toInt()}% · Max: 2h",
                            color = EmeraldAudio,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                if (mediaClips.isEmpty()) {
                    Text(
                        text = if (isBangla) "কোনো ভিডিও বা অডিও ক্লিপ এখনও যোগ করা হয়নি।" else "No video or audio clips added yet.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    mediaClips.forEach { c ->
                        val tlRange = "${MediaProbeHelper.formatDurationReadable(c.startMs)}–${MediaProbeHelper.formatDurationReadable(c.endMs)}"
                        val srcDur = if (c.sourceDurationMs > 0L) MediaProbeHelper.formatDurationReadable(c.sourceDurationMs) else MediaProbeHelper.formatDurationReadable(c.durationMs)
                        val trimRange = "${MediaProbeHelper.formatDurationReadable(c.trimStartMs)}–${MediaProbeHelper.formatDurationReadable(c.trimEndMs)}"
                        val audioStatus = when {
                            c.audioConfig.isMuted -> if (isBangla) "মিউট" else "Muted"
                            c.audioConfig.isSolo -> if (isBangla) "সোলো (${(c.audioConfig.volume * 100).toInt()}%)" else "Solo (${(c.audioConfig.volume * 100).toInt()}%)"
                            else -> "${(c.audioConfig.volume * 100).toInt()}%"
                        }
                        Surface(
                            onClick = { onSeekTo(c.startMs) },
                            color = StudioSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${c.trackType.labelBn}: ${c.title}",
                                    color = AmberDocumentary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBangla) "সোর্স: $srcDur · ট্রিম: $trimRange · স্পিড: %.2fx".format(c.playbackSpeed) else "Src: $srcDur · Trim: $trimRange · %.2fx".format(c.playbackSpeed),
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = if (isBangla) "টাইমলাইন: $tlRange · অডিও: $audioStatus" else "Timeline: $tlRange · Audio: $audioStatus",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResyncAll,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPlayhead, contentColor = StudioObsidian),
                modifier = Modifier.testTag("resync_media_button")
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBangla) "ডিউরেশন রিসিঙ্ক" else "Resync Durations", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বন্ধ করুন" else "Close", color = TextSecondary)
            }
        }
    )
}

