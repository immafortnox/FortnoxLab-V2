package com.example.ui

import android.view.View
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    val selectedTool = uiState.selectedEffectTool
    val selectedGroup = EffectGroup.entries.first { selectedTool in it.tools }
    val isSelectedToolActive = uiState.isFocusedEffectActive(selectedTool)
    val settingsScroll = rememberScrollState()

    LaunchedEffect(selectedTool, uiState.focusedLensOpticMode, uiState.focusedLabPrintMode) {
        settingsScroll.scrollTo(0)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            testTag = "effect_group_${group.name.lowercase(Locale.US)}",
                            onClick = {
                                if (group != selectedGroup) {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    viewModel.selectEffectTool(group.tools.first())
                                }
                            }
                        )
                    }
                }
            }
            LiquidGlassResetButton(
                label = "Сброс",
                contentDescription = "Сбросить: ${selectedTool.label}",
                isActive = isSelectedToolActive,
                compact = true,
                testTag = "reset_single_effect_button",
                onClick = {
                    FortnoxHaptics.heavyReset(hostView)
                    viewModel.resetFocusedEffect()
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(settingsScroll)
                .padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selectedGroup.tools.size > 1) {
                HorizontalGlassStrip {
                    selectedGroup.tools.forEach { tool ->
                        LiquidGlassChip(
                            label = tool.label,
                            isSelected = tool == selectedTool,
                            isActive = params.isEffectActive(tool),
                            testTag = "effect_tool_${tool.name.lowercase(Locale.US)}",
                            onClick = {
                                FortnoxHaptics.apertureDetent(hostView)
                                viewModel.selectEffectTool(tool)
                            }
                        )
                    }
                }
            }
            DirectionalGlassSubpanelTransition(
                targetKey = selectedTool,
                ordinalOf = { it.ordinal },
                modifier = Modifier.fillMaxWidth()
            ) { tool ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    when (tool) {
                        EffectToolItem.GLASS -> GlassEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.HALATION -> HalationEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.BLOOM -> BloomEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.PORCELAIN_GLOSS -> PorcelainGlossEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.STARBURST -> StarburstEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.LIGHT_LEAK -> LightLeakEffectInspector(params, viewModel, hostView)
                        EffectToolItem.GRAIN -> GrainEffectInspector(params, viewModel, hostView)
                        EffectToolItem.VHS_TAPE -> VhsTapeEffectInspector(params, viewModel, hostView, uiState.activePresetId)
                        EffectToolItem.VIGNETTE -> VignetteEffectInspector(params, viewModel, hostView)
                        EffectToolItem.VINTAGE_OPTICS -> VintageOpticsEffectInspector(uiState, viewModel, hostView)
                        EffectToolItem.LAB_PRINT -> LabPrintEffectInspector(uiState, viewModel, hostView)
                    }
                }
            }
        }
    }
}
