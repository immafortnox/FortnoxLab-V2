package com.example.ui

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.ToggleOff
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.DarkroomPanel
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.GlassChipDisabled
import com.example.ui.theme.HairlineDisabled
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.HudScrim
import com.example.ui.theme.HudScrimBorder
import com.example.ui.theme.HudScrimDisabledBorder
import com.example.ui.theme.HudScrimSelected
import com.example.ui.theme.HudScrimSelectedBorder
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.ControlSelectedInk
import com.example.ui.theme.StudioActionFill
import com.example.ui.theme.StudioTrough
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Matte neutral-graphite darkroom surface without decorative glares or synthetic bevel highlights.
 */
internal fun Modifier.liquidGlassSurface(
    shape: Shape,
    isElevated: Boolean = false,
    isSelected: Boolean = false,
    borderWidth: Dp = FortnoxGlassMetrics.OutlineWidth
): Modifier {
    val fillColor = when {
        isSelected -> ControlSelectedCard
        isElevated -> DarkroomElevated
        else -> DarkroomPanel
    }
    val borderColor = when {
        isSelected -> HairlineStrong
        isElevated -> HairlineMedium
        else -> HairlineSubtle
    }
    return this
        .shadow(
            elevation = if (isElevated) 3.dp else 5.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.24f),
            spotColor = Color.Black.copy(alpha = 0.32f)
        )
        .clip(shape)
        .background(fillColor)
        .border(width = borderWidth, color = borderColor, shape = shape)
}

/**
 * Subtle translucent scrim surface reserved strictly for floating viewport HUD controls over the photo.
 */
internal fun Modifier.studioHudSurface(
    shape: Shape = CircleShape,
    isSelected: Boolean = false,
    borderWidth: Dp = FortnoxGlassMetrics.OutlineWidth,
    enabled: Boolean = true
): Modifier = this
    .shadow(
        elevation = 2.dp,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = 0.24f),
        spotColor = Color.Black.copy(alpha = 0.32f)
    )
    .clip(shape)
    .background(if (isSelected && enabled) HudScrimSelected else HudScrim)
    .border(
        width = borderWidth,
        color = when {
            !enabled -> HudScrimDisabledBorder
            isSelected -> HudScrimSelectedBorder
            else -> HudScrimBorder
        },
        shape = shape
    )

internal fun Modifier.studioPane(
    shape: Shape,
    isElevated: Boolean = false,
    isSelected: Boolean = false
): Modifier = liquidGlassSurface(shape = shape, isElevated = isElevated, isSelected = isSelected)

/**
 * Unified 4 / 8 / 12 / 16 / 20 dp rhythm and metrics for the Graphite Pro Darkroom design system.
 */
internal object FortnoxGlassMetrics {
    fun screenInset(width: Dp) = if (width < 360.dp) 8.dp else ContentHorizontalPadding
    val CatalogRowHeight = 48.dp
    val CatalogRowInset = 12.dp
    val compactHeight: Boolean
        @Composable get() = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
    val IconButtonSize: Dp @Composable get() = if (compactHeight) 36.dp else 40.dp
    val ChipHeight: Dp
        @Composable get() = maxOf(if (compactHeight) 32.dp else 36.dp, with(LocalDensity.current) { 16.sp.toDp() } + 10.dp)
    val StripHeight: Dp @Composable get() = ChipHeight + 4.dp
    val OutlineWidth: Dp = 0.85.dp
    val SliderGap: Dp @Composable get() = if (compactHeight) 4.dp else 6.dp
    val SliderHeight: Dp @Composable get() = if (compactHeight) 32.dp else 36.dp
    val FieldHeight: Dp
        @Composable get() = maxOf(if (compactHeight) 38.dp else 42.dp, with(LocalDensity.current) { 18.sp.toDp() } + 16.dp)
    val ControlGap: Dp = 6.dp
    val GroupGap: Dp = 12.dp
    val HudIconSize: Dp = 16.dp
    val ContentHorizontalPadding: Dp = 14.dp
    val StripHorizontalPadding: Dp = ContentHorizontalPadding
    val ChipSpacing: Dp = 6.dp
    val SectionSpacing: Dp = 8.dp
    val PanelCorner: Dp = 26.dp
    val DockCorner: Dp = 24.dp
    val DockHeight: Dp @Composable get() = maxOf(if (compactHeight) 50.dp else 56.dp, with(LocalDensity.current) { 13.sp.toDp() } + 33.dp)
    val TopBarHeight: Dp @Composable get() = if (compactHeight) 44.dp else 48.dp
    val OrbSize: Dp @Composable get() = if (compactHeight) 38.dp else 40.dp
    val ToolCardCorner: Dp = 16.dp
    val PresetCardCorner: Dp = 16.dp
}

internal object FortnoxMotion {
    fun <T> panelSpring() = spring<T>(dampingRatio = 1f, stiffness = 470f)
    fun <T> photoSpring() = spring<T>(dampingRatio = .94f, stiffness = 335f)

    fun <T> pillSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 540f
    )

    fun pressSpring() = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 780f
    )

    fun sizeSpring() = spring<IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 500f
    )

    fun directionalSlide(
        forward: Boolean,
        slideDivisor: Int = 16
    ): ContentTransform {
        val dir = if (forward) 1 else -1
        return ContentTransform(
            targetContentEnter = fadeIn(
                animationSpec = tween(durationMillis = 145, easing = FastOutSlowInEasing)
            ) + slideInHorizontally(
                animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing),
                initialOffsetX = { width -> dir * (width / slideDivisor).coerceIn(8, 32) }
            ),
            initialContentExit = fadeOut(
                animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
            ) + slideOutHorizontally(
                animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing),
                targetOffsetX = { width -> -dir * (width / (slideDivisor + 4)).coerceIn(6, 22) }
            ),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun subtleSwap(): ContentTransform {
        return ContentTransform(
            targetContentEnter = fadeIn(
                animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(durationMillis = 145, easing = FastOutSlowInEasing)
            ),
            initialContentExit = fadeOut(
                animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
            ),
            sizeTransform = SizeTransform(clip = false)
        )
    }
}

/**
 * Tactile press micro-interaction using Modifier.Node for crisp responsive feedback.
 */
internal fun Modifier.tactileGlassPress(
    @Suppress("UNUSED_PARAMETER") interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.965f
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
        scaleAnim = null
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
    val fillColor by animateColorAsState(
        targetValue = if (isSelected && enabled) HudScrimSelected else HudScrim,
        animationSpec = tween(140),
        label = "orb_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            !enabled -> HudScrimDisabledBorder
            isSelected -> HudScrimSelectedBorder
            else -> HudScrimBorder
        },
        animationSpec = tween(140),
        label = "orb_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = if (enabled) TextPrimary else TextDisabled,
        animationSpec = tween(140),
        label = "orb_tint"
    )

    Box(
        modifier = modifier
            .then(if (enforceMinTouchTarget) Modifier.minimumInteractiveComponentSize() else Modifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .tactileGlassPress(interactionSource = interaction, enabled = enabled, pressedScale = 0.92f)
            .size(size)
            .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.24f), spotColor = Color.Black.copy(alpha = 0.32f))
            .clip(CircleShape)
            .background(fillColor)
            .border(FortnoxGlassMetrics.OutlineWidth, rimColor, CircleShape)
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
            modifier = Modifier.size(if (size >= 38.dp) 19.dp else FortnoxGlassMetrics.HudIconSize)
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
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    DisposableEffect(window) {
        val previous = window?.attributes
        val previousDim = previous?.dimAmount
        val dimFlag = WindowManager.LayoutParams.FLAG_DIM_BEHIND
        val hadDim = previous != null && (previous.flags and dimFlag) != 0
        window?.addFlags(dimFlag)
        window?.setDimAmount(0.28f)
        onDispose {
            if (previousDim != null) window?.setDimAmount(previousDim)
            if (!hadDim) window?.clearFlags(dimFlag)
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = FortnoxMotion.pillSpring())
    }
    val density = LocalDensity.current
    val startOffsetPx = remember(fromBottom, density) {
        with(density) { (if (fromBottom) 24.dp else 8.dp).toPx() }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.05f)
            alpha = (p * 1.15f).coerceIn(0.01f, 1f)
            val s = if (fromBottom) 1f else 0.96f + 0.04f * p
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
    @Suppress("UNUSED_PARAMETER") fadeColor: Color = DarkroomPanel,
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
        animationSpec = tween(durationMillis = 120),
        label = "strip_left_fade"
    )
    val rightFadeAlpha by animateFloatAsState(
        targetValue = if (showRightFade) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "strip_right_fade"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                if (leftFadeAlpha > 0.01f || rightFadeAlpha > 0.01f) {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
            }
            .drawWithCache {
                val lAlpha = leftFadeAlpha
                val rAlpha = rightFadeAlpha
                val mask = if ((lAlpha > 0.01f || rAlpha > 0.01f) && size.width > 4f) {
                    val fadeWidthPx = 14.dp.toPx().coerceAtMost(size.width * 0.22f)
                    val leftFrac = (fadeWidthPx / size.width).coerceIn(0.01f, 0.45f)
                    val rightFrac = (1f - fadeWidthPx / size.width).coerceIn(0.55f, 0.99f)
                    val leftEdge = (1f - lAlpha).coerceIn(0f, 1f)
                    val rightEdge = (1f - rAlpha).coerceIn(0f, 1f)
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = leftEdge),
                        leftFrac to Color.Black,
                        rightFrac to Color.Black,
                        1f to Color.Black.copy(alpha = rightEdge)
                    )
                } else null
                onDrawWithContent {
                    drawContent()
                    if (mask != null) drawRect(brush = mask, blendMode = BlendMode.DstIn)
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
    fadeColor: Color = DarkroomPanel,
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
internal fun controlLabelStyle() = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")

@Composable
internal fun LiquidGlassChip(
    label: String,
    // Commands omit selection so TalkBack only announces it for choices.
    isSelected: Boolean? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    icon: ImageVector? = null,
    iconRotation: Float = 0f,
    horizontalPadding: Dp = 12.dp,
    testTag: String? = null,
    enabled: Boolean = true,
    segment: Boolean = false,
    leadingContent: (@Composable (Color) -> Unit)? = null,
    primaryAction: Boolean = false,
    checked: Boolean? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val chosen = isSelected == true
    val targetBg = when {
        segment && (!chosen || !enabled) -> ControlSelectedCard.copy(alpha = 0f)
        !enabled -> GlassChipDisabled
        primaryAction -> StudioActionFill
        chosen -> ControlSelectedCard
        checked == true || isActive -> ControlActive
        else -> ControlSubtle
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 140),
        label = "chip_bg"
    )
    val rim = if (primaryAction || segment) Modifier else {
        val rimColor by animateColorAsState(
            targetValue = when {
                !enabled -> HairlineDisabled
                chosen -> HairlineStrong
                isActive -> HairlineMedium
                else -> HairlineSubtle
            },
            animationSpec = tween(durationMillis = 140),
            label = "chip_rim"
        )
        Modifier.border(FortnoxGlassMetrics.OutlineWidth, rimColor, FortnoxShapes.Pill)
    }
    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextDisabled
            primaryAction -> ControlSelectedInk
            chosen || checked == true || isActive -> TextPrimary
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 130),
        label = "chip_text"
    )
    val chipShape = FortnoxShapes.Pill

    Row(
        modifier = modifier
            .tactileGlassPress(enabled = enabled)
            .height(FortnoxGlassMetrics.ChipHeight)
            .clip(chipShape)
            .background(bgColor)
            .then(rim)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(when {
                checked != null -> Modifier.toggleable(
                    value = checked, enabled = enabled, role = Role.Switch,
                    interactionSource = interactionSource, indication = LocalIndication.current,
                    onValueChange = { onClick() }
                )
                isSelected != null -> Modifier.selectable(
                    selected = isSelected, enabled = enabled, role = if (segment) Role.Tab else Role.RadioButton,
                    interactionSource = interactionSource, indication = LocalIndication.current,
                    onClick = onClick
                )
                else -> Modifier.clickable(
                    interactionSource = interactionSource, indication = LocalIndication.current,
                    enabled = enabled, role = Role.Button, onClick = onClick
                )
            })
            .padding(horizontal = if (segment) 4.dp else horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingContent != null) {
            leadingContent(textColor)
            Spacer(Modifier.width(FortnoxGlassMetrics.ChipSpacing))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier
                    .size(FortnoxGlassMetrics.HudIconSize)
                    .graphicsLayer { rotationZ = iconRotation }
            )
            Spacer(modifier = Modifier.width(FortnoxGlassMetrics.ChipSpacing))
        }
        Text(
            text = label,
            style = controlLabelStyle(),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (checked != null) {
            Spacer(Modifier.width(FortnoxGlassMetrics.ChipSpacing))
            Icon(
                imageVector = if (checked) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (checked && enabled) TextPrimary else textColor
            )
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
    compact: Boolean = false,
    overPhoto: Boolean = false,
    quiet: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = when {
            overPhoto -> HudScrim
            quiet || compact -> Color.Transparent
            isActive -> ControlActive
            else -> GlassChipDisabled
        },
        animationSpec = tween(durationMillis = 140),
        label = "reset_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = if (overPhoto) {
            if (isActive) HudScrimBorder else HudScrimDisabledBorder
        } else if (quiet || compact) {
            Color.Transparent
        } else {
            if (isActive) HairlineMedium else HairlineDisabled
        },
        animationSpec = tween(durationMillis = 140),
        label = "reset_rim"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isActive) TextPrimary else TextDisabled,
        animationSpec = tween(durationMillis = 130),
        label = "reset_content"
    )
    val compactShape = if (overPhoto) CircleShape else FortnoxShapes.IconButton
    val pillShape = FortnoxShapes.Pill

    if (compact) {
        Box(
            modifier = modifier
                .tactileGlassPress(enabled = isActive, pressedScale = 0.92f)
                .size(FortnoxGlassMetrics.IconButtonSize)
                .clip(compactShape)
                .background(bgColor)
                .border(FortnoxGlassMetrics.OutlineWidth, rimColor, compactShape)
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
                tint = contentTint,
                modifier = Modifier.size(FortnoxGlassMetrics.HudIconSize)
            )
        }
    } else {
        Row(
            modifier = modifier
                .tactileGlassPress(enabled = isActive)
                .height(FortnoxGlassMetrics.ChipHeight)
                .clip(pillShape)
                .background(bgColor)
                .border(FortnoxGlassMetrics.OutlineWidth, rimColor, pillShape)
                .testTag(testTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = isActive,
                    onClick = onClick
                )
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = contentDescription,
                tint = contentTint,
                modifier = Modifier.size(FortnoxGlassMetrics.HudIconSize)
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
                color = contentTint,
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
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> TextDisabled
            isActive -> accentColor
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 130),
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
            .clip(FortnoxShapes.IconButton)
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
                .size(FortnoxGlassMetrics.HudIconSize)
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
    segment: Boolean = false
) {
    val swatchScale = animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = FortnoxMotion.pillSpring(),
        label = "swatch_dot_scale"
    )
    LiquidGlassChip(
        label = label,
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier,
        isActive = isActive,
        testTag = testTag,
        segment = segment,
        horizontalPadding = 10.dp,
        leadingContent = {
            val swatchShape = FortnoxShapes.Pill
            Box(
                modifier = Modifier
                    .size(12.dp)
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
                        width = 0.65.dp,
                        color = if (isSelected) StudioAccent.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.35f),
                        shape = swatchShape
                    )
            )
        }
    )
}

@Composable
internal fun GlassSegments(
    labels: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    stripTestTag: String? = null,
    horizontalPadding: Dp = FortnoxGlassMetrics.ContentHorizontalPadding,
    leadingWidth: Dp = 0.dp,
    compactPaging: Boolean = false,
    item: @Composable (Int, Modifier) -> Unit
) {
    if (labels.isEmpty()) return
    val style = controlLabelStyle()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val button = FortnoxGlassMetrics.IconButtonSize
    val shape = FortnoxShapes.Pill
    BoxWithConstraints(
        modifier.fillMaxWidth().height(FortnoxGlassMetrics.StripHeight)
            .padding(horizontal = horizontalPadding)
            .clip(shape).background(StudioTrough)
            .padding(2.dp)
            .then(if (stripTestTag != null) Modifier.testTag(stripTestTag) else Modifier)
    ) {
        val minimums = remember(labels, measurer, style, density, leadingWidth) {
            labels.map { label ->
                val textWidth = measurer.measure(label, style, softWrap = false).size.width
                with(density) { (textWidth + (leadingWidth + 16.dp).roundToPx()).coerceAtLeast(44.dp.roundToPx()) }
            }
        }
        val width = constraints.maxWidth
        val arrowWidth = with(density) { button.roundToPx() }
        // Even a page with one item cannot fit. Let the text keep its measured width.
        if (minimums.max() > width) {
            val scroll = key(labels) { rememberScrollState() }
            LaunchedEffect(selectedIndex, minimums, width) {
                if (selectedIndex in labels.indices) {
                    val start = minimums.take(selectedIndex).sum()
                    val minOffset = (start + minimums[selectedIndex] - width).coerceIn(0, start)
                    scroll.scrollTo(scroll.value.coerceIn(minOffset, start))
                }
            }
            Row(Modifier.horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
                labels.indices.forEach { index ->
                    item(index, Modifier.width(with(density) { minimums[index].toDp() }))
                }
            }
            return@BoxWithConstraints
        }
        val overflow = minimums.sum() > width
        val arrows = when {
            !overflow -> 0
            !compactPaging && width >= minimums.max() + 2 * arrowWidth -> 2
            width >= minimums.max() + arrowWidth -> 1
            else -> 0
        }
        val available = width - arrows * arrowWidth
        // Partition by label width only. Selection never changes the page boundaries.
        val pages = remember(minimums, available) {
            val ranges = mutableListOf<IntRange>()
            var start = 0
            var used = 0
            for ((index, size) in minimums.withIndex()) {
                if (index > start && used + size > available) {
                    ranges.add(start until index)
                    start = index
                    used = 0
                }
                used += size
            }
            ranges.add(start..minimums.lastIndex)
            // Avoid an isolated last tab when the preceding page can share one.
            if (ranges.size > 1 && ranges.last().count() == 1) {
                val previous = ranges[ranges.lastIndex - 1]
                val last = minimums.lastIndex
                if (previous.count() > 2 && minimums[last - 1] + minimums[last] <= available) {
                    ranges[ranges.lastIndex - 1] = previous.first until previous.last
                    ranges[ranges.lastIndex] = previous.last..last
                }
            }
            ranges
        }
        if (pages.size == 1) {
            val equal = minimums.max() <= available / labels.size
            val extra = (available - minimums.sum()).coerceAtLeast(0).toFloat() / labels.size
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                labels.indices.forEach { index ->
                    item(index, Modifier.weight(if (equal) 1f else minimums[index] + extra))
                }
            }
        } else key(labels, pages) {
            val selectedPage = pages.indexOfFirst { selectedIndex in it }
            val pager = rememberPagerState(initialPage = selectedPage.coerceAtLeast(0)) { pages.size }
            val scope = rememberCoroutineScope()
            LaunchedEffect(selectedPage) {
                if (selectedPage >= 0 && pager.currentPage != selectedPage) pager.scrollToPage(selectedPage)
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (arrows == 2) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Предыдущие варианты",
                        isActive = false,
                        enabled = pager.canScrollBackward,
                        onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }
                    )
                }
                HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxHeight()) { page ->
                    val range = pages[page]
                    val extra = (available - range.sumOf { minimums[it] }).coerceAtLeast(0)
                    val count = range.count()
                    val equal = range.all { minimums[it] <= available / count }
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        for (index in range) {
                            val weight = if (equal) 1f else minimums[index] + extra.toFloat() / count
                            item(index, Modifier.weight(weight))
                        }
                    }
                }
                if (arrows > 0) {
                    val atEnd = arrows == 1 && pager.settledPage == pages.lastIndex
                    LiquidGlassIconButton(
                        icon = if (atEnd) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                            else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = if (atEnd) "В начало" else "Следующие варианты",
                        isActive = false,
                        enabled = arrows == 1 || pager.canScrollForward,
                        onClick = {
                            scope.launch {
                                val next = pager.currentPage + 1
                                if (next < pages.size) pager.animateScrollToPage(next)
                                else if (arrows == 1) pager.animateScrollToPage(0)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiquidGlassSegmentedRow(
    tabs: List<String>,
    selectedIndex: Int,
    tagPrefix: String,
    hostView: View,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemTestTags: List<String> = emptyList()
) {
    GlassSegments(tabs, selectedIndex, modifier, horizontalPadding = 0.dp) { index, slot ->
        LiquidGlassChip(
            label = tabs[index],
            modifier = slot,
            isSelected = index == selectedIndex,
            segment = true,
            testTag = itemTestTags.getOrNull(index) ?: "${tagPrefix}_subtab_$index",
            onClick = {
                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onSelect(index)
            }
        )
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
    val bgColor = remember(swatchColor, isSelected) {
        swatchColor.copy(alpha = if (isSelected) 0.28f else 0.14f)
    }
    val rimColor = remember(swatchColor, isSelected) {
        swatchColor.copy(alpha = if (isSelected) 0.72f else 0.30f)
    }
    val textColor = remember(swatchColor, isSelected) {
        if (isSelected) {
            Color.White
        } else {
            Color(
                red = (swatchColor.red * 0.45f + 0.55f).coerceIn(0f, 1f),
                green = (swatchColor.green * 0.45f + 0.55f).coerceIn(0f, 1f),
                blue = (swatchColor.blue * 0.45f + 0.55f).coerceIn(0f, 1f),
            )
        }
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(bgColor, shape)
            .border(width = FortnoxGlassMetrics.OutlineWidth, color = rimColor, shape = shape)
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
    slidePx: Float = 14f,
    content: @Composable (T) -> Unit
) {
    // Start each page at its initial offset on its first layout, before it is drawn.
    var lastOrdinal by remember { mutableIntStateOf(ordinalOf(targetKey)) }
    val ordinal = ordinalOf(targetKey)
    val distance = remember(targetKey) {
        Animatable((ordinal.compareTo(lastOrdinal)) * slidePx)
    }
    LaunchedEffect(targetKey) {
        lastOrdinal = ordinal
        distance.animateTo(0f, tween(125, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationX = distance.value
        }
    ) {
        androidx.compose.runtime.key(targetKey) {
            content(targetKey)
        }
    }
}

// Keep system insets outside the panel. Surface absorbs taps in the gaps between controls.
@Composable
internal fun StudioDialog(
    onDismissRequest: () -> Unit,
    outsideDismiss: Boolean = true,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest, properties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
        dismissOnClickOutside = outsideDismiss
    )) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (outsideDismiss) {
                Box(Modifier.matchParentSize()
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onDismissRequest)
                    .clearAndSetSemantics {})
            }
            androidx.compose.material3.Surface(
                modifier = Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 440.dp),
                color = Color.Transparent,
                content = content
            )
        }
    }
}
