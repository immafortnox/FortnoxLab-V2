package com.example.ui

import android.graphics.Bitmap
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import android.view.View
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlIdle
import com.example.ui.theme.ControlSelectedInk
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.GridHairline
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioActionFill
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StudioGallerySourceDialog(
    recentPlates: List<RecentPlateItem>,
    hostView: View,
    onDismiss: () -> Unit,
    onSelectRecent: (RecentPlateItem) -> Unit,
    onClearRecent: () -> Unit,
    activeSeries: String? = null,
    onRemoveSeries: ((String) -> Unit)? = null,
    onOpenVisualGallery: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    var removal by remember { mutableStateOf<RecentPlateItem?>(null) }
    val remove = removal
    if (remove != null && remove.seriesId != null) {
        val count = recentPlates.count { it.seriesId == remove.seriesId }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { removal = null },
            title = { Text("Удалить серию из $count кадров?") },
            text = { Text(remove.displayName + "\nУдалятся рабочие копии и история правок. Оригиналы и экспорт останутся в галерее.") },
            confirmButton = { TextButton(onClick = { onRemoveSeries?.invoke(remove.seriesId) }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Отмена") } }
        )
        return
    }
    if (confirmClear) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Удалить недавние фото, серии и черновики?") },
            text = { Text("Рабочие копии и история правок будут удалены. Оригиналы и экспортированные снимки останутся в галерее.") },
            confirmButton = { TextButton(onClick = onClearRecent) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Отмена") } }
        )
        return
    }
    StudioDialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .liquidGlassSurface(shape = FortnoxShapes.Panel)
                    .testTag("gallery_source_sheet")
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.gallery_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        isActive = false,
                        testTag = "gallery_sheet_close",
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = onDismiss
                    )
                }

                Spacer(Modifier.height(8.dp))
                val visualGalleryInteraction = remember { MutableInteractionSource() }
                val ctaShape = FortnoxShapes.Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .tactileGlassPress(interactionSource = visualGalleryInteraction, pressedScale = 0.97f)
                        .clip(ctaShape)
                        .background(StudioActionFill)
                        .border(FortnoxGlassMetrics.OutlineWidth, StudioAccent, ctaShape)
                        .testTag("gallery_open_visual_albums")
                        .clickable(
                            interactionSource = visualGalleryInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) {
                            FortnoxHaptics.apertureDetent(hostView)
                            onOpenVisualGallery()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = ControlSelectedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.gallery_visual_albums_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ControlSelectedInk
                    )
                }

                val counts = remember(recentPlates) { recentPlates.groupingBy { it.seriesId }.eachCount() }
                val covers = remember(recentPlates) { recentPlates.distinctBy { it.seriesId ?: it.id } }
                if (recentPlates.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = GridHairline)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 336.dp)
                            .fillMaxWidth()
                            .testTag("gallery_recent_strip"),
                        contentPadding = PaddingValues(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("gallery_recent_header"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.gallery_recent_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { confirmClear = true },
                                    modifier = Modifier.testTag("gallery_clear_recent_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.gallery_clear_recent),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                        items(covers, key = { it.id }) { item ->
                            val title = if (item.seriesId == null) item else item.copy(
                                displayName = "Серия · ${counts[item.seriesId]}  /  ${item.displayName}"
                            )
                            val key = item.seriesId
                            val app = LocalContext.current.applicationContext
                            var size by remember(recentPlates, key) { mutableStateOf("") }
                            LaunchedEffect(recentPlates, key) {
                                if (key != null) size = withContext(Dispatchers.IO) {
                                    runCatching {
                                        android.text.format.Formatter.formatShortFileSize(app,
                                            RecentPlatesStore.seriesBytes(app, key, recentPlates))
                                    }.getOrDefault("")
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    RecentPlateRow(title, hostView, size, key != null && key == activeSeries) { onSelectRecent(item) }
                                }
                                if (key != null && key != activeSeries && onRemoveSeries != null)
                                    IconButton(onClick = { removal = item }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Удалить серию " + item.displayName, tint = TextSecondary)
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
private fun RecentPlateRow(
    item: RecentPlateItem,
    hostView: View,
    size: String,
    active: Boolean,
    onClick: () -> Unit
) {
    var thumbnail by remember(item.thumbPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.thumbPath) {
        thumbnail = withContext(Dispatchers.IO) {
            RecentPlatesStore.decodeThumbnail(item.thumbPath)
        }
    }

    val rowShape = FortnoxShapes.Card
    val thumbShape = FortnoxShapes.InnerTile
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = interaction, pressedScale = 0.985f)
            .clip(rowShape)
            .background(if (active) ControlSelectedCard else ControlSubtle)
            .testTag("recent_plate_${item.id}")
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                FortnoxHaptics.apertureDetent(hostView)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(thumbShape)
                .background(ControlIdle)
                .border(FortnoxGlassMetrics.OutlineWidth, HairlineSubtle, thumbShape),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = thumbnail
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TextSecondary)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val detail = if (item.seriesId != null) {
                listOfNotNull("Открыта".takeIf { active }, size.takeIf { it.isNotBlank() }).joinToString(" · ")
            } else if (item.width > 0 && item.height > 0) {
                (if (item.hasDraft) "Черновик · " else "") + "${item.width} × ${item.height}"
            } else ""
            if (detail.isNotEmpty()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = TextSecondary
                )
            }
        }
    }
}
