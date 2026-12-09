package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.SoundResourceItem
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.HellfireEmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VenomGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AccountSessionViewModel
import com.example.viewmodel.SoundsUiState

private data class SoundCategoryPreset(val label: String, val query: String)

private val soundCategories = listOf(
    SoundCategoryPreset("Phonk Beats", "phonk drift montage"),
    SoundCategoryPreset("Trap Drops", "hard trap beat"),
    SoundCategoryPreset("Gaming FX", "epic gaming soundtrack"),
    SoundCategoryPreset("Synthwave", "cyberpunk synthwave"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineSoundVaultSheet(
    accountViewModel: AccountSessionViewModel,
    onDismiss: () -> Unit,
    onAttachDownloadedTrack: (Uri, String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val soundsState by accountViewModel.soundsState.collectAsStateWithLifecycle()
    val downloadingId by accountViewModel.downloadingTrackId.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(soundCategories.first()) }
    var auditionTrackId by remember { mutableStateOf<Long?>(null) }

    val previewPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            auditionTrackId = null
                        }
                    }
                },
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewPlayer.stop()
            previewPlayer.release()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            previewPlayer.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TacticalSectionHeader(
                title = "Online Sound & Beat Vault",
                badge = "LIVE INTERNET STREAM",
                accent = CyberCyan,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search phonk, trap, anime, SFX...", color = TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = GunmetalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("online_sound_search_input"),
                )
                Button(
                    onClick = {
                        previewPlayer.stop()
                        auditionTrackId = null
                        accountViewModel.searchOnlineSounds(
                            query = searchQuery.ifBlank { selectedCategory.query },
                            categoryLabel = if (searchQuery.isBlank()) selectedCategory.label else "Search",
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("online_sound_search_button"),
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search online sounds")
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                soundCategories.forEach { cat ->
                    val active = selectedCategory == cat && searchQuery.isBlank()
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedCategory = cat
                            searchQuery = ""
                            previewPlayer.stop()
                            auditionTrackId = null
                            accountViewModel.searchOnlineSounds(cat.query, cat.label)
                        },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HellfireEmber.copy(alpha = 0.24f),
                            selectedLabelColor = HellfireEmber,
                            containerColor = CarbonRack,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = GunmetalBorder,
                            selectedBorderColor = HellfireEmber,
                        ),
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }

            when (val st = soundsState) {
                SoundsUiState.Idle,
                SoundsUiState.Loading,
                -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = CyberCyan)
                            Text("Fetching online audio tracks...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
                is SoundsUiState.Error -> {
                    Surface(
                        color = CarbonRack,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(st.message, style = MaterialTheme.typography.bodyMedium, color = CrimsonStrike)
                            OutlinedButton(
                                onClick = { accountViewModel.searchOnlineSounds(selectedCategory.query, selectedCategory.label) },
                                border = BorderStroke(1.dp, CyberCyan),
                            ) {
                                Text("RETRY FETCH", color = CyberCyan)
                            }
                        }
                    }
                }
                is SoundsUiState.Ready -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(st.tracks, key = { it.trackId }) { track ->
                            OnlineSoundTrackRow(
                                track = track,
                                isPlayingPreview = auditionTrackId == track.trackId,
                                isDownloading = downloadingId == track.trackId,
                                onToggleAudition = {
                                    if (auditionTrackId == track.trackId) {
                                        previewPlayer.pause()
                                        auditionTrackId = null
                                    } else {
                                        previewPlayer.setMediaItem(MediaItem.fromUri(track.previewUrl))
                                        previewPlayer.prepare()
                                        previewPlayer.playWhenReady = true
                                        auditionTrackId = track.trackId
                                    }
                                },
                                onDownloadAndUse = {
                                    previewPlayer.stop()
                                    auditionTrackId = null
                                    accountViewModel.downloadAndAttachSound(track) { uri ->
                                        onAttachDownloadedTrack(uri, track.title)
                                        onDismiss()
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OnlineSoundTrackRow(
    track: SoundResourceItem,
    isPlayingPreview: Boolean,
    isDownloading: Boolean,
    onToggleAudition: () -> Unit,
    onDownloadAndUse: () -> Unit,
) {
    Surface(
        color = CarbonRack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isPlayingPreview) CyberCyan else GunmetalBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onToggleAudition,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (isPlayingPreview) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlayingPreview) "Pause preview" else "Preview track",
                    tint = if (isPlayingPreview) VenomGreen else CyberCyan,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = HellfireEmber, modifier = Modifier.size(12.dp))
                    Text(
                        text = "${track.artist} • ${formatTimecode(track.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Button(
                onClick = onDownloadAndUse,
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (track.localFilePath != null) VenomGreen else CrimsonStrike,
                    contentColor = if (track.localFilePath != null) VoidBlack else TextPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        color = TextPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (track.localFilePath != null) "USE" else "MIX",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
