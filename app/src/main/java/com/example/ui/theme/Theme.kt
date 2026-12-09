package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StrikeCutColorScheme = darkColorScheme(
    primary = CrimsonStrike,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = TextPrimary,
    secondary = CyberCyan,
    onSecondary = VoidBlack,
    secondaryContainer = CyberCyanMuted,
    onSecondaryContainer = CyberCyan,
    tertiary = HellfireEmber,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonRack,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CarbonRack,
    surfaceContainerHigh = SteelBezel,
    surfaceContainerHighest = GunmetalBorder,
    outline = GunmetalBorder,
    outlineVariant = SteelBezel,
    error = BloodGlow,
    onError = VoidBlack,
)

private val StrikeCutShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun StrikeCutTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StrikeCutColorScheme,
        typography = StrikeCutTypography,
        shapes = StrikeCutShapes,
        content = content,
    )
}
