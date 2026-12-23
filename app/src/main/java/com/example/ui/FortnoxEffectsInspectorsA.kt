package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.AuraHaloPalette
import com.example.BloomGlowMode
import com.example.DualGelPalette
import com.example.FortnoxParams
import com.example.FortnoxViewModel
import com.example.FrostedGlassPattern
import com.example.HalationColorMode
import com.example.HologramPalette
import com.example.LiquidChromeStyle
import com.example.OrtonSpillTone
import com.example.R
import com.example.RainyGlassTone
import com.example.StarDiffShape
import com.example.StarDiffTone
import com.example.StarburstColorMode
import com.example.ui.theme.StudioAccent
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun GlassEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View,
    activePresetId: String? = null
) {
    val frostedActive = params.frostedGlass > 0.002f
    val rainyActive = params.rainyGlassIntensity > 0.002f
    val liquidActive = params.liquidChromeIntensity > 0.002f
    var glassSubTab by rememberSaveable {
        mutableIntStateOf(
            when {
                frostedActive -> 0
                rainyActive -> 1
                liquidActive -> 2
                else -> 0
            }
        )
    }
    var prevPresetId by remember { mutableStateOf(activePresetId) }
    var prevFrostedActive by remember { mutableStateOf(frostedActive) }
    var prevRainyActive by remember { mutableStateOf(rainyActive) }
    var prevLiquidActive by remember { mutableStateOf(liquidActive) }
    LaunchedEffect(activePresetId, frostedActive, rainyActive, liquidActive) {
        val presetChanged = activePresetId != prevPresetId
        val frostedActivated = frostedActive && !prevFrostedActive
        val rainyActivated = rainyActive && !prevRainyActive
        val liquidActivated = liquidActive && !prevLiquidActive
        prevPresetId = activePresetId
        prevFrostedActive = frostedActive
        prevRainyActive = rainyActive
        prevLiquidActive = liquidActive

        val currentTabActive = when (glassSubTab) {
            0 -> frostedActive
            1 -> rainyActive
            else -> liquidActive
        }
        if (!currentTabActive) {
            when {
                presetChanged -> when {
                    frostedActive -> glassSubTab = 0
                    rainyActive -> glassSubTab = 1
                    liquidActive -> glassSubTab = 2
                }
                frostedActivated -> glassSubTab = 0
                rainyActivated -> glassSubTab = 1
                liquidActivated -> glassSubTab = 2
            }
        }
    }
    EffectVariantOptions(
        tabs = listOf("Матовое", "Мокрое", "Жидкое"),
        selectedIndex = glassSubTab,
        tagPrefix = "glass_mode",
        hostView = hostView,
        activeDots = listOf(frostedActive, rainyActive, liquidActive),
        onSelect = { glassSubTab = it }
    )

    key(glassSubTab) {
        val tab = glassSubTab
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            when (tab) {
                0 -> {
                    val activePattern = FrostedGlassPattern.fromShaderCode(params.frostedGlassPattern)
                    HorizontalGlassStrip(stripTestTag = "frosted_glass_pattern_strip") {
                        FrostedGlassPattern.entries.forEach { pattern ->
                            LiquidGlassChip(
                                label = pattern.label,
                                isSelected = frostedActive && activePattern == pattern,
                                testTag = "frosted_glass_pattern_${pattern.tagSuffix}",
                                onClick = {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    viewModel.selectFrostedGlassPattern(pattern)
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
                            label = stringResource(R.string.param_fx_frosted_glass),
                            value = params.frostedGlass,
                            defaultValue = 0.0f,
                            valueRange = 0.00f..1.00f,
                            formattedValue = "${(params.frostedGlass * 100).roundToInt()}%",
                            accentColor = StudioAccent,
                            testTag = "slider_fx_frosted_glass",
                            hostView = hostView,
                            onValueChange = viewModel::updateFrostedGlass
                        )
                        AnimatedVisibility(
                            visible = params.frostedGlassPattern != 0,
                            enter = fadeIn(tween(150)) + expandVertically(animationSpec = FortnoxMotion.sizeSpring()),
                            exit = fadeOut(tween(100)) + shrinkVertically(animationSpec = FortnoxMotion.sizeSpring())
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)) {
                                val effScalePct = ((0.50f + params.frostedGlassScale).coerceIn(0.05f, 1.05f) * 100).roundToInt()
                                StudioParameterSlider(
                                    label = stringResource(R.string.param_frosted_glass_scale),
                                    value = params.frostedGlassScale,
                                    defaultValue = 0.0f,
                                    valueRange = -0.45f..0.55f,
                                    formattedValue = "$effScalePct%",
                                    accentColor = StudioAccent,
                                    testTag = "slider_frosted_glass_scale",
                                    hostView = hostView,
                                    onValueChange = viewModel::updateFrostedGlassScale
                                )
                                StudioParameterSlider(
                                    label = stringResource(R.string.param_frosted_glass_angle),
                                    value = params.frostedGlassAngle,
                                    defaultValue = 0.0f,
                                    valueRange = 0.0f..180.0f,
                                    formattedValue = "${params.frostedGlassAngle.roundToInt()}°",
                                    accentColor = StudioAccent,
                                    testTag = "slider_frosted_glass_angle",
                                    hostView = hostView,
                                    hapticStep = 15.0f,
                                    onValueChange = viewModel::updateFrostedGlassAngle
                                )
                            }
                        }
                    }
                }
                1 -> RainyGlassSubInspector(params = params, viewModel = viewModel, hostView = hostView)
                else -> LiquidChromeSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            }
        }
    }
}

@Composable
private fun RainyGlassSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val activeTone = RainyGlassTone.fromShaderCode(params.rainyGlassTone)
    HorizontalGlassStrip(stripTestTag = "rainy_glass_tone_strip") {
        RainyGlassTone.entries.forEach { tone ->
            LiquidGlassSwatchChip(
                label = tone.label,
                swatchColor = Color(tone.swatchHex),
                isSelected = params.rainyGlassIntensity > 0.002f && activeTone == tone,
                testTag = "rainy_glass_tone_${tone.tagSuffix}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectRainyGlassTone(tone)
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
            label = stringResource(R.string.param_rainy_glass_intensity),
            value = params.rainyGlassIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.rainyGlassIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_rainy_glass_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateRainyGlassIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_rainy_glass_center),
            value = params.rainyGlassCenter,
            defaultValue = 0.48f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.rainyGlassCenter * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_rainy_glass_center",
            hostView = hostView,
            onValueChange = viewModel::updateRainyGlassCenter
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_rainy_glass_glow),
            value = params.rainyGlassGlow,
            defaultValue = 0.55f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.rainyGlassGlow * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_rainy_glass_glow",
            hostView = hostView,
            onValueChange = viewModel::updateRainyGlassGlow
        )
    }
}

@Composable
private fun LiquidChromeSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val activeStyle = LiquidChromeStyle.fromShaderCode(params.liquidChromeStyle)
    HorizontalGlassStrip(stripTestTag = "liquid_chrome_style_strip") {
        LiquidChromeStyle.entries.forEach { style ->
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
                swatchColor = Color(style.swatchHexA),
                swatchBrush = styleBrush,
                isSelected = params.liquidChromeIntensity > 0.002f && activeStyle == style,
                testTag = "liquid_chrome_style_${style.tagSuffix}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.selectLiquidChromeStyle(style)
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
            label = stringResource(R.string.param_liquid_chrome_intensity),
            value = params.liquidChromeIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.liquidChromeIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_liquid_chrome_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateLiquidChromeIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_liquid_chrome_scale),
            value = params.liquidChromeScale,
            defaultValue = 0.50f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.liquidChromeScale * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_liquid_chrome_scale",
            hostView = hostView,
            onValueChange = viewModel::updateLiquidChromeScale
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_liquid_chrome_metal),
            value = params.liquidChromeMetal,
            defaultValue = 0.45f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.liquidChromeMetal * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_liquid_chrome_metal",
            hostView = hostView,
            onValueChange = viewModel::updateLiquidChromeMetal
        )
    }
}

@Composable
internal fun HalationEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View,
    activePresetId: String? = null
) {
    val halationActive = params.halationIntensity > 0.002f
    val auraActive = params.auraHaloIntensity > 0.002f
    var halationSubTab by rememberSaveable {
        mutableIntStateOf(
            if (!halationActive && auraActive) 1 else 0
        )
    }
    var prevPresetId by remember { mutableStateOf(activePresetId) }
    var prevHalationActive by remember { mutableStateOf(halationActive) }
    var prevAuraActive by remember { mutableStateOf(auraActive) }
    LaunchedEffect(activePresetId, halationActive, auraActive) {
        val presetChanged = activePresetId != prevPresetId
        val halationActivated = halationActive && !prevHalationActive
        val auraActivated = auraActive && !prevAuraActive
        prevPresetId = activePresetId
        prevHalationActive = halationActive
        prevAuraActive = auraActive

        val currentTabActive = if (halationSubTab == 0) halationActive else auraActive
        if (!currentTabActive) {
            when {
                presetChanged -> when {
                    halationActive -> halationSubTab = 0
                    auraActive -> halationSubTab = 1
                }
                halationActivated -> halationSubTab = 0
                auraActivated -> halationSubTab = 1
            }
        }
    }
    EffectVariantOptions(
        tabs = listOf("Эмульсия", "Аура"),
        selectedIndex = halationSubTab,
        tagPrefix = "halation_fx",
        hostView = hostView,
        activeDots = listOf(halationActive, auraActive),
        onSelect = { halationSubTab = it }
    )
    key(halationSubTab) {
        val tab = halationSubTab
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            if (tab == 0) {
                HalationEmulsionSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            } else {
                AuraHaloSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            }
        }
    }
}

@Composable
private fun HalationEmulsionSubInspector(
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
            label = stringResource(R.string.param_halation_intensity),
            value = params.halationIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.50f,
            formattedValue = "${(params.halationIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_halation_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateHalationIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_halation_radius),
            value = params.halationRadius,
            defaultValue = 5.0f,
            valueRange = 0.50f..10.0f,
            formattedValue = String.format(Locale.US, "%.1f", params.halationRadius),
            accentColor = StudioAccent,
            testTag = "slider_fx_halation_radius",
            hostView = hostView,
            onValueChange = viewModel::updateHalationRadius
        )
        val halationCoverage = ((0.85f - params.halationThreshold) / 0.60f).coerceIn(0f, 1f)
        val defaultHalationCoverage = ((0.85f - 0.56f) / 0.60f).coerceIn(0f, 1f)
        StudioParameterSlider(
            label = stringResource(R.string.param_halation_threshold),
            value = halationCoverage,
            defaultValue = defaultHalationCoverage,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(halationCoverage * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_halation_threshold",
            hostView = hostView,
            onValueChange = { cov ->
                val newThreshold = (0.85f - cov.coerceIn(0f, 1f) * 0.60f).coerceIn(0.25f, 0.85f)
                viewModel.updateHalationThreshold(newThreshold)
            }
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_halation_smoothness),
            value = params.halationSmoothness,
            defaultValue = 0.50f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.halationSmoothness * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_halation_smoothness",
            hostView = hostView,
            onValueChange = viewModel::updateHalationSmoothness
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.ChipHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val halationPaletteScroll = rememberScrollState()
        EdgeFadedStripContainer(
            modifier = Modifier
                .weight(1f)
                .height(FortnoxGlassMetrics.ChipHeight),
            scrollState = halationPaletteScroll
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(halationPaletteScroll)
                    .padding(start = FortnoxGlassMetrics.ContentHorizontalPadding, end = FortnoxGlassMetrics.ChipSpacing),
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HalationColorMode.entries.forEach { mode ->
                    LiquidGlassSwatchChip(
                        label = mode.label,
                        swatchColor = Color(mode.swatchHex),
                        isSelected = params.halationIntensity > 0.002f && params.halationColorMode == mode,
                        testTag = "halation_color_${mode.name.lowercase(Locale.US)}",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectHalationColorMode(mode)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(FortnoxGlassMetrics.ChipSpacing))

        LiquidGlassChip(
            label = "Карта",
            checked = params.diagnosticMode == 1,
            testTag = "toggle_diagnostic_map_button",
            modifier = Modifier.padding(end = FortnoxGlassMetrics.ContentHorizontalPadding),
            onClick = {
                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                viewModel.toggleDiagnosticMap(1)
            }
        )
    }
}

@Composable
private fun AuraHaloSubInspector(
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
            label = stringResource(R.string.param_aura_halo_intensity),
            value = params.auraHaloIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.auraHaloIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_aura_halo_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateAuraHaloIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_aura_halo_radius),
            value = params.auraHaloRadius,
            defaultValue = 0.50f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.auraHaloRadius * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_aura_halo_radius",
            hostView = hostView,
            onValueChange = viewModel::updateAuraHaloRadius
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_aura_halo_softness),
            value = params.auraHaloSoftness,
            defaultValue = 0.55f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.auraHaloSoftness * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_aura_halo_softness",
            hostView = hostView,
            onValueChange = viewModel::updateAuraHaloSoftness
        )
    }

    HorizontalGlassStrip {
        AuraHaloPalette.entries.forEach { palette ->
            val auraBrush = remember(palette) {
                Brush.linearGradient(
                    listOf(
                        Color(palette.swatchHexA),
                        Color(palette.swatchHexB)
                    )
                )
            }
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = Color(palette.swatchHexB),
                swatchBrush = auraBrush,
                isSelected = params.auraHaloIntensity > 0.002f && params.auraHaloPalette == palette.shaderCode,
                testTag = "aura_halo_palette_${palette.tagSuffix}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectAuraHaloPalette(palette)
                }
            )
        }
    }
}

@Composable
internal fun BloomEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View,
    activePresetId: String? = null
) {
    val baseActive = params.bloomIntensity > 0.002f
    val mistActive = params.dreamMist > 0.002f || params.ortonSpillIntensity > 0.002f
    val gelActive = params.gelFloodIntensity > 0.002f
    var bloomSubTab by rememberSaveable {
        mutableIntStateOf(
            when {
                baseActive -> 0
                mistActive -> 1
                gelActive -> 2
                else -> 0
            }
        )
    }
    var prevPresetId by remember { mutableStateOf(activePresetId) }
    var prevBaseActive by remember { mutableStateOf(baseActive) }
    var prevMistActive by remember { mutableStateOf(mistActive) }
    var prevGelActive by remember { mutableStateOf(gelActive) }
    LaunchedEffect(activePresetId, baseActive, mistActive, gelActive) {
        val presetChanged = activePresetId != prevPresetId
        val baseActivated = baseActive && !prevBaseActive
        val mistActivated = mistActive && !prevMistActive
        val gelActivated = gelActive && !prevGelActive
        prevPresetId = activePresetId
        prevBaseActive = baseActive
        prevMistActive = mistActive
        prevGelActive = gelActive

        val currentTabActive = when (bloomSubTab) {
            0 -> baseActive
            1 -> mistActive
            else -> gelActive
        }
        if (!currentTabActive) {
            when {
                presetChanged -> when {
                    baseActive -> bloomSubTab = 0
                    mistActive -> bloomSubTab = 1
                    gelActive -> bloomSubTab = 2
                }
                baseActivated -> bloomSubTab = 0
                mistActivated -> bloomSubTab = 1
                gelActivated -> bloomSubTab = 2
            }
        }
    }
    EffectVariantOptions(
        tabs = listOf("Основа", "Дымка", "Гель"),
        selectedIndex = bloomSubTab,
        tagPrefix = "bloom_fx",
        hostView = hostView,
        activeDots = listOf(baseActive, mistActive, gelActive),
        trailingAction = {
            LiquidGlassChip(
                label = "Карта",
                checked = params.diagnosticMode == 2,
                testTag = "toggle_diagnostic_map_button",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    viewModel.toggleDiagnosticMap(2)
                }
            )
        },
        onSelect = { bloomSubTab = it }
    )
    key(bloomSubTab) {
        val tab = bloomSubTab
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {


            when (tab) {
                0 -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
                ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_bloom_intensity),
                value = params.bloomIntensity,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.50f,
                formattedValue = "${(params.bloomIntensity * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_bloom_intensity",
                hostView = hostView,
                onValueChange = viewModel::updateBloomIntensity
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_bloom_radius),
                value = params.bloomRadius,
                defaultValue = 5.6f,
                valueRange = 0.50f..10.0f,
                formattedValue = String.format(Locale.US, "%.1f", params.bloomRadius),
                accentColor = StudioAccent,
                testTag = "slider_fx_bloom_radius",
                hostView = hostView,
                onValueChange = viewModel::updateBloomRadius
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_bloom_threshold),
                value = params.bloomThreshold,
                defaultValue = 0.54f,
                valueRange = 0.20f..0.92f,
                formattedValue = "${(params.bloomThreshold * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_bloom_threshold",
                hostView = hostView,
                onValueChange = viewModel::updateBloomThreshold
            )
            if (baseActive) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_bloom_save_lights),
                    value = params.bloomSaveLights,
                    defaultValue = 0.70f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.bloomSaveLights * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_bloom_save_lights",
                    hostView = hostView,
                    onValueChange = viewModel::updateBloomSaveLights
                )
            }
        }
        1 -> Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            val activeOrtonTone = OrtonSpillTone.fromTone(params.ortonSpillTone)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_bloom_mist),
                    value = params.dreamMist,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.dreamMist * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_bloom_mist",
                    hostView = hostView,
                    onValueChange = viewModel::updateDreamMist
                )
                if (params.dreamMist > .001f) {
                    StudioParameterSlider(
                        label = stringResource(R.string.param_mist_scatter),
                        value = params.mistScatter,
                        defaultValue = 0.0f,
                        valueRange = 0.00f..1.00f,
                        formattedValue = "${(params.mistScatter * 100).roundToInt()}%",
                        accentColor = StudioAccent,
                        testTag = "slider_mist_scatter",
                        hostView = hostView,
                        onValueChange = viewModel::updateMistScatter
                    )
                }
                StudioParameterSlider(
                    label = stringResource(R.string.param_orton_spill_intensity),
                    value = params.ortonSpillIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = "${(params.ortonSpillIntensity * 100).roundToInt()}%",
                    accentColor = StudioAccent,
                    testTag = "slider_fx_orton_spill_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateOrtonSpillIntensity
                )
            }
            if (params.ortonSpillIntensity > .002f) HorizontalGlassStrip(stripTestTag = "orton_spill_tone_strip") {
                OrtonSpillTone.entries.forEach { tone ->
                    LiquidGlassSwatchChip(
                        label = tone.label,
                        swatchColor = Color(tone.swatchHex),
                        isSelected = activeOrtonTone == tone && params.ortonSpillIntensity > 0.002f,
                        testTag = "orton_spill_tone_${tone.name.lowercase(Locale.US)}",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectOrtonSpillTone(tone)
                        }
                    )
                }
            }
        }
                else -> BloomGelSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            }
            if (tab == 0) {
                HorizontalGlassStrip {
                    // Keep legacy selections editable without duplicating the cool and warm families.
                    BloomGlowMode.entries.filter { mode ->
                        mode == params.bloomGlowMode ||
                            (mode != BloomGlowMode.CYBER_NEON && mode != BloomGlowMode.PEARL_OPAL &&
                                mode != BloomGlowMode.GILT_EDGE)
                    }.forEach { mode ->
                        val modeBrush = remember(mode) {
                            when (mode) {
                                BloomGlowMode.SPECTRAL_BLEED -> Brush.linearGradient(
                                    listOf(Color(0xFFFF4D8D), Color(0xFFFFD54F), Color(0xFF00B0FF))
                                )
                                BloomGlowMode.ORTON_DREAM -> Brush.linearGradient(
                                    listOf(Color(0xFFBF5AF2), Color(0xFFFF9F43))
                                )
                                BloomGlowMode.CYBER_NEON -> Brush.linearGradient(
                                    listOf(Color(0xFF00E5FF), Color(0xFF5E5CE6))
                                )
                                BloomGlowMode.PEARL_OPAL -> Brush.linearGradient(
                                    listOf(Color(0xFFFFCCE6), Color(0xFF80DEEA), Color(0xFFC4F2FF))
                                )
                                BloomGlowMode.GOLD_HOUR -> Brush.linearGradient(
                                    listOf(Color(0xFFFFE082), Color(0xFFFF9800))
                                )
                                BloomGlowMode.CRYSTAL_MIST -> Brush.linearGradient(
                                    listOf(Color(0xFFB388FF), Color(0xFF80D8FF))
                                )
                                else -> null
                            }
                        }
                        LiquidGlassSwatchChip(
                            label = mode.label,
                            swatchColor = Color(mode.swatchHex),
                            swatchBrush = modeBrush,
                            isSelected = params.bloomIntensity > 0.002f && params.bloomGlowMode == mode,
                            testTag = "bloom_mode_${mode.name.lowercase(Locale.US)}",
                            onClick = {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                viewModel.selectBloomGlowMode(mode)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BloomGelSubInspector(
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
            label = stringResource(R.string.param_gel_intensity),
            value = params.gelFloodIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.gelFloodIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_gel_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateGelFloodIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_gel_angle),
            value = params.gelFloodAngle,
            defaultValue = 0.0f,
            valueRange = 0.0f..360.0f,
            formattedValue = "${params.gelFloodAngle.roundToInt()}°",
            accentColor = StudioAccent,
            testTag = "slider_fx_gel_angle",
            hostView = hostView,
            hapticStep = 15.0f,
            onValueChange = viewModel::updateGelFloodAngle
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_gel_softness),
            value = params.gelFloodSoftness,
            defaultValue = 0.50f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.gelFloodSoftness * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_gel_softness",
            hostView = hostView,
            onValueChange = viewModel::updateGelFloodSoftness
        )
        val balancePct = (params.gelFloodBalance * 100).roundToInt()
        val balanceFormatted = if (balancePct > 0) "+$balancePct%" else "$balancePct%"
        StudioParameterSlider(
            label = stringResource(R.string.param_gel_balance),
            value = params.gelFloodBalance,
            defaultValue = 0.0f,
            valueRange = -1.00f..1.00f,
            formattedValue = balanceFormatted,
            accentColor = StudioAccent,
            testTag = "slider_fx_gel_balance",
            hostView = hostView,
            onValueChange = viewModel::updateGelFloodBalance
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_gel_offset),
            value = params.gelOffset,
            defaultValue = 0.0f,
            valueRange = -1.00f..1.00f,
            formattedValue = "${(params.gelOffset * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_gel_offset",
            hostView = hostView,
            onValueChange = viewModel::updateGelOffset
        )
    }

    HorizontalGlassStrip {
        DualGelPalette.entries.forEach { palette ->
            val gelBrush = remember(palette) {
                Brush.linearGradient(
                    listOfNotNull(
                        Color(palette.swatchHex),
                        Color(palette.swatchHexB),
                        palette.swatchHexC?.let { Color(it) }
                    )
                )
            }
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = Color(palette.swatchHex),
                swatchBrush = gelBrush,
                isSelected = params.gelFloodIntensity > 0.002f && params.gelFloodPalette == palette,
                testTag = "gel_palette_${palette.name.lowercase(Locale.US)}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectGelFloodPalette(palette)
                }
            )
        }
    }
}

@Composable
internal fun PorcelainGlossEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View,
    activePresetId: String? = null
) {
    val porcelainActive = params.porcelainGloss > 0.002f
    val hologramActive = params.hologramIntensity > 0.002f
    var glossSubTab by rememberSaveable {
        mutableIntStateOf(
            if (!porcelainActive && hologramActive) 1 else 0
        )
    }
    var prevPresetId by remember { mutableStateOf(activePresetId) }
    var prevPorcelainActive by remember { mutableStateOf(porcelainActive) }
    var prevHologramActive by remember { mutableStateOf(hologramActive) }
    LaunchedEffect(activePresetId, porcelainActive, hologramActive) {
        val presetChanged = activePresetId != prevPresetId
        val porcelainActivated = porcelainActive && !prevPorcelainActive
        val hologramActivated = hologramActive && !prevHologramActive
        prevPresetId = activePresetId
        prevPorcelainActive = porcelainActive
        prevHologramActive = hologramActive

        val currentTabActive = if (glossSubTab == 0) porcelainActive else hologramActive
        if (!currentTabActive) {
            when {
                presetChanged -> when {
                    porcelainActive -> glossSubTab = 0
                    hologramActive -> glossSubTab = 1
                }
                porcelainActivated -> glossSubTab = 0
                hologramActivated -> glossSubTab = 1
            }
        }
    }
    EffectVariantOptions(
        tabs = listOf("Перламутр", "Голография"),
        selectedIndex = glossSubTab,
        tagPrefix = "gloss_mode",
        hostView = hostView,
        activeDots = listOf(porcelainActive, hologramActive),
        onSelect = { glossSubTab = it }
    )

    key(glossSubTab) {
        val tab = glossSubTab
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            if (tab == 0) {
                PorcelainSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            } else {
                HologramSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            }
        }
    }
}

@Composable
private fun PorcelainSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val tintPos = params.porcelainTint.coerceIn(0.0f, 1.0f)
    val tintLabel = when {
        tintPos < 0.18f -> "Серебро"
        tintPos < 0.38f -> "Перламутр"
        tintPos < 0.64f -> "Розовый"
        tintPos < 0.85f -> "Лаванда"
        else -> "Голубой"
    }
    val tintPresets = remember {
        listOf(
            Triple("Серебро", 0.00f, Color(0xFFE6ECF5)) to "silver",
            Triple("Перламутр", 0.28f, Color(0xFFF6D7E5)) to "pearl",
            Triple("Розовый", 0.50f, Color(0xFFFFAACB)) to "rose",
            Triple("Лаванда", 0.76f, Color(0xFFCEB8FF)) to "lavender",
            Triple("Голубой", 1.00f, Color(0xFFA8DCFF)) to "ice"
        )
    }

    HorizontalGlassStrip {
        tintPresets.forEach { (preset, tagSuffix) ->
            val (label, targetTint, swatch) = preset
            LiquidGlassSwatchChip(
                label = label,
                swatchColor = swatch,
                isSelected = params.porcelainGloss > 0.002f && abs(tintPos - targetTint) < 0.09f,
                testTag = "porcelain_tint_$tagSuffix",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.applyPorcelainTintPreset(targetTint)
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
            label = stringResource(R.string.param_porcelain_intensity),
            value = params.porcelainGloss,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.porcelainGloss * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_porcelain_gloss",
            hostView = hostView,
            onValueChange = viewModel::updatePorcelainGloss
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_porcelain_tint),
            value = params.porcelainTint,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = tintLabel,
            accentColor = StudioAccent,
            testTag = "slider_fx_porcelain_tint",
            hostView = hostView,
            onValueChange = viewModel::updatePorcelainTint
        )
    }
}

@Composable
private fun HologramSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val specPos = params.hologramSpectrum.coerceIn(0.0f, 1.0f)
    val activePalette = remember(params.hologramPalette, specPos) {
        HologramPalette.resolveActive(params.hologramPalette, specPos)
    }
    val specLabel = if (params.hologramPalette == 0) {
        when {
            specPos < 0.22f -> "Опал"
            specPos < 0.52f -> "Лаванда"
            specPos < 0.78f -> "Неон"
            else -> "Радуга"
        }
    } else {
        "${activePalette.label} · ${(specPos * 100).roundToInt()}%"
    }
    val rainbowBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFF6EC7),
                Color(0xFFFFD86F),
                Color(0xFF6EF3D6),
                Color(0xFF64B5FF),
                Color(0xFFC07BFF),
                Color(0xFFFF6EC7)
            )
        )
    }

    HorizontalGlassStrip {
        HologramPalette.entries.forEach { palette ->
            val paletteBrush = remember(palette) {
                if (palette == HologramPalette.CHROME) {
                    rainbowBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(palette.swatchHexA),
                            Color(palette.swatchHexB),
                            Color(palette.swatchHexC)
                        )
                    )
                }
            }
            LiquidGlassSwatchChip(
                label = palette.label,
                swatchColor = Color(palette.accentHex),
                swatchBrush = paletteBrush,
                isSelected = params.hologramIntensity > 0.002f && activePalette == palette,
                testTag = "hologram_preset_${palette.tagSuffix}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.applyHologramPalette(palette)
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
            label = stringResource(R.string.param_hologram_intensity),
            value = params.hologramIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.hologramIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_hologram_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateHologramIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_hologram_spectrum),
            value = params.hologramSpectrum,
            defaultValue = activePalette.defaultSpectrum,
            valueRange = 0.00f..1.00f,
            formattedValue = specLabel,
            accentColor = StudioAccent,
            testTag = "slider_fx_hologram_spectrum",
            hostView = hostView,
            valueWidth = 96.dp,
            onValueChange = viewModel::updateHologramSpectrum
        )
        val effReachPct = ((0.50f + params.hologramReach).coerceIn(0.15f, 0.95f) * 100).roundToInt()
        StudioParameterSlider(
            label = stringResource(R.string.param_hologram_reach),
            value = params.hologramReach,
            defaultValue = 0.0f,
            valueRange = -0.35f..0.45f,
            formattedValue = "$effReachPct%",
            accentColor = StudioAccent,
            testTag = "slider_fx_hologram_reach",
            hostView = hostView,
            onValueChange = viewModel::updateHologramReach
        )
    }
}

@Composable
internal fun StarburstEffectInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View,
    activePresetId: String? = null
) {
    val classicActive = params.starburst > 0.002f
    val diffActive = params.starDiffIntensity > 0.002f
    var starburstSubTab by rememberSaveable {
        mutableIntStateOf(
            if (!classicActive && diffActive) 1 else 0
        )
    }
    var prevPresetId by remember { mutableStateOf(activePresetId) }
    var prevClassicActive by remember { mutableStateOf(classicActive) }
    var prevDiffActive by remember { mutableStateOf(diffActive) }
    LaunchedEffect(activePresetId, classicActive, diffActive) {
        val presetChanged = activePresetId != prevPresetId
        val classicActivated = classicActive && !prevClassicActive
        val diffActivated = diffActive && !prevDiffActive
        prevPresetId = activePresetId
        prevClassicActive = classicActive
        prevDiffActive = diffActive

        val currentTabActive = if (starburstSubTab == 0) classicActive else diffActive
        if (!currentTabActive) {
            when {
                presetChanged -> when {
                    classicActive -> starburstSubTab = 0
                    diffActive -> starburstSubTab = 1
                }
                classicActivated -> starburstSubTab = 0
                diffActivated -> starburstSubTab = 1
            }
        }
    }
    EffectVariantOptions(
        tabs = listOf("Классика", "Дифракция"),
        selectedIndex = starburstSubTab,
        tagPrefix = "starburst_mode",
        hostView = hostView,
        activeDots = listOf(classicActive, diffActive),
        onSelect = { starburstSubTab = it }
    )
    key(starburstSubTab) {
        val tab = starburstSubTab
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            if (tab == 0) {
                StarburstClassicSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            } else {
                StarburstDiffractionSubInspector(params = params, viewModel = viewModel, hostView = hostView)
            }
        }
    }
}

@Composable
private fun StarburstClassicSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val isStarburstOn = params.starburst > 0.002f
    HorizontalGlassStrip {
        listOf(
            2 to "2 луча",
            4 to "4 луча",
            6 to "6 лучей",
            8 to "8 лучей"
        ).forEach { (rayCount, label) ->
            LiquidGlassChip(
                label = label,
                isSelected = isStarburstOn && params.starburstRays == rayCount,
                testTag = "starburst_rays_$rayCount",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.updateStarburstRays(rayCount)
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
            label = stringResource(R.string.param_fx_starburst),
            value = params.starburst,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.starburst * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_fx_starburst",
            hostView = hostView,
            onValueChange = viewModel::updateStarburst
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_starburst_length),
            value = params.starburstLength,
            defaultValue = 0.55f,
            valueRange = 0.10f..1.00f,
            formattedValue = "${(params.starburstLength * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_starburst_length",
            hostView = hostView,
            onValueChange = viewModel::updateStarburstLength
        )
        EffectDetails("starburst", params.starburstAngle != 0f || params.starburstThreshold != .74f) {
            StudioParameterSlider(
                label = stringResource(R.string.param_starburst_angle),
                value = params.starburstAngle,
                defaultValue = 0.0f,
                valueRange = 0.0f..180.0f,
                formattedValue = "${params.starburstAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_starburst_angle",
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = viewModel::updateStarburstAngle
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_starburst_threshold),
                value = params.starburstThreshold,
                defaultValue = 0.74f,
                valueRange = 0.30f..0.98f,
                formattedValue = "${(params.starburstThreshold * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_starburst_threshold",
                hostView = hostView,
                onValueChange = viewModel::updateStarburstThreshold
            )
        }
    }

    HorizontalGlassStrip {
        StarburstColorMode.entries.forEach { mode ->
            val rainbowBrush = if (mode == StarburstColorMode.RAINBOW) {
                Brush.sweepGradient(
                    listOf(
                        Color(0xFFFF3B30),
                        Color(0xFFFFD60A),
                        Color(0xFF32D74B),
                        Color(0xFF00E5FF),
                        Color(0xFFBF5AF2),
                        Color(0xFFFF3B30)
                    )
                )
            } else {
                null
            }
            LiquidGlassSwatchChip(
                label = mode.label,
                swatchColor = Color(mode.swatchHex),
                swatchBrush = rainbowBrush,
                isSelected = isStarburstOn && params.starburstColorMode == mode,
                testTag = "starburst_color_${mode.name.lowercase(Locale.US)}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectStarburstColorMode(mode)
                }
            )
        }
    }
}

@Composable
private fun StarburstDiffractionSubInspector(
    params: FortnoxParams,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val activeShape = StarDiffShape.fromParams(params.starDiffShape, params.starDiffRays)
    val activeTone = StarDiffTone.fromShaderCode(params.starDiffTone)
    val spectrumBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFF3B30),
                Color(0xFFFFD60A),
                Color(0xFF32D74B),
                Color(0xFF00E5FF),
                Color(0xFFBF5AF2),
                Color(0xFFFF3B30)
            )
        )
    }

    val isDiffOn = params.starDiffIntensity > 0.002f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        StudioParameterSlider(
            label = stringResource(R.string.param_star_diff_intensity),
            value = params.starDiffIntensity,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.starDiffIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_star_diff_intensity",
            hostView = hostView,
            onValueChange = viewModel::updateStarDiffIntensity
        )
        val effLengthPct = ((0.50f + params.starDiffLength).coerceIn(0.08f, 1.0f) * 100).roundToInt()
        StudioParameterSlider(
            label = if (activeShape == StarDiffShape.AIRY_RING) {
                stringResource(R.string.param_star_diff_airy_radius)
            } else {
                stringResource(R.string.param_star_diff_length)
            },
            value = params.starDiffLength,
            defaultValue = 0.0f,
            valueRange = -0.42f..0.50f,
            formattedValue = "$effLengthPct%",
            accentColor = StudioAccent,
            testTag = "slider_star_diff_length",
            hostView = hostView,
            onValueChange = viewModel::updateStarDiffLength
        )
        val effDispersionPct = ((0.72f + params.starDiffDispersion).coerceIn(0.0f, 1.0f) * 100).roundToInt()
        StudioParameterSlider(
            label = stringResource(R.string.param_star_diff_dispersion),
            value = params.starDiffDispersion,
            defaultValue = 0.0f,
            valueRange = -0.72f..0.28f,
            formattedValue = "$effDispersionPct%",
            accentColor = StudioAccent,
            testTag = "slider_star_diff_dispersion",
            hostView = hostView,
            onValueChange = viewModel::updateStarDiffDispersion
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_star_diff_softness),
            value = params.starDiffSoftness,
            defaultValue = 0.0f,
            valueRange = 0.00f..1.00f,
            formattedValue = "${(params.starDiffSoftness * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_star_diff_softness",
            hostView = hostView,
            onValueChange = viewModel::updateStarDiffSoftness
        )
        if (activeShape != StarDiffShape.AIRY_RING) {
            StudioParameterSlider(
                label = stringResource(R.string.param_point_isolation),
                value = params.pointIsolation,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.pointIsolation * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_point_isolation",
                hostView = hostView,
                onValueChange = viewModel::updatePointIsolation
            )
        }
        AnimatedVisibility(
            visible = activeShape != StarDiffShape.AIRY_RING,
            enter = fadeIn(tween(150)) + expandVertically(animationSpec = FortnoxMotion.sizeSpring()),
            exit = fadeOut(tween(100)) + shrinkVertically(animationSpec = FortnoxMotion.sizeSpring())
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_star_diff_angle),
                value = params.starDiffAngle,
                defaultValue = 0.0f,
                valueRange = 0.0f..180.0f,
                formattedValue = "${params.starDiffAngle.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_star_diff_angle",
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = viewModel::updateStarDiffAngle
            )
        }
        val effThresholdPct = ((0.78f + params.starDiffThreshold).coerceIn(0.40f, 0.98f) * 100).roundToInt()
        StudioParameterSlider(
            label = stringResource(R.string.param_star_diff_threshold),
            value = params.starDiffThreshold,
            defaultValue = 0.0f,
            valueRange = -0.38f..0.20f,
            formattedValue = "$effThresholdPct%",
            accentColor = StudioAccent,
            testTag = "slider_star_diff_threshold",
            hostView = hostView,
            onValueChange = viewModel::updateStarDiffThreshold
        )
    }

    HorizontalGlassStrip(stripTestTag = "star_diff_shape_strip") {
        StarDiffShape.entries.forEach { shape ->
            LiquidGlassChip(
                label = shape.label,
                isSelected = isDiffOn && activeShape == shape,
                testTag = "star_diff_rays_${shape.tagSuffix}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectStarDiffShape(shape)
                }
            )
        }
    }

    HorizontalGlassStrip(stripTestTag = "star_diff_tone_strip") {
        StarDiffTone.entries.forEach { tone ->
            val toneBrush = remember(tone) {
                if (tone == StarDiffTone.SPECTRUM) {
                    spectrumBrush
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(tone.swatchHexA),
                            Color(tone.swatchHexB)
                        )
                    )
                }
            }
            LiquidGlassSwatchChip(
                label = tone.label,
                swatchColor = Color(tone.swatchHexA),
                swatchBrush = toneBrush,
                isSelected = isDiffOn && activeTone == tone,
                testTag = "star_diff_tone_${tone.tagSuffix}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectStarDiffTone(tone)
                }
            )
        }
    }
}
