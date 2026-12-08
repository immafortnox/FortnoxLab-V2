package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import com.example.ChannelShiftMode
import com.example.CrossChemCategory
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.R
import com.example.ui.theme.StudioAccent
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Секция «Кросс-цвет» в разделе «Цвет»:
 * 1) Сверху — аккуратный сегментный переключатель категорий (Все · Кросс · ИК · Лаб).
 * 2) Однорядная edge-faded лента эмульсий (повторное нажатие по активной эмульсии отключает кросс-цвет).
 * 3) Внизу — 3 полноширинных ползунка: Сила сдвига, Разделение каналов и Контраст проявки.
 */
@Composable
fun CrossChemistryStudioSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    modifier: Modifier = Modifier
) {
    val params = uiState.params
    val activeShiftMode = ChannelShiftMode.fromChemistry(params.filmChemistry, params.channelShiftIntensity)
    val selectedCategory = uiState.selectedCrossChemCategory
    val rawCrossValue = if (activeShiftMode == ChannelShiftMode.OFF) 0.0f else params.channelShiftIntensity
    val effectiveCrossValue = if (rawCrossValue.isFinite()) rawCrossValue.coerceIn(0.0f, 1.25f) else 0.0f
    val safeSeparation = if (params.devColorSeparation.isFinite()) params.devColorSeparation.coerceIn(-0.5f, 1.0f) else 0.0f
    val safeContrast = if (params.devContrastBoost.isFinite()) params.devContrastBoost.coerceIn(-0.5f, 1.0f) else 0.0f
    val categories = CrossChemCategory.entries
    val selectedCatIdx = categories.indexOf(selectedCategory).coerceAtLeast(0)
    val emulsionScrollState = rememberScrollState()

    LaunchedEffect(selectedCategory) {
        emulsionScrollState.scrollTo(0)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Чистый сегментный переключатель категорий в стиле Liquid Glass
        LiquidGlassSegmentedRow(
            tabs = categories.map { it.label },
            selectedIndex = selectedCatIdx,
            tagPrefix = "cross_chem_cat",
            hostView = hostView,
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            itemTestTags = categories.map { "cross_chem_cat_${it.name.lowercase(Locale.US)}" },
            activeDots = categories.map { cat ->
                activeShiftMode != ChannelShiftMode.OFF &&
                    (cat == CrossChemCategory.ALL || activeShiftMode.category == cat)
            },
            onSelect = { idx ->
                categories.getOrNull(idx)?.let(viewModel::selectCrossChemCategory)
            }
        )

        // 2. Однорядная лента эмульсий без лишнего чипа «Выкл» (повторный тап отключает эффект)
        val filteredModes = remember(selectedCategory) {
            ChannelShiftMode.entries.filter { mode ->
                mode != ChannelShiftMode.OFF &&
                    (selectedCategory == CrossChemCategory.ALL || mode.category == selectedCategory)
            }
        }

        EdgeFadedStripContainer(
            modifier = Modifier
                .fillMaxWidth()
                .height(FortnoxGlassMetrics.ChipHeight),
            scrollState = emulsionScrollState,
            alwaysFadeRight = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(emulsionScrollState)
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                    .testTag("cross_chem_emulsion_grid"),
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filteredModes.forEach { mode ->
                    val isSelected = activeShiftMode == mode
                    val modeBrush = remember(mode) {
                        mode.secondarySwatchHex?.let { secHex ->
                            Brush.linearGradient(listOf(Color(mode.swatchHex), Color(secHex)))
                        }
                    }
                    LiquidGlassSwatchChip(
                        label = mode.label,
                        swatchColor = Color(mode.swatchHex),
                        swatchBrush = modeBrush,
                        isSelected = isSelected,
                        testTag = "channel_shift_${mode.name.lowercase(Locale.US)}",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectChannelShiftMode(mode)
                        }
                    )
                }
            }
        }

        // 3. Три полноширинных ползунка без тесных полуширинных рядов
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_cross_process),
                value = effectiveCrossValue,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.25f,
                formattedValue = "${(effectiveCrossValue * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_cross_process",
                hostView = hostView,
                onValueChange = viewModel::updateChannelShiftIntensity
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_fx_chem_separation),
                value = safeSeparation,
                defaultValue = 0.0f,
                valueRange = -0.50f..1.00f,
                formattedValue = String.format(Locale.US, "%+d%%", (safeSeparation * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_fx_chem_separation",
                hostView = hostView,
                onValueChange = viewModel::updateDevColorSeparation
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_fx_chem_contrast),
                value = safeContrast,
                defaultValue = 0.0f,
                valueRange = -0.50f..1.00f,
                formattedValue = String.format(Locale.US, "%+d%%", (safeContrast * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_fx_chem_contrast",
                hostView = hostView,
                onValueChange = viewModel::updateDevContrastBoost
            )
        }
    }
}
