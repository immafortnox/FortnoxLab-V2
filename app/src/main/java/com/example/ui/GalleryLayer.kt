package com.example.ui

import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.io.*
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlin.math.roundToInt

internal class PreviewAnchor {
    var bounds by mutableStateOf(Rect.Zero)
    var galleryVisible by mutableStateOf(false)
}
private data class Flight(val bitmap: ImageBitmap, val start: Rect, val uri: Uri?)
private enum class Shelf(val label: String) {
    RECENT("Недавние"), ALBUMS("Альбомы"), SERIES("Серии")
}

@Composable
internal fun GalleryLayer(
    open: Boolean, anchor: PreviewAnchor, source: Uri?, projects: List<RecentPlateItem>,
    dismiss: () -> Unit, manage: () -> Unit,
    onImport: (List<Uri>) -> Unit, restore: (RecentPlateItem) -> Unit
) {
    val progress = remember { Animatable(0f) }
    var flight by remember { mutableStateOf<Flight?>(null) }
    var mounted by remember { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext
    val thumbs = remember { GalleryThumbs() }
    val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    LaunchedEffect(open) {
        if (open) {
            mounted = true
            if (app.galleryAccess() != GalleryAccess.FULL) {
                thumbs.clear()
                flight = null
            }
            if (source == null || source != flight?.uri) flight = null
        }
        progress.animateTo(if (open) 1f else 0f, FortnoxMotion.photoSpring())
        if (open) flight = null else mounted = false
    }
    if (!open && !mounted) return
    // Includes both ends of an interrupted or system-scaled transition.
    DisposableEffect(anchor) {
        anchor.galleryVisible = true
        onDispose { anchor.galleryVisible = false }
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        holder.SaveableStateProvider("gallery") {
            GalleryBrowser(open, projects, thumbs, dismiss, manage, { shot, uris, project ->
                if (open) {
                    flight = shot
                    dismiss()
                    if (project != null) restore(project) else onImport(uris)
                }
            }, Modifier.graphicsLayer {
                val p = progress.value.coerceIn(0f, 1f)
                alpha = p
                translationY = if (flight == null) (1f - p) * 44.dp.toPx() else 0f
            })
        }
        // Only a cached thumbnail is drawn here. Import and GL start on the same tap.
        flight?.takeIf { !open || it.uri == source }?.let { shot ->
            val image = shot.bitmap
            Canvas(Modifier.fillMaxSize()) {
                val viewport = anchor.bounds
                if (viewport.isEmpty) return@Canvas
                val t = 1f - progress.value.coerceIn(0f, 1f)
                val fit = minOf(viewport.width / image.width, viewport.height / image.height)
                val end = Rect(
                    viewport.center - Offset(image.width * fit / 2, image.height * fit / 2),
                    Size(image.width * fit, image.height * fit)
                )
                val rect = androidx.compose.ui.geometry.lerp(shot.start, end, t).translate(-origin)
                val scale = maxOf(rect.width / image.width, rect.height / image.height)
                val w = (image.width * scale).roundToInt()
                val h = (image.height * scale).roundToInt()
                clipRect(rect.left, rect.top, rect.right, rect.bottom) {
                    drawImage(image, dstOffset = IntOffset((rect.center.x - w/2f).roundToInt(),
                        (rect.center.y - h/2f).roundToInt()), dstSize = IntSize(w, h),
                        alpha = ((1f - t) * 4f).coerceIn(0f, 1f))
                }
            }
        }
    }
}

@Composable
private fun GalleryBrowser(
    open: Boolean, projects: List<RecentPlateItem>, thumbs: GalleryThumbs, dismiss: () -> Unit, manage: () -> Unit,
    choose: (Flight?, List<Uri>, RecentPlateItem?) -> Unit, modifier: Modifier
) {
    val app = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var access by remember { mutableStateOf(app.galleryAccess()) }
    var epoch by remember { mutableIntStateOf(0) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(Shelf.RECENT) }
    var album by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<Long>()) }
    var multi by rememberSaveable { mutableStateOf(false) }
    var index by remember { mutableStateOf(GalleryIndex()) }
    fun refresh() {
        val next = app.galleryAccess()
        if (access != next || next == GalleryAccess.LIMITED) {
            if (next == GalleryAccess.NONE) {
                selected = arrayListOf()
                multi = false
                album = null
            }
            index = GalleryIndex()
            thumbs.clear()
        }
        access = next
        epoch++
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        attempted = true
        refresh()
    }
    DisposableEffect(owner, open, access) {
        val lifecycle = LifecycleEventObserver { _, event ->
            if (open && event == Lifecycle.Event.ON_RESUME) refresh()
        }
        owner.lifecycle.addObserver(lifecycle)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { epoch++ }
        }
        val observe = open && access != GalleryAccess.NONE
        if (observe) app.contentResolver.registerContentObserver(mediaCollection, true, observer)
        onDispose {
            owner.lifecycle.removeObserver(lifecycle)
            if (observe) app.contentResolver.unregisterContentObserver(observer)
        }
    }
    LaunchedEffect(open, epoch, access) {
        if (!open || access == GalleryAccess.NONE) return@LaunchedEffect
        if (index.photos.isNotEmpty()) delay(160)
        // Lazy grid prefetch uses the main Looper. Keep the collector on Main
        // even when hosted by an unconfined frame clock. The producer uses IO.
        withContext(Dispatchers.Main.immediate) {
            galleryIndex(app).catch { emit(GalleryIndex(loading = false, failed = true)) }.collect { result ->
                if (!result.loading || index.photos.isEmpty()) index = result
                if (!result.loading && !result.failed) {
                    if (selected.isNotEmpty()) {
                        selected = ArrayList(selected.filter { result.ids.binarySearch(it) >= 0 })
                    }
                    if (album !in result.albums) album = null
                }
            }
        }
    }
    fun cancelSelection() { multi = false; selected = arrayListOf() }
    fun back() {
        when {
            album != null -> album = null
            multi -> cancelSelection()
            else -> dismiss()
        }
    }
    BackHandler(open) { back() }
    val density = LocalDensity.current
    val threshold = with(density) { 96.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    var tracking by remember { mutableStateOf(false) }
    val displacement = animateFloatAsState(drag, if (tracking) snap() else FortnoxMotion.panelSpring(),
        label = "gallery_drag")
    val series = remember(projects) { projects.filter { it.seriesId != null }.groupBy { it.seriesId } }
    val recents = rememberLazyGridState()
    val albums = rememberLazyGridState()
    val frames = rememberLazyGridState()
    val inside = key(album) { rememberLazyGridState() }
    val grid = when {
        album != null -> inside
        tab == Shelf.ALBUMS -> albums
        tab == Shelf.SERIES -> frames
        else -> recents
    }
    val covers = tab == Shelf.ALBUMS && album == null
    val items = remember(index, tab, album) {
        when {
            covers -> index.albums.values.map { it.first() }
            album != null -> index.albums[album].orEmpty()
            else -> index.photos
        }
    }
    val positions = remember(selected) { selected.withIndex().associate { it.value to it.index + 1 } }
    fun toggle(id: Long) {
        selected = ArrayList(if (id in positions) selected - id else selected + id)
    }
    Column(modifier.fillMaxSize().graphicsLayer { translationY = displacement.value }
        .background(EditorField)
        // Keep empty space from forwarding touches to the canvas below the gallery.
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
        .windowInsetsPadding(WindowInsets.safeDrawing).semantics { paneTitle = "Галерея" }
        .testTag("studio_gallery")) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp)
            .draggable(rememberDraggableState { drag = (drag + it).coerceIn(0f, threshold * 2) },
                Orientation.Vertical, onDragStarted = { tracking = true },
                onDragStopped = { velocity ->
                    tracking = false
                    if (drag >= threshold || velocity > threshold * 9) back()
                    drag = 0f
                }), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::back, modifier = Modifier.testTag("gallery_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", tint = TextPrimary)
            }
            Text(album?.let { index.titles[it] } ?: "Галерея", color = TextPrimary,
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
            if (projects.isNotEmpty() && !multi) IconButton(onClick = manage) {
                Icon(Icons.Rounded.History, "Проекты и черновики", tint = TextSecondary)
            }
            if (tab != Shelf.SERIES && access != GalleryAccess.NONE) TextButton(
                onClick = { if (multi) cancelSelection() else multi = true },
                modifier = Modifier.testTag("gallery_select")
            ) { Text(if (multi) "Отмена" else "Выбрать", color = TextPrimary) }
        }
        if (album == null) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Shelf.entries.forEach { shelf ->
                val active = tab == shelf
                val fill by androidx.compose.animation.animateColorAsState(
                    if (active) ControlSelectedCard else Color.Transparent,
                    FortnoxMotion.pillSpring(), label = "gallery_tab")
                Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).tactileGlassPress()
                    .testTag("gallery_" + shelf.name).semantics { this.selected = active }
                    .clickable(role = Role.Tab, enabled = !multi || shelf != Shelf.SERIES) { tab = shelf }
                    .padding(vertical = 6.dp).background(fill, CircleShape).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center) {
                    Text(shelf.label, style = MaterialTheme.typography.labelLarge,
                        color = if (active) TextPrimary else TextSecondary)
                }
            }
        }
        val library = tab != Shelf.SERIES
        if (library && access == GalleryAccess.LIMITED) {
            TextButton(onClick = { request.launch(mediaPermissions()) }) {
                Text("Доступ к части фото · Изменить", color = TextPrimary)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when {
                library && access == GalleryAccess.NONE -> Column(
                    Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Откройте доступ к фото на устройстве", color = TextSecondary)
                    TextButton(onClick = { request.launch(mediaPermissions()) }) {
                        Text("Разрешить доступ", color = TextPrimary)
                    }
                    if (attempted) TextButton(onClick = {
                        app.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + app.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Настройки приложения", color = TextSecondary) }
                }
                library && index.failed -> TextButton(onClick = { refresh() }) {
                    Text("Не удалось загрузить фото · Повторить", color = TextPrimary)
                }
                library && items.isEmpty() && index.loading -> CircularProgressIndicator(color = TextPrimary)
                library && items.isEmpty() -> Text("Здесь пока нет фото", color = TextSecondary)
                !library && series.isEmpty() -> Text("Выберите несколько фото для серии", color = TextSecondary)
                else -> LazyVerticalGrid(GridCells.Adaptive(if (covers || !library) 148.dp else 108.dp),
                    state = grid, modifier = Modifier.fillMaxSize().testTag("gallery_grid"),
                    contentPadding = PaddingValues(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (!library) {
                        items(series.values.toList(), key = { "series:" + it.first().seriesId }) { group ->
                            val frame = group.first()
                            GalleryTile(thumbs, grid, null, frame, frame.displayName + " · " + group.size, null,
                                onTap = { choose(it, emptyList(), frame) })
                        }
                    } else items(items, key = { it.id }) { photo ->
                        val label = if (covers) index.titles[photo.album] + " · " + index.albums[photo.album]?.size else null
                        GalleryTile(thumbs, grid, photo, null, label, positions[photo.id], onTap = {
                            when {
                                covers -> album = photo.album
                                multi -> toggle(photo.id)
                                else -> choose(it, listOf(photo.uri), null)
                            }
                        }, hold = if (covers) null else ({ multi = true; toggle(photo.id) }))
                    }
                }
            }
        }
        if (multi) {
            val ready = selected.isNotEmpty() && !index.loading && !index.failed && access != GalleryAccess.NONE
            Button(onClick = {
                val uris = selected.map { android.content.ContentUris.withAppendedId(mediaCollection, it) }
                cancelSelection()
                choose(null, uris, null)
            }, enabled = ready, colors = ButtonDefaults.buttonColors(containerColor = StudioActionFill,
                contentColor = ControlSelectedInk), modifier = Modifier.padding(12.dp).fillMaxWidth()
                .heightIn(min = 48.dp).testTag("gallery_import")) {
                Text(if (selected.size > 1) "Открыть серию · " + selected.size else "Открыть фото")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryTile(
    cache: GalleryThumbs, grid: LazyGridState, photo: GalleryPhoto?, project: RecentPlateItem?, label: String?, number: Int?,
    onTap: (Flight?) -> Unit, hold: (() -> Unit)? = null
) {
    val app = LocalContext.current.applicationContext
    val key = if (photo != null) "media:${photo.id}:${photo.modified}" else "project:${project?.id}:${project?.timestampMs}"
    // Read arriving pixels only in draw, so scrolling does not recompose each cell.
    var bitmap by remember(key) { mutableStateOf(cache.peek(key)?.asImageBitmap()) }
    val opacity = remember(key) { Animatable(if (bitmap == null) 0f else 1f) }
    LaunchedEffect(key) {
        if (bitmap == null) {
            // During a fling, let short-lived cells leave before scheduling provider work.
            if (grid.isScrollInProgress) delay(75)
            withContext(Dispatchers.Main.immediate) {
                val image = cache.load(app, key, photo, project) ?: return@withContext
                bitmap = image.asImageBitmap()
            }
            if (bitmap == null) return@LaunchedEffect
            if (grid.isScrollInProgress) opacity.snapTo(1f)
            else opacity.animateTo(1f, FortnoxMotion.thumbnailSpring())
        }
    }
    val bounds = remember { PreviewAnchor() }
    val scale = animateFloatAsState(if (number != null) .92f else 1f, FortnoxMotion.pressSpring(), label = "selection")
    Column(Modifier.clip(RoundedCornerShape(5.dp)).tactileGlassPress()
        .testTag(if (label != null) "cover_$key" else "photo_${photo?.id}")
        .semantics {
            contentDescription = label ?: photo?.title.orEmpty()
            selected = number != null
            number?.let { stateDescription = "Выбрано · $it" }
        }.combinedClickable(role = Role.Button, onLongClick = hold, onLongClickLabel = "Выбрать несколько",
            onClick = { onTap(bitmap?.let { Flight(it, bounds.bounds, photo?.uri) }) })) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(ControlSubtle)
            .onGloballyPositioned { bounds.bounds = it.boundsInRoot() }) {
            Canvas(Modifier.fillMaxSize()) {
                val image = bitmap ?: return@Canvas
                val side = minOf(image.width, image.height)
                val target = (size.width * scale.value).roundToInt()
                val inset = (size.width.roundToInt() - target) / 2
                drawImage(image, srcOffset = IntOffset((image.width - side)/2, (image.height - side)/2),
                    srcSize = IntSize(side, side), dstOffset = IntOffset(inset, inset),
                    dstSize = IntSize(target, target), alpha = opacity.value)
            }
            if (number != null) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)
                .size(26.dp).background(StudioAccent, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", color = ControlSelectedInk, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (label != null) Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, color = TextPrimary,
            style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(8.dp))
    }
}
