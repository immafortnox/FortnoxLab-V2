package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = darkColorScheme(
    primary = StudioAccent,
    onPrimary = CarbonVoid,
    primaryContainer = StudioAccentDim,
    onPrimaryContainer = TextPrimary,
    secondary = TextSecondary,
    onSecondary = CarbonVoid,
    secondaryContainer = DarkroomElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = GrainSilver,
    onTertiary = CarbonVoid,
    background = CarbonVoid,
    onBackground = TextPrimary,
    surface = DarkroomPanel,
    onSurface = TextPrimary,
    surfaceContainerLowest = CarbonVoid,
    surfaceContainerLow = DarkroomSurface,
    surfaceContainer = DarkroomPanel,
    surfaceContainerHigh = DarkroomElevated,
    surfaceContainerHighest = DarkroomElevated,
    surfaceVariant = DarkroomElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassRimTop,
    outlineVariant = GridHairline
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FortnoxLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
