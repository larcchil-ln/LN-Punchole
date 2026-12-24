package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LnIslandShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LnIslandTheme(
    accentColor: Color = AccentCyan,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = ObsidianBg,
        primaryContainer = accentColor.copy(alpha = 0.16f),
        onPrimaryContainer = accentColor,
        secondary = AccentIndigo,
        onSecondary = ObsidianBg,
        secondaryContainer = SurfaceElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = AccentMint,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = SurfaceDark,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceCard,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = IslandPureBlack,
        surfaceContainerLow = ObsidianBg,
        surfaceContainer = SurfaceCard,
        surfaceContainerHigh = SurfaceElevated,
        surfaceContainerHighest = Color(0xFF252D40),
        outline = OutlineSubtle,
        outlineVariant = OutlineSubtle.copy(alpha = 0.6f),
        error = StatusDanger,
        onError = TextPrimary,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LnIslandTypography,
        shapes = LnIslandShapes,
        content = content,
    )
}
