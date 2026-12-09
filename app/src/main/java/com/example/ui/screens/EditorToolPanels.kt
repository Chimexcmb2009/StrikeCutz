package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AspectRatioPreset
import com.example.model.AudioMixConfig
import com.example.model.ColorGradeConfig
import com.example.model.ExportConfig
import com.example.model.ExportResolution
import com.example.model.KillCalloutType
import com.example.model.LutPreset
import com.example.model.OverlayConfig
import com.example.model.SocialPlatform
import com.example.model.SpeedPreset
import com.example.model.StrikeProject
import com.example.model.TransitionStyle
import com.example.model.VideoClipItem
import com.example.model.VideoCodecOption
import com.example.ui.components.DemonSlider
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.VuMeterBar
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.HellfireEmber
import com.example.ui.theme.KillGold
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.util.Locale

@Composable
fun CutAndSpeedPanel(
    selectedClip: VideoClipItem?,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onSplitClip: () -> Unit,
    onDuplicateClip: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onMoveClip: (String, Int) -> Unit,
    onUpdateTrim: (String, Long, Long) -> Unit,
    onUpdateSpeed: (String, SpeedPreset) -> Unit,
    onUpdateTransition: (String, TransitionStyle) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selectedClip == null) {
            Text(
                text = "Add or select a Blood Strike clip on the timeline to trim, split, or apply velocity curves.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            return
        }

        TacticalSectionHeader(
            title = "Clip Precision Cut",
            badge = selectedClip.displayName.take(18),
            accent = CrimsonStrike,
        )

        // Action row: Split, Duplicate, Move Left/Right, Delete
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSplitClip,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("split_clip_button"),
            ) {
                Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("SPLIT", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onDuplicateClip(selectedClip.id) },
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("CLONE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            if (canMoveLeft) {
                OutlinedButton(
                    onClick = { onMoveClip(selectedClip.id, -1) },
                    border = BorderStroke(1.dp, GunmetalBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Move clip earlier", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("LEFT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
            if (canMoveRight) {
                OutlinedButton(
                    onClick = { onMoveClip(selectedClip.id, 1) },
                    border = BorderStroke(1.dp, GunmetalBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("RIGHT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Move clip later", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
            }
            OutlinedButton(
                onClick = { onDeleteClip(selectedClip.id) },
                border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete clip", tint = CrimsonStrike, modifier = Modifier.size(16.dp))
            }
        }

        // Trim In / Out RangeSlider
        val maxDur = selectedClip.sourceDurationMs.coerceAtLeast(1000L).toFloat()
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Trim Window", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "${formatTimecode(selectedClip.trimStartMs)} → ${formatTimecode(selectedClip.trimEndMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberCyan,
                )
            }
            RangeSlider(
                value = selectedClip.trimStartMs.toFloat().coerceIn(0f, maxDur)..selectedClip.trimEndMs.toFloat().coerceIn(0f, maxDur),
                onValueChange = { range ->
                    onUpdateTrim(selectedClip.id, range.start.toLong(), range.endInclusive.toLong())
                },
                valueRange = 0f..maxDur,
                colors = SliderDefaults.colors(
                    thumbColor = CyberCyan,
                    activeTrackColor = CyberCyan,
                    inactiveTrackColor = SteelBezel,
                ),
            )
        }

        // Velocity / Speed Presets
        TacticalSectionHeader(title = "Velocity & Speed Ramp", badge = selectedClip.speedPreset.label, accent = HellfireEmber)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpeedPreset.entries.forEach { preset ->
                val active = selectedClip.speedPreset == preset
                FilterChip(
                    selected = active,
                    onClick = { onUpdateSpeed(selectedClip.id, preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HellfireEmber.copy(alpha = 0.25f),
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

        // Transition FX
        TacticalSectionHeader(title = "Cut-In Transition", badge = selectedClip.transitionIn.label, accent = CyberCyan)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransitionStyle.entries.forEach { transition ->
                val active = selectedClip.transitionIn == transition
                FilterChip(
                    selected = active,
                    onClick = { onUpdateTransition(selectedClip.id, transition) },
                    label = { Text(transition.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                        selectedLabelColor = CyberCyan,
                        containerColor = CarbonRack,
                        labelColor = TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = GunmetalBorder,
                        selectedBorderColor = CyberCyan,
                    ),
                    modifier = Modifier.heightIn(min = 42.dp),
                )
            }
        }
    }
}

@Composable
fun ColorGradePanel(
    colorGrade: ColorGradeConfig,
    hasProAccess: Boolean,
    onRequireProUpgrade: () -> Unit,
    onSelectLut: (LutPreset) -> Unit,
    onUpdateColor: ((ColorGradeConfig) -> ColorGradeConfig) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TacticalSectionHeader(
            title = "Pro Color & Quality Engine",
            badge = colorGrade.lutPreset.label,
            accent = CrimsonStrike,
        )

        // 1-Tap Ultra Crisp HD Enhancer
        Surface(
            color = CarbonRack,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (colorGrade.ultraCrispEnabled) CyberCyan else GunmetalBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ultra-Crisp Clarity & Pop",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Micro-contrast + color depth boost for crisp mobile screen recording",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
                Switch(
                    checked = colorGrade.ultraCrispEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateColor { it.copy(ultraCrispEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan, checkedTrackColor = CyberCyan.copy(alpha = 0.35f)),
                )
            }
        }

        // Demonic LUT Strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val proLuts = setOf(LutPreset.CYBER_BLOOD, LutPreset.OBSIDIAN_NEON, LutPreset.GOLDEN_CLUTCH)
            LutPreset.entries.forEach { lut ->
                val active = colorGrade.lutPreset == lut
                val locked = !hasProAccess && lut in proLuts
                FilterChip(
                    selected = active,
                    onClick = {
                        if (locked) onRequireProUpgrade() else onSelectLut(lut)
                    },
                    label = {
                        Text(
                            text = if (locked) "${lut.label} (PRO)" else lut.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    leadingIcon = if (locked) {
                        {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Pro LUT",
                                tint = KillGold,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonStrike.copy(alpha = 0.24f),
                        selectedLabelColor = CrimsonStrike,
                        containerColor = CarbonRack,
                        labelColor = if (locked) KillGold else TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = if (locked) KillGold.copy(alpha = 0.5f) else GunmetalBorder,
                        selectedBorderColor = CrimsonStrike,
                    ),
                    modifier = Modifier.heightIn(min = 42.dp),
                )
            }
        }

        DemonSlider(
            label = "Exposure / Brightness",
            value = colorGrade.brightness,
            valueRange = -0.35f..0.35f,
            formattedValue = String.format(Locale.US, "%+.2f", colorGrade.brightness),
            accent = CyberCyan,
            onValueChange = { v -> onUpdateColor { it.copy(brightness = v) } },
        )
        DemonSlider(
            label = "Contrast Punch",
            value = colorGrade.contrast,
            valueRange = -0.4f..0.6f,
            formattedValue = String.format(Locale.US, "%+.2f", colorGrade.contrast),
            accent = CrimsonStrike,
            onValueChange = { v -> onUpdateColor { it.copy(contrast = v) } },
        )
        DemonSlider(
            label = "Color Vibrance / Saturation",
            value = colorGrade.saturation,
            valueRange = -0.9f..0.9f,
            formattedValue = String.format(Locale.US, "%+.0f%%", colorGrade.saturation * 100),
            accent = HellfireEmber,
            onValueChange = { v -> onUpdateColor { it.copy(saturation = v) } },
        )
        DemonSlider(
            label = "Blood Crimson Gain",
            value = colorGrade.redBoost,
            valueRange = 0.7f..1.55f,
            formattedValue = String.format(Locale.US, "%.2fx", colorGrade.redBoost),
            accent = CrimsonStrike,
            onValueChange = { v -> onUpdateColor { it.copy(redBoost = v) } },
        )
        DemonSlider(
            label = "Temperature (Cool ↔ Hellfire)",
            value = colorGrade.temperature,
            valueRange = -1f..1f,
            formattedValue = String.format(Locale.US, "%+.2f", colorGrade.temperature),
            accent = KillGold,
            onValueChange = { v -> onUpdateColor { it.copy(temperature = v) } },
        )
        DemonSlider(
            label = "Tactical Vignette",
            value = colorGrade.vignetteStrength,
            valueRange = 0f..1f,
            formattedValue = "${(colorGrade.vignetteStrength * 100).toInt()}%",
            accent = CrimsonStrike,
            onValueChange = { v -> onUpdateColor { it.copy(vignetteStrength = v) } },
        )
    }
}

@Composable
fun AudioMixPanel(
    audioMix: AudioMixConfig,
    isPlaying: Boolean,
    hasProAccess: Boolean,
    onRequireProUpgrade: () -> Unit,
    onPickBgm: () -> Unit,
    onOpenOnlineSoundVault: () -> Unit,
    onUpdateAudioMix: ((AudioMixConfig) -> AudioMixConfig) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TacticalSectionHeader(
            title = "3-Channel Audio Mixing Console",
            badge = if (audioMix.bassPunchEnabled) "BASS PUNCH ON" else "CLEAN MIX",
            accent = CyberCyan,
        )

        // Live VU Meter Readouts
        Surface(
            color = CarbonRack,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GunmetalBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VuMeterBar(
                    label = "GAME SFX",
                    level = audioMix.gameVolume,
                    isPlaying = isPlaying,
                    isMuted = audioMix.gameMuted,
                    accent = CyberCyan,
                )
                VuMeterBar(
                    label = "BGM BEAT",
                    level = if (audioMix.bgmUriString != null) audioMix.bgmVolume else 0f,
                    isPlaying = isPlaying,
                    isMuted = audioMix.bgmMuted || audioMix.bgmUriString == null,
                    accent = CrimsonStrike,
                )
            }
        }

        // Game Audio Fader + Mute
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                DemonSlider(
                    label = "Game Gunshots & Comms Gain",
                    value = audioMix.gameVolume,
                    valueRange = 0f..2f,
                    formattedValue = "${(audioMix.gameVolume * 100).toInt()}%",
                    accent = CyberCyan,
                    onValueChange = { v -> onUpdateAudioMix { it.copy(gameVolume = v) } },
                )
            }
            IconButton(
                onClick = { onUpdateAudioMix { it.copy(gameMuted = !it.gameMuted) } },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (audioMix.gameMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Mute game audio",
                    tint = if (audioMix.gameMuted) CrimsonStrike else CyberCyan,
                )
            }
        }

        // BGM Loader + Online Sound Vault
        Surface(
            color = CarbonRack,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GunmetalBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = HellfireEmber,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = audioMix.bgmTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (audioMix.bgmUriString == null) "Load local file or fetch online beat" else "Synced & Mixed on Export",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenOnlineSoundVault,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = VoidBlack),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_online_sound_vault_button"),
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("ONLINE SOUNDS", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onPickBgm,
                        colors = ButtonDefaults.buttonColors(containerColor = HellfireEmber, contentColor = VoidBlack),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_bgm_button"),
                    ) {
                        Text("LOCAL FILE", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                DemonSlider(
                    label = "Music / Phonk Gain",
                    value = audioMix.bgmVolume,
                    valueRange = 0f..2f,
                    formattedValue = "${(audioMix.bgmVolume * 100).toInt()}%",
                    accent = HellfireEmber,
                    onValueChange = { v -> onUpdateAudioMix { it.copy(bgmVolume = v) } },
                )
            }
            IconButton(
                onClick = { onUpdateAudioMix { it.copy(bgmMuted = !it.bgmMuted) } },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (audioMix.bgmMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Mute BGM",
                    tint = if (audioMix.bgmMuted) CrimsonStrike else HellfireEmber,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasProAccess) "Soft-Clipper Bass Punch" else "Soft-Clipper Bass Punch (PRO)",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasProAccess) TextPrimary else KillGold,
                )
                Text("Boosts gunshot transients & phonk sub-bass without clipping", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Switch(
                checked = audioMix.bassPunchEnabled && hasProAccess,
                onCheckedChange = { enabled ->
                    if (!hasProAccess) {
                        onRequireProUpgrade()
                    } else {
                        onUpdateAudioMix { it.copy(bassPunchEnabled = enabled) }
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = CrimsonStrike, checkedTrackColor = CrimsonStrike.copy(alpha = 0.35f)),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Loop Music Track", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Auto-loop beat across full highlight length", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Switch(
                checked = audioMix.bgmLoop,
                onCheckedChange = { enabled -> onUpdateAudioMix { it.copy(bgmLoop = enabled) } },
                colors = SwitchDefaults.colors(checkedThumbColor = CyberCyan, checkedTrackColor = CyberCyan.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
fun FxAndHudPanel(
    overlay: OverlayConfig,
    onUpdateOverlay: ((OverlayConfig) -> OverlayConfig) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TacticalSectionHeader(
            title = "Killstreak HUD & Kinetic FX",
            badge = overlay.calloutType.label,
            accent = CrimsonStrike,
        )

        // Killstreak Badge Picker
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KillCalloutType.entries.forEach { callout ->
                val active = overlay.calloutType == callout
                FilterChip(
                    selected = active,
                    onClick = { onUpdateOverlay { it.copy(calloutType = callout) } },
                    label = { Text(callout.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonStrike.copy(alpha = 0.25f),
                        selectedLabelColor = CrimsonStrike,
                        containerColor = CarbonRack,
                        labelColor = TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = GunmetalBorder,
                        selectedBorderColor = CrimsonStrike,
                    ),
                    modifier = Modifier.heightIn(min = 42.dp),
                )
            }
        }

        OutlinedTextField(
            value = overlay.headlineText,
            onValueChange = { txt -> onUpdateOverlay { it.copy(headlineText = txt) } },
            label = { Text("Kinetic Hook Banner (e.g. 1v4 NO SCOPE)") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrimsonStrike,
                unfocusedBorderColor = GunmetalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = CrimsonStrike,
                unfocusedLabelColor = TextMuted,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = overlay.watermarkText,
            onValueChange = { txt -> onUpdateOverlay { it.copy(watermarkText = txt) } },
            label = { Text("Creator Handle Watermark") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = GunmetalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = CyberCyan,
                unfocusedLabelColor = TextMuted,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Show Creator Watermark", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = overlay.showWatermark,
                onCheckedChange = { onUpdateOverlay { o -> o.copy(showWatermark = it) } },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Zoom Punch on Cut", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = overlay.zoomPunchOnCut,
                onCheckedChange = { onUpdateOverlay { o -> o.copy(zoomPunchOnCut = it) } },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tactical Impact Screen Shake", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = overlay.screenShakeEnabled,
                onCheckedChange = { onUpdateOverlay { o -> o.copy(screenShakeEnabled = it) } },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("TikTok / Reels Safe-Zone Grid", style = MaterialTheme.typography.bodyLarge, color = CyberCyan)
            Switch(
                checked = overlay.showSafeZoneGuide,
                onCheckedChange = { onUpdateOverlay { o -> o.copy(showSafeZoneGuide = it) } },
            )
        }
    }
}

@Composable
fun FormatAndCropPanel(
    currentAspect: AspectRatioPreset,
    currentPlatform: SocialPlatform,
    onSelectAspect: (AspectRatioPreset) -> Unit,
    onSelectPlatform: (SocialPlatform) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TacticalSectionHeader(
            title = "Social Aspect Ratio",
            badge = currentAspect.label,
            accent = CyberCyan,
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AspectRatioPreset.entries.forEach { ratio ->
                val active = currentAspect == ratio
                FilterChip(
                    selected = active,
                    onClick = { onSelectAspect(ratio) },
                    label = { Text(ratio.label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberCyan.copy(alpha = 0.22f),
                        selectedLabelColor = CyberCyan,
                        containerColor = CarbonRack,
                        labelColor = TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = GunmetalBorder,
                        selectedBorderColor = CyberCyan,
                    ),
                    modifier = Modifier.heightIn(min = 44.dp),
                )
            }
        }

        TacticalSectionHeader(
            title = "Auto-Optimize For Platform",
            badge = currentPlatform.label,
            accent = CrimsonStrike,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SocialPlatform.entries.forEach { platform ->
                val active = currentPlatform == platform
                Surface(
                    color = if (active) CrimsonStrike.copy(alpha = 0.16f) else CarbonRack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) CrimsonStrike else GunmetalBorder),
                    onClick = { onSelectPlatform(platform) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = platform.label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) CrimsonStrike else TextPrimary,
                        )
                        Text(
                            text = "${platform.aspectLabel} • ${platform.recommendedFps}FPS • ${platform.recommendedBitrateMbps}Mbps",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExportPanel(
    project: StrikeProject,
    hasProAccess: Boolean,
    onRequireProUpgrade: () -> Unit,
    onUpdateExport: ((ExportConfig) -> ExportConfig) -> Unit,
    onStartExport: () -> Unit,
) {
    val cfg = project.exportConfig
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TacticalSectionHeader(
            title = "Master Render Engine",
            badge = "${cfg.resolution.label} • ${cfg.fps} FPS",
            accent = CrimsonStrike,
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExportResolution.entries.forEach { res ->
                val active = cfg.resolution == res
                val locked = !hasProAccess && (res == ExportResolution.QHD_1440P || res == ExportResolution.UHD_4K)
                FilterChip(
                    selected = active,
                    onClick = {
                        if (locked) onRequireProUpgrade() else onUpdateExport { it.copy(resolution = res) }
                    },
                    label = {
                        Text(
                            text = if (locked) "${res.label} (PRO)" else res.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    leadingIcon = if (locked) {
                        { Icon(Icons.Default.Lock, contentDescription = "Pro Resolution", tint = KillGold, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonStrike.copy(alpha = 0.25f),
                        selectedLabelColor = CrimsonStrike,
                        containerColor = CarbonRack,
                        labelColor = if (locked) KillGold else TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = if (locked) KillGold.copy(alpha = 0.5f) else GunmetalBorder,
                        selectedBorderColor = CrimsonStrike,
                    ),
                    modifier = Modifier.heightIn(min = 44.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(30, 60).forEach { fps ->
                val active = cfg.fps == fps
                FilterChip(
                    selected = active,
                    onClick = { onUpdateExport { it.copy(fps = fps) } },
                    label = { Text("$fps FPS", style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberCyan.copy(alpha = 0.22f),
                        selectedLabelColor = CyberCyan,
                        containerColor = CarbonRack,
                        labelColor = TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = GunmetalBorder,
                        selectedBorderColor = CyberCyan,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VideoCodecOption.entries.forEach { codec ->
                val active = cfg.codec == codec
                val locked = !hasProAccess && codec == VideoCodecOption.H265_HEVC
                FilterChip(
                    selected = active,
                    onClick = {
                        if (locked) onRequireProUpgrade() else onUpdateExport { it.copy(codec = codec) }
                    },
                    label = {
                        Text(
                            text = if (locked) "${codec.label} (PRO)" else codec.label,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    leadingIcon = if (locked) {
                        { Icon(Icons.Default.Lock, contentDescription = "Pro Codec", tint = KillGold, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HellfireEmber.copy(alpha = 0.22f),
                        selectedLabelColor = HellfireEmber,
                        containerColor = CarbonRack,
                        labelColor = if (locked) KillGold else TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = if (locked) KillGold.copy(alpha = 0.5f) else GunmetalBorder,
                        selectedBorderColor = HellfireEmber,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                )
            }
        }

        DemonSlider(
            label = "Master Video Bitrate",
            value = cfg.bitrateMbps.toFloat(),
            valueRange = 8f..50f,
            formattedValue = "${cfg.bitrateMbps} Mbps",
            accent = CrimsonStrike,
            onValueChange = { v -> onUpdateExport { it.copy(bitrateMbps = v.toInt()) } },
        )

        val estMb = ((project.totalDurationMs / 1000f) * (cfg.bitrateMbps / 8f)).coerceAtLeast(0.5f)
        Text(
            text = "Estimated size: ~${String.format(Locale.US, "%.1f", estMb)} MB • Saves to Movies/StrikeCut/",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )

        Button(
            onClick = onStartExport,
            enabled = project.clips.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonStrike,
                contentColor = TextPrimary,
                disabledContainerColor = GunmetalBorder,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("export_master_button"),
        ) {
            Icon(Icons.Default.RocketLaunch, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "RENDER ${cfg.resolution.label.uppercase()} MASTER MP4",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
