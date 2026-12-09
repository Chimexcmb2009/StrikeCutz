package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioMixConfig
import com.example.model.KillCalloutType
import com.example.model.OverlayConfig
import com.example.model.VideoClipItem
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.HellfireEmber
import com.example.ui.theme.KillGold
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VenomGreen
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

fun formatTimecode(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (safeMs % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}

@Composable
fun TacticalSectionHeader(
    title: String,
    badge: String? = null,
    accent: Color = CrimsonStrike,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(16.dp)
                    .background(accent, RoundedCornerShape(2.dp)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
        }
        if (badge != null) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun DemonSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    accent: Color = CrimsonStrike,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Text(
                text = formattedValue,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SteelBezel,
            ),
            modifier = Modifier.height(34.dp),
        )
    }
}

@Composable
fun LiveHudPreviewLayer(
    overlay: OverlayConfig,
    vignetteStrength: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (vignetteStrength > 0.05f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF190006).copy(alpha = vignetteStrength * 0.35f),
                            Color(0xFF060103).copy(alpha = vignetteStrength * 0.78f),
                        ),
                        radius = maxOf(size.width, size.height) * 0.72f,
                    ),
                )
            }
        }

        if (overlay.calloutType != KillCalloutType.NONE) {
            val accent = Color(overlay.calloutType.accentHex)
            Surface(
                color = VoidBlack.copy(alpha = 0.82f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, accent),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(14.dp)
                            .background(accent, RoundedCornerShape(2.dp)),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = overlay.calloutType.badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                }
            }
        }

        if (overlay.headlineText.isNotBlank()) {
            Text(
                text = overlay.headlineText.trim().uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                ),
                color = Color(overlay.headlineColorHex),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp)
                    .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        if (overlay.showWatermark && overlay.watermarkText.isNotBlank()) {
            Text(
                text = overlay.watermarkText,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp),
            )
        }

        if (overlay.showSafeZoneGuide) {
            // TikTok / Reels / YT Shorts UI Dead-Zone Grid
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, CyberCyan.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp, bottom = 24.dp)
                        .width(44.dp)
                        .height(140.dp)
                        .border(1.dp, CyberCyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .background(CyberCyan.copy(alpha = 0.09f)),
                ) {
                    Text(
                        text = "UI\nSAFE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 6.dp, end = 58.dp)
                        .fillMaxWidth()
                        .height(42.dp)
                        .border(1.dp, CyberCyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .background(CyberCyan.copy(alpha = 0.09f)),
                ) {
                    Text(
                        text = "CAPTION / SOCIAL SAFE ZONE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

@Composable
fun VuMeterBar(
    label: String,
    level: Float,
    isPlaying: Boolean,
    isMuted: Boolean,
    accent: Color,
) {
    var pulse by remember { mutableFloatStateOf(0.15f) }
    LaunchedEffect(isPlaying, isMuted, level) {
        while (isPlaying && !isMuted && level > 0.02f) {
            pulse = (0.45f + Random.nextFloat() * 0.55f) * (level / 1.4f).coerceIn(0.1f, 1f)
            delay(90L)
        }
        pulse = 0.04f
    }
    val animatedLevel by animateFloatAsState(
        targetValue = if (isMuted) 0f else pulse.coerceIn(0f, 1f),
        animationSpec = tween(85),
        label = "vu",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(64.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VoidBlack),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedLevel)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(VenomGreen, KillGold, accent),
                        ),
                    ),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isMuted) "MUTE" else "${(level * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (isMuted) BloodTextMuted else accent,
            modifier = Modifier.width(40.dp),
        )
    }
}

private val BloodTextMuted = TextMuted

@Composable
fun DemonicTimeline(
    clips: List<VideoClipItem>,
    selectedClipId: String?,
    thumbnails: Map<String, List<Bitmap>>,
    audioMix: AudioMixConfig,
    playbackPositionMs: Long,
    totalDurationMs: Long,
    onSelectClip: (String) -> Unit,
    onSeekMs: (Long) -> Unit,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .border(BorderStroke(1.dp, GunmetalBorder))
            .padding(vertical = 8.dp),
    ) {
        // Time ruler + playhead position bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TIMELINE // ${clips.size} CLIP${if (clips.size == 1) "" else "S"}",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan,
            )
            Text(
                text = "${formatTimecode(playbackPositionMs)} / ${formatTimecode(totalDurationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
            )
        }

        Spacer(Modifier.height(6.dp))

        // Multi-track scrollable deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                // Track 1: Main Video Filmstrip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (clips.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(280.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CarbonRack)
                                .border(1.dp, GunmetalBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Tap + ADD CLIP to load Blood Strike footage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                        }
                    } else {
                        var runningMs = 0L
                        clips.forEach { clip ->
                            val isSelected = clip.id == selectedClipId
                            val widthDp = ((clip.effectiveDurationMs / 1000f) * 34f)
                                .coerceIn(110f, 260f).dp
                            val frames = thumbnails[clip.id].orEmpty()
                            val clipStart = runningMs
                            runningMs += clip.effectiveDurationMs

                            Box(
                                modifier = Modifier
                                    .width(widthDp)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SteelBezel)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) CrimsonStrike else GunmetalBorder,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable {
                                        onSelectClip(clip.id)
                                        onSeekMs(clipStart)
                                    },
                            ) {
                                if (frames.isNotEmpty()) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        frames.forEach { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = clip.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    VoidBlack.copy(alpha = 0.55f),
                                                    Color.Transparent,
                                                    VoidBlack.copy(alpha = 0.72f),
                                                ),
                                            ),
                                        ),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .align(Alignment.TopStart),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = clip.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = clip.speedPreset.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) CrimsonStrike else CyberCyan,
                                    )
                                }
                                Text(
                                    text = "${formatTimecode(clip.effectiveDurationMs)} • ${clip.transitionIn.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Track 2: Game Audio Waveform Strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(if (clips.isEmpty()) 280.dp else 340.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(CarbonRack)
                        .border(1.dp, GunmetalBorder.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (audioMix.gameMuted) TextMuted else CyberCyan,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (audioMix.gameMuted) {
                            "GAME SFX: MUTED"
                        } else {
                            "GAME SFX ${(audioMix.gameVolume * 100).toInt()}%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (audioMix.gameMuted) TextMuted else CyberCyan,
                    )
                    Spacer(Modifier.width(10.dp))
                    Canvas(modifier = Modifier.weight(1f).height(12.dp)) {
                        val bars = 36
                        val step = size.width / bars
                        for (i in 0 until bars) {
                            val amp = ((i * 19 + 7) % 11) / 11f
                            val h = size.height * (0.25f + amp * 0.75f)
                            drawLine(
                                color = if (audioMix.gameMuted) TextMuted else CyberCyan.copy(alpha = 0.7f),
                                start = Offset(i * step + 2f, size.height - h),
                                end = Offset(i * step + 2f, size.height),
                                strokeWidth = 2.5f,
                            )
                        }
                    }
                }

                // Track 3: BGM / Phonk Mix Strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(if (clips.isEmpty()) 280.dp else 340.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(CarbonRack)
                        .border(
                            1.dp,
                            if (audioMix.bgmUriString != null) CrimsonStrike.copy(alpha = 0.6f) else GunmetalBorder,
                            RoundedCornerShape(5.dp),
                        )
                        .padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (audioMix.bgmUriString != null && !audioMix.bgmMuted) HellfireEmber else TextMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (audioMix.bgmUriString == null) {
                            "BGM TRACK: NONE (Load in Audio Mix)"
                        } else if (audioMix.bgmMuted) {
                            "BGM: MUTED"
                        } else {
                            "${audioMix.bgmTitle} (${(audioMix.bgmVolume * 100).toInt()}%)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (audioMix.bgmUriString != null && !audioMix.bgmMuted) HellfireEmber else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
