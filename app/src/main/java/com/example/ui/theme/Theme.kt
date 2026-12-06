package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TikTokIndiaDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonPink,
    onSecondary = TricolorWhite,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = NeonPink,
    tertiary = TricolorSaffron,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = ErrorRose,
    onError = ObsidianBlack
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TikTokIndiaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TikTokIndiaDarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
