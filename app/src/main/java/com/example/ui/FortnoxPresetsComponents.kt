package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.FilmPreset
import com.example.FilterApplyMode
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.PresetCategory
import com.example.R
import com.example.SpectrumSubTag
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlIdle
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSelectedInk
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.HairlineMedium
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
 * и компактная кнопка поиска без дублирования выпадающих меню и чипов архива.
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
    isCatalogExpanded: Boolean,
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
                if (isCatalogExpanded) {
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
                }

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
            val searchShape = remember { RoundedCornerShape(12.dp) }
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
                    .padding(start = 12.dp, end = 6.dp),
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
                                .clip(RoundedCornerShape(6.dp))
                                .background(ControlActive)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        val clearInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = clearInteraction, pressedScale = 0.88f)
                                .size(28.dp)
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
 * Однорядная панель подкатегорий спектра — всегда закреплена над лентой / сеткой,
 * а не спрятана сбоку внутри скролла пресетов.
 */
@Composable
internal fun SpectrumSubTagFlatStrip(
    selectedSubTag: SpectrumSubTag,
    hostView: View,
    onSelectSubTag: (SpectrumSubTag) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = FortnoxGlassMetrics.ContentHorizontalPadding
) {
    HorizontalGlassStrip(
        modifier = modifier,
        stripTestTag = "spectrum_subtag_strip",
        horizontalPadding = horizontalPadding,
        spacing = 6.dp
    ) {
        SpectrumSubTag.entries.forEach { tag ->
            LiquidGlassChip(
                label = tag.label,
                isSelected = selectedSubTag == tag,
                horizontalPadding = 10.dp,
                testTag = "spectrum_subtag_${tag.name.lowercase(Locale.US)}",
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    onSelectSubTag(tag)
                }
            )
        }
    }
}

/**
 * Переключатель режима применения пресета: «С эффектами» / «Только цвет».
 */
@Composable
internal fun FilterApplyModeBar(
    applyMode: FilterApplyMode,
    hostView: View,
    onSelectMode: (FilterApplyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val compactH = FortnoxGlassMetrics.compactHeight
    val segmentHeight = if (compactH) 26.dp else 28.dp
    val modes = FilterApplyMode.entries
    val selectedModeIndex = modes.indexOf(applyMode).coerceAtLeast(0)
    val gap = 3.dp
    val containerShape = remember { RoundedCornerShape(10.dp) }
    val thumbShape = remember { RoundedCornerShape(8.dp) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(segmentHeight + 6.dp)
            .clip(containerShape)
            .background(StudioTrough)
            .border(0.85.dp, HairlineSubtle, containerShape)
            .testTag("filter_apply_mode_toggle")
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val segWidth = ((maxWidth - gap * (modes.size - 1)) / modes.size).coerceAtLeast(0.dp)
        val pillOffsetDp by animateDpAsState(
            targetValue = (segWidth + gap) * selectedModeIndex,
            animationSpec = FortnoxMotion.pillSpring(),
            label = "apply_mode_pill_x"
        )
        if (segWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(x = pillOffsetDp)
                    .width(segWidth)
                    .height(segmentHeight)
                    .clip(thumbShape)
                    .background(ControlActive)
                    .border(0.85.dp, HairlineMedium, thumbShape)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            modes.forEach { mode ->
                val selected = applyMode == mode
                val tag = if (mode == FilterApplyMode.WITH_EFFECTS) {
                    "filter_mode_with_effects"
                } else {
                    "filter_mode_color_only"
                }
                val modeInteraction = remember { MutableInteractionSource() }
                val textTint by animateColorAsState(
                    targetValue = if (selected) TextPrimary else TextSecondary,
                    animationSpec = tween(130),
                    label = "apply_mode_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .tactileGlassPress(interactionSource = modeInteraction, pressedScale = 0.97f)
                        .height(segmentHeight)
                        .clip(thumbShape)
                        .testTag(tag)
                        .clickable(
                            interactionSource = modeInteraction,
                            indication = null
                        ) {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectMode(mode)
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = textTint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Основная рабочая область пресетов:
 * — В свёрнутом состоянии: плоский 1-рядный фильтр спектра (если выбран «Спектр»),
 *   чистая горизонтальная лента читаемых карточек, сила фильтра и push/pull, режим применения.
 * — В развёрнутом («Каталог»): полноразмерная адаптивная сетка с подкатегориями и управлением.
 */
@Composable
internal fun FiltersControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    presets: List<FilmPreset>,
    presetStepCounter: Int,
    isCatalogExpanded: Boolean,
    hostView: View,
    onRenameRecipe: (FilmPreset) -> Unit,
    onLongPressPreset: (FilmPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val localContext = LocalContext.current
    val compactH = FortnoxGlassMetrics.compactHeight
    val activeFilmId = if (uiState.activePresetId != "bypass_raw") {
        uiState.activePresetId
    } else {
        uiState.activeFilterId
    }
    val visiblePresets = remember(
        presets,
        uiState.userRecipes,
        uiState.selectedPresetCategory,
        uiState.selectedSpectrumSubTag,
        uiState.favoritePresetIds,
        uiState.archivedPresetIds,
        uiState.presetSearchQuery
    ) {
        viewModel.visiblePresetsFor(uiState)
    }

    if (!isCatalogExpanded) {
        val compactScroll = rememberScrollState()
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compactH) 4.dp else 6.dp)
        ) {
            if (uiState.selectedPresetCategory == PresetCategory.EXPERIMENTAL && !uiState.isPresetSearchVisible) {
                SpectrumSubTagFlatStrip(
                    selectedSubTag = uiState.selectedSpectrumSubTag,
                    hostView = hostView,
                    onSelectSubTag = viewModel::selectSpectrumSubTag
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(compactScroll),
                verticalArrangement = Arrangement.spacedBy(if (compactH) 4.dp else 6.dp)
            ) {
                PresetsCompactHorizontalStrip(
                    filteredPresets = visiblePresets,
                    selectedCategory = uiState.selectedPresetCategory,
                    searchQuery = uiState.presetSearchQuery,
                    activeItemId = activeFilmId,
                    activeFilterIntensity = uiState.params.filterIntensity,
                    favoritePresetIds = uiState.favoritePresetIds,
                    presetStepCounter = presetStepCounter,
                    testTagPrefix = "filter",
                    hostView = hostView,
                    onSelectItem = viewModel::applyFilterOrPreset,
                    onLongPressItem = onLongPressPreset,
                    onRenameRecipe = onRenameRecipe,
                    onClearSearch = { viewModel.updatePresetSearchQuery("") }
                )

                if (!uiState.isPresetSearchVisible) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(if (compactH) 3.dp else 4.dp)
                    ) {
                        StudioParameterSlider(
                            label = stringResource(R.string.param_filter_intensity),
                            value = uiState.params.filterIntensity,
                            defaultValue = 1.0f,
                            valueRange = 0.00f..1.25f,
                            formattedValue = "${(uiState.params.filterIntensity * 100).roundToInt()}%",
                            accentColor = StudioAccent,
                            testTag = "slider_filter_intensity",
                            hostView = hostView,
                            valueWidth = if (compactH) 42.dp else 48.dp,
                            onValueChange = viewModel::updateFilterIntensity
                        )
                        StudioParameterSlider(
                            label = stringResource(R.string.param_fx_push_process),
                            value = uiState.params.pushProcess,
                            defaultValue = 0.0f,
                            valueRange = -1.00f..2.00f,
                            formattedValue = if (compactH) {
                                String.format(Locale.US, "%+.1f", uiState.params.pushProcess)
                            } else {
                                String.format(Locale.US, "%+.1f ст.", uiState.params.pushProcess)
                            },
                            accentColor = StudioAccent,
                            testTag = "slider_filter_push_pull",
                            hostView = hostView,
                            valueWidth = if (compactH) 42.dp else 54.dp,
                            onValueChange = viewModel::updatePushProcess
                        )
                    }
                }
            }

            if (!uiState.isPresetSearchVisible) {
                FilterApplyModeBar(
                    applyMode = uiState.filterApplyMode,
                    hostView = hostView,
                    onSelectMode = viewModel::setFilterApplyMode,
                    modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (uiState.selectedPresetCategory == PresetCategory.EXPERIMENTAL && !uiState.isPresetSearchVisible) {
                SpectrumSubTagFlatStrip(
                    selectedSubTag = uiState.selectedSpectrumSubTag,
                    hostView = hostView,
                    onSelectSubTag = viewModel::selectSpectrumSubTag
                )
            }

            PresetsGridSection(
                filteredPresets = visiblePresets,
                selectedCategory = uiState.selectedPresetCategory,
                searchQuery = uiState.presetSearchQuery,
                activeItemId = activeFilmId,
                favoritePresetIds = uiState.favoritePresetIds,
                presetStepCounter = presetStepCounter,
                testTagPrefix = "filter",
                hostView = hostView,
                onSelectItem = viewModel::applyFilterOrPreset,
                onLongPressItem = onLongPressPreset,
                onToggleFavorite = { presetId ->
                    viewModel.toggleFavoritePreset(presetId, localContext)
                },
                onRenameRecipe = onRenameRecipe,
                onClearSearch = { viewModel.updatePresetSearchQuery("") },
                headerSliders = if (uiState.isPresetSearchVisible) null else ({
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StudioParameterSlider(
                            label = stringResource(R.string.param_filter_intensity),
                            value = uiState.params.filterIntensity,
                            defaultValue = 1.0f,
                            valueRange = 0.00f..1.25f,
                            formattedValue = "${(uiState.params.filterIntensity * 100).roundToInt()}%",
                            accentColor = StudioAccent,
                            testTag = "slider_filter_intensity",
                            hostView = hostView,
                            valueWidth = 48.dp,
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
                            onValueChange = viewModel::updatePushProcess
                        )
                    }
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
            )

            FilterApplyModeBar(
                applyMode = uiState.filterApplyMode,
                hostView = hostView,
                onSelectMode = viewModel::setFilterApplyMode,
                modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PresetsCompactHorizontalStrip(
    filteredPresets: List<FilmPreset>,
    selectedCategory: PresetCategory,
    searchQuery: String,
    activeItemId: String,
    activeFilterIntensity: Float,
    favoritePresetIds: Set<String>,
    presetStepCounter: Int,
    testTagPrefix: String,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val listState = rememberLazyListState()
    var prevStripActiveId by remember { mutableStateOf(activeItemId) }
    var prevStripStepCounter by remember { mutableIntStateOf(presetStepCounter) }

    LaunchedEffect(selectedCategory, trimmedQuery) {
        val activeIdx = filteredPresets.indexOfFirst { it.id == activeItemId }
        if (activeIdx > 0 && trimmedQuery.isEmpty()) {
            listState.scrollToItem((activeIdx - 1).coerceAtLeast(0))
        } else {
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(activeItemId, presetStepCounter) {
        val activeChanged = activeItemId != prevStripActiveId
        val stepped = presetStepCounter != prevStripStepCounter && presetStepCounter > 0
        prevStripActiveId = activeItemId
        prevStripStepCounter = presetStepCounter
        if (activeChanged || stepped) {
            val itemIdx = filteredPresets.indexOfFirst { it.id == activeItemId }
            if (itemIdx >= 0) {
                listState.animateScrollToItem(itemIdx)
            }
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .testTag("presets_lazy_grid"),
        contentPadding = PaddingValues(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (trimmedQuery.isNotEmpty() && filteredPresets.isEmpty()) {
            item(key = "search_empty_state", contentType = "empty_state") {
                EmptyPresetStripBanner(
                    text = "Ничего не найдено",
                    testTag = "search_empty_state",
                    actionLabel = "Сбросить",
                    onAction = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onClearSearch()
                    }
                )
            }
        } else if (selectedCategory == PresetCategory.FAVORITES && filteredPresets.isEmpty()) {
            item(key = "favorites_empty_state", contentType = "empty_state") {
                EmptyPresetStripBanner(
                    text = "Добавьте фильтры в избранное долгим нажатием",
                    testTag = "favorites_empty_state",
                    icon = Icons.Rounded.StarBorder
                )
            }
        } else if (selectedCategory == PresetCategory.RECIPES && filteredPresets.isEmpty()) {
            item(key = "recipes_empty_state", contentType = "empty_state") {
                EmptyPresetStripBanner(
                    text = "Сохранённых пресетов пока нет",
                    testTag = "recipes_empty_state",
                    icon = Icons.Rounded.BookmarkBorder
                )
            }
        } else {
            lazyRowItems(
                items = filteredPresets,
                key = { it.id },
                contentType = { if (it.isUserRecipe) "recipe" else "preset" }
            ) { preset ->
                PresetCompactFilmCard(
                    preset = preset,
                    isSelected = activeItemId == preset.id,
                    activeIntensity = activeFilterIntensity,
                    isFavorite = favoritePresetIds.contains(preset.id),
                    testTagPrefix = testTagPrefix,
                    hostView = hostView,
                    onSelectItem = onSelectItem,
                    onLongPressItem = onLongPressItem,
                    onRenameRecipe = onRenameRecipe
                )
            }
        }
    }
}

@Composable
private fun EmptyPresetStripBanner(
    text: String,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val shape = remember { RoundedCornerShape(12.dp) }
    Row(
        modifier = Modifier
            .height(68.dp)
            .clip(shape)
            .background(ControlSubtle)
            .border(0.85.dp, HairlineSubtle, shape)
            .testTag(testTag)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
            maxLines = 2
        )
        if (actionLabel != null && onAction != null) {
            LiquidGlassChip(
                label = actionLabel,
                isSelected = true,
                onClick = onAction
            )
        }
    }
}

/**
 * Чистая читаемая карточка плёнки в ленте (~104 dp):
 * — Сверху только калиброванный цветовой градиент (никаких кнопок, закрывающих углы превью).
 * — Снизу 2 строки названия без обрезок + подпись типа плёнки.
 * — Для пользовательских пресетов — аккуратная иконка редактирования в подвале карточки.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetCompactFilmCard(
    preset: FilmPreset,
    isSelected: Boolean,
    activeIntensity: Float,
    isFavorite: Boolean,
    testTagPrefix: String,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit
) {
    val compactH = FortnoxGlassMetrics.compactHeight
    val tileW = if (compactH) 90.dp else 94.dp
    val tileH = if (compactH) 34.dp else 38.dp
    val cardW = tileW + 8.dp
    val cardShape = remember { RoundedCornerShape(12.dp) }
    val thumbShape = remember { RoundedCornerShape(8.dp) }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) ControlSelectedCard else ControlSubtle,
        animationSpec = tween(140),
        label = "compact_preset_card_bg"
    )
    val cardRim by animateColorAsState(
        targetValue = if (isSelected) StudioAccent else HairlineSubtle,
        animationSpec = tween(140),
        label = "compact_preset_card_rim"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) TextPrimary else TextSecondary,
        animationSpec = tween(140),
        label = "compact_preset_label"
    )

    Column(
        modifier = Modifier
            .width(cardW)
            .tactileGlassPress(interactionSource = cardInteraction, pressedScale = 0.96f)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = if (isSelected) 1.25.dp else 0.75.dp,
                color = cardRim,
                shape = cardShape
            )
            .testTag("${testTagPrefix}_${preset.id}")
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
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PresetPalettePreviewTile(
            preset = preset,
            isSelected = isSelected,
            shape = thumbShape,
            modifier = Modifier.size(width = tileW, height = tileH)
        ) {
            if (isFavorite && preset.id != "bypass_raw") {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(DarkroomElevated.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(9.5.dp)
                    )
                }
            }

            if (isSelected && preset.id != "bypass_raw" && kotlin.math.abs(activeIntensity - 1.0f) > 0.015f) {
                Text(
                    text = "${(activeIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = ControlSelectedInk,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioAccent)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(if (compactH) 4.dp else 5.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compactH) 25.dp else 28.dp)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (compactH) 10.5.sp else 11.2.sp,
                    lineHeight = if (compactH) 12.sp else 13.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                ),
                color = labelColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactH) 9.sp else 9.5.sp,
                    lineHeight = 11.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                ),
                color = if (isSelected) TextSecondary else TextMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = !preset.isUserRecipe)
            )
            if (preset.isUserRecipe) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ControlIdle)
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
                        tint = TextPrimary,
                        modifier = Modifier.size(10.5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PresetsGridSection(
    filteredPresets: List<FilmPreset>,
    selectedCategory: PresetCategory,
    searchQuery: String,
    activeItemId: String,
    favoritePresetIds: Set<String>,
    presetStepCounter: Int,
    testTagPrefix: String,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit,
    onClearSearch: () -> Unit,
    headerSliders: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val filtered = filteredPresets
    val headerCount = if (headerSliders != null) 1 else 0

    val gridState = rememberLazyGridState()
    var prevGridActiveId by remember { mutableStateOf(activeItemId) }
    var prevGridStepCounter by remember { mutableIntStateOf(presetStepCounter) }
    LaunchedEffect(selectedCategory, trimmedQuery) {
        val activeIdx = if (trimmedQuery.isEmpty() && activeItemId != "bypass_raw") {
            filtered.indexOfFirst { it.id == activeItemId }
        } else {
            -1
        }
        if (activeIdx >= 0) {
            gridState.scrollToItem((headerCount + activeIdx).coerceAtLeast(0))
        } else {
            gridState.scrollToItem(0)
        }
    }
    LaunchedEffect(activeItemId, presetStepCounter) {
        val activeChanged = activeItemId != prevGridActiveId
        val stepped = presetStepCounter != prevGridStepCounter && presetStepCounter > 0
        prevGridActiveId = activeItemId
        prevGridStepCounter = presetStepCounter
        if (activeChanged || stepped) {
            val itemIdx = filtered.indexOfFirst { it.id == activeItemId }
            if (itemIdx >= 0) {
                gridState.animateScrollToItem(headerCount + itemIdx)
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
        state = gridState,
        modifier = modifier
            .fillMaxSize()
            .testTag("presets_lazy_grid"),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (headerSliders != null) {
            item(
                key = "filter_sliders_header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "sliders_header"
            ) {
                headerSliders()
            }
        }

        if (trimmedQuery.isNotEmpty() && filtered.isEmpty()) {
            item(
                key = "search_empty_state",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty_state"
            ) {
                val emptyShape = remember { RoundedCornerShape(12.dp) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(emptyShape)
                        .background(ControlSubtle)
                        .border(0.85.dp, HairlineSubtle, emptyShape)
                        .testTag("search_empty_state")
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ничего не найдено",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    LiquidGlassChip(
                        label = "Сбросить",
                        isSelected = true,
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onClearSearch()
                        }
                    )
                }
            }
        } else if (selectedCategory == PresetCategory.FAVORITES && filtered.isEmpty()) {
            item(
                key = "favorites_empty_state",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty_state"
            ) {
                val emptyShape = remember { RoundedCornerShape(12.dp) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(emptyShape)
                        .background(ControlSubtle)
                        .border(0.85.dp, HairlineSubtle, emptyShape)
                        .testTag("favorites_empty_state")
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Избранных профилей пока нет",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else if (selectedCategory == PresetCategory.RECIPES && filtered.isEmpty()) {
            item(
                key = "recipes_empty_state",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty_state"
            ) {
                val emptyShape = remember { RoundedCornerShape(12.dp) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(emptyShape)
                        .background(ControlSubtle)
                        .border(0.85.dp, HairlineSubtle, emptyShape)
                        .testTag("recipes_empty_state")
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Сохранённых пресетов пока нет",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            items(
                items = filtered,
                key = { it.id },
                contentType = { if (it.isUserRecipe) "recipe" else "preset" }
            ) { preset ->
                PresetGridCard(
                    preset = preset,
                    isSelected = activeItemId == preset.id,
                    isFavorite = favoritePresetIds.contains(preset.id),
                    testTagPrefix = testTagPrefix,
                    hostView = hostView,
                    onSelectItem = onSelectItem,
                    onLongPressItem = onLongPressItem,
                    onToggleFavorite = onToggleFavorite,
                    onRenameRecipe = onRenameRecipe
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetGridCard(
    preset: FilmPreset,
    isSelected: Boolean,
    isFavorite: Boolean,
    testTagPrefix: String,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit
) {
    val cardShape = remember { RoundedCornerShape(12.dp) }
    val thumbShape = remember { RoundedCornerShape(9.dp) }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) ControlSelectedCard else ControlSubtle,
        animationSpec = tween(140),
        label = "preset_card_bg"
    )
    val cardRimColor by animateColorAsState(
        targetValue = if (isSelected) StudioAccent else HairlineSubtle,
        animationSpec = tween(140),
        label = "preset_card_rim"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = cardInteraction, pressedScale = 0.97f)
            .heightIn(min = 62.dp)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = if (isSelected) 1.25.dp else 0.85.dp,
                color = cardRimColor,
                shape = cardShape
            )
            .testTag("${testTagPrefix}_${preset.id}")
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
            .padding(start = 7.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PresetPalettePreviewTile(
            preset = preset,
            isSelected = isSelected,
            shape = thumbShape,
            modifier = Modifier.size(46.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 15.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isSelected) TextPrimary.copy(alpha = 0.78f) else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (preset.isUserRecipe) {
            Box(
                modifier = Modifier
                    .size(28.dp)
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
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        if (preset.id != "bypass_raw") {
            Box(
                modifier = Modifier
                    .size(28.dp)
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
