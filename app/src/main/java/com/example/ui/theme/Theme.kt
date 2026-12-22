package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BajadFlixColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = InkOnAccent,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = InkPrimary,
    secondary = MarqueeGold,
    onSecondary = CinemaOnyx,
    secondaryContainer = MarqueeGoldSoft,
    onSecondaryContainer = MarqueeGold,
    tertiary = SignalEmerald,
    onTertiary = CinemaOnyx,
    background = CinemaOnyx,
    onBackground = InkPrimary,
    surface = CinemaVoid,
    onSurface = InkPrimary,
    surfaceVariant = CinemaElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CinemaOnyx,
    surfaceContainerLow = CinemaVoid,
    surfaceContainer = CinemaElevated,
    surfaceContainerHigh = CinemaSurface,
    surfaceContainerHighest = CinemaSurfaceBright,
    outline = CinemaBorder,
    outlineVariant = CinemaSurfaceBright
)

val BajadFlixShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BajadFlixTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BajadFlixColorScheme,
        typography = Typography,
        shapes = BajadFlixShapes,
        content = content
    )
}
