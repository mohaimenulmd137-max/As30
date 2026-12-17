package com.example.ui.editor

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProjectRepository
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioPreferences
import com.example.domain.engine.AudioSynthEngine
import com.example.domain.engine.CustomFontManager
import com.example.domain.engine.ExportResult
import com.example.domain.engine.LiveAudioPlaybackEngine
import com.example.domain.engine.MediaProbeHelper
import com.example.domain.engine.SpeedRampEngine
import com.example.domain.engine.VideoAudioExtractor
import com.example.domain.engine.AudioExtractionResult
import com.example.domain.engine.VideoExportEngine
import com.example.domain.engine.VoiceoverRecorder
import com.example.domain.model.AspectRatioPreset
import com.example.domain.model.AudioConfig
import com.example.domain.model.ClipAnimationProfile
import com.example.domain.model.ComparisonChartConfig
import com.example.domain.model.ExportFps
import com.example.domain.model.InvestigativeDocConfig
import com.example.domain.model.InvestigativeDocStyle
import com.example.domain.model.InvestigativeToolType
import com.example.domain.model.Keyframe
import com.example.domain.model.KeyframeEasing
import com.example.domain.model.LowerThirdTemplate
import com.example.domain.model.MediaSource
import com.example.domain.model.PresetCatalog
import com.example.domain.model.PreviewResolution
import com.example.domain.model.StudioFontOption
import com.example.domain.model.StudioProject
import com.example.domain.model.TextLayerConfig
import com.example.domain.model.TimelineClip
import com.example.domain.model.TrackLayerState
import com.example.domain.model.TrackType
import com.example.domain.model.TransitionType
import com.example.domain.model.UserAnimationPreset
import com.example.domain.model.VfxConfig
import com.example.domain.model.VfxEffectType
import com.example.domain.engine.export.DeviceCapabilityAnalyzer
import com.example.domain.engine.export.EncoderCapabilityReport
import com.example.domain.engine.export.ExportCodec
import com.example.domain.engine.export.ExportConfiguration
import com.example.domain.engine.export.ExportCoordinator
import com.example.domain.engine.export.ExportCoordinatorState
import com.example.domain.engine.export.ExportMode
import com.example.domain.engine.export.ExportProgressSnapshot
import com.example.domain.engine.export.ExportQuality
import com.example.domain.engine.export.ExportRecoveryRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(
        val progress: Float,
        val status: String,
        val snapshot: ExportProgressSnapshot? = null
    ) : ExportUiState
    data class Completed(val result: ExportResult) : ExportUiState
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(StudioDatabase.getInstance(application).projectDao())
    private val preferences = StudioPreferences(application)
    val voiceoverRecorder = VoiceoverRecorder(application)

    val isBanglaUi: StateFlow<Boolean> = preferences.isBanglaUi
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val userAnimationPresets: StateFlow<List<UserAnimationPreset>> = preferences.userAnimationPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _project = MutableStateFlow<StudioProject?>(null)
    val project: StateFlow<StudioProject?> = _project.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _previewDraftClip = MutableStateFlow<TimelineClip?>(null)
    val previewDraftClip: StateFlow<TimelineClip?> = _previewDraftClip.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _beforeAfterBypassAnim = MutableStateFlow(false)
    val beforeAfterBypassAnim: StateFlow<Boolean> = _beforeAfterBypassAnim.asStateFlow()

    private val _copiedKeyframe = MutableStateFlow<Keyframe?>(null)
    val copiedKeyframe: StateFlow<Keyframe?> = _copiedKeyframe.asStateFlow()

    private val _autoSaveLabel = MutableStateFlow("Saved")
    val autoSaveLabel: StateFlow<String> = _autoSaveLabel.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _isExtractingAudio = MutableStateFlow(false)
    val isExtractingAudio: StateFlow<Boolean> = _isExtractingAudio.asStateFlow()

    private val _audioStatusMessage = MutableStateFlow<String?>(null)
    val audioStatusMessage: StateFlow<String?> = _audioStatusMessage.asStateFlow()

    val exportState: StateFlow<ExportUiState> = ExportCoordinator.state
        .map { coord ->
            when (coord) {
                is ExportCoordinatorState.Idle -> ExportUiState.Idle
                is ExportCoordinatorState.Running -> ExportUiState.Exporting(
                    progress = coord.snapshot.progress,
                    status = coord.snapshot.statusText,
                    snapshot = coord.snapshot
                )
                is ExportCoordinatorState.Finished -> ExportUiState.Completed(coord.result)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ExportUiState.Idle)

    val exportRecoveryRecord: StateFlow<ExportRecoveryRecord?> = ExportCoordinator.recoveryRecord

    private val _capabilityReport = MutableStateFlow<EncoderCapabilityReport?>(null)
    val capabilityReport: StateFlow<EncoderCapabilityReport?> = _capabilityReport.asStateFlow()

    private val undoStack = ArrayDeque<StudioProject>()
    private val redoStack = ArrayDeque<StudioProject>()
    private val liveAudioEngine = LiveAudioPlaybackEngine()
    private var playbackJob: Job? = null
    private var replayStopJob: Job? = null
    private var saveJob: Job? = null
    private var lastTriggeredSfxClipId: String? = null
    private val mediaInsertMutex = Mutex()

    init {
        ExportCoordinator.refreshRecoveryState(application)
        refreshDeviceCapabilities()
    }

    fun refreshDeviceCapabilities() {
        val ratio = _project.value?.aspectRatio ?: AspectRatioPreset.LANDSCAPE_16_9
        viewModelScope.launch(Dispatchers.Default) {
            _capabilityReport.value = DeviceCapabilityAnalyzer.inspectDevice(getApplication(), ratio)
        }
    }

    @Volatile
    private var playbackAnchorWallMs: Long = 0L

    @Volatile
    private var playbackAnchorPlayheadMs: Long = 0L

    fun loadProject(projectId: String) {
        if (_project.value?.id == projectId) return
        viewModelScope.launch {
            _isPlaying.value = false
            playbackJob?.cancel()
            liveAudioEngine.clearCache()
            val loaded = repository.getProject(projectId) ?: return@launch
            val normalizedLayers = ensureAllTrackLayers(loaded.trackLayers)
            val repairedDuration = computeTotalDurationMs(loaded.clips)
            val ready = loaded.copy(
                trackLayers = normalizedLayers,
                totalDurationMs = repairedDuration
            )
            undoStack.clear()
            redoStack.clear()
            _canUndo.value = false
            _canRedo.value = false
            _project.value = ready
            _selectedClipId.value = ready.clips.firstOrNull()?.id
            _playheadMs.value = 0L
            liveAudioEngine.syncToPlayhead(getApplication(), ready, 0L, isPlaying = false, forceSeek = true)
        }
    }

    private fun ensureAllTrackLayers(existing: List<TrackLayerState>): List<TrackLayerState> {
        val map = existing.associateBy { it.trackType }
        return TrackType.entries.mapIndexed { idx, t ->
            map[t] ?: TrackLayerState(trackType = t, order = idx)
        }.sortedBy { it.order }
    }

    private fun commitProject(updated: StudioProject, pushUndo: Boolean = true) {
        val current = _project.value ?: return
        if (pushUndo) {
            undoStack.addLast(current)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
            _canUndo.value = undoStack.isNotEmpty()
            _canRedo.value = false
        }
        val recalculatedDuration = computeTotalDurationMs(updated.clips)
        val normalized = updated.copy(
            totalDurationMs = recalculatedDuration,
            lastEditedAt = System.currentTimeMillis(),
            trackLayers = ensureAllTrackLayers(updated.trackLayers)
        )
        _project.value = normalized
        liveAudioEngine.updateProjectSnapshot(normalized)
        if (_isPlaying.value) {
            liveAudioEngine.syncToPlayhead(getApplication(), normalized, _playheadMs.value, isPlaying = true, forceSeek = false)
        }
        scheduleAutoSave(normalized)
    }

    private fun scheduleAutoSave(project: StudioProject) {
        _autoSaveLabel.value = "Saving..."
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(450L)
            repository.saveProject(project)
            _autoSaveLabel.value = "Saved"
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _project.value?.let { redoStack.addLast(it) }
        _project.value = prev
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        liveAudioEngine.updateProjectSnapshot(prev)
        liveAudioEngine.syncToPlayhead(getApplication(), prev, _playheadMs.value, isPlaying = _isPlaying.value, forceSeek = true)
        scheduleAutoSave(prev)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        _project.value?.let { undoStack.addLast(it) }
        _project.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        liveAudioEngine.updateProjectSnapshot(next)
        liveAudioEngine.syncToPlayhead(getApplication(), next, _playheadMs.value, isPlaying = _isPlaying.value, forceSeek = true)
        scheduleAutoSave(next)
    }

    fun selectClip(clipId: String?) {
        if (clipId != null && clipId != _selectedClipId.value) {
            _previewDraftClip.value = null
        }
        _selectedClipId.value = clipId
    }

    fun seekTo(ms: Long) {
        val dur = _project.value?.totalDurationMs ?: 15_000L
        val clamped = ms.coerceIn(0L, dur)
        val nowWall = SystemClock.elapsedRealtime()
        playbackAnchorWallMs = nowWall
        playbackAnchorPlayheadMs = clamped
        _playheadMs.value = clamped
        _project.value?.let { proj ->
            liveAudioEngine.syncToPlayhead(
                context = getApplication(),
                project = proj,
                playheadMs = clamped,
                isPlaying = _isPlaying.value,
                forceSeek = true
            )
        }
    }

    fun stepFrame(deltaMs: Long) {
        replayStopJob?.cancel()
        _isPlaying.value = false
        playbackJob?.cancel()
        liveAudioEngine.pause()
        seekTo(_playheadMs.value + deltaMs)
    }

    fun togglePlayback() {
        replayStopJob?.cancel()
        if (_isPlaying.value) {
            _isPlaying.value = false
            playbackJob?.cancel()
            liveAudioEngine.pause()
        } else {
            val proj = _project.value ?: return
            val startFromMs = if (_playheadMs.value >= (proj.totalDurationMs - 40L).coerceAtLeast(0L)) {
                0L.also { _playheadMs.value = 0L }
            } else {
                _playheadMs.value
            }
            val nowWall = SystemClock.elapsedRealtime()
            playbackAnchorWallMs = nowWall
            playbackAnchorPlayheadMs = startFromMs
            _isPlaying.value = true
            lastTriggeredSfxClipId = null
            liveAudioEngine.startFrom(
                scope = viewModelScope,
                context = getApplication(),
                project = proj,
                startPlayheadMs = startFromMs,
                getLivePlayheadMs = { _playheadMs.value }
            )
            playbackJob = viewModelScope.launch {
                while (isActive && _isPlaying.value) {
                    delay(16L)
                    val activeProj = _project.value ?: break
                    val elapsed = (SystemClock.elapsedRealtime() - playbackAnchorWallMs).coerceAtLeast(0L)
                    val targetPlayheadMs = playbackAnchorPlayheadMs + elapsed
                    if (targetPlayheadMs >= activeProj.totalDurationMs) {
                        _playheadMs.value = activeProj.totalDurationMs
                        _isPlaying.value = false
                        liveAudioEngine.pause()
                        break
                    } else {
                        _playheadMs.value = targetPlayheadMs
                    }
                }
            }
        }
    }

    fun toggleBeforeAfterBypassAnim() {
        _beforeAfterBypassAnim.value = !_beforeAfterBypassAnim.value
    }

    fun replayClipAnimation(clipId: String, previewDurationMs: Long? = null) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        replayStopJob?.cancel()
        _beforeAfterBypassAnim.value = false
        if (_isPlaying.value) {
            _isPlaying.value = false
            playbackJob?.cancel()
            liveAudioEngine.stop()
        }
        _playheadMs.value = clip.startMs
        togglePlayback()
        val windowMs = previewDurationMs ?: clip.durationMs.coerceAtMost(15_000L)
        replayStopJob = viewModelScope.launch {
            delay(windowMs.coerceAtLeast(250L))
            if (_isPlaying.value) {
                _isPlaying.value = false
                playbackJob?.cancel()
                liveAudioEngine.stop()
            }
        }
    }

    fun renameProject(newName: String) {
        val proj = _project.value ?: return
        if (newName.isBlank()) return
        commitProject(proj.copy(name = newName.trim()))
    }

    fun cyclePreviewResolution() {
        val proj = _project.value ?: return
        val entries = PreviewResolution.entries
        val next = entries[(entries.indexOf(proj.previewResolution) + 1) % entries.size]
        commitProject(proj.copy(previewResolution = next))
    }

    fun setAspectRatio(ratio: AspectRatioPreset) {
        val proj = _project.value ?: return
        commitProject(proj.copy(aspectRatio = ratio))
    }

    fun toggleVideoPreview() {
        val proj = _project.value ?: return
        commitProject(proj.copy(videoTrackPreviewOn = !proj.videoTrackPreviewOn), pushUndo = false)
    }

    fun toggleEditMode() {
        val proj = _project.value ?: return
        commitProject(proj.copy(editModeOn = !proj.editModeOn), pushUndo = false)
    }

    fun toggleSafeZoneGuides() {
        val proj = _project.value ?: return
        commitProject(proj.copy(showSafeZoneGuides = !proj.showSafeZoneGuides), pushUndo = false)
    }

    fun setMasterVolume(volume: Float) {
        val proj = _project.value ?: return
        commitProject(proj.copy(masterVolume = volume.coerceIn(0f, 1.5f)), pushUndo = false)
    }

    fun moveTrackOrder(trackType: TrackType, delta: Int) {
        val proj = _project.value ?: return
        val sorted = proj.trackLayers.sortedBy { it.order }.toMutableList()
        val idx = sorted.indexOfFirst { it.trackType == trackType }
        if (idx < 0) return
        val targetIdx = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (idx == targetIdx) return
        val item = sorted.removeAt(idx)
        sorted.add(targetIdx, item)
        val reindexed = sorted.mapIndexed { i, state -> state.copy(order = i) }
        commitProject(proj.copy(trackLayers = reindexed))
    }

    fun toggleTrackVisibility(trackType: TrackType) {
        val proj = _project.value ?: return
        val updated = proj.trackLayers.map {
            if (it.trackType == trackType) it.copy(isVisible = !it.isVisible) else it
        }
        commitProject(proj.copy(trackLayers = updated))
    }

    fun toggleTrackLock(trackType: TrackType) {
        val proj = _project.value ?: return
        val updated = proj.trackLayers.map {
            if (it.trackType == trackType) it.copy(isLocked = !it.isLocked) else it
        }
        commitProject(proj.copy(trackLayers = updated))
    }

    private fun isClipLocked(proj: StudioProject, clip: TimelineClip): Boolean {
        if (clip.isLocked) return true
        return proj.trackLayers.firstOrNull { it.trackType == clip.trackType }?.isLocked == true
    }

    fun toggleClipLock(clipId: String) {
        val proj = _project.value ?: return
        val newClips = proj.clips.map { if (it.id == clipId) it.copy(isLocked = !it.isLocked) else it }
        commitProject(proj.copy(clips = newClips))
    }

    fun moveClipTime(clipId: String, newStartMs: Long, pushUndo: Boolean = false) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val siblings = proj.clips.filter {
            it.id != clipId && it.trackType == clip.trackType && it.laneIndex == clip.laneIndex
        }
        val clampedStart = resolveNonOverlappingStartMs(
            desiredStartMs = newStartMs.coerceAtLeast(0L),
            currentStartMs = clip.startMs,
            durationMs = clip.durationMs,
            siblings = siblings
        )
        val newClips = proj.clips.map { if (it.id == clipId) it.copy(startMs = clampedStart) else it }
        commitProject(proj.copy(clips = newClips), pushUndo = pushUndo)
    }

    fun trimClip(clipId: String, newStartMs: Long, newDurationMs: Long, pushUndo: Boolean = false) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val siblings = proj.clips.filter {
            it.id != clipId && it.trackType == clip.trackType && it.laneIndex == clip.laneIndex
        }
        val updatedClip = applyTrimClampedToSiblings(clip, newStartMs, newDurationMs, siblings)
        val newClips = proj.clips.map { if (it.id == clipId) updatedClip else it }
        commitProject(proj.copy(clips = newClips), pushUndo = pushUndo)
    }

    fun updateClipPlaybackSpeed(clipId: String, newSpeed: Float) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val updatedClip = computeSpeedAdjustedClip(clip, newSpeed)
        val newClips = proj.clips.map { if (it.id == clipId) updatedClip else it }
        commitProject(proj.copy(clips = newClips), pushUndo = true)
    }

    private fun findFreeLaneIndex(
        clips: List<TimelineClip>,
        trackType: TrackType,
        startMs: Long,
        endMs: Long,
        preferredLane: Int = 0,
        excludeId: String? = null
    ): Int {
        val trackClips = clips.filter { it.trackType == trackType && it.id != excludeId }
        fun laneOverlaps(lane: Int): Boolean {
            return trackClips.any { c ->
                c.laneIndex == lane && startMs < c.endMs - 40L && endMs > c.startMs + 40L
            }
        }
        if (!laneOverlaps(preferredLane)) return preferredLane
        for (candidate in preferredLane..12) {
            if (!laneOverlaps(candidate)) return candidate
        }
        for (candidate in 0 until preferredLane) {
            if (!laneOverlaps(candidate)) return candidate
        }
        return preferredLane
    }

    fun moveClipLane(clipId: String, delta: Int) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val nextLane = (clip.laneIndex + delta).coerceIn(0, 8)
        if (nextLane == clip.laneIndex) return
        val targetSiblings = proj.clips.filter {
            it.id != clipId && it.trackType == clip.trackType && it.laneIndex == nextLane
        }
        val resolvedStart = resolveNonOverlappingStartMs(
            desiredStartMs = clip.startMs,
            currentStartMs = clip.startMs,
            durationMs = clip.durationMs,
            siblings = targetSiblings
        )
        val newClips = proj.clips.map {
            if (it.id == clipId) it.copy(laneIndex = nextLane, startMs = resolvedStart) else it
        }
        commitProject(proj.copy(clips = newClips))
    }

    fun updateClip(clipId: String, pushUndo: Boolean = true, transform: (TimelineClip) -> TimelineClip) {
        val proj = _project.value ?: return
        val newClips = proj.clips.map { if (it.id == clipId) transform(it) else it }
        commitProject(proj.copy(clips = newClips), pushUndo = pushUndo)
    }

    fun updateDirectCanvasGesture(
        clipId: String,
        deltaXNorm: Float,
        deltaYNorm: Float,
        scaleFactor: Float,
        rotationDelta: Float
    ) {
        val proj = _project.value ?: return
        if (!proj.editModeOn) return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val localMs = (_playheadMs.value - clip.startMs).coerceIn(0L, clip.durationMs)

        val nearbyIdx = clip.keyframes.indexOfFirst { abs(it.timeOffsetMs - localMs) <= 350L }
        val updatedClip = if (nearbyIdx >= 0) {
            val kfs = clip.keyframes.toMutableList()
            val kf = kfs[nearbyIdx]
            kfs[nearbyIdx] = kf.copy(
                posX = (kf.posX + deltaXNorm).coerceIn(-0.6f, 0.6f),
                posY = (kf.posY + deltaYNorm).coerceIn(-0.6f, 0.6f),
                scale = (kf.scale * scaleFactor).coerceIn(0.25f, 3.5f),
                rotation = (kf.rotation + rotationDelta) % 360f
            )
            clip.copy(keyframes = kfs)
        } else {
            clip.copy(
                posX = (clip.posX + deltaXNorm).coerceIn(-0.6f, 0.6f),
                posY = (clip.posY + deltaYNorm).coerceIn(-0.6f, 0.6f),
                scale = (clip.scale * scaleFactor).coerceIn(0.25f, 3.5f),
                rotation = (clip.rotation + rotationDelta) % 360f
            )
        }
        commitProject(proj.copy(clips = proj.clips.map { if (it.id == clipId) updatedClip else it }), pushUndo = false)
    }

    fun addKeyframeAtPlayhead(clipId: String) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isClipLocked(proj, clip)) return
        val localMs = (_playheadMs.value - clip.startMs).coerceIn(0L, clip.durationMs)
        val existing = clip.keyframes.indexOfFirst { abs(it.timeOffsetMs - localMs) < 180L }
        val updatedKeyframes = if (existing >= 0) {
            clip.keyframes.toMutableList().apply { removeAt(existing) }
        } else {
            (clip.keyframes + Keyframe(
                timeOffsetMs = localMs,
                posX = clip.posX,
                posY = clip.posY,
                scale = clip.scale,
                rotation = clip.rotation,
                opacity = clip.opacity,
                blurRadius = clip.animationProfile.blurRadius
            )).sortedBy { it.timeOffsetMs }
        }
        updateClip(clipId) { it.copy(keyframes = updatedKeyframes) }
    }

    fun deleteKeyframe(clipId: String, kfId: String) {
        updateClip(clipId) { clip ->
            clip.copy(keyframes = clip.keyframes.filterNot { it.id == kfId })
        }
    }

    fun moveKeyframe(clipId: String, kfId: String, deltaMs: Long) {
        updateClip(clipId) { clip ->
            val updated = clip.keyframes.map { kf ->
                if (kf.id == kfId) kf.copy(timeOffsetMs = (kf.timeOffsetMs + deltaMs).coerceIn(0L, clip.durationMs)) else kf
            }.sortedBy { it.timeOffsetMs }
            clip.copy(keyframes = updated)
        }
    }

    fun updateKeyframeEasing(clipId: String, kfId: String, easing: KeyframeEasing) {
        updateClip(clipId) { clip ->
            clip.copy(keyframes = clip.keyframes.map { if (it.id == kfId) it.copy(easing = easing) else it })
        }
    }

    fun copyKeyframe(kf: Keyframe) {
        _copiedKeyframe.value = kf
    }

    fun pasteKeyframeAtPlayhead(clipId: String) {
        val src = _copiedKeyframe.value ?: return
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        val localMs = (_playheadMs.value - clip.startMs).coerceIn(0L, clip.durationMs)
        val pasted = src.copy(id = UUID.randomUUID().toString(), timeOffsetMs = localMs)
        val merged = (clip.keyframes.filterNot { abs(it.timeOffsetMs - localMs) < 120L } + pasted).sortedBy { it.timeOffsetMs }
        updateClip(clipId) { it.copy(keyframes = merged) }
    }

    fun saveUserAnimationPreset(name: String, profile: ClipAnimationProfile) {
        viewModelScope.launch {
            preferences.saveUserAnimationPreset(UserAnimationPreset(name = name.trim().ifBlank { "Custom Motion" }, profile = profile))
        }
    }

    fun renameUserAnimationPreset(presetId: String, newName: String) {
        viewModelScope.launch { preferences.renameUserAnimationPreset(presetId, newName) }
    }

    fun deleteUserAnimationPreset(presetId: String) {
        viewModelScope.launch { preferences.deleteUserAnimationPreset(presetId) }
    }

    fun applyUserAnimationPreset(clipId: String, preset: UserAnimationPreset) {
        val prof = preset.profile
        updateClip(clipId) { clip ->
            clip.copy(
                animationProfile = prof,
                inAnimationId = if (prof.inSlot.enabled) prof.inSlot.animationId else "in_none",
                loopAnimationId = if (prof.loopSlot.enabled) prof.loopSlot.animationId else "loop_none",
                outAnimationId = if (prof.outSlot.enabled) prof.outSlot.animationId else "out_none"
            )
        }
    }

    fun addMediaClip(uri: Uri, isVideoHint: Boolean? = null, label: String? = null) {
        viewModelScope.launch {
            mediaInsertMutex.withLock {
                val added = insertMediaClipLocked(uri, isVideoHint, label) ?: return@withLock
                _selectedClipId.value = added.id
                seekTo(added.startMs)
            }
        }
    }

    fun addMediaClips(items: List<Pair<Uri, Boolean?>>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            mediaInsertMutex.withLock {
                var firstAdded: TimelineClip? = null
                var lastAdded: TimelineClip? = null
                items.forEach { (uri, hint) ->
                    val added = insertMediaClipLocked(uri, hint, label = null)
                    if (added != null) {
                        if (firstAdded == null) firstAdded = added
                        lastAdded = added
                    }
                }
                val focus = firstAdded ?: lastAdded ?: return@withLock
                _selectedClipId.value = (lastAdded ?: focus).id
                seekTo(focus.startMs)
            }
        }
    }

    private suspend fun insertMediaClipLocked(
        uri: Uri,
        isVideoHint: Boolean? = null,
        label: String? = null
    ): TimelineClip? {
        val probed = withContext(Dispatchers.IO) {
            MediaProbeHelper.probeMedia(getApplication(), uri, hintIsVideo = isVideoHint, fallbackDurationMs = 5_000L)
        }
        val isVideo = probed.isVideo
        val realDuration = if (isVideo) probed.durationMs else 5_000L
        val sourceDur = if (isVideo) realDuration else 0L
        val resolvedLabel = label ?: if (isVideo) "ভিডিও ক্লিপ" else "ছবি ক্লিপ"
        val proj = _project.value ?: return null
        val lane0Clips = proj.clips.filter { it.trackType == TrackType.VIDEO && it.laneIndex == 0 }
        val startAt = lane0Clips.maxOfOrNull { it.endMs } ?: 0L
        val clip = TimelineClip(
            trackType = TrackType.VIDEO,
            laneIndex = 0,
            title = resolvedLabel.take(24),
            startMs = startAt,
            durationMs = realDuration,
            sourceDurationMs = sourceDur,
            trimStartMs = 0L,
            playbackSpeed = 1.0f,
            audioConfig = AudioConfig(
                volume = if (isVideo && probed.hasAudio) 1.0f else if (isVideo) 1.0f else 0f,
                fadeInMs = 50L,
                fadeOutMs = 120L
            ),
            mediaSource = MediaSource(
                uriString = uri.toString(),
                isVideo = isVideo,
                label = resolvedLabel,
                sourceWidth = probed.width,
                sourceHeight = probed.height
            )
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        return clip
    }

    fun addGraphicOverlayUri(uri: Uri, label: String) {
        val proj = _project.value ?: return
        val dur = 4_500L
        val startAt = resolveSequentialStartAt(proj.clips, TrackType.GRAPHICS, _playheadMs.value, dur, laneIndex = 0)
        val clip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            laneIndex = 0,
            title = label.take(22),
            startMs = startAt,
            durationMs = dur,
            scale = 0.65f,
            inAnimationId = "in_zoom_pop",
            outAnimationId = "out_fade",
            mediaSource = MediaSource(uriString = uri.toString(), isVideo = false, label = label)
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
    }

    fun addTextClip(template: LowerThirdTemplate = LowerThirdTemplate.NONE) {
        val proj = _project.value ?: return
        val isDoc = template != LowerThirdTemplate.NONE
        val track = if (isDoc) TrackType.GRAPHICS else TrackType.TEXT
        val dur = 4_500L
        val startAt = resolveSequentialStartAt(proj.clips, track, _playheadMs.value, dur, laneIndex = 0)
        val clip = TimelineClip(
            trackType = track,
            laneIndex = 0,
            title = if (isDoc) template.labelBn else "বাংলা টেক্সট",
            startMs = startAt,
            durationMs = dur,
            posY = if (isDoc) 0.25f else 0f,
            inAnimationId = if (isDoc) "in_slide_left" else "in_zoom_pop",
            outAnimationId = "out_fade",
            lockedSfxId = if (isDoc) "sfx_pop_1" else null,
            textConfig = TextLayerConfig(
                text = when (template) {
                    LowerThirdTemplate.DOCUMENTARY_DATE_CARD -> "১৯৭১ · ঐতিহাসিক আর্কাইভ"
                    LowerThirdTemplate.NEWS_LOWER_THIRD -> "ঢাকা স্টুডিও · লাইভ ন্যারেটিভ"
                    LowerThirdTemplate.CINEMA_CHAPTER -> "অধ্যায় ১ · সূচনা"
                    LowerThirdTemplate.MINIMAL_CAPTION -> "সুন্দর বাংলা ক্যাপশন"
                    LowerThirdTemplate.NONE -> "নতুন মোশন টেক্সট"
                },
                subtitle = if (isDoc) "ChitraFlow Documentary" else "",
                fontId = if (isDoc) StudioFontOption.NOTO_SERIF_BENGALI.id else StudioFontOption.HIND_SILIGURI.id,
                karaokeHighlight = template == LowerThirdTemplate.NONE,
                lowerThirdTemplate = template
            )
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
    }

    fun importCustomFont(clipId: String, uri: Uri) {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                CustomFontManager.importFontFromUri(getApplication(), uri)
            } ?: return@launch
            val (fontPath, fontName) = imported
            updateClip(clipId) { clip ->
                val currentText = clip.textConfig ?: TextLayerConfig()
                clip.copy(
                    textConfig = currentText.copy(
                        customFontPath = fontPath,
                        customFontName = fontName
                    )
                )
            }
        }
    }

    fun addAdjustmentLayer() {
        val proj = _project.value ?: return
        val dur = 5_000L
        val startAt = resolveSequentialStartAt(proj.clips, TrackType.ADJUSTMENT, _playheadMs.value, dur, laneIndex = 0)
        val clip = TimelineClip(
            trackType = TrackType.ADJUSTMENT,
            laneIndex = 0,
            title = "Lumetri Adjustment",
            startMs = startAt,
            durationMs = dur,
            colorGrade = PresetCatalog.lumetriPresets[1].grade
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
    }

    fun addVfxClip(effectType: VfxEffectType = VfxEffectType.ANAMORPHIC_FLARE) {
        val proj = _project.value ?: return
        val dur = 5_000L
        val startAt = resolveSequentialStartAt(proj.clips, TrackType.VFX, _playheadMs.value, dur, laneIndex = 0)
        val clip = buildVfxClip(effectType = effectType, startMs = startAt, laneIndex = 0)
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
        _previewDraftClip.value = null
    }

    fun previewVfxEffect(effectType: VfxEffectType) {
        val proj = _project.value ?: return
        val selected = proj.clips.firstOrNull { it.id == _selectedClipId.value }
        if (selected?.vfxConfig != null) {
            updateClip(selected.id) {
                it.copy(
                    title = effectType.labelBn,
                    vfxConfig = (it.vfxConfig ?: VfxConfig()).copy(effectType = effectType)
                )
            }
            _previewDraftClip.value = null
            return
        }
        val existingDraftVfx = _previewDraftClip.value?.vfxConfig
        val nextConfig = (existingDraftVfx ?: VfxConfig(intensity = 0.72f, speed = 1f)).copy(effectType = effectType)
        _previewDraftClip.value = buildVfxClip(
            effectType = effectType,
            startMs = _playheadMs.value,
            laneIndex = 0,
            overrideId = PREVIEW_DRAFT_CLIP_ID,
            vfxConfigOverride = nextConfig
        )
    }

    private fun buildVfxClip(
        effectType: VfxEffectType,
        startMs: Long,
        laneIndex: Int,
        overrideId: String? = null,
        vfxConfigOverride: VfxConfig? = null
    ): TimelineClip {
        val base = TimelineClip(
            trackType = TrackType.VFX,
            laneIndex = laneIndex,
            title = effectType.labelBn,
            startMs = startMs,
            durationMs = 5_000L,
            vfxConfig = vfxConfigOverride ?: VfxConfig(effectType = effectType, intensity = 0.72f, speed = 1f)
        )
        return if (overrideId != null) base.copy(id = overrideId) else base
    }

    fun addComparisonChartClip(barCount: Int = 0) {
        val proj = _project.value ?: return
        val safeCount = barCount.coerceIn(0, 100)
        val bars = if (safeCount == 0) emptyList() else PresetCatalog.generateDefaultBars(safeCount.coerceAtMost(60))
        val dur = 6_000L
        val startAt = resolveSequentialStartAt(proj.clips, TrackType.GRAPHICS, _playheadMs.value, dur, laneIndex = 0)
        val clip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            laneIndex = 0,
            title = if (safeCount == 0) "কাস্টম চার্ট (০)" else "তুলনামূলক চার্ট ($safeCount)",
            startMs = startAt,
            durationMs = dur,
            inAnimationId = "in_slide_up",
            outAnimationId = "out_fade",
            lockedSfxId = "sfx_whoosh_1",
            chartConfig = ComparisonChartConfig(
                title = "কাস্টম ডেটা ও গ্রাফ চার্ট",
                unitSuffix = "%",
                barCount = safeCount,
                isHorizontal = true,
                sortDescending = true,
                animateGrowth = true,
                bars = bars
            )
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
    }

    fun addInvestigativeClip(toolType: InvestigativeToolType) {
        val style = InvestigativeDocStyle.defaultForTool(toolType)
        addInvestigativeClipWithStyle(style, overrideToolType = toolType)
    }

    fun addInvestigativeClipWithStyle(
        style: InvestigativeDocStyle,
        overrideToolType: InvestigativeToolType? = null
    ) {
        val proj = _project.value ?: return
        val dur = 5_500L
        val startAt = resolveSequentialStartAt(proj.clips, TrackType.GRAPHICS, _playheadMs.value, dur, laneIndex = 0)
        val clip = buildInvestigativeClip(
            style = style,
            overrideToolType = overrideToolType,
            startMs = startAt,
            laneIndex = 0
        )
        commitProject(proj.copy(clips = proj.clips + clip))
        _selectedClipId.value = clip.id
        _previewDraftClip.value = null
    }

    fun previewInvestigativeStyle(
        style: InvestigativeDocStyle,
        overrideToolType: InvestigativeToolType? = null
    ) {
        val proj = _project.value ?: return
        val selected = proj.clips.firstOrNull { it.id == _selectedClipId.value }
        if (selected?.investigativeConfig != null) {
            if (overrideToolType != null) {
                applyInvestigativeToolToClip(selected.id, overrideToolType)
            } else {
                applyInvestigativeStyleToClip(selected.id, style)
            }
            _previewDraftClip.value = null
            return
        }
        val existingDraft = _previewDraftClip.value?.investigativeConfig
        val freshClip = buildInvestigativeClip(
            style = style,
            overrideToolType = overrideToolType,
            startMs = _playheadMs.value,
            laneIndex = 0,
            overrideId = PREVIEW_DRAFT_CLIP_ID
        )
        // Preserve user's custom edited headline/body if they edited it in preview while browsing styles
        val prevPreset = existingDraft?.stylePreset
        val updatedDraft = if (existingDraft != null && prevPreset != null && freshClip.investigativeConfig != null) {
            val userCustomizedHeadline = existingDraft.headline != prevPreset.defaultHeadlineBn && existingDraft.headline.isNotBlank()
            val userCustomizedBody = existingDraft.bodyText != prevPreset.defaultBodyBn && existingDraft.bodyText.isNotBlank()
            freshClip.copy(
                investigativeConfig = freshClip.investigativeConfig.copy(
                    headline = if (userCustomizedHeadline) existingDraft.headline else freshClip.investigativeConfig.headline,
                    bodyText = if (userCustomizedBody) existingDraft.bodyText else freshClip.investigativeConfig.bodyText
                )
            )
        } else {
            freshClip
        }
        _previewDraftClip.value = updatedDraft
    }

    fun updatePreviewDraftClip(transform: (TimelineClip) -> TimelineClip) {
        val current = _previewDraftClip.value ?: return
        _previewDraftClip.value = transform(current)
    }

    fun commitPreviewDraftToTimeline() {
        val proj = _project.value ?: return
        val draft = _previewDraftClip.value ?: return
        val startAt = resolveSequentialStartAt(proj.clips, draft.trackType, _playheadMs.value, draft.durationMs, laneIndex = 0)
        val committed = draft.copy(
            id = UUID.randomUUID().toString(),
            startMs = startAt,
            laneIndex = 0
        )
        commitProject(proj.copy(clips = proj.clips + committed))
        _selectedClipId.value = committed.id
        _previewDraftClip.value = null
    }

    fun discardPreviewDraft() {
        _previewDraftClip.value = null
    }

    private fun buildInvestigativeClip(
        style: InvestigativeDocStyle,
        overrideToolType: InvestigativeToolType? = null,
        startMs: Long,
        laneIndex: Int,
        overrideId: String? = null
    ): TimelineClip {
        val effectiveTool = overrideToolType ?: style.mappedToolType
        val isCounter = style.supportsCounter || effectiveTool == InvestigativeToolType.STAT_YEAR_COUNTER
        val defaultConfig = InvestigativeDocConfig(
            toolType = if (effectiveTool == InvestigativeToolType.NONE) InvestigativeToolType.EVIDENCE_HIGHLIGHTER else effectiveTool,
            stylePreset = style,
            badgeTag = style.defaultBadge,
            sourceCitation = style.defaultCitationBn,
            headline = style.defaultHeadlineBn,
            bodyText = style.defaultBodyBn,
            pointALabel = "ঢাকা",
            pointBLabel = "চট্টগ্রাম",
            counterStart = when (style) {
                InvestigativeDocStyle.POLL_SURVEY_THERMOMETER -> 0
                InvestigativeDocStyle.MONEY_TRAIL_LEDGER -> 10
                InvestigativeDocStyle.FLIGHT_BLACKBOX_TELEMETRY -> 35000
                else -> 1952
            },
            counterEnd = when (style) {
                InvestigativeDocStyle.POLL_SURVEY_THERMOMETER -> 87
                InvestigativeDocStyle.MONEY_TRAIL_LEDGER -> 450
                InvestigativeDocStyle.FLIGHT_BLACKBOX_TELEMETRY -> 1200
                else -> 2026
            },
            counterPrefix = if (style == InvestigativeDocStyle.MONEY_TRAIL_LEDGER) "৳" else "",
            counterSuffix = when {
                style == InvestigativeDocStyle.POLL_SURVEY_THERMOMETER -> "%"
                style == InvestigativeDocStyle.MONEY_TRAIL_LEDGER -> " কোটি"
                style == InvestigativeDocStyle.FLIGHT_BLACKBOX_TELEMETRY -> " ft"
                isCounter -> " সাল"
                else -> ""
            },
            accentHex = style.defaultAccentHex
        )
        val base = TimelineClip(
            trackType = TrackType.GRAPHICS,
            laneIndex = laneIndex,
            title = style.labelBn.take(20),
            startMs = startMs,
            durationMs = 5_500L,
            inAnimationId = "in_cinema_reveal",
            outAnimationId = "out_fade",
            lockedSfxId = "sfx_type_1",
            investigativeConfig = defaultConfig
        )
        return if (overrideId != null) base.copy(id = overrideId) else base
    }

    fun applyInvestigativeStyleToClip(clipId: String, style: InvestigativeDocStyle) {
        updateClip(clipId) { clip ->
            val current = clip.investigativeConfig ?: return@updateClip clip
            clip.copy(
                title = style.labelBn.take(20),
                investigativeConfig = current.copy(
                    toolType = style.mappedToolType,
                    stylePreset = style,
                    badgeTag = style.defaultBadge,
                    accentHex = style.defaultAccentHex
                )
            )
        }
    }

    fun applyInvestigativeToolToClip(clipId: String, toolType: InvestigativeToolType) {
        val defaultStyle = InvestigativeDocStyle.defaultForTool(toolType)
        updateClip(clipId) { clip ->
            val current = clip.investigativeConfig ?: return@updateClip clip
            clip.copy(
                title = toolType.labelBn.take(20),
                investigativeConfig = current.copy(
                    toolType = toolType,
                    stylePreset = defaultStyle,
                    badgeTag = defaultStyle.defaultBadge,
                    accentHex = defaultStyle.defaultAccentHex
                )
            )
        }
    }

    fun applyTransitionToAllClips(
        transitionIn: TransitionType,
        inDurationMs: Long,
        transitionOut: TransitionType,
        outDurationMs: Long
    ) {
        val proj = _project.value ?: return
        val safeInDur = inDurationMs.coerceIn(200L, 2500L)
        val safeOutDur = outDurationMs.coerceIn(200L, 2500L)
        val updated = proj.clips.map { clip ->
            if (clip.trackType == TrackType.VIDEO && !isClipLocked(proj, clip)) {
                clip.copy(
                    transitionIn = transitionIn,
                    transitionOut = transitionOut,
                    transitionInDurationMs = safeInDur,
                    transitionOutDurationMs = safeOutDur
                )
            } else {
                clip
            }
        }
        commitProject(proj.copy(clips = updated))
    }

    fun ensureChartClipForStudio(): TimelineClip? {
        val proj = _project.value ?: return null
        val selected = proj.clips.firstOrNull { it.id == _selectedClipId.value }
        if (selected?.chartConfig != null) return selected
        addComparisonChartClip(0)
        val latestProj = _project.value ?: return null
        return latestProj.clips.firstOrNull { it.id == _selectedClipId.value }
    }

    fun ensureMapClipForStudio(): TimelineClip? {
        val proj = _project.value ?: return null
        val selected = proj.clips.firstOrNull { it.id == _selectedClipId.value }
        if (selected?.investigativeConfig?.toolType == InvestigativeToolType.MAP_RADAR_ROUTE) return selected
        addInvestigativeClip(InvestigativeToolType.MAP_RADAR_ROUTE)
        val latestProj = _project.value ?: return null
        return latestProj.clips.firstOrNull { it.id == _selectedClipId.value }
    }

    fun addOrUpdateMapAnimationClip(
        mapConfig: com.example.domain.map.UniversalMapConfig,
        existingClipId: String? = null
    ) {
        val proj = _project.value ?: return
        val resolvedDur = mapConfig.durationMs.coerceIn(1_000L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
        val cleanMapConfig = if (mapConfig.durationMs == resolvedDur) mapConfig else mapConfig.copy(durationMs = resolvedDur)
        val ensuredLayers = proj.trackLayers.map {
            if (it.trackType == TrackType.GRAPHICS) it.copy(isVisible = true) else it
        }
        val existing = existingClipId?.let { id -> proj.clips.firstOrNull { it.id == id && it.mapConfig != null } }
        if (existing != null) {
            val updated = proj.clips.map { clip ->
                if (clip.id == existing.id) {
                    clip.copy(
                        title = cleanMapConfig.title.take(22).ifBlank { "ম্যাপ অ্যানিমেশন" },
                        durationMs = resolvedDur,
                        sourceDurationMs = 0L,
                        mapConfig = cleanMapConfig
                    )
                } else clip
            }
            commitProject(proj.copy(trackLayers = ensuredLayers, clips = updated))
            _selectedClipId.value = existing.id
            if (_playheadMs.value !in existing.startMs..(existing.startMs + resolvedDur - 80L).coerceAtLeast(existing.startMs)) {
                seekTo(existing.startMs + minOf(resolvedDur / 4L, 800L))
            }
        } else {
            val startAt = resolveSequentialStartAt(proj.clips, TrackType.GRAPHICS, _playheadMs.value, resolvedDur, laneIndex = 0)
            val clip = TimelineClip(
                trackType = TrackType.GRAPHICS,
                laneIndex = 0,
                title = cleanMapConfig.title.take(22).ifBlank { "ম্যাপ অ্যানিমেশন" },
                startMs = startAt,
                durationMs = resolvedDur,
                sourceDurationMs = 0L,
                inAnimationId = "in_fade",
                outAnimationId = "out_fade",
                mapConfig = cleanMapConfig
            )
            commitProject(proj.copy(trackLayers = ensuredLayers, clips = proj.clips + clip))
            _selectedClipId.value = clip.id
            seekTo(startAt + minOf(resolvedDur / 4L, 800L))
        }
    }

    fun generateAutoDocumentaryIntoCurrent(topic: String, scriptNote: String) {
        val proj = _project.value ?: return
        val generated = PresetCatalog.buildAutoInvestigativeDocumentary(topic, scriptNote)
        val merged = proj.copy(
            name = generated.name,
            aspectRatio = generated.aspectRatio,
            totalDurationMs = generated.totalDurationMs,
            clips = generated.clips
        )
        commitProject(merged)
        _selectedClipId.value = merged.clips.firstOrNull()?.id
        _playheadMs.value = 0L
    }

    fun addAudioClip(uri: Uri?, label: String, isVoiceover: Boolean, recordedPath: String? = null, durationMs: Long = 6_000L) {
        viewModelScope.launch {
            val resolvedDuration = if (uri != null && recordedPath == null) {
                withContext(Dispatchers.IO) {
                    MediaProbeHelper.probeDurationMs(getApplication(), uri, fallbackMs = durationMs)
                }
            } else {
                durationMs
            }
            val proj = _project.value ?: return@launch
            val safeDur = resolvedDuration.coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
            val track = if (isVoiceover) TrackType.VOICEOVER else TrackType.MUSIC
            val startAt = resolveSequentialStartAt(proj.clips, track, _playheadMs.value, safeDur, laneIndex = 0)
            val clip = TimelineClip(
                trackType = track,
                laneIndex = 0,
                title = label,
                startMs = startAt,
                durationMs = safeDur,
                sourceDurationMs = safeDur,
                trimStartMs = 0L,
                playbackSpeed = 1.0f,
                audioConfig = AudioConfig(
                    volume = if (isVoiceover) 1.15f else 0.78f,
                    fadeInMs = 80L,
                    fadeOutMs = 150L,
                    autoDuckingEnabled = !isVoiceover,
                    noiseReductionEnabled = isVoiceover,
                    audioPath = recordedPath ?: uri?.toString(),
                    waveformSeed = (System.currentTimeMillis() % 97).toInt()
                )
            )
            commitProject(proj.copy(clips = proj.clips + clip))
            _selectedClipId.value = clip.id
            _project.value?.let { updatedProj ->
                liveAudioEngine.syncToPlayhead(
                    context = getApplication(),
                    project = updatedProj,
                    playheadMs = _playheadMs.value,
                    isPlaying = _isPlaying.value,
                    forceSeek = true
                )
            }
        }
    }

    fun dismissAudioStatusMessage() {
        _audioStatusMessage.value = null
    }

    fun importAudioOrExtractFromVideo(uri: Uri, forceExtractAsVideo: Boolean = false) {
        viewModelScope.launch {
            _isExtractingAudio.value = true
            try {
                val app = getApplication<Application>()
                val summary = withContext(Dispatchers.IO) {
                    VideoAudioExtractor.inspectUriTracks(app, uri.toString())
                }
                if (!summary.hasAudio) {
                    _audioStatusMessage.value = if (isBanglaUi.value) {
                        "এই ফাইলে কোনো অডিও ট্র্যাক নেই"
                    } else {
                        "No audio track found in this file"
                    }
                    return@launch
                }

                if (summary.hasVideo || forceExtractAsVideo) {
                    val result = withContext(Dispatchers.IO) {
                        VideoAudioExtractor.extractAudioFromSource(app, uri.toString())
                    }
                    when (result) {
                        is AudioExtractionResult.Success -> {
                            insertExtractedAudioClip(
                                audioPath = result.outputFilePath,
                                label = result.displayLabel,
                                durationMs = result.durationMs
                            )
                            _audioStatusMessage.value = if (isBanglaUi.value) {
                                "ভিডিও থেকে অডিও আলাদা করে যুক্ত হয়েছে"
                            } else {
                                "Audio extracted from video"
                            }
                        }
                        AudioExtractionResult.NoAudioTrack -> {
                            _audioStatusMessage.value = if (isBanglaUi.value) {
                                "এই ভিডিওতে কোনো অডিও ট্র্যাক নেই"
                            } else {
                                "Selected video has no audio track"
                            }
                        }
                        is AudioExtractionResult.Error -> {
                            _audioStatusMessage.value = result.reason
                        }
                    }
                } else {
                    val fileLabel = withContext(Dispatchers.IO) {
                        VideoAudioExtractor.resolveDisplayName(app, uri)
                            ?.substringBeforeLast('.')
                            ?.takeIf { it.isNotBlank() }
                    } ?: "ব্যাকগ্রাউন্ড মিউজিক"
                    addAudioClip(uri, fileLabel, isVoiceover = false, durationMs = summary.durationMs)
                    _audioStatusMessage.value = if (isBanglaUi.value) {
                        "অডিও ফাইল যুক্ত হয়েছে"
                    } else {
                        "Audio file added"
                    }
                }
            } finally {
                _isExtractingAudio.value = false
            }
        }
    }

    fun extractAudioFromTimelineVideoClip(videoClipId: String) {
        val snapshotProj = _project.value ?: return
        val sourceClip = snapshotProj.clips.firstOrNull { it.id == videoClipId } ?: return
        val mediaSrc = sourceClip.mediaSource ?: return
        val uriStr = mediaSrc.uriString?.takeIf { it.isNotBlank() } ?: return
        if (!mediaSrc.isVideo) return

        viewModelScope.launch {
            _isExtractingAudio.value = true
            try {
                val app = getApplication<Application>()
                val result = withContext(Dispatchers.IO) {
                    VideoAudioExtractor.extractAudioFromSource(
                        context = app,
                        sourceUriOrPath = uriStr,
                        customLabel = "${sourceClip.title.take(18)} (অডিও)"
                    )
                }
                when (result) {
                    is AudioExtractionResult.Success -> {
                        var createdClipId: String? = null
                        mediaInsertMutex.withLock {
                            val latestProj = _project.value ?: return@withLock
                            val latestVideo = latestProj.clips.firstOrNull { it.id == videoClipId } ?: sourceClip
                            val safeSrcDur = result.durationMs.coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
                            val safeTrim = latestVideo.trimStartMs.coerceIn(0L, (safeSrcDur - 200L).coerceAtLeast(0L))
                            val targetLane = findNonOverlappingAudioLane(
                                clips = latestProj.clips,
                                startMs = latestVideo.startMs,
                                durationMs = latestVideo.durationMs
                            )
                            val extractedClip = TimelineClip(
                                trackType = TrackType.MUSIC,
                                laneIndex = targetLane,
                                title = result.displayLabel,
                                startMs = latestVideo.startMs,
                                durationMs = latestVideo.durationMs,
                                sourceDurationMs = safeSrcDur,
                                trimStartMs = safeTrim,
                                playbackSpeed = latestVideo.playbackSpeed,
                                speedRamp = latestVideo.speedRamp,
                                audioConfig = AudioConfig(
                                    volume = latestVideo.audioConfig.volume.coerceIn(0.1f, 1.5f),
                                    fadeInMs = latestVideo.audioConfig.fadeInMs,
                                    fadeOutMs = latestVideo.audioConfig.fadeOutMs,
                                    autoDuckingEnabled = false,
                                    audioPath = result.outputFilePath,
                                    waveformSeed = (System.currentTimeMillis() % 97).toInt()
                                )
                            )
                            val updatedClips = latestProj.clips.map { c ->
                                if (c.id == videoClipId) c.copy(audioConfig = c.audioConfig.copy(isMuted = true)) else c
                            } + extractedClip
                            commitProject(latestProj.copy(clips = updatedClips))
                            createdClipId = extractedClip.id
                        }
                        createdClipId?.let { newId ->
                            _selectedClipId.value = newId
                        }
                        _project.value?.let { updatedProj ->
                            liveAudioEngine.syncToPlayhead(
                                context = app,
                                project = updatedProj,
                                playheadMs = _playheadMs.value,
                                isPlaying = _isPlaying.value,
                                forceSeek = true
                            )
                        }
                        _audioStatusMessage.value = if (isBanglaUi.value) {
                            "ভিডিওর অডিও আলাদা করা হয়েছে এবং মূল ভিডিও মিউট হয়েছে"
                        } else {
                            "Audio extracted to timeline & video muted"
                        }
                    }
                    AudioExtractionResult.NoAudioTrack -> {
                        _audioStatusMessage.value = if (isBanglaUi.value) {
                            "এই ভিডিও ক্লিপে কোনো অডিও ট্র্যাক নেই"
                        } else {
                            "No audio track in this video clip"
                        }
                    }
                    is AudioExtractionResult.Error -> {
                        _audioStatusMessage.value = result.reason
                    }
                }
            } finally {
                _isExtractingAudio.value = false
            }
        }
    }

    private suspend fun insertExtractedAudioClip(
        audioPath: String,
        label: String,
        durationMs: Long
    ) {
        var newId: String? = null
        mediaInsertMutex.withLock {
            val proj = _project.value ?: return@withLock
            val safeDur = durationMs.coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
            val startAt = resolveSequentialStartAt(proj.clips, TrackType.MUSIC, _playheadMs.value, safeDur, laneIndex = 0)
            val clip = TimelineClip(
                trackType = TrackType.MUSIC,
                laneIndex = 0,
                title = label,
                startMs = startAt,
                durationMs = safeDur,
                sourceDurationMs = safeDur,
                trimStartMs = 0L,
                playbackSpeed = 1.0f,
                audioConfig = AudioConfig(
                    volume = 0.90f,
                    fadeInMs = 80L,
                    fadeOutMs = 150L,
                    autoDuckingEnabled = false,
                    audioPath = audioPath,
                    waveformSeed = (System.currentTimeMillis() % 97).toInt()
                )
            )
            commitProject(proj.copy(clips = proj.clips + clip))
            newId = clip.id
        }
        newId?.let { _selectedClipId.value = it }
        _project.value?.let { updatedProj ->
            liveAudioEngine.syncToPlayhead(
                context = getApplication(),
                project = updatedProj,
                playheadMs = _playheadMs.value,
                isPlaying = _isPlaying.value,
                forceSeek = true
            )
        }
    }

    private fun findNonOverlappingAudioLane(
        clips: List<TimelineClip>,
        startMs: Long,
        durationMs: Long
    ): Int {
        val endMs = startMs + durationMs.coerceAtLeast(1L)
        for (lane in 0..5) {
            val conflict = clips.any { c ->
                c.trackType == TrackType.MUSIC && c.laneIndex == lane &&
                    startMs < c.endMs && endMs > c.startMs
            }
            if (!conflict) return lane
        }
        return 0
    }

    fun resyncAllMediaDurations() {
        val proj = _project.value ?: return
        viewModelScope.launch {
            val updatedClips = withContext(Dispatchers.IO) {
                proj.clips.map { clip ->
                    val uriStr = clip.mediaSource?.uriString
                        ?: clip.audioConfig.audioPath?.takeIf { it.startsWith("content://") || it.startsWith("file://") }
                    if (uriStr != null && (clip.mediaSource?.isVideo == true || clip.trackType == TrackType.MUSIC || clip.trackType == TrackType.VOICEOVER)) {
                        val probed = MediaProbeHelper.probeMedia(
                            getApplication(),
                            Uri.parse(uriStr),
                            hintIsVideo = clip.mediaSource?.isVideo,
                            fallbackDurationMs = clip.durationMs
                        )
                        val realSrcDur = probed.durationMs
                        val expectedTimelineDur = if (clip.trimStartMs == 0L && clip.durationMs < realSrcDur && realSrcDur > 5_000L) {
                            (realSrcDur / clip.playbackSpeed.coerceIn(0.25f, 4.0f)).toLong().coerceAtLeast(500L)
                        } else {
                            clip.durationMs
                        }
                        clip.copy(
                            sourceDurationMs = realSrcDur,
                            durationMs = expectedTimelineDur
                        )
                    } else {
                        clip
                    }
                }
            }
            commitProject(proj.copy(clips = updatedClips), pushUndo = false)
            _project.value?.let { refreshed ->
                liveAudioEngine.syncToPlayhead(
                    context = getApplication(),
                    project = refreshed,
                    playheadMs = _playheadMs.value,
                    isPlaying = _isPlaying.value,
                    forceSeek = true
                )
            }
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val proj = _project.value ?: return
        val id = _selectedClipId.value ?: return
        val clip = proj.clips.firstOrNull { it.id == id } ?: return
        if (isClipLocked(proj, clip)) return
        val pair = splitClipAt(clip, _playheadMs.value) ?: return
        val newClips = proj.clips.flatMap { if (it.id == id) listOf(pair.first, pair.second) else listOf(it) }
        commitProject(proj.copy(clips = newClips))
        _selectedClipId.value = pair.second.id
    }

    fun duplicateClipSequentially(clipId: String) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        val startAt = clip.endMs
        val shifted = proj.clips.map { other ->
            if (other.trackType == clip.trackType && other.laneIndex == clip.laneIndex && other.startMs >= startAt) {
                other.copy(startMs = (other.startMs + clip.durationMs).coerceAtMost(MediaProbeHelper.MAX_TIMELINE_DURATION_MS))
            } else {
                other
            }
        }
        val clone = clip.copy(
            id = UUID.randomUUID().toString(),
            laneIndex = clip.laneIndex,
            startMs = startAt,
            title = "${clip.title} *",
            isLocked = false
        )
        commitProject(proj.copy(clips = shifted + clone))
        _selectedClipId.value = clone.id
    }

    fun duplicateClipToSubLayer(clipId: String) {
        val proj = _project.value ?: return
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        val subLane = findFreeLaneIndex(
            proj.clips,
            clip.trackType,
            clip.startMs,
            clip.endMs,
            preferredLane = (clip.laneIndex + 1).coerceAtMost(8)
        )
        val clone = clip.copy(
            id = UUID.randomUUID().toString(),
            laneIndex = subLane,
            startMs = clip.startMs,
            title = "${clip.title} (L${subLane + 1})",
            isLocked = false
        )
        commitProject(proj.copy(clips = proj.clips + clone))
        _selectedClipId.value = clone.id
    }

    fun duplicateSelectedClip() {
        val id = _selectedClipId.value ?: return
        duplicateClipSequentially(id)
    }

    fun deleteSelectedClip() {
        val proj = _project.value ?: return
        val id = _selectedClipId.value ?: return
        val clip = proj.clips.firstOrNull { it.id == id } ?: return
        if (isClipLocked(proj, clip)) return
        val remaining = proj.clips
            .filterNot { it.id == id }
            .let { list ->
                if (clip.trackType == TrackType.VIDEO && clip.laneIndex == 0) {
                    list.map { c ->
                        if (c.trackType == TrackType.VIDEO && c.laneIndex == 0 && c.startMs >= clip.endMs) {
                            c.copy(startMs = (c.startMs - clip.durationMs).coerceAtLeast(0L))
                        } else {
                            c
                        }
                    }
                } else {
                    list
                }
            }
        commitProject(proj.copy(clips = remaining))
        _selectedClipId.value = remaining.firstOrNull()?.id
    }

    fun packTrackSequentially(trackType: TrackType = TrackType.VIDEO) {
        val proj = _project.value ?: return
        val packed = packTrackClipsSequentially(proj.clips, trackType)
        commitProject(proj.copy(clips = packed), pushUndo = true)
    }

    fun startExport(resolution: PreviewResolution, fps: ExportFps, fastMode: Boolean = true) {
        startExport(
            ExportConfiguration(
                resolution = resolution,
                fps = fps,
                codec = ExportCodec.H264,
                quality = if (fastMode) ExportQuality.MEDIUM else ExportQuality.HIGH,
                mode = if (fastMode) ExportMode.FAST_EXPORT else ExportMode.HIGH_QUALITY
            )
        )
    }

    fun startExport(config: ExportConfiguration) {
        val proj = _project.value ?: return
        replayStopJob?.cancel()
        _isPlaying.value = false
        playbackJob?.cancel()
        liveAudioEngine.stop()
        ExportCoordinator.startExport(getApplication(), proj, config)
    }

    fun toggleExportPause() {
        ExportCoordinator.togglePause()
    }

    fun cancelExport() {
        ExportCoordinator.cancelExport(getApplication())
    }

    fun retryFailedExport() {
        ExportCoordinator.retryLastExport(getApplication(), _project.value)
    }

    fun dismissExportRecovery() {
        ExportCoordinator.dismissRecoveryAndClean(getApplication())
    }

    fun dismissExportDialog() {
        if (ExportCoordinator.state.value !is ExportCoordinatorState.Running) {
            ExportCoordinator.resetToIdle()
        }
    }

    override fun onCleared() {
        super.onCleared()
        replayStopJob?.cancel()
        playbackJob?.cancel()
        // Do NOT cancel ExportCoordinator here so background ForegroundService export survives navigation/minimization
        liveAudioEngine.stop()
        liveAudioEngine.clearCache()
        voiceoverRecorder.stopRecording()
    }

    companion object {
        const val PREVIEW_DRAFT_CLIP_ID = "preview_draft_clip"

        fun computeTotalDurationMs(clips: List<TimelineClip>): Long {
            val maxEnd = clips.maxOfOrNull { it.endMs } ?: return 8_000L
            return maxEnd.coerceIn(1_500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
        }

        fun applyTrimToClip(clip: TimelineClip, newStartMs: Long, newDurationMs: Long): TimelineClip {
            val speed = clip.playbackSpeed.coerceIn(0.25f, 4.0f)
            if (clip.sourceDurationMs <= 0L) {
                return clip.copy(
                    startMs = newStartMs.coerceAtLeast(0L),
                    durationMs = newDurationMs.coerceIn(200L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
                )
            }
            val oldEndMs = clip.endMs
            val isLeftTrimDrag = (newStartMs != clip.startMs) && (kotlin.math.abs((newStartMs + newDurationMs) - oldEndMs) <= 4L)
            return if (isLeftTrimDrag) {
                val minStartFromSource = (clip.startMs - (clip.trimStartMs / speed).toLong()).coerceAtLeast(0L)
                val maxStart = (oldEndMs - 200L).coerceAtLeast(minStartFromSource)
                val clampedStart = newStartMs.coerceIn(minStartFromSource, maxStart)
                val deltaStart = clampedStart - clip.startMs
                val nextTrimStart = (clip.trimStartMs + (deltaStart * speed).toLong())
                    .coerceIn(0L, (clip.sourceDurationMs - 200L).coerceAtLeast(0L))
                val maxAllowedDur = if (clip.trackType == TrackType.MUSIC) {
                    MediaProbeHelper.MAX_TIMELINE_DURATION_MS
                } else {
                    ((clip.sourceDurationMs - nextTrimStart) / speed).toLong().coerceAtLeast(200L)
                }
                val clampedDur = (oldEndMs - clampedStart).coerceIn(200L, maxAllowedDur)
                clip.copy(startMs = clampedStart, durationMs = clampedDur, trimStartMs = nextTrimStart)
            } else {
                val safeStart = newStartMs.coerceAtLeast(0L)
                val maxAllowedDur = if (clip.trackType == TrackType.MUSIC) {
                    MediaProbeHelper.MAX_TIMELINE_DURATION_MS
                } else {
                    ((clip.sourceDurationMs - clip.trimStartMs) / speed).toLong().coerceAtLeast(200L)
                }
                val clampedDur = newDurationMs.coerceIn(200L, maxAllowedDur)
                clip.copy(startMs = safeStart, durationMs = clampedDur)
            }
        }

        fun splitClipAt(clip: TimelineClip, splitAtMs: Long): Pair<TimelineClip, TimelineClip>? {
            if (splitAtMs <= clip.startMs + 350L || splitAtMs >= clip.endMs - 350L) return null
            val firstDur = splitAtMs - clip.startMs
            val secondDur = clip.durationMs - firstDur
            val consumedSourceMs = SpeedRampEngine.computeRemappedVideoTimeMs(
                profile = clip.speedRamp,
                localMs = firstDur,
                clipDurationMs = clip.durationMs,
                baseSpeed = clip.playbackSpeed
            )
            val nextTrimStart = if (clip.sourceDurationMs > 0L) {
                (clip.trimStartMs + consumedSourceMs).coerceIn(0L, (clip.sourceDurationMs - 200L).coerceAtLeast(0L))
            } else {
                clip.trimStartMs + consumedSourceMs
            }
            val firstHalf = clip.copy(durationMs = firstDur)
            val secondHalf = clip.copy(
                id = UUID.randomUUID().toString(),
                startMs = splitAtMs,
                durationMs = secondDur,
                trimStartMs = nextTrimStart,
                keyframes = clip.keyframes
                    .filter { it.timeOffsetMs >= firstDur }
                    .map { it.copy(timeOffsetMs = it.timeOffsetMs - firstDur) }
            )
            return firstHalf to secondHalf
        }

        fun computeSpeedAdjustedClip(clip: TimelineClip, newSpeed: Float): TimelineClip {
            val safeSpeed = newSpeed.coerceIn(0.25f, 3.0f)
            if (clip.sourceDurationMs <= 0L) {
                val oldSpeed = clip.playbackSpeed.coerceIn(0.25f, 3.0f)
                val rescaledDur = ((clip.durationMs * oldSpeed) / safeSpeed).toLong()
                    .coerceIn(200L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
                return clip.copy(playbackSpeed = safeSpeed, durationMs = rescaledDur)
            }
            val currentSpan = (clip.trimEndMs - clip.trimStartMs)
                .takeIf { it >= 200L }
                ?: (clip.sourceDurationMs - clip.trimStartMs).coerceAtLeast(200L)
            val newDur = (currentSpan / safeSpeed).toLong().coerceIn(200L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
            return clip.copy(playbackSpeed = safeSpeed, durationMs = newDur)
        }

        fun resolveSequentialStartAt(
            clips: List<TimelineClip>,
            trackType: TrackType,
            desiredStartMs: Long,
            durationMs: Long,
            laneIndex: Int = 0
        ): Long {
            var candidate = desiredStartMs.coerceAtLeast(0L)
            val laneClips = clips
                .filter { it.trackType == trackType && it.laneIndex == laneIndex }
                .sortedBy { it.startMs }
            for (c in laneClips) {
                if (candidate < c.endMs && candidate + durationMs > c.startMs) {
                    candidate = c.endMs
                }
            }
            return candidate
        }

        fun resolveNonOverlappingStartMs(
            desiredStartMs: Long,
            currentStartMs: Long,
            durationMs: Long,
            siblings: List<TimelineClip>
        ): Long {
            val safeDesired = desiredStartMs.coerceAtLeast(0L)
            if (siblings.isEmpty()) return safeDesired
            val sorted = siblings.sortedBy { it.startMs }
            val desiredEnd = safeDesired + durationMs
            val overlapsAny = sorted.any { safeDesired < it.endMs && desiredEnd > it.startMs }
            if (!overlapsAny) return safeDesired

            val maxLimit = MediaProbeHelper.MAX_TIMELINE_DURATION_MS
            val candidates = mutableListOf<Long>()
            var cursor = 0L
            for (s in sorted) {
                if (s.startMs - cursor >= durationMs) {
                    candidates += safeDesired.coerceIn(cursor, s.startMs - durationMs)
                }
                if (s.endMs > cursor) cursor = s.endMs
            }
            if (maxLimit - cursor >= durationMs) {
                candidates += safeDesired.coerceIn(cursor, maxLimit - durationMs)
            }
            if (candidates.isEmpty()) return currentStartMs.coerceAtLeast(0L)
            return candidates.minWith(
                compareBy<Long> { abs(it - safeDesired) }
                    .thenBy { abs(it - currentStartMs) }
            )
        }

        fun applyTrimClampedToSiblings(
            clip: TimelineClip,
            newStartMs: Long,
            newDurationMs: Long,
            siblings: List<TimelineClip>
        ): TimelineClip {
            val oldEndMs = clip.endMs
            val isLeftTrim = (newStartMs != clip.startMs) && (abs((newStartMs + newDurationMs) - oldEndMs) <= 4L)
            return if (isLeftTrim) {
                val minFreeStart = siblings
                    .filter { it.endMs <= clip.startMs + 20L }
                    .maxOfOrNull { it.endMs } ?: 0L
                val safeStart = newStartMs.coerceIn(minFreeStart, (oldEndMs - 200L).coerceAtLeast(minFreeStart))
                val safeDur = (oldEndMs - safeStart).coerceAtLeast(200L)
                applyTrimToClip(clip, safeStart, safeDur)
            } else {
                val maxFreeEnd = siblings
                    .filter { it.startMs >= oldEndMs - 20L }
                    .minOfOrNull { it.startMs } ?: MediaProbeHelper.MAX_TIMELINE_DURATION_MS
                val maxAllowedDur = (maxFreeEnd - clip.startMs).coerceAtLeast(200L)
                val safeDur = newDurationMs.coerceIn(200L, maxAllowedDur)
                applyTrimToClip(clip, clip.startMs, safeDur)
            }
        }

        fun packTrackClipsSequentially(
            clips: List<TimelineClip>,
            trackType: TrackType
        ): List<TimelineClip> {
            val targetIds = clips.filter { it.trackType == trackType }
            if (targetIds.isEmpty()) return clips
            val packedById = mutableMapOf<String, TimelineClip>()
            targetIds.groupBy { it.laneIndex }.forEach { (_, laneList) ->
                var cursor = 0L
                laneList.sortedBy { it.startMs }.forEach { c ->
                    packedById[c.id] = c.copy(startMs = cursor)
                    cursor += c.durationMs
                }
            }
            return clips.map { packedById[it.id] ?: it }
        }
    }
}
