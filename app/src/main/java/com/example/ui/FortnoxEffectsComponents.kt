package com.example.ui

import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.EffectToolItem
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.R
import com.example.ui.theme.GridHairline
import java.util.Locale

/**
 * 2-уровневый раздел «Эффекты» в едином стиле Liquid Glass:
 * 1) Свободная лента оптических и печатных эффектов с edge-to-edge прокруткой + единая кнопка сброса раздела.
 * 2) Чистая однородная зона параметров без вложенных рамок и дублей сброса.
 */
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Уровень 1: Лента эффектов с мягким затуханием у правого края + контекстная кнопка сброса раздела
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(FortnoxGlassMetrics.StripHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val toolsScrollState = rememberScrollState()
            EdgeFadedStripContainer(
                modifier = Modifier
                    .weight(1f)
                    .height(FortnoxGlassMetrics.StripHeight),
                scrollState = toolsScrollState
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(toolsScrollState)
                        .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 22.dp)
                        .testTag("effects_tools_strip"),
                    horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tools = EffectToolItem.entries
                    tools.forEachIndexed { idx, tool ->
                        if (idx > 0 && tool.clusterIndex != tools[idx - 1].clusterIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(GridHairline)
                            )
                        }
                        val icon = when (tool) {
                            EffectToolItem.GLASS -> Icons.Default.WaterDrop
                            EffectToolItem.SKY -> Icons.Default.WbSunny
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
                        LiquidGlassChip(
                            label = tool.label,
                            isSelected = selectedTool == tool,
                            isActive = params.isEffectActive(tool),
                            icon = icon,
                            testTag = "effect_tool_${tool.name.lowercase(Locale.US)}",
                            onClick = {
                                FortnoxHaptics.apertureDetent(hostView)
                                viewModel.selectEffectTool(tool)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .height(1.dp)
                .background(GridHairline.copy(alpha = 0.35f))
        )

        // Уровень 2: Чистая открытая рабочая зона выбранного эффекта с быстрым GPU-переходом Liquid Glass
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
                        EffectToolItem.SKY -> SkyEffectInspector(params.sky, viewModel, hostView)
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
