package com.example.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SocialPlatform(
    val label: String,
    val aspectLabel: String,
    val defaultAspect: AspectRatioPreset,
    val recommendedFps: Int,
    val recommendedBitrateMbps: Int,
) {
    TIKTOK("TikTok", "9:16", AspectRatioPreset.PORTRAIT_9_16, 60, 22),
    YOUTUBE_SHORTS("YT Shorts", "9:16", AspectRatioPreset.PORTRAIT_9_16, 60, 24),
    YOUTUBE_HD("YouTube 4K", "16:9", AspectRatioPreset.LANDSCAPE_16_9, 60, 42),
    INSTAGRAM_REELS("IG Reels", "9:16", AspectRatioPreset.PORTRAIT_9_16, 60, 20),
    FACEBOOK("Facebook", "4:5", AspectRatioPreset.FEED_4_5, 30, 16),
}

@Serializable
enum class AspectRatioPreset(
    val label: String,
    val ratioFloat: Float,
) {
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    FEED_4_5("4:5", 4f / 5f),
    SQUARE_1_1("1:1", 1f),
}

@Serializable
enum class SpeedPreset(
    val label: String,
    val multiplier: Float,
    val badge: String,
) {
    NORMAL_1X("1.0x", 1.0f, "STD"),
    CLUTCH_0_5X("0.5x Clutch", 0.5f, "0.5x"),
    BULLET_0_35X("0.35x Bullet", 0.35f, "0.35x"),
    HYPER_1_75X("1.75x Rush", 1.75f, "1.75x"),
    BLITZ_2_5X("2.5x Blitz", 2.5f, "2.5x"),
    FLICK_RAMP("Flick Ramp", 0.7f, "RAMP"),
}

@Serializable
enum class TransitionStyle(val label: String) {
    NONE("Cut"),
    CRIMSON_FLASH("Crimson Flash"),
    GLITCH_SNAP("Glitch Snap"),
    ZOOM_PUNCH("Zoom Punch"),
    BLACK_WIPE("Black Wipe"),
}

@Serializable
enum class LutPreset(
    val label: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val redGain: Float,
    val greenGain: Float,
    val blueGain: Float,
    val hueShift: Float,
) {
    NONE("Raw Feed", 0f, 0f, 0f, 1f, 1f, 1f, 0f),
    DEMON_RED("Demon Red", -0.03f, 0.28f, 0.22f, 1.32f, 0.86f, 0.84f, -4f),
    CYBER_BLOOD("Cyber Blood", 0.02f, 0.24f, 0.30f, 1.24f, 0.96f, 1.22f, 6f),
    OBSIDIAN_NEON("Obsidian Neon", -0.06f, 0.36f, 0.18f, 1.06f, 1.04f, 1.26f, -8f),
    NOIR_KILLCAM("Noir Killcam", -0.04f, 0.42f, -0.78f, 1.18f, 0.95f, 0.95f, 0f),
    GOLDEN_CLUTCH("Golden Clutch", 0.05f, 0.22f, 0.26f, 1.26f, 1.14f, 0.82f, 8f),
    ARCTIC_SCOPE("Arctic Scope", 0.04f, 0.18f, -0.10f, 0.88f, 1.04f, 1.28f, -12f),
}

@Serializable
enum class KillCalloutType(
    val label: String,
    val badgeText: String,
    val accentHex: Long,
) {
    NONE("None", "", 0xFFFF1E38),
    ACE("ACE", "ACE // SQUAD ELIMINATED", 0xFFFF1E38),
    HEADSHOT_X4("4x HEADSHOT", "4x CRITICAL HEADSHOT", 0xFFFF5A1F),
    SQUAD_WIPE("SQUAD WIPE", "TEAM WIPE // CLEAN", 0xFF00F0FF),
    DEMONIC_CLUTCH("DEMONIC CLUTCH", "1v4 DEMONIC CLUTCH", 0xFFFF1E38),
    MVP_STRIKER("MVP STRIKER", "MATCH MVP // TOP FRAG", 0xFFFFB800),
}

@Serializable
enum class ExportResolution(
    val label: String,
    val shortDimension: Int,
) {
    HD_720P("720p HD", 720),
    FHD_1080P("1080p FHD", 1080),
    QHD_1440P("1440p 2K", 1440),
    UHD_4K("2160p 4K", 2160),
}

@Serializable
enum class VideoCodecOption(val label: String) {
    H264("H.264 (Universal)"),
    H265_HEVC("H.265 HEVC (Ultra)"),
}

@Serializable
data class VideoClipItem(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speedPreset: SpeedPreset = SpeedPreset.NORMAL_1X,
    val transitionIn: TransitionStyle = TransitionStyle.NONE,
    val volumeScale: Float = 1.0f,
    val isMuted: Boolean = false,
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(300L) / speedPreset.multiplier).toLong()
}

@Serializable
data class ColorGradeConfig(
    val lutPreset: LutPreset = LutPreset.DEMON_RED,
    val brightness: Float = 0f,       // -0.4f .. +0.4f
    val contrast: Float = 0.12f,      // -0.5f .. +0.7f
    val saturation: Float = 0.14f,    // -1.0f .. +1.0f
    val redBoost: Float = 1.08f,      // 0.7f .. 1.6f
    val temperature: Float = 0f,      // -1.0f (cool) .. +1.0f (warm)
    val vignetteStrength: Float = 0.35f,
    val ultraCrispEnabled: Boolean = true,
)

@Serializable
data class AudioMixConfig(
    val gameVolume: Float = 1.0f,     // 0.0f .. 2.0f
    val gameMuted: Boolean = false,
    val bgmUriString: String? = null,
    val bgmTitle: String = "No Track Loaded",
    val bgmVolume: Float = 0.75f,     // 0.0f .. 2.0f
    val bgmMuted: Boolean = false,
    val bgmLoop: Boolean = true,
    val bassPunchEnabled: Boolean = true,
    val fadeInMs: Long = 400L,
    val fadeOutMs: Long = 800L,
)

@Serializable
data class OverlayConfig(
    val watermarkText: String = "@STRIKE_GOD",
    val showWatermark: Boolean = true,
    val calloutType: KillCalloutType = KillCalloutType.DEMONIC_CLUTCH,
    val headlineText: String = "",
    val headlineColorHex: Long = 0xFFFF1E38,
    val showSafeZoneGuide: Boolean = false,
    val killFlashEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = false,
    val zoomPunchOnCut: Boolean = true,
)

@Serializable
data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 60,
    val codec: VideoCodecOption = VideoCodecOption.H264,
    val bitrateMbps: Int = 24,
    val targetPlatform: SocialPlatform = SocialPlatform.TIKTOK,
)

@Serializable
data class StrikeProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Blood Strike Clutch",
    val clips: List<VideoClipItem> = emptyList(),
    val colorGrade: ColorGradeConfig = ColorGradeConfig(),
    val audioMix: AudioMixConfig = AudioMixConfig(),
    val overlay: OverlayConfig = OverlayConfig(),
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val exportConfig: ExportConfig = ExportConfig(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val lastExportedUri: String? = null,
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }
}

data class ExportedVideoRecord(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSec: Long,
)
