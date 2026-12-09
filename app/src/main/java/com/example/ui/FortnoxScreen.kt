package com.example.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import android.app.Activity
import android.net.Uri
import android.os.SystemClock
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
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.LineHeightStyle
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
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.GlassCardIdleBg
import com.example.ui.theme.GlassChipBorderActive
import com.example.ui.theme.GlassChipBorderIdle
import com.example.ui.theme.GlassChipBorderSelected
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassGrabberHandle
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.GlassSegmentedPillBottom
import com.example.ui.theme.GlassSegmentedPillTop
import com.example.ui.theme.GlassSegmentedRimBottom
import com.example.ui.theme.GlassSegmentedRimTop
import com.example.ui.theme.GlassSelectedCardBottom
import com.example.ui.theme.GlassSelectedCardTop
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
    var isPresetsCatalogExpanded by rememberSaveable { mutableStateOf(false) }
    var panelDetent by rememberSaveable { mutableStateOf(LiquidPanelDetent.COLLAPSED) }

    LaunchedEffect(uiState.plateLoadSequence) {
        if (uiState.plateLoadSequence > 0) {
            panelDetent = LiquidPanelDetent.COLLAPSED
            isPresetsCatalogExpanded = false
        }
    }

    LaunchedEffect(uiState.activeTab) {
        if (uiState.activeTab != LabControlTab.FILTERS && isPresetsCatalogExpanded) {
            isPresetsCatalogExpanded = false
        }
    }

    LaunchedEffect(isPresetsCatalogExpanded) {
        if (isPresetsCatalogExpanded && panelDetent != LiquidPanelDetent.EXPANDED) {
            panelDetent = LiquidPanelDetent.EXPANDED
        } else if (!isPresetsCatalogExpanded && panelDetent == LiquidPanelDetent.EXPANDED && uiState.activeTab == LabControlTab.FILTERS) {
            panelDetent = LiquidPanelDetent.COMPACT
        }
    }

    // Защита от случайного выхода по системной кнопке «Назад»
    BackHandler(
        enabled = uiState.hasUnsavedChanges ||
            pendingExitAction != null ||
            showGalleryDialog ||
            showStudioMenuSheet ||
            showArchiveSheet ||
            isPresetsCatalogExpanded ||
            panelDetent != LiquidPanelDetent.COLLAPSED
    ) {
        when {
            showGalleryDialog -> showGalleryDialog = false
            showArchiveSheet -> showArchiveSheet = false
            showStudioMenuSheet -> showStudioMenuSheet = false
            isPresetsCatalogExpanded -> isPresetsCatalogExpanded = false
            panelDetent == LiquidPanelDetent.EXPANDED -> panelDetent = LiquidPanelDetent.COMPACT
            pendingExitAction != null -> pendingExitAction = null
            uiState.hasUnsavedChanges -> {
                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                pendingExitAction = PendingExitAction.EXIT_APP
            }
            panelDetent == LiquidPanelDetent.COMPACT -> panelDetent = LiquidPanelDetent.COLLAPSED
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
    ) {
        val sideBySide = maxWidth >= 560.dp && maxWidth > maxHeight
        LaunchedEffect(panelDetent, sideBySide) {
            if (!sideBySide && panelDetent == LiquidPanelDetent.COLLAPSED && uiState.params.isGeometryEditActive) {
                viewModel.setGeometryEditOverlay(false)
            }
        }
        val isExpandedPanel = panelDetent == LiquidPanelDetent.EXPANDED ||
            (isPresetsCatalogExpanded && uiState.activeTab == LabControlTab.FILTERS)
        val sheetOverhead = if (maxHeight < 600.dp) 182.dp else 244.dp
        val maxContentForViewport = (maxHeight - sheetOverhead).coerceAtLeast(180.dp)
        val compactTargetHeight = when {
            maxHeight < 600.dp && uiState.activeTab == LabControlTab.FILTERS -> 236.dp
            maxHeight < 600.dp -> (maxHeight * 0.38f).coerceIn(192.dp, 226.dp)
            uiState.activeTab == LabControlTab.EFFECTS -> (maxHeight * 0.33f).coerceIn(238.dp, 272.dp)
            uiState.activeTab == LabControlTab.FILTERS -> (maxHeight * 0.29f).coerceIn(222.dp, 250.dp)
            else -> (maxHeight * 0.30f).coerceIn(220.dp, 252.dp)
        }.coerceAtMost(maxContentForViewport)
        val portraitDeckHeight by animateDpAsState(
            targetValue = if (isExpandedPanel) {
                (maxHeight * 0.56f).coerceAtMost(500.dp).coerceAtMost(maxContentForViewport + 68.dp)
            } else {
                compactTargetHeight
            },
            animationSpec = FortnoxMotion.pillSpring(),
            label = "deck_height"
        )
        val openPhoto = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            if (uiState.hasUnsavedChanges) {
                pendingExitAction = PendingExitAction.OPEN_GALLERY
            } else {
                launchSystemPhotoPicker()
            }
            Unit
        }
        val openStudioMenu: () -> Unit = {
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            showStudioMenuSheet = true
        }
        val toolbar: @Composable () -> Unit = {
            StudioTopBar(
                uiState = uiState,
                modifier = Modifier.widthIn(max = 720.dp),
                onOpenPhotoPicker = openPhoto,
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
        val isCompactViewport = maxHeight < 600.dp
        val emptyTopClearance = when {
            sideBySide -> 56.dp
            isCompactViewport -> if (panelDetent == LiquidPanelDetent.COLLAPSED) 54.dp else 88.dp
            else -> if (panelDetent == LiquidPanelDetent.COLLAPSED) 68.dp else 108.dp
        }
        val emptyBottomClearance = when {
            sideBySide -> 8.dp
            panelDetent == LiquidPanelDetent.COLLAPSED -> if (isCompactViewport) 114.dp else 136.dp
            else -> portraitDeckHeight + (if (isCompactViewport) 108.dp else 140.dp)
        }
        val preview: @Composable (Modifier) -> Unit = { frame ->
            Box(
                modifier = frame.background(CarbonVoid)
            ) {
                OpenGlViewportCanvas(
                    uiState = uiState,
                    hostView = hostView,
                    onTransformGesture = viewModel::onTransformGesture,
                    onResetZoom = viewModel::resetViewportTransform,
                    onUpdateCropRect = viewModel::updateCropRect,
                    onHoldOriginalChanged = viewModel::setHoldingOriginal,
                    onSetSpotlightCenter = viewModel::setSpotlightCenterAtPoint
                )

                if (uiState.bitmap == null && !uiState.isLoadingImage) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(listOf(DarkroomElevated, DarkroomSurface, CarbonVoid))
                            )
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(top = emptyTopClearance, bottom = emptyBottomClearance),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyPickerInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .tactileGlassPress(interactionSource = emptyPickerInteraction, pressedScale = 0.94f)
                                .height(48.dp)
                                .liquidGlassSurface(shape = CircleShape, isElevated = true)
                                .clickable(
                                    interactionSource = emptyPickerInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    FortnoxHaptics.apertureDetent(hostView)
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

        if (sideBySide) {
            val panelHeight = (maxHeight - 136.dp).coerceAtLeast(180.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(if (isExpandedPanel) 0.85f else 1.15f)
                        .fillMaxHeight()
                ) {
                    preview(Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        toolbar()
                        ViewportFloatingHud(
                            uiState = uiState,
                            presets = viewModel.presets,
                            hostView = hostView,
                            showBottomStatusBanner = true,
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
                                viewModel.cycleDiagnosticMode()
                            },
                            onToggleCompare = {
                                FortnoxHaptics.zeroDetent(hostView)
                                val isNowSplit = uiState.params.isSplitEnabled && uiState.params.splitPosition >= 0.99f
                                viewModel.setHoldingOriginal(!isNowSplit)
                            },
                            onHoldCompareChanged = viewModel::setHoldingOriginal,
                            onOpenFiltersTab = {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                viewModel.selectTab(LabControlTab.FILTERS)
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
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioFloatingLiquidSheet(
                        uiState = uiState,
                        viewModel = viewModel,
                        presets = viewModel.presets,
                        hostView = hostView,
                        detent = if (panelDetent == LiquidPanelDetent.COLLAPSED) LiquidPanelDetent.COMPACT else panelDetent,
                        deckContentHeight = panelHeight,
                        isPresetsCatalogExpanded = isPresetsCatalogExpanded,
                        onDetentChange = { next ->
                            if (next != LiquidPanelDetent.COLLAPSED) {
                                panelDetent = next
                                isPresetsCatalogExpanded = next == LiquidPanelDetent.EXPANDED &&
                                    uiState.activeTab == LabControlTab.FILTERS
                            }
                        },
                        onTogglePresetsCatalogExpanded = {
                            isPresetsCatalogExpanded = !isPresetsCatalogExpanded
                        },
                        onOpenStudioMenu = openStudioMenu,
                        onOpenArchive = {
                            archiveSheetInitialTab = ArchiveSheetTab.HIDDEN
                            showArchiveSheet = true
                        },
                        onOpenManageCatalog = {
                            archiveSheetInitialTab = ArchiveSheetTab.MANAGE
                            showArchiveSheet = true
                        },
                        onImportCubeLut = launchImportCubeLut,
                        onExportCubeLut = launchExportCubeLut,
                        hugContent = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    StudioLiquidDock(
                        uiState = uiState,
                        isPanelOpen = true,
                        hostView = hostView,
                        onSelectTab = { tab ->
                            viewModel.selectTab(tab)
                        },
                        horizontalPadding = 0.dp
                    )
                }
            }
        } else {
            // 1. Edge-to-edge photograph viewport (pinned across all tab & search changes)
            preview(Modifier.fillMaxSize())

            // 2. Top Floating Capsules + Contextual HUD strip
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = if (isCompactViewport) 2.dp else 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 6.dp)
            ) {
                toolbar()
                if (panelDetent != LiquidPanelDetent.COLLAPSED) {
                    ViewportFloatingHud(
                        uiState = uiState,
                        presets = viewModel.presets,
                        hostView = hostView,
                        showBottomStatusBanner = false,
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
                            viewModel.cycleDiagnosticMode()
                        },
                        onToggleCompare = {
                            FortnoxHaptics.zeroDetent(hostView)
                            val isNowSplit = uiState.params.isSplitEnabled && uiState.params.splitPosition >= 0.99f
                            viewModel.setHoldingOriginal(!isNowSplit)
                        },
                        onHoldCompareChanged = viewModel::setHoldingOriginal,
                        onOpenFiltersTab = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectTab(LabControlTab.FILTERS)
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
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Bottom Floating Liquid Stack: Status Toast + State-A HUD Orbs / Floating Panel + Liquid Glass Dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = if (isCompactViewport) 4.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 8.dp)
            ) {
                ViewportStatusBannerPill(
                    uiState = uiState,
                    renderPill = !isCompactViewport || panelDetent == LiquidPanelDetent.COLLAPSED,
                    onDismissBanner = viewModel::clearStatusBanner,
                    onUndoArchive = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.undoLastArchive(context)
                    }
                )

                // State A floating HUD orb strip when panel is COLLAPSED
                CollapsedCanvasLiquidHudRow(
                    visible = panelDetent == LiquidPanelDetent.COLLAPSED,
                    uiState = uiState,
                    hostView = hostView,
                    onUndo = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.undoLastAction()
                    },
                    onRedo = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.redoLastAction()
                    },
                    onToggleCompare = {
                        FortnoxHaptics.zeroDetent(hostView)
                        val isNowSplit = uiState.params.isSplitEnabled && uiState.params.splitPosition >= 0.99f
                        viewModel.setHoldingOriginal(!isNowSplit)
                    },
                    onHoldCompareChanged = viewModel::setHoldingOriginal,
                    onResetZoom = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.resetViewportTransform()
                    },
                    onCycleDiagnostic = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.cycleDiagnosticMode()
                    },
                    onResetAll = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        viewModel.resetAllParameters()
                    }
                )

                // States B, C, D: Floating Liquid Glass Panel above Dock
                AnimatedVisibility(
                    visible = panelDetent != LiquidPanelDetent.COLLAPSED,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        animationSpec = FortnoxMotion.pillSpring(),
                        initialOffsetY = { it / 3 }
                    ),
                    exit = fadeOut(tween(140)) + slideOutVertically(
                        animationSpec = tween(150),
                        targetOffsetY = { it / 3 }
                    )
                ) {
                    StudioFloatingLiquidSheet(
                        uiState = uiState,
                        viewModel = viewModel,
                        presets = viewModel.presets,
                        hostView = hostView,
                        detent = panelDetent,
                        deckContentHeight = portraitDeckHeight,
                        isPresetsCatalogExpanded = isPresetsCatalogExpanded,
                        onDetentChange = { next ->
                            panelDetent = next
                            if (uiState.activeTab == LabControlTab.FILTERS) {
                                isPresetsCatalogExpanded = next == LiquidPanelDetent.EXPANDED
                            }
                        },
                        onTogglePresetsCatalogExpanded = {
                            isPresetsCatalogExpanded = !isPresetsCatalogExpanded
                        },
                        onOpenStudioMenu = openStudioMenu,
                        onOpenArchive = {
                            archiveSheetInitialTab = ArchiveSheetTab.HIDDEN
                            showArchiveSheet = true
                        },
                        onOpenManageCatalog = {
                            archiveSheetInitialTab = ArchiveSheetTab.MANAGE
                            showArchiveSheet = true
                        },
                        onImportCubeLut = launchImportCubeLut,
                        onExportCubeLut = launchExportCubeLut,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    )
                }

                StudioLiquidDock(
                    uiState = uiState,
                    isPanelOpen = panelDetent != LiquidPanelDetent.COLLAPSED,
                    hostView = hostView,
                    onSelectTab = { tab ->
                        if (panelDetent == LiquidPanelDetent.COLLAPSED) {
                            panelDetent = LiquidPanelDetent.COMPACT
                            viewModel.selectTab(tab)
                        } else if (uiState.activeTab == tab) {
                            panelDetent = LiquidPanelDetent.COLLAPSED
                            isPresetsCatalogExpanded = false
                        } else {
                            viewModel.selectTab(tab)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    uiState: FortnoxUiState,
    onOpenPhotoPicker: () -> Unit,
    onToggleExportFormat: () -> Unit,
    onExportImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPhoto = uiState.bitmap != null
    val effectiveDims = remember(
        uiState.imageWidth,
        uiState.imageHeight,
        uiState.params.quarterTurns,
        uiState.params.cropLeft,
        uiState.params.cropTop,
        uiState.params.cropRight,
        uiState.params.cropBottom
    ) {
        if (uiState.imageWidth <= 0 || uiState.imageHeight <= 0) {
            null
        } else {
            val swapped = (uiState.params.quarterTurns % 2) != 0
            val w = if (swapped) uiState.imageHeight else uiState.imageWidth
            val h = if (swapped) uiState.imageWidth else uiState.imageHeight
            val cw = (w * (uiState.params.cropRight - uiState.params.cropLeft)).toInt().coerceAtLeast(1)
            val ch = (h * (uiState.params.cropBottom - uiState.params.cropTop)).toInt().coerceAtLeast(1)
            cw to ch
        }
    }
    val shortFormat = when (uiState.exportQualityPreset) {
        ExportQualityPreset.JPG_MAX -> "JPG"
        ExportQualityPreset.PNG_LOSSLESS -> "PNG"
        ExportQualityPreset.WEB_2K -> "2K"
    }
    val subtitleText = when {
        effectiveDims != null -> {
            val suffix = if (uiState.isRawDng) "DNG" else shortFormat
            "${effectiveDims.first} × ${effectiveDims.second} · $suffix"
        }
        uiState.isLoadingImage -> "Загрузка…"
        else -> "Выберите снимок"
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
        val titleWidth = with(density) { textMeasurer.measure(title, titleStyle).size.width.toDp() }
        val subtitleWidth = with(density) { textMeasurer.measure(subtitleText, subtitleStyle).size.width.toDp() }
        val centerTextWidth = maxOf(titleWidth, subtitleWidth)
        val isNarrowBar = maxWidth < 360.dp
        val orbSize = if (isNarrowBar) 40.dp else FortnoxGlassMetrics.OrbSize
        val formatLabel = if (isNarrowBar) shortFormat else uiState.exportQualityPreset.label.let {
            if (it.length > 6) shortFormat else it
        }
        val formatTextStyle = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Medium,
            fontSize = if (isNarrowBar) 11.5.sp else 12.5.sp,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val formatChipHorizontalPad = if (isNarrowBar) 10.dp else 13.dp
        val measuredFormatWidth = with(density) {
            textMeasurer.measure(formatLabel, formatTextStyle).size.width.toDp()
        } + formatChipHorizontalPad * 2 + 18.dp
        val rightClusterEstimatedWidth = measuredFormatWidth + 8.dp + orbSize
        val symmetricPad = maxOf(orbSize, rightClusterEstimatedWidth) + 8.dp
        val canCenterSymmetrically = (maxWidth - 32.dp - symmetricPad * 2) >= centerTextWidth

        val leftPickerButton: @Composable (Modifier) -> Unit = { btnMod ->
            LiquidGlassOrbButton(
                icon = Icons.Outlined.Image,
                contentDescription = stringResource(R.string.cd_load_image),
                onClick = onOpenPhotoPicker,
                size = orbSize,
                testTag = "load_image_button",
                modifier = btnMod
            )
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
                Text(
                    text = subtitleText,
                    style = subtitleStyle,
                    color = if (uiState.isRawDng) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val rightExportCluster: @Composable (Modifier) -> Unit = { rowMod ->
            Row(
                modifier = rowMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val formatInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tactileGlassPress(interactionSource = formatInteraction, pressedScale = 0.94f)
                        .testTag("export_format_toggle")
                        .clickable(
                            interactionSource = formatInteraction,
                            indication = null,
                            onClick = onToggleExportFormat
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .height(if (isNarrowBar) 36.dp else 40.dp)
                            .liquidGlassSurface(shape = CircleShape, isElevated = true)
                            .padding(horizontal = formatChipHorizontalPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedContent(
                            targetState = formatLabel,
                            transitionSpec = { FortnoxMotion.subtleSwap() },
                            label = "export_format_label"
                        ) { fmtLabel ->
                            Text(
                                text = fmtLabel,
                                style = formatTextStyle,
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Формат экспорта",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                LiquidGlassOrbButton(
                    icon = Icons.Rounded.IosShare,
                    contentDescription = stringResource(R.string.action_export_image),
                    enabled = !uiState.isExporting && hasPhoto,
                    size = orbSize,
                    isSelected = hasPhoto && !uiState.isExporting,
                    onClick = onExportImage,
                    testTag = "export_image_button"
                )
            }
        }

        val topBarVerticalPad = if (FortnoxGlassMetrics.compactHeight) 0.dp else 4.dp
        if (canCenterSymmetrically) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FortnoxGlassMetrics.TopBarHeight)
                    .padding(horizontal = 16.dp, vertical = topBarVerticalPad)
            ) {
                leftPickerButton(Modifier.align(Alignment.CenterStart))
                centerIdentity(
                    Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = symmetricPad)
                )
                rightExportCluster(Modifier.align(Alignment.CenterEnd))
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FortnoxGlassMetrics.TopBarHeight)
                    .padding(horizontal = 16.dp, vertical = topBarVerticalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leftPickerButton(Modifier)
                centerIdentity(Modifier.weight(1f))
                rightExportCluster(Modifier)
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
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPos = firstDown.position
                        val slop = viewConfiguration.touchSlop
                        isMultiTouchOrPanActive = false
                        do {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isNotEmpty()) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val isMultiTouch = activeChanges.size >= 2
                                val movedPastSlop = activeChanges.any {
                                    hypot(it.position.x - downPos.x, it.position.y - downPos.y) > slop
                                }
                                val isZoomedIn = currentParams.zoom > 1.01f
                                if (isMultiTouch || movedPastSlop) {
                                    if (!isMultiTouchOrPanActive) {
                                        isMultiTouchOrPanActive = true
                                        onHoldOriginalChanged(false)
                                    }
                                }
                                if (isMultiTouch || (isZoomedIn && (abs(panChange.x) > 1.5f || abs(panChange.y) > 1.5f))) {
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
                if (uiState.isSpotlightPlacementActive) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            if (hasBitmap) {
                                val rect = updatedImageRect
                                if (rect.width > 1f && rect.height > 1f) {
                                    val relX = ((tapOffset.x - rect.left) / rect.width).coerceIn(0f, 1f)
                                    val relY = ((tapOffset.y - rect.top) / rect.height).coerceIn(0f, 1f)
                                    FortnoxHaptics.shutterConfirm(hostView)
                                    onSetSpotlightCenter(relX, relY)
                                }
                            }
                        }
                    )
                } else {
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
                        onPress = {
                            if (!uiState.params.isGeometryEditActive &&
                                !isSpotlightActive &&
                                hasBitmap
                            ) {
                                coroutineScope {
                                    val holdJob = launch {
                                        delay(140L)
                                        if (!isMultiTouchOrPanActive && !currentParams.isGeometryEditActive) {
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
    hostView: View,
    showBottomStatusBanner: Boolean,
    onDismissBanner: () -> Unit,
    onUndoArchive: () -> Unit,
    onResetZoom: () -> Unit,
    onCycleDiagnostic: () -> Unit,
    onToggleCompare: () -> Unit,
    onHoldCompareChanged: (Boolean) -> Unit,
    onOpenFiltersTab: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                            .animateContentSize(animationSpec = FortnoxMotion.sizeSpring())
                            .height(32.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                isElevated = true,
                                isSelected = isDiagnosticOrSplit
                            )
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
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Выключить карту",
                                tint = TextPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            val hasPhotoLoaded = uiState.bitmap != null
            if (uiState.canUndo || uiState.canRedo || hasCustomEdits || hasNamedLook ||
                isDiagnosticOrSplit || uiState.params.zoom > 1.01f || hasPhotoLoaded) {
                val isComparing = uiState.params.isSplitEnabled && uiState.params.splitPosition >= 0.99f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                .liquidGlassSurface(shape = CircleShape, isElevated = true, isSelected = true)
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
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f×", uiState.params.zoom),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = TextPrimary
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = hasPhotoLoaded && (hasCustomEdits || hasNamedLook),
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = FortnoxMotion.pillSpring()),
                        exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.85f)
                    ) {
                        val compareInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = compareInteraction, pressedScale = 0.90f)
                                .size(32.dp)
                                .liquidGlassSurface(shape = CircleShape, isElevated = true, isSelected = isComparing)
                                .testTag("compare_original_button")
                                .pointerInput(Unit) {
                                    var holdStarted = false
                                    detectTapGestures(
                                        onTap = {
                                            FortnoxHaptics.apertureDetent(hostView)
                                            onToggleCompare()
                                        },
                                        onLongPress = {
                                            holdStarted = true
                                            FortnoxHaptics.zeroDetent(hostView)
                                            onHoldCompareChanged(true)
                                        },
                                        onPress = { pressOffset ->
                                            holdStarted = false
                                            val press = PressInteraction.Press(pressOffset)
                                            compareInteraction.tryEmit(press)
                                            val released = try {
                                                tryAwaitRelease()
                                            } finally {
                                                if (holdStarted) {
                                                    holdStarted = false
                                                    onHoldCompareChanged(false)
                                                }
                                            }
                                            compareInteraction.tryEmit(
                                                if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press)
                                            )
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = "Сравнить с оригиналом",
                                tint = if (isComparing) Color.White else TextPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    val canUndo = uiState.canUndo
                    val canRedo = uiState.canRedo
                    val undoTint by animateColorAsState(
                        targetValue = if (canUndo) TextPrimary else TextSecondary.copy(alpha = 0.28f),
                        animationSpec = tween(150),
                        label = "undo_tint"
                    )
                    val redoTint by animateColorAsState(
                        targetValue = if (canRedo) TextPrimary else TextSecondary.copy(alpha = 0.28f),
                        animationSpec = tween(150),
                        label = "redo_tint"
                    )
                    val undoInteraction = remember { MutableInteractionSource() }
                    val redoInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .liquidGlassSurface(shape = CircleShape, isElevated = true),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .tactileGlassPress(interactionSource = undoInteraction, enabled = canUndo, pressedScale = 0.88f)
                                .size(width = 33.dp, height = 32.dp)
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
                                .size(width = 33.dp, height = 32.dp)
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
                    LiquidGlassResetButton(
                        label = "Сброс",
                        isActive = hasEdits,
                        compact = true,
                        testTag = "reset_parameters_button",
                        contentDescription = stringResource(R.string.cd_reset_params),
                        onClick = onResetAll
                    )
                }
            }
        }

        if (showBottomStatusBanner) {
            ViewportStatusBannerPill(
                uiState = uiState,
                onDismissBanner = onDismissBanner,
                onUndoArchive = onUndoArchive,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun CollapsedCanvasLiquidHudRow(
    visible: Boolean,
    uiState: FortnoxUiState,
    hostView: View,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleCompare: () -> Unit,
    onHoldCompareChanged: (Boolean) -> Unit,
    onResetZoom: () -> Unit,
    onCycleDiagnostic: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isComparing = uiState.params.isSplitEnabled && uiState.params.splitPosition >= 0.99f
    val hasEdits = uiState.params.diagnosticMode != 0 ||
        uiState.params.hasAnyEffectOrEdit ||
        uiState.params.hasLightAdjustments ||
        uiState.activePresetId != "bypass_raw" ||
        uiState.activeFilterId != "bypass_raw"
    val isZoomed = uiState.params.zoom > 1.01f

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(
            animationSpec = FortnoxMotion.pillSpring(),
            initialOffsetY = { it / 3 }
        ),
        exit = fadeOut(tween(140)) + slideOutVertically(
            animationSpec = tween(140),
            targetOffsetY = { it / 3 }
        ),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassOrbButton(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.cd_undo_step),
                enabled = uiState.canUndo,
                onClick = onUndo,
                testTag = "undo_button"
            )
            LiquidGlassOrbButton(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.cd_redo_step),
                enabled = uiState.canRedo,
                onClick = onRedo,
                testTag = "redo_button"
            )

            // Compare Original Orb: press-and-hold OR quick tap toggle
            val compareInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .tactileGlassPress(interactionSource = compareInteraction, pressedScale = 0.91f)
                    .size(FortnoxGlassMetrics.OrbSize)
                    .liquidGlassSurface(shape = CircleShape, isElevated = true, isSelected = isComparing)
                    .testTag("compare_original_button")
                    .pointerInput(Unit) {
                        var holdStarted = false
                        detectTapGestures(
                            onTap = {
                                FortnoxHaptics.apertureDetent(hostView)
                                onToggleCompare()
                            },
                            onLongPress = {
                                holdStarted = true
                                FortnoxHaptics.zeroDetent(hostView)
                                onHoldCompareChanged(true)
                            },
                            onPress = { pressOffset ->
                                holdStarted = false
                                val press = PressInteraction.Press(pressOffset)
                                compareInteraction.tryEmit(press)
                                val released = try {
                                    tryAwaitRelease()
                                } finally {
                                    if (holdStarted) {
                                        holdStarted = false
                                        onHoldCompareChanged(false)
                                    }
                                }
                                compareInteraction.tryEmit(
                                    if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press)
                                )
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Compare,
                    contentDescription = "Сравнить с оригиналом",
                    tint = if (isComparing) Color.White else TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isZoomed,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = FortnoxMotion.pillSpring()),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.8f)
            ) {
                LiquidGlassOrbButton(
                    icon = Icons.Rounded.ZoomOutMap,
                    contentDescription = "Сбросить масштаб",
                    isSelected = true,
                    onClick = onResetZoom,
                    testTag = "reset_zoom_chip"
                )
            }

            AnimatedVisibility(
                visible = uiState.params.diagnosticMode != 0,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = FortnoxMotion.pillSpring()),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.8f)
            ) {
                LiquidGlassOrbButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Выключить диагностическую карту",
                    isSelected = true,
                    showStatusDot = true,
                    onClick = onCycleDiagnostic,
                    testTag = "diagnostic_mode_chip"
                )
            }

            AnimatedVisibility(
                visible = hasEdits,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = FortnoxMotion.pillSpring()),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.8f)
            ) {
                LiquidGlassOrbButton(
                    icon = Icons.Rounded.RestartAlt,
                    contentDescription = stringResource(R.string.cd_reset_params),
                    onClick = onResetAll,
                    testTag = "reset_parameters_button"
                )
            }
        }
    }
}

@Composable
private fun ViewportStatusBannerPill(
    uiState: FortnoxUiState,
    onDismissBanner: () -> Unit,
    onUndoArchive: () -> Unit,
    modifier: Modifier = Modifier,
    renderPill: Boolean = true
) {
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
        visible = renderPill && showStatus,
        enter = fadeIn(tween(160)) +
            slideInVertically(animationSpec = FortnoxMotion.pillSpring()) { it / 2 } +
            scaleIn(initialScale = 0.92f, animationSpec = FortnoxMotion.pillSpring()),
        exit = fadeOut(tween(130)) +
            slideOutVertically(animationSpec = tween(140)) { it / 2 } +
            scaleOut(targetScale = 0.94f),
        modifier = modifier.padding(horizontal = 16.dp)
    ) {
        val activeText = when {
            uiState.isExporting -> stringResource(R.string.export_in_progress)
            uiState.isAnalyzingPerspective -> "Выравнивание горизонта и перспективы…"
            uiState.isLoadingImage -> "Загрузка снимка…"
            else -> uiState.statusBannerMessage ?: ""
        }
        Row(
            modifier = Modifier
                .liquidGlassSurface(shape = CircleShape, isElevated = true)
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
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Скрыть уведомление",
                    tint = TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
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
    detent: LiquidPanelDetent,
    deckContentHeight: Dp,
    isPresetsCatalogExpanded: Boolean,
    onDetentChange: (LiquidPanelDetent) -> Unit,
    onTogglePresetsCatalogExpanded: () -> Unit,
    onOpenStudioMenu: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenManageCatalog: () -> Unit,
    onImportCubeLut: () -> Unit,
    onExportCubeLut: () -> Unit,
    modifier: Modifier = Modifier,
    hugContent: Boolean = true
) {
    val sheetShape = RoundedCornerShape(FortnoxGlassMetrics.PanelCorner)
    val localContext = LocalContext.current
    var recipeToRename by remember { mutableStateOf<FilmPreset?>(null) }
    var contextMenuPreset by remember { mutableStateOf<FilmPreset?>(null) }
    var presetStepCounter by remember { mutableIntStateOf(0) }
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
    Column(
        modifier = modifier
            .liquidGlassSurface(shape = sheetShape)
            .padding(
                top = if (compactSheet) 3.dp else 5.dp,
                bottom = if (compactSheet) 4.dp else 6.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Grabber Handle + Header drag zone (drag up to expand, down to compact/collapse, tap grabber to toggle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(detent) {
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
                            if (totalDrag < -36f) {
                                FortnoxHaptics.apertureDetent(hostView)
                                onDetentChange(LiquidPanelDetent.EXPANDED)
                            } else if (totalDrag > 36f) {
                                FortnoxHaptics.apertureDetent(hostView)
                                onDetentChange(
                                    if (detent == LiquidPanelDetent.EXPANDED) {
                                        LiquidPanelDetent.COMPACT
                                    } else {
                                        LiquidPanelDetent.COLLAPSED
                                    }
                                )
                            }
                        }
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactSheet) 12.dp else 15.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        FortnoxHaptics.apertureDetent(hostView)
                        onDetentChange(
                            if (detent == LiquidPanelDetent.EXPANDED) {
                                LiquidPanelDetent.COMPACT
                            } else {
                                LiquidPanelDetent.EXPANDED
                            }
                        )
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

            // Section Header matching approved Liquid Glass reference (Title + unified utility orbs + •••)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = uiState.activeTab.title,
                        style = (if (compactSheet) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontSize = 17.5.sp, lineHeight = 21.sp)
                        }),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.activeTab == LabControlTab.FILTERS) {
                        LiquidGlassChip(
                            label = if (isPresetsCatalogExpanded) "Лента" else "Сетка",
                            isSelected = isPresetsCatalogExpanded,
                            isActive = !isPresetsCatalogExpanded,
                            showActiveDot = false,
                            icon = if (isPresetsCatalogExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.GridView,
                            horizontalPadding = 7.dp,
                            testTag = "toggle_catalog_header_button",
                            onClick = {
                                FortnoxHaptics.apertureDetent(hostView)
                                onTogglePresetsCatalogExpanded()
                            }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(
                        if (uiState.activeTab == LabControlTab.FILTERS || compactSheet) 3.dp else 6.dp
                    )
                ) {
                    when (uiState.activeTab) {
                        LabControlTab.LIGHT -> {
                            val hasLightEdits = uiState.params.hasPureLightTabAdjustments
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.action_save_preset),
                                isActive = hasLightEdits || !uiState.params.isIdentity,
                                testTag = "quick_save_preset_button",
                                onClick = {
                                    FortnoxHaptics.shutterConfirm(hostView)
                                    viewModel.quickSaveCurrentAsUserPreset(localContext)
                                }
                            )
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
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.action_save_preset),
                                isActive = hasColorEdits || !uiState.params.isIdentity,
                                testTag = "quick_save_preset_button",
                                onClick = {
                                    FortnoxHaptics.shutterConfirm(hostView)
                                    viewModel.quickSaveCurrentAsUserPreset(localContext)
                                }
                            )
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
                            val activeEffects = uiState.params.activeEffectsCount
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.action_save_preset),
                                isActive = activeEffects > 0 || !uiState.params.isIdentity,
                                testTag = "quick_save_preset_button",
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    viewModel.quickSaveCurrentAsUserPreset(localContext)
                                }
                            )
                            LiquidGlassResetButton(
                                label = "Сброс",
                                isActive = activeEffects > 0,
                                compact = true,
                                testTag = "reset_active_tab_button",
                                contentDescription = stringResource(R.string.cd_reset_tab),
                                onClick = {
                                    FortnoxHaptics.heavyReset(hostView)
                                    viewModel.resetActiveTab()
                                }
                            )
                        }
                        LabControlTab.GEOMETRY -> {
                            LiquidGlassResetButton(
                                label = "Сброс",
                                isActive = uiState.params.hasGeometryAdjustments,
                                compact = true,
                                testTag = "reset_geometry_button",
                                contentDescription = "Сбросить геометрию",
                                onClick = {
                                    FortnoxHaptics.heavyReset(hostView)
                                    viewModel.resetGeometry()
                                }
                            )
                        }
                        LabControlTab.FILTERS -> {
                            val hasActiveFilter = uiState.activePresetId != "bypass_raw" ||
                                uiState.activeFilterId != "bypass_raw" ||
                                abs(uiState.params.pushProcess) > 0.01f
                            val prevInteraction = remember { MutableInteractionSource() }
                            val nextInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .height(30.dp)
                                    .liquidGlassSurface(shape = CircleShape, isElevated = true),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .tactileGlassPress(interactionSource = prevInteraction, pressedScale = 0.88f)
                                        .size(width = 28.dp, height = 30.dp)
                                        .testTag("quick_prev_preset_button")
                                        .clickable(
                                            interactionSource = prevInteraction,
                                            indication = LocalIndication.current
                                        ) {
                                            FortnoxHaptics.apertureDetent(hostView)
                                            viewModel.stepActivePreset(-1)
                                            presetStepCounter++
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Предыдущий фильтр",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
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
                                        .tactileGlassPress(interactionSource = nextInteraction, pressedScale = 0.88f)
                                        .size(width = 28.dp, height = 30.dp)
                                        .testTag("quick_next_preset_button")
                                        .clickable(
                                            interactionSource = nextInteraction,
                                            indication = LocalIndication.current
                                        ) {
                                            FortnoxHaptics.apertureDetent(hostView)
                                            viewModel.stepActivePreset(1)
                                            presetStepCounter++
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Следующий фильтр",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (hasActiveFilter) {
                                LiquidGlassOrbButton(
                                    icon = Icons.Rounded.BookmarkAdd,
                                    contentDescription = stringResource(R.string.action_save_preset),
                                    onClick = {
                                        FortnoxHaptics.shutterConfirm(hostView)
                                        viewModel.quickSaveCurrentAsUserPreset(localContext)
                                    },
                                    size = 30.dp,
                                    enforceMinTouchTarget = false,
                                    isSelected = true,
                                    testTag = "quick_save_filter_button"
                                )
                                LiquidGlassOrbButton(
                                    icon = Icons.Rounded.RestartAlt,
                                    contentDescription = "Сбросить фильтр",
                                    onClick = {
                                        FortnoxHaptics.heavyReset(hostView)
                                        presets.firstOrNull()?.let(viewModel::applyFilterOrPreset)
                                    },
                                    size = 30.dp,
                                    enforceMinTouchTarget = false,
                                    isSelected = true,
                                    testTag = "quick_reset_filter_button"
                                )
                            }
                        }
                    }
                    LiquidGlassOrbButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_studio_menu),
                        onClick = onOpenStudioMenu,
                        size = if (uiState.activeTab == LabControlTab.FILTERS) 30.dp else FortnoxGlassMetrics.IconButtonSize,
                        enforceMinTouchTarget = false,
                        isSelected = uiState.archivedPresetIds.isNotEmpty(),
                        showStatusDot = uiState.archivedPresetIds.isNotEmpty(),
                        statusDotColor = StudioAccent,
                        testTag = "studio_menu_button"
                    )
                }
            }
        }

        val shouldExpandHeight = !hugContent || detent == LiquidPanelDetent.EXPANDED ||
            (uiState.activeTab == LabControlTab.FILTERS && isPresetsCatalogExpanded)
        DirectionalGlassSubpanelTransition(
            targetKey = uiState.activeTab,
            ordinalOf = { it.ordinal },
            modifier = (
                if (shouldExpandHeight) {
                    Modifier.fillMaxWidth().height(deckContentHeight)
                } else {
                    Modifier.fillMaxWidth().heightIn(min = 84.dp, max = deckContentHeight)
                }
                ).padding(top = if (compactSheet) 2.dp else 4.dp)
        ) { tab ->
            if (tab == LabControlTab.EFFECTS) {
                EffectsStudioSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    hostView = hostView,
                    modifier = if (shouldExpandHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
                )
            } else {
                Column(
                    modifier = if (shouldExpandHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
                ) {
                    when (tab) {
                        LabControlTab.FILTERS -> {
                            val visibleFavCount = remember(uiState.favoritePresetIds, uiState.archivedPresetIds, uiState.userRecipes) {
                                viewModel.visibleFavoritesCount(uiState)
                            }
                            val visibleRecipesCount = remember(uiState.userRecipes, uiState.archivedPresetIds) {
                                viewModel.visibleUserRecipesCount(uiState)
                            }
                            val hasActiveFilter = uiState.activePresetId != "bypass_raw" ||
                                uiState.activeFilterId != "bypass_raw" ||
                                abs(uiState.params.pushProcess) > 0.01f
                            val visiblePresetsCount = remember(
                                presets,
                                uiState.userRecipes,
                                uiState.selectedPresetCategory,
                                uiState.selectedSpectrumSubTag,
                                uiState.favoritePresetIds,
                                uiState.archivedPresetIds,
                                uiState.presetSearchQuery
                            ) {
                                viewModel.visiblePresetsFor(uiState).size
                            }
                            PresetCategoryStrip(
                                selectedCategory = uiState.selectedPresetCategory,
                                favoritesCount = visibleFavCount,
                                recipesCount = visibleRecipesCount,
                                archivedCount = uiState.archivedPresetIds.size,
                                isSearchVisible = uiState.isPresetSearchVisible,
                                searchQuery = uiState.presetSearchQuery,
                                searchResultsCount = visiblePresetsCount,
                                isCatalogExpanded = isPresetsCatalogExpanded,
                                hostView = hostView,
                                onSelectCategory = viewModel::selectPresetCategory,
                                onToggleSearch = viewModel::togglePresetSearch,
                                onSearchQueryChange = viewModel::updatePresetSearchQuery,
                                onQuickSavePreset = { viewModel.quickSaveCurrentAsUserPreset(localContext) },
                                onOpenArchive = onOpenArchive,
                                onOpenManageCatalog = onOpenManageCatalog
                            )
                        }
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
                        LabControlTab.GEOMETRY -> GeometrySubToolbar(
                            params = uiState.params,
                            hostView = hostView,
                            onRotate90 = viewModel::rotate90Clockwise,
                            onFlipHorizontal = viewModel::toggleFlipHorizontal,
                            onFlipVertical = viewModel::toggleFlipVertical,
                            onToggleCropOrientation = viewModel::toggleCropAspectOrientation,
                            onConfirmCrop = viewModel::confirmGeometryCrop,
                            onEnableCropEdit = viewModel::enableGeometryCropEdit
                        )
                        LabControlTab.EFFECTS -> Unit
                    }

                    if (tab == LabControlTab.FILTERS) {
                        FiltersControlSection(
                            uiState = uiState,
                            viewModel = viewModel,
                            presets = presets,
                            presetStepCounter = presetStepCounter,
                            isCatalogExpanded = isPresetsCatalogExpanded,
                            hostView = hostView,
                            onRenameRecipe = { recipe -> recipeToRename = recipe },
                            onLongPressPreset = { preset -> contextMenuPreset = preset },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = shouldExpandHeight)
                                .padding(top = if (FortnoxGlassMetrics.compactHeight) 2.dp else 5.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp)
                                .height(0.75.dp)
                                .background(GridHairline.copy(alpha = 0.45f))
                        )
                        val sheetScrollState = rememberScrollState()
                        LaunchedEffect(
                            tab,
                            uiState.selectedLightSubGroup,
                            uiState.selectedColorSubGroup
                        ) {
                            sheetScrollState.scrollTo(0)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(sheetScrollState)
                                .padding(top = 5.dp, bottom = 3.dp),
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
}

@Composable
private fun StudioLiquidDock(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectTab: (LabControlTab) -> Unit,
    modifier: Modifier = Modifier,
    isPanelOpen: Boolean = true,
    horizontalPadding: Dp = 16.dp
) {
    val tabs = LabControlTab.entries
    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(FortnoxGlassMetrics.DockHeight)
            .liquidGlassSurface(shape = CircleShape, isElevated = true)
            .padding(4.dp)
    ) {
        val navGap = 2.dp
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val tabStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val labelWidth = with(density) {
            tabs.maxOf { textMeasurer.measure(it.title, tabStyle).size.width }.toDp() + 10.dp
        }
        val selectedTabIndex = tabs.indexOf(uiState.activeTab).coerceAtLeast(0)
        val totalGap = navGap * (tabs.size - 1)
        val showAllTitles = labelWidth * tabs.size + totalGap <= maxWidth
        val uniformWidth = (maxWidth - totalGap) / tabs.size
        val selectedWidth = if (showAllTitles) uniformWidth else minOf(labelWidth, maxWidth * 0.36f)
        val otherWidth = if (showAllTitles) {
            uniformWidth
        } else {
            maxOf(42.dp, (maxWidth - totalGap - selectedWidth) / (tabs.size - 1))
        }
        val activeSelectedWidth = if (isPanelOpen) selectedWidth else uniformWidth
        val activeOtherWidth = if (isPanelOpen) otherWidth else uniformWidth
        val navWidth = if (isPanelOpen || showAllTitles) {
            selectedWidth + otherWidth * (tabs.size - 1) + totalGap
        } else {
            maxWidth
        }
        val navScroll = rememberScrollState()
        val selectedStart = (activeOtherWidth + navGap) * selectedTabIndex
        val viewportWidth = maxWidth

        LaunchedEffect(selectedStart, activeSelectedWidth, viewportWidth, isPanelOpen) {
            if (isPanelOpen) {
                val (start, end, visibleWidth) = with(density) {
                    Triple(selectedStart.roundToPx(), (selectedStart + activeSelectedWidth).roundToPx(), viewportWidth.roundToPx())
                }
                if (start < navScroll.value) navScroll.scrollTo(start)
                if (end > navScroll.value + visibleWidth) navScroll.scrollTo(end - visibleWidth)
            }
        }

        Box(
            modifier = Modifier
                .horizontalScroll(navScroll)
                .width(navWidth)
                .fillMaxHeight()
        ) {
            val pillOffset by animateDpAsState(
                targetValue = selectedStart,
                animationSpec = FortnoxMotion.pillSpring(),
                label = "dock_pill_offset"
            )
            val pillAlpha by animateFloatAsState(
                targetValue = if (isPanelOpen) 1f else 0f,
                animationSpec = tween(durationMillis = 160),
                label = "dock_pill_alpha"
            )
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(activeSelectedWidth)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = pillAlpha }
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(GlassSegmentedPillTop, GlassSegmentedPillBottom)
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(GlassSegmentedRimTop, GlassSegmentedRimBottom)
                        ),
                        shape = CircleShape
                    )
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
                        LabControlTab.EFFECTS -> uiState.params.activeEffectsCount > 0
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
                        animationSpec = tween(160),
                        label = "dock_tab_tint"
                    )
                    val animatedTabWidth by animateDpAsState(
                        targetValue = if (isTabActive) activeSelectedWidth else activeOtherWidth,
                        animationSpec = FortnoxMotion.pillSpring(),
                        label = "dock_tab_width"
                    )

                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(animatedTabWidth)
                            .tactileGlassPress(interactionSource = tabInteraction, pressedScale = 0.94f)
                            .fillMaxHeight()
                            .clip(CircleShape)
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
                                contentDescription = if (showAllTitles || isTabActive) null else tab.title,
                                tint = contentTint,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(20.dp)
                            )
                            if (hasTabEffect && !isTabActive) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(Color.White.copy(alpha = 0.72f), CircleShape)
                                )
                            }
                        }
                        if (showAllTitles || isTabActive) {
                            Spacer(modifier = Modifier.height(3.dp))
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
}

@Composable
private fun FilterApplyModeBar(
    applyMode: FilterApplyMode,
    hostView: View,
    onSelectMode: (FilterApplyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val compactH = FortnoxGlassMetrics.compactHeight
    val segmentHeight = if (compactH) 23.dp else 26.dp
    val modes = FilterApplyMode.entries
    val selectedModeIndex = modes.indexOf(applyMode).coerceAtLeast(0)
    val gap = 2.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(segmentHeight + 4.dp)
            .clip(CircleShape)
            .background(GlassTroughBg)
            .border(0.75.dp, GlassChipBorderIdle, CircleShape)
            .testTag("filter_apply_mode_toggle")
            .padding(2.dp),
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
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(GlassSegmentedPillTop, GlassSegmentedPillBottom)
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(GlassSegmentedRimTop, GlassSegmentedRimBottom)
                        ),
                        shape = CircleShape
                    )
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
                    animationSpec = tween(150),
                    label = "apply_mode_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .tactileGlassPress(interactionSource = modeInteraction, pressedScale = 0.97f)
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
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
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

@Composable
private fun PresetCategoryStrip(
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
    onQuickSavePreset: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenManageCatalog: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        .padding(start = FortnoxGlassMetrics.StripHorizontalPadding, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PresetCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        val tag = "category_${cat.name.lowercase()}"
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

                    // Кнопка-чип «Архив» в конце ленты категорий
                    LiquidGlassChip(
                        label = if (archivedCount > 0) "Архив · $archivedCount" else "Архив",
                        isSelected = false,
                        isActive = archivedCount > 0,
                        showActiveDot = false,
                        icon = Icons.Rounded.Inventory2,
                        horizontalPadding = 11.dp,
                        testTag = "category_archive_button",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenArchive()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Row(
                modifier = Modifier.padding(end = FortnoxGlassMetrics.StripHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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

                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Действия с пресетами",
                        isActive = menuOpen || isCatalogExpanded,
                        testTag = "preset_actions_button",
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            menuOpen = true
                        }
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = DarkroomElevated.copy(alpha = 0.96f),
                        tonalElevation = 0.dp,
                        shadowElevation = 12.dp,
                        border = BorderStroke(0.75.dp, GlassChipBorderIdle)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_save_preset),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = TextPrimary,
                                leadingIconColor = StudioAccent
                            ),
                            modifier = Modifier.testTag("save_custom_preset_button"),
                            onClick = {
                                menuOpen = false
                                FortnoxHaptics.shutterConfirm(hostView)
                                onQuickSavePreset()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Управление каталогом",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = TextPrimary,
                                leadingIconColor = TextSecondary
                            ),
                            onClick = {
                                menuOpen = false
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenManageCatalog()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (archivedCount > 0) "Архив скрытых · $archivedCount" else "Архив скрытых",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = TextPrimary,
                                leadingIconColor = TextSecondary
                            ),
                            onClick = {
                                menuOpen = false
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenArchive()
                            }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isSearchVisible,
            enter = fadeIn(tween(150)) + expandVertically(animationSpec = FortnoxMotion.sizeSpring()),
            exit = fadeOut(tween(110)) + shrinkVertically(animationSpec = FortnoxMotion.sizeSpring()),
            modifier = Modifier.padding(horizontal = FortnoxGlassMetrics.StripHorizontalPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(GlassTroughBg)
                    .border(
                        width = 0.75.dp,
                        color = if (searchQuery.isNotEmpty()) GlassRimAccent.copy(alpha = 0.42f) else GlassChipBorderIdle,
                        shape = CircleShape
                    )
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$searchResultsCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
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
                                modifier = Modifier.size(13.dp)
                            )
                        }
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
        val lightScrollState = rememberScrollState()
        EdgeFadedStripContainer(
            modifier = Modifier
                .weight(1f)
                .height(FortnoxGlassMetrics.StripHeight),
            scrollState = lightScrollState,
            alwaysFadeRight = false
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(lightScrollState)
                    .padding(start = FortnoxGlassMetrics.ContentHorizontalPadding, end = 12.dp)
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

        Spacer(modifier = Modifier.width(6.dp))

        LiquidGlassChip(
            label = "Авто",
            isSelected = false,
            isActive = true,
            showActiveDot = false,
            icon = Icons.Rounded.AutoFixHigh,
            horizontalPadding = 10.dp,
            testTag = "auto_light_button",
            modifier = Modifier.padding(end = FortnoxGlassMetrics.ContentHorizontalPadding),
            onClick = {
                FortnoxHaptics.shutterConfirm(hostView)
                onAutoBalance()
            }
        )
    }
}

@Composable
private fun ColorQuickModeStrip(
    uiState: FortnoxUiState,
    hostView: View,
    onSelectSubGroup: (ColorSubGroup) -> Unit
) {
    val colorScrollState = rememberScrollState()
    EdgeFadedStripContainer(
        modifier = Modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        scrollState = colorScrollState,
        alwaysFadeRight = false
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.ChipSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(colorScrollState)
                .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
        ) {
            ColorSubGroup.entries.forEach { group ->
                val selected = uiState.selectedColorSubGroup == group
                val isActive = uiState.params.isColorSubGroupActive(group)
                LiquidGlassChip(
                    label = group.label,
                    isSelected = selected,
                    isActive = isActive,
                    horizontalPadding = 10.dp,
                    testTag = "color_group_${group.name.lowercase(Locale.US)}",
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectSubGroup(group)
                    }
                )
            }
        }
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
    var prevGridActiveId by remember { mutableStateOf(activeItemId) }
    var prevGridStepCounter by remember { mutableIntStateOf(presetStepCounter) }
    LaunchedEffect(selectedCategory, trimmedQuery, headerSpectrumStrip != null) {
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
        columns = GridCells.Adaptive(minSize = 156.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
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
        if (headerSpectrumStrip != null) {
            item(
                key = "spectrum_subtag_header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "spectrum_header"
            ) {
                headerSpectrumStrip()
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                        .testTag("favorites_empty_state")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                        .testTag("recipes_empty_state")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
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
    val cardShape = remember { RoundedCornerShape(13.dp) }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) GlassSelectedCardTop else GlassCardIdleBg,
        animationSpec = tween(150),
        label = "preset_card_bg"
    )
    val cardRimColor by animateColorAsState(
        targetValue = if (isSelected) GlassChipBorderSelected else GlassChipBorderIdle,
        animationSpec = tween(150),
        label = "preset_card_rim"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileGlassPress(interactionSource = cardInteraction, pressedScale = 0.965f)
            .heightIn(min = 58.dp)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = if (isSelected) 1.35.dp else 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(cardRimColor, cardRimColor.copy(alpha = cardRimColor.alpha * 0.35f))
                ),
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
            .padding(start = 7.dp, end = 5.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PresetPalettePreviewTile(
            preset = preset,
            isSelected = isSelected,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(42.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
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
                    modifier = Modifier.size(13.5.dp)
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
                    tint = if (isFavorite) TextPrimary else TextMuted,
                    modifier = Modifier.size(15.5.dp)
                )
            }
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
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit,
    onClearSearch: () -> Unit,
    spectrumSubTagHeader: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val trimmedQuery = searchQuery.trim()
    val listState = rememberLazyListState()
    val hasSpectrumHeader = spectrumSubTagHeader != null
    val headerCount = if (hasSpectrumHeader) 1 else 0
    var prevStripActiveId by remember { mutableStateOf(activeItemId) }
    var prevStripStepCounter by remember { mutableIntStateOf(presetStepCounter) }

    LaunchedEffect(selectedCategory, trimmedQuery, hasSpectrumHeader) {
        val activeIdx = filteredPresets.indexOfFirst { it.id == activeItemId }
        if (activeIdx > 0 && trimmedQuery.isEmpty() && !hasSpectrumHeader) {
            listState.scrollToItem((headerCount + activeIdx - 1).coerceAtLeast(0))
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
                listState.animateScrollToItem(headerCount + itemIdx)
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
        if (spectrumSubTagHeader != null) {
            item(
                key = "spectrum_subtag_header",
                contentType = "spectrum_header"
            ) {
                spectrumSubTagHeader()
            }
        }

        if (trimmedQuery.isNotEmpty() && filteredPresets.isEmpty()) {
            item(key = "search_empty_state", contentType = "empty_state") {
                Row(
                    modifier = Modifier
                        .height(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                        .testTag("search_empty_state")
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ничего не найдено",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 1
                    )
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
        } else if (selectedCategory == PresetCategory.FAVORITES && filteredPresets.isEmpty()) {
            item(key = "favorites_empty_state", contentType = "empty_state") {
                Row(
                    modifier = Modifier
                        .height(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                        .testTag("favorites_empty_state")
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Избранных профилей пока нет",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        } else if (selectedCategory == PresetCategory.RECIPES && filteredPresets.isEmpty()) {
            item(key = "recipes_empty_state", contentType = "empty_state") {
                Row(
                    modifier = Modifier
                        .height(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassCardIdleBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                        .testTag("recipes_empty_state")
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Сохранённых пресетов пока нет",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        } else {
            lazyRowItems(
                items = filteredPresets,
                key = { it.id },
                contentType = { if (it.isUserRecipe) "recipe" else "preset" }
            ) { preset ->
                val isSelected = activeItemId == preset.id
                val isFavorite = favoritePresetIds.contains(preset.id)
                PresetCompactFilmCard(
                    preset = preset,
                    isSelected = isSelected,
                    activeIntensity = activeFilterIntensity,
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
private fun PresetCompactFilmCard(
    preset: FilmPreset,
    isSelected: Boolean,
    activeIntensity: Float,
    isFavorite: Boolean,
    testTagPrefix: String,
    hostView: View,
    onSelectItem: (FilmPreset) -> Unit,
    onLongPressItem: (FilmPreset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameRecipe: (FilmPreset) -> Unit
) {
    val compactH = FortnoxGlassMetrics.compactHeight
    val tileW = if (compactH) 88.dp else 96.dp
    val tileH = if (compactH) 34.dp else 38.dp
    val cardW = tileW + 8.dp
    val cardShape = remember { RoundedCornerShape(13.dp) }
    val thumbShape = remember { RoundedCornerShape(9.dp) }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) GlassSelectedCardTop else GlassCardIdleBg,
        animationSpec = tween(150),
        label = "compact_preset_card_bg"
    )
    val cardRim by animateColorAsState(
        targetValue = if (isSelected) GlassChipBorderSelected else GlassChipBorderIdle,
        animationSpec = tween(150),
        label = "compact_preset_card_rim"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) TextPrimary else TextSecondary,
        animationSpec = tween(150),
        label = "compact_preset_label"
    )

    Column(
        modifier = Modifier
            .width(cardW)
            .tactileGlassPress(interactionSource = cardInteraction, pressedScale = 0.95f)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = if (isSelected) 1.15.dp else 0.65.dp,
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
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PresetPalettePreviewTile(
            preset = preset,
            isSelected = isSelected,
            shape = thumbShape,
            modifier = Modifier.size(width = tileW, height = tileH)
        ) {
            if (preset.isUserRecipe) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(CarbonVoid.copy(alpha = 0.70f))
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

            if (preset.id != "bypass_raw") {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .then(
                            if (isFavorite || isSelected) {
                                Modifier.background(CarbonVoid.copy(alpha = 0.62f))
                            } else {
                                Modifier
                            }
                        )
                        .testTag("favorite_toggle_${preset.id}")
                        .clickable {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleFavorite(preset.id)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isFavorite || isSelected) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = stringResource(R.string.cd_toggle_favorite),
                            tint = if (isFavorite) Color.White else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(10.5.dp)
                        )
                    }
                }
            }

            if (isSelected && preset.id != "bypass_raw") {
                Text(
                    text = "${(activeIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(CarbonVoid.copy(alpha = 0.74f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(if (compactH) 3.dp else 4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compactH) 23.dp else 25.dp)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (compactH) 10.sp else 10.8.sp,
                    lineHeight = if (compactH) 11.5.sp else 12.5.sp,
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
        Text(
            text = preset.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compactH) 8.5.sp else 9.sp,
                lineHeight = if (compactH) 10.5.sp else 11.5.sp,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun FiltersControlSection(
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
            verticalArrangement = Arrangement.spacedBy(if (compactH) 2.dp else 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(compactScroll),
                verticalArrangement = Arrangement.spacedBy(if (compactH) 2.dp else 4.dp)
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
                    onToggleFavorite = { presetId ->
                        viewModel.toggleFavoritePreset(presetId, localContext)
                    },
                    onRenameRecipe = onRenameRecipe,
                    onClearSearch = { viewModel.updatePresetSearchQuery("") },
                    spectrumSubTagHeader = if (uiState.selectedPresetCategory == PresetCategory.EXPERIMENTAL) {
                        {
                            val tags = SpectrumSubTag.entries
                            val splitIdx = (tags.size + 1) / 2
                            Column(
                                modifier = Modifier
                                    .testTag("spectrum_subtag_strip")
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassTroughBg)
                                    .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    tags.take(splitIdx).forEach { tag ->
                                        LiquidGlassChip(
                                            label = tag.label,
                                            isSelected = uiState.selectedSpectrumSubTag == tag,
                                            horizontalPadding = 9.dp,
                                            testTag = "spectrum_subtag_${tag.name.lowercase(Locale.US)}",
                                            onClick = {
                                                FortnoxHaptics.apertureDetent(hostView)
                                                viewModel.selectSpectrumSubTag(tag)
                                            }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    tags.drop(splitIdx).forEach { tag ->
                                        LiquidGlassChip(
                                            label = tag.label,
                                            isSelected = uiState.selectedSpectrumSubTag == tag,
                                            horizontalPadding = 9.dp,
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
                    }
                )

                if (!uiState.isPresetSearchVisible) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(if (compactH) 2.dp else 4.dp)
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
                            valueWidth = if (compactH) 42.dp else 46.dp,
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
                                String.format(Locale.US, "%+.1f ступ.", uiState.params.pushProcess)
                            },
                            accentColor = StudioAccent,
                            testTag = "slider_filter_push_pull",
                            hostView = hostView,
                            valueWidth = if (compactH) 42.dp else 56.dp,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                            valueWidth = 46.dp,
                            onValueChange = viewModel::updateFilterIntensity
                        )
                        StudioParameterSlider(
                            label = stringResource(R.string.param_fx_push_process),
                            value = uiState.params.pushProcess,
                            defaultValue = 0.0f,
                            valueRange = -1.00f..2.00f,
                            formattedValue = String.format(Locale.US, "%+.1f ступ.", uiState.params.pushProcess),
                            accentColor = StudioAccent,
                            testTag = "slider_filter_push_pull",
                            hostView = hostView,
                            valueWidth = 56.dp,
                            onValueChange = viewModel::updatePushProcess
                        )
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                        icon = Icons.Rounded.MyLocation,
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
        verticalArrangement = Arrangement.spacedBy(5.dp)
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
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                .height(122.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlassTroughBg)
                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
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
                            activeDragNode = idx
                            var dragged = false
                            var lastPos = downPos
                            lastCurveHapticY = (1f - (downPos.y / canvasH.toFloat())).coerceIn(0f, 1f)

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
                                    val rawY = (1f - (lastPos.y / canvasH.toFloat())).coerceIn(0f, 1f)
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
                            }

                            activeDragNode = -1
                            lastCurveHapticY = -1f
                            if (!dragged) {
                                val now = SystemClock.uptimeMillis()
                                val isDoubleTap = (now - lastTapUpTimeMs) <= doubleTapTimeout &&
                                    hypot(lastPos.x - lastTapOffset.x, lastPos.y - lastTapOffset.y) <= slop * 3f
                                if (isDoubleTap) {
                                    lastTapUpTimeMs = 0L
                                    val defaultY = idx * 0.25f
                                    FortnoxHaptics.zeroDetent(hostView)
                                    currentUpdatePoint(currentChannel, idx, defaultY)
                                } else {
                                    lastTapUpTimeMs = now
                                    lastTapOffset = lastPos
                                    val newY = (1f - (lastPos.y / canvasH.toFloat())).coerceIn(0f, 1f)
                                    FortnoxHaptics.apertureDetent(hostView)
                                    currentUpdatePoint(currentChannel, idx, newY)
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
    onEnableCropEdit: () -> Unit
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
                    .padding(start = FortnoxGlassMetrics.ContentHorizontalPadding, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Rotate90DegreesCw,
                    contentDescription = "Поворот 90°",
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

        Spacer(modifier = Modifier.width(6.dp))

        val isEditingFrame = params.isGeometryEditActive
        val cropInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .padding(end = FortnoxGlassMetrics.ContentHorizontalPadding)
                .tactileGlassPress(interactionSource = cropInteraction, pressedScale = 0.94f)
                .height(FortnoxGlassMetrics.ChipHeight)
                .clip(CircleShape)
                .background(if (isEditingFrame) StudioAccent else GlassChipIdle)
                .border(
                    width = 0.75.dp,
                    color = if (isEditingFrame) GlassChipBorderSelected else GlassChipBorderIdle,
                    shape = CircleShape
                )
                .testTag("confirm_crop_button")
                .clickable(
                    interactionSource = cropInteraction,
                    indication = LocalIndication.current
                ) {
                    FortnoxHaptics.shutterConfirm(hostView)
                    if (isEditingFrame) {
                        onConfirmCrop()
                    } else {
                        onEnableCropEdit()
                    }
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isEditingFrame) Icons.Rounded.Check else Icons.Rounded.Crop,
                contentDescription = null,
                tint = if (isEditingFrame) CarbonVoid else StudioAccent,
                modifier = Modifier.size(13.5.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isEditingFrame) {
                    stringResource(R.string.action_confirm_crop)
                } else {
                    stringResource(R.string.action_edit_crop)
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isEditingFrame) CarbonVoid else TextPrimary,
                maxLines = 1,
                softWrap = false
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
        verticalArrangement = Arrangement.spacedBy(if (FortnoxGlassMetrics.compactHeight) 3.dp else 4.dp)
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
                    accentColor = StudioAccent,
                    testTag = "slider_frame_thickness",
                    hostView = hostView,
                    onValueChange = viewModel::updateGalleryFrameThickness
                )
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
                        accentColor = StudioAccent,
                        testTag = "slider_geom_horizontal",
                        hostView = hostView,
                        onValueChange = viewModel::updateHorizontalPerspective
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
                        icon = if (mode == UprightMode.AUTO) Icons.Rounded.AutoFixHigh else null,
                        testTag = mode.testTag,
                        enabled = !isAnalyzing,
                        onClick = {
                            FortnoxHaptics.shutterConfirm(hostView)
                            viewModel.autoAlignPerspective(mode)
                        }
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
    onValueChange: (Float) -> Unit
) {
    val compact = FortnoxGlassMetrics.compactHeight
    val density = LocalDensity.current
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
    var lastResetUptimeMs by remember(testTag, label) { mutableLongStateOf(0L) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentDefaultValue by rememberUpdatedState(safeDefault)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.01f)
    val isModified = abs(safeValue - safeDefault) / span > 0.015f
    val isBipolar = valueRange.start < 0f && valueRange.endInclusive > 0f

    val resetToDefault: () -> Unit = {
        lastResetUptimeMs = SystemClock.uptimeMillis()
        FortnoxHaptics.zeroDetent(hostView)
        lastHapticTick = currentDefaultValue
        wasAtBoundary = false
        currentOnValueChange(currentDefaultValue)
    }

    val labelColor by animateColorAsState(
        targetValue = if (isModified) TextPrimary else TextSecondary,
        animationSpec = tween(durationMillis = 150),
        label = "slider_label_color"
    )
    val valueColor by animateColorAsState(
        targetValue = if (isModified) accentColor else TextSecondary,
        animationSpec = tween(durationMillis = 150),
        label = "slider_value_color"
    )

    val sliderInteractionSource = remember { MutableInteractionSource() }
    val isSliderDragged by sliderInteractionSource.collectIsDraggedAsState()
    val isSliderPressed by sliderInteractionSource.collectIsPressedAsState()
    val isSliderEngaged = isSliderDragged || isSliderPressed
    val thumbRadius by animateDpAsState(
        targetValue = if (isSliderEngaged) 7.5.dp else 6.dp,
        animationSpec = FortnoxMotion.pillSpring(),
        label = "slider_thumb_radius"
    )

    val sliderTrack: @Composable (Modifier) -> Unit = { trackModifier ->
        Box(
            modifier = trackModifier
                .height(if (compact) 22.dp else 28.dp)
                .pointerInput(testTag, label) {
                    val slopPx = viewConfiguration.touchSlop
                    val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
                    val maxDoubleTapDistPx = 48.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downPos = down.position
                        val downTime = down.uptimeMillis
                        val dtFromPrevUp = downTime - lastTrackTapUpMs
                        val prevDx = downPos.x - lastTrackTapPos.x
                        val prevDy = downPos.y - lastTrackTapPos.y
                        val isSecondDoubleTap = lastTrackTapUpMs > 0L &&
                            dtFromPrevUp in 1L..doubleTapTimeoutMs &&
                            (prevDx * prevDx + prevDy * prevDy) <= maxDoubleTapDistPx * maxDoubleTapDistPx
                        if (isSecondDoubleTap) {
                            down.consume()
                        }
                        var maxMoveSq = 0f
                        var upPos = downPos
                        var upTime = downTime
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (isSecondDoubleTap) {
                                change.consume()
                            }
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
                            if (isSecondDoubleTap) {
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
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .padding(horizontal = 7.dp)
            ) {
                val trackW = size.width.coerceAtLeast(1f)
                val centerY = size.height * 0.5f
                val trackStroke = 2.5.dp.toPx()

                val valFraction = ((safeValue - valueRange.start) / span).coerceIn(0f, 1f)
                val defaultFraction = ((safeDefault - valueRange.start) / span).coerceIn(0f, 1f)
                val thumbX = valFraction * trackW
                val defaultX = defaultFraction * trackW

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(0f, centerY - trackStroke * 0.5f),
                    size = Size(trackW, trackStroke),
                    cornerRadius = CornerRadius(trackStroke * 0.5f, trackStroke * 0.5f)
                )

                val fillStartX = if (isBipolar) defaultX else 0f
                val fillLeft = minOf(fillStartX, thumbX)
                val fillWidth = abs(thumbX - fillStartX)
                if (fillWidth > 0.5f) {
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.85f),
                        topLeft = Offset(fillLeft, centerY - trackStroke * 0.5f),
                        size = Size(fillWidth, trackStroke),
                        cornerRadius = CornerRadius(trackStroke * 0.5f, trackStroke * 0.5f)
                    )
                }

                if (isBipolar && abs(thumbX - defaultX) > thumbRadius.toPx() + 2.dp.toPx()) {
                    val tickW = 1.5.dp.toPx()
                    val tickH = 8.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.36f),
                        topLeft = Offset(defaultX - tickW * 0.5f, centerY - tickH * 0.5f),
                        size = Size(tickW, tickH),
                        cornerRadius = CornerRadius(tickW * 0.5f, tickW * 0.5f)
                    )
                }
                val center = Offset(thumbX, centerY)
                drawCircle(Color.Black.copy(alpha = 0.45f), thumbRadius.toPx() + 2.dp.toPx(), Offset(thumbX, centerY + 1.dp.toPx()))
                if (isSliderEngaged) drawCircle(accentColor.copy(alpha = 0.18f), 11.dp.toPx(), center)
                drawCircle(TextPrimary, thumbRadius.toPx(), center)
            }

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
                        .height(if (compact) 22.dp else 28.dp)
                        .semantics { contentDescription = label; stateDescription = formattedValue }
                        .testTag(testTag)
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifierCompatWidth()
            .pointerInput(testTag, label) {
                detectTapGestures(
                    onDoubleTap = {
                        if (SystemClock.uptimeMillis() - lastResetUptimeMs > 400L) {
                            resetToDefault()
                        }
                    }
                )
            }
    ) {
        val useSingleRow = maxWidth >= 252.dp && density.fontScale <= 1.3f
        if (useSingleRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) 28.dp else 31.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(min = 76.dp, max = 112.dp)
                )
                sliderTrack(Modifier.weight(1f))
                Text(
                    text = formattedValue,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    color = valueColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = (valueWidth * 0.65f).coerceAtLeast(36.dp))
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 12.sp else 13.sp,
                            lineHeight = if (compact) 15.sp else 17.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formattedValue,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            lineHeight = if (compact) 15.sp else 17.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = valueColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.widthIn(min = (valueWidth * 0.35f).coerceAtLeast(24.dp))
                    )
                }
                sliderTrack(Modifier.fillMaxWidth())
            }
        }
    }
}

private fun modifierCompatWidth(): Modifier = Modifier.fillMaxWidth()

@Composable
private fun UnsavedChangesLiquidGlassDialog(
    hostView: View,
    openingPhoto: Boolean,
    onCancel: () -> Unit,
    onConfirmExit: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        val cardShape = RoundedCornerShape(FortnoxGlassMetrics.PanelCorner)

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .liquidGlassSurface(cardShape, isElevated = true)
                    .verticalScroll(rememberScrollState())
                    .testTag("unsaved_changes_dialog")
                    .padding(horizontal = 24.dp, vertical = 20.dp),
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
                            .clip(CircleShape)
                            .background(GlassChipIdle)
                            .border(0.75.dp, GlassChipBorderIdle, CircleShape)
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
                            .clip(CircleShape)
                            .background(HalationRed.copy(alpha = 0.22f))
                            .border(0.75.dp, HalationRed.copy(alpha = 0.45f), CircleShape)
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
        val cardShape = RoundedCornerShape(FortnoxGlassMetrics.PanelCorner)

        LiquidGlassDialogEntrance(fromBottom = false) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .liquidGlassSurface(cardShape, isElevated = true)
                    .testTag("rename_recipe_dialog")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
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
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassTroughBg)
                        .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(14.dp))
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

                val updateInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileGlassPress(interactionSource = updateInteraction, pressedScale = 0.97f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(GlassChipIdle)
                        .border(0.75.dp, GlassChipBorderIdle, CircleShape)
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
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Обновить пресет",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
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
                            .clip(CircleShape)
                            .background(GlassChipIdle)
                            .border(0.75.dp, GlassChipBorderIdle, CircleShape)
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
                            .clip(CircleShape)
                            .background(StudioAccent.copy(alpha = 0.22f))
                            .border(0.75.dp, GlassRimAccent, CircleShape)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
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

private val FiltersTriRingIcon: ImageVector by lazy {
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


