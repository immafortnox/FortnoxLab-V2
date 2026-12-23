package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.FilmLeakPalette
import com.example.FortnoxParams
import com.example.FortnoxViewModel
import com.example.R
import com.example.VhsDeckPreset
import com.example.ui.theme.StudioAccent
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun LightLeakEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val rainbowLeakBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFF4D8D),
                Color(0xFFFFB74D),
                Color(0xFF4DD0E1),
                Color(0xFFB388FF),
                Color(0xFFFF4D8D)
            )
        )
    }
    HorizontalGlassStrip {
        FilmLeakPalette.entries.forEach { palette ->
            val isSelected = params.filmLeakPalette == palette && params.filmLeakIntensity > 0.002f
            val swatchBrush = remember(palette) {
                if (palette == FilmLeakPalette.RAINBOW || palette == FilmLeakPalette.PRISM_BEAM) {
                    rainbowLeakBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(palette.swatchHex),
                            Color(palette.secondarySwatchHex)
                        )
                    )
                }
            }
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = Color(palette.swatchHex),
                swatchBrush = swatchBrush,
                isSelected = isSelected,
                testTag = "film_leak_palette_${palette.name.lowercase(Locale.US)}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectFilmLeakPalette(palette)
                }
            )
        }
    }

    val deg = params.filmLeakAngle.roundToInt()
    val sideHint = when {
        deg <= 35 || deg >= 325 -> "Справа"
        deg in 55..125 -> "Снизу"
        deg in 145..215 -> "Слева"
        deg in 235..305 -> "Сверху"
        else -> "Угол"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        StudioParameterSlider(
            label = stringResource(R.string.param_film_leak_intensity),
            value = params.filmLeakIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.filmLeakIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_film_leak_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateFilmLeakIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_film_leak_angle),
            value = params.filmLeakAngle,
            defaultValue = 0.0f,
            valueRange = 0.0f..360.0f,
            formattedValue = "$deg° • $sideHint",
            accentColor = StudioAccent,
            testTag = "slider_fx_film_leak_angle",
            hostView = hostView,
            hapticStep = 45.0f,
            onValueChange = viewModel::updateFilmLeakAngle
        )
    }
}

@Composable
internal fun GrainEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        StudioParameterSlider(
            label = stringResource(R.string.param_grain_amount),
            value = params.grainAmount,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.grainAmount * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_grain_amount",
            hostView = hostView,
            onValueChange = viewModel::updateGrainAmount
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_grain_size),
            value = params.grainSize,
            defaultValue = 0.32f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.grainSize * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_grain_size",
            hostView = hostView,
            onValueChange = viewModel::updateGrainSize
        )
        EffectDetails("grain", params.grainResolution != .65f || params.grainRoughness != .35f ||
            params.grainChroma != 0f || params.emulsionTraces != 0f || params.grainShadows != .70f ||
            params.grainMidtones != .65f || params.grainHighlights != .25f) {
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_resolution),
                value = params.grainResolution,
                defaultValue = 0.65f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainResolution * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_resolution",
                hostView = hostView,
                onValueChange = viewModel::updateGrainResolution
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_roughness),
                value = params.grainRoughness,
                defaultValue = 0.35f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainRoughness * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_roughness",
                hostView = hostView,
                onValueChange = viewModel::updateGrainRoughness
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_chroma),
                value = params.grainChroma,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainChroma * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_chroma",
                hostView = hostView,
                onValueChange = viewModel::updateGrainChroma
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_emulsion_traces),
                value = params.emulsionTraces,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.emulsionTraces * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_emulsion_traces",
                hostView = hostView,
                onValueChange = viewModel::updateEmulsionTraces
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_shadows),
                value = params.grainShadows,
                defaultValue = 0.70f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainShadows * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_shadows",
                hostView = hostView,
                onValueChange = viewModel::updateGrainShadows
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_midtones),
                value = params.grainMidtones,
                defaultValue = 0.65f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainMidtones * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_midtones",
                hostView = hostView,
                onValueChange = viewModel::updateGrainMidtones
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_grain_highlights),
                value = params.grainHighlights,
                defaultValue = 0.25f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.grainHighlights * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_grain_highlights",
                hostView = hostView,
                onValueChange = viewModel::updateGrainHighlights
            )
        }
    }
}

@Composable
internal fun VhsTapeEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    HorizontalGlassStrip {
        VhsDeckPreset.entries.forEach { deck ->
            val isSelected = abs(params.vhsChromaSmear - deck.chromaSmear) < 0.001f &&
                abs(params.vhsLineJitter - deck.lineJitter) < 0.001f &&
                abs(params.vhsLumaSharpen - deck.lumaSharpen) < 0.001f &&
                abs(params.vhsChromaNoise - deck.chromaNoise) < 0.001f &&
                abs(params.vhsFloorTint - deck.floorTint) < 0.001f &&
                abs(params.vhsTapeFloor - deck.tapeFloor) < 0.001f
            LiquidGlassSwatchChip(
                label = deck.label,
                swatchColor = Color(deck.swatchHex),
                isSelected = isSelected,
                testTag = "vhs_deck_${deck.name.lowercase(Locale.US)}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.applyVhsDeckPreset(deck)
                }
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        StudioParameterSlider(
            label = stringResource(R.string.param_vhs_chroma_smear),
            value = params.vhsChromaSmear,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.vhsChromaSmear * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_vhs_chroma_smear",
            hostView = hostView,
            onValueChange = viewModel::updateVhsChromaSmear
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_vhs_luma_sharpen),
            value = params.vhsLumaSharpen,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.vhsLumaSharpen * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_vhs_luma_sharpen",
            hostView = hostView,
            onValueChange = viewModel::updateVhsLumaSharpen
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_vhs_line_jitter),
            value = params.vhsLineJitter,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.vhsLineJitter * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_vhs_line_jitter",
            hostView = hostView,
            onValueChange = viewModel::updateVhsLineJitter
        )
        EffectDetails("vhs", params.vhsChromaNoise != 0f || params.vhsTapeFloor != 0f ||
            params.vhsFloorTint != 0f) {
            StudioParameterSlider(
                label = stringResource(R.string.param_vhs_chroma_noise),
                value = params.vhsChromaNoise,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.vhsChromaNoise * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_vhs_chroma_noise",
                hostView = hostView,
                onValueChange = viewModel::updateVhsChromaNoise
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_vhs_tape_floor),
                value = params.vhsTapeFloor,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.vhsTapeFloor * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_vhs_tape_floor",
                hostView = hostView,
                onValueChange = viewModel::updateVhsTapeFloor
            )
            val tintLabel = when {
                params.vhsFloorTint < -0.18f -> "Холодный"
                params.vhsFloorTint > 0.18f -> "Тёплый"
                else -> "Нейтральный"
            }
            StudioParameterSlider(
                label = stringResource(R.string.param_vhs_floor_tint),
                value = params.vhsFloorTint,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = tintLabel,
                accentColor = StudioAccent,
                testTag = "slider_vhs_floor_tint",
                hostView = hostView,
                onValueChange = viewModel::updateVhsFloorTint
            )
        }
    }

}

@Composable
internal fun VignetteEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        StudioParameterSlider(
            label = stringResource(R.string.param_vignette_exposure),
            value = params.vignette,
            defaultValue = 0.0f,
            valueRange = -1.00f..1.00f,
            formattedValue = String.format(Locale.US, "%+d%%", (params.vignette * 100).roundToInt()),
            accentColor = StudioAccent,
            testTag = "slider_fx_vignette",
            hostView = hostView,
            onValueChange = viewModel::updateVignette
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_vignette_size),
            value = params.vignetteSize,
            defaultValue = 0.55f,
            valueRange = 0.15f..1.00f,
            formattedValue = "${(params.vignetteSize * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_vignette_size",
            hostView = hostView,
            onValueChange = viewModel::updateVignetteSize
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_vignette_aspect),
            value = params.vignetteAspectRatio,
            defaultValue = 0.0f,
            valueRange = -1.00f..1.00f,
            formattedValue = String.format(Locale.US, "%+.2f", params.vignetteAspectRatio),
            accentColor = StudioAccent,
            testTag = "slider_vignette_aspect",
            hostView = hostView,
            onValueChange = viewModel::updateVignetteAspectRatio
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_vignette_feather),
            value = params.vignetteFeather,
            defaultValue = 0.60f,
            valueRange = 0.05f..1.00f,
            formattedValue = "${(params.vignetteFeather * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_vignette_feather",
            hostView = hostView,
            onValueChange = viewModel::updateVignetteFeather
        )
    }
}
