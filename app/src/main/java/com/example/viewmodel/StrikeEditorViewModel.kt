package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.data.ProjectRepository
import com.example.data.StrikeDatabase
import com.example.engine.ExportUiState
import com.example.engine.GainAudioProcessor
import com.example.engine.StrikeEffectsBuilder
import com.example.engine.StrikeExportEngine
import com.example.engine.ThumbnailExtractor
import com.example.model.AspectRatioPreset
import com.example.model.AudioMixConfig
import com.example.model.ColorGradeConfig
import com.example.model.ExportConfig
import com.example.model.ExportedVideoRecord
import com.example.model.LutPreset
import com.example.model.OverlayConfig
import com.example.model.SocialPlatform
import com.example.model.SpeedPreset
import com.example.model.StrikeProject
import com.example.model.TransitionStyle
import com.example.model.VideoClipItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

enum class EditorToolTab(val label: String) {
    CUT_SPEED("Cut & Speed"),
    COLOR_GRADE("Color & Pro"),
    AUDIO_MIX("Audio Mix"),
    FX_HUD("FX & HUD"),
    CROP_FORMAT("Format"),
    EXPORT("Export"),
}

@OptIn(UnstableApi::class)
class StrikeEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = ProjectRepository(
        projectDao = StrikeDatabase.getInstance(appContext).projectDao(),
        appContext = appContext,
    )
    private val exportEngine = StrikeExportEngine(appContext)

    val savedProjects: StateFlow<List<StrikeProject>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _recentExports = MutableStateFlow<List<ExportedVideoRecord>>(emptyList())
    val recentExports: StateFlow<List<ExportedVideoRecord>> = _recentExports.asStateFlow()

    private val _currentProject = MutableStateFlow(StrikeProject())
    val currentProject: StateFlow<StrikeProject> = _currentProject.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _clipThumbnails = MutableStateFlow<Map<String, List<Bitmap>>>(emptyMap())
    val clipThumbnails: StateFlow<Map<String, List<Bitmap>>> = _clipThumbnails.asStateFlow()

    private val _activeToolTab = MutableStateFlow(EditorToolTab.CUT_SPEED)
    val activeToolTab: StateFlow<EditorToolTab> = _activeToolTab.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLooping = MutableStateFlow(true)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _activeClipIndex = MutableStateFlow(0)
    val activeClipIndex: StateFlow<Int> = _activeClipIndex.asStateFlow()

    val exportState: StateFlow<ExportUiState> = exportEngine.exportState

    private val gameAudioProcessor = GainAudioProcessor(gain = 1.0f, bassPunch = true)
    private val bgmAudioProcessor = GainAudioProcessor(gain = 0.75f, bassPunch = true)

    val videoPlayer: ExoPlayer = buildPlayerWithProcessor(gameAudioProcessor).apply {
        repeatMode = Player.REPEAT_MODE_ALL
        addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                    syncBgmPlayback(playing)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val idx = currentMediaItemIndex
                    _activeClipIndex.value = idx
                    val clips = _currentProject.value.clips
                    clips.getOrNull(idx)?.let { clip ->
                        playbackParameters = PlaybackParameters(clip.speedPreset.multiplier)
                        val gameGain = if (_currentProject.value.audioMix.gameMuted || clip.isMuted) {
                            0f
                        } else {
                            _currentProject.value.audioMix.gameVolume * clip.volumeScale
                        }
                        gameAudioProcessor.gain = gameGain
                    }
                }
            },
        )
    }

    private val bgmPlayer: ExoPlayer = buildPlayerWithProcessor(bgmAudioProcessor).apply {
        repeatMode = Player.REPEAT_MODE_ALL
    }

    init {
        refreshExports()
        startPlayheadTicker()
    }

    private fun buildPlayerWithProcessor(processor: GainAudioProcessor): ExoPlayer {
        val renderersFactory = object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                    .setAudioProcessors(arrayOf(processor))
                    .build()
            }
        }
        return ExoPlayer.Builder(appContext, renderersFactory).build()
    }

    private fun startPlayheadTicker() {
        viewModelScope.launch {
            while (isActive) {
                if (videoPlayer.playbackState != Player.STATE_IDLE) {
                    val clips = _currentProject.value.clips
                    val idx = videoPlayer.currentMediaItemIndex.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
                    val prefixMs = clips.take(idx).sumOf { it.effectiveDurationMs }
                    val currentClip = clips.getOrNull(idx)
                    val speed = currentClip?.speedPreset?.multiplier ?: 1f
                    val inClipMs = (videoPlayer.currentPosition / speed).toLong().coerceAtLeast(0L)
                    _playbackPositionMs.value = prefixMs + inClipMs
                }
                delay(50L)
            }
        }
    }

    fun refreshExports() {
        viewModelScope.launch {
            _recentExports.value = repository.loadRecentExports()
        }
    }

    fun createNewProject(platform: SocialPlatform = SocialPlatform.TIKTOK): StrikeProject {
        val fresh = StrikeProject(
            id = UUID.randomUUID().toString(),
            title = "Blood Strike // ${platform.label}",
            aspectRatio = platform.defaultAspect,
            exportConfig = ExportConfig(
                fps = platform.recommendedFps,
                bitrateMbps = platform.recommendedBitrateMbps,
                targetPlatform = platform,
            ),
        )
        _currentProject.value = fresh
        _selectedClipId.value = null
        _activeToolTab.value = EditorToolTab.CUT_SPEED
        exportEngine.resetState()
        rebuildPreviewPlayers(fresh, preservePosition = false)
        viewModelScope.launch { repository.saveProject(fresh) }
        return fresh
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val loaded = repository.getProject(projectId) ?: return@launch
            _currentProject.value = loaded
            _selectedClipId.value = loaded.clips.firstOrNull()?.id
            exportEngine.resetState()
            rebuildPreviewPlayers(loaded, preservePosition = false)
            loaded.clips.forEach { clip ->
                loadThumbnailsForClip(clip)
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

    fun updateProjectTitle(title: String) {
        mutateProject { it.copy(title = title) }
    }

    fun setActiveToolTab(tab: EditorToolTab) {
        _activeToolTab.value = tab
    }

    fun addClipsFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val addedClips = mutableListOf<VideoClipItem>()
            for (uri in uris) {
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val info = ThumbnailExtractor.probeVideo(appContext, uri)
                val clip = VideoClipItem(
                    uriString = uri.toString(),
                    displayName = info.displayName,
                    sourceDurationMs = info.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = info.durationMs,
                )
                addedClips += clip
                loadThumbnailsForClip(clip)
            }
            mutateProject { proj ->
                proj.copy(clips = proj.clips + addedClips)
            }
            if (_selectedClipId.value == null) {
                _selectedClipId.value = addedClips.firstOrNull()?.id
            }
            rebuildPreviewPlayers(_currentProject.value, preservePosition = false)
        }
    }

    private fun loadThumbnailsForClip(clip: VideoClipItem) {
        if (_clipThumbnails.value.containsKey(clip.id)) return
        viewModelScope.launch {
            val frames = ThumbnailExtractor.extractFilmstrip(
                context = appContext,
                uri = Uri.parse(clip.uriString),
                durationMs = clip.sourceDurationMs,
                frameCount = 6,
            )
            if (frames.isNotEmpty()) {
                _clipThumbnails.update { it + (clip.id to frames) }
            }
        }
    }

    fun selectClip(clipId: String) {
        _selectedClipId.value = clipId
        val idx = _currentProject.value.clips.indexOfFirst { it.id == clipId }
        if (idx >= 0 && idx < videoPlayer.mediaItemCount) {
            videoPlayer.seekTo(idx, 0L)
        }
    }

    fun moveClip(clipId: String, delta: Int) {
        mutateProject { proj ->
            val list = proj.clips.toMutableList()
            val idx = list.indexOfFirst { it.id == clipId }
            val target = idx + delta
            if (idx >= 0 && target in list.indices) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            proj.copy(clips = list)
        }
        rebuildPreviewPlayers(_currentProject.value, preservePosition = false)
    }

    fun duplicateClip(clipId: String) {
        mutateProject { proj ->
            val idx = proj.clips.indexOfFirst { it.id == clipId }
            if (idx < 0) return@mutateProject proj
            val copyClip = proj.clips[idx].copy(id = UUID.randomUUID().toString())
            _clipThumbnails.value[clipId]?.let { frames ->
                _clipThumbnails.update { it + (copyClip.id to frames) }
            }
            val list = proj.clips.toMutableList().apply { add(idx + 1, copyClip) }
            _selectedClipId.value = copyClip.id
            proj.copy(clips = list)
        }
        rebuildPreviewPlayers(_currentProject.value, preservePosition = false)
    }

    fun deleteClip(clipId: String) {
        mutateProject { proj ->
            val updated = proj.clips.filterNot { it.id == clipId }
            if (_selectedClipId.value == clipId) {
                _selectedClipId.value = updated.firstOrNull()?.id
            }
            proj.copy(clips = updated)
        }
        rebuildPreviewPlayers(_currentProject.value, preservePosition = false)
    }

    fun splitSelectedClipAtPlayhead() {
        val clips = _currentProject.value.clips
        if (clips.isEmpty()) return
        val idx = videoPlayer.currentMediaItemIndex.coerceIn(0, clips.lastIndex)
        val clip = clips[idx]
        val localSourcePosMs = clip.trimStartMs + videoPlayer.currentPosition.coerceAtLeast(0L)
        if (localSourcePosMs <= clip.trimStartMs + 350L || localSourcePosMs >= clip.trimEndMs - 350L) {
            return
        }
        val firstHalf = clip.copy(trimEndMs = localSourcePosMs)
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = localSourcePosMs,
            transitionIn = TransitionStyle.ZOOM_PUNCH,
        )
        _clipThumbnails.value[clip.id]?.let { frames ->
            _clipThumbnails.update { it + (secondHalf.id to frames) }
        }
        mutateProject { proj ->
            val updated = proj.clips.toMutableList()
            updated[idx] = firstHalf
            updated.add(idx + 1, secondHalf)
            _selectedClipId.value = secondHalf.id
            proj.copy(clips = updated)
        }
        rebuildPreviewPlayers(_currentProject.value, preservePosition = true)
    }

    fun updateClipTrim(clipId: String, startMs: Long, endMs: Long) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { clip ->
                    if (clip.id == clipId) {
                        val safeStart = startMs.coerceIn(0L, (clip.sourceDurationMs - 400L).coerceAtLeast(0L))
                        val safeEnd = endMs.coerceIn(safeStart + 400L, clip.sourceDurationMs)
                        clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                    } else clip
                },
            )
        }
        rebuildPreviewPlayers(_currentProject.value, preservePosition = false)
    }

    fun updateClipSpeed(clipId: String, preset: SpeedPreset) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { if (it.id == clipId) it.copy(speedPreset = preset) else it },
            )
        }
        val active = _currentProject.value.clips.getOrNull(videoPlayer.currentMediaItemIndex)
        if (active?.id == clipId) {
            videoPlayer.playbackParameters = PlaybackParameters(preset.multiplier)
        }
    }

    fun updateClipTransition(clipId: String, transition: TransitionStyle) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { if (it.id == clipId) it.copy(transitionIn = transition) else it },
            )
        }
    }

    fun updateClipVolume(clipId: String, volume: Float, isMuted: Boolean) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map {
                    if (it.id == clipId) it.copy(volumeScale = volume, isMuted = isMuted) else it
                },
            )
        }
        refreshAudioProcessors()
    }

    fun applyLutPreset(lut: LutPreset) {
        mutateProject { proj ->
            proj.copy(colorGrade = proj.colorGrade.copy(lutPreset = lut))
        }
        refreshPreviewVideoEffects()
    }

    fun updateColorGrade(transform: (ColorGradeConfig) -> ColorGradeConfig) {
        mutateProject { proj ->
            proj.copy(colorGrade = transform(proj.colorGrade))
        }
        refreshPreviewVideoEffects()
    }

    fun updateAudioMix(transform: (AudioMixConfig) -> AudioMixConfig) {
        val beforeUri = _currentProject.value.audioMix.bgmUriString
        mutateProject { proj ->
            proj.copy(audioMix = transform(proj.audioMix))
        }
        refreshAudioProcessors()
        if (beforeUri != _currentProject.value.audioMix.bgmUriString) {
            rebuildBgmPlayer(_currentProject.value)
        }
    }

    fun attachBgmTrack(uri: Uri, customTitle: String? = null) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val title = customTitle?.takeIf { it.isNotBlank() }
                ?: ThumbnailExtractor.queryAudioDisplayName(appContext, uri)
            mutateProject { proj ->
                proj.copy(
                    audioMix = proj.audioMix.copy(
                        bgmUriString = uri.toString(),
                        bgmTitle = title,
                        bgmMuted = false,
                    ),
                )
            }
            rebuildBgmPlayer(_currentProject.value)
        }
    }

    fun updateOverlay(transform: (OverlayConfig) -> OverlayConfig) {
        mutateProject { proj ->
            proj.copy(overlay = transform(proj.overlay))
        }
        refreshPreviewVideoEffects()
    }

    fun updateAspectRatio(aspectRatio: AspectRatioPreset) {
        mutateProject { proj ->
            proj.copy(aspectRatio = aspectRatio)
        }
        refreshPreviewVideoEffects()
    }

    fun updateExportConfig(transform: (ExportConfig) -> ExportConfig) {
        mutateProject { proj ->
            val updatedConfig = transform(proj.exportConfig)
            proj.copy(exportConfig = updatedConfig)
        }
    }

    fun applyPlatformPreset(platform: SocialPlatform) {
        mutateProject { proj ->
            proj.copy(
                aspectRatio = platform.defaultAspect,
                exportConfig = proj.exportConfig.copy(
                    targetPlatform = platform,
                    fps = platform.recommendedFps,
                    bitrateMbps = platform.recommendedBitrateMbps,
                ),
            )
        }
        refreshPreviewVideoEffects()
    }

    fun togglePlayPause() {
        if (videoPlayer.mediaItemCount == 0) return
        if (videoPlayer.isPlaying) {
            videoPlayer.pause()
        } else {
            videoPlayer.play()
        }
    }

    fun stepFrame(deltaFrames: Int) {
        if (videoPlayer.mediaItemCount == 0) return
        videoPlayer.pause()
        val frameMs = 33L * deltaFrames
        val target = (videoPlayer.currentPosition + frameMs).coerceAtLeast(0L)
        videoPlayer.seekTo(target)
    }

    fun toggleLoop() {
        val next = !_isLooping.value
        _isLooping.value = next
        videoPlayer.repeatMode = if (next) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    fun seekToProjectPosition(positionMs: Long) {
        val clips = _currentProject.value.clips
        if (clips.isEmpty()) return
        var remaining = positionMs.coerceAtLeast(0L)
        for ((index, clip) in clips.withIndex()) {
            val dur = clip.effectiveDurationMs
            if (remaining <= dur || index == clips.lastIndex) {
                val clipLocalMs = (remaining * clip.speedPreset.multiplier).toLong()
                    .coerceIn(0L, (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(0L))
                videoPlayer.seekTo(index, clipLocalMs)
                _selectedClipId.value = clip.id
                if (bgmPlayer.mediaItemCount > 0) {
                    val bgmDur = bgmPlayer.duration.takeIf { it > 0L } ?: 1L
                    bgmPlayer.seekTo(positionMs % bgmDur)
                }
                break
            }
            remaining -= dur
        }
    }

    fun pausePlayersForExport() {
        videoPlayer.pause()
        bgmPlayer.pause()
    }

    fun startExport() {
        pausePlayersForExport()
        exportEngine.startExport(_currentProject.value)
    }

    fun cancelExport() {
        exportEngine.cancelExport()
    }

    fun dismissExportDialog() {
        val completed = exportState.value as? ExportUiState.Completed
        if (completed != null) {
            mutateProject { it.copy(lastExportedUri = completed.outputUri.toString()) }
            refreshExports()
        }
        exportEngine.resetState()
    }

    fun shareVideo(uri: Uri, title: String) {
        exportEngine.shareVideo(uri, title)
    }

    private fun mutateProject(transform: (StrikeProject) -> StrikeProject) {
        val next = transform(_currentProject.value)
        _currentProject.value = next
        viewModelScope.launch { repository.saveProject(next) }
    }

    private fun rebuildPreviewPlayers(project: StrikeProject, preservePosition: Boolean) {
        val prevPos = if (preservePosition) videoPlayer.currentPosition else 0L
        val items = project.clips.map { clip ->
            MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 300L))
                        .build(),
                )
                .build()
        }
        videoPlayer.stop()
        videoPlayer.clearMediaItems()
        if (items.isNotEmpty()) {
            videoPlayer.setMediaItems(items)
            refreshPreviewVideoEffects()
            refreshAudioProcessors()
            videoPlayer.prepare()
            if (preservePosition) {
                videoPlayer.seekTo(prevPos)
            }
        }
        rebuildBgmPlayer(project)
    }

    private fun rebuildBgmPlayer(project: StrikeProject) {
        val bgmStr = project.audioMix.bgmUriString
        bgmPlayer.stop()
        bgmPlayer.clearMediaItems()
        if (!bgmStr.isNullOrBlank()) {
            bgmPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(bgmStr)))
            bgmPlayer.repeatMode = if (project.audioMix.bgmLoop) {
                Player.REPEAT_MODE_ALL
            } else {
                Player.REPEAT_MODE_OFF
            }
            refreshAudioProcessors()
            bgmPlayer.prepare()
            if (videoPlayer.isPlaying) {
                bgmPlayer.play()
            }
        }
    }

    private fun syncBgmPlayback(playing: Boolean) {
        if (bgmPlayer.mediaItemCount == 0) return
        if (playing) {
            bgmPlayer.play()
        } else {
            bgmPlayer.pause()
        }
    }

    private fun refreshPreviewVideoEffects() {
        val proj = _currentProject.value
        val effects = StrikeEffectsBuilder.buildPreviewVideoEffects(
            colorGrade = proj.colorGrade,
            overlay = proj.overlay,
            aspectRatio = proj.aspectRatio,
            includeOverlayBitmap = false, // Compose live HUD layer renders crisp interactive overlay; Transformer bakes BitmapOverlay on export!
        )
        videoPlayer.setVideoEffects(effects)
    }

    private fun refreshAudioProcessors() {
        val proj = _currentProject.value
        val activeClip = proj.clips.getOrNull(videoPlayer.currentMediaItemIndex)
        val clipScale = if (activeClip?.isMuted == true) 0f else (activeClip?.volumeScale ?: 1f)
        gameAudioProcessor.gain = if (proj.audioMix.gameMuted) 0f else proj.audioMix.gameVolume * clipScale
        gameAudioProcessor.bassPunch = proj.audioMix.bassPunchEnabled

        bgmAudioProcessor.gain = if (proj.audioMix.bgmMuted) 0f else proj.audioMix.bgmVolume
        bgmAudioProcessor.bassPunch = proj.audioMix.bassPunchEnabled
    }

    override fun onCleared() {
        super.onCleared()
        exportEngine.cancelExport()
        videoPlayer.release()
        bgmPlayer.release()
    }
}
