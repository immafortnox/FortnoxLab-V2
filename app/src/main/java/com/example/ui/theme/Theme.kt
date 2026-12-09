package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

object FortnoxShapes {
    val Panel = RoundedCornerShape(26.dp)
    val Dock = RoundedCornerShape(24.dp)
    val DockTab = RoundedCornerShape(20.dp)
    val Card = RoundedCornerShape(16.dp)
    val SegmentedTrack = RoundedCornerShape(14.dp)
    val IconButton = RoundedCornerShape(14.dp)
    val InnerTile = RoundedCornerShape(12.dp)
    val SegmentedThumb = RoundedCornerShape(11.dp)
    val Badge = RoundedCornerShape(8.dp)
    val Pill = CircleShape
}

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
    surfaceContainerHighest = ControlIdle,
    surfaceVariant = DarkroomElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineMedium,
    outlineVariant = HairlineSubtle
)

val StudioShapes = Shapes(
    extraSmall = FortnoxShapes.SegmentedThumb,
    small = FortnoxShapes.SegmentedTrack,
    medium = FortnoxShapes.Card,
    large = FortnoxShapes.Dock,
    extraLarge = FortnoxShapes.Panel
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
