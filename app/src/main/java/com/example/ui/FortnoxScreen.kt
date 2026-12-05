package com.example.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome as OutlineAutoAwesome
import androidx.compose.material.icons.outlined.Tune as OutlineTune
import androidx.compose.material.icons.outlined.Palette as OutlinePalette
import androidx.compose.material.icons.outlined.Grain as OutlineGrain
import androidx.compose.material.icons.outlined.Crop as OutlineCrop
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ColorSubGroup
import com.example.EffectToolItem
import com.example.CurveChannel
import com.example.ExportQualityPreset
import com.example.FilmPreset
import com.example.FilterApplyMode
import com.example.FortnoxParams
import com.example.FortnoxUiState
import com.example.FortnoxViewModel
import com.example.HslColorBand
import com.example.LabControlTab
import com.example.LightSubGroup
import com.example.PresetCategory
import com.example.R
import com.example.SpectrumSubTag
import com.example.SplitTonePalette
import com.example.gl.CropAspectPreset
import com.example.gl.CropDragHandle
import com.example.gl.FortnoxGlRenderer
import com.example.gl.FortnoxGlTextureView
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameRatio
import com.example.gl.GeometryMath
import com.example.io.RecentPlatesStore
import com.example.io.UprightMode
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.DarkroomPanel
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.GlassCardBottom
import com.example.ui.theme.GlassCardTop
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassHudPill
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.GlassRimBottom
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

    LaunchedEffect(Unit) {
        viewModel.ensureInitialPlateLoaded(context)
    }

    // Native visual Gallery / Albums launcher (ACTION_PICK -> Google Photos / Samsung Gallery, zero permissions)
    val visualGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            FortnoxHaptics.shutterConfirm(hostView)
            viewModel.loadFromUri(context, uri)
        }
    }

    // Внутренний тихий фолбэк для устройств без штатной галереи ACTION_PICK
    val fallbackPickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            FortnoxHaptics.shutterConfirm(hostView)
            viewModel.loadFromUri(context, uri)
        }
    }

    val fallbackGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            FortnoxHaptics.shutterConfirm(hostView)
            viewModel.loadFromUri(context, uri)
        }
    }

    val launchVisualGallery = {
        try {
            if (RecentPlatesStore.hasVisualGalleryApp(context)) {
                visualGalleryLauncher.launch(RecentPlatesStore.createVisualGalleryIntent())
            } else {
                fallbackPickVisualMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        } catch (_: Exception) {
            try {
                fallbackPickVisualMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (_: Exception) {
                try {
                    fallbackGetContentLauncher.launch("image/*")
                } catch (_: Exception) {
                    viewModel.notifyUserMessage("На устройстве не найдена галерея")
                }
            }
        }
    }

    var showGalleryDialog by rememberSaveable { mutableStateOf(false) }

    val launchSystemPhotoPicker = {
        if (onOpenGallery != null) {
            onOpenGallery.invoke()
        } else if (uiState.recentPlates.isEmpty()) {
            launchVisualGallery()
        } else {
            showGalleryDialog = true
        }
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
            exportCubeLutLauncher.launch(viewModel.suggestedCubeLutFileName())
        } catch (_: Exception) {
            viewModel.notifyUserMessage("На устройстве не найден файловый менеджер")
        }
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
    var photoOnly by rememberSaveable { mutableStateOf(false) }
    var compareOriginal by remember(uiState.bitmap) { mutableStateOf(false) }
    var deckFraction by rememberSaveable { mutableFloatStateOf(0f) }
    val expanded = deckFraction >= 0.5f
    val toggleWorkspaceSize = { deckFraction = if (expanded) 0f else 1f }
    val workspaceState = rememberSaveableStateHolder()

    // Защита от случайного выхода по системной кнопке «Назад»
    BackHandler(
        enabled = uiState.hasUnsavedChanges ||
            pendingExitAction != null ||
            showGalleryDialog ||
            showStudioMenuSheet ||
            showArchiveSheet ||
            expanded || photoOnly || compareOriginal
    ) {
        when {
            showGalleryDialog -> showGalleryDialog = false
            showArchiveSheet -> showArchiveSheet = false
            showStudioMenuSheet -> showStudioMenuSheet = false
            compareOriginal -> compareOriginal = false
            photoOnly -> photoOnly = false
            expanded -> deckFraction = 0f
            pendingExitAction != null -> pendingExitAction = null
            else -> {
                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                pendingExitAction = PendingExitAction.EXIT_APP
            }
        }
    }

    if (showGalleryDialog) {
        StudioGallerySourceDialog(
            recentPlates = uiState.recentPlates,
            hostView = hostView,
            onDismiss = { showGalleryDialog = false },
            onSelectRecent = { item ->
                showGalleryDialog = false
                viewModel.openRecentPlate(context, item)
            },
            onClearRecent = {
                viewModel.clearRecentPlates(context)
                showGalleryDialog = false
            },
            onOpenVisualGallery = {
                showGalleryDialog = false
                launchVisualGallery()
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
            activeLutTitle = uiState.customLut?.title,
            onImportCubeLut = {
                showStudioMenuSheet = false
                launchImportCubeLut()
            },
            onExportCubeLut = {
                showStudioMenuSheet = false
                launchExportCubeLut()
            }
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
                val action = pendingExitAction
                pendingExitAction = null
                when (action) {
                    PendingExitAction.OPEN_GALLERY -> launchSystemPhotoPicker()
                    PendingExitAction.EXIT_APP -> performExitApp()
                    null -> Unit
                }
            }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val sideBySide = maxWidth >= 760.dp || (maxWidth >= 560.dp && maxWidth > maxHeight)
        val floatWorkspace = maxHeight < 580.dp
        val inspectorBudget = (maxHeight - studioNavigationHeight() - if (floatWorkspace) 56.dp else 104.dp)
            .coerceAtLeast(0.dp)
        val compactHeight = (maxHeight * 0.41f).coerceIn(260.dp, 344.dp)
            .coerceAtMost((inspectorBudget - if (floatWorkspace) 64.dp else 96.dp).coerceAtLeast(0.dp))
        val largeHeight = maxOf(compactHeight, (maxHeight * 0.56f).coerceAtMost(520.dp))
            .coerceAtMost(inspectorBudget)
        val deckRange = (largeHeight - compactHeight).coerceAtLeast(0.dp)
        val portraitDeckHeight by animateDpAsState(
            targetValue = compactHeight + deckRange * deckFraction,
            animationSpec = tween(180),
            label = "deck_height"
        )
        val deckRangePx = with(LocalDensity.current) { deckRange.toPx() }.coerceAtLeast(1f)
        val viewportState = if (photoOnly || compareOriginal) {
            uiState.copy(
                params = uiState.params.copy(
                    isGeometryEditActive = !photoOnly && uiState.params.isGeometryEditActive,
                    isSplitEnabled = compareOriginal || uiState.params.isSplitEnabled,
                    splitPosition = if (compareOriginal) 1f else uiState.params.splitPosition,
                    diagnosticMode = if (compareOriginal) 0 else uiState.params.diagnosticMode
                ),
                activeTab = if (photoOnly) LabControlTab.FILTERS else uiState.activeTab
            )
        } else uiState
        val openPhoto = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            if (uiState.hasUnsavedChanges) {
                pendingExitAction = PendingExitAction.OPEN_GALLERY
            } else {
                launchSystemPhotoPicker()
            }
            Unit
        }
        val toolbar: @Composable () -> Unit = {
            StudioTopBar(
                uiState = uiState,
                modifier = Modifier.widthIn(max = 720.dp),
                onOpenPhotoPicker = openPhoto,
                onOpenStudioMenu = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    showStudioMenuSheet = true
                },
                onToggleExportFormat = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.toggleExportFormat()
                },
                onExportImage = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    viewModel.exportFullResolution(context)
                }
            )

        }
        val workspaceBar: @Composable () -> Unit = {
            WorkspaceBar(
                title = when (uiState.activeTab) {
                    LabControlTab.LIGHT -> uiState.selectedLightSubGroup.label
                    LabControlTab.COLOR -> uiState.selectedColorSubGroup.label
                    LabControlTab.EFFECTS -> uiState.selectedEffectTool.label
                    else -> uiState.activeTab.title
                },
                expanded = expanded,
                canResize = !sideBySide,
                onResize = {
                    FortnoxHaptics.apertureDetent(hostView)
                    toggleWorkspaceSize()
                },
                onDrag = { delta ->
                    deckFraction = (deckFraction - delta / deckRangePx).coerceIn(0f, 1f)
                },
                tools = when (uiState.activeTab) {
                    LabControlTab.LIGHT -> LightSubGroup.entries.map { tool ->
                        WorkspaceTool(tool.label, tool == uiState.selectedLightSubGroup) { viewModel.selectLightSubGroup(tool) }
                    }
                    LabControlTab.COLOR -> ColorSubGroup.entries.map { tool ->
                        WorkspaceTool(tool.label, tool == uiState.selectedColorSubGroup) { viewModel.selectColorSubGroup(tool) }
                    }
                    LabControlTab.EFFECTS -> EffectToolItem.entries.map { tool ->
                        WorkspaceTool(tool.label, tool == uiState.selectedEffectTool) { viewModel.selectEffectTool(tool) }
                    }
                    else -> emptyList()
                },
                comparing = compareOriginal,
                onCompare = if (uiState.bitmap == null) null else ({
                    FortnoxHaptics.apertureDetent(hostView)
                    compareOriginal = !compareOriginal
                }),
                onPhotoOnly = if (uiState.bitmap == null) null else ({
                    compareOriginal = false
                    photoOnly = true
                })
            )
        }
        val preview: @Composable (Modifier) -> Unit = { frame ->
            Box(
                modifier = frame
                    .padding(horizontal = if (photoOnly) 0.dp else 12.dp, vertical = if (photoOnly) 0.dp else 4.dp)
                    .clip(RoundedCornerShape(if (photoOnly) 0.dp else 16.dp))
                    .background(CarbonVoid)
            ) {
                OpenGlViewportCanvas(
                    uiState = viewportState,
                    hostView = hostView,
                    onTransformGesture = viewModel::onTransformGesture,
                    onResetZoom = viewModel::resetViewportTransform,
                    onUpdateCropRect = viewModel::updateCropRect,
                    onHoldOriginalChanged = viewModel::setHoldingOriginal,
                    onSetSpotlightCenter = viewModel::setSpotlightCenterAtPoint
                )

                if (uiState.bitmap == null && !uiState.isLoadingImage) {
                    Box(
                        Modifier.fillMaxSize().background(CarbonVoid),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(onClick = openPhoto, shape = MaterialTheme.shapes.large) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.gallery_sheet_title))
                        }
                    }
                }

                if (floatWorkspace && !photoOnly) {
                    Box(Modifier.align(Alignment.BottomCenter).widthIn(max = 500.dp).fillMaxWidth()) {
                        workspaceBar()
                    }
                }
                if (photoOnly) {
                    RestoreWorkspaceButton(
                        onClick = { photoOnly = false },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    )
                } else ViewportFloatingHud(
                    uiState = viewportState,
                    presets = viewModel.presets,
                    onDismissBanner = viewModel::clearStatusBanner,
                    onUndoArchive = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.undoLastArchive(context)
                    },
                    onResetZoom = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.resetViewportTransform()
                    },
                    onCycleDiagnostic = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        compareOriginal = false
                        viewModel.cycleDiagnosticMode()
                    },
                    onUndo = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.undoLastAction()
                    },
                    onRedo = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.redoLastAction()
                    },
                    onResetAll = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        viewModel.resetAllParameters()
                    }
                )
            }
        }
        val controls: @Composable (Dp) -> Unit = { contentHeight ->
            StudioBottomSheetDeck(
                uiState = uiState,
                viewModel = viewModel,
                presets = viewModel.presets,
                hostView = hostView,
                deckContentHeight = contentHeight,
                isPresetsCatalogExpanded = expanded,
                onTogglePresetsCatalogExpanded = toggleWorkspaceSize,
                onOpenArchive = {
                    archiveSheetInitialTab = ArchiveSheetTab.HIDDEN
                    showArchiveSheet = true
                },
                onImportCubeLut = launchImportCubeLut,
                onExportCubeLut = launchExportCubeLut
            )
        }
        if (sideBySide) {
            val panelHeight = (maxHeight - studioNavigationHeight() - if (floatWorkspace) 1.dp else 50.dp).coerceAtLeast(0.dp)
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(if (expanded) 0.92f else 1.12f)) {
                    if (!photoOnly) toolbar()
                    preview(Modifier.weight(1f).fillMaxWidth())
                }
                if (!photoOnly) {
                    Column(Modifier.weight(1f)) {
                        if (!floatWorkspace) workspaceBar()
                        workspaceState.SaveableStateProvider("inspector") { controls(panelHeight) }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!photoOnly) toolbar()
                preview(Modifier.weight(1f).widthIn(max = 860.dp).fillMaxWidth())
                if (!photoOnly) {
                    if (!floatWorkspace) workspaceBar()
                    workspaceState.SaveableStateProvider("inspector") { controls(portraitDeckHeight) }
                }
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    uiState: FortnoxUiState,
    onOpenPhotoPicker: () -> Unit,
    onOpenStudioMenu: () -> Unit,
    onToggleExportFormat: () -> Unit,
    onExportImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val title = stringResource(R.string.app_name)
        val titleStyle = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 19.sp
        )
        val titleWidth = with(density) { textMeasurer.measure(title, titleStyle).size.width.toDp() }
        val actionsWidth = if (density.fontScale > 1.15f) 250.dp else 222.dp
        val stackActions = maxWidth < titleWidth + actionsWidth
        val isCompactWidth = maxWidth < titleWidth + 350.dp || density.fontScale > 1.15f
        val barHorizontalPad = 12.dp
        val buttonHeight = 48.dp
        val compactFormatLabel = remember(uiState.exportQualityPreset, isCompactWidth) {
            if (!isCompactWidth) {
                uiState.exportQualityPreset.label
            } else {
                when (uiState.exportQualityPreset) {
                    ExportQualityPreset.JPG_MAX -> "JPG"
                    ExportQualityPreset.PNG_LOSSLESS -> "PNG"
                    ExportQualityPreset.WEB_2K -> "2K"
                }
            }
        }

        val identity: @Composable (Modifier) -> Unit = { identityModifier ->
            Row(
                modifier = identityModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val loadInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .tactileGlassPress(interactionSource = loadInteraction, pressedScale = 0.92f)
                        .size(buttonHeight)
                        .clip(CircleShape)
                        .studioPane(CircleShape)
                        .testTag("load_image_button")
                        .clickable(
                            interactionSource = loadInteraction,
                            indication = LocalIndication.current,
                            onClick = onOpenPhotoPicker
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_load_image),
                        tint = StudioAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(text = title, style = titleStyle, color = TextPrimary)
                    val outW = uiState.effectiveOutputWidth
                    val outH = uiState.effectiveOutputHeight
                    if (outW > 0 && outH > 0) {
                        val resLabel = if (uiState.isRawDng) "${outW}×${outH} · DNG" else "${outW}×${outH}"
                        Text(
                            text = resLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.8.sp,
                                lineHeight = 12.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = if (uiState.isRawDng) StudioAccent else TextMuted,
                        )
                    }
                }
            }

        }

        val actions: @Composable (Modifier) -> Unit = { actionModifier ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = actionModifier,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val menuInteraction = remember { MutableInteractionSource() }
                val menuBg by animateColorAsState(
                    targetValue = if (uiState.archivedPresetIds.isNotEmpty()) {
                        StudioAccent.copy(alpha = 0.14f)
                    } else {
                        GlassChipIdle
                    },
                    animationSpec = tween(160),
                    label = "menu_btn_bg"
                )
                Box(
                    modifier = Modifier
                        .tactileGlassPress(interactionSource = menuInteraction, pressedScale = 0.92f)
                        .size(buttonHeight)
                        .clip(CircleShape)
                        .background(if (uiState.archivedPresetIds.isEmpty()) Color.Transparent else menuBg)
                        .testTag("studio_menu_button")
                        .clickable(
                            interactionSource = menuInteraction,
                            indication = LocalIndication.current,
                            onClick = onOpenStudioMenu
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_studio_menu),
                        tint = if (uiState.archivedPresetIds.isNotEmpty()) StudioAccent else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.archivedPresetIds.isNotEmpty(),
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.4f, animationSpec = FortnoxMotion.pillSpring()),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.4f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(StudioAccent)
                        )
                    }
                }

                val formatInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .tactileGlassPress(interactionSource = formatInteraction, pressedScale = 0.94f)
                        .animateContentSize(animationSpec = FortnoxMotion.sizeSpring())
                        .heightIn(min = buttonHeight)
                        .clip(CircleShape)
                        .background(GlassChipIdle.copy(alpha = 0.52f))
                        .testTag("export_format_toggle")
                        .clickable(
                            interactionSource = formatInteraction,
                            indication = LocalIndication.current,
                            onClick = onToggleExportFormat
                        )
                        .padding(horizontal = if (isCompactWidth) 10.dp else 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = compactFormatLabel,
                        transitionSpec = { FortnoxMotion.subtleSwap() },
                        label = "export_format_label"
                    ) { fmtLabel ->
                        Text(
                            text = fmtLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = if (isCompactWidth) 10.5.sp else 11.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = StudioAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                val exportInteraction = remember { MutableInteractionSource() }
                val exportEnabled = !uiState.isExporting && uiState.bitmap != null
                Button(
                    onClick = onExportImage,
                    enabled = exportEnabled,
                    interactionSource = exportInteraction,
                    shape = CircleShape,
                    contentPadding = PaddingValues(
                        horizontal = if (isCompactWidth) 12.dp else 14.dp,
                        vertical = 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioAccent,
                        contentColor = CarbonVoid,
                        disabledContainerColor = GlassChipIdle,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .tactileGlassPress(interactionSource = exportInteraction, enabled = exportEnabled, pressedScale = 0.94f)
                        .height(buttonHeight)
                        .testTag("export_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(R.string.action_export_image),
                        modifier = Modifier.size(15.dp)
                    )
                    if (!isCompactWidth) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_export_image),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        val bar = Modifier.fillMaxWidth().padding(horizontal = barHorizontalPad, vertical = 4.dp)
        if (stackActions) {
            Column(bar, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                identity(Modifier.fillMaxWidth())
                actions(Modifier.align(Alignment.End).horizontalScroll(rememberScrollState()))
            }
        } else {
            Row(
                bar.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                identity(Modifier.weight(1f))
                actions(Modifier)
            }
        }
    }
}

@Composable
private fun OpenGlViewportCanvas(
    uiState: FortnoxUiState,
    hostView: View,
    onTransformGesture: (Float, Float, Float) -> Unit,
    onResetZoom: () -> Unit,
    onUpdateCropRect: (Float, Float, Float, Float) -> Unit,
    onHoldOriginalChanged: (Boolean) -> Unit,
    onSetSpotlightCenter: (Float, Float) -> Unit
) {
    val renderer = remember { FortnoxGlRenderer() }
    val glViewRef = remember { arrayOfNulls<FortnoxGlTextureView>(1) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRenderedGlFrame by remember { mutableStateOf(false) }
    var glInitFailed by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableIntStateOf(1) }
    var canvasHeightPx by remember { mutableIntStateOf(1) }
    var activeCropHandle by remember { mutableStateOf(CropDragHandle.NONE) }
    var isMultiTouchOrPanActive by remember { mutableStateOf(false) }

    val currentParams by rememberUpdatedState(uiState.params)
    val currentImageW by rememberUpdatedState(uiState.imageWidth)
    val currentImageH by rememberUpdatedState(uiState.imageHeight)
    val hasBitmap by rememberUpdatedState(uiState.bitmap != null)
    val isSpotlightActive by rememberUpdatedState(uiState.isSpotlightPlacementActive)

    LaunchedEffect(uiState.bitmap, uiState.params, uiState.customLut) {
        if (glViewRef[0] == null) {
            uiState.bitmap?.let { renderer.setBitmap(it) }
            renderer.updateParams(uiState.params)
            renderer.setCustomLut(uiState.customLut)
        }
    }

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
            glViewRef[0]?.shutdown()
            glViewRef[0] = null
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

    val updatedImageRect by rememberUpdatedState(imageRectInCanvas)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("opengl_viewport_canvas")
            .onSizeChanged { size ->
                canvasWidthPx = size.width.coerceAtLeast(1)
                canvasHeightPx = size.height.coerceAtLeast(1)
            }
            .pointerInput(uiState.params.isGeometryEditActive) {
                if (uiState.params.isGeometryEditActive) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val rect = updatedImageRect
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
                            val rect = updatedImageRect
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
                        awaitFirstDown(requireUnconsumed = false)
                        isMultiTouchOrPanActive = false
                        do {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isNotEmpty()) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val isMultiTouch = activeChanges.size >= 2
                                val isZoomedIn = currentParams.zoom > 1.01f
                                if (isMultiTouch || (isZoomedIn && (abs(panChange.x) > 1.5f || abs(panChange.y) > 1.5f))) {
                                    if (!isMultiTouchOrPanActive) {
                                        isMultiTouchOrPanActive = true
                                        onHoldOriginalChanged(false)
                                    }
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
                        isMultiTouchOrPanActive = false
                    }
                }
            }
            .pointerInput(
                uiState.params.isGeometryEditActive,
                uiState.isSpotlightPlacementActive
            ) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (isSpotlightActive && hasBitmap) {
                            val rect = updatedImageRect
                            if (rect.width > 1f && rect.height > 1f) {
                                val relX = ((tapOffset.x - rect.left) / rect.width).coerceIn(0f, 1f)
                                val relY = ((tapOffset.y - rect.top) / rect.height).coerceIn(0f, 1f)
                                FortnoxHaptics.shutterConfirm(hostView)
                                onSetSpotlightCenter(relX, relY)
                            }
                        }
                    },
                    onDoubleTap = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        if (uiState.params.isGeometryEditActive) {
                            onUpdateCropRect(0f, 0f, 1f, 1f)
                        } else {
                            onResetZoom()
                        }
                    },
                    onPress = {
                        if (!uiState.params.isGeometryEditActive &&
                            !isSpotlightActive &&
                            hasBitmap
                        ) {
                            coroutineScope {
                                val holdJob = launch {
                                    delay(140L)
                                    if (!isMultiTouchOrPanActive) {
                                        FortnoxHaptics.zeroDetent(hostView)
                                        onHoldOriginalChanged(true)
                                    }
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    holdJob.cancel()
                                    onHoldOriginalChanged(false)
                                }
                            }
                        }
                    }
                )
            }
    ) {
        val fallbackBmp = uiState.bitmap
        if (fallbackBmp != null && !fallbackBmp.isRecycled && (!hasRenderedGlFrame || glInitFailed)) {
            Image(
                bitmap = fallbackBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        AndroidView(
            factory = { ctx ->
                FortnoxGlTextureView(
                    context = ctx,
                    renderer = renderer,
                    onGlAvailabilityChanged = { glHealthy ->
                        if (glHealthy) {
                            hasRenderedGlFrame = true
                            glInitFailed = false
                        } else {
                            glInitFailed = true
                        }
                    }
                ).apply {
                    syncRenderState(uiState.bitmap, uiState.params, uiState.customLut)
                    requestRender()
                    glViewRef[0] = this
                }
            },
            update = { view ->
                glViewRef[0] = view
                // Dirty-checked GPU sync: skips redundant OpenGL renders on UI-only recompositions
                view.syncRenderState(uiState.bitmap, uiState.params, uiState.customLut)
            },
            modifier = Modifier.fillMaxSize()
        )

        if (uiState.params.isGeometryEditActive && currentImageW > 0 && currentImageH > 0) {
            CropAndPerspectiveOverlay(
                imageRect = imageRectInCanvas,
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
    onDismissBanner: () -> Unit,
    onUndoArchive: () -> Unit,
    onResetZoom: () -> Unit,
    onCycleDiagnostic: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // High-Contrast Frosted Top Floating Pills (Unified 32.dp height across Left & Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                allLooks.find { it.id == idToFind }
            }
            val passLabel = when {
                uiState.params.isSplitEnabled -> "Оригинал"
                uiState.params.diagnosticMode == 1 -> "Карта ореола"
                uiState.params.diagnosticMode == 2 -> "Карта свечения"
                else -> activeLook?.name ?: "Свои настройки"
            }
            val passAccent = when {
                uiState.params.isSplitEnabled -> StudioAccent
                uiState.params.diagnosticMode == 1 -> Color(uiState.params.halationColorMode.swatchHex)
                uiState.params.diagnosticMode == 2 -> Color(uiState.params.bloomGlowMode.swatchHex)
                else -> activeLook?.let { Color(it.accentHex) } ?: TextSecondary
            }
            val isDiagnosticOrSplit = uiState.params.diagnosticMode != 0 || uiState.params.isSplitEnabled
            val hasNamedLook = activeLook != null && activeLook.id != "bypass_raw"
            val hasCustomEdits = uiState.params.hasAnyEffectOrEdit ||
                uiState.params.hasLightAdjustments ||
                abs(uiState.params.filterIntensity - 1.0f) > 0.01f
            val showLeftHudPill = isDiagnosticOrSplit || hasNamedLook || hasCustomEdits
            val hudPillAccentTint by animateColorAsState(
                targetValue = if (isDiagnosticOrSplit) passAccent.copy(alpha = 0.24f) else Color.Transparent,
                animationSpec = tween(180),
                label = "hud_pill_tint"
            )
            val hudPillBorder by animateColorAsState(
                targetValue = if (isDiagnosticOrSplit) passAccent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                animationSpec = tween(180),
                label = "hud_pill_border"
            )
            val hudDotColor by animateColorAsState(
                targetValue = passAccent,
                animationSpec = tween(180),
                label = "hud_dot_color"
            )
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
                                enabled = uiState.params.diagnosticMode != 0,
                                pressedScale = 0.95f
                            )
                            .animateContentSize(animationSpec = FortnoxMotion.sizeSpring())
                            .height(32.dp)
                            .clip(CircleShape)
                            .studioPane(CircleShape)
                            .background(hudPillAccentTint)
                            .border(
                                width = 0.75.dp,
                                color = hudPillBorder,
                                shape = CircleShape
                            )
                            .testTag("diagnostic_mode_chip")
                            .then(
                                if (uiState.params.diagnosticMode != 0) {
                                    Modifier.clickable(
                                        interactionSource = diagInteraction,
                                        indication = LocalIndication.current,
                                        onClick = onCycleDiagnostic
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnimatedVisibility(
                            visible = isDiagnosticOrSplit || hasNamedLook,
                            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.4f, animationSpec = FortnoxMotion.pillSpring()),
                            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.4f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(hudDotColor)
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
                                    fontSize = 11.2.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = TextPrimary,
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
                                imageVector = Icons.Default.Close,
                                contentDescription = "Выключить карту",
                                tint = TextPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (uiState.canUndo || uiState.canRedo || hasCustomEdits || hasNamedLook ||
                isDiagnosticOrSplit || uiState.params.zoom > 1.01f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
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
                                .height(32.dp)
                                .clip(CircleShape)
                                .studioPane(CircleShape)
                                .background(StudioAccent.copy(alpha = 0.16f))
                                .border(0.75.dp, GlassRimAccent, CircleShape)
                                .testTag("reset_zoom_chip")
                                .clickable(
                                    interactionSource = zoomInteraction,
                                    indication = LocalIndication.current,
                                    onClick = onResetZoom
                                )
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomOutMap,
                                contentDescription = "Сбросить масштаб",
                                tint = StudioAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f×", uiState.params.zoom),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = TextPrimary
                            )
                        }
                    }

                    // Combined Compact Undo & Redo Icon Capsule (low-noise when idle so the frame breathes)
                    val canUndo = uiState.canUndo
                    val canRedo = uiState.canRedo
                    val hasHistory = canUndo || canRedo
                    val historyBg by animateColorAsState(
                        targetValue = if (hasHistory) GlassHudPill else GlassHudPill.copy(alpha = 0.56f),
                        animationSpec = tween(160),
                        label = "history_bg"
                    )
                    val historyRim by animateColorAsState(
                        targetValue = Color.White.copy(alpha = if (hasHistory) 0.14f else 0.07f),
                        animationSpec = tween(160),
                        label = "history_rim"
                    )
                    val undoTint by animateColorAsState(
                        targetValue = if (canUndo) StudioAccent else TextSecondary.copy(alpha = 0.26f),
                        animationSpec = tween(150),
                        label = "undo_tint"
                    )
                    val redoTint by animateColorAsState(
                        targetValue = if (canRedo) StudioAccent else TextSecondary.copy(alpha = 0.26f),
                        animationSpec = tween(150),
                        label = "redo_tint"
                    )
                    val undoInteraction = remember { MutableInteractionSource() }
                    val redoInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(historyBg)
                            .border(
                                width = 0.75.dp,
                                color = historyRim,
                                shape = CircleShape
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = undoInteraction, enabled = canUndo, pressedScale = 0.88f)
                                .size(width = 34.dp, height = 32.dp)
                                .testTag("undo_button")
                                .clickable(
                                    interactionSource = undoInteraction,
                                    indication = LocalIndication.current,
                                    enabled = canUndo,
                                    onClick = onUndo
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.cd_undo_step),
                                tint = undoTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.75.dp)
                                .height(14.dp)
                                .background(GridHairline)
                        )
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = redoInteraction, enabled = canRedo, pressedScale = 0.88f)
                                .size(width = 34.dp, height = 32.dp)
                                .testTag("redo_button")
                                .clickable(
                                    interactionSource = redoInteraction,
                                    indication = LocalIndication.current,
                                    enabled = canRedo,
                                    onClick = onRedo
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.cd_redo_step),
                                tint = redoTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    val hasEdits = uiState.params.hasAnyEffectOrEdit ||
                        uiState.params.hasLightAdjustments ||
                        abs(uiState.params.filterIntensity - 1.0f) > 0.01f ||
                        uiState.activePresetId != "bypass_raw" ||
                        uiState.activeFilterId != "bypass_raw" ||
                        uiState.params.diagnosticMode != 0
                    val resetAllInteraction = remember { MutableInteractionSource() }
                    val resetAllBg by animateColorAsState(
                        targetValue = if (hasEdits) GlassHudPill else GlassHudPill.copy(alpha = 0.56f),
                        animationSpec = tween(160),
                        label = "reset_all_bg"
                    )
                    val resetAllTintBg by animateColorAsState(
                        targetValue = if (hasEdits) HalationRed.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = tween(160),
                        label = "reset_all_tint_bg"
                    )
                    val resetAllRim by animateColorAsState(
                        targetValue = if (hasEdits) HalationRed.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.07f),
                        animationSpec = tween(160),
                        label = "reset_all_rim"
                    )
                    val resetAllIconTint by animateColorAsState(
                        targetValue = if (hasEdits) HalationRed else TextSecondary.copy(alpha = 0.26f),
                        animationSpec = tween(150),
                        label = "reset_all_icon"
                    )
                    Box(
                        modifier = Modifier
                            .tactileGlassPress(interactionSource = resetAllInteraction, enabled = hasEdits, pressedScale = 0.90f)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(resetAllBg)
                            .background(resetAllTintBg)
                            .border(
                                width = 0.75.dp,
                                color = resetAllRim,
                                shape = CircleShape
                            )
                            .testTag("reset_parameters_button")
                            .clickable(
                                interactionSource = resetAllInteraction,
                                indication = LocalIndication.current,
                                enabled = hasEdits,
                                onClick = onResetAll
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset_params),
                            tint = resetAllIconTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Auto-Dismissing Status / Toast Pill
        val isBusy = uiState.isLoadingImage ||
            uiState.isAnalyzingPerspective ||
            uiState.isExporting
        val showStatus = isBusy || uiState.statusBannerMessage != null

        val hasUndoArchive = !isBusy && uiState.lastArchivedPresetId != null
        LaunchedEffect(uiState.statusBannerMessage, isBusy, hasUndoArchive) {
            if (!isBusy && uiState.statusBannerMessage != null) {
                delay(if (hasUndoArchive) 3400L else 1800L)
                onDismissBanner()
            }
        }

        AnimatedVisibility(
            visible = showStatus,
            enter = fadeIn(tween(160)) +
                slideInVertically(animationSpec = FortnoxMotion.pillSpring()) { it / 2 } +
                scaleIn(initialScale = 0.92f, animationSpec = FortnoxMotion.pillSpring()),
            exit = fadeOut(tween(130)) +
                slideOutVertically(animationSpec = tween(140)) { it / 2 } +
                scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .padding(horizontal = 16.dp)
        ) {
            val activeText = when {
                uiState.isExporting -> stringResource(R.string.export_in_progress)
                uiState.isAnalyzingPerspective -> "Выравнивание горизонта и перспективы…"
                uiState.isLoadingImage -> "Загрузка снимка…"
                else -> uiState.statusBannerMessage ?: ""
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(GlassCardTop, GlassCardBottom)))
                    .testTag("status_banner")
                    .clickable { onDismissBanner() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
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
                    text = activeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasUndoArchive) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioAccent.copy(alpha = 0.22f))
                            .testTag("undo_archive_banner_button")
                            .clickable(onClick = onUndoArchive)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_undo),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = StudioAccent
                        )
                    }
                } else if (!isBusy && uiState.statusBannerMessage != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Скрыть уведомление",
                        tint = TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun studioNavigationHeight(): Dp =
    64.dp + 16.dp * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)

@Composable
private fun StudioBottomSheetDeck(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    presets: List<FilmPreset>,
    hostView: View,
    deckContentHeight: Dp = 264.dp,
    isPresetsCatalogExpanded: Boolean = false,
    onTogglePresetsCatalogExpanded: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onImportCubeLut: () -> Unit = {},
    onExportCubeLut: () -> Unit = {}
) {
    val navigationHeight = studioNavigationHeight()
    val localContext = LocalContext.current
    var recipeToRename by remember { mutableStateOf<FilmPreset?>(null) }
    var contextMenuPreset by remember { mutableStateOf<FilmPreset?>(null) }
    var presetStepCounter by remember { mutableIntStateOf(0) }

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkroomSurface),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Стабильная адаптивная рабочая область с быстрым однодеревным переходом вкладок (без двойной композиции)
        DirectionalGlassSubpanelTransition(
            targetKey = uiState.activeTab,
            ordinalOf = { it.ordinal },
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .height(deckContentHeight)
                .padding(top = 6.dp)
        ) { tab ->
            if (tab == LabControlTab.EFFECTS) {
                // 2-уровневый чистый раздел «Эффекты»
                EffectsStudioSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    hostView = hostView,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Контекстная верхняя лента раздела («Фильтры», «Свет», «Цвет», «Кадр»)
                    when (tab) {
                        LabControlTab.FILTERS -> {
                            val visibleFavCount = remember(uiState.favoritePresetIds, uiState.archivedPresetIds, uiState.userRecipes) {
                                viewModel.visibleFavoritesCount(uiState)
                            }
                            val visibleRecipesCount = remember(uiState.userRecipes, uiState.archivedPresetIds) {
                                viewModel.visibleUserRecipesCount(uiState)
                            }
                            PresetCategoryStrip(
                                selectedCategory = uiState.selectedPresetCategory,
                                favoritesCount = visibleFavCount,
                                recipesCount = visibleRecipesCount,
                                archivedCount = uiState.archivedPresetIds.size,
                                hostView = hostView,
                                onSelectCategory = viewModel::selectPresetCategory,
                                onStepPreset = { delta ->
                                    viewModel.stepActivePreset(delta)
                                    presetStepCounter++
                                },
                                onOpenArchive = onOpenArchive
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            FilterApplyModeStrip(
                                applyMode = uiState.filterApplyMode,
                                hasActiveFilter = uiState.activePresetId != "bypass_raw" ||
                                    uiState.activeFilterId != "bypass_raw" ||
                                    abs(uiState.params.pushProcess) > 0.01f,
                                isSearchVisible = uiState.isPresetSearchVisible,
                                searchQuery = uiState.presetSearchQuery,
                                isCatalogExpanded = isPresetsCatalogExpanded,
                                hostView = hostView,
                                onSelectMode = viewModel::setFilterApplyMode,
                                onQuickSavePreset = { viewModel.quickSaveCurrentAsUserPreset(localContext) },
                                onToggleSearch = viewModel::togglePresetSearch,
                                onToggleCatalogExpanded = onTogglePresetsCatalogExpanded,
                                onSearchQueryChange = viewModel::updatePresetSearchQuery,
                                onResetFilter = { presets.firstOrNull()?.let(viewModel::applyFilterOrPreset) }
                            )
                        }
                        LabControlTab.LIGHT -> LightQuickModeStrip(
                            uiState = uiState,
                            hostView = hostView,
                            onSelectSubGroup = viewModel::selectLightSubGroup,
                            onAutoBalance = viewModel::autoBalanceLight,
                            onQuickSavePreset = { viewModel.quickSaveCurrentAsUserPreset(localContext) },
                            onResetLight = viewModel::resetLightParameters
                        )
                        LabControlTab.COLOR -> ColorQuickModeStrip(
                            uiState = uiState,
                            hostView = hostView,
                            onSelectSubGroup = viewModel::selectColorSubGroup,
                            onQuickSavePreset = { viewModel.quickSaveCurrentAsUserPreset(localContext) },
                            onResetColor = viewModel::resetColorParameters
                        )
                        LabControlTab.GEOMETRY -> GeometrySubToolbar(
                            params = uiState.params,
                            hostView = hostView,
                            onRotate90 = viewModel::rotate90Clockwise,
                            onFlipHorizontal = viewModel::toggleFlipHorizontal,
                            onFlipVertical = viewModel::toggleFlipVertical,
                            onToggleCropOrientation = viewModel::toggleCropAspectOrientation,
                            onConfirmCrop = viewModel::confirmGeometryCrop,
                            onEnableCropEdit = viewModel::enableGeometryCropEdit,
                            onResetGeometry = viewModel::resetGeometry
                        )
                        LabControlTab.EFFECTS -> Unit
                    }

                    // 2. Прокручиваемая область параметров (занимает весь остаток внутри фиксированных 264.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .height(1.dp)
                            .background(GridHairline)
                    )
                    if (tab == LabControlTab.FILTERS) {
                        // LazyVerticalGrid owns scrolling directly — avoids composing 100+ preset cards eagerly
                        FiltersControlSection(
                            uiState = uiState,
                            viewModel = viewModel,
                            presets = presets,
                            presetStepCounter = presetStepCounter,
                            hostView = hostView,
                            onRenameRecipe = { recipe -> recipeToRename = recipe },
                            onLongPressPreset = { preset -> contextMenuPreset = preset },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = 8.dp)
                        )
                    } else {
                        val inspectorState = rememberSaveableStateHolder()
                        val inspectorKey = when (tab) {
                            LabControlTab.LIGHT -> uiState.selectedLightSubGroup.name
                            LabControlTab.COLOR -> uiState.selectedColorSubGroup.name
                            else -> tab.name
                        }
                        inspectorState.SaveableStateProvider(inspectorKey) {
                            val sheetScrollState = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(sheetScrollState)
                                    .padding(top = 8.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    LabControlTab.GEOMETRY -> GeometryControlSection(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        hostView = hostView
                                    )
                                    LabControlTab.FILTERS, LabControlTab.EFFECTS -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Воздушная нижняя панель навигации со скользящей стеклянной пилюлей Liquid Glass
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GridHairline)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassSheetBottom),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .height(navigationHeight)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .padding(horizontal = 4.dp)
            ) {
                val tabs = LabControlTab.entries
                val navGap = 4.dp
                val density = LocalDensity.current
                val textMeasurer = rememberTextMeasurer()
                val tabStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
                val labelWidth = with(density) {
                    tabs.maxOf { textMeasurer.measure(it.title, tabStyle).size.width }.toDp() + 8.dp
                }
                val selectedTabIndex = tabs.indexOf(uiState.activeTab).coerceAtLeast(0)
                val totalGap = navGap * (tabs.size - 1)
                val showAllTitles = labelWidth * tabs.size + totalGap <= maxWidth
                val selectedWidth = if (showAllTitles) {
                    (maxWidth - totalGap) / tabs.size
                } else labelWidth.coerceAtMost((maxWidth - totalGap - 48.dp * (tabs.size - 1)).coerceAtLeast(48.dp))
                val otherWidth = maxOf(48.dp, (maxWidth - totalGap - selectedWidth) / (tabs.size - 1))
                val navWidth = selectedWidth + otherWidth * (tabs.size - 1) + totalGap
                val navScroll = rememberScrollState()
                val selectedStart = (otherWidth + navGap) * selectedTabIndex
                val viewportWidth = maxWidth
                LaunchedEffect(selectedStart, selectedWidth, viewportWidth) {
                    val (start, end, visibleWidth) = with(density) {
                        Triple(selectedStart.roundToPx(), (selectedStart + selectedWidth).roundToPx(), viewportWidth.roundToPx())
                    }
                    if (start < navScroll.value) navScroll.scrollTo(start)
                    if (end > navScroll.value + visibleWidth) navScroll.scrollTo(end - visibleWidth)
                }
                Box(Modifier.horizontalScroll(navScroll).width(navWidth).fillMaxHeight()) {
                    val indicatorOffset by animateDpAsState(
                        targetValue = selectedStart,
                        animationSpec = FortnoxMotion.pillSpring(),
                        label = "bottom_nav_pill_offset"
                    )
                    val navShape = RoundedCornerShape(18.dp)
                    val indicatorWidth = minOf(54.dp, selectedWidth - 4.dp)
                    Box(
                        Modifier.offset(x = indicatorOffset + (selectedWidth - indicatorWidth) / 2, y = 5.dp)
                            .width(indicatorWidth).height(26.dp)
                            .background(StudioAccentSoft, CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(navGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = uiState.activeTab == tab
                            val hasTabEffect = when (tab) {
                                LabControlTab.FILTERS -> uiState.activePresetId != "bypass_raw" ||
                                    uiState.activeFilterId != "bypass_raw" ||
                                    abs(uiState.params.pushProcess) > 0.01f
                                LabControlTab.LIGHT -> uiState.params.hasPureLightTabAdjustments
                                LabControlTab.COLOR -> uiState.params.hasPureColorTabAdjustments
                                LabControlTab.EFFECTS -> uiState.params.activeEffectsCount > 0
                                LabControlTab.GEOMETRY -> uiState.params.hasGeometryAdjustments
                            }
                            val tabIcon = when (tab) {
                                LabControlTab.FILTERS -> Icons.Outlined.OutlineAutoAwesome
                                LabControlTab.LIGHT -> Icons.Outlined.OutlineTune
                                LabControlTab.COLOR -> Icons.Outlined.OutlinePalette
                                LabControlTab.EFFECTS -> Icons.Outlined.OutlineGrain
                                LabControlTab.GEOMETRY -> Icons.Outlined.OutlineCrop
                            }
                            val tabInteraction = remember { MutableInteractionSource() }
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.08f else 1.0f,
                                animationSpec = FortnoxMotion.pillSpring(),
                                label = "nav_icon_scale"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = when {
                                    isSelected -> StudioAccent
                                    hasTabEffect -> TextPrimary
                                    else -> TextSecondary
                                },
                                animationSpec = tween(160),
                                label = "nav_icon_tint"
                            )
                            val textTint by animateColorAsState(
                                targetValue = if (isSelected || hasTabEffect) TextPrimary else TextSecondary,
                                animationSpec = tween(160),
                                label = "nav_text_tint"
                            )

                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(if (isSelected) selectedWidth else otherWidth)
                                    .tactileGlassPress(interactionSource = tabInteraction, pressedScale = 0.93f)
                                    .height(navigationHeight - 8.dp)
                                    .clip(navShape)
                                    .testTag("tab_${tab.name.lowercase(Locale.US)}")
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.Tab,
                                        interactionSource = tabInteraction,
                                        indication = null
                                    ) {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        viewModel.selectTab(tab)
                                    }
                                    .padding(horizontal = 2.dp, vertical = 5.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = if (showAllTitles || isSelected) null else tab.title,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = hasTabEffect && !isSelected,
                                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.4f, animationSpec = FortnoxMotion.pillSpring()),
                                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.4f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .background(StudioAccent, CircleShape)
                                        )
                                    }
                                }
                                if (showAllTitles || isSelected) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = textTint,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun FilterApplyModeStrip(
    applyMode: FilterApplyMode,
    hasActiveFilter: Boolean,
    isSearchVisible: Boolean,
    searchQuery: String,
    isCatalogExpanded: Boolean,
    hostView: View,
    onSelectMode: (FilterApplyMode) -> Unit,
    onQuickSavePreset: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleCatalogExpanded: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onResetFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.StripHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stripWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = stripWidth)
                    .heightIn(min = 34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                // Скользящий переключатель режима применения («+ Эффекты» / «Только цвет»)
                val density = LocalDensity.current
                val segmentHeight = maxOf(26.dp, with(density) { 14.sp.toDp() } + 10.dp)
                val segmentBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
                val selectedModeIndex = FilterApplyMode.entries.indexOf(applyMode).coerceAtLeast(0)
                val activeBounds = segmentBounds[selectedModeIndex]
                val pillOffsetDp by animateDpAsState(
                    targetValue = with(density) { (activeBounds?.first ?: 0f).toDp() },
                    animationSpec = FortnoxMotion.pillSpring(),
                    label = "apply_mode_pill_x"
                )
                val pillWidthDp by animateDpAsState(
                    targetValue = with(density) { (activeBounds?.second ?: 0f).toDp() },
                    animationSpec = FortnoxMotion.pillSpring(),
                    label = "apply_mode_pill_w"
                )
                Box(
                    modifier = Modifier
                        .height(segmentHeight + 6.dp)
                        .clip(CircleShape)
                        .background(GlassTroughBg)
                        .border(0.75.dp, Color.White.copy(alpha = 0.06f), CircleShape)
                        .testTag("filter_apply_mode_toggle")
                        .padding(3.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (activeBounds != null && pillWidthDp > 0.dp) {
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffsetDp)
                                .width(pillWidthDp)
                                .height(segmentHeight)
                                .clip(CircleShape)
                                .background(StudioAccentSoft)
                                .border(
                                    width = 0.75.dp,
                                    color = GridHairline,
                                    shape = CircleShape
                                )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilterApplyMode.entries.forEachIndexed { idx, mode ->
                            val selected = applyMode == mode
                            val tag = if (mode == FilterApplyMode.WITH_EFFECTS) {
                                "filter_mode_with_effects"
                            } else {
                                "filter_mode_color_only"
                            }
                            val modeInteraction = remember { MutableInteractionSource() }
                            val textTint by animateColorAsState(
                                targetValue = if (selected) TextPrimary else TextSecondary,
                                animationSpec = tween(150),
                                label = "apply_mode_text"
                            )
                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        val x = coords.positionInParent().x
                                        val w = coords.size.width.toFloat()
                                        if (segmentBounds[idx] != (x to w)) {
                                            segmentBounds[idx] = x to w
                                        }
                                    }
                                    .tactileGlassPress(interactionSource = modeInteraction, pressedScale = 0.96f)
                                    .height(segmentHeight)
                                    .clip(CircleShape)
                                    .testTag(tag)
                                    .clickable(
                                        interactionSource = modeInteraction,
                                        indication = null
                                    ) {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSelectMode(mode)
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        fontSize = 11.sp,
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val searchActive = isSearchVisible || searchQuery.isNotBlank()
                    LiquidGlassIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Поиск пресетов",
                        isActive = searchActive,
                        testTag = "search_presets_toggle",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleSearch()
                        }
                    )

                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        LiquidGlassIconButton(
                            icon = Icons.Default.MoreHoriz,
                            contentDescription = "Действия с пресетами",
                            isActive = menuOpen,
                            testTag = "preset_actions_button",
                            onClick = { menuOpen = true }
                        )
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_save_preset)) },
                                modifier = Modifier.testTag("save_custom_preset_button"),
                                onClick = {
                                    menuOpen = false
                                    FortnoxHaptics.shutterConfirm(hostView)
                                    onQuickSavePreset()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isCatalogExpanded) "Свернуть каталог" else "Развернуть каталог") },
                                modifier = Modifier.testTag("expand_presets_catalog_button"),
                                onClick = {
                                    menuOpen = false
                                    onToggleCatalogExpanded()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Сбросить фильтр") },
                                modifier = Modifier.testTag("reset_filter_mode_button"),
                                enabled = hasActiveFilter,
                                onClick = {
                                    menuOpen = false
                                    onResetFilter()
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isSearchVisible,
            enter = fadeIn(tween(150)) + expandVertically(animationSpec = FortnoxMotion.sizeSpring()),
            exit = fadeOut(tween(110)) + shrinkVertically(animationSpec = FortnoxMotion.sizeSpring())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(GlassTroughBg)
                    .border(0.75.dp, GridHairline, CircleShape)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(13.5.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Поиск по названию, характеру или коду…",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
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
                            fontSize = 11.5.sp,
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
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.6f, animationSpec = FortnoxMotion.pillSpring()),
                    exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.6f)
                ) {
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
                            imageVector = Icons.Default.Close,
                            contentDescription = "Очистить поиск",
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetCategoryStrip(
    selectedCategory: PresetCategory,
    favoritesCount: Int,
    recipesCount: Int,
    archivedCount: Int,
    hostView: View,
    onSelectCategory: (PresetCategory) -> Unit,
    onStepPreset: (Int) -> Unit,
    onOpenArchive: () -> Unit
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
            scrollState = catScrollState
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(catScrollState)
                    .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat
                    val isFavCat = cat == PresetCategory.FAVORITES
                    val isRecipesCat = cat == PresetCategory.RECIPES
                    val tag = "category_${cat.name.lowercase()}"

                    if (isFavCat || isRecipesCat) {
                        val count = if (isFavCat) favoritesCount else recipesCount
                        val icon = when {
                            isFavCat && (selected || favoritesCount > 0) -> Icons.Default.Star
                            isFavCat -> Icons.Default.StarBorder
                            selected || recipesCount > 0 -> Icons.Default.Bookmark
                            else -> Icons.Default.BookmarkBorder
                        }
                        Row(
                            modifier = Modifier
                                .height(FortnoxGlassMetrics.ChipHeight)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        selected -> StudioAccentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .testTag(tag)
                                .clickable {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectCategory(cat)
                                }
                                .padding(horizontal = if (count > 0) 10.5.dp else 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = cat.label,
                                tint = if (selected || count > 0) StudioAccent else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            if (count > 0) {
                                Spacer(modifier = Modifier.width(3.5.dp))
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.8.sp,
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (selected) TextPrimary else StudioAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        LiquidGlassChip(
                            label = cat.label,
                            isSelected = selected,
                            testTag = tag,
                            onClick = {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectCategory(cat)
                            }
                        )
                    }
                }

                // Кнопка-чип «Архив» в самом конце ленты категорий
                Row(
                    modifier = Modifier
                        .height(FortnoxGlassMetrics.ChipHeight)
                        .clip(CircleShape)
                        .background(
                            if (archivedCount > 0) {
                                StudioAccent.copy(alpha = 0.14f)
                            } else {
                                GlassChipIdle
                            }
                        )
                        .testTag("category_archive_button")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenArchive()
                        }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = stringResource(R.string.cd_open_archive),
                        tint = if (archivedCount > 0) StudioAccent else TextSecondary,
                        modifier = Modifier.size(13.5.dp)
                    )
                    Text(
                        text = if (archivedCount > 0) "Архив · $archivedCount" else "Архив",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (archivedCount > 0) StudioAccent else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Row(
            modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Капсула быстрого переключения предыдущего/следующего профиля
            Row(
                modifier = Modifier
                    .height(FortnoxGlassMetrics.ChipHeight)
                    .clip(CircleShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 29.dp, height = FortnoxGlassMetrics.ChipHeight)
                        .testTag("prev_preset_button")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStepPreset(-1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Предыдущий пресет",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(12.dp)
                        .background(GridHairline)
                )
                Box(
                    modifier = Modifier
                        .size(width = 29.dp, height = FortnoxGlassMetrics.ChipHeight)
                        .testTag("next_preset_button")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStepPreset(1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Следующий пресет",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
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
    onAutoBalance: () -> Unit,
    onQuickSavePreset: () -> Unit,
    onResetLight: () -> Unit
) {
    val hasLightEdits = uiState.params.hasPureLightTabAdjustments
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val lightScrollState = rememberScrollState()
        EdgeFadedStripContainer(
            modifier = Modifier
                .weight(1f)
                .height(FortnoxGlassMetrics.StripHeight),
            scrollState = lightScrollState
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(lightScrollState)
                    .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 22.dp)
            ) {
                LightSubGroup.entries.forEach { group ->
                    val selected = uiState.selectedLightSubGroup == group
                    val isActive = uiState.params.isLightSubGroupActive(group)
                    LiquidGlassChip(
                        label = group.label,
                        isSelected = selected,
                        isActive = isActive,
                        testTag = "light_group_${group.name.lowercase(Locale.US)}",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectSubGroup(group)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Row(
            modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LiquidGlassIconButton(
                icon = Icons.Default.BookmarkAdd,
                contentDescription = stringResource(R.string.action_save_preset),
                isActive = hasLightEdits || !uiState.params.isIdentity,
                testTag = "quick_save_preset_button",
                onClick = {
                    FortnoxHaptics.shutterConfirm(hostView)
                    onQuickSavePreset()
                }
            )

            LiquidGlassChip(
                label = "Авто",
                isSelected = false,
                isActive = true,
                showActiveDot = false,
                icon = Icons.Default.AutoFixHigh,
                horizontalPadding = 9.dp,
                testTag = "auto_light_button",
                onClick = {
                    FortnoxHaptics.shutterConfirm(hostView)
                    onAutoBalance()
                }
            )

            LiquidGlassResetButton(
                label = "Сброс",
                isActive = hasLightEdits,
                compact = true,
                testTag = "reset_light_button",
                contentDescription = "Сбросить настройки света",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onResetLight()
                }
            )
        }
    }
}

@Composable
private fun ColorQuickModeStrip(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectSubGroup: (ColorSubGroup) -> Unit,
    onQuickSavePreset: () -> Unit,
    onResetColor: () -> Unit
) {
    val hasColorEdits = uiState.params.hasPureColorTabAdjustments
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val colorScrollState = rememberScrollState()
        EdgeFadedStripContainer(
            modifier = Modifier
                .weight(1f)
                .height(FortnoxGlassMetrics.StripHeight),
            scrollState = colorScrollState
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(colorScrollState)
                    .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 22.dp)
            ) {
                ColorSubGroup.entries.forEach { group ->
                    val selected = uiState.selectedColorSubGroup == group
                    val isActive = uiState.params.isColorSubGroupActive(group)
                    LiquidGlassChip(
                        label = group.label,
                        isSelected = selected,
                        isActive = isActive,
                        testTag = "color_group_${group.name.lowercase(Locale.US)}",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectSubGroup(group)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        LiquidGlassIconButton(
            icon = Icons.Default.BookmarkAdd,
            contentDescription = stringResource(R.string.action_save_preset),
            isActive = hasColorEdits || !uiState.params.isIdentity,
            testTag = "quick_save_preset_button",
            onClick = {
                FortnoxHaptics.shutterConfirm(hostView)
                onQuickSavePreset()
            }
        )

        Spacer(modifier = Modifier.width(5.dp))

        LiquidGlassResetButton(
            label = "Сброс",
            isActive = hasColorEdits,
            compact = true,
            testTag = "reset_color_button",
            contentDescription = "Сбросить настройки цвета",
            modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
            onClick = {
                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onResetColor()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetsGridSection(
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
    headerSpectrumStrip: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val filtered = filteredPresets
    val headerCount = (if (headerSliders != null) 1 else 0) + (if (headerSpectrumStrip != null) 1 else 0)

    val gridState = rememberLazyGridState()
    LaunchedEffect(selectedCategory, trimmedQuery, headerSpectrumStrip != null) {
        gridState.scrollToItem(0)
    }
    LaunchedEffect(presetStepCounter) {
        if (presetStepCounter > 0) {
            val itemIdx = filtered.indexOfFirst { it.id == activeItemId }
            if (itemIdx >= 0) {
                gridState.animateScrollToItem(headerCount + itemIdx)
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
        state = gridState,
        modifier = modifier
            .fillMaxSize()
            .testTag("presets_lazy_grid"),
        contentPadding = PaddingValues(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (headerSpectrumStrip != null) {
            item(
                key = "spectrum_subtag_header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "spectrum_header"
            ) {
                headerSpectrumStrip()
            }
        }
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassChipIdle)
                        .testTag("search_empty_state")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ничего не найдено",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
            }
        } else if (selectedCategory == PresetCategory.FAVORITES && filtered.isEmpty()) {
            item(
                key = "favorites_empty_state",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty_state"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(GlassChipIdle)
                        .testTag("favorites_empty_state")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.StarBorder,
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
            }
        } else if (selectedCategory == PresetCategory.RECIPES && filtered.isEmpty()) {
            item(
                key = "recipes_empty_state",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty_state"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(GlassChipIdle)
                        .testTag("recipes_empty_state")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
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
            }
        } else {
            items(
                items = filtered,
                key = { it.id },
                contentType = { if (it.isUserRecipe) "recipe" else "preset" }
            ) { preset ->
                val isSelected = activeItemId == preset.id
                val isFavorite = favoritePresetIds.contains(preset.id)
                PresetGridCard(
                    preset = preset,
                    isSelected = isSelected,
                    isFavorite = isFavorite,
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
    val stockSwatch = remember(preset.accentHex) { Color(preset.accentHex) }
    val cardShape = remember { RoundedCornerShape(10.dp) }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg = if (isSelected) DarkroomElevated else DarkroomPanel.copy(alpha = 0.48f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = cardInteraction, pressedScale = 0.965f)
            .heightIn(min = 56.dp)
            .clip(cardShape)
            .background(cardBg)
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
            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 20.dp)
                .background(stockSwatch, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.5.dp)
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextSecondary
            )
        }
        if (preset.isUserRecipe) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .testTag("rename_recipe_${preset.id}")
                    .clickable {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRenameRecipe(preset)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Изменить пресет",
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        if (preset.id != "bypass_raw") {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .testTag("favorite_toggle_${preset.id}")
                    .clickable {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleFavorite(preset.id)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (isFavorite) StudioAccent else TextMuted,
                    modifier = Modifier.size(14.5.dp)
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun FiltersControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    presets: List<FilmPreset>,
    presetStepCounter: Int,
    hostView: View,
    onRenameRecipe: (FilmPreset) -> Unit,
    onLongPressPreset: (FilmPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val localContext = LocalContext.current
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
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = if (maxWidth < 290.dp * LocalDensity.current.fontScale) 1 else 2
                FlowRow(
                    maxItemsInEachRow = columns,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StudioParameterSlider(
                            label = stringResource(R.string.param_filter_intensity),
                            value = uiState.params.filterIntensity,
                            defaultValue = 1.0f,
                            valueRange = 0.00f..1.25f,
                            formattedValue = "${(uiState.params.filterIntensity * 100).roundToInt()}%",
                            inputAsPercent = true,
                            accentColor = StudioAccent,
                            testTag = "slider_filter_intensity",
                            hostView = hostView,
                            valueWidth = 44.dp,
                            onValueChange = viewModel::updateFilterIntensity
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StudioParameterSlider(
                            label = stringResource(R.string.param_fx_push_process),
                            value = uiState.params.pushProcess,
                            defaultValue = 0.0f,
                            valueRange = -1.00f..2.00f,
                            formattedValue = String.format(Locale.US, "%+.1f ступ.", uiState.params.pushProcess),
                            accentColor = StudioAccent,
                            testTag = "slider_filter_push_pull",
                            hostView = hostView,
                            valueWidth = 52.dp,
                            onValueChange = viewModel::updatePushProcess
                        )
                    }
                }
            }
        }),
        headerSpectrumStrip = if (uiState.selectedPresetCategory == PresetCategory.EXPERIMENTAL) {
            {
                val spectrumScrollState = rememberScrollState()
                EdgeFadedStripContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FortnoxGlassMetrics.ChipHeight),
                    scrollState = spectrumScrollState,
                    alwaysFadeRight = false
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(spectrumScrollState)
                            .testTag("spectrum_subtag_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpectrumSubTag.entries.forEach { tag ->
                            val isTagSelected = uiState.selectedSpectrumSubTag == tag
                            LiquidGlassChip(
                                label = tag.label,
                                isSelected = isTagSelected,
                                testTag = "spectrum_subtag_${tag.name.lowercase(Locale.US)}",
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    viewModel.selectSpectrumSubTag(tag)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            null
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
    )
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_sharpness),
                value = params.sharpness,
                defaultValue = 0.0f,
                valueRange = 0.00f..1.00f,
                formattedValue = "${(params.sharpness * 100).roundToInt()}%",
                inputAsPercent = true,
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
                inputAsPercent = true,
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassChip(
                        label = "Центр акцента",
                        isSelected = uiState.isSpotlightPlacementActive,
                        icon = Icons.Default.MyLocation,
                        testTag = "spotlight_pick_center_button",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.toggleSpotlightPlacement()
                        }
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
        ordinalOf = { it.ordinal }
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioParameterSlider(
                label = stringResource(R.string.param_fx_warmth),
                value = params.warmthShift,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d", (params.warmthShift * 100).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_fx_warmth",
                hostView = hostView,
                onValueChange = viewModel::updateWarmthShift
            )

            StudioParameterSlider(
                label = stringResource(R.string.param_light_tint),
                value = params.tintShift,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d", (params.tintShift * 100).roundToInt()),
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

            StudioParameterSlider(
                label = stringResource(R.string.param_light_color_density),
                value = params.colorDensity,
                defaultValue = 0.0f,
                valueRange = -0.50f..0.80f,
                formattedValue = String.format(Locale.US, "%+d%%", (params.colorDensity * 100).roundToInt()),
                inputAsPercent = true,
                accentColor = StudioAccent,
                testTag = "slider_light_color_density",
                hostView = hostView,
                onValueChange = viewModel::updateColorDensity
            )
        }

        ColorSubGroup.HSL -> {
            HslMatrixStudioEditor(
                params = params,
                selectedBand = uiState.selectedHslBand,
                hostView = hostView,
                onSelectBand = viewModel::selectHslBand,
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
                onShadowTintB = viewModel::updateShadowTintB,
                onHighlightTintR = viewModel::updateHighlightTintR,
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
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 6 Color Channel Chips — full-bleed horizontal scroll with dynamic edge fade
        HorizontalGlassStrip {
            HslColorBand.entries.forEach { band ->
                val isSelected = selectedBand == band
                val isBandActive = params.isHslBandActive(band)
                val swatch = Color(band.swatchHex)
                LiquidGlassSwatchChip(
                    label = band.label,
                    swatchColor = swatch,
                    isSelected = isSelected,
                    isActive = isBandActive,
                    testTag = "hsl_band_${band.name.lowercase(Locale.US)}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectBand(band)
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioParameterSlider(
                label = "Оттенок",
                value = currentHue,
                defaultValue = 0.0f,
                valueRange = -1.00f..1.00f,
                formattedValue = String.format(Locale.US, "%+d°", (currentHue.coerceIn(-1f, 1f) * 45).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_hsl_hue",
                hostView = hostView,
                onValueChange = { onUpdateHue(selectedBand, it) }
            )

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
    onShadowTintB: (Float) -> Unit,
    onHighlightTintR: (Float) -> Unit,
    onHighlightTintB: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("split_toning_editor"),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SectionSpacing)
    ) {
        Text(
            text = "Оттенок в тенях",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
        )

        HorizontalGlassStrip {
            SplitTonePalette.entries.forEach { swatch ->
                val isSelected = abs(params.shadowTintR - swatch.r) < 0.02f &&
                    abs(params.shadowTintG - swatch.g) < 0.02f &&
                    abs(params.shadowTintB - swatch.b) < 0.02f
                val swColor = Color(swatch.swatchHex)
                LiquidGlassSwatchChip(
                    label = swatch.label,
                    swatchColor = swColor,
                    isSelected = isSelected,
                    testTag = "shadow_tone_${swatch.name.lowercase(Locale.US)}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onApplyShadowPalette(swatch)
                    }
                )
            }
        }

        Text(
            text = "Оттенок в бликах",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
        )

        HorizontalGlassStrip {
            SplitTonePalette.entries.forEach { swatch ->
                val isSelected = abs(params.highlightTintR - swatch.r) < 0.02f &&
                    abs(params.highlightTintG - swatch.g) < 0.02f &&
                    abs(params.highlightTintB - swatch.b) < 0.02f
                val swColor = Color(swatch.swatchHex)
                LiquidGlassSwatchChip(
                    label = swatch.label,
                    swatchColor = swColor,
                    isSelected = isSelected,
                    testTag = "highlight_tone_${swatch.name.lowercase(Locale.US)}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onApplyHighlightPalette(swatch)
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioParameterSlider(
                label = "Тени: Циан ↔ Красный",
                value = params.shadowTintR,
                defaultValue = 0.0f,
                valueRange = -0.25f..0.25f,
                formattedValue = String.format(Locale.US, "%+d", (params.shadowTintR * 400).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_shadow_tint_r",
                hostView = hostView,
                onValueChange = onShadowTintR
            )

            StudioParameterSlider(
                label = "Тени: Янтарь ↔ Синий",
                value = params.shadowTintB,
                defaultValue = 0.0f,
                valueRange = -0.25f..0.25f,
                formattedValue = String.format(Locale.US, "%+d", (params.shadowTintB * 400).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_shadow_tint_b",
                hostView = hostView,
                onValueChange = onShadowTintB
            )

            StudioParameterSlider(
                label = "Света: Циан ↔ Красный",
                value = params.highlightTintR,
                defaultValue = 0.0f,
                valueRange = -0.25f..0.25f,
                formattedValue = String.format(Locale.US, "%+d", (params.highlightTintR * 400).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_highlight_tint_r",
                hostView = hostView,
                onValueChange = onHighlightTintR
            )

            StudioParameterSlider(
                label = "Света: Янтарь ↔ Синий",
                value = params.highlightTintB,
                defaultValue = 0.0f,
                valueRange = -0.25f..0.25f,
                formattedValue = String.format(Locale.US, "%+d", (params.highlightTintB * 400).roundToInt()),
                accentColor = StudioAccent,
                testTag = "slider_highlight_tint_b",
                hostView = hostView,
                onValueChange = onHighlightTintB
            )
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
            SpectralCrossPairPreset("amber_teal", "Янтарь / Тил", 62.0f, 344.0f),
            SpectralCrossPairPreset("gold_emerald", "Золото / Изумруд", 72.0f, 304.0f),
            SpectralCrossPairPreset("coral_petrol", "Коралл / Петрол", 36.0f, 354.0f),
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                val isSelected = params.spectralCrossIntensity > 0.01f && hiDiff < 6.0f && shDiff < 6.0f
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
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

    val currentChannel by rememberUpdatedState(selectedChannel)
    val currentUpdatePoint by rememberUpdatedState(onUpdatePoint)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top row: full-bleed Channel selector (RGB, R, G, B) + Quick Curve Presets
        HorizontalGlassStrip {
            CurveChannel.entries.forEach { channel ->
                val isSelected = selectedChannel == channel
                val isChannelActive = params.isCurveChannelActive(channel)
                val chColor = Color(channel.colorHex)
                LiquidGlassSwatchChip(
                    label = channel.label,
                    swatchColor = chColor,
                    isSelected = isSelected,
                    isActive = isChannelActive,
                    testTag = "curve_channel_${channel.name.lowercase()}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectChannel(channel)
                    }
                )
            }

            LiquidGlassChip(
                label = "Киноконтраст",
                isSelected = false,
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(1)
                }
            )
            LiquidGlassChip(
                label = "Матовый",
                isSelected = false,
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(2)
                }
            )
            LiquidGlassChip(
                label = "Кросс",
                isSelected = false,
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onApplyCurvePreset(3)
                }
            )
        }

        // Interactive 5-Point Spline Curve Canvas
        var activeDragNode by remember { mutableIntStateOf(-1) }
        var lastCurveHapticY by remember { mutableFloatStateOf(-1f) }
        var canvasW by remember { mutableIntStateOf(1) }
        var canvasH by remember { mutableIntStateOf(1) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                .height(146.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GlassTroughBg)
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
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val normX = (offset.x / canvasW.toFloat()).coerceIn(0f, 1f)
                                val idx = (normX * 4f).roundToInt().coerceIn(0, 4)
                                activeDragNode = idx
                                val newY = (1f - (offset.y / canvasH.toFloat())).coerceIn(0f, 1f)
                                lastCurveHapticY = newY
                                FortnoxHaptics.apertureDetent(hostView)
                                currentUpdatePoint(currentChannel, idx, newY)
                            },
                            onDragEnd = {
                                activeDragNode = -1
                                lastCurveHapticY = -1f
                            },
                            onDragCancel = {
                                activeDragNode = -1
                                lastCurveHapticY = -1f
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val idx = if (activeDragNode in 0..4) {
                                    activeDragNode
                                } else {
                                    ((change.position.x / canvasW.toFloat()).coerceIn(0f, 1f) * 4f)
                                        .roundToInt()
                                        .coerceIn(0, 4)
                                }
                                val rawY = (1f - (change.position.y / canvasH.toFloat())).coerceIn(0f, 1f)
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
                                currentUpdatePoint(currentChannel, idx, newY)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                val normX = (tapOffset.x / canvasW.toFloat()).coerceIn(0f, 1f)
                                val idx = (normX * 4f).roundToInt().coerceIn(0, 4)
                                val newY = (1f - (tapOffset.y / canvasH.toFloat())).coerceIn(0f, 1f)
                                FortnoxHaptics.apertureDetent(hostView)
                                currentUpdatePoint(currentChannel, idx, newY)
                            },
                            onDoubleTap = { tapOffset ->
                                val normX = (tapOffset.x / canvasW.toFloat()).coerceIn(0f, 1f)
                                val idx = (normX * 4f).roundToInt().coerceIn(0, 4)
                                val defaultY = idx * 0.25f
                                FortnoxHaptics.zeroDetent(hostView)
                                currentUpdatePoint(currentChannel, idx, defaultY)
                            }
                        )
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

        // Bottom 5-Zone Readout Labels (balanced 2-line pro telemetry — zero collision on compact screens)
        val zoneLabels = listOf("Чёрный", "Тени", "Средние", "Светлые", "Белый")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 0..4) {
                val deltaPct = ((activePts[i] - i * 0.25f) * 100f).roundToInt()
                val deltaStr = if (deltaPct == 0) "0" else String.format(Locale.US, "%+d", deltaPct)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = zoneLabels[i],
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.8.sp,
                            lineHeight = 11.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = deltaStr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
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

@Composable
private fun GeometrySubToolbar(
    params: FortnoxParams,
    hostView: View,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onToggleCropOrientation: () -> Unit,
    onConfirmCrop: () -> Unit,
    onEnableCropEdit: () -> Unit,
    onResetGeometry: () -> Unit
) {
    val hasGeomEdits = params.hasGeometryAdjustments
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
            .height(FortnoxGlassMetrics.StripHeight)
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Слева: компактные иконки быстрых трансформаций без громоздких текстовых плашек
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassIconButton(
                icon = Icons.Default.Rotate90DegreesCw,
                contentDescription = "Поворот 90°",
                isActive = params.quarterTurns != 0,
                testTag = "rotate_90_button",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onRotate90()
                }
            )
            LiquidGlassIconButton(
                icon = Icons.Default.Flip,
                contentDescription = "Отразить по горизонтали",
                isActive = params.flipHorizontal,
                testTag = "flip_h_button",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onFlipHorizontal()
                }
            )
            LiquidGlassIconButton(
                icon = Icons.Default.Flip,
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
                icon = Icons.Default.CropRotate,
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

        // Справа: подтверждение рамки и компактный сброс кадра
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val isEditingFrame = params.isGeometryEditActive
            Row(
                modifier = Modifier
                    .height(FortnoxGlassMetrics.ChipHeight)
                    .clip(CircleShape)
                    .background(if (isEditingFrame) StudioAccent else GlassChipIdle)
                    .testTag("confirm_crop_button")
                    .clickable {
                        FortnoxHaptics.shutterConfirm(hostView)
                        if (isEditingFrame) {
                            onConfirmCrop()
                        } else {
                            onEnableCropEdit()
                        }
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isEditingFrame) Icons.Default.Check else Icons.Default.Crop,
                    contentDescription = null,
                    tint = if (isEditingFrame) CarbonVoid else StudioAccent,
                    modifier = Modifier.size(13.5.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isEditingFrame) {
                        stringResource(R.string.action_confirm_crop)
                    } else {
                        stringResource(R.string.action_edit_crop)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = if (isEditingFrame) CarbonVoid else TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            LiquidGlassResetButton(
                label = "Сброс",
                isActive = hasGeomEdits,
                compact = true,
                testTag = "reset_geometry_button",
                contentDescription = "Сбросить геометрию",
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onResetGeometry()
                }
            )
        }
    }
}

@Composable
private fun GeometryControlSection(
    uiState: FortnoxUiState,
    viewModel: FortnoxViewModel,
    hostView: View
) {
    val params = uiState.params
    val activeUprightMode = uiState.activeUprightMode
    val isAnalyzing = uiState.isAnalyzingPerspective
    var selectedAxisTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Закреплённый переключатель режимов: Горизонт | Верт. | Гориз. | Рамка
        LiquidGlassSegmentedRow(
            tabs = listOf("Горизонт", "Верт.", "Гориз.", "Рамка"),
            selectedIndex = selectedAxisTab,
            tagPrefix = "geom_axis",
            hostView = hostView,
            activeDots = listOf(
                abs(params.straightenDegrees) > 0.05f,
                abs(params.verticalPerspective) > 0.01f,
                abs(params.horizontalPerspective) > 0.01f,
                params.hasGalleryFrame
            ),
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
            onSelect = { index ->
                selectedAxisTab = index
                viewModel.setGeometryEditActive(index != 3)
            }
        )

        if (selectedAxisTab == 3) {
            // 2A. Галерейное паспарту (Белая / Чёрная рамка без деформации и кропа снимка)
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

            HorizontalGlassStrip(
                modifier = Modifier.alpha(if (params.hasGalleryFrame) 1f else 0.72f),
                stripTestTag = "gallery_frame_ratio_row"
            ) {
                GalleryFrameRatio.entries.forEach { ratio ->
                    LiquidGlassChip(
                        label = ratio.label,
                        isSelected = params.hasGalleryFrame && params.frameCanvasRatio == ratio,
                        testTag = "frame_ratio_${ratio.name.lowercase(Locale.US)}",
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            viewModel.selectGalleryFrameRatio(ratio)
                        }
                    )
                }
                LiquidGlassChip(
                    label = stringResource(R.string.param_frame_gallery_bottom),
                    isSelected = params.frameGalleryBottom && params.hasGalleryFrame,
                    isActive = params.frameGalleryBottom && params.hasGalleryFrame,
                    testTag = "frame_gallery_bottom_toggle",
                    onClick = {
                        FortnoxHaptics.apertureDetent(hostView)
                        viewModel.toggleGalleryFrameBottom()
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
                    .alpha(if (params.hasGalleryFrame) 1f else 0.45f)
            ) {
                StudioParameterSlider(
                    label = stringResource(R.string.param_frame_thickness),
                    value = params.frameThickness,
                    defaultValue = 0.07f,
                    valueRange = 0.02f..0.22f,
                    formattedValue = "${(params.frameThickness * 100).roundToInt()}%",
                    inputAsPercent = true,
                    accentColor = StudioAccent,
                    testTag = "slider_frame_thickness",
                    hostView = hostView,
                    onValueChange = viewModel::updateGalleryFrameThickness
                )
            }

        } else {
            // 2B. Полноширинная свободная лента форматов кадрирования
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
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectCropAspectPreset(preset)
                        }
                    )
                }
            }

            // 4. Компактная строка автовыравнивания (Upright)
            HorizontalGlassStrip(stripTestTag = "upright_modes_row") {
                UprightMode.entries.forEach { mode ->
                    val isSelected = activeUprightMode == mode
                    LiquidGlassChip(
                        label = mode.label,
                        isSelected = isSelected,
                        showActiveDot = false,
                        icon = if (mode == UprightMode.AUTO) Icons.Default.AutoFixHigh else null,
                        testTag = mode.testTag,
                        enabled = !isAnalyzing,
                        onClick = {
                            FortnoxHaptics.shutterConfirm(hostView)
                            viewModel.autoAlignPerspective(mode)
                        }
                    )
                }
            }

            // 3. Активный прецизионный слайдер выбранной оси
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
            ) {
                when (selectedAxisTab) {
                    0 -> StudioParameterSlider(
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
                    1 -> StudioParameterSlider(
                        label = stringResource(R.string.param_geom_vertical),
                        value = params.verticalPerspective,
                        defaultValue = 0.0f,
                        valueRange = -0.75f..0.75f,
                        formattedValue = String.format(Locale.US, "%+d%%", (params.verticalPerspective * 100).roundToInt()),
                        inputAsPercent = true,
                        accentColor = StudioAccent,
                        testTag = "slider_geom_vertical",
                        hostView = hostView,
                        onValueChange = viewModel::updateVerticalPerspective
                    )
                    else -> StudioParameterSlider(
                        label = stringResource(R.string.param_geom_horizontal),
                        value = params.horizontalPerspective,
                        defaultValue = 0.0f,
                        valueRange = -0.75f..0.75f,
                        formattedValue = String.format(Locale.US, "%+d%%", (params.horizontalPerspective * 100).roundToInt()),
                        inputAsPercent = true,
                        accentColor = StudioAccent,
                        testTag = "slider_geom_horizontal",
                        hostView = hostView,
                        onValueChange = viewModel::updateHorizontalPerspective
                    )
                }
            }
        }
    }
}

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
    inputAsPercent: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    var editValue by rememberSaveable(testTag) { mutableStateOf(false) }
    val compact = FortnoxGlassMetrics.compactHeight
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
    var lastTrackTapUpMs by remember(testTag, label) { mutableLongStateOf(0L) }
    var lastTrackTapPos by remember(testTag, label) { mutableStateOf(Offset.Zero) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentDefaultValue by rememberUpdatedState(safeDefault)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.01f)
    val isModified = abs(safeValue - safeDefault) / span > 0.015f
    val isBipolar = valueRange.start < 0f && valueRange.endInclusive > 0f

    val resetToDefault: () -> Unit = {
        FortnoxHaptics.zeroDetent(hostView)
        lastHapticTick = currentDefaultValue
        wasAtBoundary = false
        currentOnValueChange(currentDefaultValue)
    }

    if (editValue) {
        ParameterValueDialog(
            label = label,
            displayedValue = formattedValue,
            value = safeValue,
            range = valueRange,
            inputAsPercent = inputAsPercent,
            onDismiss = { editValue = false },
            onReset = { resetToDefault(); editValue = false },
            onApply = {
                currentOnValueChange(it)
                FortnoxHaptics.apertureDetent(hostView)
                editValue = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(testTag, label) {
                detectTapGestures(
                    onDoubleTap = { resetToDefault() }
                )
            }
    ) {
        val labelColor by animateColorAsState(
            targetValue = if (isModified) TextPrimary else TextSecondary.copy(alpha = 0.88f),
            animationSpec = tween(durationMillis = 150),
            label = "slider_label_color"
        )
        val valueColor by animateColorAsState(
            targetValue = if (isModified) accentColor else TextMuted,
            animationSpec = tween(durationMillis = 150),
            label = "slider_value_color"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = if (compact) 12.sp else 13.sp,
                    lineHeight = if (compact) 15.sp else 18.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = labelColor,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = formattedValue,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = if (compact) 15.sp else 18.sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = valueColor,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .widthIn(min = (valueWidth * 0.70f).coerceAtLeast(48.dp))
                    .heightIn(min = 32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Ввести значение") { editValue = true }
                    .testTag("${testTag}_value")
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(1.dp))

        val sliderInteractionSource = remember { MutableInteractionSource() }
        val isSliderDragged by sliderInteractionSource.collectIsDraggedAsState()
        val isSliderPressed by sliderInteractionSource.collectIsPressedAsState()
        val isSliderEngaged = isSliderDragged || isSliderPressed
        val thumbRadius by animateDpAsState(
            targetValue = if (isSliderEngaged) 8.dp else 6.dp,
            animationSpec = FortnoxMotion.pillSpring(),
            label = "slider_thumb_radius"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(testTag, label) {
                    val slopPx = viewConfiguration.touchSlop
                    val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
                    val maxDoubleTapDistPx = 48.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downPos = down.position
                        val downTime = down.uptimeMillis
                        var maxMoveSq = 0f
                        var upPos = downPos
                        var upTime = downTime
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            val dx = change.position.x - downPos.x
                            val dy = change.position.y - downPos.y
                            val distSq = dx * dx + dy * dy
                            if (distSq > maxMoveSq) maxMoveSq = distSq
                            if (!change.pressed) {
                                upPos = change.position
                                upTime = change.uptimeMillis
                                break
                            }
                        }
                        val wasQuickTap = maxMoveSq <= (slopPx * slopPx) && (upTime - downTime) <= 280L
                        if (wasQuickTap) {
                            val dt = upTime - lastTrackTapUpMs
                            val ddx = upPos.x - lastTrackTapPos.x
                            val ddy = upPos.y - lastTrackTapPos.y
                            if (lastTrackTapUpMs > 0L && dt in 1L..doubleTapTimeoutMs && (ddx * ddx + ddy * ddy) <= maxDoubleTapDistPx * maxDoubleTapDistPx) {
                                lastTrackTapUpMs = 0L
                                resetToDefault()
                            } else {
                                lastTrackTapUpMs = upTime
                                lastTrackTapPos = upPos
                            }
                        } else {
                            lastTrackTapUpMs = 0L
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Custom Flush-Aligned Hairline Studio Track & Pearl Thumb Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .padding(horizontal = 6.dp)
            ) {
                val trackW = size.width.coerceAtLeast(1f)
                val centerY = size.height * 0.5f
                val trackStroke = 3.dp.toPx()

                val valFraction = ((safeValue - valueRange.start) / span).coerceIn(0f, 1f)
                val defaultFraction = ((safeDefault - valueRange.start) / span).coerceIn(0f, 1f)
                val thumbX = valFraction * trackW
                val defaultX = defaultFraction * trackW

                // 1. Base Inactive Hairline Track
                drawLine(
                    color = TextMuted.copy(alpha = 0.32f),
                    start = Offset(0f, centerY),
                    end = Offset(trackW, centerY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round
                )

                // 3. Active Value Fill (From Center 0 for Bipolar Sliders; From Left for Unipolar)
                val fillStartX = if (isBipolar) defaultX else 0f
                if (abs(thumbX - fillStartX) > 0.5f) {
                    drawLine(
                        color = accentColor,
                        start = Offset(fillStartX, centerY),
                        end = Offset(thumbX, centerY),
                        strokeWidth = trackStroke,
                        cap = StrokeCap.Round
                    )
                }

                if (isBipolar && abs(thumbX - defaultX) > thumbRadius.toPx() + 2.dp.toPx()) {
                    drawCircle(TextMuted, 1.5.dp.toPx(), Offset(defaultX, centerY))
                }
                val center = Offset(thumbX, centerY)
                if (isSliderEngaged) drawCircle(accentColor.copy(alpha = 0.14f), 11.dp.toPx(), center)
                drawCircle(GlassSheetTop, thumbRadius.toPx() + 1.dp.toPx(), center)
                drawCircle(TextPrimary, thumbRadius.toPx(), center)
            }

            // Transparent Interactive Slider Layer (preserves native M3 drag, tap & accessibility semantics)
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 22.dp) {
                Slider(
                    value = safeValue,
                    interactionSource = sliderInteractionSource,
                    onValueChange = { rawValue ->
                        val stepResult = MechanicalDetentEvaluator.evaluateSliderMove(
                            previousValue = safeValue,
                            rawValue = rawValue,
                            defaultValue = safeDefault,
                            rangeStart = valueRange.start,
                            rangeEnd = valueRange.endInclusive,
                            lastTickAnchor = lastHapticTick,
                            wasAtBoundary = wasAtBoundary,
                            customStep = hapticStep
                        )
                        lastHapticTick = stepResult.nextAnchorValue
                        wasAtBoundary = stepResult.nextWasAtBoundary
                        when (stepResult.event) {
                            MechanicalHapticEvent.ZERO_DETENT -> FortnoxHaptics.zeroDetent(hostView)
                            MechanicalHapticEvent.APERTURE_DETENT -> FortnoxHaptics.apertureDetent(hostView)
                            MechanicalHapticEvent.HARD_STOP -> FortnoxHaptics.hardStop(hostView)
                            MechanicalHapticEvent.NONE -> Unit
                        }
                        currentOnValueChange(stepResult.snappedValue)
                    },
                    valueRange = valueRange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Transparent,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        disabledThumbColor = Color.Transparent,
                        disabledActiveTrackColor = Color.Transparent,
                        disabledInactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .semantics { contentDescription = label; stateDescription = formattedValue }
                        .testTag(testTag)
                )
            }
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
    Dialog(onDismissRequest = onCancel) {
        val cardShape = RoundedCornerShape(24.dp)

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .studioPane(cardShape)
                    .verticalScroll(rememberScrollState())
                    .testTag("unsaved_changes_dialog")
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(StudioAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(if (openingPhoto) R.string.dialog_unsaved_open_title else R.string.dialog_unsaved_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp
                ),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.dialog_unsaved_message),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(GlassChipIdle)
                        .testTag("discard_dialog_cancel_button")
                        .clickable {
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(HalationRed.copy(alpha = 0.22f))
                        .testTag("discard_dialog_confirm_button")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onConfirmExit()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(if (openingPhoto) R.string.action_open_photo else R.string.action_exit),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium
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
    Dialog(onDismissRequest = onCancel) {
        val cardShape = RoundedCornerShape(24.dp)

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .fillMaxWidth()
                    .studioPane(cardShape)
                    .verticalScroll(rememberScrollState())
                    .testTag("rename_recipe_dialog")
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(StudioAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Настройка пресета",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp
                ),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassTroughBg)
                    .padding(horizontal = 14.dp),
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

            // Кнопка перезаписи параметров рецепта текущими настройками кадра
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(GlassChipIdle)
                    .testTag("dialog_update_recipe_button")
                    .clickable {
                        FortnoxHaptics.shutterConfirm(hostView)
                        onUpdateWithCurrentParams()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Обновить пресет",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(GlassChipIdle)
                        .testTag("rename_recipe_cancel_button")
                        .clickable {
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(StudioAccent.copy(alpha = 0.22f))
                        .testTag("rename_recipe_confirm_button")
                        .clickable {
                            FortnoxHaptics.shutterConfirm(hostView)
                            onConfirmRename(editedName)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Сохранить",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = StudioAccent
                        )
                    }
                }
            }
            }
        }
    }
}


