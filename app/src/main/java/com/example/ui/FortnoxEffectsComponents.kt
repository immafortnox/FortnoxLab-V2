package com.example.ui

import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.selection.toggleable
import com.example.LabControlTab
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.TextSecondary
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.TextPrimary
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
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
        HorizontalGlassStrip(stripTestTag = "effects_tools_strip") {
            EffectGroup.entries.forEach { group ->
                LiquidGlassChip(
                    label = group.label,
                    isSelected = group == selectedGroup,
                    isActive = group.tools.any { params.isEffectActive(it) },
                    horizontalPadding = 8.dp,
                    flat = true,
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

        key(selectedGroup) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.GroupGap)
            ) {
                selectedGroup.tools.forEach { tool ->
                    when (tool) {
                        EffectToolItem.VINTAGE_OPTICS -> vintageOpticsItems(uiState, viewModel, hostView)
                        EffectToolItem.LAB_PRINT -> labPrintItems(uiState, viewModel, hostView)
                        else -> item(key = tool.name) {
                            EffectInspectorSection(tool, uiState, viewModel, hostView)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectInspectorSection(
    tool: EffectToolItem,
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    showTitle: Boolean = true
) {
    val params = uiState.params
    val tagSuffix = tool.name.lowercase(Locale.US)
    Column(
        modifier = Modifier.fillMaxWidth().testTag("effect_inspector_$tagSuffix"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showTitle && tool in EffectGroup.GLOW.tools) GlowEffectSymbol(tool)
            if (showTitle) Text(
                text = tool.label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            if (!showTitle) Box(Modifier.weight(1f))
            LiquidGlassResetButton(
                label = "Сброс",
                contentDescription = "Сбросить: ${tool.label}",
                isActive = params.isEffectActive(tool),
                testTag = "reset_single_effect_$tagSuffix",
                quiet = true,
                onClick = {
                    FortnoxHaptics.heavyReset(hostView)
                    viewModel.resetSingleEffect(tool)
                }
            )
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
            EffectToolItem.VINTAGE_OPTICS, EffectToolItem.LAB_PRINT -> Unit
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
    HorizontalGlassStrip {
        tabs.forEachIndexed { index, label ->
            LiquidGlassChip(
                label = label,
                isSelected = index == selectedIndex,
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


@Composable
internal fun AppliedEditsPanel(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    selectedEffect: EffectToolItem?,
    onSelectEffect: (EffectToolItem) -> Unit,
    onOpenTab: (LabControlTab) -> Unit
) {
    val params = uiState.params
    val listState = rememberLazyListState()
    if (selectedEffect != null) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.GroupGap)
        ) {
            when (selectedEffect) {
                EffectToolItem.VINTAGE_OPTICS -> vintageOpticsItems(uiState, viewModel, hostView)
                EffectToolItem.LAB_PRINT -> labPrintItems(uiState, viewModel, hostView)
                else -> item(selectedEffect.name) {
                    EffectInspectorSection(selectedEffect, uiState, viewModel, hostView, showTitle = false)
                }
            }
        }
        return
    }

    val tools = EffectToolItem.entries.filter { params.isEffectActive(it) || !params.isEffectEnabled(it) }
    val editedTabs = buildList {
        if (uiState.activeFilterId != "bypass_raw" || uiState.activePresetId != "bypass_raw" ||
            params.pushProcess != 0f) add(LabControlTab.FILTERS)
        if (params.hasPureLightTabAdjustments) add(LabControlTab.LIGHT)
        if (params.hasPureColorTabAdjustments) add(LabControlTab.COLOR)
        if (params.hasGeometryAdjustments) add(LabControlTab.GEOMETRY)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().testTag("applied_edits_list"),
        contentPadding = PaddingValues(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
    ) {
        if (tools.isEmpty() && editedTabs.isEmpty()) {
            item { Text("Правок пока нет", color = TextSecondary, style = MaterialTheme.typography.bodyMedium) }
        }
        editedTabs.forEach { tab ->
            item(tab.name) {
                Text(
                    text = tab.title,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenTab(tab) }.padding(12.dp),
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        tools.forEach { tool ->
            item(tool.name) {
                val enabled = params.isEffectEnabled(tool)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp)
                            .semantics {
                                contentDescription = tool.label
                                stateDescription = if (enabled) "Включён" else "Выключен"
                            }
                            .toggleable(value = enabled, role = Role.Switch) {
                                FortnoxHaptics.apertureDetent(hostView)
                                viewModel.toggleAppliedEffect(tool)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (tool) {
                            EffectToolItem.GLASS -> Icons.Rounded.WaterDrop
                            EffectToolItem.PORCELAIN_GLOSS -> Icons.Rounded.Lens
                            EffectToolItem.VINTAGE_OPTICS -> Icons.Rounded.CenterFocusWeak
                            EffectToolItem.GRAIN -> Icons.Rounded.Grain
                            EffectToolItem.VIGNETTE -> Icons.Rounded.Crop
                            EffectToolItem.VHS_TAPE -> Icons.Rounded.Movie
                            EffectToolItem.LAB_PRINT -> Icons.Rounded.Print
                            EffectToolItem.LIGHT_LEAK -> Icons.Rounded.WbSunny
                            EffectToolItem.BLOOM, EffectToolItem.HALATION, EffectToolItem.STARBURST -> null
                        }
                        Box(
                            Modifier.size(32.dp).background(
                                if (enabled) ControlSelectedCard else Color.Transparent, CircleShape
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (icon == null) GlowEffectSymbol(tool)
                            else Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = tool.label,
                        modifier = Modifier.weight(1f).clickable { onSelectEffect(tool) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
