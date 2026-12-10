package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Vignette
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.EffectToolItem
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

/**
 * Плоская двухшаговая структура раздела «Эффекты»:
 * 1) Единая лента 11 эффектов (66 × 52 dp, 12 dp) с тонкими кластерными разделителями.
 * 2) Информационный заголовок выбранного эффекта (название · подсказка) + кнопка точечного сброса.
 * 3) Инспектор параметров активного эффекта.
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
    val toolsScrollState = rememberScrollState()
    val isCompactH = FortnoxGlassMetrics.compactHeight
    val isSelectedToolActive = uiState.isFocusedEffectActive(selectedTool)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactH) 4.dp else 6.dp)
    ) {
        // 1. Горизонтальная лента всех 11 эффектов с деликатными разделителями групп
        EdgeFadedStripContainer(
            modifier = Modifier.fillMaxWidth(),
            scrollState = toolsScrollState,
            alwaysFadeRight = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(toolsScrollState)
                    .padding(
                        horizontal = FortnoxGlassMetrics.ContentHorizontalPadding,
                        vertical = 1.dp
                    )
                    .testTag("effects_tools_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EffectToolItem.entries.forEachIndexed { idx, tool ->
                    if (idx > 0 && EffectToolItem.entries[idx - 1].clusterIndex != tool.clusterIndex) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(24.dp)
                                .background(HairlineSubtle)
                        )
                    }
                    LiquidEffectToolCard(
                        tool = tool,
                        isSelected = selectedTool == tool,
                        isActive = params.isEffectActive(tool),
                        hostView = hostView,
                        onClick = { viewModel.selectEffectTool(tool) }
                    )
                }
            }
        }

        // 2. Заголовок активного инструмента + точечный сброс выбранного эффекта
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                .testTag("effect_tool_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(selectedTool.label)
                    }
                    if (selectedTool.shortHint.isNotBlank()) {
                        withStyle(
                            SpanStyle(
                                color = TextSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        ) {
                            append(" · ")
                            append(selectedTool.shortHint)
                        }
                    }
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            AnimatedVisibility(
                visible = isSelectedToolActive,
                enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.88f, animationSpec = FortnoxMotion.pillSpring()),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.88f)
            ) {
                LiquidGlassChip(
                    label = "Сбросить",
                    isSelected = false,
                    isActive = true,
                    showActiveDot = false,
                    icon = Icons.Rounded.RestartAlt,
                    horizontalPadding = 10.dp,
                    testTag = "reset_single_effect_button",
                    onClick = {
                        FortnoxHaptics.heavyReset(hostView)
                        viewModel.resetFocusedEffect()
                    }
                )
            }
        }

        // 3. Инспектор выбранного эффекта
        DirectionalGlassSubpanelTransition(
            targetKey = selectedTool,
            ordinalOf = { it.ordinal },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) { tool ->
            if (tool == EffectToolItem.VINTAGE_OPTICS || tool == EffectToolItem.LAB_PRINT) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp)
                        .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactH) 3.dp else 5.dp)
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
                        .padding(top = 1.dp, bottom = 2.dp)
                        .testTag("effect_inspector_${tool.name.lowercase(Locale.US)}"),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactH) 3.dp else 5.dp)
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

@Composable
private fun LiquidEffectToolCard(
    tool: EffectToolItem,
    isSelected: Boolean,
    isActive: Boolean,
    hostView: View,
    onClick: () -> Unit
) {
    val compactH = FortnoxGlassMetrics.compactHeight
    val cardW = if (compactH) 58.dp else 66.dp
    val cardH = if (compactH) 48.dp else 52.dp
    val shape = FortnoxShapes.Card
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> ControlSelectedCard
            isActive -> ControlActive
            else -> ControlSubtle
        },
        animationSpec = tween(140),
        label = "effect_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> HairlineStrong
            isActive -> HairlineMedium
            else -> HairlineSubtle
        },
        animationSpec = tween(140),
        label = "effect_card_border"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isSelected -> StudioAccent
            isActive -> TextPrimary
            else -> TextSecondary
        },
        animationSpec = tween(140),
        label = "effect_card_tint"
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .tactileGlassPress(interactionSource = interaction, pressedScale = 0.94f)
            .size(width = cardW, height = cardH)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isSelected) 1.15.dp else 0.85.dp,
                color = borderColor,
                shape = shape
            )
            .testTag("effect_tool_${tool.name.lowercase(Locale.US)}")
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) {
                FortnoxHaptics.apertureDetent(hostView)
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        if (isActive && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(StatusActiveGreen)
                    .border(0.75.dp, CarbonVoid, CircleShape)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactH) 2.5.dp else 3.5.dp)
        ) {
            Icon(
                imageVector = effectToolIcon(tool),
                contentDescription = tool.label,
                tint = contentTint,
                modifier = Modifier.size(if (compactH) 17.dp else 18.5.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactH) 10.sp else 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = contentTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun effectToolIcon(tool: EffectToolItem): ImageVector = when (tool) {
    EffectToolItem.GLASS -> Icons.Rounded.BlurOn
    EffectToolItem.PORCELAIN_GLOSS -> Icons.Rounded.Diamond
    EffectToolItem.BLOOM -> Icons.Rounded.LensBlur
    EffectToolItem.HALATION -> Icons.Rounded.Flare
    EffectToolItem.STARBURST -> Icons.Rounded.AutoAwesome
    EffectToolItem.VINTAGE_OPTICS -> Icons.Rounded.Camera
    EffectToolItem.LIGHT_LEAK -> Icons.Rounded.WbTwilight
    EffectToolItem.GRAIN -> Icons.Rounded.Grain
    EffectToolItem.VIGNETTE -> Icons.Rounded.Vignette
    EffectToolItem.VHS_TAPE -> Icons.Rounded.MovieFilter
    EffectToolItem.LAB_PRINT -> Icons.Rounded.Print
}
