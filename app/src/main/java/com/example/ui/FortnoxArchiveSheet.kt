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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.GlassCardBottom
import com.example.ui.theme.GlassCardTop
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassRimBottom
import com.example.ui.theme.GlassRimTop
import com.example.ui.theme.GlassSheetBottom
import com.example.ui.theme.GlassSheetTop
import com.example.ui.theme.GlassTroughBg
import com.example.ui.theme.GridHairline
import com.example.ui.theme.HalationRed
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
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
    activeLutTitle: String? = null,
    onImportCubeLut: () -> Unit = {},
    onExportCubeLut: () -> Unit = {}
) {
    val activeCount = (totalArchivableCount - archivedCount).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(GlassCardTop, GlassCardBottom)))
                .border(0.75.dp, Brush.verticalGradient(listOf(GlassRimTop, GlassRimBottom)), RoundedCornerShape(24.dp))
                .testTag("studio_menu_dialog")
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Меню студии",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "Активно $activeCount из $totalArchivableCount · В архиве: $archivedCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("studio_menu_close_button")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(GlassChipIdle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            StudioMenuActionCard(
                icon = Icons.Default.Inventory2,
                title = stringResource(R.string.archive_title),
                subtitle = if (archivedCount > 0) {
                    "Скрыто профилей: $archivedCount · Открыть и вернуть"
                } else {
                    "Архив пуст · Скрытые профили появятся здесь"
                },
                badgeText = if (archivedCount > 0) archivedCount.toString() else null,
                accentColor = StudioAccent,
                testTag = "studio_menu_open_archive",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onOpenArchive()
                }
            )

            StudioMenuActionCard(
                icon = Icons.Default.Tune,
                title = "Управление каталогом",
                subtitle = "Быстро скрыть лишние пресеты или вернуть их в ленту",
                badgeText = null,
                accentColor = TextPrimary,
                testTag = "studio_menu_open_manage",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onOpenManageCatalog()
                }
            )

            StudioMenuActionCard(
                icon = Icons.Default.FileUpload,
                title = stringResource(R.string.lut3d_import_title),
                subtitle = if (activeLutTitle != null) {
                    "Активен: $activeLutTitle · Нажмите, чтобы заменить"
                } else {
                    "Загрузить .cube таблицу (17³ / 33³ / 65³)"
                },
                badgeText = if (activeLutTitle != null) "LUT" else null,
                accentColor = StudioAccent,
                testTag = "studio_menu_import_lut",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onImportCubeLut()
                }
            )

            StudioMenuActionCard(
                icon = Icons.Default.Download,
                title = stringResource(R.string.lut3d_export_title),
                subtitle = "Сохранить текущий цвет и пресет в файл 33³ .cube",
                badgeText = "33³",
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
    subtitle: String,
    badgeText: String?,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
            .clip(RoundedCornerShape(16.dp))
            .background(GlassChipIdle)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(StudioAccentSoft)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = StudioAccent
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
    val stockSwatch = Color(preset.accentHex)

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(GlassCardTop, GlassCardBottom)))
                .border(0.75.dp, Brush.verticalGradient(listOf(GlassRimTop, GlassRimBottom)), RoundedCornerShape(24.dp))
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
                StockCodeBadge(
                    code = preset.stockCode,
                    swatchColor = stockSwatch,
                    isSelected = true,
                    width = 42.dp,
                    height = 40.dp,
                    cornerRadius = 12.dp,
                    fontScale = 1.08f
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GridHairline.copy(alpha = 0.45f))
            )

            PresetContextActionRow(
                icon = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                label = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                tint = StudioAccent,
                backgroundColor = GlassChipIdle,
                testTag = "preset_context_favorite_action",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleFavorite()
                }
            )

            PresetContextActionRow(
                icon = Icons.Default.Archive,
                label = stringResource(R.string.archive_action_hide),
                tint = TextPrimary,
                backgroundColor = StudioAccent.copy(alpha = 0.16f),
                testTag = "preset_context_archive_action",
                onClick = {
                    FortnoxHaptics.shutterConfirm(hostView)
                    onArchive()
                }
            )

            if (preset.isUserRecipe && onRenameRecipe != null) {
                PresetContextActionRow(
                    icon = Icons.Default.Edit,
                    label = "Переименовать или обновить",
                    tint = TextSecondary,
                    backgroundColor = GlassChipIdle,
                    testTag = "preset_context_rename_action",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRenameRecipe()
                    }
                )
            }

            if (preset.isUserRecipe && onDeleteRecipe != null) {
                PresetContextActionRow(
                    icon = Icons.Default.DeleteOutline,
                    label = "Удалить пресет",
                    tint = HalationRed,
                    backgroundColor = HalationRed.copy(alpha = 0.14f),
                    testTag = "preset_context_delete_action",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onDeleteRecipe()
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(GlassTroughBg)
                    .testTag("preset_context_cancel_action")
                    .clickable {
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
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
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
                fontWeight = FontWeight.SemiBold,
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
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var manageCategory by remember { mutableStateOf(PresetCategory.ALL) }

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
                .background(CarbonVoid.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassDialogEntrance(fromBottom = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                    .fillMaxHeight(0.84f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(GlassSheetTop, GlassSheetBottom)))
                    .border(0.75.dp, Brush.verticalGradient(listOf(GlassRimTop, GlassRimBottom)), RoundedCornerShape(26.dp))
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.archive_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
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

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("archive_close_button")
                            .clickable {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(GlassChipIdle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_cancel),
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassTroughBg)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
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
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .testTag("archive_search_clear")
                                .clickable {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    searchQuery = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Очистить поиск",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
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
                                        Row(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .background(StudioAccent.copy(alpha = 0.20f))
                                                .testTag("archive_restore_all_button")
                                                .clickable {
                                                    FortnoxHaptics.shutterConfirm(hostView)
                                                    onRestoreAll()
                                                }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Unarchive,
                                                contentDescription = null,
                                                tint = StudioAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.archive_action_restore_all),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp
                                                ),
                                                color = StudioAccent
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
                                        subtitle = "В архиве нет профилей по запросу «$trimmedQuery».",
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
                                HorizontalGlassStrip(horizontalPadding = 18.dp, spacing = 7.dp) {
                                    manageCategories.forEach { cat ->
                                        LiquidGlassChip(
                                            label = cat.label,
                                            isSelected = manageCategory == cat,
                                            testTag = "archive_manage_cat_${cat.name.lowercase()}",
                                            onClick = {
                                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                manageCategory = cat
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (filteredManage.isEmpty()) {
                                    ArchiveEmptyState(
                                        title = "Профили не найдены",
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
private fun ArchiveSegmentedTab(
    label: String,
    isSelected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (isSelected) StudioAccent.copy(alpha = 0.22f) else Color.Transparent)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (isSelected) StudioAccent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArchivePresetItemRow(
    preset: FilmPreset,
    isArchived: Boolean,
    actionTestTag: String,
    onActionClick: () -> Unit
) {
    val stockSwatch = Color(preset.accentHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isArchived) GlassTroughBg else GlassChipIdle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StockCodeBadge(
            code = preset.stockCode,
            swatchColor = stockSwatch,
            isSelected = !isArchived,
            width = 38.dp,
            height = 34.dp,
            cornerRadius = 10.dp,
            modifier = Modifier.alpha(if (isArchived) 0.55f else 1f)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(if (isArchived) 0.65f else 1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.8.sp
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${preset.category.label} · ${preset.subtitle}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(
                    if (isArchived) {
                        StudioAccent.copy(alpha = 0.22f)
                    } else {
                        GlassTroughBg
                    }
                )
                .testTag(actionTestTag)
                .clickable(onClick = onActionClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isArchived) Icons.Default.Unarchive else Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = if (isArchived) StudioAccent else TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isArchived) {
                    stringResource(R.string.archive_action_restore)
                } else {
                    "Скрыть"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = if (isArchived) StudioAccent else TextPrimary,
                maxLines = 1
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
                .background(GlassChipIdle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Inventory2,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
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
        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(StudioAccent.copy(alpha = 0.20f))
                .testTag(actionTag)
                .clickable(onClick = onAction)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = StudioAccent
            )
        }
    }
}
