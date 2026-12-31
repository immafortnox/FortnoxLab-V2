package com.example.ui

import android.view.View
import androidx.compose.material.icons.rounded.PanoramaWideAngle
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import com.example.BandSlot
import com.example.FortnoxParams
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
    val label get() = when (mode) {
        VintageOpticMode.SPLIT_PRISM -> "Двойное преломление"
        VintageOpticMode.CAUSTIC -> "Блики воды"
        VintageOpticMode.HELIOS_SWIRL -> "Вихревое боке"
        VintageOpticMode.Y2K_LCD -> "ЖК-экран"
        else -> mode?.label ?: tool.label
    }
    val id get() = (mode?.name ?: tool.name).lowercase(Locale.US)

    fun isActive(params: FortnoxParams) =
        if (mode == null) params.isEffectActive(tool) else params.isVintageOpticActive(mode)
}

private fun optic(mode: VintageOpticMode) = EffectEntry(
    if (mode.isLabPrint) EffectToolItem.LAB_PRINT else EffectToolItem.VINTAGE_OPTICS, mode
)

private fun tools(vararg items: EffectToolItem) = items.map { EffectEntry(it) }
private fun optics(vararg modes: VintageOpticMode) = modes.map(::optic)

// One catalog row, independent settings and undo history for each layer.
private data class Studio(val title: String, val labels: List<String>, val layers: List<EffectEntry>)
private val studios = listOf(
    Studio("Свечение", listOf("Мягкий свет", "Ореол"),
        tools(EffectToolItem.BLOOM, EffectToolItem.HALATION)),
    Studio("Световые блики", listOf("Анаморфот", "Стекло", "Луч", "Корона"),
        optics(VintageOpticMode.ANAMORPHIC, VintageOpticMode.GLASS_STREAK,
            VintageOpticMode.PLUME, VintageOpticMode.EDGE_CORONA)),
    Studio("Движение", listOf("Шлейф", "Смаз", "Радиал", "Повтор"),
        optics(VintageOpticMode.SHUTTER_TRAIL, VintageOpticMode.ICM_SHUTTER,
            VintageOpticMode.RADIAL_ZOOM, VintageOpticMode.STEP_GHOST)),
    Studio("Призмы", listOf("Сон", "Боковая", "Эхо", "Ореол", "Спектр"),
        optics(VintageOpticMode.DREAMCORE_PRISM, VintageOpticMode.PRISM_EDGE,
            VintageOpticMode.FRACTAL_ECHO, VintageOpticMode.HALO_PRISM, VintageOpticMode.SPECTRAL_PRISM)),
    Studio("Хроматика", listOf("Дисперсия", "Цветная кайма"),
        optics(VintageOpticMode.CHROMATIC, VintageOpticMode.SPECTRAL_FRINGE)),
    Studio("Мягкий фокус", listOf("Вуаль", "Шёлк"),
        optics(VintageOpticMode.VASELINE_GLOW, VintageOpticMode.SILK_NET)),
    Studio("Фотопроцессы", listOf("Автохром", "Гидротип", "Коллодий", "Платина", "Серебро"),
        optics(VintageOpticMode.AUTOCHROME, VintageOpticMode.DYE_TRANSFER, VintageOpticMode.COLLODION,
            VintageOpticMode.PLATINUM, VintageOpticMode.BLEACH_BYPASS)),
    Studio("Цифровой экран", listOf("Пиксели", "ЖК-экран", "ЭЛТ"),
        optics(VintageOpticMode.RETRO_PIXEL, VintageOpticMode.Y2K_LCD, VintageOpticMode.CRT_MONITOR))
)

private val studioByLayer = studios.flatMap { studio -> studio.layers.map { it to studio } }.toMap()
private fun EffectEntry.studio() = studioByLayer[this]
internal val EffectEntry.inspectorTitle: String get() = studio()?.title ?: label
internal fun EffectEntry.catalogLayers() = studio()?.layers ?: listOf(this)
private fun EffectEntry.enabledLayer(params: FortnoxParams) = isActive(params) && params.isEffectEnabled(tool)

private val effectCatalog = listOf(
    "Свет" to tools(EffectToolItem.BLOOM, EffectToolItem.GLOW, EffectToolItem.VIGNETTE,
        EffectToolItem.STARBURST, EffectToolItem.LIGHT_LEAK) +
        optics(VintageOpticMode.ANAMORPHIC, VintageOpticMode.CCD_FLASH),
    "Цвет" to tools(EffectToolItem.INFRARED, EffectToolItem.INTERFERENCE,
        EffectToolItem.FLUORESCENCE, EffectToolItem.SPECTRAL_MASKS, EffectToolItem.CHEMICAL_BATH),
    "Оптика" to tools(EffectToolItem.GLASS, EffectToolItem.PORCELAIN_GLOSS) +
        optics(VintageOpticMode.HELIOS_SWIRL, VintageOpticMode.SHUTTER_TRAIL,
            VintageOpticMode.DREAMCORE_PRISM, VintageOpticMode.CAUSTIC,
            VintageOpticMode.SPLIT_PRISM, VintageOpticMode.FISHEYE,
            VintageOpticMode.CHROMATIC, VintageOpticMode.VASELINE_GLOW),
    "Ретро" to tools(EffectToolItem.GRAIN, EffectToolItem.VHS_TAPE) +
        optics(VintageOpticMode.ZINE_COPY, VintageOpticMode.OFFSET_SCREEN, VintageOpticMode.RISOGRAPH,
            VintageOpticMode.CONTACT_PRINT, VintageOpticMode.AUTOCHROME, VintageOpticMode.TELECINE_PRINT,
            VintageOpticMode.RETRO_PIXEL, VintageOpticMode.SABATTIER)
)

// Visibility is independent of the current recipe. Resetting a layer never moves the list.
internal fun catalogEntries(group: Int) = effectCatalog[group].second

@Composable
internal fun EffectDetails(id: String, changed: Boolean, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(id) { androidx.compose.runtime.mutableStateOf(false) }
    LiquidGlassChip(if (expanded) "Свернуть" else "Тонкая настройка",
        onClick = { expanded = !expanded }, isActive = changed, testTag = "details_$id")
    if (expanded) content()
}

@Composable
private fun CatalogSymbol(entry: EffectEntry, tint: Color) {
    val icon = when (entry.mode) {
        VintageOpticMode.ANAMORPHIC -> Icons.Rounded.PanoramaWideAngle
        VintageOpticMode.FISHEYE -> Icons.Rounded.CameraAlt
        VintageOpticMode.HELIOS_SWIRL -> Icons.Rounded.BlurCircular
        VintageOpticMode.CHROMATIC -> Icons.Rounded.FilterBAndW
        VintageOpticMode.SPECTRAL_FRINGE -> Icons.Rounded.Gradient
        VintageOpticMode.VASELINE_GLOW -> Icons.Rounded.BlurOn
        VintageOpticMode.SILK_NET -> Icons.Rounded.GridOn
        VintageOpticMode.CCD_FLASH -> Icons.Rounded.FlashOn
        VintageOpticMode.PRISM_EDGE -> Icons.Rounded.Flare
        VintageOpticMode.FRACTAL_ECHO -> Icons.Rounded.ContentCopy
        VintageOpticMode.SPLIT_PRISM -> Icons.Rounded.VerticalSplit
        VintageOpticMode.HALO_PRISM -> Icons.Rounded.DonutLarge
        VintageOpticMode.SPECTRAL_PRISM -> Icons.Rounded.FilterVintage
        VintageOpticMode.DREAMCORE_PRISM -> Icons.Rounded.AutoAwesome
        VintageOpticMode.RADIAL_ZOOM -> Icons.Rounded.ZoomIn
        VintageOpticMode.SHUTTER_TRAIL -> Icons.AutoMirrored.Rounded.TrendingUp
        VintageOpticMode.ICM_SHUTTER -> Icons.Rounded.Waves
        VintageOpticMode.OFFSET_SCREEN -> Icons.Rounded.ViewModule
        VintageOpticMode.ZINE_COPY -> Icons.Rounded.FileCopy
        VintageOpticMode.TELECINE_PRINT -> Icons.Rounded.Movie
        VintageOpticMode.EDGE_CORONA -> Icons.Rounded.Tonality
        VintageOpticMode.RETRO_PIXEL -> Icons.Rounded.Apps
        VintageOpticMode.CRT_MONITOR -> Icons.Rounded.Tv
        VintageOpticMode.Y2K_LCD -> Icons.Rounded.Grid4x4
        VintageOpticMode.RISOGRAPH -> Icons.Rounded.ContentCopy
        VintageOpticMode.STEP_GHOST -> Icons.Rounded.ContentCopy
        VintageOpticMode.GLASS_STREAK -> Icons.Rounded.VerticalSplit
        VintageOpticMode.CAUSTIC -> Icons.Rounded.Waves
        VintageOpticMode.PLUME -> Icons.Rounded.Flare
        VintageOpticMode.CONTACT_PRINT -> Icons.Rounded.FilterBAndW
        VintageOpticMode.BLEACH_BYPASS -> Icons.Rounded.Tonality
        VintageOpticMode.SABATTIER -> Icons.Rounded.Gradient
        VintageOpticMode.PLATINUM -> Icons.Rounded.FilterVintage
        VintageOpticMode.AUTOCHROME -> Icons.Rounded.BlurOn
        VintageOpticMode.COLLODION -> Icons.Rounded.CameraAlt
        VintageOpticMode.DYE_TRANSFER -> Icons.Rounded.VerticalSplit
        else -> null
    }
    if (icon == null) EffectSymbol(entry.tool, tint)
    else Icon(icon, null, Modifier.size(18.dp), tint = tint)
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
    var group by rememberSaveable { mutableIntStateOf(0) }
    val positions = effectCatalog.map { key(it.first) { rememberLazyListState() } }
    val inspectorStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    if (selected != null) {
        Column(
            modifier,
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
        ) {
            selected.studio()?.let { studio ->
                GlassSegments(studio.labels, studio.layers.indexOf(selected)) { index, slot ->
                    val layer = studio.layers[index]
                    LiquidGlassChip(studio.labels[index], selected == layer, modifier = slot,
                        testTag = "layer_${layer.id}", segment = true,
                        isActive = layer.enabledLayer(uiState.params), onClick = { onSelect(layer) })
                }
            }
            // Keep the layer selector visible. Only restore this layer's controls and scroll.
            inspectorStates.SaveableStateProvider(selected.id) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
                ) {
                    DisabledEffectControl(selected.tool, uiState.params, viewModel)
                    if (selected.mode != null) {
                        VintageOpticModeSlider(selected.mode, uiState.params, viewModel, hostView)
                    } else {
                        EffectInspectorSection(selected.tool, uiState, viewModel, hostView)
                    }
                }
            }
        }
        return
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GlassSegments(effectCatalog.map { it.first }, group, stripTestTag = "effects_tools_strip") { index, slot ->
            LiquidGlassChip(
                label = effectCatalog[index].first,
                isSelected = group == index,
                segment = true,
                modifier = slot,
                isActive = catalogEntries(index).any {
                    it.studio()?.layers?.any { layer -> layer.enabledLayer(uiState.params) } ?: it.enabledLayer(uiState.params)
                },
                onClick = {
                    if (group != index) FortnoxHaptics.apertureDetent(hostView)
                    group = index
                }
            )
        }
        LazyColumn(
            state = positions[group],
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("effects_catalog"),
            contentPadding = PaddingValues(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
        ) {
            items(catalogEntries(group), key = { it.id }) { root ->
                val studio = root.studio()
                val layers = studio?.layers.orEmpty()
                val entry = layers.firstOrNull { it.enabledLayer(uiState.params) }
                    ?: layers.firstOrNull { it.isActive(uiState.params) } ?: root
                val enabled = uiState.params.isEffectEnabled(entry.tool)
                val active = enabled && entry.isActive(uiState.params)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = FortnoxGlassMetrics.CatalogRowHeight)
                        .clip(FortnoxShapes.Card)
                        .background(if (active) ControlSelectedCard else ControlSubtle)
                        .testTag("open_effect_${root.id}")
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
                        .padding(horizontal = FortnoxGlassMetrics.CatalogRowInset, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        CatalogSymbol(entry, if (active) TextPrimary else TextSecondary)
                    }
                    Text(
                        entry.inspectorTitle, modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) TextPrimary else TextMuted
                    )
                    if (active) {
                        val count = layers.count { it.enabledLayer(uiState.params) }
                        val amount = when {
                            count >= 5 -> "$count слоёв"
                            count > 1 -> "$count слоя"
                            entry.mode != null -> uiState.params.vintageOpticBadgeText(entry.mode)
                            else -> uiState.params.effectBadgeText(entry.tool)
                        }
                        Text(amount, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun DisabledEffectControl(tool: EffectToolItem, params: FortnoxParams, viewModel: FortnoxViewModel) {
    if (params.isEffectEnabled(tool)) return
    HorizontalGlassStrip {
        LiquidGlassChip(
            label = "Включить: ${tool.label}",
            onClick = { viewModel.toggleAppliedEffect(tool) }
        )
    }
}

@Composable
internal fun EffectSectionHeader(
    label: String,
    active: Boolean,
    resetTag: String,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing)
    ) {
        Text(
            label, Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleSmall, color = TextPrimary
        )
        LiquidGlassResetButton(
            label = "Сброс",
            contentDescription = "Сбросить: $label",
            isActive = active,
            testTag = resetTag,
            compact = true,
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
    hostView: View
) {
    val params = uiState.params
    val tagSuffix = tool.name.lowercase(Locale.US)
    Column(
        modifier = Modifier.fillMaxWidth().testTag("effect_inspector_$tagSuffix"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
    ) {
        when (tool) {
            EffectToolItem.GLASS -> GlassEffectInspector(params, viewModel, hostView, uiState.activePresetId)
            EffectToolItem.HALATION -> HalationEffectInspector(params, viewModel, hostView, uiState.activePresetId)
            EffectToolItem.BLOOM -> BloomEffectInspector(params, viewModel, hostView, uiState.activePresetId)
            EffectToolItem.PORCELAIN_GLOSS -> PorcelainGlossEffectInspector(params, viewModel, hostView, uiState.activePresetId)
            EffectToolItem.STARBURST -> StarburstEffectInspector(params, viewModel, hostView, uiState.activePresetId)
            EffectToolItem.LIGHT_LEAK -> LightLeakEffectInspector(params, viewModel, hostView)
            EffectToolItem.SPECTRAL_MASKS -> {
                BandInspector(BandSlot.A, params.editorial, viewModel, hostView)
                BandInspector(BandSlot.B, params.editorial, viewModel, hostView)
            }
            EffectToolItem.FLUORESCENCE -> BandInspector(BandSlot.UV, params.editorial, viewModel, hostView)
            EffectToolItem.CURVE,
            EffectToolItem.INFRARED,
            EffectToolItem.PALETTE,
            EffectToolItem.INTERFERENCE,
            EffectToolItem.TRAIL,
            EffectToolItem.ASTIGMATISM,
            EffectToolItem.GRADIENT, EffectToolItem.GLOW -> LabInspector(tool.lab!!, params.editorial.lab, viewModel, hostView)
            EffectToolItem.CHEMICAL_BATH -> ChemicalInspector(params.editorial.chemicalBath, viewModel, hostView)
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
                EffectToolItem.SPECTRAL_MASKS -> Icons.Rounded.Gradient
                EffectToolItem.FLUORESCENCE -> Icons.Rounded.Flare
                EffectToolItem.CURVE -> Icons.Rounded.Gradient
                EffectToolItem.INFRARED -> Icons.Rounded.FilterBAndW
                EffectToolItem.PALETTE -> Icons.Rounded.Tonality
                EffectToolItem.INTERFERENCE -> Icons.Rounded.BlurCircular
                EffectToolItem.TRAIL -> Icons.Rounded.PanoramaWideAngle
                EffectToolItem.ASTIGMATISM -> Icons.Rounded.Flare
                EffectToolItem.GRADIENT -> Icons.Rounded.Gradient
                EffectToolItem.GLOW -> Icons.Rounded.Flare
                EffectToolItem.CHEMICAL_BATH -> Icons.Rounded.BlurOn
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
    trailingAction: (@Composable () -> Unit)? = null,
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
        trailingAction?.invoke()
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
        // Keep tools in place when their intensity crosses zero during a drag.
        val initialParams = remember(selectedEffect) { params }
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.GroupGap)
        ) {
            if (!params.isEffectEnabled(selectedEffect)) {
                item("enable") { DisabledEffectControl(selectedEffect, params, viewModel) }
            }
            when (selectedEffect) {
                EffectToolItem.VINTAGE_OPTICS -> vintageOpticsItems(uiState, viewModel, hostView, initialParams)
                EffectToolItem.LAB_PRINT -> labPrintItems(uiState, viewModel, hostView, initialParams)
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
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = ink, style = MaterialTheme.typography.bodyMedium)
                if (detail != null) {
                    Text(
                        detail, Modifier.weight(1f), color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
