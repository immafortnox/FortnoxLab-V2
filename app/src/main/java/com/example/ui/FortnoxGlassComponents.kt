package com.example.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.EffectToolItem
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.GlassChipActive
import com.example.ui.theme.GlassChipBorderActive
import com.example.ui.theme.GlassChipBorderIdle
import com.example.ui.theme.GlassChipBorderSelected
import com.example.ui.theme.GlassChipDisabled
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassChipSelected
import com.example.ui.theme.GlassChipSubtle
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.GlassOrbBottom
import com.example.ui.theme.GlassOrbTop
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.GlassRimBottom
import com.example.ui.theme.GlassRimSelectedBottom
import com.example.ui.theme.GlassRimTop
import com.example.ui.theme.GlassSegmentedPillBottom
import com.example.ui.theme.GlassSegmentedPillTop
import com.example.ui.theme.GlassSegmentedRimBottom
import com.example.ui.theme.GlassSegmentedRimTop
import com.example.ui.theme.GlassSelectedFillBottom
import com.example.ui.theme.GlassSelectedFillTop
import com.example.ui.theme.GlassSheetTop
import com.example.ui.theme.GlassSpecularSheen
import com.example.ui.theme.GlassTroughBg
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Multi-layered Apple Liquid Glass surface with dark translucent base,
 * specular top reflection highlight, crisp directional rim border, and soft ambient shadow.
 */
internal fun Modifier.liquidGlassSurface(
    shape: Shape,
    isElevated: Boolean = false,
    isSelected: Boolean = false,
    borderWidth: Dp = 0.85.dp
): Modifier = composed {
    val fillTop = when {
        isSelected -> GlassSelectedFillTop
        isElevated -> GlassOrbTop
        else -> GlassFillTop
    }
    val fillBottom = when {
        isSelected -> GlassSelectedFillBottom
        isElevated -> GlassOrbBottom
        else -> GlassFillBottom
    }
    val borderBrush = remember(isSelected) {
        Brush.verticalGradient(
            listOf(
                if (isSelected) GlassRimAccent else GlassRimTop,
                if (isSelected) GlassRimSelectedBottom else GlassRimBottom
            )
        )
    }

    this
        .shadow(
            elevation = if (isElevated) 14.dp else 18.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.55f),
            spotColor = Color.Black.copy(alpha = 0.72f)
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
        .drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassSpecularSheen,
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.36f
                )
            )
        }
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

internal fun Modifier.studioPane(
    shape: Shape,
    isElevated: Boolean = false,
    isSelected: Boolean = false
): Modifier = liquidGlassSurface(shape = shape, isElevated = isElevated, isSelected = isSelected)

internal enum class LiquidPanelDetent {
    COLLAPSED,
    COMPACT,
    EXPANDED
}

internal enum class EffectCluster(
    val title: String,
    val tools: List<EffectToolItem>
) {
    LIGHT_AND_GLASS(
        title = "Свет и стекло",
        tools = listOf(
            EffectToolItem.GLASS,
            EffectToolItem.PORCELAIN_GLOSS,
            EffectToolItem.BLOOM,
            EffectToolItem.HALATION,
            EffectToolItem.STARBURST
        )
    ),
    FILM_AND_OPTICS(
        title = "Плёнка и оптика",
        tools = listOf(
            EffectToolItem.VINTAGE_OPTICS,
            EffectToolItem.LIGHT_LEAK,
            EffectToolItem.GRAIN,
            EffectToolItem.VIGNETTE
        )
    ),
    RETRO_LAB(
        title = "Ретро-лаб",
        tools = listOf(
            EffectToolItem.VHS_TAPE,
            EffectToolItem.LAB_PRINT
        )
    );

    companion object {
        fun clusterFor(tool: EffectToolItem): EffectCluster =
            entries.firstOrNull { tool in it.tools } ?: LIGHT_AND_GLASS
    }
}

/**
 * Единая сетка 4 / 8 / 12 / 16 / 24 / 28 dp и геометрия FORTNOXLAB LIQUID.
 */
internal object FortnoxGlassMetrics {
    val compactHeight: Boolean
        @Composable get() = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
    val IconButtonSize: Dp @Composable get() = if (compactHeight) 30.dp else 32.dp
    val ChipHeight: Dp
        @Composable get() = maxOf(if (compactHeight) 28.dp else 30.dp, with(LocalDensity.current) { 14.sp.toDp() } + 8.dp)
    val StripHeight: Dp @Composable get() = ChipHeight + 4.dp
    val StripHorizontalPadding: Dp = 14.dp
    val ContentHorizontalPadding: Dp = 14.dp
    val ChipSpacing: Dp = 6.dp
    val SectionSpacing: Dp = 8.dp
    val PanelCorner: Dp = 26.dp
    val DockHeight: Dp @Composable get() = if (compactHeight) 48.dp else 56.dp
    val TopBarHeight: Dp @Composable get() = if (compactHeight) 46.dp else 52.dp
    val OrbSize: Dp @Composable get() = if (compactHeight) 38.dp else 42.dp
    val ToolCardCorner: Dp = 14.dp
    val PresetCardCorner: Dp = 11.dp
}

internal object FortnoxMotion {
    fun <T> pillSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 520f
    )

    fun pressSpring() = spring<Float>(
        dampingRatio = 0.76f,
        stiffness = 760f
    )

    fun sizeSpring() = spring<IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 480f
    )

    fun directionalSlide(
        forward: Boolean,
        slideDivisor: Int = 14
    ): ContentTransform {
        val dir = if (forward) 1 else -1
        return ContentTransform(
            targetContentEnter = fadeIn(
                animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing)
            ) + slideInHorizontally(
                animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
                initialOffsetX = { width -> dir * (width / slideDivisor).coerceIn(10, 38) }
            ),
            initialContentExit = fadeOut(
                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
            ) + slideOutHorizontally(
                animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing),
                targetOffsetX = { width -> -dir * (width / (slideDivisor + 4)).coerceIn(8, 26) }
            ),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun subtleSwap(): ContentTransform {
        return ContentTransform(
            targetContentEnter = fadeIn(
                animationSpec = tween(durationMillis = 145, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            ),
            initialContentExit = fadeOut(
                animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing)
            ),
            sizeTransform = SizeTransform(clip = false)
        )
    }
}

/**
 * Тактильное пружинное сжатие Liquid Glass на базе Modifier.Node.
 */
internal fun Modifier.tactileGlassPress(
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.955f
): Modifier = this then TactileGlassPressElement(
    enabled = enabled,
    pressedScale = pressedScale
)

private data class TactileGlassPressElement(
    val enabled: Boolean,
    val pressedScale: Float
) : ModifierNodeElement<TactileGlassPressNode>() {
    override fun create(): TactileGlassPressNode = TactileGlassPressNode(enabled, pressedScale)

    override fun update(node: TactileGlassPressNode) {
        node.updateParams(enabled, pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tactileGlassPress"
        properties["enabled"] = enabled
        properties["pressedScale"] = pressedScale
    }
}

private class TactileGlassPressNode(
    private var enabled: Boolean,
    private var pressedScale: Float
) : Modifier.Node(), PointerInputModifierNode, LayoutModifierNode {

    private var scaleAnim: Animatable<Float, AnimationVector1D>? = null
    private var animJob: Job? = null
    private var isDown: Boolean = false

    fun updateParams(enabled: Boolean, pressedScale: Float) {
        this.enabled = enabled
        this.pressedScale = pressedScale
        if (!enabled && isDown) {
            releaseScale()
        }
    }

    private fun pressScale() {
        if (!enabled || isDown || !isAttached) return
        isDown = true
        val created = scaleAnim == null
        val anim = scaleAnim ?: Animatable(1f).also { scaleAnim = it }
        if (created) {
            invalidatePlacement()
        }
        animJob?.cancel()
        animJob = coroutineScope.launch {
            anim.animateTo(pressedScale, FortnoxMotion.pressSpring())
        }
    }

    private fun releaseScale() {
        if (!isDown) return
        isDown = false
        val anim = scaleAnim ?: return
        if (!isAttached) return
        animJob?.cancel()
        animJob = coroutineScope.launch {
            anim.animateTo(1f, FortnoxMotion.pressSpring())
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (!enabled) {
            if (isDown) releaseScale()
            return
        }
        when (pass) {
            PointerEventPass.Initial -> {
                if (pointerEvent.type == PointerEventType.Press) {
                    pressScale()
                }
            }
            PointerEventPass.Final -> {
                if (!isDown) return
                val released = pointerEvent.type == PointerEventType.Release ||
                    pointerEvent.type == PointerEventType.Exit ||
                    pointerEvent.changes.none { it.pressed }
                val stolenByScroll = pointerEvent.type == PointerEventType.Move &&
                    pointerEvent.changes.any { it.isConsumed }
                if (released || stolenByScroll) {
                    releaseScale()
                }
            }
            else -> Unit
        }
    }

    override fun onCancelPointerInput() {
        releaseScale()
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
        isDown = false
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val anim = scaleAnim
            if (anim == null) {
                placeable.placeRelative(0, 0)
            } else {
                placeable.placeRelativeWithLayer(0, 0) {
                    val s = anim.value
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

@Composable
internal fun LiquidGlassOrbButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = FortnoxGlassMetrics.OrbSize,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    showStatusDot: Boolean = false,
    statusDotColor: Color = StatusActiveGreen,
    enforceMinTouchTarget: Boolean = true,
    testTag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> TextSecondary.copy(alpha = 0.35f)
            isSelected -> Color.White
            else -> TextPrimary
        },
        animationSpec = tween(150),
        label = "orb_tint"
    )

    Box(
        modifier = modifier
            .then(if (enforceMinTouchTarget) Modifier.minimumInteractiveComponentSize() else Modifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .tactileGlassPress(interactionSource = interaction, enabled = enabled, pressedScale = 0.91f)
            .size(size)
            .liquidGlassSurface(shape = CircleShape, isElevated = true, isSelected = isSelected)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (size >= 40.dp) 20.dp else 17.dp)
        )
        if (showStatusDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
                    .border(1.dp, CarbonVoid, CircleShape)
            )
        }
    }
}

@Composable
internal fun LiquidGlassDialogEntrance(
    fromBottom: Boolean = false,
    content: @Composable () -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val radius = with(LocalDensity.current) { 16.dp.roundToPx() }
        DisposableEffect(window, radius) {
            val flag = WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            val previous = window?.attributes
            val previousRadius = previous?.blurBehindRadius ?: 0
            val hadBlur = previous != null && (previous.flags and flag) != 0
            if (window != null) {
                window.attributes = window.attributes.apply {
                    flags = flags or flag
                    blurBehindRadius = radius
                }
            }
            onDispose {
                if (window != null) {
                    window.attributes = window.attributes.apply {
                        if (!hadBlur) flags = flags and flag.inv()
                        blurBehindRadius = previousRadius
                    }
                }
            }
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = FortnoxMotion.pillSpring())
    }
    val density = LocalDensity.current
    val startOffsetPx = remember(fromBottom, density) {
        with(density) { (if (fromBottom) 30.dp else 10.dp).toPx() }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.05f)
            alpha = (p * 1.15f).coerceIn(0.01f, 1f)
            val s = if (fromBottom) 1f else 0.94f + 0.06f * p
            scaleX = s
            scaleY = s
            translationY = startOffsetPx * (1f - p)
        }
    ) {
        content()
    }
}

@Composable
internal fun EdgeFadedStripContainer(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") fadeColor: Color = GlassSheetTop.copy(alpha = 0.85f),
    scrollState: ScrollState? = null,
    alwaysFadeRight: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val showLeftFade by remember(scrollState) {
        derivedStateOf { scrollState != null && scrollState.value > 2 }
    }
    val showRightFade by remember(scrollState, alwaysFadeRight) {
        derivedStateOf {
            if (scrollState != null) {
                scrollState.maxValue > 2 && scrollState.value < scrollState.maxValue - 2
            } else {
                alwaysFadeRight
            }
        }
    }
    val leftFadeAlpha by animateFloatAsState(
        targetValue = if (showLeftFade) 1f else 0f,
        animationSpec = tween(durationMillis = 135),
        label = "strip_left_fade"
    )
    val rightFadeAlpha by animateFloatAsState(
        targetValue = if (showRightFade) 1f else 0f,
        animationSpec = tween(durationMillis = 135),
        label = "strip_right_fade"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                if (leftFadeAlpha > 0.01f || rightFadeAlpha > 0.01f) {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }
            .drawWithContent {
                drawContent()
                val lAlpha = leftFadeAlpha
                val rAlpha = rightFadeAlpha
                if ((lAlpha > 0.01f || rAlpha > 0.01f) && size.width > 4f) {
                    val fadeWidthPx = 18.dp.toPx().coerceAtMost(size.width * 0.25f)
                    val leftFrac = (fadeWidthPx / size.width).coerceIn(0.01f, 0.45f)
                    val rightFrac = (1f - fadeWidthPx / size.width).coerceIn(0.55f, 0.99f)
                    val leftEdge = (1f - lAlpha).coerceIn(0f, 1f)
                    val rightEdge = (1f - rAlpha).coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = leftEdge),
                            leftFrac to Color.Black,
                            rightFrac to Color.Black,
                            1f to Color.Black.copy(alpha = rightEdge)
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
            },
        contentAlignment = Alignment.CenterStart,
        content = content
    )
}

@Composable
internal fun HorizontalGlassStrip(
    modifier: Modifier = Modifier,
    stripTestTag: String? = null,
    scrollResetKey: Any? = null,
    fadeColor: Color = GlassSheetTop.copy(alpha = 0.85f),
    horizontalPadding: Dp = FortnoxGlassMetrics.ContentHorizontalPadding,
    spacing: Dp = FortnoxGlassMetrics.ChipSpacing,
    content: @Composable RowScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    if (scrollResetKey != null) {
        LaunchedEffect(scrollResetKey) {
            if (scrollState.value != 0) {
                scrollState.animateScrollTo(0)
            }
        }
    }
    EdgeFadedStripContainer(
        modifier = modifier
            .fillMaxWidth()
            .height(FortnoxGlassMetrics.StripHeight),
        fadeColor = fadeColor,
        scrollState = scrollState,
        alwaysFadeRight = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = horizontalPadding)
                .then(if (stripTestTag != null) Modifier.testTag(stripTestTag) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
internal fun LiquidGlassChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    showActiveDot: Boolean = true,
    icon: ImageVector? = null,
    iconRotation: Float = 0f,
    accentColor: Color = StudioAccent,
    horizontalPadding: Dp = 12.dp,
    testTag: String? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val targetBg = when {
        !enabled -> GlassChipDisabled
        isSelected -> GlassChipSelected
        isActive -> GlassChipActive
        else -> GlassChipSubtle
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 150),
        label = "chip_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isSelected -> GlassChipBorderSelected
            isActive -> GlassChipBorderActive
            else -> GlassChipBorderIdle
        },
        animationSpec = tween(durationMillis = 150),
        label = "chip_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> TextSecondary.copy(alpha = 0.38f)
            isSelected || isActive -> TextPrimary
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 140),
        label = "chip_icon_tint"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextSecondary.copy(alpha = 0.42f)
            isSelected || isActive -> TextPrimary
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 140),
        label = "chip_text"
    )
    val dotVisible = isActive && !isSelected && showActiveDot

    Row(
        modifier = modifier
            .tactileGlassPress(enabled = enabled)
            .height(FortnoxGlassMetrics.ChipHeight)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(rimColor, rimColor.copy(alpha = rimColor.alpha * 0.35f))),
                shape = CircleShape
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(14.5.dp)
                    .graphicsLayer { rotationZ = iconRotation }
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            AnimatedVisibility(
                visible = dotVisible,
                enter = fadeIn(tween(130)) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = FortnoxMotion.sizeSpring()),
                exit = fadeOut(tween(95)) + shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = FortnoxMotion.sizeSpring())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(accentColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (icon != null) {
            AnimatedVisibility(
                visible = dotVisible,
                enter = fadeIn(tween(130)) + expandHorizontally(expandFrom = Alignment.End, animationSpec = FortnoxMotion.sizeSpring()),
                exit = fadeOut(tween(95)) + shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = FortnoxMotion.sizeSpring())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(accentColor, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiquidGlassResetButton(
    label: String,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = label,
    compact: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (isActive) GlassChipActive else GlassChipSubtle,
        animationSpec = tween(durationMillis = 150),
        label = "reset_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isActive) GlassChipBorderActive else GlassChipBorderIdle,
        animationSpec = tween(durationMillis = 150),
        label = "reset_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isActive) TextPrimary else TextSecondary.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 140),
        label = "reset_icon"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isActive) TextPrimary else TextSecondary.copy(alpha = 0.46f),
        animationSpec = tween(durationMillis = 140),
        label = "reset_text"
    )

    if (compact) {
        Box(
            modifier = modifier
                .tactileGlassPress(enabled = isActive, pressedScale = 0.92f)
                .size(FortnoxGlassMetrics.IconButtonSize)
                .clip(CircleShape)
                .background(bgColor)
                .border(0.75.dp, rimColor, CircleShape)
                .testTag(testTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = isActive,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        Row(
            modifier = modifier
                .tactileGlassPress(enabled = isActive)
                .height(FortnoxGlassMetrics.ChipHeight)
                .clip(CircleShape)
                .background(bgColor)
                .border(0.75.dp, rimColor, CircleShape)
                .testTag(testTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = isActive,
                    onClick = onClick
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(14.5.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
    accentColor: Color = TextPrimary,
    testTag: String? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (isActive && enabled) GlassChipActive else GlassChipSubtle,
        animationSpec = tween(durationMillis = 150),
        label = "icon_btn_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isActive && enabled) GlassChipBorderActive else GlassChipBorderIdle,
        animationSpec = tween(durationMillis = 150),
        label = "icon_btn_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> TextSecondary.copy(alpha = 0.38f)
            isActive -> accentColor
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 140),
        label = "icon_btn_tint"
    )
    val animatedRotation = animateFloatAsState(
        targetValue = iconRotation,
        animationSpec = FortnoxMotion.pillSpring(),
        label = "icon_btn_rot"
    )

    Box(
        modifier = modifier
            .tactileGlassPress(enabled = enabled, pressedScale = 0.92f)
            .size(FortnoxGlassMetrics.IconButtonSize)
            .clip(CircleShape)
            .background(bgColor)
            .border(0.75.dp, rimColor, CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = animatedRotation.value }
        )
    }
}

@Composable
internal fun LiquidGlassSwatchChip(
    label: String,
    swatchColor: Color,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    swatchBrush: Brush? = null,
    useSwatchAccent: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeAccent = if (useSwatchAccent) swatchColor else Color.White
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> activeAccent.copy(alpha = 0.24f)
            isActive -> activeAccent.copy(alpha = 0.14f)
            else -> GlassChipSubtle
        },
        animationSpec = tween(durationMillis = 150),
        label = "swatch_chip_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            isSelected -> activeAccent.copy(alpha = 0.48f)
            isActive -> activeAccent.copy(alpha = 0.22f)
            else -> GlassChipBorderIdle
        },
        animationSpec = tween(durationMillis = 150),
        label = "swatch_chip_rim"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected || isActive) TextPrimary else TextSecondary,
        animationSpec = tween(durationMillis = 140),
        label = "swatch_chip_text"
    )
    val swatchScale = animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec = FortnoxMotion.pillSpring(),
        label = "swatch_dot_scale"
    )

    Row(
        modifier = modifier
            .tactileGlassPress()
            .height(FortnoxGlassMetrics.ChipHeight)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(rimColor, rimColor.copy(alpha = rimColor.alpha * 0.35f))),
                shape = CircleShape
            )
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        val swatchShape = remember { RoundedCornerShape(3.5.dp) }
        Box(
            modifier = Modifier
                .size(11.dp)
                .graphicsLayer {
                    val s = swatchScale.value
                    scaleX = s
                    scaleY = s
                }
                .clip(swatchShape)
                .then(
                    if (swatchBrush != null) {
                        Modifier.background(swatchBrush, swatchShape)
                    } else {
                        Modifier.background(swatchColor, swatchShape)
                    }
                )
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = if (isSelected) 0.65f else 0.28f),
                    shape = swatchShape
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Floating translucent segmented capsule with sliding glass pill indicator
 * and adaptive multi-row fallback on large font scales.
 */
@Composable
internal fun LiquidGlassSegmentedRow(
    tabs: List<String>,
    selectedIndex: Int,
    tagPrefix: String,
    hostView: View,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeDots: List<Boolean> = emptyList(),
    itemTestTags: List<String> = emptyList()
) {
    if (tabs.isEmpty()) return
    val labelStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val gap = 4.dp
    val minWidth = with(density) {
        tabs.maxOf { measurer.measure(it, labelStyle).size.width }.toDp()
    } + 24.dp

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = ((maxWidth - 8.dp + gap) / (minWidth + gap)).toInt().coerceIn(1, tabs.size)
        if (columns == tabs.size) {
            // Single row -> smooth sliding frosted glass capsule
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (FortnoxGlassMetrics.compactHeight) 30.dp else 33.dp)
                    .clip(CircleShape)
                    .background(GlassTroughBg)
                    .border(0.75.dp, GlassChipBorderIdle, CircleShape)
                    .padding(3.dp)
            ) {
                val segWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segWidth * selectedIndex.coerceIn(0, tabs.lastIndex),
                    animationSpec = FortnoxMotion.pillSpring(),
                    label = "seg_pill_offset"
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segWidth)
                        .fillMaxHeight()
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
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = selectedIndex == idx
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .testTag(itemTestTags.getOrNull(idx) ?: "${tagPrefix}_subtab_$idx")
                                .selectable(selected = selected, role = Role.Tab) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(idx)
                                }
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeDots.getOrNull(idx) == true) {
                                Box(Modifier.size(5.dp).background(TextPrimary, CircleShape))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = label,
                                style = labelStyle.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                textAlign = TextAlign.Center,
                                color = if (selected) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassTroughBg)
                    .border(0.75.dp, GlassChipBorderIdle, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                for (first in tabs.indices step columns) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (idx in first until minOf(tabs.size, first + columns)) {
                            val selected = selectedIndex == idx
                            val fill by animateColorAsState(
                                if (selected) GlassChipSelected else Color.Transparent,
                                label = "segment_fill"
                            )
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(fill)
                                    .testTag(itemTestTags.getOrNull(idx) ?: "${tagPrefix}_subtab_$idx")
                                    .selectable(selected = selected, role = Role.Tab) {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSelect(idx)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeDots.getOrNull(idx) == true) {
                                    Box(Modifier.size(5.dp).background(TextPrimary, CircleShape))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    tabs[idx],
                                    style = labelStyle.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = if (selected) TextPrimary else TextSecondary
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
internal fun StockCodeBadge(
    code: String,
    swatchColor: Color,
    isSelected: Boolean = false,
    width: Dp = 36.dp,
    height: Dp = 32.dp,
    cornerRadius: Dp = 10.dp,
    fontScale: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val cleanCode = remember(code) { code.trim().uppercase() }
    val len = cleanCode.length
    val baseFontSize = when {
        len <= 3 -> 9.4f
        len == 4 -> 8.3f
        len == 5 -> 7.3f
        else -> 6.6f
    } * fontScale
    val letterSpacingSp = when {
        len <= 3 -> 0.25f
        len == 4 -> 0.0f
        else -> -0.22f
    }.sp

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgBrush = remember(swatchColor, isSelected) {
        if (isSelected) {
            Brush.verticalGradient(
                listOf(
                    swatchColor.copy(alpha = 0.44f),
                    swatchColor.copy(alpha = 0.26f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    swatchColor.copy(alpha = 0.24f),
                    swatchColor.copy(alpha = 0.13f)
                )
            )
        }
    }
    val rimColor = remember(swatchColor, isSelected) {
        if (isSelected) {
            swatchColor.copy(alpha = 0.72f)
        } else {
            swatchColor.copy(alpha = 0.34f)
        }
    }
    val textColor = remember(swatchColor, isSelected) {
        if (isSelected) {
            Color.White
        } else {
            Color(
                red = (swatchColor.red * 0.45f + 0.55f).coerceIn(0f, 1f),
                green = (swatchColor.green * 0.45f + 0.55f).coerceIn(0f, 1f),
                blue = (swatchColor.blue * 0.45f + 0.55f).coerceIn(0f, 1f),
                alpha = 0.96f
            )
        }
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(bgBrush, shape)
            .border(width = 0.75.dp, color = rimColor, shape = shape)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cleanCode,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = baseFontSize.sp,
                lineHeight = baseFontSize.sp,
                letterSpacing = letterSpacingSp,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
internal fun <T> DirectionalGlassSubpanelTransition(
    targetKey: T,
    ordinalOf: (T) -> Int,
    modifier: Modifier = Modifier,
    slidePx: Float = 18f,
    content: @Composable (T) -> Unit
) {
    val progress = remember { Animatable(1f) }
    var lastOrdinal by remember { mutableIntStateOf(ordinalOf(targetKey)) }
    var directionSign by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(targetKey) {
        val nextOrd = ordinalOf(targetKey)
        if (nextOrd != lastOrdinal) {
            directionSign = if (nextOrd >= lastOrdinal) 1f else -1f
            lastOrdinal = nextOrd
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = 0.76f + 0.24f * p
            translationX = (1f - p) * slidePx * directionSign
        }
    ) {
        androidx.compose.runtime.key(targetKey) {
            content(targetKey)
        }
    }
}
