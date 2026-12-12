package com.example.ui

import android.view.View
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import com.example.FortnoxParams
import com.example.LensOpticsGroup
import com.example.VintageOpticMode
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.FortnoxShapes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.selection.toggleable
import com.example.FilmPreset
import com.example.LabControlTab
import com.example.ui.theme.TextMuted
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.TextSecondary
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.remember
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

internal data class EffectEntry(val tool: EffectToolItem, val mode: VintageOpticMode? = null) {
    val label get() = mode?.label ?: tool.label
    val id get() = (mode?.name ?: tool.name).lowercase(Locale.US)

    fun isActive(params: FortnoxParams) =
        if (mode == null) params.isEffectActive(tool) else params.isVintageOpticActive(mode)
}

private val effectCatalog = buildList {
    fun tools(vararg items: EffectToolItem) = items.map { EffectEntry(it) }
    val lab = VintageOpticMode.unifiedPrintModes.map { EffectEntry(EffectToolItem.LAB_PRINT, it) }
    val (glow, media) = lab.partition { it.mode == VintageOpticMode.EDGE_CORONA }
    val (print, screen) = media.partition {
        it.mode == VintageOpticMode.OFFSET_SCREEN || it.mode == VintageOpticMode.ZINE_COPY
    }
    add("Плёнка" to tools(EffectToolItem.GRAIN, EffectToolItem.VIGNETTE, EffectToolItem.LIGHT_LEAK))
    add("Свечение" to tools(EffectToolItem.BLOOM, EffectToolItem.HALATION, EffectToolItem.STARBURST) + glow)
    add("Фактуры" to tools(EffectToolItem.GLASS, EffectToolItem.PORCELAIN_GLOSS))
    LensOpticsGroup.entries.forEach { group ->
        add(group.label to VintageOpticMode.modesForLensGroup(group).map {
            EffectEntry(EffectToolItem.VINTAGE_OPTICS, it)
        })
    }
    add("Печать" to print)
    add("Видео и экран" to tools(EffectToolItem.VHS_TAPE) + screen)
}

@Composable
internal fun EffectsStudioSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    selected: EffectEntry?,
    onSelect: (EffectEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val catalogState = rememberLazyGridState()
    if (selected != null) {
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
        ) {
            if (selected.mode != null) {
                VintageOpticModeSlider(selected.mode, uiState.params, viewModel, hostView)
            } else {
                EffectInspectorSection(selected.tool, uiState, viewModel, hostView, showHeader = false)
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(138.dp),
        state = catalogState,
        modifier = modifier.testTag("effects_catalog"),
        contentPadding = PaddingValues(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        effectCatalog.forEachIndexed { index, (title, entries) ->
            item(key = title, span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    title, Modifier.padding(top = if (index == 0) 0.dp else 10.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleSmall, color = TextSecondary
                )
            }
            items(entries, key = { it.id }) { entry ->
                val enabled = uiState.params.isEffectEnabled(entry.tool)
                val active = enabled && entry.isActive(uiState.params)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clip(FortnoxShapes.InnerTile)
                        .background(if (active) ControlSelectedCard else ControlSubtle)
                        .testTag("open_effect_${entry.id}")
                        .semantics {
                            stateDescription = when {
                                !enabled -> "Отключено в правках"
                                active -> "Применено"
                                else -> "Не применено"
                            }
                        }
                        .clickable(role = Role.Button) {
                            FortnoxHaptics.apertureDetent(hostView)
                            onSelect(entry)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.mode == null) EffectSymbol(entry.tool, TextSecondary)
                    Text(
                        entry.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) TextPrimary else TextMuted
                    )
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = TextMuted)
                }
            }
        }
    }
}

@Composable
internal fun EffectSectionHeader(
    label: String,
    active: Boolean,
    resetTag: String,
    tool: EffectToolItem? = null,
    showTitle: Boolean = true,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing)
    ) {
        if (showTitle) {
            if (tool != null) EffectSymbol(tool, TextSecondary)
            Text(
                label, Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleSmall, color = TextPrimary
            )
        } else {
            Box(Modifier.weight(1f))
        }
        LiquidGlassResetButton(
            label = "Сброс",
            contentDescription = "Сбросить: $label",
            isActive = active,
            testTag = resetTag,
            compact = showTitle,
            quiet = true,
            onClick = onReset
        )
    }
}

@Composable
private fun EffectInspectorSection(
    tool: EffectToolItem,
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    showHeader: Boolean = true
) {
    val params = uiState.params
    val tagSuffix = tool.name.lowercase(Locale.US)
    Column(
        modifier = Modifier.fillMaxWidth().testTag("effect_inspector_$tagSuffix"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
    ) {
        if (showHeader) EffectSectionHeader(
            label = tool.label,
            active = params.isEffectActive(tool),
            resetTag = "reset_single_effect_$tagSuffix",
            tool = tool,
            showTitle = false
        ) {
            FortnoxHaptics.heavyReset(hostView)
            viewModel.resetSingleEffect(tool)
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
internal fun EffectSymbol(tool: EffectToolItem, tint: Color = TextPrimary) {
    when (tool) {
        EffectToolItem.VIGNETTE -> Canvas(Modifier.size(16.dp)) {
            val unit = size.minDimension / 16f
            val corner = CornerRadius(2 * unit)
            val frame = Size(14 * unit, 12 * unit)
            val origin = Offset(unit, 2 * unit)
            drawRoundRect(tint.copy(alpha = 0.46f), origin, frame, corner)
            drawOval(tint, Offset(4 * unit, 4 * unit), Size(8 * unit, 8 * unit))
        }
        EffectToolItem.VINTAGE_OPTICS -> Canvas(Modifier.size(16.dp)) {
            val unit = size.minDimension / 16f
            drawCircle(tint, 6 * unit, style = Stroke(1.4f * unit))
            drawCircle(tint, 3 * unit, style = Stroke(unit))
            drawCircle(tint, unit, Offset(7 * unit, 7 * unit))
        }
        EffectToolItem.VHS_TAPE -> Canvas(Modifier.size(16.dp)) {
            val unit = size.minDimension / 16f
            drawRoundRect(
                tint, Offset(1.5f * unit, 3 * unit), Size(13 * unit, 10 * unit),
                CornerRadius(unit), style = Stroke(unit)
            )
            for (x in listOf(4f, 8f, 12f)) {
                drawCircle(tint, 0.8f * unit, Offset(x * unit, 5.5f * unit))
                drawCircle(tint, 0.8f * unit, Offset(x * unit, 10.5f * unit))
            }
        }
        EffectToolItem.BLOOM, EffectToolItem.HALATION, EffectToolItem.STARBURST -> GlowEffectSymbol(tool, tint)
        else -> {
            val icon = when (tool) {
                EffectToolItem.GLASS -> Icons.Rounded.WaterDrop
                EffectToolItem.PORCELAIN_GLOSS -> Icons.Rounded.Lens
                EffectToolItem.GRAIN -> Icons.Rounded.Grain
                EffectToolItem.LAB_PRINT -> Icons.Rounded.Print
                EffectToolItem.LIGHT_LEAK -> Icons.Rounded.WbSunny
                else -> return
            }
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun GlowEffectSymbol(tool: EffectToolItem, tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val unit = size.minDimension / 16f
        when (tool) {
            EffectToolItem.BLOOM -> {
                drawCircle(tint.copy(alpha = 0.24f), 7 * unit)
                drawCircle(tint.copy(alpha = 0.50f), 4.8f * unit)
                drawCircle(tint, 2.4f * unit)
            }
            EffectToolItem.HALATION -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(3 * unit, 3 * unit),
                    size = Size(10 * unit, 10 * unit),
                    cornerRadius = CornerRadius(2 * unit),
                    style = Stroke(unit)
                )
                drawLine(tint, Offset(6 * unit, 5 * unit), Offset(6 * unit, 11 * unit), 2 * unit)
            }
            EffectToolItem.STARBURST -> {
                val points = listOf(Offset(8f, 0f), Offset(9.5f, 6.5f), Offset(16f, 8f),
                    Offset(9.5f, 9.5f), Offset(8f, 16f), Offset(6.5f, 9.5f),
                    Offset(0f, 8f), Offset(6.5f, 6.5f))
                drawPath(Path().apply {
                    moveTo(8 * unit, 0f)
                    points.drop(1).forEach { lineTo(it.x * unit, it.y * unit) }
                    close()
                }, tint)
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
    onOpenTab: (LabControlTab) -> Unit,
    presets: List<FilmPreset>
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
                    EffectInspectorSection(selectedEffect, uiState, viewModel, hostView)
                }
            }
        }
        return
    }

    val tools = EffectToolItem.entries.filter { params.isEffectActive(it) || !params.isEffectEnabled(it) }
    val activeId = uiState.activePresetId.takeUnless { it == "bypass_raw" } ?: uiState.activeFilterId
    val lookName = remember(activeId, presets, uiState.userRecipes) {
        if (activeId == "bypass_raw") null
        else (uiState.userRecipes.firstOrNull { it.id == activeId }
            ?: presets.firstOrNull { it.id == activeId })?.name
    }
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
    ) {
        if (tools.isEmpty() && editedTabs.isEmpty()) {
            item {
                Text(
                    "Правок пока нет",
                    modifier = Modifier.padding(vertical = FortnoxGlassMetrics.GroupGap),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        editedTabs.forEachIndexed { index, tab ->
            item(tab.name) {
                AppliedEditRow(
                    tab.title, onOpen = { onOpenTab(tab) },
                    detail = lookName.takeIf { tab == LabControlTab.FILTERS }
                ) { tint ->
                    val icon = when (tab) {
                        LabControlTab.FILTERS -> FiltersTriRingIcon
                        LabControlTab.LIGHT -> Icons.Rounded.WbSunny
                        LabControlTab.COLOR -> Icons.Rounded.WaterDrop
                        LabControlTab.GEOMETRY -> Icons.Rounded.Crop
                        LabControlTab.EFFECTS -> error("Effects are listed individually")
                    }
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
                if (index < editedTabs.lastIndex) AppliedEditDivider()
            }
        }
        if (tools.isNotEmpty() && editedTabs.isNotEmpty()) {
            item("effects_heading") {
                Text(
                    "Эффекты",
                    modifier = Modifier
                        .padding(top = FortnoxGlassMetrics.GroupGap, bottom = FortnoxGlassMetrics.ControlGap)
                        .semantics { heading() },
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        tools.forEachIndexed { index, tool ->
            item(tool.name) {
                val enabled = params.isEffectEnabled(tool)
                AppliedEditRow(tool.label, onOpen = { onSelectEffect(tool) }, onToggle = {
                    FortnoxHaptics.apertureDetent(hostView)
                    viewModel.toggleAppliedEffect(tool)
                }, effectEnabled = enabled) { tint ->
                    EffectSymbol(tool, tint)
                }
                if (index < tools.lastIndex) AppliedEditDivider()
            }
        }
    }
}

@Composable
private fun AppliedEditRow(
    label: String,
    onOpen: () -> Unit,
    onToggle: ((Boolean) -> Unit)? = null,
    effectEnabled: Boolean = false,
    detail: String? = null,
    icon: @Composable (Color) -> Unit
) {
    val muted = onToggle != null && !effectEnabled
    val ink by animateColorAsState(
        if (muted) TextMuted else TextPrimary, tween(140), label = "edit_ink"
    )
    val iconFill by animateColorAsState(
        if (effectEnabled) ControlSelectedCard else ControlSelectedCard.copy(alpha = 0f),
        tween(140), label = "edit_icon_fill"
    )
    val iconSlot: @Composable () -> Unit = {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(28.dp).background(iconFill, CircleShape),
                contentAlignment = Alignment.Center
            ) { icon(if (onToggle == null) TextSecondary else ink) }
        }
    }
    val openModifier = Modifier.clickable(role = Role.Button, onClick = onOpen)
    Row(
        modifier = Modifier.fillMaxWidth().then(if (onToggle == null) openModifier else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onToggle == null) {
            iconSlot()
        } else {
            Box(
                Modifier.semantics {
                    contentDescription = label
                    stateDescription = if (effectEnabled) "Включён" else "Выключен"
                }.toggleable(value = effectEnabled, role = Role.Switch, onValueChange = onToggle)
            ) { iconSlot() }
        }
        Row(
            modifier = Modifier.weight(1f)
                .then(if (onToggle != null) openModifier else Modifier)
                .heightIn(min = 44.dp)
                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label, Modifier.weight(1f, fill = detail == null),
                color = ink, style = MaterialTheme.typography.bodyMedium
            )
            if (detail != null) {
                Text(
                    detail, Modifier.weight(1.6f), color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AppliedEditDivider() {
    HorizontalDivider(Modifier.padding(start = 48.dp), color = HairlineSubtle)
}
