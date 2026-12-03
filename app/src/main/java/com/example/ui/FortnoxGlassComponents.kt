package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.GlassRimBottom
import com.example.ui.theme.GlassRimTop
import com.example.ui.theme.GlassSheetTop
import com.example.ui.theme.GlassTroughBg
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Единая 16 dp-сетка, ритм и компоненты эстетики Liquid Glass:
 * мягкая тональная глубина, деликатная верхняя бликовая грань и плавные тактильные переходы.
 */
internal object FortnoxGlassMetrics {
    val compactHeight: Boolean
        @Composable get() = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
    val IconButtonSize: Dp @Composable get() = if (compactHeight) 34.dp else 38.dp
    val ChipHeight: Dp
        @Composable get() = maxOf(IconButtonSize, with(LocalDensity.current) { 17.sp.toDp() } + 12.dp)
    val StripHeight: Dp @Composable get() = ChipHeight + if (compactHeight) 8.dp else 10.dp
    val StripHorizontalPadding: Dp = 16.dp
    val ContentHorizontalPadding: Dp = 16.dp
    val ChipSpacing: Dp = 8.dp
    val SectionSpacing: Dp = 12.dp
}

/**
 * Единые физические пресеты движения Liquid Glass:
 * упругие и быстрые пружины для скользящих пилюль, тактильного нажатия и направленной смены панелей.
 */
internal object FortnoxMotion {
    fun <T> pillSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 580f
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
 * Высокопроизводительное тактильное пружинное сжатие на базе `Modifier.Node`:
 * 0 idle-корутин, 0 `composed {}` и 0 рекомпозиций при нажатии/отпускании —
 * `Animatable` создаётся лениво при первом касании и применяется напрямую в GPU-слое.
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

/**
 * Плавное пружинное появление диалогов и листов Liquid Glass через единственный `Animatable`
 * в `graphicsLayer`: 0 рекомпозиций при открытии и мгновенная доступность для ввода и тестов.
 */
@Composable
internal fun LiquidGlassDialogEntrance(
    fromBottom: Boolean = false,
    content: @Composable () -> Unit
) {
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

/**
 * Обёртка для горизонтально прокручиваемой ленты чипов перед закреплёнными правыми действиями:
 * использует `derivedStateOf` и draw-phase `graphicsLayer` (0 рекомпозиций при скролле),
 * и не затемняет последний чип, когда лента помещается на экране или докручена до конца.
 */
@Composable
internal fun EdgeFadedStripContainer(
    modifier: Modifier = Modifier,
    fadeColor: Color = GlassSheetTop,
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
    val leftFadeAlpha = animateFloatAsState(
        targetValue = if (showLeftFade) 1f else 0f,
        animationSpec = tween(durationMillis = 135),
        label = "strip_left_fade"
    )
    val rightFadeAlpha = animateFloatAsState(
        targetValue = if (showRightFade) 1f else 0f,
        animationSpec = tween(durationMillis = 135),
        label = "strip_right_fade"
    )
    val leftBrush = remember(fadeColor) {
        Brush.horizontalGradient(colors = listOf(fadeColor, Color.Transparent))
    }
    val rightBrush = remember(fadeColor) {
        Brush.horizontalGradient(colors = listOf(Color.Transparent, fadeColor))
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        content()
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(18.dp)
                .fillMaxHeight()
                .graphicsLayer { alpha = leftFadeAlpha.value }
                .background(leftBrush)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(20.dp)
                .fillMaxHeight()
                .graphicsLayer { alpha = rightFadeAlpha.value }
                .background(rightBrush)
        )
    }
}

/**
 * Единая полноширинная горизонтальная лента чипов с динамическим двусторонним затуханием краёв,
 * чтобы ни один чип в подотделах не обрезался резкой ступенькой у края экрана.
 */
@Composable
internal fun HorizontalGlassStrip(
    modifier: Modifier = Modifier,
    stripTestTag: String? = null,
    scrollResetKey: Any? = null,
    fadeColor: Color = GlassSheetTop,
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

/**
 * Чистый тональный чип Liquid Glass (34.dp) с тактильной пружиной нажатия,
 * плавной интерполяцией граней/текста и точкой-индикатором активности без скачка ширины.
 */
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
    horizontalPadding: Dp = 13.dp,
    testTag: String? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val targetBg = when {
        !enabled -> GlassChipIdle.copy(alpha = 0.45f)
        isSelected -> accentColor.copy(alpha = 0.24f)
        isActive -> accentColor.copy(alpha = 0.13f)
        else -> GlassChipIdle
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 150),
        label = "chip_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isSelected -> accentColor.copy(alpha = 0.46f)
            isActive -> accentColor.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.06f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "chip_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> TextSecondary.copy(alpha = 0.38f)
            isSelected || isActive -> accentColor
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
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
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

/**
 * Компактная контекстная кнопка сброса текущего раздела (единая высота 34.dp).
 * При `compact = true` отображается аккуратной круглой кнопкой-иконкой, не сжимающей ленту чипов.
 */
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
        targetValue = if (isActive) StudioAccent.copy(alpha = 0.18f) else GlassChipIdle.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 150),
        label = "reset_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isActive) GlassRimAccent else Color.White.copy(alpha = 0.04f),
        animationSpec = tween(durationMillis = 150),
        label = "reset_rim"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isActive) StudioAccent else TextSecondary.copy(alpha = 0.42f),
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
                imageVector = Icons.Default.RestartAlt,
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
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(14.5.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.8.sp,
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

/**
 * Компактная круглая кнопка действия Liquid Glass (34.dp × 34.dp) — поворот, отражение, поиск, сохранение.
 */
@Composable
internal fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
    accentColor: Color = StudioAccent,
    testTag: String? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (isActive && enabled) accentColor.copy(alpha = 0.22f) else GlassChipIdle,
        animationSpec = tween(durationMillis = 150),
        label = "icon_btn_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isActive && enabled) accentColor.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.06f),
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

/**
 * Чистый чип с цветовой точкой Liquid Glass (палитры голографии, ореола, свечения, гелей, печати, HSL, кривых).
 */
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
    val activeAccent = if (useSwatchAccent) swatchColor else StudioAccent
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> activeAccent.copy(alpha = 0.24f)
            isActive -> activeAccent.copy(alpha = 0.13f)
            else -> GlassChipIdle
        },
        animationSpec = tween(durationMillis = 150),
        label = "swatch_chip_bg"
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            isSelected -> activeAccent.copy(alpha = 0.46f)
            isActive -> activeAccent.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.06f)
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
            .padding(horizontal = 12.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.5.dp)
                .graphicsLayer {
                    val s = swatchScale.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .then(
                    if (swatchBrush != null) {
                        Modifier.background(swatchBrush, CircleShape)
                    } else {
                        Modifier.background(swatchColor, CircleShape)
                    }
                )
                .border(
                    width = 0.5.dp,
                    color = Color.White.copy(alpha = if (isSelected) 0.45f else 0.18f),
                    shape = CircleShape
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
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
 * Единый компактный сегментированный переключатель Liquid Glass со скользящей стеклянной пилюлей
 * в `graphicsLayer` (0 рекомпозиций на кадр и мгновенный snap при первом появлении без скачка).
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
    val tabCount = tabs.size.coerceAtLeast(1)
    val safeSelected = selectedIndex.coerceIn(0, tabCount - 1)
    val outerPad = 3.dp
    val gap = 3.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(CircleShape)
            .background(GlassTroughBg)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(GlassRimBottom, GlassRimTop.copy(alpha = 0.08f))),
                shape = CircleShape
            )
            .padding(outerPad)
    ) {
        val availableWidth = (maxWidth - gap * (tabCount - 1)).coerceAtLeast(0.dp)
        val slotWidth = availableWidth / tabCount
        val isDenseRow = tabCount >= 4 || slotWidth < 88.dp
        val slotHorizontalPad = if (isDenseRow) 4.dp else 8.dp
        val dotGap = if (isDenseRow) 3.dp else 5.dp
        val textSizeSp = if (isDenseRow && slotWidth < 84.dp) 11.0.sp else 11.8.sp
        val slotStepPx = with(density) { (slotWidth + gap).toPx() }
        val targetOffsetPx = slotStepPx * safeSelected
        val offsetAnim = remember { Animatable(targetOffsetPx) }
        var initializedStepPx by remember { mutableFloatStateOf(-1f) }

        LaunchedEffect(safeSelected, slotStepPx) {
            if (slotStepPx <= 0.5f) return@LaunchedEffect
            if (initializedStepPx < 0f || abs(initializedStepPx - slotStepPx) > 0.5f) {
                offsetAnim.snapTo(targetOffsetPx)
                initializedStepPx = slotStepPx
            } else if (abs(offsetAnim.targetValue - targetOffsetPx) > 0.5f) {
                offsetAnim.animateTo(targetOffsetPx, FortnoxMotion.pillSpring())
            }
        }

        // Скользящая стеклянная пилюля активного сегмента (draw-phase translationX)
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offsetAnim.value }
                .width(slotWidth)
                .height(30.dp)
                .clip(CircleShape)
                .background(StudioAccentSoft)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(GlassRimAccent, StudioAccent.copy(alpha = 0.14f))
                    ),
                    shape = CircleShape
                )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, title ->
                val selected = safeSelected == idx
                val hasActivity = activeDots.getOrNull(idx) == true
                val itemTag = itemTestTags.getOrNull(idx) ?: "${tagPrefix}_subtab_$idx"
                val interactionSource = remember { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (selected || hasActivity) TextPrimary else TextSecondary,
                    animationSpec = tween(durationMillis = 140),
                    label = "seg_text_color"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .tactileGlassPress(pressedScale = 0.97f)
                        .height(30.dp)
                        .clip(CircleShape)
                        .testTag(itemTag)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(idx)
                        }
                        .padding(horizontal = slotHorizontalPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    AnimatedVisibility(
                        visible = hasActivity,
                        enter = fadeIn(tween(130)) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = FortnoxMotion.sizeSpring()),
                        exit = fadeOut(tween(95)) + shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = FortnoxMotion.sizeSpring())
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(StudioAccent, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(dotGap))
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = textSizeSp,
                            lineHeight = 14.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Оптически выровненный значок кода плёнки/пресета (stockCode) в эстетике Liquid Glass.
 * Поддерживает коды от 2 до 6 символов без переноса, обрезки или вертикального смещения.
 */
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
            Color(0xFFFFFAF2)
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
                fontWeight = FontWeight.ExtraBold,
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

/**
 * Быстрый однодеревный GPU-переход между подпанелями без двойной композиции AnimatedContent.
 * Исключает лаги при переключении вкладок эффектов, оптики, печати, света и цвета.
 */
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

