package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.FilmPreset
import com.example.FilterApplyMode
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.PresetCategory
import com.example.R
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioTrough
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Полоса категорий каталога пресетов (Все, Избранное, Мои, Цвет, Кино, Спектр)
 * и встроенная пилюля поиска без нагромождения дополнительных рядов.
 */
@Composable
internal fun PresetCategoryStrip(
    selectedCategory: PresetCategory,
    favoritesCount: Int,
    recipesCount: Int,
    archivedCount: Int,
    isSearchVisible: Boolean,
    searchQuery: String,
    searchResultsCount: Int,
    hostView: View,
    onSelectCategory: (PresetCategory) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenArchive: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(FortnoxGlassMetrics.StripHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val catScrollState = rememberScrollState()
            EdgeFadedStripContainer(
                modifier = Modifier
                    .weight(1f)
                    .height(FortnoxGlassMetrics.StripHeight),
                scrollState = catScrollState,
                alwaysFadeRight = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(catScrollState)
                        .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PresetCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        val tag = "category_${cat.name.lowercase(Locale.US)}"
                        val chipLabel = when (cat) {
                            PresetCategory.FAVORITES -> if (favoritesCount > 0) "Избранное · $favoritesCount" else "Избранное"
                            PresetCategory.RECIPES -> if (recipesCount > 0) "Мои · $recipesCount" else "Мои"
                            else -> cat.label
                        }
                        LiquidGlassChip(
                            label = chipLabel,
                            isSelected = selected,
                            horizontalPadding = 11.dp,
                            testTag = tag,
                            onClick = {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectCategory(cat)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Inventory2,
                    contentDescription = stringResource(R.string.archive_title),
                    isActive = archivedCount > 0,
                    testTag = "catalog_archive_button",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenArchive()
                    }
                )

                val searchActive = isSearchVisible || searchQuery.isNotBlank()
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Поиск пресетов",
                    isActive = searchActive,
                    testTag = "search_presets_toggle",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleSearch()
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isSearchVisible,
            enter = fadeIn(tween(140)) + expandVertically(animationSpec = FortnoxMotion.sizeSpring()),
            exit = fadeOut(tween(100)) + shrinkVertically(animationSpec = FortnoxMotion.sizeSpring()),
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.StripHorizontalPadding)
        ) {
            val searchShape = FortnoxShapes.Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(searchShape)
                    .background(StudioTrough)
                    .border(
                        width = 0.85.dp,
                        color = if (searchQuery.isNotEmpty()) HairlineStrong else HairlineSubtle,
                        shape = searchShape
                    )
                    .padding(start = 13.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Поиск по названию, характеру или коду…",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(StudioAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_search_input")
                    )
                }
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.7f, animationSpec = FortnoxMotion.pillSpring()),
                    exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.7f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$searchResultsCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary,
                            modifier = Modifier
                                .clip(FortnoxShapes.Pill)
                                .background(ControlActive)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                        val clearInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = clearInteraction, pressedScale = 0.88f)
                                .width(44.dp)
                    .fillMaxHeight()
                                .clip(CircleShape)
                                .testTag("clear_preset_search_button")
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSearchQueryChange("")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить поиск",
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Переключатель режима применения пресета: «+ Эффекты» / «Только цвет».
 * Использует концентрические радиусы SegmentedTrack (14.dp) / SegmentedThumb (11.dp).
 */
@Composable
internal fun FilterApplyModeBar(
    applyMode: FilterApplyMode,
    hostView: View,
    onSelectMode: (FilterApplyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = FilterApplyMode.entries
    LiquidGlassSegmentedRow(
        tabs = modes.map { it.label },
        selectedIndex = modes.indexOf(applyMode),
        tagPrefix = "filter_mode",
        itemTestTags = modes.map {
            if (it == FilterApplyMode.WITH_EFFECTS) "filter_mode_with_effects" else "filter_mode_color_only"
        },
        hostView = hostView,
        onSelect = { onSelectMode(modes[it]) },
        modifier = modifier.testTag("filter_apply_mode_toggle")
    )
}

@Composable
internal fun FilterSettings(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        FilterApplyModeBar(uiState.filterApplyMode, hostView, viewModel::setFilterApplyMode)
        StudioParameterSlider(
            label = stringResource(R.string.param_filter_intensity),
            value = uiState.params.filterIntensity,
            defaultValue = 1.0f,
            valueRange = 0.00f..1.25f,
            formattedValue = "${(uiState.params.filterIntensity * 100).roundToInt()}%",
            accentColor = StudioAccent,
            testTag = "slider_filter_intensity",
            hostView = hostView,
            valueWidth = 54.dp,
            trackOnSeparateLine = true,
            onValueChange = viewModel::updateFilterIntensity
        )
        StudioParameterSlider(
            label = stringResource(R.string.param_fx_push_process),
            value = uiState.params.pushProcess,
            defaultValue = 0.0f,
            valueRange = -1.00f..2.00f,
            formattedValue = String.format(Locale.US, "%+.1f ст.", uiState.params.pushProcess),
            accentColor = StudioAccent,
            testTag = "slider_filter_push_pull",
            hostView = hostView,
            valueWidth = 54.dp,
            trackOnSeparateLine = true,
            onValueChange = viewModel::updatePushProcess
        )
    }
}

@Composable
internal fun PresetList(
    listState: LazyListState,
    visiblePresets: List<FilmPreset>,
    uiState: FortnoxUiState,
    hostView: View,
    onSelectPreset: (FilmPreset) -> Unit,
    onLongPressPreset: (FilmPreset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeId = uiState.activePresetId.takeUnless { it == "bypass_raw" } ?: uiState.activeFilterId
    LazyColumn(
        state = listState,
        modifier = modifier.testTag("presets_vertical_list"),
        contentPadding = PaddingValues(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (visiblePresets.isEmpty()) {
            val searching = uiState.presetSearchQuery.isNotBlank()
            item(key = "presets_empty_state") {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            searching -> "Ничего не найдено"
                            uiState.selectedPresetCategory == PresetCategory.FAVORITES -> "Избранных профилей пока нет"
                            uiState.selectedPresetCategory == PresetCategory.RECIPES -> "Сохранённых пресетов пока нет"
                            else -> "В этой группе пока нет пресетов"
                        },
                        modifier = Modifier.weight(1f),
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (searching) {
                        LiquidGlassChip(label = "Сбросить", isSelected = true, onClick = onClearSearch)
                    }
                }
            }
        }
        items(visiblePresets, key = { it.id }, contentType = { "preset" }) { preset ->
            PresetListRow(
                preset = preset,
                isSelected = activeId == preset.id,
                isFavorite = preset.id in uiState.favoritePresetIds,
                hostView = hostView,
                onSelectItem = onSelectPreset,
                onLongPressItem = onLongPressPreset,
                onToggleFavorite = onToggleFavorite,
                onRenameRecipe = onRenameRecipe
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetListRow(
    preset: FilmPreset,
    isSelected: Boolean,
    isFavorite: Boolean,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit
) {
    val cardShape = FortnoxShapes.Card
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) ControlSelectedCard else ControlSubtle,
        animationSpec = tween(140),
        label = "preset_card_bg"
    )
    val cardRimColor by animateColorAsState(
        targetValue = if (isSelected) HairlineStrong else HairlineSubtle,
        animationSpec = tween(140),
        label = "preset_card_rim"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = 0.85.dp,
                color = cardRimColor,
                shape = cardShape
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("filter_${preset.id}")
                .semantics { selected = isSelected }
                .combinedClickable(
                    interactionSource = cardInteraction,
                    indication = LocalIndication.current,
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onSelectItem(preset)
                    },
                    onLongClick = if (preset.id != "bypass_raw") {
                        {
                            hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onLongPressItem(preset)
                        }
                    } else {
                        null
                    }
                )
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PresetMoodIndicator(
                preset = preset,
                isSelected = isSelected,
                size = 10.dp,
                showSelectedHalo = false
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = preset.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.6.sp,
                    lineHeight = 15.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.width(26.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (isSelected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (preset.isUserRecipe) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .testTag("rename_recipe_${preset.id}")
                    .clickable {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRenameRecipe(preset)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Изменить пресет",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (preset.id != "bypass_raw") {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .testTag("favorite_toggle_${preset.id}")
                    .clickable {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleFavorite(preset.id)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (isFavorite) StudioAccent else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
