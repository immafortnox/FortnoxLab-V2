package com.example.ui

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.EffectToolItem
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.R
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.GridHairline
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun EffectsStudioSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    modifier: Modifier = Modifier
) {
    val params = uiState.params
    val selectedTool = uiState.selectedEffectTool
    val activeCount = params.activeEffectsCount
    val localContext = LocalContext.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    val inspectorState = rememberSaveableStateHolder()
    BackHandler(enabled = choosing) { choosing = false }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(selected = choosing, onClick = { choosing = !choosing })
                    .testTag("effects_tools_strip")
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(if (choosing) Icons.Default.Close else Icons.Default.Apps, contentDescription = null, tint = TextSecondary)
                Text(if (choosing) "Все эффекты" else selectedTool.label,
                    Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                if (!choosing) {
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            LiquidGlassIconButton(
                icon = Icons.Default.BookmarkAdd,
                contentDescription = stringResource(R.string.action_save_preset),
                isActive = activeCount > 0 || !params.isIdentity,
                testTag = "quick_save_preset_button",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.quickSaveCurrentAsUserPreset(localContext)
                }
            )

            Spacer(modifier = Modifier.width(6.dp))

            LiquidGlassResetButton(
                label = "Сброс",
                isActive = activeCount > 0,
                compact = true,
                testTag = "reset_active_tab_button",
                contentDescription = stringResource(R.string.cd_reset_tab),
                modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
                onClick = {
                    FortnoxHaptics.heavyReset(hostView)
                    viewModel.resetActiveTab()
                }
            )
        }

        HorizontalDivider(color = GridHairline)
        if (choosing) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(152.dp),
                modifier = Modifier.weight(1f).testTag("effects_catalog"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val groups = listOf("Свет и стекло", "Объектив и плёнка", "Печать и видео")
                groups.forEachIndexed { index, title ->
                    item(key = title, span = { GridItemSpan(maxLineSpan) }) {
                        Text(title, Modifier.padding(top = 4.dp), color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    }
                    EffectToolItem.entries.filter { it.clusterIndex == index }.forEach { tool ->
                        item(key = tool.name) {
                            val selected = tool == selectedTool
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) DarkroomElevated else Color.Transparent)
                                    .testTag("effect_tool_${tool.name.lowercase(Locale.ROOT)}")
                                    .selectable(selected = selected) {
                                        FortnoxHaptics.apertureDetent(hostView)
                                        viewModel.selectEffectTool(tool)
                                        choosing = false
                                    }.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(tool.catalogIcon(), null, tint = if (params.isEffectActive(tool)) StudioAccent else TextSecondary,
                                    modifier = Modifier.size(20.dp))
                                Text(tool.label, Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                if (params.isEffectActive(tool)) {
                                    Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(StudioAccent))
                                }
                            }
                        }
                    }
                }
            }
        } else inspectorState.SaveableStateProvider("active_effect") {
            DirectionalGlassSubpanelTransition(
                targetKey = selectedTool,
                ordinalOf = { it.ordinal },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { tool ->
                if (tool == EffectToolItem.VINTAGE_OPTICS || tool == EffectToolItem.LAB_PRINT) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 6.dp)
                            .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tool == EffectToolItem.VINTAGE_OPTICS) {
                            VintageOpticsEffectInspector(uiState, viewModel, hostView)
                        } else {
                            LabPrintEffectInspector(uiState, viewModel, hostView)
                        }
                    }
                } else {
                    val inspectorScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(inspectorScroll)
                            .padding(top = 8.dp, bottom = 10.dp)
                            .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            EffectToolItem.VINTAGE_OPTICS,
                            EffectToolItem.LAB_PRINT -> Unit
                        }
                    }
                }
            }
        }
    }
}


private fun EffectToolItem.catalogIcon() = when (this) {
    EffectToolItem.GLASS -> Icons.Default.WaterDrop
    EffectToolItem.HALATION -> Icons.Default.Flare
    EffectToolItem.BLOOM -> Icons.Default.AutoAwesome
    EffectToolItem.PORCELAIN_GLOSS -> Icons.Default.Diamond
    EffectToolItem.STARBURST -> Icons.Default.Star
    EffectToolItem.LIGHT_LEAK -> Icons.Default.WbSunny
    EffectToolItem.GRAIN -> Icons.Default.Grain
    EffectToolItem.VINTAGE_OPTICS -> Icons.Default.Camera
    EffectToolItem.VHS_TAPE -> Icons.Default.Videocam
    EffectToolItem.LAB_PRINT -> Icons.Default.Palette
    EffectToolItem.VIGNETTE -> Icons.Default.Contrast
}
