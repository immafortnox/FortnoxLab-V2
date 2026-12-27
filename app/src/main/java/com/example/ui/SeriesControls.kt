@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.*
import com.example.io.RecentPlateItem
import com.example.ui.theme.*

@Composable
internal fun SeriesStrip(vm: FortnoxViewModel, session: SeriesSession, enabled: Boolean, quality: ExportQualityPreset, loading: Boolean) {
    if (session.frames.isEmpty()) return
    val context = LocalContext.current
    var review by rememberSaveable(session.series) { mutableStateOf(false) }
    var picking by rememberSaveable(session.series) { mutableStateOf(false) }
    val selected = session.selected
    val activeIndex = remember(session.frames, session.active) { session.frames.indexOfFirst { it.id == session.active } }
    val scroll = rememberLazyListState()
    LaunchedEffect(activeIndex, session.folded) {
        if (!session.folded && activeIndex >= 0) {
            val layout = scroll.layoutInfo
            if (layout.visibleItemsInfo.none { it.index == activeIndex && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset }) {
                scroll.scrollToItem(activeIndex)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).testTag("series_strip"),
        verticalAlignment = Alignment.CenterVertically) {
        if (session.folded) {
            LiquidGlassChip("Серия · ${activeIndex + 1} / ${session.frames.size}", modifier = Modifier.weight(1f, fill = false),
                onClick = vm::foldStrip, icon = Icons.Rounded.ExpandMore, testTag = "series_expand")

        } else {
            IconButton(onClick = vm::foldStrip, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.ExpandLess, "Свернуть ленту", tint = TextSecondary)
            }
            LazyRow(Modifier.weight(1f), state = scroll, horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(vertical = 4.dp)) {
                itemsIndexed(session.frames, key = { _, frame -> frame.id }) { i, frame ->
                    val picked = frame.id in selected
                    val toggle = { vm.selectFrames(if (picked) selected - frame.id else selected + frame.id) }
                    SeriesThumb(frame, i, frame.id == session.active, picked, enabled, session.revisions[frame.id] ?: session.openedAt,
                        onTap = { if (picking) toggle() else if (frame.id != session.active || loading) vm.openRecentPlate(context, frame) },
                        onSelect = { picking = true; toggle() })
                }
            }
        }
        IconButton(onClick = { review = true }, enabled = enabled && !loading && session.frames.size > 1,
            modifier = Modifier.size(44.dp).testTag("series_sync")) {
            Icon(Icons.Rounded.ContentCopy, "Скопировать обработку", tint = TextPrimary, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = { if (session.folded) vm.foldStrip(); picking = !picking }, enabled = enabled && !loading,
            modifier = Modifier.size(44.dp).testTag("series_select")) {
            BadgedBox(badge = {
                if (selected.isNotEmpty()) Badge(containerColor = StudioAccent, contentColor = ControlSelectedInk) {
                    Text(selected.size.toString())
                }
            }) { Icon(if (picking) Icons.Rounded.Done else Icons.Rounded.Checklist,
                if (picking) "Завершить выбор" else "Выбрать кадры", tint = if (picking) StudioAccent else TextPrimary) }
        }
    }
    if (review) SeriesReview(vm, session, true, quality) { review = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeriesThumb(frame: RecentPlateItem, index: Int, active: Boolean, picked: Boolean, enabled: Boolean, revision: Long,
                        onTap: () -> Unit, onSelect: () -> Unit) {
    val context = LocalContext.current
    val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, frame.thumbPath, revision) {
        value = SeriesThumbnails.load(context.applicationContext, frame, revision)?.asImageBitmap()
    }
    val shape = FortnoxShapes.InnerTile
    Box(Modifier.size(48.dp).clip(shape).background(ControlIdle)
        .border(if (active) 2.dp else 1.dp, if (active) StudioAccent else HairlineSubtle, shape)
        .testTag("frame_${frame.id}")
        .semantics {
            contentDescription = "Кадр ${index + 1}, ${frame.displayName}"
            selected = picked
            if (active) stateDescription = "Текущий кадр"
        }
        .combinedClickable(enabled = enabled, onClick = onTap, onLongClickLabel = "Выбрать кадр", onLongClick = onSelect),
        contentAlignment = Alignment.Center) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: Text("${index + 1}", color = TextSecondary, style = controlLabelStyle())
        if (picked) Icon(Icons.Rounded.Check, null,
            Modifier.align(Alignment.TopEnd).padding(3.dp).size(17.dp).background(StudioAccent, CircleShape),
            tint = ControlSelectedInk)
    }
}

@Composable
internal fun SeriesReview(vm: FortnoxViewModel, session: SeriesSession, sync: Boolean,
                         initial: ExportQualityPreset, onLut: (() -> Unit)? = null, close: () -> Unit) {
    val context = LocalContext.current
    val frames = remember(session.frames, sync, session.active) {
        session.frames.filter { !sync || it.id != session.active }
    }
    val all = remember(frames) { frames.mapTo(mutableSetOf()) { it.id } }
    val single = session.frames.isEmpty()
    val current = setOf(session.active ?: "single")
    val selection = remember(session.selected, all) { session.selected.intersect(all) }
    var targets by rememberSaveable(session.series, session.active) {
        mutableStateOf(ArrayList(when {
            selection.isNotEmpty() -> selection
            sync -> all
            else -> current
        }))
    }
    val chosen = remember(targets) { targets.toSet() }
    var groups by rememberSaveable { mutableStateOf(ArrayList(TransferGroup.defaults)) }
    var quality by rememberSaveable { mutableStateOf(initial) }
    val run = {
        if (sync) vm.selectFrames(if (chosen == all) emptySet() else chosen)
        if (sync) vm.syncFrames(context, chosen, groups.toSet()) else vm.exportSeries(context, chosen, quality)
        close()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) run() else vm.notifyUserMessage("Нужен доступ к хранилищу")
    }
    Dialog(onDismissRequest = close) {
        Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (sync) "Синхронизация" else "Экспорт",
                style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sync) Text("Эталон · " + session.frames.firstOrNull { it.id == session.active }?.displayName.orEmpty(),
                    color = TextSecondary, style = controlLabelStyle(), maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (!sync && !single) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        @Composable fun scope(label: String, ids: Set<String>) {
                            LiquidGlassChip(label, chosen == ids, onClick = { targets = ArrayList(ids) })
                        }
                        scope("Кадр", current)
                        if (selection.isNotEmpty() && selection != current && selection != all)
                            scope("Выбрано · " + selection.size, selection)
                        if (all.size > 1) scope("Серия · " + all.size, all)
                    }
                }
                if (sync) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Выбрано · ${chosen.size} из ${all.size}", Modifier.weight(1f),
                            style = controlLabelStyle(), color = TextPrimary)
                        LiquidGlassChip(if (chosen == all) "Снять" else "Все",
                            onClick = { targets = if (chosen == all) arrayListOf() else ArrayList(all) })
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(frames, key = { _, f -> f.id }) { i, f ->
                            val toggle = { targets = ArrayList(if (f.id in chosen) chosen - f.id else chosen + f.id) }
                            SeriesThumb(f, i, false, f.id in chosen, true, session.revisions[f.id] ?: session.openedAt, toggle, toggle)
                        }
                    }
                    HorizontalDivider(color = GridHairline)
                    if (session.canUndo) TextButton(onClick = { close(); vm.undoSync(context) },
                        modifier = Modifier.testTag("undo_sync")) { Text("Отменить последнюю синхронизацию", color = TextPrimary) }
                    for (standard in listOf(true, false)) {
                        if (!standard) Text("Индивидуальные настройки", color = TextSecondary, style = controlLabelStyle())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            TransferGroup.entries.filter { it.standard == standard }.forEach { group ->
                                val checked = group in groups
                                LiquidGlassChip(group.title, isSelected = checked, checked = checked, testTag = "copy_" + group.name,
                                    onClick = { groups = ArrayList(if (checked) groups - group else groups + group) })
                            }
                        }
                    }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ExportQualityPreset.entries.forEach { option ->
                            LiquidGlassChip(option.label, quality == option, onClick = { quality = option })
                        }
                    }
                    if (onLut != null && chosen == current) TextButton(onClick = { close(); onLut() },
                        modifier = Modifier.testTag("export_lut")) { Text("Сохранить LUT", color = TextSecondary) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) { Icon(Icons.Rounded.Close, "Отмена", tint = TextSecondary) }
                LiquidGlassChip(if (sync) "Применить · ${chosen.size}" else if (chosen.size == 1) "Сохранить" else "Сохранить · ${chosen.size}",
                    primaryAction = true, testTag = "series_apply", modifier = Modifier.weight(1f, fill = false),
                    enabled = chosen.isNotEmpty() && (!sync || groups.isNotEmpty()), onClick = {
                        val write = Manifest.permission.WRITE_EXTERNAL_STORAGE
                        if (!sync && Build.VERSION.SDK_INT < 29 && context.checkSelfPermission(write) != PackageManager.PERMISSION_GRANTED)
                            permission.launch(write)
                        else run()
                    })
            }
        }
    }
}

@Composable
internal fun SeriesStatus(vm: FortnoxViewModel, state: SeriesSession) {
    val context = LocalContext.current
    val progress = state.progress
    val result = state.result
    val canStop = progress?.label in listOf("Импорт", "Экспорт")
    val stop = { if (canStop) vm.stopBatch() }
    if (progress != null) {
        Dialog(onDismissRequest = stop, properties = DialogProperties(dismissOnClickOutside = false)) {
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${progress.label} · ${progress.done} / ${progress.total}", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                if (progress.total == 1) LinearProgressIndicator(Modifier.fillMaxWidth(), color = StudioAccent, trackColor = ControlIdle)
                else LinearProgressIndicator(progress = { progress.done.toFloat() / progress.total },
                    modifier = Modifier.fillMaxWidth(), color = StudioAccent, trackColor = ControlIdle)
                if (canStop) LiquidGlassChip(if (state.stopping) "Остановка…" else "Остановить",
                    onClick = stop, enabled = !state.stopping)
            }
        }
    } else if (state.message != null || result != null) {
        Dialog(onDismissRequest = vm::dismissResult) {
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.message?.let { Text(it, color = TextPrimary) }
                if (result != null) {
                    Text("Сохранено · ${result.saved}", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    if (result.failed.isNotEmpty()) {
                        val failed = result.failed.take(5).toSet()
                        val names = state.frames.filter { it.id in failed }.joinToString("\n") { it.displayName }
                        Text("Ошибки · ${result.failed.size}\n$names", color = TextSecondary)
                        LiquidGlassChip("Повторить неудачные", onClick = { vm.exportSeries(context, result.failed.toSet(), result.quality) })
                    }
                    if (result.remaining.isNotEmpty()) LiquidGlassChip("Продолжить · ${result.remaining.size}",
                        onClick = { vm.exportSeries(context, result.remaining.toSet(), result.quality) })
                }
                LiquidGlassChip("Готово", primaryAction = true, onClick = vm::dismissResult)
            }
        }
    }
}
