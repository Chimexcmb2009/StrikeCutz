package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.engine.ExportUiState
import com.example.model.StrikeProject
import com.example.ui.components.DemonicTimeline
import com.example.ui.components.LiveHudPreviewLayer
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VenomGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.EditorToolTab
import com.example.viewmodel.StrikeEditorViewModel
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    viewModel: StrikeEditorViewModel,
    hasProAccess: Boolean,
    onOpenOnlineSoundVault: () -> Unit,
    onRequireProUpgrade: () -> Unit,
    onSyncProject: (StrikeProject) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val project by viewModel.currentProject.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val thumbnails by viewModel.clipThumbnails.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeToolTab.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isLooping by viewModel.isLooping.collectAsStateWithLifecycle()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Zero-permission Android Photo Picker for Blood Strike video clips
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addClipsFromUris(uris)
        }
    }

    // System document picker for BGM / Phonk MP3 tracks
    val bgmPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.attachBgmTrack(uri)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.pausePlayersForExport()
        }
    }

    LaunchedEffect(exportState) {
        if (exportState is ExportUiState.Completed) {
            onSyncProject(project)
        }
    }

    BackHandler {
        if (exportState is ExportUiState.Exporting) {
            viewModel.cancelExport()
        } else {
            viewModel.pausePlayersForExport()
            onSyncProject(project)
            onNavigateBack()
        }
    }

    val selectedClipIdx = project.clips.indexOfFirst { it.id == selectedClipId }
    val selectedClip = project.clips.getOrNull(selectedClipIdx)

    Scaffold(
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top Studio Header Bar (extra top space clears floating Dynamic Island pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .padding(start = 8.dp, end = 8.dp, top = 42.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        viewModel.pausePlayersForExport()
                        onSyncProject(project)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("back_to_hub_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to StrikeHub",
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${project.exportConfig.targetPlatform.label} • ${project.aspectRatio.label} • ${project.exportConfig.fps}FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.updateOverlay { it.copy(showSafeZoneGuide = !it.showSafeZoneGuide) }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = "Toggle safe zone grid",
                        tint = if (project.overlay.showSafeZoneGuide) CyberCyan else TextSecondary,
                    )
                }
                Button(
                    onClick = {
                        viewModel.setActiveToolTab(EditorToolTab.EXPORT)
                        if (project.clips.isNotEmpty()) {
                            viewModel.startExport()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("top_export_button"),
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("EXPORT", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Real-Time Media3 Preview Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.37f)
                    .background(VoidBlack)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(project.aspectRatio.ratioFloat, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CarbonRack)
                        .border(1.5.dp, GunmetalBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (project.clips.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = "LOAD BLOOD STRIKE CLIPS",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Select gameplay recordings from your phone gallery",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Button(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_add_clips_button"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ADD GAMEPLAY CLIPS", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = viewModel.videoPlayer
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                }
                            },
                            update = { pv ->
                                if (pv.player !== viewModel.videoPlayer) {
                                    pv.player = viewModel.videoPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        LiveHudPreviewLayer(
                            overlay = project.overlay,
                            vignetteStrength = project.colorGrade.vignetteStrength,
                        )
                    }
                }
            }

            // Precision Transport & Quick-Add Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonRack)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.stepFrame(-3) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.FastRewind, contentDescription = "Step backward", tint = TextSecondary)
                    }
                    Surface(
                        color = CrimsonStrike,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.togglePlayPause() }
                            .testTag("play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = TextPrimary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.stepFrame(3) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.FastForward, contentDescription = "Step forward", tint = TextSecondary)
                    }
                    IconButton(
                        onClick = { viewModel.toggleLoop() },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Toggle loop",
                            tint = if (isLooping) CyberCyan else TextMuted,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                        )
                    },
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("add_clip_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ADD CLIP", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                }
            }

            // Multi-Track Timeline
            DemonicTimeline(
                clips = project.clips,
                selectedClipId = selectedClipId,
                thumbnails = thumbnails,
                audioMix = project.audioMix,
                playbackPositionMs = playbackPositionMs,
                totalDurationMs = project.totalDurationMs,
                onSelectClip = { viewModel.selectClip(it) },
                onSeekMs = { viewModel.seekToProjectPosition(it) },
            )

            // Active Tool Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.36f)
                    .background(VoidBlack),
            ) {
                when (activeTab) {
                    EditorToolTab.CUT_SPEED -> CutAndSpeedPanel(
                        selectedClip = selectedClip,
                        canMoveLeft = selectedClipIdx > 0,
                        canMoveRight = selectedClipIdx in 0 until project.clips.lastIndex,
                        onSplitClip = { viewModel.splitSelectedClipAtPlayhead() },
                        onDuplicateClip = { viewModel.duplicateClip(it) },
                        onDeleteClip = { viewModel.deleteClip(it) },
                        onMoveClip = { id, delta -> viewModel.moveClip(id, delta) },
                        onUpdateTrim = { id, start, end -> viewModel.updateClipTrim(id, start, end) },
                        onUpdateSpeed = { id, preset -> viewModel.updateClipSpeed(id, preset) },
                        onUpdateTransition = { id, tr -> viewModel.updateClipTransition(id, tr) },
                    )
                    EditorToolTab.COLOR_GRADE -> ColorGradePanel(
                        colorGrade = project.colorGrade,
                        hasProAccess = hasProAccess,
                        onRequireProUpgrade = onRequireProUpgrade,
                        onSelectLut = { viewModel.applyLutPreset(it) },
                        onUpdateColor = { viewModel.updateColorGrade(it) },
                    )
                    EditorToolTab.AUDIO_MIX -> AudioMixPanel(
                        audioMix = project.audioMix,
                        isPlaying = isPlaying,
                        hasProAccess = hasProAccess,
                        onRequireProUpgrade = onRequireProUpgrade,
                        onPickBgm = { bgmPickerLauncher.launch(arrayOf("audio/*")) },
                        onOpenOnlineSoundVault = onOpenOnlineSoundVault,
                        onUpdateAudioMix = { viewModel.updateAudioMix(it) },
                    )
                    EditorToolTab.FX_HUD -> FxAndHudPanel(
                        overlay = project.overlay,
                        onUpdateOverlay = { viewModel.updateOverlay(it) },
                    )
                    EditorToolTab.CROP_FORMAT -> FormatAndCropPanel(
                        currentAspect = project.aspectRatio,
                        currentPlatform = project.exportConfig.targetPlatform,
                        onSelectAspect = { viewModel.updateAspectRatio(it) },
                        onSelectPlatform = { viewModel.applyPlatformPreset(it) },
                    )
                    EditorToolTab.EXPORT -> ExportPanel(
                        project = project,
                        hasProAccess = hasProAccess,
                        onRequireProUpgrade = onRequireProUpgrade,
                        onUpdateExport = { viewModel.updateExportConfig(it) },
                        onStartExport = { viewModel.startExport() },
                    )
                }
            }

            // Bottom 6-Tab Pro Tool Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .border(BorderStroke(1.dp, GunmetalBorder))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EditorToolTab.entries.forEach { tab ->
                    val active = activeTab == tab
                    val icon = when (tab) {
                        EditorToolTab.CUT_SPEED -> Icons.Default.ContentCut
                        EditorToolTab.COLOR_GRADE -> Icons.Default.ColorLens
                        EditorToolTab.AUDIO_MIX -> Icons.Default.GraphicEq
                        EditorToolTab.FX_HUD -> Icons.Default.AutoFixHigh
                        EditorToolTab.CROP_FORMAT -> Icons.Default.AspectRatio
                        EditorToolTab.EXPORT -> Icons.Default.RocketLaunch
                    }
                    Surface(
                        color = if (active) CrimsonStrike.copy(alpha = 0.2f) else SteelBezel.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) CrimsonStrike else GunmetalBorder),
                        onClick = { viewModel.setActiveToolTab(tab) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_tab_${tab.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (active) CrimsonStrike else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    // Export Progress & Completion Dialog
    when (val state = exportState) {
        is ExportUiState.Exporting -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = ObsidianSurface,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text("RENDERING MASTER MP4", style = MaterialTheme.typography.titleLarge)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.stageLabel, style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            color = CrimsonStrike,
                            trackColor = SteelBezel,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        )
                        Text(
                            text = "${state.progressPercent}% Complete",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.cancelExport() }) {
                        Text("CANCEL RENDER", color = CrimsonStrike)
                    }
                },
            )
        }
        is ExportUiState.Completed -> {
            val mb = String.format(Locale.US, "%.1f MB", state.sizeBytes / (1024f * 1024f))
            AlertDialog(
                onDismissRequest = { viewModel.dismissExportDialog() },
                containerColor = ObsidianSurface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VenomGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("HIGHLIGHT EXPORTED!", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Saved to Movies/StrikeCut/${state.fileName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${formatTimecode(state.durationMs)} • $mb • Ready for TikTok, YouTube, IG & FB",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.shareVideo(state.outputUri, project.title)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SHARE NOW", style = MaterialTheme.typography.labelLarge)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissExportDialog() }) {
                        Text("DONE", color = TextSecondary)
                    }
                },
            )
        }
        is ExportUiState.Failed -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissExportDialog() },
                containerColor = ObsidianSurface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CrimsonStrike)
                        Spacer(Modifier.width(8.dp))
                        Text("EXPORT FAILED", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                },
                text = {
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissExportDialog() }) {
                        Text("OK", color = CrimsonStrike)
                    }
                },
            )
        }
        ExportUiState.Idle -> Unit
    }
}
