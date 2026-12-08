package com.example.ui

import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.CrtMonitorStyle
import com.example.DreamcoreAuraStyle
import com.example.EdgeCoronaStyle
import com.example.FisheyeLensType
import com.example.FortnoxParams
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.LensOpticsGroup
import com.example.R
import com.example.RetroPixelPalette
import com.example.VintageOpticMode
import com.example.Y2kLcdStyle
import com.example.ZineColorMode
import com.example.ui.theme.StudioAccent
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ColumnScope.VintageOpticsEffectInspector(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val params = uiState.params
    val selectedGroup = uiState.selectedLensOpticsGroup
    val groupModes = VintageOpticMode.modesForLensGroup(selectedGroup)
    val selectedOptic = if (uiState.selectedVintageOpticMode in groupModes) {
        uiState.selectedVintageOpticMode
    } else {
        groupModes.firstOrNull() ?: VintageOpticMode.FISHEYE
    }
    LiquidGlassSegmentedRow(
        tabs = LensOpticsGroup.entries.map { it.label },
        selectedIndex = LensOpticsGroup.entries.indexOf(selectedGroup).coerceAtLeast(0),
        tagPrefix = "lens_optics_group",
        hostView = hostView,
        modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        activeDots = LensOpticsGroup.entries.map { group ->
            VintageOpticMode.modesForLensGroup(group).any { params.isVintageOpticActive(it) }
        },
        onSelect = { idx ->
            LensOpticsGroup.entries.getOrNull(idx)?.let { viewModel.selectLensOpticsGroup(it) }
        }
    )
    VintageOpticModeStrip(
        modes = groupModes,
        selectedMode = selectedOptic,
        isActive = { params.isVintageOpticActive(it) },
        hostView = hostView,
        scrollResetKey = selectedGroup,
        onSelect = viewModel::selectVintageOpticMode
    )
    val opticScroll = rememberScrollState()
    LaunchedEffect(selectedOptic) {
        if (opticScroll.value != 0) opticScroll.scrollTo(0)
    }
    DirectionalGlassSubpanelTransition(
        targetKey = selectedOptic,
        ordinalOf = { it.ordinal },
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
    ) { optic ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(opticScroll)
                .padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            VintageOpticModeSlider(
                mode = optic,
                params = params,
                viewModel = viewModel,
                hostView = hostView
            )
        }
    }
}

@Composable
internal fun ColumnScope.LabPrintEffectInspector(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val params = uiState.params
    val unifiedModes = VintageOpticMode.unifiedPrintModes
    val selectedPrint = if (uiState.selectedLabPrintMode in unifiedModes) {
        uiState.selectedLabPrintMode
    } else {
        unifiedModes.firstOrNull() ?: VintageOpticMode.OFFSET_SCREEN
    }
    VintageOpticModeStrip(
        modes = unifiedModes,
        selectedMode = selectedPrint,
        isActive = { params.isVintageOpticActive(it) },
        hostView = hostView,
        stripTestTag = "analog_print_style_strip",
        onSelect = viewModel::selectVintageOpticMode
    )
    val printScroll = rememberScrollState()
    LaunchedEffect(selectedPrint) {
        if (printScroll.value != 0) printScroll.scrollTo(0)
    }
    DirectionalGlassSubpanelTransition(
        targetKey = selectedPrint,
        ordinalOf = { it.ordinal },
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
    ) { printMode ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(printScroll)
                .padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            VintageOpticModeSlider(
                mode = printMode,
                params = params,
                viewModel = viewModel,
                hostView = hostView
            )
        }
    }
}

@Composable
private fun VintageOpticModeStrip(
    modes: List<VintageOpticMode>,
    selectedMode: VintageOpticMode,
    isActive: (VintageOpticMode) -> Boolean,
    hostView: View,
    stripTestTag: String? = null,
    scrollResetKey: Any? = null,
    onSelect: (VintageOpticMode) -> Unit
) {
    HorizontalGlassStrip(
        stripTestTag = stripTestTag,
        scrollResetKey = scrollResetKey
    ) {
        modes.forEach { mode ->
            LiquidGlassChip(
                label = mode.label,
                isSelected = selectedMode == mode,
                isActive = isActive(mode),
                testTag = "vintage_optic_${mode.name.lowercase(Locale.US)}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    onSelect(mode)
                }
            )
        }
    }
}

@Composable
private fun VintageOpticModeSlider(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    when (mode) {
        VintageOpticMode.FISHEYE,
        VintageOpticMode.ANAMORPHIC,
        VintageOpticMode.CHROMATIC,
        VintageOpticMode.SPECTRAL_FRINGE,
        VintageOpticMode.VASELINE_GLOW,
        VintageOpticMode.SHUTTER_TRAIL -> LensCoreOpticSliders(mode, params, viewModel, hostView)

        VintageOpticMode.SILK_NET,
        VintageOpticMode.CCD_FLASH,
        VintageOpticMode.ICM_SHUTTER,
        VintageOpticMode.RADIAL_ZOOM,
        VintageOpticMode.HELIOS_SWIRL -> LensCreativeOpticSliders(mode, params, viewModel, hostView)

        VintageOpticMode.PRISM_EDGE,
        VintageOpticMode.FRACTAL_ECHO,
        VintageOpticMode.SPLIT_PRISM,
        VintageOpticMode.HALO_PRISM,
        VintageOpticMode.SPECTRAL_PRISM,
        VintageOpticMode.DREAMCORE_PRISM -> PrismOpticModeSliders(mode, params, viewModel, hostView)

        VintageOpticMode.OFFSET_SCREEN,
        VintageOpticMode.ZINE_COPY,
        VintageOpticMode.TELECINE_PRINT,
        VintageOpticMode.EDGE_CORONA -> LabPrintPrimarySliders(mode, params, viewModel, hostView)

        VintageOpticMode.RETRO_PIXEL,
        VintageOpticMode.CRT_MONITOR,
        VintageOpticMode.Y2K_LCD -> LabPrintProcessSliders(mode, params, viewModel, hostView)

        else -> Unit
    }
}

@Composable
private fun LensCoreOpticSliders(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val padModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)

    when (mode) {
        VintageOpticMode.FISHEYE -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "fisheye_lens_strip") {
                FisheyeLensType.entries.forEach { lens ->
                    LiquidGlassChip(
                        label = lens.label,
                        isSelected = params.hasFisheyeActive && params.fisheyeLensType == lens,
                        testTag = "fisheye_lens_${lens.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectFisheyeLensType(lens)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_fisheye_strength),
                    value = params.fisheyeStrength,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.fisheyeStrength * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_fisheye_strength",
                    hostView = hostView,
                    onValueChange = viewModel::updateFisheyeStrength
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_fisheye_zoom),
                    value = params.fisheyeZoom,
                    defaultValue = 1.00f,
                    valueRange = 0.70f..1.40f,
                    formattedValue = String.format(Locale.US, "%.2f×", params.fisheyeZoom),
                    accentColor = StudioAccent,
                    testTag = "slider_fx_fisheye_zoom",
                    hostView = hostView,
                    onValueChange = viewModel::updateFisheyeZoom
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_fisheye_chroma),
                    value = params.fisheyeChroma,
                    defaultValue = 0.35f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.fisheyeChroma * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_fisheye_chroma",
                    hostView = hostView,
                    onValueChange = viewModel::updateFisheyeChroma
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_fisheye_vignette),
                    value = params.fisheyeVignette,
                    defaultValue = 0.40f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.fisheyeVignette * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_fisheye_vignette",
                    hostView = hostView,
                    onValueChange = viewModel::updateFisheyeVignette
                )
            }
        }
        VintageOpticMode.ANAMORPHIC -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_anamorphic),
                value = params.anamorphicStreak,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.anamorphicStreak * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_anamorphic",
                hostView = hostView,
                onValueChange = viewModel::updateAnamorphicStreak
            )
        }
        VintageOpticMode.CHROMATIC -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_chromatic),
                value = params.chromaticAberration,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.chromaticAberration * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_chromatic",
                hostView = hostView,
                onValueChange = viewModel::updateChromaticAberration
            )
        }
        VintageOpticMode.SPECTRAL_FRINGE -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_fringe_intensity),
                value = params.spectralFringeIntensity,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.spectralFringeIntensity * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_spectral_fringe_intensity",
                hostView = hostView,
                onValueChange = viewModel::updateSpectralFringeIntensity
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_fringe_angle),
                value = params.spectralFringeAngle,
                defaultValue = 35.0f,
                valueRange = 0.0f..360.0f,
                formattedValue = "${params.spectralFringeAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_spectral_fringe_angle",
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = viewModel::updateSpectralFringeAngle
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_fringe_spread),
                value = params.spectralFringeSpread,
                defaultValue = 0.45f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.spectralFringeSpread * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_spectral_fringe_spread",
                hostView = hostView,
                onValueChange = viewModel::updateSpectralFringeSpread
            )
        }
        VintageOpticMode.VASELINE_GLOW -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_vaseline_softness),
                value = params.softFocusDiffusion,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.softFocusDiffusion * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_vaseline_softness",
                hostView = hostView,
                onValueChange = viewModel::updateVaselineSoftness
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_vaseline_veil),
                value = params.vaselineVeil,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.vaselineVeil * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_vaseline_veil",
                hostView = hostView,
                onValueChange = viewModel::updateVaselineVeil
            )
        }
        VintageOpticMode.SHUTTER_TRAIL -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_shutter_trail),
                value = params.shutterTrail,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.shutterTrail * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_shutter_trail",
                hostView = hostView,
                onValueChange = viewModel::updateShutterTrail
            )
        }
        else -> Unit
    }
}

@Composable
private fun LensCreativeOpticSliders(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val padModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)

    when (mode) {
        VintageOpticMode.SILK_NET -> {
            val warmthLabel = when {
                params.silkNetWarmth < -0.18f -> "Лунный"
                params.silkNetWarmth > 0.18f -> "Тёплый"
                else -> "Нейтральный"
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_silk_net_intensity),
                    value = params.silkNetIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.silkNetIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_silk_net_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateSilkNetIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_silk_net_grid),
                    value = params.silkNetGrid,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.silkNetGrid * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_silk_net_grid",
                    hostView = hostView,
                    onValueChange = viewModel::updateSilkNetGrid
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_silk_net_warmth),
                    value = params.silkNetWarmth,
                    defaultValue = 0.0f,
                    valueRange = -1.00f..1.00f,
                    formattedValue = warmthLabel,
                    accentColor = StudioAccent,
                    testTag = "slider_fx_silk_net_warmth",
                    hostView = hostView,
                    onValueChange = viewModel::updateSilkNetWarmth
                )
            }
        }
        VintageOpticMode.CCD_FLASH -> {
            val toneLabel = when {
                params.ccdFlashTone < -0.18f -> "Ксенон"
                params.ccdFlashTone > 0.18f -> "Тёплая"
                else -> "Нейтральный"
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_ccd_flash_intensity),
                    value = params.ccdFlashIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.ccdFlashIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_ccd_flash_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateCcdFlashIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_ccd_vertical_smear),
                    value = params.ccdVerticalSmear,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.ccdVerticalSmear * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_ccd_vertical_smear",
                    hostView = hostView,
                    onValueChange = viewModel::updateCcdVerticalSmear
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_ccd_flash_tone),
                    value = params.ccdFlashTone,
                    defaultValue = 0.0f,
                    valueRange = -1.00f..1.00f,
                    formattedValue = toneLabel,
                    accentColor = StudioAccent,
                    testTag = "slider_fx_ccd_flash_tone",
                    hostView = hostView,
                    onValueChange = viewModel::updateCcdFlashTone
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_flash_falloff),
                    value = params.flashFalloff,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.flashFalloff * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_flash_falloff",
                    hostView = hostView,
                    onValueChange = viewModel::updateFlashFalloff
                )
            }
        }
        VintageOpticMode.ICM_SHUTTER -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_icm_shutter),
                value = params.icmShutterBlur,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.icmShutterBlur * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_icm_shutter",
                hostView = hostView,
                onValueChange = viewModel::updateIcmShutterBlur
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_icm_angle),
                value = params.icmShutterAngle,
                defaultValue = 22.0f,
                valueRange = 0.0f..180.0f,
                formattedValue = "${params.icmShutterAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_fx_icm_angle",
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = viewModel::updateIcmShutterAngle
            )
        }
        VintageOpticMode.RADIAL_ZOOM -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_lomo_astigmatism),
                value = params.lomoAstigmatism,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.lomoAstigmatism * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_lomo_astigmatism",
                hostView = hostView,
                onValueChange = viewModel::updateLomoAstigmatism
            )
        }
        VintageOpticMode.HELIOS_SWIRL -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_helios),
                value = params.heliosSwirl,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.heliosSwirl * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_helios",
                hostView = hostView,
                onValueChange = viewModel::updateHeliosSwirl
            )
        }
        else -> Unit
    }
}

@Composable
private fun PrismOpticModeSliders(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val padModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)

    when (mode) {
        VintageOpticMode.PRISM_EDGE -> {
            val deg = params.prismEdgeAngle.roundToInt()
            val sideHint = when {
                deg <= 35 || deg >= 325 -> "Справа"
                deg in 55..125 -> "Снизу"
                deg in 145..215 -> "Слева"
                deg in 235..305 -> "Сверху"
                else -> "Угол"
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_fx_prism_edge),
                    value = params.prismEdgeSmear,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.prismEdgeSmear * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_prism_edge",
                    hostView = hostView,
                    onValueChange = viewModel::updatePrismEdgeSmear
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_fx_prism_edge_angle),
                    value = params.prismEdgeAngle,
                    defaultValue = 0.0f,
                    valueRange = 0.0f..360.0f,
                    formattedValue = "$deg° • $sideHint",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_prism_edge_angle",
                    hostView = hostView,
                    hapticStep = 45.0f,
                    onValueChange = viewModel::updatePrismEdgeAngle
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_fx_prism_edge_width),
                    value = params.prismEdgeWidth,
                    defaultValue = 0.42f,
                    valueRange = 0.15f..0.75f,
                    formattedValue = "${(params.prismEdgeWidth * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_prism_edge_width",
                    hostView = hostView,
                    onValueChange = viewModel::updatePrismEdgeWidth
                )
            }
        }
        VintageOpticMode.FRACTAL_ECHO -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_fractal_echo),
                value = params.fractalEcho,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.fractalEcho * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_fractal_echo",
                hostView = hostView,
                onValueChange = viewModel::updateFractalEcho
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_fractal_echo_spread),
                value = params.fractalEchoSpread,
                defaultValue = 0.50f,
                valueRange = 0.15f..1.00f,
                formattedValue = "${(params.fractalEchoSpread * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_fractal_echo_spread",
                hostView = hostView,
                onValueChange = viewModel::updateFractalEchoSpread
            )
        }
        VintageOpticMode.SPLIT_PRISM -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_split_prism),
                value = params.splitPrism,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.splitPrism * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_split_prism",
                hostView = hostView,
                onValueChange = viewModel::updateSplitPrism
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_split_prism_angle),
                value = params.splitPrismAngle,
                defaultValue = 22.0f,
                valueRange = 0.0f..360.0f,
                formattedValue = "${params.splitPrismAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_fx_split_prism_angle",
                hostView = hostView,
                hapticStep = 45.0f,
                onValueChange = viewModel::updateSplitPrismAngle
            )
        }
        VintageOpticMode.HALO_PRISM -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_halo_prism),
                value = params.haloPrism,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.haloPrism * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_halo_prism",
                hostView = hostView,
                onValueChange = viewModel::updateHaloPrism
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_halo_prism_center),
                value = params.haloPrismCenter,
                defaultValue = 0.46f,
                valueRange = 0.20f..0.85f,
                formattedValue = "${(params.haloPrismCenter * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_halo_prism_center",
                hostView = hostView,
                onValueChange = viewModel::updateHaloPrismCenter
            )
        }
        VintageOpticMode.SPECTRAL_PRISM -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_spectral_prism),
                value = params.spectralPrism,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.spectralPrism * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_spectral_prism",
                hostView = hostView,
                onValueChange = viewModel::updateSpectralPrism
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_spectral_prism_angle),
                value = params.spectralPrismAngle,
                defaultValue = 35.0f,
                valueRange = 0.0f..360.0f,
                formattedValue = "${params.spectralPrismAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_fx_spectral_prism_angle",
                hostView = hostView,
                hapticStep = 45.0f,
                onValueChange = viewModel::updateSpectralPrismAngle
            )
        }
        VintageOpticMode.DREAMCORE_PRISM -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "dreamcore_aura_style_strip") {
                val activeStyle = DreamcoreAuraStyle.fromCode(params.dreamcoreAuraStyle)
                DreamcoreAuraStyle.entries.forEach { style ->
                    val styleBrush = remember(style) {
                        Brush.linearGradient(
                            listOfNotNull(
                                Color(style.swatchHex),
                                Color(style.swatchHexB),
                                style.swatchHexC?.let { Color(it) }
                            )
                        )
                    }
                    LiquidGlassSwatchChip(
                        label = style.label,
                        swatchColor = Color(style.swatchHex),
                        swatchBrush = styleBrush,
                        isSelected = params.dreamcoreAuraIntensity > 0.01f && activeStyle == style,
                        testTag = "dreamcore_aura_style_${style.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectDreamcoreAuraStyle(style)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_dreamcore_prism),
                    value = params.dreamcorePrismIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.dreamcorePrismIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_dreamcore_prism",
                    hostView = hostView,
                    onValueChange = viewModel::updateDreamcorePrismIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_dreamcore_prism_angle),
                    value = params.dreamcorePrismAngle,
                    defaultValue = 0.0f,
                    valueRange = 0.0f..360.0f,
                    formattedValue = "${params.dreamcorePrismAngle.roundToInt()}°",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_dreamcore_prism_angle",
                    hostView = hostView,
                    hapticStep = 45.0f,
                    onValueChange = viewModel::updateDreamcorePrismAngle
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_dreamcore_aura),
                    value = params.dreamcoreAuraIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.dreamcoreAuraIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_dreamcore_aura",
                    hostView = hostView,
                    onValueChange = viewModel::updateDreamcoreAuraIntensity
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun LabPrintPrimarySliders(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val padModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)

    when (mode) {
        VintageOpticMode.OFFSET_SCREEN -> Column(
            modifier = padModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_print_intensity),
                value = params.offsetPrintScreen,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.offsetPrintScreen * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_analog_print_intensity",
                hostView = hostView,
                onValueChange = viewModel::updateAnalogPrintIntensity
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_print_scale_halftone),
                value = params.printScale,
                defaultValue = 0.50f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.printScale * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_analog_print_scale",
                hostView = hostView,
                onValueChange = viewModel::updatePrintScale
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_print_shift_halftone),
                value = params.printShiftContrast,
                defaultValue = 0.50f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.printShiftContrast * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_analog_print_shift",
                hostView = hostView,
                onValueChange = viewModel::updatePrintShiftContrast
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_riso_misregistration),
                value = params.risoMisregistration,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.risoMisregistration * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_riso_misregistration",
                hostView = hostView,
                onValueChange = viewModel::updateRisoMisregistration
            )
        }
        VintageOpticMode.ZINE_COPY -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "zine_color_mode_strip") {
                ZineColorMode.entries.forEach { zineMode ->
                    val zineBrush = remember(zineMode) {
                        Brush.linearGradient(
                            listOf(
                                Color(zineMode.swatchHex),
                                Color(zineMode.paperSwatchHex)
                            )
                        )
                    }
                    LiquidGlassSwatchChip(
                        label = zineMode.label,
                        swatchColor = Color(zineMode.swatchHex),
                        swatchBrush = zineBrush,
                        isSelected = params.zineCopyPrint > 0.01f && params.zineColorMode == zineMode,
                        testTag = "zine_color_mode_${zineMode.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectZineColorMode(zineMode)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_print_intensity),
                    value = params.zineCopyPrint,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.zineCopyPrint * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_analog_print_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateAnalogPrintIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_print_scale_zine),
                    value = params.printScale,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.printScale * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_analog_print_scale",
                    hostView = hostView,
                    onValueChange = viewModel::updatePrintScale
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_print_shift_zine),
                    value = params.printShiftContrast,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.printShiftContrast * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_analog_print_shift",
                    hostView = hostView,
                    onValueChange = viewModel::updatePrintShiftContrast
                )
            }
        }
        VintageOpticMode.TELECINE_PRINT -> Box(modifier = padModifier) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_telecine),
                value = params.telecineTexture,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.telecineTexture * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_telecine",
                hostView = hostView,
                onValueChange = viewModel::updateTelecineTexture
            )
        }
        VintageOpticMode.EDGE_CORONA -> {
            val activeCoronaStyle = EdgeCoronaStyle.fromCode(params.edgeGlowStyle)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HorizontalGlassStrip {
                    EdgeCoronaStyle.entries.forEach { style ->
                        val isStyleSelected = params.edgeGlowIntensity > 0.01f && activeCoronaStyle == style &&
                            (params.edgeGlowStyle != 0 || style == EdgeCoronaStyle.PHOSPHOR)
                        val coronaBrush = remember(style) {
                            Brush.linearGradient(
                                listOf(
                                    Color(style.swatchHex),
                                    Color(style.swatchHexB)
                                )
                            )
                        }
                        LiquidGlassSwatchChip(
                            label = style.label,
                            swatchColor = Color(style.swatchHex),
                            swatchBrush = coronaBrush,
                            isSelected = isStyleSelected,
                            testTag = "edge_corona_style_${style.name.lowercase(Locale.US)}",
                            onClick = {
                                FortnoxHaptics.apertureDetent(hostView)
                                viewModel.selectEdgeCoronaStyle(style)
                            }
                        )
                    }
                }
                Box(modifier = padModifier) {
                    StudioParameterSlider(
                        label = stringResource(R.string.param_fx_edge_corona),
                        value = params.edgeGlowIntensity,
                        defaultValue = 0.0f,
                        valueRange = 0.00f..1.00f,
                        formattedValue = "${(params.edgeGlowIntensity * 100).roundToInt()}%",
                        accentColor = StudioAccent,
                        testTag = "slider_fx_edge_corona",
                        hostView = hostView,
                        onValueChange = viewModel::updateEdgeGlowIntensity
                    )
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun LabPrintProcessSliders(
    mode: VintageOpticMode,
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val padModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)

    when (mode) {
        VintageOpticMode.RETRO_PIXEL -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "retro_pixel_palette_strip") {
                val activePalette = RetroPixelPalette.fromCode(params.retroPixelPalette)
                RetroPixelPalette.entries.forEach { pal ->
                    val palBrush = remember(pal) {
                        Brush.linearGradient(
                            listOf(
                                Color(pal.swatchHexA),
                                Color(pal.swatchHexB)
                            )
                        )
                    }
                    LiquidGlassSwatchChip(
                        label = pal.label,
                        swatchColor = Color(pal.swatchHex),
                        swatchBrush = palBrush,
                        isSelected = params.retroPixelIntensity > 0.01f && activePalette == pal,
                        testTag = "retro_pixel_palette_${pal.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectRetroPixelPalette(pal)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_retro_pixel_intensity),
                    value = params.retroPixelIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.retroPixelIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_retro_pixel_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateRetroPixelIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_retro_pixel_scale),
                    value = params.retroPixelScale,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.retroPixelScale * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_retro_pixel_scale",
                    hostView = hostView,
                    onValueChange = viewModel::updateRetroPixelScale
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_retro_pixel_dither),
                    value = params.retroPixelDither,
                    defaultValue = 0.55f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.retroPixelDither * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_retro_pixel_dither",
                    hostView = hostView,
                    onValueChange = viewModel::updateRetroPixelDither
                )
            }
        }
        VintageOpticMode.CRT_MONITOR -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "crt_monitor_style_strip") {
                val activeStyle = CrtMonitorStyle.fromCode(params.crtStyle)
                CrtMonitorStyle.entries.forEach { style ->
                    val styleBrush = remember(style) {
                        Brush.linearGradient(
                            listOf(
                                Color(style.swatchHexA),
                                Color(style.swatchHexB)
                            )
                        )
                    }
                    LiquidGlassSwatchChip(
                        label = style.label,
                        swatchColor = Color(style.swatchHex),
                        swatchBrush = styleBrush,
                        isSelected = params.crtIntensity > 0.01f && activeStyle == style,
                        testTag = "crt_monitor_style_${style.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectCrtMonitorStyle(style)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_crt_intensity),
                    value = params.crtIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.crtIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_crt_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateCrtIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_crt_pitch),
                    value = params.crtPitch,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.crtPitch * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_crt_pitch",
                    hostView = hostView,
                    onValueChange = viewModel::updateCrtPitch
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_crt_glow),
                    value = params.crtGlow,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.crtGlow * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_crt_glow",
                    hostView = hostView,
                    onValueChange = viewModel::updateCrtGlow
                )
            }
        }
        VintageOpticMode.Y2K_LCD -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalGlassStrip(stripTestTag = "y2k_lcd_style_strip") {
                val activeStyle = Y2kLcdStyle.fromCode(params.y2kLcdStyle)
                Y2kLcdStyle.entries.forEach { style ->
                    val styleBrush = remember(style) {
                        Brush.linearGradient(
                            listOf(
                                Color(style.swatchHexA),
                                Color(style.swatchHexB)
                            )
                        )
                    }
                    LiquidGlassSwatchChip(
                        label = style.label,
                        swatchColor = Color(style.swatchHex),
                        swatchBrush = styleBrush,
                        isSelected = params.y2kLcdIntensity > 0.01f && activeStyle == style,
                        testTag = "y2k_lcd_style_${style.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectY2kLcdStyle(style)
                        }
                    )
                }
            }
            Column(
                modifier = padModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_y2k_lcd_intensity),
                    value = params.y2kLcdIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.y2kLcdIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_y2k_lcd_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateY2kLcdIntensity
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_y2k_lcd_scale),
                    value = params.y2kLcdScale,
                    defaultValue = 0.50f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.y2kLcdScale * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_y2k_lcd_scale",
                    hostView = hostView,
                    onValueChange = viewModel::updateY2kLcdScale
                )
                StudioParameterSlider(
                    label = stringResource(R.string.param_y2k_lcd_glare),
                    value = params.y2kLcdGlare,
                    defaultValue = 0.45f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.y2kLcdGlare * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_y2k_lcd_glare",
                    hostView = hostView,
                    onValueChange = viewModel::updateY2kLcdGlare
                )
            }
        }
        else -> Unit
    }
}
