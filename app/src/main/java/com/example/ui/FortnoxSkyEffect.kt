package com.example.ui

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.FortnoxViewModel
import com.example.SkyPalette
import com.example.SkyRecolorParams
import com.example.SkySource
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
internal fun SkyEffectInspector(sky: SkyRecolorParams, viewModel: FortnoxViewModel, hostView: View) {
    val padding = FortnoxGlassMetrics.ContentHorizontalPadding

    Text("Исходное небо", Modifier.padding(horizontal = padding), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    HorizontalGlassStrip(stripTestTag = "sky_sources") {
        SkySource.entries.forEach { source ->
            LiquidGlassChip(
                label = source.label,
                isSelected = source == sky.source,
                testTag = "sky_source_${source.shaderCode}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectSkySource(source)
                }
            )
        }
    }

    Text("Цвет неба", Modifier.padding(horizontal = padding), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    HorizontalGlassStrip(stripTestTag = "sky_palettes") {
        SkyPalette.entries.forEach { palette ->
            val bright = Color(palette.brightHex)
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = bright,
                swatchBrush = Brush.horizontalGradient(listOf(Color(palette.darkHex), bright)),
                isSelected = palette == sky.palette && sky.intensity > 0f,
                testTag = "sky_palette_${palette.name}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectSkyPalette(palette)
                }
            )
        }
    }

    Column(Modifier.padding(horizontal = padding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StudioParameterSlider(
            label = "Интенсивность",
            value = sky.intensity,
            defaultValue = 0f,
            valueRange = 0f..1f,
            formattedValue = "${(sky.intensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_sky_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateSkyIntensity
        )
        StudioParameterSlider(
            label = "Нижняя граница",
            value = sky.lowerEdge,
            defaultValue = SkyRecolorParams().lowerEdge,
            valueRange = 0.1f..1f,
            formattedValue = "${(sky.lowerEdge * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_sky_lower_edge",
            hostView = hostView,
            onValueChange = viewModel::updateSkyLowerEdge
        )
        if (sky.source == SkySource.UPPER_FRAME) {
            Text(
                "Цвет применяется ко всей области выше границы.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
