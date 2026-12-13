package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.FilmPreset
import com.example.PresetCategory
import com.example.R
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlIdle
import com.example.ui.theme.ControlSelectedInk
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.GridHairline
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.HalationRed
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioActionFill
import com.example.ui.theme.StudioTrough
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

internal enum class ArchiveSheetTab {
    HIDDEN,
    MANAGE
}

/**
 * Компактное студийное меню Liquid Glass (открывается из верхней панели).
 * Даёт быстрый доступ к Архиву скрытых пресетов и окну массового управления каталогом.
 */
@Composable
internal fun StudioMenuSheetDialog(
    totalArchivableCount: Int,
    archivedCount: Int,
    hostView: View,
    onDismiss: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenManageCatalog: () -> Unit,
    filterMenu: Boolean = false,
    onSavePreset: () -> Unit = {},
    onResetPreset: (() -> Unit)? = null,
    activeLutTitle: String? = null,
    exportEnabled: Boolean = true,
    onImportCubeLut: () -> Unit = {},
    onExportCubeLut: () -> Unit = {}
) {
    val activeCount = (totalArchivableCount - archivedCount).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .studioPane(FortnoxShapes.Panel)
                    .testTag("studio_menu_dialog")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (filterMenu) "Фильтры" else "Студия",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_cancel),
                    isActive = false,
                    testTag = "studio_menu_close_button",
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onDismiss()
                    }
                )
            }

            if (filterMenu) {
                StudioMenuActionCard(
                    icon = Icons.Rounded.BookmarkAdd,
                    title = stringResource(R.string.action_save_preset),
                    accentColor = TextPrimary, testTag = "save_custom_preset_button", onClick = onSavePreset
                )
                if (onResetPreset != null) StudioMenuActionCard(
                    icon = Icons.Rounded.Refresh, title = "Сбросить пресет",
                    accentColor = TextPrimary, testTag = "quick_reset_filter_button", onClick = onResetPreset
                )
            }
            StudioMenuActionCard(
                icon = Icons.Rounded.Inventory2,
                title = stringResource(R.string.archive_title),
                subtitle = if (archivedCount > 0) {
                    stringResource(R.string.archive_hidden_count, archivedCount)
                } else {
                    stringResource(R.string.archive_empty_title)
                },
                accentColor = StudioAccent,
                testTag = "studio_menu_open_archive",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onOpenArchive()
                }
            )

            StudioMenuActionCard(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.archive_manage_title),
                subtitle = stringResource(R.string.archive_visible_count, activeCount, totalArchivableCount),
                accentColor = TextPrimary,
                testTag = "studio_menu_open_manage",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onOpenManageCatalog()
                }
            )

            HorizontalDivider(color = GridHairline)

            StudioMenuActionCard(
                icon = Icons.Rounded.FileUpload,
                title = stringResource(R.string.lut3d_import_title),
                subtitle = activeLutTitle,
                accentColor = StudioAccent,
                testTag = "studio_menu_import_lut",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onImportCubeLut()
                }
            )

            if (!filterMenu && exportEnabled) StudioMenuActionCard(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.lut3d_export_title),
                accentColor = TextPrimary,
                testTag = "studio_menu_export_lut",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onExportCubeLut()
                }
            )
            }
        }
    }
}

@Composable
private fun StudioMenuActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = FortnoxShapes.Card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
            .heightIn(min = 52.dp)
            .clip(cardShape)
            .background(ControlSubtle)
            .border(FortnoxGlassMetrics.OutlineWidth, HairlineSubtle, cardShape)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(FortnoxShapes.InnerTile)
                .background(ControlActive),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp
                ),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Контекстное меню карточки пресета по долгому нажатию (Избранное / Скрыть в архив).
 */
@Composable
internal fun PresetContextActionDialog(
    preset: FilmPreset,
    isFavorite: Boolean,
    hostView: View,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onArchive: () -> Unit,
    onRenameRecipe: (() -> Unit)? = null,
    onDeleteRecipe: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .studioPane(FortnoxShapes.Panel, isElevated = true)
                    .verticalScroll(rememberScrollState())
                    .testTag("preset_context_menu_dialog")
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Шапка пресета
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PresetMoodIndicator(
                    preset = preset,
                    isSelected = true,
                    size = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp
                        ),
                        color = TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${preset.category.label} · ${preset.subtitle}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = GridHairline)

            PresetContextActionRow(
                icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                label = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                tint = StudioAccent,
                backgroundColor = ControlIdle,
                borderColor = HairlineMedium,
                testTag = "preset_context_favorite_action",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleFavorite()
                }
            )

            PresetContextActionRow(
                icon = Icons.Rounded.Archive,
                label = stringResource(R.string.archive_action_hide),
                tint = TextPrimary,
                backgroundColor = ControlActive,
                borderColor = HairlineMedium,
                testTag = "preset_context_archive_action",
                onClick = {
                    FortnoxHaptics.shutterConfirm(hostView)
                    onArchive()
                }
            )

            if (preset.isUserRecipe && onRenameRecipe != null) {
                PresetContextActionRow(
                    icon = Icons.Rounded.Edit,
                    label = "Переименовать или обновить",
                    tint = TextSecondary,
                    backgroundColor = ControlIdle,
                    borderColor = HairlineMedium,
                    testTag = "preset_context_rename_action",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRenameRecipe()
                    }
                )
            }

            if (preset.isUserRecipe && onDeleteRecipe != null) {
                PresetContextActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Удалить пресет",
                    tint = HalationRed,
                    backgroundColor = HalationRed.copy(alpha = 0.14f),
                    borderColor = HalationRed.copy(alpha = 0.40f),
                    testTag = "preset_context_delete_action",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onDeleteRecipe()
                    }
                )
            }

            val cancelInteraction = remember { MutableInteractionSource() }
            val cancelShape = FortnoxShapes.Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileGlassPress(interactionSource = cancelInteraction, pressedScale = 0.97f)
                    .heightIn(min = 48.dp)
                    .clip(cancelShape)
                    .background(StudioTrough)
                    .border(FortnoxGlassMetrics.OutlineWidth, HairlineSubtle, cancelShape)
                    .testTag("preset_context_cancel_action")
                    .clickable(
                        interactionSource = cancelInteraction,
                        indication = LocalIndication.current
                    ) {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = TextSecondary
                )
            }
            }
        }
    }
}

@Composable
private fun PresetContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    backgroundColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val rowShape = FortnoxShapes.Card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .background(backgroundColor)
            .border(FortnoxGlassMetrics.OutlineWidth, borderColor, rowShape)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = if (tint == HalationRed) HalationRed else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Полноценное окно Архива и управления каталогом пресетов в эстетике Liquid Glass.
 * Вкладка 1 («В архиве»): просмотр и возврат скрытых пресетов (по одному или сразу все).
 * Вкладка 2 («Управление»): быстрое массовое скрытие / возврат по всему каталогу с поиском и категориями.
 */
@Composable
internal fun PresetArchiveSheetDialog(
    allPresets: List<FilmPreset>,
    userRecipes: List<FilmPreset>,
    archivedPresetIds: Set<String>,
    initialTab: ArchiveSheetTab,
    hostView: View,
    onDismiss: () -> Unit,
    onToggleArchive: (String) -> Unit,
    onRestorePreset: (String) -> Unit,
    onRestoreAll: () -> Unit
) {
    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var manageCategory by rememberSaveable { mutableStateOf(PresetCategory.ALL) }

    val allArchivable = remember(allPresets, userRecipes) {
        (userRecipes + allPresets).filter { it.id != "bypass_raw" }
    }
    val archivedList = remember(allArchivable, archivedPresetIds) {
        allArchivable.filter { archivedPresetIds.contains(it.id) }
    }
    val trimmedQuery = searchQuery.trim()

    val filteredArchived = remember(archivedList, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            archivedList
        } else {
            archivedList.filter {
                it.name.contains(trimmedQuery, ignoreCase = true) ||
                    it.previousName?.contains(trimmedQuery, ignoreCase = true) == true ||
                    it.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                    it.stockCode.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val manageCategories = remember(userRecipes) {
        buildList {
            add(PresetCategory.ALL)
            if (userRecipes.isNotEmpty()) add(PresetCategory.RECIPES)
            add(PresetCategory.SLIDE_COLOR)
            add(PresetCategory.CINE_FILM)
            add(PresetCategory.EXPERIMENTAL)
        }
    }

    val filteredManage = remember(allArchivable, manageCategory, trimmedQuery) {
        val byCat = when (manageCategory) {
            PresetCategory.ALL -> allArchivable
            PresetCategory.RECIPES -> allArchivable.filter { it.isUserRecipe }
            else -> allArchivable.filter { !it.isUserRecipe && it.category == manageCategory }
        }
        if (trimmedQuery.isEmpty()) {
            byCat
        } else {
            byCat.filter {
                it.name.contains(trimmedQuery, ignoreCase = true) ||
                    it.previousName?.contains(trimmedQuery, ignoreCase = true) == true ||
                    it.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                    it.stockCode.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassDialogEntrance(fromBottom = true) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.84f)
                        .studioPane(FortnoxShapes.Panel)
                        .testTag("preset_archive_dialog")
                        .clickable(enabled = false) {}
                        .padding(top = 16.dp, bottom = 14.dp)
                ) {
                // Шапка окна
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(FortnoxShapes.InnerTile)
                                .background(ControlActive)
                                .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, FortnoxShapes.InnerTile),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.archive_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.5.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = "Скрыто: ${archivedList.size} из ${allArchivable.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextSecondary
                            )
                        }
                    }

                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        isActive = false,
                        testTag = "archive_close_button",
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Скользящий сегментированный переключатель вкладок Liquid Glass
                LiquidGlassSegmentedRow(
                    tabs = listOf(
                        "${stringResource(R.string.archive_tab_hidden)} (${archivedList.size})",
                        stringResource(R.string.archive_tab_manage)
                    ),
                    selectedIndex = if (activeTab == ArchiveSheetTab.HIDDEN) 0 else 1,
                    tagPrefix = "archive_sheet",
                    hostView = hostView,
                    itemTestTags = listOf("archive_tab_hidden", "archive_tab_manage"),
                    modifier = Modifier.padding(horizontal = 18.dp),
                    onSelect = { idx ->
                        activeTab = if (idx == 0) ArchiveSheetTab.HIDDEN else ArchiveSheetTab.MANAGE
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Строка поиска
                val searchShape = FortnoxShapes.Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(42.dp)
                        .clip(searchShape)
                        .background(StudioTrough)
                        .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, searchShape)
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Поиск пресета по названию или коду…",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { if (it.length <= 40) searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(StudioAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("archive_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = clearInteraction, pressedScale = 0.88f)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ControlActive)
                                .testTag("archive_search_clear")
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    searchQuery = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить поиск",
                                tint = TextSecondary,
                                modifier = Modifier.size(FortnoxGlassMetrics.HudIconSize)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        FortnoxMotion.directionalSlide(
                            forward = targetState.ordinal >= initialState.ordinal
                        )
                    },
                    modifier = Modifier.weight(1f),
                    label = "archive_sheet_tab_content"
                ) { tab ->
                    when (tab) {
                        ArchiveSheetTab.HIDDEN -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (archivedList.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (trimmedQuery.isEmpty()) {
                                                "Скрытые пресеты не отображаются в ленте"
                                            } else {
                                                "Найдено: ${filteredArchived.size}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = TextSecondary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val restoreAllInteraction = remember { MutableInteractionSource() }
                                        val restoreShape = FortnoxShapes.Pill
                                        Row(
                                            modifier = Modifier
                                                .tactileGlassPress(interactionSource = restoreAllInteraction, pressedScale = 0.95f)
                                                .heightIn(min = 34.dp)
                                                .clip(restoreShape)
                                                .background(StudioActionFill)
                                                .border(FortnoxGlassMetrics.OutlineWidth, StudioAccent, restoreShape)
                                                .testTag("archive_restore_all_button")
                                                .clickable(
                                                    interactionSource = restoreAllInteraction,
                                                    indication = LocalIndication.current
                                                ) {
                                                    FortnoxHaptics.shutterConfirm(hostView)
                                                    onRestoreAll()
                                                }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Unarchive,
                                                contentDescription = null,
                                                tint = ControlSelectedInk,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.archive_action_restore_all),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = ControlSelectedInk
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                if (archivedList.isEmpty()) {
                                    ArchiveEmptyState(
                                        title = stringResource(R.string.archive_empty_title),
                                        subtitle = stringResource(R.string.archive_empty_subtitle),
                                        actionLabel = "Перейти к управлению",
                                        actionTag = "archive_empty_go_manage",
                                        onAction = {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeTab = ArchiveSheetTab.MANAGE
                                        }
                                    )
                                } else if (filteredArchived.isEmpty()) {
                                    ArchiveEmptyState(
                                        title = "Ничего не найдено",
                                        subtitle = "В архиве нет пресетов по запросу «$trimmedQuery».",
                                        actionLabel = "Сбросить поиск",
                                        actionTag = "archive_empty_clear_search",
                                        onAction = { searchQuery = "" }
                                    )
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(
                                            items = filteredArchived,
                                            key = { it.id }
                                        ) { preset ->
                                            ArchivePresetItemRow(
                                                preset = preset,
                                                isArchived = true,
                                                actionTestTag = "archive_restore_${preset.id}",
                                                onActionClick = {
                                                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                                    onRestorePreset(preset.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ArchiveSheetTab.MANAGE -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Фильтр категорий
                                GlassSegments(
                                    manageCategories.map { it.label }, manageCategories.indexOf(manageCategory),
                                    horizontalPadding = 18.dp
                                ) { index, slot ->
                                    val cat = manageCategories[index]
                                    LiquidGlassChip(
                                        label = cat.label,
                                        isSelected = manageCategory == cat,
                                        segment = true,
                                        modifier = slot,
                                        testTag = "archive_manage_cat_${cat.name.lowercase()}",
                                        onClick = {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            manageCategory = cat
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (filteredManage.isEmpty()) {
                                    ArchiveEmptyState(
                                        title = "Пресеты не найдены",
                                        subtitle = "Попробуйте другой запрос или выберите категорию «Все».",
                                        actionLabel = "Сбросить фильтр",
                                        actionTag = "archive_manage_reset_filter",
                                        onAction = {
                                            searchQuery = ""
                                            manageCategory = PresetCategory.ALL
                                        }
                                    )
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(
                                            items = filteredManage,
                                            key = { it.id }
                                        ) { preset ->
                                            val isArchived = archivedPresetIds.contains(preset.id)
                                            ArchivePresetItemRow(
                                                preset = preset,
                                                isArchived = isArchived,
                                                actionTestTag = "archive_toggle_${preset.id}",
                                                onActionClick = {
                                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onToggleArchive(preset.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ArchivePresetItemRow(
    preset: FilmPreset,
    isArchived: Boolean,
    actionTestTag: String,
    onActionClick: () -> Unit
) {
    val rowShape = FortnoxShapes.Card

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (isArchived) StudioTrough else ControlSubtle)
            .border(FortnoxGlassMetrics.OutlineWidth, HairlineSubtle, rowShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PresetMoodIndicator(
            preset = preset,
            isSelected = !isArchived,
            size = 24.dp,
            showSelectedHalo = !isArchived
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${preset.category.label} · ${preset.subtitle}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val actionInteraction = remember { MutableInteractionSource() }
        androidx.compose.material3.IconButton(
            onClick = onActionClick,
            interactionSource = actionInteraction,
            modifier = Modifier
                .tactileGlassPress(interactionSource = actionInteraction, pressedScale = 0.90f)
                .testTag(actionTestTag)
        ) {
            Icon(
                imageVector = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.VisibilityOff,
                contentDescription = if (isArchived) stringResource(R.string.archive_action_restore) else "Скрыть",
                tint = if (isArchived) StudioAccent else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ArchiveEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String,
    actionTag: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(ControlActive)
                .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            ),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            ),
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        val actionInteraction = remember { MutableInteractionSource() }
        val actionShape = FortnoxShapes.Pill
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .tactileGlassPress(interactionSource = actionInteraction, pressedScale = 0.96f)
                .heightIn(min = 48.dp)
                .clip(actionShape)
                .background(StudioActionFill)
                .border(FortnoxGlassMetrics.OutlineWidth, StudioAccent, actionShape)
                .testTag(actionTag)
                .clickable(
                    interactionSource = actionInteraction,
                    indication = LocalIndication.current,
                    onClick = onAction
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                color = ControlSelectedInk
            )
        }
    }
}
