package com.example.ui

import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.TextPrimary
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.EffectToolItem
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import java.util.Locale

private enum class EffectGroup(val label: String, vararg val tools: EffectToolItem) {
    BASIC("Базовые", EffectToolItem.GLASS, EffectToolItem.PORCELAIN_GLOSS, EffectToolItem.LIGHT_LEAK),
    VIGNETTE("Виньетка", EffectToolItem.VIGNETTE),
    GRAIN("Зерно", EffectToolItem.GRAIN),
    GLOW("Свечение", EffectToolItem.BLOOM, EffectToolItem.HALATION, EffectToolItem.STARBURST),
    OPTICS("Оптика", EffectToolItem.VINTAGE_OPTICS),
    RETRO("Ретро", EffectToolItem.VHS_TAPE, EffectToolItem.LAB_PRINT)
}

@Composable
fun EffectsStudioSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    modifier: Modifier = Modifier
) {
    val params = uiState.params
    var selectedGroup by remember { mutableStateOf(EffectGroup.BASIC) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val groupsScroll = rememberScrollState()
            EdgeFadedStripContainer(
                modifier = Modifier.weight(1f),
                scrollState = groupsScroll,
                alwaysFadeRight = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(groupsScroll)
                        .padding(start = FortnoxGlassMetrics.ContentHorizontalPadding, end = 6.dp)
                        .testTag("effects_tools_strip"),
                    horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing)
                ) {
                    EffectGroup.entries.forEach { group ->
                        LiquidGlassChip(
                            label = group.label,
                            isSelected = group == selectedGroup,
                            isActive = group.tools.any { params.isEffectActive(it) },
                            horizontalPadding = 8.dp,
                            flat = true,
                            isActiveMarker = true,
                            testTag = "effect_group_${group.name.lowercase(Locale.US)}",
                            onClick = {
                                if (group != selectedGroup) {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    selectedGroup = group
                                }
                            }
                        )
                    }
                }
            }
        }

        key(selectedGroup) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.GroupGap)
            ) {
                selectedGroup.tools.forEach { tool ->
                    key(tool) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedGroup == EffectGroup.GLOW) GlowEffectSymbol(tool)
                                Text(
                                    text = tool.label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                if (tool != EffectToolItem.VINTAGE_OPTICS && tool != EffectToolItem.LAB_PRINT) {
                                    LiquidGlassResetButton(
                                        label = "Сброс",
                                        contentDescription = "Сбросить: ${tool.label}",
                                        isActive = params.isEffectActive(tool),
                                        testTag = "reset_single_effect_${tool.name.lowercase(Locale.US)}",
                                        onClick = {
                                            FortnoxHaptics.heavyReset(hostView)
                                            viewModel.resetSingleEffect(tool)
                                        }
                                    )
                                }
                            }
                            when (tool) {
                                EffectToolItem.GLASS -> GlassEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                                EffectToolItem.HALATION -> HalationEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                                EffectToolItem.BLOOM -> BloomEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                                EffectToolItem.PORCELAIN_GLOSS -> PorcelainGlossEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                                EffectToolItem.STARBURST -> StarburstEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                                EffectToolItem.LIGHT_LEAK -> LightLeakEffectInspector(params, viewModel, hostView)
                                EffectToolItem.GRAIN -> GrainEffectInspector(params, viewModel, hostView)
                                EffectToolItem.VHS_TAPE -> VhsTapeEffectInspector(params, viewModel, hostView)
                                EffectToolItem.VIGNETTE -> VignetteEffectInspector(params, viewModel, hostView)
                                EffectToolItem.VINTAGE_OPTICS -> VintageOpticsEffectInspector(uiState, viewModel, hostView)
                                EffectToolItem.LAB_PRINT -> LabPrintEffectInspector(uiState, viewModel, hostView)
                            }
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun GlowEffectSymbol(tool: EffectToolItem) {
    Canvas(Modifier.size(16.dp)) {
        val unit = size.minDimension / 16f
        when (tool) {
            EffectToolItem.BLOOM -> {
                drawCircle(TextPrimary.copy(alpha = 0.24f), 7 * unit)
                drawCircle(TextPrimary.copy(alpha = 0.50f), 4.8f * unit)
                drawCircle(TextPrimary, 2.4f * unit)
            }
            EffectToolItem.HALATION -> {
                drawRoundRect(
                    TextPrimary,
                    topLeft = Offset(3 * unit, 3 * unit),
                    size = Size(10 * unit, 10 * unit),
                    cornerRadius = CornerRadius(2 * unit),
                    style = Stroke(unit)
                )
                drawLine(TextPrimary, Offset(6 * unit, 5 * unit), Offset(6 * unit, 11 * unit), 2 * unit)
            }
            EffectToolItem.STARBURST -> {
                val points = listOf(Offset(8f, 0f), Offset(9.5f, 6.5f), Offset(16f, 8f),
                    Offset(9.5f, 9.5f), Offset(8f, 16f), Offset(6.5f, 9.5f),
                    Offset(0f, 8f), Offset(6.5f, 6.5f))
                drawPath(Path().apply {
                    moveTo(8 * unit, 0f)
                    points.drop(1).forEach { lineTo(it.x * unit, it.y * unit) }
                    close()
                }, TextPrimary)
            }
            else -> Unit
        }
    }
}

@Composable
internal fun EffectVariantOptions(
    tabs: List<String>,
    selectedIndex: Int,
    tagPrefix: String,
    hostView: View,
    activeDots: List<Boolean> = emptyList(),
    onSelect: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = "Вариант",
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
        HorizontalGlassStrip {
            tabs.forEachIndexed { index, label ->
                LiquidGlassChip(
                    label = label,
                    isSelected = index == selectedIndex,
                    flat = true,
                    isActiveMarker = true,
                    isActive = activeDots.getOrNull(index) == true,
                    testTag = "${tagPrefix}_subtab_$index",
                    onClick = {
                        FortnoxHaptics.apertureDetent(hostView)
                        onSelect(index)
                    }
                )
            }
        }
    }
}
