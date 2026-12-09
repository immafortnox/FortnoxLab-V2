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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.EffectToolItem
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.GlassCardActiveBg
import com.example.ui.theme.GlassCardIdleBg
import com.example.ui.theme.GlassChipBorderActive
import com.example.ui.theme.GlassChipBorderIdle
import com.example.ui.theme.GlassSelectedCardBottom
import com.example.ui.theme.GlassSelectedCardTop
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Раздел «Эффекты» в стиле Liquid Glass:
 * 1) Верхняя лента кластеров (Свет и стекло / Плёнка и оптика / Ретро-лаб), быстрое сохранение и сброс.
 * 2) Карточки всех 11 эффектов (62 × 68 dp, 16 dp скругление) с живым статусом активности.
 * 3) Чистая однородная зона параметров выбранного инструмента с заголовком инструмента.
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
    val activeCluster = remember(selectedTool) { EffectCluster.clusterFor(selectedTool) }

    val toolsScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val isCompactH = FortnoxGlassMetrics.compactHeight

    val isSelectedToolActive = params.isEffectActive(selectedTool)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactH) 2.dp else 4.dp)
    ) {
        if (!isCompactH) {
            // Уровень 1: Кластеры + быстрый сброс только выбранного активного эффекта
            val clusterScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(FortnoxGlassMetrics.StripHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EdgeFadedStripContainer(
                    modifier = Modifier
                        .weight(1f)
                        .height(FortnoxGlassMetrics.StripHeight),
                    scrollState = clusterScrollState,
                    alwaysFadeRight = false
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(clusterScrollState)
                            .padding(
                                start = FortnoxGlassMetrics.ContentHorizontalPadding,
                                end = if (isSelectedToolActive) 10.dp else FortnoxGlassMetrics.ContentHorizontalPadding
                            ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EffectCluster.entries.forEach { cluster ->
                            val isClusterSelected = cluster == activeCluster
                            val hasClusterActive = cluster.tools.any { params.isEffectActive(it) }
                            LiquidGlassChip(
                                label = cluster.title,
                                isSelected = isClusterSelected,
                                isActive = hasClusterActive,
                                horizontalPadding = 10.dp,
                                testTag = "effect_cluster_${cluster.name.lowercase(Locale.US)}",
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    val targetTool = if (selectedTool in cluster.tools) {
                                        selectedTool
                                    } else {
                                        cluster.tools.first()
                                    }
                                    viewModel.selectEffectTool(targetTool)
                                    val targetIdx = EffectToolItem.entries.indexOf(targetTool).coerceAtLeast(0)
                                    val approxPx = with(density) { (targetIdx * 70).dp.roundToPx() }
                                    coroutineScope.launch {
                                        toolsScrollState.animateScrollTo(approxPx.coerceIn(0, toolsScrollState.maxValue))
                                    }
                                }
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = isSelectedToolActive,
                    enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.85f, animationSpec = FortnoxMotion.pillSpring()),
                    exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.85f)
                ) {
                    LiquidGlassChip(
                        label = "Сбр.",
                        isSelected = false,
                        isActive = true,
                        showActiveDot = false,
                        icon = Icons.Rounded.RestartAlt,
                        horizontalPadding = 8.dp,
                        testTag = "reset_single_effect_button",
                        modifier = Modifier.padding(end = FortnoxGlassMetrics.ContentHorizontalPadding),
                        onClick = {
                            FortnoxHaptics.heavyReset(hostView)
                            viewModel.resetSingleEffect(selectedTool)
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(if (isCompactH) 2.dp else 4.dp)
        ) {
            // Уровень 2: Горизонтальная лента всех 11 карточек эффектов без обрезанных вертикальных разделителей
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
                    EffectToolItem.entries.forEach { tool ->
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

            // Уровень 3: Чистая рабочая зона выбранного эффекта без дублирования заголовка карточки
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
    val cardW = if (compactH) 56.dp else 64.dp
    val cardH = if (compactH) 48.dp else 54.dp
    val shape = remember { RoundedCornerShape(FortnoxGlassMetrics.ToolCardCorner) }
    val bgBrush = remember(isSelected, isActive) {
        when {
            isSelected -> Brush.verticalGradient(
                listOf(GlassSelectedCardTop, GlassSelectedCardBottom)
            )
            isActive -> Brush.verticalGradient(
                listOf(GlassCardActiveBg, GlassCardIdleBg)
            )
            else -> Brush.verticalGradient(
                listOf(GlassCardIdleBg, GlassCardIdleBg.copy(alpha = 0.04f))
            )
        }
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> TextPrimary
            isActive -> GlassChipBorderActive
            else -> GlassChipBorderIdle
        },
        animationSpec = tween(150),
        label = "effect_card_border"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isActive -> TextPrimary
            else -> TextSecondary
        },
        animationSpec = tween(150),
        label = "effect_card_tint"
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .tactileGlassPress(interactionSource = interaction, pressedScale = 0.94f)
            .size(width = cardW, height = cardH)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (isSelected) 1.35.dp else 0.75.dp,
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
            .padding(horizontal = 3.dp, vertical = 4.dp)
    ) {
        if (isActive && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(StatusActiveGreen)
                    .border(0.75.dp, CarbonVoid.copy(alpha = 0.85f), CircleShape)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactH) 3.dp else 4.dp)
        ) {
            Icon(
                imageVector = effectToolIcon(tool),
                contentDescription = tool.label,
                tint = contentTint,
                modifier = Modifier.size(if (compactH) 17.dp else 19.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactH) 9.8.sp else 10.2.sp,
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
