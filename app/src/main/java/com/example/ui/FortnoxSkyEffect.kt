package com.example.ui

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.FortnoxParams
import com.example.FortnoxViewModel
import com.example.SKY_MASK_DIAGNOSTIC
import com.example.SkyPalette
import com.example.SkyRecolorParams
import com.example.SkySource
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
internal fun SkyEffectInspector(params: FortnoxParams, viewModel: FortnoxViewModel, hostView: View) {
    val sky = params.sky
    val padding = FortnoxGlassMetrics.ContentHorizontalPadding

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = padding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Исходное небо", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        LiquidGlassChip(
            label = "Маска",
            icon = Icons.Default.Visibility,
            isSelected = params.diagnosticMode == SKY_MASK_DIAGNOSTIC,
            testTag = "sky_mask_preview",
            onClick = { viewModel.toggleDiagnosticMap(SKY_MASK_DIAGNOSTIC) }
        )
    }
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

    SkyPaletteStrip("Цвет неба", isGradient = false, sky, viewModel, hostView)
    SkyPaletteStrip("Градиенты", isGradient = true, sky, viewModel, hostView)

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
        if (sky.source == SkySource.BLUE) {
            Text(
                "Перекрашиваются голубые участки и отражения.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else if (sky.source != SkySource.UPPER_FRAME) {
            StudioParameterSlider(
                label = "Защита объектов",
                value = sky.edgeProtection,
                defaultValue = SkyRecolorParams().edgeProtection,
                valueRange = 0f..1f,
                formattedValue = "${(sky.edgeProtection * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_sky_edge_protection",
                hostView = hostView,
                onValueChange = viewModel::updateSkyEdgeProtection
            )
        } else {
            Text(
                "Цвет применяется ко всей области выше границы.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SkyPaletteStrip(
    title: String,
    isGradient: Boolean,
    sky: SkyRecolorParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    Text(
        title,
        Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary
    )
    HorizontalGlassStrip(stripTestTag = if (isGradient) "sky_gradients" else "sky_palettes") {
        SkyPalette.entries.filter { it.isHeightGradient == isGradient }.forEach { palette ->
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = Color(palette.brightHex),
                swatchBrush = Brush.horizontalGradient(palette.swatchColors.map { Color(it) }),
                isSelected = palette == sky.palette && sky.intensity > 0f,
                testTag = "sky_palette_${palette.name}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectSkyPalette(palette)
                }
            )
        }
    }
}
