package com.example.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import android.app.Activity
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.key
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Tune
import com.example.EffectToolItem
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.*
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ColorSubGroup
import com.example.CurveChannel
import com.example.FilmPreset
import com.example.withPortraitRegions
import com.example.FortnoxParams
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.HslColorBand
import com.example.LabControlTab
import com.example.LightSubGroup
import com.example.R
import com.example.SplitTonePalette
import com.example.gl.CropAspectPreset
import com.example.gl.CropDragHandle
import com.example.gl.FortnoxGlRenderer
import com.example.gl.FortnoxGlTextureView
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameRatio
import com.example.gl.GeometryMath
import com.example.io.UprightMode
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlIdle
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSelectedInk
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.EditorField
import com.example.ui.theme.DarkroomPanel
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.GlassGrabberHandle
import com.example.ui.theme.GridHairline
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.HudScrimBorder
import com.example.ui.theme.HalationRed
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioActionFill
import com.example.ui.theme.StudioTrough
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class PendingExitAction {
    OPEN_GALLERY,
    EXIT_APP
}

// Both the catalog and filmstrip have uniform item sizes. Expose just the
// clipped edge on adjacent steps, including an item just beyond the viewport.
internal suspend fun LazyListState.revealItem(index: Int) {
    val layout = layoutInfo
    val first = layout.visibleItemsInfo.firstOrNull()
    if (first == null) {
        scrollToItem(index)
        return
    }
    val start = first.offset + (index - first.index) * (first.size + layout.mainAxisItemSpacing)
    val end = start + first.size
    val bottom = layout.viewportEndOffset - layout.afterContentPadding
    val distance = when {
        start < 0 -> start
        end > bottom -> (end - bottom).coerceAtMost(start)
        else -> 0
    }
    if (distance != 0) scrollBy(distance.toFloat())
}

@Composable
private fun rememberCatalogPosition(category: com.example.PresetCategory, query: String): LazyListState {
    var selected: LazyListState? = null
    for (entry in com.example.PresetCategory.entries) {
        val state = key(entry) { rememberLazyListState() }
        if (entry == category) selected = state
    }
    return if (query.isBlank()) checkNotNull(selected) else key(category, query.trim()) { rememberLazyListState() }
}

@Composable
fun FortnoxScreen(
    viewModel: FortnoxViewModel,
    modifier: Modifier = Modifier,
    onOpenGallery: (() -> Unit)? = null,
    onExitApp: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingExitAction by rememberSaveable { mutableStateOf<PendingExitAction?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.ensureInitialPlateLoaded(context)
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.flushDraft(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val series by viewModel.series.collectAsStateWithLifecycle()
    SeriesStatus(viewModel, series)
    val previewAnchor = remember { PreviewAnchor() }
    var galleryOpen by rememberSaveable { mutableStateOf(false) }
    var showGalleryDialog by rememberSaveable { mutableStateOf(false) }
    val openLibrary = {
        if (onOpenGallery != null) onOpenGallery()
        else if (!series.busy && !uiState.exportBusy) galleryOpen = true
    }

    val importCubeLutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            FortnoxHaptics.shutterConfirm(hostView)
            viewModel.importCubeLutFromUri(context, uri)
        }
    }

    val exportCubeLutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            FortnoxHaptics.shutterConfirm(hostView)
            viewModel.exportCurrentLookAsCubeLut(context, uri)
        }
    }

    val launchImportCubeLut = {
        try {
            importCubeLutLauncher.launch(arrayOf("*/*"))
        } catch (_: Exception) {
            viewModel.notifyUserMessage("На устройстве не найден файловый менеджер")
        }
    }

    val launchExportCubeLut = {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                viewModel.exportCurrentLookAsCubeLut(context)
            } else {
                exportCubeLutLauncher.launch(viewModel.suggestedCubeLutFileName())
            }
        } catch (_: Exception) {
            viewModel.notifyUserMessage("На устройстве не найден файловый менеджер")
        }
    }

    var showBatch by rememberSaveable(series.series) { mutableStateOf(false) }
    if (showBatch && series.frames.size > 1) {
        SeriesReview(viewModel, series, false) { showBatch = false }
    }
    val writePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.savePhoto(context)
        else viewModel.notifyUserMessage("Нужен доступ к хранилищу")
    }

    val performExitApp = {
        if (onExitApp != null) {
            onExitApp.invoke()
        } else {
            (context as? Activity)?.finish()
        }
    }

    var showStudioMenuSheet by rememberSaveable { mutableStateOf(false) }
    var showArchiveSheet by rememberSaveable { mutableStateOf(false) }
    var archiveSheetInitialTab by rememberSaveable { mutableStateOf(ArchiveSheetTab.HIDDEN) }
    // Stay on the same tools while comparing frames of one series.
    val panelKey = series.series ?: uiState.plateLoadSequence
    var isPanelOpen by remember(panelKey) { mutableStateOf(false) }
    var showAppliedEdits by remember(uiState.plateLoadSequence) { mutableStateOf(false) }
    var appliedEffectSettings by remember(uiState.plateLoadSequence) { mutableStateOf<EffectToolItem?>(null) }
    var selectedEffect by remember(panelKey, uiState.activeTab, isPanelOpen, showAppliedEdits) {
        mutableStateOf<EffectEntry?>(null)
    }
    // A diagnostic mask belongs to its inspector, including when entered from Applied edits.
    val inspector = if (showAppliedEdits) appliedEffectSettings else selectedEffect?.tool
    LaunchedEffect(inspector, isPanelOpen) {
        val map = uiState.params.diagnosticMode
        if ((map == 1 && inspector != EffectToolItem.HALATION) ||
            (map == 2 && inspector != EffectToolItem.BLOOM)) viewModel.cycleDiagnosticMode()
    }
    // Category changes and searches may temporarily replace the catalog. Keep their scroll positions separate.
    val presetListState = rememberCatalogPosition(uiState.selectedPresetCategory, uiState.presetSearchQuery)

    LaunchedEffect(isPanelOpen, showAppliedEdits) {
        if (!isPanelOpen || showAppliedEdits) viewModel.cancelSpotlightPlacement()
        if (!isPanelOpen && uiState.activeTab == LabControlTab.GEOMETRY) {
            viewModel.cancelGeometrySession()
        }
    }
    val closeEditorPanel: () -> Unit = {
        if (viewModel.uiState.value.activeTab == LabControlTab.GEOMETRY) viewModel.cancelGeometrySession()
        showAppliedEdits = false
        appliedEffectSettings = null
        isPanelOpen = false
    }
    val selectEditorTab: (LabControlTab) -> Unit = { tab ->
        val currentTab = viewModel.uiState.value.activeTab
        val wasShowingEdits = showAppliedEdits
        showAppliedEdits = false
        appliedEffectSettings = null
        if (isPanelOpen && !wasShowingEdits && currentTab == tab) {
            closeEditorPanel()
        } else {
            if (currentTab == LabControlTab.GEOMETRY) viewModel.cancelGeometrySession()
            viewModel.selectTab(tab)
            if (tab == LabControlTab.GEOMETRY) viewModel.beginGeometrySession()
            isPanelOpen = true
        }
    }

    // Защита от случайного выхода по системной кнопке «Назад»
    BackHandler(
        enabled = (series.frames.isEmpty() && uiState.hasUnsavedChanges) ||
            pendingExitAction != null ||
            showGalleryDialog ||
            showStudioMenuSheet ||
            showArchiveSheet ||
            isPanelOpen
    ) {
        when {
            showGalleryDialog -> showGalleryDialog = false
            showArchiveSheet -> showArchiveSheet = false
            showStudioMenuSheet -> showStudioMenuSheet = false
            selectedEffect != null -> selectedEffect = null
            showAppliedEdits && appliedEffectSettings != null -> appliedEffectSettings = null
            showAppliedEdits -> closeEditorPanel()
            pendingExitAction != null -> pendingExitAction = null
            isPanelOpen && uiState.activeTab == LabControlTab.FILTERS && uiState.isPresetSearchVisible ->
                viewModel.togglePresetSearch()
            isPanelOpen -> closeEditorPanel()
            uiState.hasUnsavedChanges -> {
                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                pendingExitAction = PendingExitAction.EXIT_APP
            }
        }
    }

    if (showGalleryDialog) {
        StudioGallerySourceDialog(
            recentPlates = uiState.recentPlates,
            activeSeries = series.series,
            onRemoveSeries = { key ->
                showGalleryDialog = false
                viewModel.removeSeries(context, key)
            },
            hostView = hostView,
            onDismiss = { showGalleryDialog = false },
            onSelectRecent = { item ->
                showGalleryDialog = false
                galleryOpen = false
                viewModel.openRecentPlate(context, item)
            },
            onClearRecent = {
                viewModel.clearRecentPlates(context)
                showGalleryDialog = false
            },
            onOpenVisualGallery = {
                showGalleryDialog = false
                galleryOpen = true
            }
        )
    }

    if (showStudioMenuSheet) {
        val totalArchivable = remember(viewModel.presets, uiState.userRecipes) {
            (uiState.userRecipes + viewModel.presets).count { it.id != "bypass_raw" }
        }
        StudioMenuSheetDialog(
            totalArchivableCount = totalArchivable,
            archivedCount = uiState.archivedPresetIds.size,
            hostView = hostView,
            onDismiss = { showStudioMenuSheet = false },
            onOpenArchive = {
                showStudioMenuSheet = false
                archiveSheetInitialTab = ArchiveSheetTab.HIDDEN
                showArchiveSheet = true
            },
            onOpenManageCatalog = {
                showStudioMenuSheet = false
                archiveSheetInitialTab = ArchiveSheetTab.MANAGE
                showArchiveSheet = true
            },
            filterMenu = uiState.activeTab == LabControlTab.FILTERS,
            onSavePreset = {
                showStudioMenuSheet = false
                viewModel.quickSaveCurrentAsUserPreset(context)
            },
            onResetPreset = if (uiState.activePresetId != "bypass_raw" || uiState.activeFilterId != "bypass_raw") {
                {
                    showStudioMenuSheet = false
                    viewModel.applyFilterOrPreset(viewModel.presets.first())
                }
            } else null,
            activeLutTitle = uiState.customLut?.title,
            onImportCubeLut = {
                showStudioMenuSheet = false
                launchImportCubeLut()
            },
        )
    }

    if (showArchiveSheet) {
        PresetArchiveSheetDialog(
            allPresets = viewModel.presets,
            userRecipes = uiState.userRecipes,
            archivedPresetIds = uiState.archivedPresetIds,
            initialTab = archiveSheetInitialTab,
            hostView = hostView,
            onDismiss = { showArchiveSheet = false },
            onToggleArchive = { presetId ->
                viewModel.toggleArchivePreset(presetId, context)
            },
            onRestorePreset = { presetId ->
                viewModel.restorePreset(presetId, context)
            },
            onRestoreAll = {
                viewModel.restoreAllArchivedPresets(context)
            }
        )
    }

    if (pendingExitAction != null) {
        UnsavedChangesLiquidGlassDialog(
            hostView = hostView,
            openingPhoto = pendingExitAction == PendingExitAction.OPEN_GALLERY,
            onCancel = { pendingExitAction = null },
            onConfirmExit = {
                viewModel.flushDraft(context)
                val action = pendingExitAction
                pendingExitAction = null
                when (action) {
                    PendingExitAction.OPEN_GALLERY -> openLibrary()
                    PendingExitAction.EXIT_APP -> performExitApp()
                    null -> Unit
                }
            }
        )
    }

    Box(modifier.fillMaxSize()) {
    BoxWithConstraints(
        modifier = Modifier
            .then(if (galleryOpen) Modifier.clearAndSetSemantics { } else Modifier)
            .fillMaxSize()
            .background(EditorField)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val sideBySide = maxWidth >= 680.dp && maxHeight < 600.dp && maxWidth >= maxHeight * 1.3f
        val controlsWidth = if (sideBySide) (maxWidth * 0.44f).coerceIn(332.dp, 440.dp) else 0.dp
        val previewSurfaceWidth = maxWidth - controlsWidth
        val previewSurfaceHeight = maxHeight
        val isCompactViewport = maxHeight < 600.dp
        val editorInset = FortnoxGlassMetrics.screenInset(maxWidth)
        val bottomPadding = if (isCompactViewport) 4.dp else 10.dp
        val panelGap = if (isCompactViewport) 4.dp else 6.dp
        val showStrip = series.frames.isNotEmpty() && !uiState.params.isGeometryEditActive
        val stripHeight = if (!showStrip) 0.dp else if (series.folded) maxOf(44.dp, FortnoxGlassMetrics.ChipHeight) else 56.dp
        val strip: @Composable () -> Unit = {
            if (showStrip) SeriesStrip(viewModel, series, !uiState.exportBusy && !series.busy,
                uiState.isLoadingImage)
        }
        val availableHeight = (maxHeight - stripHeight - FortnoxGlassMetrics.TopBarHeight -
            FortnoxGlassMetrics.DockHeight - bottomPadding - panelGap * 2).coerceAtLeast(0.dp)
        // Preserve space for controls on short screens without a step at 300 dp.
        val shortWindowAllowance = minOf(availableHeight * 0.72f, 216.dp)
        val panelHeight = maxOf(availableHeight * 0.48f, shortWindowAllowance).coerceAtMost(380.dp)
        val openPhoto = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            if (viewModel.uiState.value.hasUnsavedChanges && series.frames.isEmpty()) {
                pendingExitAction = PendingExitAction.OPEN_GALLERY
            } else {
                openLibrary()
            }
            Unit
        }
        val openStudioMenu: () -> Unit = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            showStudioMenuSheet = true
        }
        val effectiveDims = remember(
            uiState.imageWidth,
            uiState.imageHeight,
            uiState.params.quarterTurns,
            uiState.params.cropLeft,
            uiState.params.cropTop,
            uiState.params.cropRight,
            uiState.params.cropBottom,
            uiState.params.galleryFrame
        ) {
            if (uiState.imageWidth <= 0 || uiState.imageHeight <= 0) {
                null
            } else {
                uiState.effectiveFramedLayout?.let { it.canvasWidth to it.canvasHeight }
            }
        }
        val toolbar: @Composable () -> Unit = {
            StudioTopBar(
                hasPhoto = uiState.bitmap != null,
                effectiveDims = effectiveDims,
                loading = uiState.isLoadingImage,
                raw = uiState.isRawDng,
                modifier = Modifier.widthIn(max = 720.dp),
                showAppliedEdits = showAppliedEdits,
                onOpenAppliedEdits = {
                    if (showAppliedEdits) {
                        closeEditorPanel()
                    } else {
                        if (viewModel.uiState.value.activeTab == LabControlTab.GEOMETRY) {
                            viewModel.cancelGeometrySession()
                            viewModel.selectTab(LabControlTab.EFFECTS)
                        }
                        appliedEffectSettings = null
                        showAppliedEdits = true
                        isPanelOpen = true
                    }
                },
                onOpenPhotoPicker = openPhoto,
                exportEnabled = !uiState.exportBusy && !series.busy && (!isPanelOpen || uiState.activeTab != LabControlTab.GEOMETRY),
                onExportSeries = if (series.frames.size > 1) ({ showBatch = true }) else null,
                onExportImage = {
                    val write = android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                    when {
                        series.frames.size > 1 && series.selected.isNotEmpty() -> showBatch = true
                        android.os.Build.VERSION.SDK_INT < 29 &&
                            context.checkSelfPermission(write) != android.content.pm.PackageManager.PERMISSION_GRANTED ->
                            writePermission.launch(write)
                        else -> viewModel.savePhoto(context)
                    }
                }
            )
        }
        // Comparison belongs to this preview only. Edits, history and export use the actual settings.
        var comparing by remember(uiState.plateLoadSequence, uiState.params, uiState.customLut) {
            mutableStateOf(false)
        }
        val previewState = if (comparing) uiState.copy(
            params = uiState.params.copy(isSplitEnabled = true, splitPosition = 1f, diagnosticMode = 0)
        ) else uiState
        val preview: @Composable (Modifier) -> Unit = { frame ->
            Box(
                modifier = frame.onGloballyPositioned { previewAnchor.bounds = it.boundsInRoot() }
            ) {
                OpenGlViewportCanvas(
                    anchor = previewAnchor,
                    uiState = previewState,
                    hostView = hostView,
                    surfaceWidth = previewSurfaceWidth,
                    surfaceHeight = previewSurfaceHeight,
                    onTransformGesture = viewModel::onTransformGesture,
                    onResetZoom = viewModel::resetViewportTransform,
                    onUpdateCropRect = viewModel::updateCropRect,
                    onHoldOriginalChanged = { comparing = it },
                    onSetSpotlightCenter = viewModel::setSpotlightCenterAtPoint
                )

                if (uiState.bitmap == null && !uiState.isLoadingImage) {
                    Box(
                        Modifier
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyPickerInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .tactileGlassPress(interactionSource = emptyPickerInteraction, pressedScale = 0.94f)
                                .height(48.dp)
                                .studioHudSurface(shape = CircleShape)
                                .clickable(
                                    interactionSource = emptyPickerInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    openPhoto()
                                }
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.gallery_sheet_title),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        var historyOpen by remember(uiState.plateLoadSequence) { mutableStateOf(false) }
        val openHistory = { historyOpen = true }
        if (historyOpen) {
            val project = remember { viewModel.history() }
            val labels = remember { viewModel.historyLabels(project) }
            StudioDialog(onDismissRequest = { historyOpen = false }) {
                Column(Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    .liquidGlassSurface(FortnoxShapes.Panel).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("История", Modifier.weight(1f), color = TextPrimary,
                            style = MaterialTheme.typography.titleLarge)
                        LiquidGlassIconButton(icon = Icons.Rounded.Close, contentDescription = "Закрыть",
                            isActive = false, onClick = { historyOpen = false })
                    }
                    LazyColumn(Modifier.heightIn(max = 380.dp).testTag("edit_history"),
                        state = rememberLazyListState((labels.lastIndex - project.index - 2).coerceAtLeast(0))) {
                        items(labels.size) { position ->
                            val index = labels.lastIndex - position
                            val selected = index == project.index
                            Row(Modifier.fillMaxWidth().clip(FortnoxShapes.InnerTile)
                                .background(if (selected) ControlActive else Color.Transparent)
                                .semantics { this.selected = selected }
                                .testTag("history_step_$index").clickable {
                                    viewModel.jumpToEdit(index)
                                    historyOpen = false
                                }.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.widthIn(min = 30.dp).padding(end = 6.dp)) {
                                    if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = StudioAccent)
                                    else Text(index.toString(), style = controlLabelStyle(), color = TextSecondary)
                                }
                                Text(labels[index], Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                    color = if (index > project.index) TextSecondary else TextPrimary)
                            }
                        }
                    }
                }
            }
        }
        val undo = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            viewModel.undoLastAction()
        }
        val redo = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            viewModel.redoLastAction()
        }
        val resetZoom = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            viewModel.resetViewportTransform()
        }
        val cycleDiagnostic = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            viewModel.cycleDiagnosticMode()
        }
        val resetAll = {
            hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            viewModel.resetAllParameters()
        }
        val undoArchive = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            viewModel.undoLastArchive(context)
        }
        val collapsedHud: @Composable (Modifier) -> Unit = { hudModifier ->
            CollapsedCanvasLiquidHudRow(
                uiState = uiState,
                onResetZoom = resetZoom,
                onCycleDiagnostic = cycleDiagnostic,
                onResetAll = resetAll,
                onHistory = openHistory,
                onUndo = undo,
                onRedo = redo,
                modifier = hudModifier
            )
        }
        val collapsedToolsHeight = maxOf(FortnoxGlassMetrics.OrbSize, LocalMinimumInteractiveComponentSize.current)
        // Start a replacement photo at its final fit size, even if the previous panel was open.
        val toolAreaHeight by key(uiState.plateLoadSequence) {
            animateDpAsState(
                targetValue = if (isPanelOpen) panelHeight + panelGap * 2 else collapsedToolsHeight,
                animationSpec = FortnoxMotion.panelSpring(),
                label = "editor_tool_area_height"
            )
        }
        val photo: @Composable (Modifier) -> Unit = { frame ->
            Box(frame.clipToBounds()) {
                preview(Modifier.fillMaxSize())
                if (isPanelOpen && (showAppliedEdits || uiState.activeTab != LabControlTab.GEOMETRY)) {
                    HistoryCapsule(
                        uiState, undo, redo, resetAll, openHistory,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp - panelGap)
                    )
                }
                if (isPanelOpen && uiState.activeTab != LabControlTab.GEOMETRY) {
                    ViewportFloatingHud(
                        uiState = previewState,
                        presets = viewModel.presets,
                        hostView = hostView,
                        onResetZoom = resetZoom,
                        onCycleDiagnostic = cycleDiagnostic,
                        onOpenFiltersTab = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (!isPanelOpen || showAppliedEdits || uiState.activeTab != LabControlTab.FILTERS) {
                                selectEditorTab(LabControlTab.FILTERS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!isPanelOpen || uiState.activeTab != LabControlTab.GEOMETRY) {
                    ViewportStatusBannerPill(
                        uiState = uiState,
                        onDismissBanner = viewModel::clearStatusBanner,
                        onUndoArchive = undoArchive,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = if (isPanelOpen) FortnoxGlassMetrics.OrbSize + 20.dp - panelGap else 10.dp)
                    )
                }
            }
        }
        val sheet: @Composable (Modifier) -> Unit = { sheetModifier ->
            StudioFloatingLiquidSheet(
                uiState = uiState,
                viewModel = viewModel,
                presets = viewModel.presets,
                hostView = hostView,
                presetListState = presetListState,
                showAppliedEdits = showAppliedEdits,
                selectedEffect = selectedEffect,
                onSelectEffect = { selectedEffect = it },
                appliedEffectSettings = appliedEffectSettings,
                onSelectAppliedEffect = { appliedEffectSettings = it },
                onOpenEditTab = selectEditorTab,
                onClose = closeEditorPanel,
                onConfirmGeometry = {
                    viewModel.confirmGeometryCrop()
                    isPanelOpen = false
                },
                onOpenStudioMenu = openStudioMenu,
                onImportCubeLut = launchImportCubeLut,
                onExportCubeLut = launchExportCubeLut,
                modifier = sheetModifier
            )
        }
        val dock: @Composable (Dp) -> Unit = { horizontalPadding ->
            StudioLiquidDock(
                uiState = uiState,
                isPanelOpen = isPanelOpen && !showAppliedEdits,
                hostView = hostView,
                onSelectTab = selectEditorTab,
                horizontalPadding = horizontalPadding
            )
        }

        if (sideBySide) {
            // Keep the preview surface stable while switching tools in a short, wide window.
            Row(Modifier.fillMaxSize()) {
                photo(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.width(controlsWidth).fillMaxHeight().padding(vertical = bottomPadding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    toolbar()
                    strip()
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = panelGap),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPanelOpen) {
                            sheet(Modifier.fillMaxSize())
                        } else if (uiState.bitmap != null) {
                            collapsedHud(Modifier.fillMaxWidth().height(collapsedToolsHeight))
                        }
                    }
                    dock(8.dp)
                }
            }
            return@BoxWithConstraints
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (isCompactViewport) 2.dp else 4.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            toolbar()
            strip()
            photo(Modifier.weight(1f).fillMaxWidth())
            Box(
                Modifier.fillMaxWidth().layout { measurable, constraints ->
                    val height = toolAreaHeight.roundToPx().coerceIn(constraints.minHeight, constraints.maxHeight)
                    val child = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(child.width, height) { child.placeRelative(0, 0) }
                }.clipToBounds(),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (isPanelOpen) {
                    sheet(
                        Modifier
                            .wrapContentHeight(Alignment.Bottom, unbounded = true)
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = editorInset, vertical = panelGap)
                            .height(panelHeight)
                    )
                } else {
                    if (uiState.bitmap != null) collapsedHud(Modifier.fillMaxSize())
                }
            }
            dock(editorInset)
        }
    }
    GalleryLayer(
        open = galleryOpen, anchor = previewAnchor, source = uiState.sourceUri, projects = uiState.recentPlates,
        dismiss = { galleryOpen = false }, manage = { showGalleryDialog = true },
        onImport = { viewModel.importPhotos(context, it) },
        restore = { viewModel.openRecentPlate(context, it) }
    )
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun HeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .background(if (isSelected) ControlSelectedCard else Color.Transparent)
            .tactileGlassPress(interactionSource = interaction, enabled = enabled)
            .combinedClickable(
                interactionSource = interaction, indication = LocalIndication.current, enabled = enabled,
                onLongClickLabel = if (onLongClick != null) "Экспорт серии" else null,
                onLongClick = onLongClick, onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = if (enabled) TextPrimary else TextDisabled, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun StudioTopBar(
    hasPhoto: Boolean,
    effectiveDims: Pair<Int, Int>?,
    loading: Boolean,
    raw: Boolean,
    showAppliedEdits: Boolean,
    onOpenAppliedEdits: () -> Unit,
    onOpenPhotoPicker: () -> Unit,
    onExportSeries: (() -> Unit)?,
    onExportImage: () -> Unit,
    exportEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val subtitleText = when {
        loading -> "Загрузка…"
        effectiveDims != null -> {
            val suffix = if (raw) " · DNG" else ""
            "${effectiveDims.first} × ${effectiveDims.second}$suffix"
        }
        else -> ""
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val title = stringResource(R.string.app_name)
        val titleStyle = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 20.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val subtitleStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val isNarrowBar = maxWidth < 380.dp || density.fontScale > 1.15f
        val barInset = FortnoxGlassMetrics.screenInset(maxWidth)
        val barGap = if (isNarrowBar) 4.dp else 8.dp
        val clusterWidth = 96.dp
        val titleWidth = remember(title, titleStyle, density, textMeasurer) {
            with(density) { textMeasurer.measure(title, titleStyle).size.width.toDp() }
        }
        val centerWidth = maxWidth - (barInset + barGap) * 2 - clusterWidth * 2

        val leftPickerButton: @Composable (Modifier) -> Unit = { btnMod ->
            Row(
                modifier = btnMod.width(clusterWidth).clip(CircleShape).background(ControlSubtle),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HeaderAction(
                    icon = Icons.Outlined.Image,
                    contentDescription = stringResource(R.string.cd_load_image),
                    onClick = onOpenPhotoPicker,
                    testTag = "load_image_button"
                )
                HeaderAction(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Правки",
                    enabled = hasPhoto,
                    isSelected = showAppliedEdits,
                    onClick = onOpenAppliedEdits,
                    testTag = "applied_edits_button"
                )
            }
        }

        val centerIdentity: @Composable (Modifier) -> Unit = { colMod ->
            Column(
                modifier = colMod,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = titleStyle,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleText.isNotEmpty()) Text(
                    text = subtitleText,
                    style = subtitleStyle,
                    color = if (raw) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val topBarVerticalPad = if (FortnoxGlassMetrics.compactHeight) 0.dp else 4.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FortnoxGlassMetrics.TopBarHeight)
                .padding(horizontal = barInset, vertical = topBarVerticalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(barGap)
        ) {
            leftPickerButton(Modifier)
            if (centerWidth >= titleWidth) {
                centerIdentity(Modifier.weight(1f))
            } else {
                Box(Modifier.weight(1f).semantics { contentDescription = if (subtitleText.isEmpty()) title else "$title, $subtitleText" },
                    contentAlignment = Alignment.Center) {
                    val compactTitle = if (effectiveDims == null) title else "${effectiveDims.first}×${effectiveDims.second}"
                    val singleLineWidth = remember(compactTitle, subtitleStyle, density, textMeasurer) {
                        with(density) { textMeasurer.measure(compactTitle, subtitleStyle).size.width.toDp() }
                    }
                    val wrap = effectiveDims != null && singleLineWidth > centerWidth
                    Text(
                        if (wrap) compactTitle.replace("×", "\n× ") else compactTitle,
                        style = subtitleStyle,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = if (wrap) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(Modifier.width(clusterWidth), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.background(ControlSubtle, CircleShape)) {
                    HeaderAction(
                        icon = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.action_export_image),
                        enabled = exportEnabled && hasPhoto,
                        onClick = onExportImage,
                        onLongClick = onExportSeries,
                        testTag = "export_image_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenGlViewportCanvas(
    anchor: PreviewAnchor,
    uiState: FortnoxUiState,
    hostView: View,
    surfaceWidth: Dp,
    surfaceHeight: Dp,
    onTransformGesture: (Float, Float, Float) -> Unit,
    onResetZoom: () -> Unit,
    onUpdateCropRect: (Float, Float, Float, Float) -> Unit,
    onHoldOriginalChanged: (Boolean) -> Unit,
    onSetSpotlightCenter: (Float, Float) -> Unit
) {
    val glViewRef = remember { arrayOfNulls<FortnoxGlTextureView>(1) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRenderedGlFrame by remember { mutableStateOf(false) }
    var glInitFailed by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableIntStateOf(1) }
    var canvasHeightPx by remember { mutableIntStateOf(1) }
    var activeCropHandle by remember { mutableStateOf(CropDragHandle.NONE) }
    var isMultiTouchOrPanActive by remember { mutableStateOf(false) }

    val changeComparison by rememberUpdatedState(onHoldOriginalChanged)
    val currentParams by rememberUpdatedState(uiState.params)
    val baseParams = remember(uiState.params) { uiState.params.forRendering() }
    val plate = uiState.bitmap
    var portraits by remember(plate) { mutableStateOf(emptyList<Float>()) }
    val infrared = baseParams.isEffectActive(EffectToolItem.INFRARED)
    LaunchedEffect(plate, infrared) {
        if (plate != null && infrared) {
            portraits = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                com.example.PortraitRegions.detect(plate)
            }
        }
    }
    val renderingParams = remember(baseParams, portraits) { baseParams.withPortraitRegions(portraits) }
    val currentImageW by rememberUpdatedState(uiState.imageWidth)
    val currentImageH by rememberUpdatedState(uiState.imageHeight)
    val hasBitmap by rememberUpdatedState(uiState.bitmap != null)
    val isSpotlightActive by rememberUpdatedState(uiState.isSpotlightPlacementActive)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glViewRef[0]?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glViewRef[0]?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val swappedAxes = (uiState.params.quarterTurns % 2) != 0
    val baseW = (if (swappedAxes) uiState.imageHeight else uiState.imageWidth).coerceAtLeast(1).toFloat()
    val baseH = (if (swappedAxes) uiState.imageWidth else uiState.imageHeight).coerceAtLeast(1).toFloat()
    val fullImageAspect = baseW / baseH
    val canvasAspect = canvasWidthPx.toFloat() / canvasHeightPx.toFloat().coerceAtLeast(1f)

    val imageRectInCanvas: Rect = remember(canvasWidthPx, canvasHeightPx, fullImageAspect) {
        val fitScaleX: Float
        val fitScaleY: Float
        if (fullImageAspect > canvasAspect) {
            fitScaleX = 1.0f
            fitScaleY = canvasAspect / fullImageAspect
        } else {
            fitScaleX = fullImageAspect / canvasAspect
            fitScaleY = 1.0f
        }
        val imgW = canvasWidthPx * fitScaleX
        val imgH = canvasHeightPx * fitScaleY
        val left = (canvasWidthPx - imgW) * 0.5f
        val top = (canvasHeightPx - imgH) * 0.5f
        Rect(left, top, left + imgW, top + imgH)
    }

    val cropParams = uiState.params
    val cropCenter = imageRectInCanvas.center + Offset(
        cropParams.panX * canvasWidthPx / 2f,
        -cropParams.panY * canvasHeightPx / 2f
    )
    val cropHalfWidth = imageRectInCanvas.width * cropParams.zoom / 2f
    val cropHalfHeight = imageRectInCanvas.height * cropParams.zoom / 2f
    val cropImageRect = Rect(
        cropCenter.x - cropHalfWidth,
        cropCenter.y - cropHalfHeight,
        cropCenter.x + cropHalfWidth,
        cropCenter.y + cropHalfHeight
    )
    val updatedCropRect by rememberUpdatedState(cropImageRect)
    val comparisonBounds by rememberUpdatedState(
        if (cropParams.isGeometryEditActive) Rect.Zero else {
            val w = (baseW * (cropParams.cropRight - cropParams.cropLeft).coerceIn(0.1f, 1f)).roundToInt()
            val h = (baseH * (cropParams.cropBottom - cropParams.cropTop).coerceIn(0.1f, 1f)).roundToInt()
            val layout = GeometryMath.computeFramedLayout(w, h, cropParams.galleryFrame)
            val (sx, sy) = GeometryMath.computeViewportQuadScaleForCanvas(
                canvasWidthPx, canvasHeightPx, layout.canvasWidth, layout.canvasHeight
            )
            val width = sx * canvasWidthPx * cropParams.zoom
            val height = sy * canvasHeightPx * cropParams.zoom
            Rect(
                cropCenter.x + (layout.innerLeft - 0.5f) * width,
                cropCenter.y + (layout.innerTop - 0.5f) * height,
                cropCenter.x + (layout.innerRight - 0.5f) * width,
                cropCenter.y + (layout.innerBottom - 0.5f) * height
            )
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("opengl_viewport_canvas")
            .semantics {
                if (plate != null && !cropParams.isGeometryEditActive && !uiState.isSpotlightPlacementActive) {
                    contentDescription = "Фото. Удерживайте для сравнения с оригиналом"
                    stateDescription = if (cropParams.isSplitEnabled) "Оригинал" else "Предпросмотр"
                }
            }
            .onSizeChanged { size ->
                canvasWidthPx = size.width.coerceAtLeast(1)
                canvasHeightPx = size.height.coerceAtLeast(1)
                glViewRef[0]?.setPreviewSize(canvasWidthPx, canvasHeightPx)
            }
            .pointerInput(uiState.plateLoadSequence, uiState.params.isGeometryEditActive) {
                if (uiState.params.isGeometryEditActive) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val rect = updatedCropRect
                            val p = currentParams
                            val cLeft = rect.left + p.cropLeft * rect.width
                            val cTop = rect.top + p.cropTop * rect.height
                            val cRight = rect.left + p.cropRight * rect.width
                            val cBottom = rect.top + p.cropBottom * rect.height
                            val hitR = 44.dp.toPx()

                            activeCropHandle = when {
                                hypot(startOffset.x - cLeft, startOffset.y - cTop) < hitR -> CropDragHandle.TOP_LEFT
                                hypot(startOffset.x - cRight, startOffset.y - cTop) < hitR -> CropDragHandle.TOP_RIGHT
                                hypot(startOffset.x - cLeft, startOffset.y - cBottom) < hitR -> CropDragHandle.BOTTOM_LEFT
                                hypot(startOffset.x - cRight, startOffset.y - cBottom) < hitR -> CropDragHandle.BOTTOM_RIGHT
                                abs(startOffset.x - cLeft) < hitR && startOffset.y in cTop..cBottom -> CropDragHandle.LEFT_EDGE
                                abs(startOffset.x - cRight) < hitR && startOffset.y in cTop..cBottom -> CropDragHandle.RIGHT_EDGE
                                abs(startOffset.y - cTop) < hitR && startOffset.x in cLeft..cRight -> CropDragHandle.TOP_EDGE
                                abs(startOffset.y - cBottom) < hitR && startOffset.x in cLeft..cRight -> CropDragHandle.BOTTOM_EDGE
                                startOffset.x in cLeft..cRight && startOffset.y in cTop..cBottom -> CropDragHandle.MOVE_INTERIOR
                                else -> CropDragHandle.NONE
                            }
                            if (activeCropHandle != CropDragHandle.NONE) {
                                FortnoxHaptics.apertureDetent(hostView)
                            }
                        },
                        onDragEnd = { activeCropHandle = CropDragHandle.NONE },
                        onDragCancel = { activeCropHandle = CropDragHandle.NONE },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val rect = updatedCropRect
                            if (rect.width <= 1f || rect.height <= 1f) return@detectDragGestures
                            val dx = dragAmount.x / rect.width
                            val dy = dragAmount.y / rect.height
                            val p = currentParams
                            if (activeCropHandle == CropDragHandle.NONE) return@detectDragGestures

                            val prevL = p.cropLeft
                            val prevT = p.cropTop
                            val prevR = p.cropRight
                            val prevB = p.cropBottom

                            val swapped = (p.quarterTurns % 2) != 0
                            val rawImgW = (if (swapped) currentImageH else currentImageW).coerceAtLeast(1).toFloat()
                            val rawImgH = (if (swapped) currentImageW else currentImageH).coerceAtLeast(1).toFloat()
                            val imgAspect = rawImgW / rawImgH
                            val targetRatio = GeometryMath.resolveTargetAspectRatio(
                                preset = p.cropAspectPreset,
                                isInverted = p.isCropAspectInverted,
                                imageAspect = imgAspect
                            )
                            val draggedBounds = GeometryMath.dragCropRect(
                                handle = activeCropHandle,
                                currentLeft = prevL,
                                currentTop = prevT,
                                currentRight = prevR,
                                currentBottom = prevB,
                                dx = dx,
                                dy = dy,
                                targetAspectWidthToHeight = targetRatio,
                                imageAspect = imgAspect
                            )
                            val l = draggedBounds[0]
                            val t = draggedBounds[1]
                            val r = draggedBounds[2]
                            val b = draggedBounds[3]

                            // Tactile viewfinder alignment detents:
                            // (1) Crossing exact frame center while panning crop box
                            // (2) Touching outer frame hard-stop (0f / 1f) on any edge
                            val prevCenterX = (prevL + prevR) * 0.5f
                            val prevCenterY = (prevT + prevB) * 0.5f
                            val nextCenterX = (l + r) * 0.5f
                            val nextCenterY = (t + b) * 0.5f
                            val crossedCenter = activeCropHandle == CropDragHandle.MOVE_INTERIOR && (
                                ((prevCenterX < 0.5f && nextCenterX >= 0.5f) || (prevCenterX > 0.5f && nextCenterX <= 0.5f)) ||
                                ((prevCenterY < 0.5f && nextCenterY >= 0.5f) || (prevCenterY > 0.5f && nextCenterY <= 0.5f))
                            )
                            val hitOuterBoundary = (prevL > 0.002f && l <= 0.002f) ||
                                (prevT > 0.002f && t <= 0.002f) ||
                                (prevR < 0.998f && r >= 0.998f) ||
                                (prevB < 0.998f && b >= 0.998f)

                            if (crossedCenter) {
                                FortnoxHaptics.zeroDetent(hostView)
                            } else if (hitOuterBoundary) {
                                FortnoxHaptics.hardStop(hostView)
                            }

                            onUpdateCropRect(l, t, r, b)
                        }
                    )
                } else {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPos = firstDown.position
                        val slop = viewConfiguration.touchSlop
                        isMultiTouchOrPanActive = false
                        do {
                            val event = awaitPointerEvent()
                            val fingers = event.changes.count { it.pressed }
                            if (fingers > 0) {
                                val isMultiTouch = fingers >= 2
                                val movedPastSlop = !isMultiTouchOrPanActive && event.changes.any {
                                    it.pressed && (it.position - downPos).getDistanceSquared() > slop * slop
                                }
                                val isZoomedIn = currentParams.zoom > 1.01f
                                if (isMultiTouch || movedPastSlop) {
                                    if (!isMultiTouchOrPanActive) {
                                        isMultiTouchOrPanActive = true
                                        changeComparison(false)
                                    }
                                }
                                if (isMultiTouch || (isZoomedIn && isMultiTouchOrPanActive)) {
                                    val panChange = event.calculatePan()
                                    val zoomChange = if (isMultiTouch) event.calculateZoom() else 1f
                                    if (zoomChange == 1f && panChange == Offset.Zero) continue
                                    val normDx = (panChange.x / canvasWidthPx.toFloat()) * 2.0f
                                    val normDy = (panChange.y / canvasHeightPx.toFloat()) * 2.0f
                                    onTransformGesture(zoomChange, normDx, normDy)
                                    event.changes.forEach { change ->
                                        if (change.position != change.previousPosition) {
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            }
            .pointerInput(
                uiState.plateLoadSequence,
                uiState.params.isGeometryEditActive,
                uiState.isSpotlightPlacementActive
            ) {
                if (uiState.isSpotlightPlacementActive) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            if (hasBitmap) {
                                val rect = comparisonBounds
                                if (rect.contains(tapOffset) && rect.width > 1f && rect.height > 1f) {
                                    val relX = ((tapOffset.x - rect.left) / rect.width).coerceIn(0f, 1f)
                                    val relY = ((tapOffset.y - rect.top) / rect.height).coerceIn(0f, 1f)
                                    FortnoxHaptics.shutterConfirm(hostView)
                                    onSetSpotlightCenter(relX, relY)
                                }
                            }
                        }
                    )
                } else {
                    val holdTimeout = minOf(220L, viewConfiguration.longPressTimeoutMillis)
                    detectTapGestures(
                        onDoubleTap = {
                            if (!isMultiTouchOrPanActive) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                if (uiState.params.isGeometryEditActive) {
                                    onUpdateCropRect(0f, 0f, 1f, 1f)
                                } else {
                                    onResetZoom()
                                }
                            }
                        },
                        onPress = { down ->
                            if (comparisonBounds.contains(down) && !uiState.params.isGeometryEditActive &&
                                !isSpotlightActive &&
                                hasBitmap
                            ) {
                                coroutineScope {
                                    var held = false
                                    val holdJob = launch {
                                        delay(holdTimeout)
                                        if (!isMultiTouchOrPanActive && !currentParams.isGeometryEditActive) {
                                            held = true
                                            changeComparison(true)
                                        }
                                    }
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        holdJob.cancel()
                                        if (held) changeComparison(false)
                                    }
                                }
                            }
                        }
                    )
                }
            }
    ) {
        val fallbackBmp = uiState.bitmap
        if (fallbackBmp != null && !fallbackBmp.isRecycled && !hasRenderedGlFrame && !glInitFailed && renderingParams.isIdentity) {
            Image(
                bitmap = fallbackBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        val previewLut = uiState.customLut
        val updatePreview: (FortnoxGlTextureView) -> Unit = remember(
            plate, plate?.generationId, renderingParams, previewLut, anchor
        ) {
            { view ->
                view.setGalleryVisible(anchor.galleryVisible)
                view.syncRenderState(plate, renderingParams, previewLut)
            }
        }
        AndroidView(
            factory = { ctx ->
                FortnoxGlTextureView(
                    context = ctx,
                    renderer = FortnoxGlRenderer(),
                    onGlAvailabilityChanged = { glHealthy ->
                        if (glHealthy) {
                            hasRenderedGlFrame = true
                            glInitFailed = false
                        } else {
                            glInitFailed = true
                        }
                    }
                ).apply {
                    setPreviewSize(canvasWidthPx, canvasHeightPx)
                    glViewRef[0] = this
                }
            },
            update = updatePreview,
            onRelease = { view ->
                if (glViewRef[0] === view) glViewRef[0] = null
                view.shutdown()
            },
            // The panel resizes the clip, not the TextureView. A buffer still on screen
            // during the resize keeps its original pixel scale until the next GL draw.
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.Center, unbounded = true)
                .size(surfaceWidth, surfaceHeight)
        )

        // A failed window can still contain the previous filter. Cover it and try
        // the offscreen pipeline once. Keep the window attached for recovery.
        if (glInitFailed && plate != null && !plate.isRecycled) {
            val original = renderingParams.isSplitEnabled && renderingParams.splitPosition >= 0.995f
            val grade = renderingParams.normalizedForDirtyCheck()
            val lut = uiState.customLut
            val worker = remember { kotlinx.coroutines.Dispatchers.Default.limitedParallelism(1) }
            var recovered by remember(plate, grade, lut) { mutableStateOf<android.graphics.Bitmap?>(null) }
            var failed by remember(plate, grade, lut) { mutableStateOf(false) }
            var attempt by remember { mutableIntStateOf(0) }
            LaunchedEffect(plate, grade, lut, attempt) {
                failed = false
                recovered = kotlinx.coroutines.withContext(worker) {
                    FortnoxGlRenderer.renderFullResolutionExport(plate, grade, lut, maxDimension = 1280)
                }
                failed = recovered == null
            }
            val image = if (original) plate else recovered
            Box(Modifier.fillMaxSize().background(EditorField).graphicsLayer { clip = true },
                contentAlignment = Alignment.Center) {
                if (image == null) {
                    if (failed) {
                        Text("Ошибка предпросмотра · Повторить", color = TextSecondary,
                            modifier = Modifier.clickable {
                                glViewRef[0]?.retryPreview()
                                attempt++
                            }.padding(16.dp))
                    } else {
                        CircularProgressIndicator(Modifier.size(24.dp), color = TextSecondary)
                    }
                } else {
                    Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = renderingParams.zoom
                            scaleY = renderingParams.zoom
                            translationX = renderingParams.panX * size.width / 2f
                            translationY = -renderingParams.panY * size.height / 2f
                        }
                    )
                }
            }
        }

        if (uiState.params.isGeometryEditActive && currentImageW > 0 && currentImageH > 0) {
            CropAndPerspectiveOverlay(
                imageRect = cropImageRect,
                params = uiState.params,
                isDraggingCrop = activeCropHandle != CropDragHandle.NONE
            )
        }
    }
}

@Composable
private fun CropAndPerspectiveOverlay(
    imageRect: Rect,
    params: FortnoxParams,
    isDraggingCrop: Boolean = false
) {
    val cropAnimSpec = if (isDraggingCrop) {
        snap<Float>()
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val animLeft by animateFloatAsState(targetValue = params.cropLeft, animationSpec = cropAnimSpec, label = "cropLeft")
    val animTop by animateFloatAsState(targetValue = params.cropTop, animationSpec = cropAnimSpec, label = "cropTop")
    val animRight by animateFloatAsState(targetValue = params.cropRight, animationSpec = cropAnimSpec, label = "cropRight")
    val animBottom by animateFloatAsState(targetValue = params.cropBottom, animationSpec = cropAnimSpec, label = "cropBottom")

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("crop_perspective_overlay")
    ) {
        val cLeft = imageRect.left + animLeft * imageRect.width
        val cTop = imageRect.top + animTop * imageRect.height
        val cRight = imageRect.left + animRight * imageRect.width
        val cBottom = imageRect.top + animBottom * imageRect.height
        val cW = (cRight - cLeft).coerceAtLeast(1f)
        val cH = (cBottom - cTop).coerceAtLeast(1f)

        val hasTiltOrKeystone = abs(params.straightenDegrees) > 0.05f ||
            abs(params.verticalPerspective) > 0.01f ||
            abs(params.horizontalPerspective) > 0.01f

        val gridDivisions = if (hasTiltOrKeystone) 6 else 3
        val gridAlpha = if (hasTiltOrKeystone) 0.36f else 0.20f
        val gridColor = TextPrimary.copy(alpha = gridAlpha)

        for (i in 1 until gridDivisions) {
            val frac = i.toFloat() / gridDivisions.toFloat()
            val x = cLeft + cW * frac
            val y = cTop + cH * frac
            drawLine(gridColor, Offset(x, cTop), Offset(x, cBottom), strokeWidth = 0.8.dp.toPx())
            drawLine(gridColor, Offset(cLeft, y), Offset(cRight, y), strokeWidth = 0.8.dp.toPx())
        }

        drawRect(
            color = TextPrimary.copy(alpha = 0.72f),
            topLeft = Offset(cLeft, cTop),
            size = Size(cW, cH),
            style = Stroke(width = 1.dp.toPx())
        )

        val handleLen = 18.dp.toPx()
        val handleThick = 2.4.dp.toPx()
        val handleColor = TextPrimary

        drawLine(handleColor, Offset(cLeft, cTop), Offset(cLeft + handleLen, cTop), handleThick)
        drawLine(handleColor, Offset(cLeft, cTop), Offset(cLeft, cTop + handleLen), handleThick)
        drawLine(handleColor, Offset(cRight, cTop), Offset(cRight - handleLen, cTop), handleThick)
        drawLine(handleColor, Offset(cRight, cTop), Offset(cRight, cTop + handleLen), handleThick)
        drawLine(handleColor, Offset(cLeft, cBottom), Offset(cLeft + handleLen, cBottom), handleThick)
        drawLine(handleColor, Offset(cLeft, cBottom), Offset(cLeft, cBottom - handleLen), handleThick)
        drawLine(handleColor, Offset(cRight, cBottom), Offset(cRight - handleLen, cBottom), handleThick)
        drawLine(handleColor, Offset(cRight, cBottom), Offset(cRight, cBottom - handleLen), handleThick)
    }
}

@Composable
private fun ViewportFloatingHud(
    uiState: FortnoxUiState,
    presets: List<FilmPreset>,
    hostView: View,
    onResetZoom: () -> Unit,
    onCycleDiagnostic: () -> Unit,
    onOpenFiltersTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconSize = FortnoxGlassMetrics.HudIconSize
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (maxWidth < 380.dp || LocalDensity.current.fontScale > 1.15f) 8.dp else 16.dp)
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val allLooks = remember(uiState.userRecipes, presets) {
                uiState.userRecipes + presets
            }
            val activeLook = remember(uiState.activePresetId, uiState.activeFilterId, allLooks) {
                val idToFind = if (uiState.activePresetId != "bypass_raw") {
                    uiState.activePresetId
                } else {
                    uiState.activeFilterId
                }
                allLooks.find { it.id == idToFind } ?: com.example.DraftLooks.resolve(idToFind)
            }
            val passLabel = when {
                uiState.params.isSplitEnabled -> "Оригинал"
                uiState.params.diagnosticMode == 1 -> "Карта ореола"
                uiState.params.diagnosticMode == 2 -> "Карта свечения"
                else -> activeLook?.name.orEmpty()
            }
            val passAccent = when {
                uiState.params.isSplitEnabled -> StudioAccent
                uiState.params.diagnosticMode == 1 -> Color(uiState.params.halationColorMode.swatchHex)
                uiState.params.diagnosticMode == 2 -> Color(uiState.params.bloomGlowMode.swatchHex)
                else -> activeLook?.let { Color(it.accentHex) } ?: TextSecondary
            }
            val isDiagnosticOrSplit = uiState.params.diagnosticMode != 0 || uiState.params.isSplitEnabled
            val hasNamedLook = activeLook != null && activeLook.id != "bypass_raw"
            val showLeftHudPill = isDiagnosticOrSplit || (hasNamedLook && uiState.activeTab != LabControlTab.FILTERS)
            val isLeftPillClickable = uiState.params.diagnosticMode != 0 ||
                (!uiState.params.isSplitEnabled && uiState.activeTab != LabControlTab.FILTERS && hasNamedLook)
            val diagInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLeftHudPill,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.92f, animationSpec = FortnoxMotion.pillSpring()),
                    exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f)
                ) {
                    Row(
                        modifier = Modifier
                            .tactileGlassPress(
                                interactionSource = diagInteraction,
                                enabled = isLeftPillClickable,
                                pressedScale = 0.95f
                            )
                            .height(FortnoxGlassMetrics.IconButtonSize)
                            .clip(CircleShape)
                            .background(if (isDiagnosticOrSplit) ControlActive else ControlIdle)
                            .testTag("diagnostic_mode_chip")
                            .then(
                                if (isLeftPillClickable) {
                                    Modifier.clickable(
                                        interactionSource = diagInteraction,
                                        indication = LocalIndication.current,
                                        onClick = {
                                            if (uiState.params.diagnosticMode != 0) {
                                                onCycleDiagnostic()
                                            } else {
                                                onOpenFiltersTab()
                                            }
                                        }
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pillInk = TextPrimary
                        AnimatedVisibility(
                            visible = isDiagnosticOrSplit || hasNamedLook,
                            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.4f, animationSpec = FortnoxMotion.pillSpring()),
                            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.4f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(passAccent)
                            )
                        }
                        AnimatedContent(
                            targetState = passLabel,
                            transitionSpec = { FortnoxMotion.subtleSwap() },
                            label = "hud_pass_label"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = pillInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AnimatedVisibility(
                            visible = uiState.params.diagnosticMode != 0,
                            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.5f, animationSpec = FortnoxMotion.pillSpring()),
                            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.5f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Выключить карту",
                                tint = pillInk,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.params.zoom > 1.01f,
                enter = fadeIn(tween(150)) +
                    scaleIn(initialScale = 0.85f, animationSpec = FortnoxMotion.pillSpring()) +
                    expandHorizontally(animationSpec = FortnoxMotion.sizeSpring()),
                exit = fadeOut(tween(110)) +
                    scaleOut(targetScale = 0.85f) +
                    shrinkHorizontally(animationSpec = FortnoxMotion.sizeSpring())
            ) {
                val zoomInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactileGlassPress(interactionSource = zoomInteraction, pressedScale = 0.93f)
                        .height(FortnoxGlassMetrics.IconButtonSize)
                        .clip(CircleShape)
                        .background(ControlIdle)
                        .testTag("reset_zoom_chip")
                        .clickable(
                            interactionSource = zoomInteraction,
                            indication = LocalIndication.current,
                            onClick = onResetZoom
                        )
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomOutMap,
                        contentDescription = "Сбросить масштаб",
                        tint = TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f×", uiState.params.zoom),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

private fun canResetPreview(uiState: FortnoxUiState): Boolean =
    uiState.params.diagnosticMode != 0 || uiState.customLut != null ||
        uiState.params.disabledEffects.isNotEmpty() || uiState.params.canResetSpotlight ||
        uiState.params.editorial.lab.layers.isNotEmpty() || uiState.activeUprightMode != null ||
        uiState.params.cropAspectPreset != CropAspectPreset.FREE || uiState.params.isCropAspectInverted ||
        abs(uiState.params.filterIntensity - 1f) > 0.01f ||
        uiState.params.hasAnyEffectOrEdit ||
        uiState.params.hasLightAdjustments ||
        uiState.activePresetId != "bypass_raw" ||
        uiState.activeFilterId != "bypass_raw"

@Composable
private fun CollapsedCanvasLiquidHudRow(
    uiState: FortnoxUiState,
    onResetZoom: () -> Unit,
    onCycleDiagnostic: () -> Unit,
    onResetAll: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (uiState.params.zoom > 1.01f) {
            LiquidGlassOrbButton(
                icon = Icons.Rounded.ZoomOutMap,
                contentDescription = "Сбросить масштаб",
                onClick = onResetZoom,
                testTag = "reset_zoom_chip"
            )
        }
        if (uiState.params.diagnosticMode != 0) {
            LiquidGlassOrbButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Выключить диагностическую карту",
                onClick = onCycleDiagnostic,
                testTag = "diagnostic_mode_chip"
            )
        }
        HistoryCapsule(uiState, onUndo, onRedo, onResetAll, onHistory)
    }
}

@Composable
private fun HistoryCapsule(
    uiState: FortnoxUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canReset = canResetPreview(uiState)
    if (!uiState.canUndo && !uiState.canRedo && !canReset) return
    Row(
        modifier = modifier.height(FortnoxGlassMetrics.OrbSize).studioHudSurface(shape = CircleShape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassIconButton(
            icon = Icons.AutoMirrored.Filled.Undo,
            contentDescription = stringResource(R.string.cd_undo_step),
            isActive = true,
            modifier = Modifier.size(44.dp, FortnoxGlassMetrics.OrbSize),
            enabled = uiState.canUndo,
            onClick = onUndo,
            testTag = "undo_button"
        )
        LiquidGlassIconButton(
            icon = Icons.AutoMirrored.Filled.Redo,
            contentDescription = stringResource(R.string.cd_redo_step),
            isActive = true,
            modifier = Modifier.size(44.dp, FortnoxGlassMetrics.OrbSize),
            enabled = uiState.canRedo,
            onClick = onRedo,
            testTag = "redo_button"
        )
        LiquidGlassIconButton(
            icon = Icons.Rounded.History, contentDescription = "История правок",
            isActive = false, modifier = Modifier.size(44.dp, FortnoxGlassMetrics.OrbSize),
            enabled = uiState.canUndo || uiState.canRedo,
            onClick = onHistory, testTag = "history_button"
        )
        Box(Modifier.width(1.dp).height(16.dp).background(HudScrimBorder))
        LiquidGlassIconButton(
            icon = Icons.Rounded.RestartAlt,
            contentDescription = stringResource(R.string.cd_reset_params),
            isActive = false,
            modifier = Modifier.size(44.dp, FortnoxGlassMetrics.OrbSize),
            enabled = canReset,
            onClick = onResetAll,
            testTag = "reset_parameters_button"
        )
    }
}

@Composable
private fun ViewportStatusBannerPill(
    uiState: FortnoxUiState,
    onDismissBanner: () -> Unit,
    onUndoArchive: () -> Unit,
    modifier: Modifier = Modifier,
    allowArchiveUndo: Boolean = true,
    horizontalPadding: Dp = 16.dp
) {
    val isBusy = uiState.isSavingPhoto || uiState.isExportingLut || uiState.isLoadingImage ||
        uiState.isAnalyzingPerspective
    val showStatus = isBusy || uiState.statusBannerMessage != null
    val hasUndoArchive = allowArchiveUndo && !isBusy && uiState.lastArchivedPresetId != null

    val message = when {
        uiState.isSavingPhoto -> "Сохранение…"
        uiState.isExportingLut -> stringResource(R.string.lut3d_export_in_progress)
        uiState.isAnalyzingPerspective -> "Выравнивание…"
        uiState.isLoadingImage -> "Загрузка фото…"
        else -> uiState.statusBannerMessage
    }
    // Keep the outgoing content intact until the fade completes.
    var lastMessage by remember { mutableStateOf("") }
    LaunchedEffect(message) { if (message != null) lastMessage = message }
    AnimatedVisibility(
        visible = showStatus,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(110)),
        modifier = modifier.padding(horizontal = horizontalPadding)
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .studioHudSurface(shape = RoundedCornerShape(16.dp))
                .testTag("status_banner")
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clickable(enabled = !isBusy, onClickLabel = "Скрыть уведомление", onClick = onDismissBanner)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = StudioAccent
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = message ?: lastMessage,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (hasUndoArchive) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(StudioActionFill)
                        .testTag("undo_archive_banner_button")
                        .clickable(onClick = onUndoArchive)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_undo),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = ControlSelectedInk
                    )
                }

            }
        }
    }
}

@Composable
private fun StudioFloatingLiquidSheet(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    presets: List<FilmPreset>,
    hostView: View,
    presetListState: LazyListState,
    showAppliedEdits: Boolean,
    selectedEffect: EffectEntry?,
    onSelectEffect: (EffectEntry?) -> Unit,
    appliedEffectSettings: EffectToolItem?,
    onSelectAppliedEffect: (EffectToolItem?) -> Unit,
    onOpenEditTab: (LabControlTab) -> Unit,
    onClose: () -> Unit,
    onConfirmGeometry: () -> Unit,
    onOpenStudioMenu: () -> Unit,
    onImportCubeLut: () -> Unit,
    onExportCubeLut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sectionScroll = remember(uiState.plateLoadSequence) {
        mutableMapOf<Any, androidx.compose.foundation.ScrollState>()
    }
    val effectPositions = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val sheetShape = FortnoxShapes.Panel
    val localContext = LocalContext.current
    var recipeToRename by remember { mutableStateOf<FilmPreset?>(null) }
    var contextMenuPreset by remember { mutableStateOf<FilmPreset?>(null) }
    val closePanel by rememberUpdatedState(onClose)
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    recipeToRename?.let { targetRecipe ->
        RenameRecipeLiquidGlassDialog(
            recipe = targetRecipe,
            hostView = hostView,
            onCancel = { recipeToRename = null },
            onConfirmRename = { newName ->
                viewModel.renameUserRecipe(targetRecipe.id, newName, localContext)
                recipeToRename = null
            },
            onUpdateWithCurrentParams = {
                viewModel.updateUserRecipe(targetRecipe.id, localContext)
                recipeToRename = null
            }
        )
    }

    contextMenuPreset?.let { targetPreset ->
        PresetContextActionDialog(
            preset = targetPreset,
            isFavorite = uiState.favoritePresetIds.contains(targetPreset.id),
            hostView = hostView,
            onDismiss = { contextMenuPreset = null },
            onToggleFavorite = {
                viewModel.toggleFavoritePreset(targetPreset.id, localContext)
                contextMenuPreset = null
            },
            onArchive = {
                viewModel.archivePreset(targetPreset.id, localContext)
                contextMenuPreset = null
            },
            onRenameRecipe = if (targetPreset.isUserRecipe) {
                {
                    contextMenuPreset = null
                    recipeToRename = targetPreset
                }
            } else {
                null
            },
            onDeleteRecipe = if (targetPreset.isUserRecipe) {
                {
                    viewModel.deleteUserRecipe(targetPreset.id, localContext)
                    contextMenuPreset = null
                }
            } else {
                null
            }
        )
    }

    val compactSheet = FortnoxGlassMetrics.compactHeight
    val topPadding = if (compactSheet) 3.dp else 5.dp
    val bottomPadding = if (compactSheet) 4.dp else 6.dp
    val grabberHeight = if (compactSheet) 12.dp else 15.dp
    Column(
        modifier = modifier
            .clipToBounds()
            .liquidGlassSurface(shape = sheetShape)
            .testTag("floating_editor_panel")
            .padding(top = topPadding, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The header can close the panel without competing with content scrolling.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { cumulativeDrag = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            cumulativeDrag += dragAmount
                        },
                        onDragCancel = { cumulativeDrag = 0f },
                        onDragEnd = {
                            val totalDrag = cumulativeDrag
                            cumulativeDrag = 0f
                            if (totalDrag > 36.dp.toPx()) {
                                FortnoxHaptics.apertureDetent(hostView)
                                closePanel()
                            }
                        }
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(grabberHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        FortnoxHaptics.apertureDetent(hostView)
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(GlassGrabberHandle)
                )
            }

            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)) {
                val filterHeader = !showAppliedEdits && uiState.activeTab == LabControlTab.FILTERS
                if (filterHeader) {
                    FilterQuickControls(uiState, viewModel, hostView, onOpenStudioMenu)
                    return@BoxWithConstraints
                }
                val compactReset = maxWidth < with(LocalDensity.current) { 280.sp.toDp() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selectedEffect != null) {
                            LiquidGlassIconButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "К списку эффектов",
                                isActive = true,
                                onClick = { onSelectEffect(null) }
                            )
                        } else if (showAppliedEdits && appliedEffectSettings != null) {
                            LiquidGlassIconButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "К списку правок",
                                isActive = true,
                                onClick = { onSelectAppliedEffect(null) }
                            )
                        }
                        Text(
                            text = if (showAppliedEdits) appliedEffectSettings?.label ?: "Правки" else selectedEffect?.inspectorTitle ?: uiState.activeTab.title,
                            style = (if (compactSheet || selectedEffect != null || appliedEffectSettings != null) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, lineHeight = 20.sp)
                            }),
                            color = TextPrimary,
                            maxLines = if (selectedEffect != null || appliedEffectSettings != null) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
                    ) {
                        val inspectorTool = if (showAppliedEdits) appliedEffectSettings else selectedEffect?.tool
                        if (inspectorTool == EffectToolItem.GRAIN) {
                            LiquidGlassChip(
                                label = "Узор",
                                icon = Icons.Rounded.Refresh,
                                testTag = "reseed_grain_button",
                                onClick = {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    viewModel.randomizeGrainSeed()
                                }
                            )
                        }
                        if (showAppliedEdits && inspectorTool != null &&
                            inspectorTool != EffectToolItem.VINTAGE_OPTICS && inspectorTool != EffectToolItem.LAB_PRINT
                        ) {
                            LiquidGlassResetButton(
                                label = "Сброс",
                                isActive = uiState.params.canResetEffect(inspectorTool),
                                compact = true,
                                testTag = "reset_single_effect_${inspectorTool.name.lowercase(Locale.US)}",
                                contentDescription = "Сбросить: ${inspectorTool.label}",
                                onClick = {
                                    FortnoxHaptics.heavyReset(hostView)
                                    viewModel.resetSingleEffect(inspectorTool)
                                }
                            )
                        }
                        if (!showAppliedEdits) when (uiState.activeTab) {
                            LabControlTab.LIGHT -> {
                                val hasLightEdits = uiState.params.hasPureLightTabAdjustments || uiState.params.canResetSpotlight || uiState.isSpotlightPlacementActive
                                LiquidGlassResetButton(
                                    label = "Сброс",
                                    isActive = hasLightEdits,
                                    compact = true,
                                    testTag = "reset_light_button",
                                    contentDescription = "Сбросить настройки света",
                                    onClick = {
                                        FortnoxHaptics.heavyReset(hostView)
                                        viewModel.resetLightParameters()
                                    }
                                )
                            }
                            LabControlTab.COLOR -> {
                                val hasColorEdits = uiState.params.hasPureColorTabAdjustments
                                LiquidGlassResetButton(
                                    label = "Сброс",
                                    isActive = hasColorEdits,
                                    compact = true,
                                    testTag = "reset_color_button",
                                    contentDescription = "Сбросить настройки цвета",
                                    onClick = {
                                        FortnoxHaptics.heavyReset(hostView)
                                        viewModel.resetColorParameters()
                                    }
                                )
                            }
                            LabControlTab.EFFECTS -> {
                                LiquidGlassResetButton(
                                    label = if (selectedEffect == null) "Сбросить всё" else "Сброс",
                                    isActive = when {
                                        selectedEffect == null -> uiState.params.canResetEffects
                                        selectedEffect.mode != null -> uiState.params.canResetOptic(selectedEffect.mode)
                                        else -> uiState.params.canResetEffect(selectedEffect.tool)
                                    },
                                    compact = selectedEffect != null || compactReset,
                                    testTag = when {
                                        selectedEffect == null -> "reset_active_tab_button"
                                        selectedEffect.mode != null -> "reset_optic_${selectedEffect.id}"
                                        else -> "reset_single_effect_${selectedEffect.id}"
                                    },
                                    contentDescription = selectedEffect?.let { "Сбросить: ${it.label}" }
                                        ?: stringResource(R.string.cd_reset_tab),
                                    onClick = {
                                        FortnoxHaptics.heavyReset(hostView)
                                        when {
                                            selectedEffect == null -> viewModel.resetActiveTab()
                                            selectedEffect.mode != null -> viewModel.resetVintageOpticMode(selectedEffect.mode)
                                            else -> viewModel.resetSingleEffect(selectedEffect.tool)
                                        }
                                    }
                                )
                            }
                            LabControlTab.GEOMETRY -> {
                                val crop = uiState.params.isGeometryEditActive
                                val canResetCrop = uiState.activeUprightMode != null || uiState.params.hasCropAdjustments ||
                                    uiState.params.cropAspectPreset != CropAspectPreset.FREE ||
                                    uiState.params.isCropAspectInverted
                                LiquidGlassResetButton(
                                    label = "Сброс",
                                    isActive = if (crop) canResetCrop else uiState.params.hasGalleryFrame,
                                    compact = true,
                                    testTag = "reset_geometry_button",
                                    contentDescription = if (crop) "Сбросить обрезку и геометрию" else "Сбросить рамку",
                                    onClick = {
                                        FortnoxHaptics.heavyReset(hostView)
                                        if (crop) viewModel.resetGeometry(keepFrame = true) else viewModel.resetGalleryFrame()
                                    }
                                )
                            }
                            LabControlTab.FILTERS -> Unit
                        }
                        if (showAppliedEdits) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Закрыть правки",
                                isActive = false,
                                onClick = onClose
                            )
                        } else if (uiState.activeTab != LabControlTab.GEOMETRY) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.cd_studio_menu),
                                isActive = false,
                                testTag = "studio_menu_button",
                                onClick = onOpenStudioMenu
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = if (compactSheet) 4.dp else 6.dp)
        ) {
            if (showAppliedEdits) {
                AppliedEditsPanel(uiState, viewModel, hostView, appliedEffectSettings, onSelectAppliedEffect, onOpenEditTab, presets)
                return@Box
            }
            val tab = uiState.activeTab
            key(tab) {
                if (tab == LabControlTab.EFFECTS) {
                    effectPositions.SaveableStateProvider("effects") {
                        EffectsStudioSection(
                            selected = selectedEffect,
                            onSelect = onSelectEffect,
                            uiState = uiState,
                            viewModel = viewModel,
                            hostView = hostView,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (tab == LabControlTab.GEOMETRY) {
                    GeometryControlSection(uiState, viewModel, hostView, onClose, onConfirmGeometry)
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (tab == LabControlTab.FILTERS) {
                            val visiblePresets = remember(
                                presets, uiState.userRecipes, uiState.selectedPresetCategory,
                                if (uiState.selectedPresetCategory == com.example.PresetCategory.FAVORITES) uiState.favoritePresetIds else null,
                                uiState.archivedPresetIds, uiState.presetSearchQuery
                            ) {
                                viewModel.visiblePresetsFor(uiState)
                            }
                            val listScope = key(presetListState, visiblePresets) { rememberCoroutineScope() }
                            var reveal by remember(presetListState, visiblePresets) {
                                mutableStateOf<kotlinx.coroutines.Job?>(null)
                            }
                            fun step(delta: Int): Boolean {
                                if (visiblePresets.isEmpty()) return false
                                val index = viewModel.stepActivePreset(delta, visiblePresets)
                                reveal?.cancel()
                                if (index >= 0) reveal = listScope.launch { presetListState.revealItem(index) }
                                return true
                            }
                            PresetCategoryStrip(
                                selectedCategory = uiState.selectedPresetCategory,
                                isSearchVisible = uiState.isPresetSearchVisible,
                                searchQuery = uiState.presetSearchQuery,
                                searchResultsCount = visiblePresets.size,
                                hostView = hostView,
                                onSelectCategory = viewModel::selectPresetCategory,
                                onToggleSearch = viewModel::togglePresetSearch,
                                onSearchQueryChange = viewModel::updatePresetSearchQuery,
                            )
                            PresetList(
                                listState = presetListState,
                                visiblePresets = visiblePresets,
                                activeId = uiState.activePresetId.takeUnless { it == "bypass_raw" } ?: uiState.activeFilterId,
                                favorites = uiState.favoritePresetIds,
                                category = uiState.selectedPresetCategory,
                                searching = uiState.presetSearchQuery.isNotBlank(),
                                hostView = hostView,
                                onSelectPreset = {
                                    reveal?.cancel()
                                    viewModel.applyFilterOrPreset(it)
                                },
                                onLongPressPreset = { contextMenuPreset = it },
                                onToggleFavorite = { viewModel.toggleFavoritePreset(it, localContext) },
                                onRenameRecipe = { recipeToRename = it },
                                onClearSearch = { viewModel.updatePresetSearchQuery("") },
                                modifier = Modifier.fillMaxWidth().weight(1f)
                                    .semantics {
                                        customActions = listOf(
                                            CustomAccessibilityAction("Предыдущий пресет") { step(-1) },
                                            CustomAccessibilityAction("Следующий пресет") { step(1) }
                                        )
                                    }
                                    .pointerInput(visiblePresets, presetListState) {
                                        var distance = 0f
                                        val threshold = 56.dp.toPx()
                                        detectHorizontalDragGestures(
                                            onDragStart = { distance = 0f },
                                            onHorizontalDrag = { _, dx -> distance += dx },
                                            onDragEnd = {
                                                if (abs(distance) >= threshold) step(if (distance < 0) 1 else -1)
                                            }
                                        )
                                    }
                            )
                        } else {
                            when (tab) {
                                LabControlTab.LIGHT -> LightQuickModeStrip(
                                    uiState = uiState,
                                    hostView = hostView,
                                    onSelectSubGroup = viewModel::selectLightSubGroup,
                                    onAutoBalance = viewModel::autoBalanceLight
                                )
                                LabControlTab.COLOR -> ColorQuickModeStrip(
                                    uiState = uiState,
                                    hostView = hostView,
                                    onSelectSubGroup = viewModel::selectColorSubGroup
                                )
                                LabControlTab.FILTERS, LabControlTab.EFFECTS, LabControlTab.GEOMETRY -> Unit
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .height(0.85.dp)
                                    .background(HairlineSubtle)
                            )
                            val activeSubGroup = when (tab) {
                                LabControlTab.LIGHT -> uiState.selectedLightSubGroup
                                LabControlTab.COLOR -> uiState.selectedColorSubGroup
                                else -> null
                            }
                            val sheetScrollState = sectionScroll.getOrPut(activeSubGroup ?: tab) { androidx.compose.foundation.ScrollState(0) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(sheetScrollState)
                                    .padding(top = 6.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                when (tab) {
                                    LabControlTab.LIGHT -> LightControlSection(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        hostView = hostView
                                    )
                                    LabControlTab.COLOR -> ColorControlSection(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        hostView = hostView,
                                        onImportCubeLut = onImportCubeLut,
                                        onExportCubeLut = onExportCubeLut
                                    )
                                    LabControlTab.FILTERS, LabControlTab.EFFECTS, LabControlTab.GEOMETRY -> Unit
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
private fun StudioLiquidDock(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectTab: (LabControlTab) -> Unit,
    modifier: Modifier = Modifier,
    isPanelOpen: Boolean = true,
    horizontalPadding: Dp = 14.dp
) {
    val tabs = LabControlTab.entries
    val dockShape = FortnoxShapes.Dock
    val tabShape = FortnoxShapes.DockTab
    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(FortnoxGlassMetrics.DockHeight)
            .liquidGlassSurface(shape = dockShape, isElevated = true)
            .padding(4.dp)
    ) {
        val density = LocalDensity.current
        val navGap = with(density) { 4.dp.roundToPx().toDp() }
        val textMeasurer = rememberTextMeasurer()
        // Reserve the actual label widths, including the selected weight. Fit the
        // whole dock before falling back to scrolling at extreme accessibility scales.
        val base = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val (tabStyle, minimumWidths) = remember(maxWidth, density, textMeasurer, base) {
            with(density) {
                fun measure(style: androidx.compose.ui.text.TextStyle) = tabs.map {
                    maxOf(44.dp, textMeasurer.measure(it.title, style, softWrap = false).size.width.toDp() + 6.dp)
                }
                var style = base
                var sizes = measure(style)
                val floor = minOf(10.8f, 13f / fontScale)
                while (sizes.reduce { a, b -> a + b } + navGap * (tabs.size - 1) > maxWidth &&
                    style.fontSize.value > floor) {
                    style = base.copy(fontSize = maxOf(floor, style.fontSize.value - .3f).sp)
                    sizes = measure(style)
                }
                style to sizes
            }
        }
        val selectedTabIndex = tabs.indexOf(uiState.activeTab).coerceAtLeast(0)
        // Match Row's pixel rounding so the last label and selection stay aligned.
        val gapPx = with(density) { navGap.roundToPx() }
        val totalGap = with(density) { (gapPx * (tabs.size - 1)).toDp() }
        val widths = remember(maxWidth, minimumWidths, density) {
            with(density) {
                val available = maxWidth.roundToPx() - gapPx * (tabs.size - 1)
                val minima = minimumWidths.map { it.roundToPx() }
                val equal = available / tabs.size >= minima.max()
                val spare = (if (equal) available else available - minima.sum()).coerceAtLeast(0)
                minima.mapIndexed { index, minimum ->
                    val base = if (equal) 0 else minimum
                    (base + spare / tabs.size + if (index < spare % tabs.size) 1 else 0).toDp()
                }
            }
        }
        val navScroll = rememberScrollState()
        val selectedStart = widths.take(selectedTabIndex).fold(0.dp) { x, w -> x + w + navGap }
        val viewport = maxWidth
        LaunchedEffect(selectedTabIndex, widths, viewport, isPanelOpen) {
            if (!isPanelOpen) return@LaunchedEffect
            val start = with(density) { selectedStart.roundToPx() }
            val end = start + with(density) { (widths[selectedTabIndex] - viewport).roundToPx() }
            navScroll.animateScrollTo(navScroll.value.coerceIn(end.coerceAtMost(start), start))
        }

        Box(
            modifier = Modifier
                .horizontalScroll(navScroll)
                .width(widths.reduce { a, b -> a + b } + totalGap)
                .fillMaxHeight()
        ) {
            val pillOffset by animateDpAsState(
                targetValue = selectedStart,
                animationSpec = FortnoxMotion.pillSpring(),
                label = "dock_pill_offset"
            )
            val pillWidth by animateDpAsState(
                targetValue = widths[selectedTabIndex],
                animationSpec = FortnoxMotion.pillSpring(),
                label = "dock_pill_width"
            )
            val pillAlpha by animateFloatAsState(
                targetValue = if (isPanelOpen) 1f else 0f,
                animationSpec = tween(durationMillis = 150),
                label = "dock_pill_alpha"
            )
            Box(
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(pillOffset.roundToPx(), 0) }
                    .layout { measurable, constraints ->
                        // Read the animated width during measurement, outside dock composition.
                        val width = pillWidth.roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
                        val pill = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                        layout(width, pill.height) { pill.place(0, 0) }
                    }
                    .fillMaxHeight()
                    .graphicsLayer { alpha = pillAlpha }
                    .clip(tabShape)
                    .background(ControlSelectedCard)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(navGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isTabActive = uiState.activeTab == tab && isPanelOpen
                    val hasTabEffect = when (tab) {
                        LabControlTab.FILTERS -> uiState.activePresetId != "bypass_raw" ||
                            uiState.activeFilterId != "bypass_raw" ||
                            abs(uiState.params.pushProcess) > 0.01f
                        LabControlTab.LIGHT -> uiState.params.hasPureLightTabAdjustments
                        LabControlTab.COLOR -> uiState.params.hasPureColorTabAdjustments
                        LabControlTab.EFFECTS -> uiState.params.hasActiveEffects
                        LabControlTab.GEOMETRY -> uiState.params.hasGeometryAdjustments
                    }
                    val tabIcon = when (tab) {
                        LabControlTab.FILTERS -> FiltersTriRingIcon
                        LabControlTab.LIGHT -> Icons.Rounded.WbSunny
                        LabControlTab.COLOR -> Icons.Rounded.WaterDrop
                        LabControlTab.EFFECTS -> Icons.Rounded.AutoAwesome
                        LabControlTab.GEOMETRY -> Icons.Rounded.Crop
                    }
                    val tabInteraction = remember { MutableInteractionSource() }
                    val contentTint by animateColorAsState(
                        targetValue = when {
                            isTabActive -> TextPrimary
                            hasTabEffect -> TextPrimary.copy(alpha = 0.88f)
                            else -> TextSecondary
                        },
                        animationSpec = tween(140),
                        label = "dock_tab_tint"
                    )

                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(widths[tab.ordinal])
                            .tactileGlassPress(interactionSource = tabInteraction, pressedScale = 0.95f)
                            .fillMaxHeight()
                            .clip(tabShape)
                            .testTag("tab_${tab.name.lowercase(Locale.US)}")
                            .selectable(
                                selected = isTabActive,
                                role = Role.Tab,
                                interactionSource = tabInteraction,
                                indication = null
                            ) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectTab(tab)
                            }
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier
                                    .size(19.dp)
                            )

                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.title,
                            style = tabStyle.copy(
                                fontWeight = if (isTabActive) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = contentTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}



@Composable
private fun LightQuickModeStrip(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectSubGroup: (LightSubGroup) -> Unit,
    onAutoBalance: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassSegments(
            LightSubGroup.entries.map { it.label }, uiState.selectedLightSubGroup.ordinal,
            modifier = Modifier.weight(1f).padding(start = FortnoxGlassMetrics.ContentHorizontalPadding),
            horizontalPadding = 0.dp
        ) { index, slot ->
            val group = LightSubGroup.entries[index]
            val selected = uiState.selectedLightSubGroup == group
            val isActive = uiState.params.isLightSubGroupActive(group)
            LiquidGlassChip(
                label = group.label,
                isSelected = selected,
                segment = true,
                modifier = slot,
                isActive = isActive,
                testTag = "light_group_${group.name.lowercase(Locale.US)}",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onSelectSubGroup(group)
                }
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        LiquidGlassChip(
            label = "Авто",
            testTag = "auto_light_button",
            modifier = Modifier.padding(end = FortnoxGlassMetrics.ContentHorizontalPadding),
            onClick = {
                FortnoxHaptics.shutterConfirm(hostView)
                onAutoBalance()
            }
        )
    }
}

private val colorGroups = listOf(
        ColorSubGroup.BALANCE, ColorSubGroup.HSL, ColorSubGroup.SPLIT_TONE,
        ColorSubGroup.CHEMISTRY, ColorSubGroup.GEL_SPLIT, ColorSubGroup.LUT_3D
    )

@Composable
private fun ColorQuickModeStrip(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectSubGroup: (ColorSubGroup) -> Unit
) {
    val groups = colorGroups
    val labels = groups.map { group ->
        when (group) {
            ColorSubGroup.BALANCE -> "Общие"
            ColorSubGroup.HSL -> "HSL"
            else -> group.label
        }
    }
    GlassSegments(labels, groups.indexOf(uiState.selectedColorSubGroup)) { index, slot ->
        val group = groups[index]
        val selected = uiState.selectedColorSubGroup == group
        val isActive = uiState.params.isColorSubGroupActive(group)
        LiquidGlassChip(
            label = labels[index],
            isSelected = selected,
            segment = true,
            modifier = slot,
            isActive = isActive,
            testTag = "color_group_${group.name.lowercase(Locale.US)}",
            onClick = {
                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onSelectSubGroup(group)
            }
        )
    }
}



@Composable
private fun LightControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val params = uiState.params
    DirectionalGlassSubpanelTransition(
        targetKey = uiState.selectedLightSubGroup,
        ordinalOf = { it.ordinal }
    ) { subGroup ->
        when (subGroup) {
            LightSubGroup.TONE -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_light_exposure),
                value = params.exposure,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+.2f ступ.", params.exposure),
                accentColor = StudioAccent,
                testTag = "slider_light_exposure",
                hostView = hostView,
                onValueChange = viewModel::updateExposure
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_contrast),
                value = params.contrast,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.50f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.contrast * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_contrast",
                hostView = hostView,
                onValueChange = viewModel::updateContrast
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_brightness),
                value = params.brightness,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.50f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.brightness * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_brightness",
                hostView = hostView,
                onValueChange = viewModel::updateBrightness
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_highlights),
                value = params.highlights,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.50f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.highlights * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_highlights",
                hostView = hostView,
                onValueChange = viewModel::updateHighlights
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_shadows),
                value = params.shadows,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.50f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.shadows * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_shadows",
                hostView = hostView,
                onValueChange = viewModel::updateShadows
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_fx_fade),
                value = params.fade,
                defaultValue = 0.0f,
                valueRange = 0.00f..0.50f,
                formattedValue = String.format(Locale.US, "%d%%", (params.fade * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_fx_fade",
                hostView = hostView,
                onValueChange = viewModel::updateFade
            )
        }

        LightSubGroup.DETAILS -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_sharpness),
                value = params.sharpness,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.sharpness * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_fx_sharpness",
                hostView = hostView,
                onValueChange = viewModel::updateSharpness
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_clarity),
                value = params.clarity,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.50f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.clarity * 200).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_clarity",
                hostView = hostView,
                onValueChange = viewModel::updateClarity
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_dehaze),
                value = params.dehaze,
                defaultValue = 0.0f,
                valueRange = -0.60f..0.80f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.dehaze * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_dehaze",
                hostView = hostView,
                onValueChange = viewModel::updateDehaze
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_denoise),
                value = params.denoise,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = String.format(Locale.US, "%d%%", (params.denoise * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_denoise",
                hostView = hostView,
                onValueChange = viewModel::updateDenoise
            )
        }

        LightSubGroup.CURVES -> {
            CurvesInteractiveEditor(
                params = params,
                selectedChannel = uiState.selectedCurveChannel,
                hostView = hostView,
                onSelectChannel = viewModel::selectCurveChannel,
                onResetCurveChannel = viewModel::resetCurveChannel,
                onUpdatePoint = viewModel::updateCurvePoint,
                onApplyCurvePreset = viewModel::applyCurvePreset
            )
        }

        LightSubGroup.SPOTLIGHT -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                    .testTag("spotlight_editor"),
                verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassChip(
                        label = if (uiState.isSpotlightPlacementActive) "Отменить выбор" else "Выбрать центр",
                        checked = uiState.isSpotlightPlacementActive,
                        icon = Icons.Rounded.MyLocation,
                        testTag = "spotlight_pick_center_button",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.toggleSpotlightPlacement()
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    LiquidGlassResetButton(
                        label = "Сбросить акцент", compact = true,
                        isActive = params.canResetSpotlight || uiState.isSpotlightPlacementActive,
                        testTag = "reset_spotlight", onClick = viewModel::resetSpotlight
                    )
                }

                StudioParameterSlider(
                    label = stringResource(R.string.param_spotlight_intensity),
                    value = params.spotlightIntensity,
                    defaultValue = 0.0f,
                    valueRange = 0.00f..1.00f,
                    formattedValue = String.format(Locale.US, "%d%%", (params.spotlightIntensity * 100).roundToInt()),
                    accentColor = StudioAccent,
                    testTag = "slider_spotlight_intensity",
                    hostView = hostView,
                    onValueChange = viewModel::updateSpotlightIntensity
                )

                StudioParameterSlider(
                    label = stringResource(R.string.param_spotlight_radius),
                    value = params.spotlightRadius,
                    defaultValue = 0.45f,
                    valueRange = 0.18f..0.95f,
                    formattedValue = String.format(Locale.US, "%d%%", (params.spotlightRadius * 100).roundToInt()),
                    accentColor = StudioAccent,
                    testTag = "slider_spotlight_radius",
                    hostView = hostView,
                    onValueChange = viewModel::updateSpotlightRadius
                )
            }
        }
        }
    }
}

@Composable
private fun ColorControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    onImportCubeLut: () -> Unit,
    onExportCubeLut: () -> Unit
) {
    val params = uiState.params
    DirectionalGlassSubpanelTransition(
        targetKey = uiState.selectedColorSubGroup,
        ordinalOf = { colorGroups.indexOf(it) }
    ) { subGroup ->
        when (subGroup) {
            ColorSubGroup.CHEMISTRY -> {
            CrossChemistryStudioSection(
                uiState = uiState,
                viewModel = viewModel,
                hostView = hostView
            )
        }

        ColorSubGroup.BALANCE -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_warmth),
                value = params.warmthShift,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d", (params.warmthShift * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_fx_warmth", temperatureTrack = true,
                hostView = hostView,
                onValueChange = viewModel::updateWarmthShift
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_tint),
                value = params.tintShift,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = (params.tintShift * 100).roundToInt().let {
                    if (it == 0) "0" else String.format(Locale.US, "%+d", it)
                },
                tintTrack = true,
                accentColor = StudioAccent,
                testTag = "slider_light_tint",
                hostView = hostView,
                onValueChange = viewModel::updateTintShift
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_saturation),
                value = params.saturation,
                defaultValue = 1.0f,
                valueRange = 0.00f..1.80f,
                formattedValue = String.format(Locale.US, "%d%%", (params.saturation * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_light_saturation",
                hostView = hostView,
                onValueChange = viewModel::updateSaturation
            )

            EffectDetails("color_density", params.colorDensity != 0f || params.subtractiveDepth != 0f) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_light_color_density),
                    value = params.colorDensity,
                    defaultValue = 0.0f,
                    valueRange = -0.50f..0.80f,
                    formattedValue = String.format(Locale.US, "%+d%%", (params.colorDensity * 100).roundToInt()),
                    accentColor = StudioAccent,
                    testTag = "slider_light_color_density",
                    hostView = hostView,
                    onValueChange = viewModel::updateColorDensity
                )
                StudioParameterSlider(
                    label = "Глубина красителя",
                    value = params.subtractiveDepth, defaultValue = 0f, valueRange = 0f..1f,
                    formattedValue = "${(params.subtractiveDepth * 100).roundToInt()}%",
                    accentColor = StudioAccent, testTag = "slider_subtractive_depth", hostView = hostView,
                    onValueChange = viewModel::updateSubtractiveDepth
                )
            }
        }

        ColorSubGroup.HSL -> {
            HslMatrixStudioEditor(
                params = params,
                selectedBand = uiState.selectedHslBand,
                hostView = hostView,
                onSelectBand = viewModel::selectHslBand,
                onResetHslBand = viewModel::resetHslBand,
                onTone = viewModel::updateToneRotation,
                onUpdateHue = viewModel::updateHslBandHue,
                onUpdateSat = viewModel::updateHslBandSat,
                onUpdateLum = viewModel::updateHslBandLum
            )
        }

        ColorSubGroup.SPLIT_TONE -> {
            SplitToningStudioEditor(
                params = params,
                hostView = hostView,
                onApplyShadowPalette = viewModel::applyShadowTonePalette,
                onApplyHighlightPalette = viewModel::applyHighlightTonePalette,
                onShadowTintR = viewModel::updateShadowTintR,
                onShadowTintG = viewModel::updateShadowTintG,
                onShadowTintB = viewModel::updateShadowTintB,
                onHighlightTintR = viewModel::updateHighlightTintR,
                onHighlightTintG = viewModel::updateHighlightTintG,
                onHighlightTintB = viewModel::updateHighlightTintB
            )
        }

        ColorSubGroup.GEL_SPLIT -> {
            SpectralCrossStudioEditor(
                params = params,
                hostView = hostView,
                onIntensityChange = viewModel::updateSpectralCrossIntensity,
                onHiHueChange = viewModel::updateSpectralCrossHiHue,
                onShHueChange = viewModel::updateSpectralCrossShHue,
                onApplyPair = viewModel::applySpectralCrossPair
            )
        }

        ColorSubGroup.LUT_3D -> {
            Lut3dStudioSection(
                uiState = uiState,
                hostView = hostView,
                onImportCubeLut = onImportCubeLut,
                onUpdateIntensity = viewModel::updateCustomLutIntensity,
                onClearLut = viewModel::clearCustomLut,
                onExportCubeLut = onExportCubeLut
            )
        }
        }
    }
}

@Composable
private fun HslMatrixStudioEditor(
    params: FortnoxParams,
    selectedBand: HslColorBand,
    hostView: View,
    onSelectBand: (HslColorBand) -> Unit,
    onResetHslBand: (HslColorBand) -> Unit,
    onTone: (HslColorBand, Boolean, Float) -> Unit,
    onUpdateHue: (HslColorBand, Float) -> Unit,
    onUpdateSat: (HslColorBand, Float) -> Unit,
    onUpdateLum: (HslColorBand, Float) -> Unit
) {
    val currentHue = when (selectedBand) {
        HslColorBand.RED -> params.hslRedHue
        HslColorBand.ORANGE -> params.hslOrangeHue
        HslColorBand.YELLOW -> params.hslYellowHue
        HslColorBand.GREEN -> params.hslGreenHue
        HslColorBand.CYAN -> params.hslCyanHue
        HslColorBand.BLUE -> params.hslBlueHue
    }
    val currentSat = when (selectedBand) {
        HslColorBand.RED -> params.hslRedSat
        HslColorBand.ORANGE -> params.hslOrangeSat
        HslColorBand.YELLOW -> params.hslYellowSat
        HslColorBand.GREEN -> params.hslGreenSat
        HslColorBand.CYAN -> params.hslCyanSat
        HslColorBand.BLUE -> params.hslBlueSat
    }
    val currentLum = when (selectedBand) {
        HslColorBand.RED -> params.hslRedLum
        HslColorBand.ORANGE -> params.hslOrangeLum
        HslColorBand.YELLOW -> params.hslYellowLum
        HslColorBand.GREEN -> params.hslGreenLum
        HslColorBand.CYAN -> params.hslCyanLum
        HslColorBand.BLUE -> params.hslBlueLum
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hsl_matrix_editor"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
        ) {
            GlassSegments(
                HslColorBand.entries.map { it.label }, selectedBand.ordinal,
                modifier = Modifier.weight(1f), horizontalPadding = 0.dp,
                leadingWidth = 12.dp + FortnoxGlassMetrics.ChipSpacing
            ) { index, slot ->
                val band = HslColorBand.entries[index]
                val isSelected = selectedBand == band
                val isBandActive = params.isHslBandActive(band)
                val swatch = Color(band.swatchHex)
                LiquidGlassSwatchChip(
                    label = band.label,
                    swatchColor = swatch,
                    isSelected = isSelected,
                    segment = true,
                    modifier = slot,
                    isActive = isBandActive,
                    testTag = "hsl_band_${band.name.lowercase(Locale.US)}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectBand(band)
                    }
                )
            }
            LiquidGlassResetButton(
                label = "Сбросить: ${selectedBand.label}", compact = true,
                isActive = params.isHslBandActive(selectedBand),
                testTag = "reset_band_only",
                onClick = { onResetHslBand(selectedBand) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            StudioParameterSlider(
                label = "Оттенок",
                value = currentHue,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d°", (currentHue.coerceIn(-1f, 1f) * 54).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_hsl_hue",
                hostView = hostView,
                onValueChange = { onUpdateHue(selectedBand, it) }
            )

            val angles = params.toneRotations[selectedBand]
            repeat(2) { index ->
                val light = index == 1
                val angle = (if (light) angles?.highlights else angles?.shadows) ?: 0f
                StudioParameterSlider(
                    label = if (light) "Оттенок светов" else "Оттенок теней",
                    value = angle, defaultValue = 0f, valueRange = -180f..180f,
                    formattedValue = "${angle.roundToInt()}°",
                    accentColor = StudioAccent,
                    testTag = if (light) "slider_hsl_lights" else "slider_hsl_shadows",
                    hostView = hostView,
                    onValueChange = { onTone(selectedBand, light, it) }
                )
            }

            StudioParameterSlider(
                label = "Насыщенность",
                value = currentSat,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d%%", (currentSat.coerceIn(-1f, 1f) * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_hsl_sat",
                hostView = hostView,
                onValueChange = { onUpdateSat(selectedBand, it) }
            )

            StudioParameterSlider(
                label = "Яркость",
                value = currentLum,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d%%", (currentLum.coerceIn(-1f, 1f) * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_hsl_lum",
                hostView = hostView,
                onValueChange = { onUpdateLum(selectedBand, it) }
            )
        }
    }
}

@Composable
private fun SplitToningStudioEditor(
    params: FortnoxParams,
    hostView: View,
    onApplyShadowPalette: (SplitTonePalette) -> Unit,
    onApplyHighlightPalette: (SplitTonePalette) -> Unit,
    onShadowTintR: (Float) -> Unit,
    onShadowTintG: (Float) -> Unit,
    onShadowTintB: (Float) -> Unit,
    onHighlightTintR: (Float) -> Unit,
    onHighlightTintG: (Float) -> Unit,
    onHighlightTintB: (Float) -> Unit
) {
    var selectedZone by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("split_toning_editor"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing)
    ) {
        LiquidGlassSegmentedRow(
            tabs = listOf("Тени", "Света"),
            selectedIndex = selectedZone,
            tagPrefix = "split_tone_zone",
            hostView = hostView,
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            onSelect = { zone -> selectedZone = zone }
        )

        DirectionalGlassSubpanelTransition(
            targetKey = selectedZone,
            ordinalOf = { it },
            modifier = Modifier.fillMaxWidth()
        ) { zone ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing)
            ) {
                val shadow = zone == 0
                val prefix = if (shadow) "shadow" else "highlight"
                val r = if (shadow) params.shadowTintR else params.highlightTintR
                val g = if (shadow) params.shadowTintG else params.highlightTintG
                val b = if (shadow) params.shadowTintB else params.highlightTintB
                HorizontalGlassStrip {
                    SplitTonePalette.entries.forEach { swatch ->
                        val selected = abs(r - swatch.r) < 0.001f && abs(g - swatch.g) < 0.001f &&
                            abs(b - swatch.b) < 0.001f
                        LiquidGlassSwatchChip(
                            label = swatch.label, swatchColor = Color(swatch.swatchHex),
                            isSelected = selected,
                            testTag = "${prefix}_tone_${swatch.name.lowercase(Locale.US)}",
                            onClick = {
                                if (!selected) {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    if (shadow) onApplyShadowPalette(swatch) else onApplyHighlightPalette(swatch)
                                }
                            }
                        )
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
                ) {
                    @Composable
                    fun axis(label: String, channel: String, value: Float, change: (Float) -> Unit) {
                        StudioParameterSlider(
                            label, value, 0f, -0.25f..0.25f,
                            String.format(Locale.US, "%+d", (value * 400).roundToInt()),
                            StudioAccent, "slider_${prefix}_tint_$channel", hostView, onValueChange = change
                        )
                    }
                    axis("Циан ↔ Красный", "r", r, if (shadow) onShadowTintR else onHighlightTintR)
                    axis("Пурпурный ↔ Зелёный", "g", g, if (shadow) onShadowTintG else onHighlightTintG)
                    axis("Жёлтый ↔ Синий", "b", b, if (shadow) onShadowTintB else onHighlightTintB)
                }
            }
        }
    }
}

private data class SpectralCrossPairPreset(
    val id: String,
    val label: String,
    val hiOffsetDeg: Float,
    val shOffsetDeg: Float
)

@Composable
private fun SpectralCrossStudioEditor(
    params: FortnoxParams,
    hostView: View,
    onIntensityChange: (Float) -> Unit,
    onHiHueChange: (Float) -> Unit,
    onShHueChange: (Float) -> Unit,
    onApplyPair: (Float, Float) -> Unit
) {
    val safeHiHue = if (params.spectralCrossHiHue.isFinite()) params.spectralCrossHiHue else 0.0f
    val safeShHue = if (params.spectralCrossShHue.isFinite()) params.spectralCrossShHue else 0.0f
    val effectiveHiDeg = (((336.0f + safeHiHue) % 360.0f + 360.0f) % 360.0f).coerceIn(0f, 359.99f)
    val effectiveShDeg = (((208.0f + safeShHue) % 360.0f + 360.0f) % 360.0f).coerceIn(0f, 359.99f)

    val pairs = remember {
        listOf(
            // Базовые студийные гель-кроссы
            SpectralCrossPairPreset("sakura_cobalt", "Сакура / Кобальт", 0.0f, 0.0f),
            SpectralCrossPairPreset("neon_cyan", "Неон / Циан", 339.0f, 338.0f),
            SpectralCrossPairPreset("peach_indigo", "Персик / Индиго", 52.0f, 40.0f),
            SpectralCrossPairPreset("lime_violet", "Лайм / Фиолет", 120.0f, 70.0f),
            SpectralCrossPairPreset("ice_ruby", "Лёд / Рубин", 220.0f, 140.0f),
            // Кино и нео-нуар
            SpectralCrossPairPreset("amber_teal", "Янтарь / Бирюза", 62.0f, 344.0f),
            SpectralCrossPairPreset("gold_emerald", "Золото / Изумруд", 72.0f, 304.0f),
            SpectralCrossPairPreset("coral_petrol", "Коралл / Лазурь", 36.0f, 354.0f),
            // Неон Y2K и кибер-поп
            SpectralCrossPairPreset("cyber_magenta_aqua", "Фуксия / Аква", 348.0f, 326.0f),
            SpectralCrossPairPreset("acid_electric", "Кислота / Электрик", 104.0f, 22.0f),
            SpectralCrossPairPreset("ultraviolet_mint", "Мята / Ультрафиолет", 184.0f, 64.0f),
            // Editorial-дуотоны
            SpectralCrossPairPreset("crimson_navy", "Кармин / Сапфир", 18.0f, 16.0f),
            SpectralCrossPairPreset("champagne_plum", "Шампань / Слива", 68.0f, 88.0f),
            SpectralCrossPairPreset("copper_amethyst", "Медь / Аметист", 44.0f, 58.0f),
            // Мягкая пастель и инфра-сны
            SpectralCrossPairPreset("rose_sage", "Роза / Шалфей", 10.0f, 290.0f),
            SpectralCrossPairPreset("lavender_honey", "Мёд / Лаванда", 58.0f, 50.0f),
            SpectralCrossPairPreset("vermilion_periwinkle", "Киноварь / Индиго", 30.0f, 24.0f),
            SpectralCrossPairPreset("lilac_olive", "Лаванда / Олива", 312.0f, 252.0f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spectral_cross_editor"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        HorizontalGlassStrip(modifier = Modifier.testTag("spectral_cross_pairs")) {
            pairs.forEach { pair ->
                val pHiDeg = (((336.0f + pair.hiOffsetDeg) % 360.0f + 360.0f) % 360.0f).coerceIn(0f, 359.99f)
                val pShDeg = (((208.0f + pair.shOffsetDeg) % 360.0f + 360.0f) % 360.0f).coerceIn(0f, 359.99f)
                val pHiColor = Color.hsv(pHiDeg, 0.58f, 1.0f)
                val pShColor = Color.hsv(pShDeg, 0.76f, 0.96f)
                val hiDiff = minOf(
                    abs(safeHiHue - pair.hiOffsetDeg),
                    360.0f - abs(safeHiHue - pair.hiOffsetDeg)
                )
                val shDiff = minOf(
                    abs(safeShHue - pair.shOffsetDeg),
                    360.0f - abs(safeShHue - pair.shOffsetDeg)
                )
                val isSelected = params.spectralCrossIntensity > 0.002f && hiDiff < 0.5f && shDiff < 0.5f
                LiquidGlassSwatchChip(
                    label = pair.label,
                    swatchColor = pHiColor,
                    swatchBrush = Brush.linearGradient(listOf(pHiColor, pShColor)),
                    isSelected = isSelected,
                    isActive = isSelected,
                    testTag = "spectral_cross_pair_${pair.id}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onApplyPair(pair.hiOffsetDeg, pair.shOffsetDeg)
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_cross_intensity),
                value = params.spectralCrossIntensity,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.spectralCrossIntensity.coerceIn(0f, 1f) * 100).roundToInt()}%",
                accentColor = StudioAccent,
                testTag = "slider_spectral_cross_intensity",
                hostView = hostView,
                onValueChange = onIntensityChange
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_cross_hi_hue),
                value = safeHiHue,
                defaultValue = 0.0f,
                valueRange = 0.0f..360.0f,
                formattedValue = "${effectiveHiDeg.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_spectral_cross_hi_hue",
                hueTrack = true, hueOrigin = 336f,
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = onHiHueChange
            )
            StudioParameterSlider(
                label = stringResource(R.string.param_spectral_cross_sh_hue),
                value = safeShHue,
                defaultValue = 0.0f,
                valueRange = 0.0f..360.0f,
                formattedValue = "${effectiveShDeg.roundToInt()}°",
                accentColor = StudioAccent,
                testTag = "slider_spectral_cross_sh_hue",
                hueTrack = true, hueOrigin = 208f,
                hostView = hostView,
                hapticStep = 15.0f,
                onValueChange = onShHueChange
            )
        }
    }
}

private fun evaluateSpline5Ui(x: Float, y0: Float, y1: Float, y2: Float, y3: Float, y4: Float): Float {
    val s = (x.coerceIn(0f, 1f)) * 4f
    val p0: Float
    val p1: Float
    val p2: Float
    val p3: Float
    val t: Float
    when {
        s < 1f -> {
            t = s
            p0 = y0 + (y0 - y1)
            p1 = y0
            p2 = y1
            p3 = y2
        }
        s < 2f -> {
            t = s - 1f
            p0 = y0
            p1 = y1
            p2 = y2
            p3 = y3
        }
        s < 3f -> {
            t = s - 2f
            p0 = y1
            p1 = y2
            p2 = y3
            p3 = y4
        }
        else -> {
            t = s - 3f
            p0 = y2
            p1 = y3
            p2 = y4
            p3 = y4 + (y4 - y3)
        }
    }
    val t2 = t * t
    val t3 = t2 * t
    val v = 0.5f * (
        (2f * p1) +
            (-p0 + p2) * t +
            (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
            (-p0 + 3f * p1 - 3f * p2 + p3) * t3
    )
    return v.coerceIn(0f, 1f)
}

@Composable
private fun CurvesInteractiveEditor(
    params: FortnoxParams,
    selectedChannel: CurveChannel,
    hostView: View,
    onSelectChannel: (CurveChannel) -> Unit,
    onResetCurveChannel: (CurveChannel) -> Unit,
    onUpdatePoint: (CurveChannel, Int, Float) -> Unit,
    onApplyCurvePreset: (Int) -> Unit
) {
    val channelAccent = Color(selectedChannel.colorHex)

    val masterPts = remember(
        params.curveMasterBlack,
        params.curveMasterShadows,
        params.curveMasterMidtones,
        params.curveMasterHighlights,
        params.curveMasterWhite
    ) {
        floatArrayOf(
            params.curveMasterBlack,
            params.curveMasterShadows,
            params.curveMasterMidtones,
            params.curveMasterHighlights,
            params.curveMasterWhite
        )
    }
    val redPts = remember(
        params.curveRedBlack,
        params.curveRedShadows,
        params.curveRedMidtones,
        params.curveRedHighlights,
        params.curveRedWhite
    ) {
        floatArrayOf(
            params.curveRedBlack,
            params.curveRedShadows,
            params.curveRedMidtones,
            params.curveRedHighlights,
            params.curveRedWhite
        )
    }
    val greenPts = remember(
        params.curveGreenBlack,
        params.curveGreenShadows,
        params.curveGreenMidtones,
        params.curveGreenHighlights,
        params.curveGreenWhite
    ) {
        floatArrayOf(
            params.curveGreenBlack,
            params.curveGreenShadows,
            params.curveGreenMidtones,
            params.curveGreenHighlights,
            params.curveGreenWhite
        )
    }
    val bluePts = remember(
        params.curveBlueBlack,
        params.curveBlueShadows,
        params.curveBlueMidtones,
        params.curveBlueHighlights,
        params.curveBlueWhite
    ) {
        floatArrayOf(
            params.curveBlueBlack,
            params.curveBlueShadows,
            params.curveBlueMidtones,
            params.curveBlueHighlights,
            params.curveBlueWhite
        )
    }

    val activePts = when (selectedChannel) {
        CurveChannel.MASTER -> masterPts
        CurveChannel.RED -> redPts
        CurveChannel.GREEN -> greenPts
        CurveChannel.BLUE -> bluePts
    }

    val currentUpdatePoint by rememberUpdatedState(onUpdatePoint)
    val currentPoints by rememberUpdatedState(activePts)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ControlGap)
        ) {
            GlassSegments(
                CurveChannel.entries.map { it.label }, selectedChannel.ordinal,
                modifier = Modifier.weight(1f), horizontalPadding = 0.dp,
                leadingWidth = 12.dp + FortnoxGlassMetrics.ChipSpacing
            ) { index, slot ->
                val channel = CurveChannel.entries[index]
                val isSelected = selectedChannel == channel
                val isChannelActive = params.isCurveChannelActive(channel)
                val chColor = Color(channel.colorHex)
                LiquidGlassSwatchChip(
                    label = channel.label,
                    swatchColor = chColor,
                    isSelected = isSelected,
                    segment = true,
                    modifier = slot,
                    isActive = isChannelActive,
                    testTag = "curve_channel_${channel.name.lowercase()}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectChannel(channel)
                    }
                )
            }
            LiquidGlassResetButton(
                label = "Сбросить: ${selectedChannel.label}", compact = true,
                isActive = params.isCurveChannelActive(selectedChannel),
                testTag = "reset_channel_only",
                onClick = { onResetCurveChannel(selectedChannel) }
            )
        }
        HorizontalGlassStrip {
            LiquidGlassChip(
                label = "Киноконтраст",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(1)
                }
            )
            LiquidGlassChip(
                label = "Матовый",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(2)
                }
            )
            LiquidGlassChip(
                label = "Кросс",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(3)
                }
            )
        }

        // Interactive 5-Point Spline Curve Canvas
        var activeDragNode by remember(selectedChannel) { mutableIntStateOf(-1) }
        var lastCurveHapticY by remember { mutableFloatStateOf(-1f) }
        var canvasW by remember { mutableIntStateOf(1) }
        var canvasH by remember { mutableIntStateOf(1) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                .height(122.dp)
                .clip(FortnoxShapes.Card)
                .background(StudioTrough)
                .border(0.85.dp, HairlineMedium, FortnoxShapes.Card)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("curves_canvas")
                    .onSizeChanged { sz ->
                        canvasW = sz.width.coerceAtLeast(1)
                        canvasH = sz.height.coerceAtLeast(1)
                    }
                    .pointerInput(selectedChannel) {
                        var lastTapUpTimeMs = 0L
                        var lastTapOffset = Offset.Zero
                        val slop = viewConfiguration.touchSlop
                        val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val downPos = down.position
                            val normXDown = (downPos.x / canvasW.toFloat()).coerceIn(0f, 1f)
                            val idx = (normXDown * 4f).roundToInt().coerceIn(0, 4)
                            val startY = currentPoints[idx]
                            val nearNode = hypot(downPos.x - idx * .25f * canvasW,
                                downPos.y - (1f - startY) * canvasH) <= 22.dp.toPx()
                            activeDragNode = idx
                            var dragged = false
                            var lastPos = downPos
                            lastCurveHapticY = startY

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    break
                                }
                                change.consume()
                                lastPos = change.position
                                if (!dragged && hypot(lastPos.x - downPos.x, lastPos.y - downPos.y) > slop * 0.4f) {
                                    dragged = true
                                    FortnoxHaptics.apertureDetent(hostView)
                                }
                                if (dragged) {
                                    // Grab anywhere inside the touch target without jumping to the fingertip.
                                    val rawY = (if (nearNode) startY - (lastPos.y - downPos.y) / canvasH
                                        else 1f - lastPos.y / canvasH).coerceIn(0f, 1f)
                                    val neutralY = idx * 0.25f
                                    val prevY = if (lastCurveHapticY >= 0f) lastCurveHapticY else rawY
                                    val crossedNeutral = (prevY < neutralY && rawY >= neutralY) ||
                                        (prevY > neutralY && rawY <= neutralY)
                                    val newY = if (crossedNeutral && abs(rawY - neutralY) < 0.025f) {
                                        FortnoxHaptics.zeroDetent(hostView)
                                        lastCurveHapticY = neutralY
                                        neutralY
                                    } else {
                                        if (abs(rawY - prevY) >= 0.05f) {
                                            lastCurveHapticY = rawY
                                            FortnoxHaptics.apertureDetent(hostView)
                                        }
                                        rawY
                                    }
                                    currentUpdatePoint(selectedChannel, idx, newY)
                                }
                            }

                            activeDragNode = -1
                            lastCurveHapticY = -1f
                            if (dragged) {
                                lastTapUpTimeMs = 0L
                            } else {
                                val now = SystemClock.uptimeMillis()
                                val isDoubleTap = lastTapUpTimeMs > 0L && (now - lastTapUpTimeMs) <= doubleTapTimeout &&
                                    hypot(lastPos.x - lastTapOffset.x, lastPos.y - lastTapOffset.y) <= slop * 3f
                                if (isDoubleTap) {
                                    lastTapUpTimeMs = 0L
                                    val defaultY = idx * 0.25f
                                    FortnoxHaptics.zeroDetent(hostView)
                                    currentUpdatePoint(selectedChannel, idx, defaultY)
                                } else {
                                    lastTapUpTimeMs = now
                                    lastTapOffset = lastPos
                                    if (!nearNode) {
                                        val newY = (1f - lastPos.y / canvasH).coerceIn(0f, 1f)
                                        FortnoxHaptics.apertureDetent(hostView)
                                        currentUpdatePoint(selectedChannel, idx, newY)
                                    }
                                }
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // 1. 4x4 Studio Grid & Diagonal Reference Line
                for (i in 1..3) {
                    val gx = w * (i / 4f)
                    val gy = h * (i / 4f)
                    drawLine(
                        color = GridHairline,
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = GridHairline,
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                drawLine(
                    color = TextMuted.copy(alpha = 0.45f),
                    start = Offset(0f, h),
                    end = Offset(w, 0f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                )

                fun drawChannelSpline(pts: FloatArray, strokeColor: Color, strokeWidthDp: Float) {
                    val path = Path()
                    val steps = 48
                    for (step in 0..steps) {
                        val t = step.toFloat() / steps.toFloat()
                        val yVal = evaluateSpline5Ui(t, pts[0], pts[1], pts[2], pts[3], pts[4])
                        val px = t * w
                        val py = (1f - yVal) * h
                        if (step == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = strokeWidthDp.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 3. Secondary Inactive Channel Curves
                if (selectedChannel != CurveChannel.RED) {
                    drawChannelSpline(redPts, Color(CurveChannel.RED.colorHex).copy(alpha = 0.28f), 1.2f)
                }
                if (selectedChannel != CurveChannel.GREEN) {
                    drawChannelSpline(greenPts, Color(CurveChannel.GREEN.colorHex).copy(alpha = 0.28f), 1.2f)
                }
                if (selectedChannel != CurveChannel.BLUE) {
                    drawChannelSpline(bluePts, Color(CurveChannel.BLUE.colorHex).copy(alpha = 0.28f), 1.2f)
                }
                if (selectedChannel != CurveChannel.MASTER) {
                    drawChannelSpline(masterPts, Color(CurveChannel.MASTER.colorHex).copy(alpha = 0.32f), 1.2f)
                }

                // 4. Active Channel Spline Curve & 5 Control Nodes
                drawChannelSpline(activePts, channelAccent, 2.4f)

                for (i in 0..4) {
                    val nx = (i * 0.25f) * w
                    val ny = (1f - activePts[i]) * h
                    if (activeDragNode == i) {
                        drawCircle(channelAccent.copy(alpha = .25f), 13.dp.toPx(), Offset(nx, ny))
                        drawLine(channelAccent.copy(alpha = .55f), Offset(0f, ny), Offset(w, ny), 1.dp.toPx())
                    }
                    drawCircle(
                        color = CarbonVoid,
                        radius = 6.5.dp.toPx(),
                        center = Offset(nx, ny)
                    )
                    drawCircle(
                        color = channelAccent,
                        radius = 4.8.dp.toPx(),
                        center = Offset(nx, ny)
                    )
                }
            }
        }

        val zoneLabels = listOf("Чёрный", "Тени", "Средние", "Светлые", "Белый")
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
        ) {
            val columns = (maxWidth / with(LocalDensity.current) { 52.sp.toDp() }).toInt().coerceIn(1, 5)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (indices in zoneLabels.indices.chunked(if (columns == 4) 3 else columns)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in indices) {
                            val deltaPct = ((activePts[i] - i * 0.25f) * 100f).roundToInt()
                            val deltaStr = if (deltaPct == 0) "0" else String.format(Locale.US, "%+d", deltaPct)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = zoneLabels[i],
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = deltaStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = if (deltaPct != 0) FontWeight.Medium else FontWeight.Normal,
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (deltaPct != 0) channelAccent else TextSecondary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeometrySubToolbar(
    params: FortnoxParams,
    hostView: View,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onToggleCropOrientation: () -> Unit
) {
    val isOrientationHighlighted = params.isCropAspectInverted
    val orientationIconRotation by animateFloatAsState(
        targetValue = if (isOrientationHighlighted) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cropOrientationIconRotation"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val geomScrollState = rememberScrollState()
        EdgeFadedStripContainer(
            modifier = Modifier
                .weight(1f)
                .height(FortnoxGlassMetrics.StripHeight),
            scrollState = geomScrollState,
            alwaysFadeRight = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(geomScrollState)
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Rotate90DegreesCw,
                    contentDescription = "Повернуть на 90° по часовой стрелке",
                    isActive = params.quarterTurns != 0,
                    testTag = "rotate_90_button",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRotate90()
                    }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Flip,
                    contentDescription = "Отразить по горизонтали",
                    isActive = params.flipHorizontal,
                    testTag = "flip_h_button",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onFlipHorizontal()
                    }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Flip,
                    contentDescription = "Отразить по вертикали",
                    isActive = params.flipVertical,
                    iconRotation = 90f,
                    testTag = "flip_v_button",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onFlipVertical()
                    }
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.CropRotate,
                    contentDescription = stringResource(R.string.cd_flip_crop_orientation),
                    isActive = isOrientationHighlighted,
                    iconRotation = orientationIconRotation,
                    testTag = "flip_crop_orientation_button",
                    onClick = {
                        FortnoxHaptics.shutterConfirm(hostView)
                        onToggleCropOrientation()
                    }
                )
            }
        }

    }
}

@Composable
private fun GeometryControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val params = uiState.params
    val section = if (params.isGeometryEditActive) 0 else 1
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        val sections = listOf("Обрезка", "Рамки")
        GlassSegments(sections, section) { index, slot ->
            val label = sections[index]
            LiquidGlassChip(
                label = label,
                isSelected = section == index,
                isActive = if (index == 0) params.hasCropAdjustments ||
                    params.cropAspectPreset != CropAspectPreset.FREE else params.hasGalleryFrame,
                segment = true,
                modifier = slot,
                testTag = "crop_section_subtab_$index",
                onClick = {
                    if (section != index) {
                        FortnoxHaptics.apertureDetent(hostView)
                        viewModel.setGeometryEditOverlay(index == 0)
                    }
                }
            )
        }

        val cropScroll = rememberScrollState()
        val frameScroll = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .verticalScroll(if (section == 0) cropScroll else frameScroll),
            verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
        ) {
            if (section == 0) {
                HorizontalGlassStrip {
                    CropAspectPreset.entries.forEach { preset ->
                        val isSelected = params.cropAspectPreset == preset
                        val chipLabel = if (isSelected) {
                            preset.displayLabel(params.isCropAspectInverted)
                        } else {
                            preset.label
                        }
                        LiquidGlassChip(
                            label = chipLabel,
                            isSelected = isSelected,
                            testTag = "crop_aspect_${preset.name.lowercase(Locale.US)}",
                            onClick = {
                                if (!isSelected) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    viewModel.selectCropAspectPreset(preset)
                                }
                            }
                        )
                    }
                }
                GeometrySubToolbar(
                    params = params,
                    hostView = hostView,
                    onRotate90 = viewModel::rotate90Clockwise,
                    onFlipHorizontal = viewModel::toggleFlipHorizontal,
                    onFlipVertical = viewModel::toggleFlipVertical,
                    onToggleCropOrientation = viewModel::toggleCropAspectOrientation
                )
                Spacer(Modifier.height(FortnoxGlassMetrics.ControlGap))
                GlassSegments(
                    UprightMode.entries.map { it.label }, UprightMode.entries.indexOfFirst { it == uiState.activeUprightMode },
                    stripTestTag = "upright_modes_row"
                ) { index, slot ->
                    val mode = UprightMode.entries[index]
                    val isSelected = uiState.activeUprightMode == mode
                    LiquidGlassChip(
                        label = mode.label,
                        isSelected = isSelected,
                        segment = true,
                        modifier = slot,
                        testTag = mode.testTag,
                        enabled = !uiState.isAnalyzingPerspective,
                        onClick = {
                            FortnoxHaptics.shutterConfirm(hostView)
                            viewModel.autoAlignPerspective(mode)
                        }
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
                ) {
                    StudioParameterSlider(
                        label = stringResource(R.string.param_geom_straighten),
                        value = params.straightenDegrees,
                        defaultValue = 0.0f,
                        valueRange = -20.0f..20.0f,
                        formattedValue = String.format(Locale.US, "%+.1f°", params.straightenDegrees),
                        accentColor = StudioAccent,
                        testTag = "slider_geom_straighten",
                        hostView = hostView,
                        hapticStep = 1.0f,
                        onValueChange = viewModel::updateStraightenDegrees
                    )
                    StudioParameterSlider(
                        label = stringResource(R.string.param_geom_vertical),
                        value = params.verticalPerspective,
                        defaultValue = 0.0f,
                        valueRange = -0.75f..0.75f,
                        formattedValue = String.format(Locale.US, "%+d%%", (params.verticalPerspective * 100).roundToInt()),
                        accentColor = StudioAccent,
                        testTag = "slider_geom_vertical",
                        hostView = hostView,
                        onValueChange = viewModel::updateVerticalPerspective
                    )
                    StudioParameterSlider(
                        label = stringResource(R.string.param_geom_horizontal),
                        value = params.horizontalPerspective,
                        defaultValue = 0.0f,
                        valueRange = -0.75f..0.75f,
                        formattedValue = String.format(Locale.US, "%+d%%", (params.horizontalPerspective * 100).roundToInt()),
                        accentColor = StudioAccent,
                        testTag = "slider_geom_horizontal",
                        hostView = hostView,
                        onValueChange = viewModel::updateHorizontalPerspective
                    )
                }
            } else {
                HorizontalGlassStrip(stripTestTag = "gallery_frame_color_row") {
                    GalleryFrameColor.entries.forEach { colorMode ->
                        val isSelected = params.frameColorMode == colorMode
                        val tag = "frame_color_${colorMode.name.lowercase(Locale.US)}"
                        if (colorMode == GalleryFrameColor.NONE) {
                            LiquidGlassChip(
                                label = colorMode.label,
                                isSelected = isSelected,
                                testTag = tag,
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    viewModel.selectGalleryFrameColor(colorMode)
                                }
                            )
                        } else {
                            LiquidGlassSwatchChip(
                                label = colorMode.label,
                                swatchColor = Color(colorMode.swatchHex),
                                isSelected = isSelected,
                                testTag = tag,
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    viewModel.selectGalleryFrameColor(colorMode)
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                ) {
                    StudioParameterSlider(
                        label = stringResource(R.string.param_frame_thickness),
                        value = params.frameThickness,
                        defaultValue = 0.07f,
                        valueRange = 0.02f..0.22f,
                        formattedValue = "${(params.frameThickness * 100).roundToInt()}%",
                        accentColor = StudioAccent,
                        testTag = "slider_frame_thickness",
                        enabled = params.hasGalleryFrame,
                        hostView = hostView,
                        onValueChange = viewModel::updateGalleryFrameThickness
                    )
                }

                HorizontalGlassStrip(
                    stripTestTag = "gallery_frame_ratio_row"
                ) {
                    GalleryFrameRatio.entries.forEach { ratio ->
                        LiquidGlassChip(
                            label = ratio.label,
                            isSelected = params.frameCanvasRatio == ratio,
                            enabled = params.hasGalleryFrame,
                            testTag = "frame_ratio_${ratio.name.lowercase(Locale.US)}",
                            onClick = {
                                FortnoxHaptics.apertureDetent(hostView)
                                viewModel.selectGalleryFrameRatio(ratio)
                            }
                        )
                    }
                    LiquidGlassChip(
                        label = stringResource(R.string.param_frame_gallery_bottom),
                        checked = params.frameGalleryBottom,
                        enabled = params.hasGalleryFrame,
                        testTag = "frame_gallery_bottom_toggle",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.toggleGalleryFrameBottom()
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassChip(
                label = stringResource(R.string.action_cancel),
                testTag = "cancel_crop_button",
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = onCancel
            )
            Box(
                Modifier.weight(1f).height(FortnoxGlassMetrics.ChipHeight + 6.dp),
                contentAlignment = Alignment.Center
            ) {
                ViewportStatusBannerPill(
                    uiState = uiState,
                    onDismissBanner = viewModel::clearStatusBanner,
                    onUndoArchive = {},
                    allowArchiveUndo = false,
                    horizontalPadding = 4.dp
                )
            }
            LiquidGlassChip(
                label = stringResource(R.string.action_confirm_crop),
                primaryAction = true,
                enabled = !uiState.isAnalyzingPerspective,
                testTag = "confirm_crop_button",
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = {
                    FortnoxHaptics.shutterConfirm(hostView)
                    onDone()
                }
            )
        }
    }
}

private val ZeroSliderValue = Regex("^[+−-]?0(?:[.,]0+)?(?![\\d.,])")

@Composable
internal fun StudioParameterSlider(
    label: String,
    value: Float,
    defaultValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    accentColor: Color,
    testTag: String,
    hostView: View,
    valueWidth: Dp = 68.dp,
    hapticStep: Float? = null,
    tintTrack: Boolean = false,
    temperatureTrack: Boolean = false,
    inlineValue: Boolean = false,
    hueOrigin: Float = 0f,
    hueTrack: Boolean = false,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    val safeDefault = if (defaultValue.isFinite()) {
        defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)
    } else {
        valueRange.start
    }
    val safeValue = if (value.isFinite()) {
        value.coerceIn(valueRange.start, valueRange.endInclusive)
    } else {
        safeDefault
    }
    var lastHapticTick by remember(testTag, label) { mutableFloatStateOf(safeValue) }
    var wasAtBoundary by remember(testTag, label) { mutableStateOf(false) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentDefaultValue by rememberUpdatedState(safeDefault)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.01f)
    val isModified = abs(safeValue - safeDefault) / span > 0.0001f
    val isBipolar = valueRange.start < 0f && valueRange.endInclusive > 0f

    val resetToDefault: () -> Unit = {
        FortnoxHaptics.zeroDetent(hostView)
        lastHapticTick = currentDefaultValue
        wasAtBoundary = false
        currentOnValueChange(currentDefaultValue)
    }

    val labelColor by animateColorAsState(
        targetValue = if (!enabled) TextDisabled else if (isModified) TextPrimary else TextSecondary,
        animationSpec = tween(durationMillis = 150),
        label = "slider_label_color"
    )
    val valueColor by animateColorAsState(
        targetValue = if (!enabled) TextDisabled else if (isModified) accentColor else TextPrimary,
        animationSpec = tween(durationMillis = 150),
        label = "slider_value_color"
    )

    val currentValue by rememberUpdatedState(safeValue)
    var isSliderEngaged by remember(testTag, label) { mutableStateOf(false) }
    val thumbRadius by animateDpAsState(
        targetValue = if (isSliderEngaged) 7.5.dp else 6.dp,
        animationSpec = FortnoxMotion.pillSpring(),
        label = "slider_thumb_radius"
    )

    val displayValue = remember(formattedValue) {
        formattedValue.replace(ZeroSliderValue, "0")
    }

    val tintBrush = remember(tintTrack, temperatureTrack, hueTrack, hueOrigin) {
        if (hueTrack) Brush.horizontalGradient((0..12).map { Color.hsv((hueOrigin + it * 30f) % 360f, 0.72f, 0.92f) })
        else if (temperatureTrack) Brush.horizontalGradient(listOf(Color(0xFF628ECE), Color(0xFFA7A6A3), Color(0xFFD4A25D)))
        else if (tintTrack) Brush.horizontalGradient(listOf(Color(0xFF73A680), Color(0xFFA7A6A3), Color(0xFFB588AC)))
        else null
    }
    val trackHeight = if (inlineValue) 32.dp else FortnoxGlassMetrics.SliderHeight
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val inset = 9.dp
    val sliderTrack: @Composable (Modifier) -> Unit = { trackModifier ->
        Canvas(
            trackModifier.fillMaxWidth().height(trackHeight).testTag(testTag)
                .semantics {
                    contentDescription = label
                    stateDescription = displayValue
                    progressBarRangeInfo = ProgressBarRangeInfo(safeValue, valueRange)
                    if (!enabled) disabled() else {
                        setProgress { raw ->
                            val next = raw.coerceIn(valueRange)
                            if (!next.isFinite() || next == currentValue) false else {
                                currentOnValueChange(next)
                                true
                            }
                        }
                        customActions = listOf(CustomAccessibilityAction("Сбросить") { resetToDefault(); true })
                    }
                }
                .onKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) false else {
                        val direction = when (event.key) {
                            Key.DirectionLeft -> if (rtl) 1 else -1
                            Key.DirectionRight -> if (rtl) -1 else 1
                            Key.DirectionUp -> 1
                            Key.DirectionDown -> -1
                            else -> return@onKeyEvent false
                        }
                        currentOnValueChange((currentValue + span * direction / 100f).coerceIn(valueRange))
                        true
                    }
                }
                .focusable(enabled)
                .pointerInput(testTag, label, enabled, valueRange, safeDefault, rtl, hapticStep) {
                    if (!enabled) return@pointerInput
                    var tapTime = -1L
                    var tapPosition = Offset.Zero
                    val margin = inset.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val second = tapTime >= 0 &&
                            down.uptimeMillis - tapTime in viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                            (down.position - tapPosition).getDistance() <= 32.dp.toPx()
                        tapTime = -1L
                        val width = (size.width - 2f * margin).coerceAtLeast(1f)
                        var previous = currentValue
                        val fraction = (previous - valueRange.start) / span
                        val thumb = margin + width * (if (rtl) 1f - fraction else fraction)
                        val offset = if (abs(down.position.x - thumb) <= margin) down.position.x - thumb else 0f
                        var dragging = false
                        lastHapticTick = previous
                        wasAtBoundary = false
                        isSliderEngaged = true
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.singleOrNull() ?: break
                                if (change.id != down.id || change.isConsumed) break
                                val delta = change.position - down.position
                                if (!dragging && delta.getDistance() > viewConfiguration.touchSlop) {
                                    if (abs(delta.y) >= abs(delta.x)) break
                                    dragging = true
                                }
                                if (!dragging && change.pressed) continue
                                change.consume()
                                if (!dragging && change.uptimeMillis - down.uptimeMillis <= viewConfiguration.longPressTimeoutMillis) {
                                    if (second) {
                                        resetToDefault()
                                        break
                                    }
                                    tapTime = change.uptimeMillis
                                    tapPosition = change.position
                                }
                                if (!change.pressed && dragging && change.position == change.previousPosition) break
                                val x = ((change.position.x - margin - offset) / width).coerceIn(0f, 1f)
                                val raw = valueRange.start + span * (if (rtl) 1f - x else x)
                                val step = MechanicalDetentEvaluator.evaluateSliderMove(
                                    previous, raw, safeDefault, valueRange.start, valueRange.endInclusive,
                                    lastHapticTick, wasAtBoundary, hapticStep
                                )
                                lastHapticTick = step.nextAnchorValue
                                wasAtBoundary = step.nextWasAtBoundary
                                when (step.event) {
                                    MechanicalHapticEvent.ZERO_DETENT -> FortnoxHaptics.zeroDetent(hostView)
                                    MechanicalHapticEvent.APERTURE_DETENT -> FortnoxHaptics.apertureDetent(hostView)
                                    MechanicalHapticEvent.HARD_STOP -> FortnoxHaptics.hardStop(hostView)
                                    MechanicalHapticEvent.NONE -> Unit
                                }
                                if (step.snappedValue != previous) {
                                    previous = step.snappedValue
                                    currentOnValueChange(previous)
                                }
                                if (!change.pressed) break
                            }
                        } finally {
                            isSliderEngaged = false
                        }
                    }
                }.padding(horizontal = inset)
        ) {
            val trackW = size.width.coerceAtLeast(1f)
            val centerY = size.height * 0.5f
            val trackStroke = 2.5.dp.toPx()

            val valFraction = ((safeValue - valueRange.start) / span).coerceIn(0f, 1f)
            val defaultFraction = ((safeDefault - valueRange.start) / span).coerceIn(0f, 1f)
            val thumbX = (if (rtl) 1f - valFraction else valFraction) * trackW
            val defaultX = (if (rtl) 1f - defaultFraction else defaultFraction) * trackW

            val trackStart = Offset(0f, centerY - trackStroke * 0.5f)
            val trackSize = Size(trackW, trackStroke)
            val trackCorner = CornerRadius(trackStroke * 0.5f)
            if (tintBrush != null) {
                drawRoundRect(
                    brush = tintBrush,
                    topLeft = trackStart,
                    size = trackSize,
                    cornerRadius = trackCorner
                )
            } else {
                drawRoundRect(HairlineStrong, trackStart, trackSize, trackCorner)
            }

            val fillStartX = if (isBipolar) defaultX else if (rtl) trackW else 0f
            val fillLeft = minOf(fillStartX, thumbX)
            val fillWidth = abs(thumbX - fillStartX)
            if (tintBrush == null && fillWidth > 0.5f) {
                drawRoundRect(
                    color = if (enabled) accentColor.copy(alpha = 0.90f) else TextDisabled,
                    topLeft = Offset(fillLeft, centerY - trackStroke * 0.5f),
                    size = Size(fillWidth, trackStroke),
                    cornerRadius = CornerRadius(trackStroke * 0.5f, trackStroke * 0.5f)
                )
            }

            if (isBipolar && abs(thumbX - defaultX) > thumbRadius.toPx() + 2.dp.toPx()) {
                val tickW = 1.5.dp.toPx()
                val tickH = 8.dp.toPx()
                drawRoundRect(
                    color = TextSecondary,
                    topLeft = Offset(defaultX - tickW * 0.5f, centerY - tickH * 0.5f),
                    size = Size(tickW, tickH),
                    cornerRadius = CornerRadius(tickW * 0.5f, tickW * 0.5f)
                )
            }
            val center = Offset(thumbX, centerY)
            drawCircle(
                color = Color.Black.copy(alpha = 0.48f),
                radius = thumbRadius.toPx() + 1.5.dp.toPx(),
                center = Offset(thumbX, centerY + 1.dp.toPx())
            )
            drawCircle(if (enabled) TextPrimary else TextDisabled, thumbRadius.toPx(), center)
            if (isBipolar && (!isModified || tintBrush != null && abs(thumbX - defaultX) < thumbRadius.toPx())) {
                drawCircle(StudioTrough.copy(alpha = 1f), 2.dp.toPx(), center)
            }
        }
    }

    val labelStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    val numberStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Normal,
        fontSize = if (inlineValue) 12.5.sp else 13.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    val resetLabel = Modifier.pointerInput(testTag, label, enabled) {
        if (enabled) detectTapGestures(onDoubleTap = { resetToDefault() })
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (inlineValue) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                sliderTrack(Modifier.weight(1f))
                Text(
                    text = displayValue, style = numberStyle, color = valueColor,
                    textAlign = TextAlign.End, maxLines = 1, modifier = resetLabel.width(valueWidth)
                )
            }
            return@BoxWithConstraints
        }
        val numberMinWidth = valueWidth.coerceAtMost(maxWidth * 0.26f)
        val numberMaxWidth = maxWidth * 0.55f
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = resetLabel.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = labelColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline().weight(1f)
                )
                Text(
                    text = displayValue,
                    style = numberStyle,
                    color = valueColor,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline().widthIn(
                        min = numberMinWidth,
                        max = numberMaxWidth
                    )
                )
            }
            sliderTrack(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UnsavedChangesLiquidGlassDialog(
    hostView: View,
    openingPhoto: Boolean,
    onCancel: () -> Unit,
    onConfirmExit: () -> Unit
) {
    StudioDialog(onDismissRequest = onCancel) {
        val cardShape = FortnoxShapes.Panel
        val btnShape = FortnoxShapes.Pill

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .liquidGlassSurface(cardShape, isElevated = true)
                    .verticalScroll(rememberScrollState())
                    .testTag("unsaved_changes_dialog")
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ControlActive)
                        .border(0.85.dp, HairlineMedium, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(if (openingPhoto) R.string.dialog_unsaved_open_title else R.string.dialog_unsaved_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.dialog_unsaved_message),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tactileGlassPress(interactionSource = cancelInteraction, pressedScale = 0.96f)
                            .heightIn(min = 48.dp)
                            .clip(btnShape)
                            .background(ControlIdle)
                            .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, btnShape)
                            .testTag("discard_dialog_cancel_button")
                            .clickable(
                                interactionSource = cancelInteraction,
                                indication = LocalIndication.current
                            ) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onCancel()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextPrimary
                        )
                    }

                    val confirmInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tactileGlassPress(interactionSource = confirmInteraction, pressedScale = 0.96f)
                            .heightIn(min = 48.dp)
                            .clip(btnShape)
                            .background(HalationRed.copy(alpha = 0.16f))
                            .border(FortnoxGlassMetrics.OutlineWidth, HalationRed.copy(alpha = 0.45f), btnShape)
                            .testTag("discard_dialog_confirm_button")
                            .clickable(
                                interactionSource = confirmInteraction,
                                indication = LocalIndication.current
                            ) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                onConfirmExit()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(if (openingPhoto) R.string.action_open_photo else R.string.action_exit),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = HalationRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameRecipeLiquidGlassDialog(
    recipe: FilmPreset,
    hostView: View,
    onCancel: () -> Unit,
    onConfirmRename: (String) -> Unit,
    onUpdateWithCurrentParams: () -> Unit
) {
    var editedName by remember(recipe.id) { mutableStateOf(recipe.name) }
    StudioDialog(onDismissRequest = onCancel) {
        val cardShape = FortnoxShapes.Panel
        val btnShape = FortnoxShapes.Pill

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .liquidGlassSurface(cardShape, isElevated = true)
                    .testTag("rename_recipe_dialog")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ControlActive)
                        .border(0.85.dp, HairlineMedium, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Настройка пресета",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FortnoxGlassMetrics.FieldHeight)
                        .clip(FortnoxShapes.Pill)
                        .background(StudioTrough)
                        .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, FortnoxShapes.Pill)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (editedName.isEmpty()) {
                        Text(
                            text = "Название пресета…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    BasicTextField(
                        value = editedName,
                        onValueChange = { if (it.length <= 32) editedName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(StudioAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_recipe_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val updateInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileGlassPress(interactionSource = updateInteraction, pressedScale = 0.97f)
                        .heightIn(min = 48.dp)
                        .clip(btnShape)
                        .background(ControlSubtle)
                        .border(0.85.dp, HairlineSubtle, btnShape)
                        .testTag("dialog_update_recipe_button")
                        .clickable(
                            interactionSource = updateInteraction,
                            indication = LocalIndication.current
                        ) {
                            FortnoxHaptics.shutterConfirm(hostView)
                            onUpdateWithCurrentParams()
                        }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Обновить пресет",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tactileGlassPress(interactionSource = cancelInteraction, pressedScale = 0.96f)
                            .heightIn(min = 48.dp)
                            .clip(btnShape)
                            .background(ControlIdle)
                            .border(FortnoxGlassMetrics.OutlineWidth, HairlineMedium, btnShape)
                            .testTag("rename_recipe_cancel_button")
                            .clickable(
                                interactionSource = cancelInteraction,
                                indication = LocalIndication.current
                            ) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onCancel()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextPrimary
                        )
                    }

                    val saveInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tactileGlassPress(interactionSource = saveInteraction, pressedScale = 0.96f)
                            .heightIn(min = 48.dp)
                            .clip(btnShape)
                            .background(StudioActionFill)
                            .testTag("rename_recipe_confirm_button")
                            .clickable(
                                interactionSource = saveInteraction,
                                indication = LocalIndication.current
                            ) {
                                FortnoxHaptics.shutterConfirm(hostView)
                                onConfirmRename(editedName)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Сохранить",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = ControlSelectedInk
                        )
                    }
                }
            }
        }
    }
}

internal val FiltersTriRingIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FiltersTriRing",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        val stroke = SolidColor(Color.Black)
        fun ring(cx: Float, cy: Float, r: Float) {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(cx + r, cy)
                arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx - r, cy)
                arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = false, cx + r, cy)
                close()
            }
        }
        ring(12f, 8.6f, 4.5f)
        ring(8.5f, 14.7f, 4.5f)
        ring(15.5f, 14.7f, 4.5f)
    }.build()
}


