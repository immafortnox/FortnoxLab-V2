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
import com.example.io.RecentPlatesStore
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun SeriesStrip(vm: FortnoxViewModel, session: SeriesSession, enabled: Boolean, quality: ExportQualityPreset, loading: Boolean) {
    if (session.frames.isEmpty()) return
    val context = LocalContext.current
    var action by rememberSaveable(session.series) { mutableStateOf("") }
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
                    SeriesThumb(frame, i, frame.id == session.active, picked, enabled,
                        onTap = { if (frame.id != session.active || loading) vm.openRecentPlate(context, frame) },
                        onSelect = toggle)
                }
            }
        }
        IconButton(onClick = { action = "sync" }, enabled = enabled && !loading,
            modifier = Modifier.size(44.dp).testTag("series_sync")) {
            Icon(Icons.Rounded.ContentCopy, "Скопировать обработку", tint = TextPrimary, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = { action = "export" }, enabled = enabled && !loading,
            modifier = Modifier.size(44.dp).testTag("series_export")) {
            BadgedBox(badge = {
                if (selected.isNotEmpty()) Badge(containerColor = StudioAccent, contentColor = ControlSelectedInk) {
                    Text(selected.size.toString())
                }
            }) { Icon(Icons.Rounded.FileDownload, "Экспорт серии", tint = TextPrimary) }
        }
    }
    if (action.isNotBlank()) SeriesReview(vm, session, action == "sync", quality) { action = "" }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeriesThumb(frame: RecentPlateItem, index: Int, active: Boolean, picked: Boolean, enabled: Boolean,
                        onTap: () -> Unit, onSelect: () -> Unit) {
    val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, frame.thumbPath) {
        value = withContext(Dispatchers.IO) { RecentPlatesStore.decodeThumbnail(frame.thumbPath)?.asImageBitmap() }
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
private fun SeriesReview(vm: FortnoxViewModel, session: SeriesSession, sync: Boolean,
                         initial: ExportQualityPreset, close: () -> Unit) {
    val context = LocalContext.current
    val frames = remember(session.frames, sync, session.active) {
        session.frames.filter { !sync || it.id != session.active }
    }
    val all = remember(frames) { frames.mapTo(mutableSetOf()) { it.id } }
    var targets by rememberSaveable { mutableStateOf(ArrayList(if (session.selected.isEmpty()) all else session.selected.intersect(all))) }
    val chosen = remember(targets) { targets.toSet() }
    var groups by rememberSaveable { mutableStateOf(ArrayList(TransferGroup.defaults)) }
    var quality by rememberSaveable { mutableStateOf(initial) }
    val run = {
        vm.selectFrames(if (chosen == all) emptySet() else chosen)
        if (sync) vm.syncFrames(context, chosen, groups.toSet()) else vm.exportSeries(context, chosen, quality)
        close()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) run() else vm.notifyUserMessage("Нужен доступ к хранилищу")
    }
    Dialog(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (sync) "Синхронизация" else "Экспорт серии",
                style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sync) Text("Эталон · " + session.frames.first { it.id == session.active }.displayName,
                    color = TextSecondary, style = controlLabelStyle(), maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Выбрано · ${chosen.size} из ${all.size}", Modifier.weight(1f),
                        style = controlLabelStyle(), color = TextPrimary)
                    LiquidGlassChip(if (chosen == all) "Снять" else "Все",
                        onClick = { targets = if (chosen == all) arrayListOf() else ArrayList(all) })
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(frames, key = { _, f -> f.id }) { i, f ->
                        val toggle = { targets = ArrayList(if (f.id in chosen) chosen - f.id else chosen + f.id) }
                        SeriesThumb(f, i, false, f.id in chosen, true, toggle, toggle)
                    }
                }
                HorizontalDivider(color = GridHairline)
                if (sync) {
                    if (session.canUndo) TextButton(onClick = { close(); vm.undoSync(context) },
                        modifier = Modifier.testTag("undo_sync")) { Text("Отменить последнюю синхронизацию", color = TextPrimary) }
                    TransferGroup.entries.forEach { group ->
                        if (group == TransferGroup.EXPOSURE) HorizontalDivider(color = GridHairline)
                        val checked = group in groups
                        Row(Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("copy_${group.name}")
                            .clickable { groups = ArrayList(if (checked) groups - group else groups + group) }
                            .semantics { selected = checked }, verticalAlignment = Alignment.CenterVertically) {
                            Text(group.title, Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(
                                checkedColor = StudioAccent, checkmarkColor = ControlSelectedInk, uncheckedColor = TextSecondary))
                        }
                    }
                } else ExportQualityPreset.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { quality = option }
                        .semantics { selected = quality == option }, verticalAlignment = Alignment.CenterVertically) {
                        Text(option.label, Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        if (quality == option) Icon(Icons.Rounded.Check, null, tint = StudioAccent)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) { Icon(Icons.Rounded.Close, "Отмена", tint = TextSecondary) }
                LiquidGlassChip(if (sync) "Применить · ${chosen.size}" else "Экспорт · ${chosen.size}",
                    primaryAction = true, testTag = "series_apply", modifier = Modifier.weight(1f),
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
            Column(Modifier.fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${progress.label} · ${progress.done} / ${progress.total}", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { progress.done.toFloat() / progress.total },
                    modifier = Modifier.fillMaxWidth(), color = StudioAccent, trackColor = ControlIdle)
                if (canStop) LiquidGlassChip(if (state.stopping) "Остановка…" else "Остановить",
                    onClick = stop, enabled = !state.stopping)
            }
        }
    } else if (state.message != null || result != null) {
        Dialog(onDismissRequest = vm::dismissResult) {
            Column(Modifier.fillMaxWidth().liquidGlassSurface(FortnoxShapes.Panel).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.message?.let { Text(it, color = TextPrimary) }
                if (result != null) {
                    Text("Сохранено · ${result.saved}", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    if (result.failed.isNotEmpty()) {
                        val names = state.frames.filter { it.id in result.failed.take(5) }.joinToString("\n") { it.displayName }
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
