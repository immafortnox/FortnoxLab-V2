package com.example.gl

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interactive drag targets for the viewport crop overlay.
 */
enum class CropDragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT_EDGE,
    RIGHT_EDGE,
    TOP_EDGE,
    BOTTOM_EDGE,
    MOVE_INTERIOR
}

/**
 * Aspect ratio presets for the darkroom crop & geometry module.
 */
enum class CropAspectPreset(val label: String, val ratioWidthToHeight: Float?) {
    FREE("Свободно", null),
    ORIGINAL("Оригинал", -1f),
    SQUARE("1:1", 1.0f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    CLASSIC_3_2("3:2", 3f / 2f),
    CLASSIC_2_3("2:3", 2f / 3f),
    CINEMA_16_9("16:9", 16f / 9f),
    STORIES_9_16("9:16", 9f / 16f);

    fun displayLabel(isInverted: Boolean): String {
        if (!isInverted) return label
        return when (this) {
            PORTRAIT_4_5 -> "5:4"
            CLASSIC_3_2 -> "2:3"
            CLASSIC_2_3 -> "3:2"
            CINEMA_16_9 -> "9:16"
            STORIES_9_16 -> "16:9"
            else -> label
        }
    }
}

/**
 * Gallery matte and procedural analog film border styles (strictly markings-free).
 * Always expands outward around the photo — never crops or stretches a single pixel.
 */
enum class GalleryFrameColor(
    val label: String,
    val swatchHex: Long,
    val glR: Float,
    val glG: Float,
    val glB: Float,
    val argbInt: Int,
    val styleCode: Int = 0
) {
    NONE("Нет", 0xFF8E8E93, 0f, 0f, 0f, 0x00000000, styleCode = 0),
    WHITE("Белая", 0xFFFFFFFF, 1.0f, 1.0f, 1.0f, 0xFFFFFFFF.toInt(), styleCode = 0),
    BLACK("Чёрная", 0xFF08080A, 0.0314f, 0.0314f, 0.0392f, 0xFF08080A.toInt(), styleCode = 0),
    WARM_PAPER("Барит", 0xFFF4EFE6, 0.957f, 0.937f, 0.902f, 0xFFF4EFE6.toInt(), styleCode = 1),
    FILM_35MM("35 мм", 0xFF151318, 0.047f, 0.043f, 0.052f, 0xFF0D0B0F.toInt(), styleCode = 2),
    MEDIUM_120("Негатив 120", 0xFF100F13, 0.036f, 0.035f, 0.042f, 0xFF09090B.toInt(), styleCode = 3),
    POLAROID_INSTANT("Инстант", 0xFFF7F4EC, 0.969f, 0.957f, 0.925f, 0xFFF7F4EC.toInt(), styleCode = 4),
    DARKROOM_SLOPPY("Отпечаток", 0xFFEDEAE3, 0.945f, 0.937f, 0.918f, 0xFFF1EFEA.toInt(), styleCode = 5);

    val hasGateOverlay: Boolean
        get() = styleCode != 0
}

/**
 * Outer canvas aspect ratio for the gallery matte frame.
 * The inner photograph ALWAYS preserves its exact 1:1 pixel aspect ratio without distortion.
 */
enum class GalleryFrameRatio(
    val label: String,
    val ratioWidthToHeight: Float?
) {
    MATCH_PHOTO("По кадру", null),
    SQUARE_1_1("1:1", 1.0f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    STORIES_9_16("9:16", 9f / 16f)
}

/**
 * Immutable configuration for the outer gallery matte frame.
 */
@Immutable
data class GalleryFrameParams(
    val colorMode: GalleryFrameColor = GalleryFrameColor.NONE,
    val canvasRatio: GalleryFrameRatio = GalleryFrameRatio.MATCH_PHOTO,
    val thickness: Float = 0.07f,       // [0.02 .. 0.22] relative to shorter photo side
    val galleryBottom: Boolean = false  // Classic exhibition/Polaroid weighted lower matte
) {
    val isActive: Boolean
        get() = colorMode != GalleryFrameColor.NONE
}

/**
 * Exact framed canvas geometry.
 * Invariant: ((innerRight - innerLeft) * canvasWidth) / ((innerBottom - innerTop) * canvasHeight)
 * equals photoWidth / photoHeight with 0.00% aspect distortion and 0.00% image cropping.
 */
@Immutable
data class FramedCanvasLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val innerLeft: Float,
    val innerTop: Float,
    val innerRight: Float,
    val innerBottom: Float,
    val isFramed: Boolean
)

/**
 * Pure mathematical utilities for 2D/3D projective homography matrices,
 * minimal inscribed-rectangle border compensation, and aspect-locked crop rectangles.
 */
object GeometryMath {

    private const val MIN_CROP_SPAN = 0.12f

    /**
     * Fills an existing 9-element column-major 3x3 texture-coordinate homography matrix `outMatrix`
     * without allocating on the GL render thread.
     */
    fun fillUvHomographyMatrix(
        aspectRatio: Float,
        straightenDegrees: Float,
        verticalPerspective: Float,
        horizontalPerspective: Float,
        quarterTurns: Int = 0,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        autoTrimBlackBorders: Boolean = true,
        outMatrix: FloatArray
    ) {
        val safeAspect = aspectRatio.coerceIn(0.2f, 5.0f)
        val totalTurns = ((quarterTurns % 4) + 4) % 4
        val swappedAxes = (totalTurns % 2) != 0
        val fineRad = Math.toRadians(straightenDegrees.toDouble()).toFloat()

        // Exact 90° quarter-turn rotation values combined with fine straighten angle
        val (baseCos, baseSin) = when (totalTurns) {
            1 -> 0.0f to 1.0f
            2 -> -1.0f to 0.0f
            3 -> 0.0f to -1.0f
            else -> 1.0f to 0.0f
        }
        val (cosT, sinT) = if (abs(fineRad) < 1e-5f) {
            baseCos to baseSin
        } else {
            val cosF = cos(fineRad)
            val sinF = sin(fineRad)
            (cosF * baseCos - sinF * baseSin) to (sinF * baseCos + cosF * baseSin)
        }

        val autoZoom = if (autoTrimBlackBorders) {
            computeInscribedScale(
                aspect = safeAspect,
                rad = abs(fineRad),
                vertPersp = abs(verticalPerspective),
                horizPersp = abs(horizontalPerspective)
            )
        } else {
            1.0f
        }

        val invZoom = 1.0f / autoZoom.coerceAtLeast(1.0f)
        val signX = if (flipHorizontal) -1.0f else 1.0f
        val signY = if (flipVertical) -1.0f else 1.0f

        // Projective keystone coefficients operating on centered UV [-0.5 .. +0.5]
        val kx = horizontalPerspective * 0.34f
        val ky = verticalPerspective * 0.34f

        val sx = invZoom * signX
        val sy = invZoom * signY

        // Output quad physical aspect: (1.0 x safeAspect) when axes are swapped (90°/270°),
        // or (safeAspect x 1.0) otherwise. Rotating in isotropic physical space and normalizing
        // back to source texture aspect (safeAspect x 1.0) guarantees 0% aspect distortion.
        val outScaleX = if (swappedAxes) 1.0f else safeAspect
        val outScaleY = if (swappedAxes) safeAspect else 1.0f

        val r00 = (sx * cosT * outScaleX) / safeAspect
        val r01 = (-sy * sinT * outScaleY) / safeAspect
        val r10 = sx * sinT * outScaleX
        val r11 = sy * cosT * outScaleY

        // Column-major 3x3 matrix operating on centered UV (u - 0.5, v - 0.5, 1.0)
        outMatrix[0] = r00
        outMatrix[1] = r10
        outMatrix[2] = kx
        outMatrix[3] = r01
        outMatrix[4] = r11
        outMatrix[5] = ky
        outMatrix[6] = 0f
        outMatrix[7] = 0f
        outMatrix[8] = 1f
    }

    /**
     * Builds a column-major 3x3 texture-coordinate homography matrix `H` that maps
     * centered output UV coordinates `(u - 0.5, v - 0.5)` to centered source UV coordinates.
     */
    fun buildUvHomographyMatrix(
        aspectRatio: Float,
        straightenDegrees: Float,
        verticalPerspective: Float,
        horizontalPerspective: Float,
        quarterTurns: Int = 0,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        autoTrimBlackBorders: Boolean = true
    ): FloatArray {
        val out = FloatArray(9)
        fillUvHomographyMatrix(
            aspectRatio = aspectRatio,
            straightenDegrees = straightenDegrees,
            verticalPerspective = verticalPerspective,
            horizontalPerspective = horizontalPerspective,
            quarterTurns = quarterTurns,
            flipHorizontal = flipHorizontal,
            flipVertical = flipVertical,
            autoTrimBlackBorders = autoTrimBlackBorders,
            outMatrix = out
        )
        return out
    }

    /**
     * Computes fit quad scale `(scaleX, scaleY)` inside the GL viewport so both Passthrough
     * and CompositeGrain shaders render with 100% identical display aspect ratio.
     */
    fun computeViewportQuadScale(
        viewportWidth: Int,
        viewportHeight: Int,
        imageWidth: Int,
        imageHeight: Int,
        quarterTurns: Int,
        isGeometryEditActive: Boolean,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float
    ): Pair<Float, Float> {
        val viewAspect = viewportWidth.toFloat().coerceAtLeast(1f) / viewportHeight.toFloat().coerceAtLeast(1f)
        val swappedAxes = ((quarterTurns % 2) + 2) % 2 != 0
        val effectiveW = if (swappedAxes) imageHeight.toFloat().coerceAtLeast(1f) else imageWidth.toFloat().coerceAtLeast(1f)
        val effectiveH = if (swappedAxes) imageWidth.toFloat().coerceAtLeast(1f) else imageHeight.toFloat().coerceAtLeast(1f)

        val displayAspect = if (isGeometryEditActive) {
            effectiveW / effectiveH
        } else {
            val cropW = (cropRight - cropLeft).coerceIn(0.1f, 1f) * effectiveW
            val cropH = (cropBottom - cropTop).coerceIn(0.1f, 1f) * effectiveH
            cropW / cropH.coerceAtLeast(1f)
        }

        return if (displayAspect > viewAspect) {
            1.0f to (viewAspect / displayAspect)
        } else {
            (displayAspect / viewAspect) to 1.0f
        }
    }

    /**
     * Computes the minimal zoom factor (>= 1.0) around the center `(0.5, 0.5)` required
     * to keep all four corners inside the source texture after rotation and keystone warp,
     * without excessive over-cropping.
     */
    fun computeInscribedScale(
        aspect: Float,
        rad: Float,
        vertPersp: Float,
        horizPersp: Float
    ): Float {
        if (abs(rad) < 1e-4f && abs(vertPersp) < 1e-4f && abs(horizPersp) < 1e-4f) {
            return 1.0f
        }
        val sinA = abs(sin(rad))
        val cosA = abs(cos(rad))
        val k = max(aspect, 1.0f / aspect.coerceAtLeast(0.1f)).coerceAtMost(1.85f)
        val rotExpansion = max(
            cosA + sinA * k * 0.88f,
            cosA + sinA / k.coerceAtLeast(0.1f)
        )
        // Since centered coordinates span [-0.5, +0.5], projective denominator shifts by 0.5 * |k|
        val perspExpansion = 1.0f + (abs(vertPersp) + abs(horizPersp)) * 0.18f
        return (rotExpansion * perspExpansion).coerceIn(1.0f, 1.65f)
    }

    /**
     * Adjusts a normalized crop rectangle `[left, top, right, bottom]` in `0..1` space
     * so that its pixel aspect ratio matches `targetAspectWidthToHeight` (given an image
     * with `imageAspect = imageWidth / imageHeight`).
     *
     * When [maximizeInFrame] is `true` (default when switching aspect ratio presets),
     * the new crop rectangle is always inscribed to the maximum possible area of the
     * full `0..1` source frame while preserving the current crop center `(cx, cy)`
     * clamped inside the canvas, preventing the crop grid from shrinking when cycling
     * through formats (`1:1 -> 4:5 -> 16:9 -> 9:16 -> 1:1`).
     */
    fun constrainCropRectToAspect(
        currentLeft: Float,
        currentTop: Float,
        currentRight: Float,
        currentBottom: Float,
        imageAspect: Float,
        targetAspectWidthToHeight: Float,
        maximizeInFrame: Boolean = true
    ): FloatArray {
        val cx = ((currentLeft + currentRight) * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 1f - MIN_CROP_SPAN * 0.5f)
        val cy = ((currentTop + currentBottom) * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 1f - MIN_CROP_SPAN * 0.5f)

        val boundW = if (maximizeInFrame) 1.0f else (currentRight - currentLeft).coerceIn(MIN_CROP_SPAN, 1.0f)
        val boundH = if (maximizeInFrame) 1.0f else (currentBottom - currentTop).coerceIn(MIN_CROP_SPAN, 1.0f)

        val uvRatio = (targetAspectWidthToHeight / imageAspect.coerceAtLeast(0.05f)).coerceIn(0.1f, 10f)

        var newW = boundW
        var newH = newW / uvRatio
        if (newH > boundH) {
            newH = boundH
            newW = newH * uvRatio
        }

        if (newW > 1.0f) {
            newW = 1.0f
            newH = newW / uvRatio
        }
        if (newH > 1.0f) {
            newH = 1.0f
            newW = newH * uvRatio
        }

        val halfW = (newW * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 0.5f)
        val halfH = (newH * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 0.5f)
        val shiftedCx = cx.coerceIn(halfW, 1.0f - halfW)
        val shiftedCy = cy.coerceIn(halfH, 1.0f - halfH)

        return floatArrayOf(
            (shiftedCx - halfW).coerceIn(0f, 1f - MIN_CROP_SPAN),
            (shiftedCy - halfH).coerceIn(0f, 1f - MIN_CROP_SPAN),
            (shiftedCx + halfW).coerceIn(MIN_CROP_SPAN, 1f),
            (shiftedCy + halfH).coerceIn(MIN_CROP_SPAN, 1f)
        )
    }

    /**
     * Resolves the active pixel aspect ratio (width / height) for [preset],
     * honoring [isInverted] (`aspectRatio = 1f / aspectRatio`) and oriented [imageAspect].
     */
    fun resolveTargetAspectRatio(
        preset: CropAspectPreset,
        isInverted: Boolean,
        imageAspect: Float
    ): Float? {
        val base = when (preset) {
            CropAspectPreset.FREE -> return null
            CropAspectPreset.ORIGINAL -> imageAspect.coerceIn(0.1f, 10f)
            else -> preset.ratioWidthToHeight ?: return null
        }
        return if (isInverted) (1f / base).coerceIn(0.1f, 10f) else base
    }

    /**
     * Inverts the orientation of the crop rectangle `[left, top, right, bottom]` around its
     * current center `(cx, cy)` while keeping all edges strictly inside `[0..1] x [0..1]`.
     *
     * - When the current frame touches a full image edge (`curW >= 0.99f || curH >= 0.99f`), the
     *   inverted aspect ratio is maximally inscribed so repeated orientation flips never shrink.
     * - When the user cropped into a smaller sub-region, physical width and height are swapped
     *   around the current center (scaling down only if needed to fit inside `[0..1]`).
     */
    fun invertCropRect(
        currentLeft: Float,
        currentTop: Float,
        currentRight: Float,
        currentBottom: Float,
        imageAspect: Float,
        targetInvertedAspect: Float? = null
    ): FloatArray {
        val safeImgAspect = imageAspect.coerceIn(0.1f, 10f)
        val curW = (currentRight - currentLeft).coerceIn(MIN_CROP_SPAN, 1.0f)
        val curH = (currentBottom - currentTop).coerceIn(MIN_CROP_SPAN, 1.0f)
        val cx = ((currentLeft + currentRight) * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 1f - MIN_CROP_SPAN * 0.5f)
        val cy = ((currentTop + currentBottom) * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 1f - MIN_CROP_SPAN * 0.5f)

        val curPhysW = curW * safeImgAspect
        val curPhysH = curH
        val curPixelAspect = (curPhysW / curPhysH.coerceAtLeast(1e-4f)).coerceIn(0.1f, 10f)

        val resolvedTargetAspect = (targetInvertedAspect ?: run {
            if (abs(curPixelAspect - 1.0f) <= 0.02f) {
                if (safeImgAspect >= 1.0f) 4f / 5f else 5f / 4f
            } else {
                1.0f / curPixelAspect
            }
        }).coerceIn(0.1f, 10f)

        val touchesFrameEdge = curW >= 0.99f || curH >= 0.99f
        if (touchesFrameEdge) {
            return constrainCropRectToAspect(
                currentLeft = currentLeft,
                currentTop = currentTop,
                currentRight = currentRight,
                currentBottom = currentBottom,
                imageAspect = safeImgAspect,
                targetAspectWidthToHeight = resolvedTargetAspect,
                maximizeInFrame = true
            )
        }

        val targetArea = curPhysW * curPhysH
        val newPhysW = sqrt(targetArea * resolvedTargetAspect)
        val newPhysH = newPhysW / resolvedTargetAspect

        var newW = newPhysW / safeImgAspect
        var newH = newPhysH

        val overflow = max(newW, newH)
        if (overflow > 1.0f) {
            newW /= overflow
            newH /= overflow
        }

        val uvRatio = (resolvedTargetAspect / safeImgAspect).coerceIn(0.1f, 10f)
        val minW = max(MIN_CROP_SPAN, MIN_CROP_SPAN * uvRatio)
        val minH = minW / uvRatio
        if (newW < minW || newH < minH) {
            newW = minW.coerceAtMost(1.0f)
            newH = (newW / uvRatio).coerceAtMost(1.0f)
        }

        val halfW = (newW * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 0.5f)
        val halfH = (newH * 0.5f).coerceIn(MIN_CROP_SPAN * 0.5f, 0.5f)
        val shiftedCx = cx.coerceIn(halfW, 1.0f - halfW)
        val shiftedCy = cy.coerceIn(halfH, 1.0f - halfH)

        return floatArrayOf(
            (shiftedCx - halfW).coerceIn(0f, 1f - MIN_CROP_SPAN),
            (shiftedCy - halfH).coerceIn(0f, 1f - MIN_CROP_SPAN),
            (shiftedCx + halfW).coerceIn(MIN_CROP_SPAN, 1f),
            (shiftedCy + halfH).coerceIn(MIN_CROP_SPAN, 1f)
        )
    }

    /**
     * Updates a normalized crop rectangle `[left, top, right, bottom]` in response to dragging
     * a corner, edge, or interior handle.
     *
     * When [targetAspectWidthToHeight] is non-null, corner drags anchor the opposite corner
     * without drift, and edge drags anchor the opposite edge while centering perpendicular growth.
     */
    fun dragCropRect(
        handle: CropDragHandle,
        currentLeft: Float,
        currentTop: Float,
        currentRight: Float,
        currentBottom: Float,
        dx: Float,
        dy: Float,
        imageAspect: Float,
        targetAspectWidthToHeight: Float?,
        outBounds: FloatArray = FloatArray(4)
    ): FloatArray {
        if (handle == CropDragHandle.NONE) {
            outBounds[0] = currentLeft
            outBounds[1] = currentTop
            outBounds[2] = currentRight
            outBounds[3] = currentBottom
            return outBounds
        }

        if (handle == CropDragHandle.MOVE_INTERIOR) {
            val w = (currentRight - currentLeft).coerceIn(MIN_CROP_SPAN, 1f)
            val h = (currentBottom - currentTop).coerceIn(MIN_CROP_SPAN, 1f)
            val l = (currentLeft + dx).coerceIn(0f, 1f - w)
            val t = (currentTop + dy).coerceIn(0f, 1f - h)
            outBounds[0] = l
            outBounds[1] = t
            outBounds[2] = l + w
            outBounds[3] = t + h
            return outBounds
        }

        if (targetAspectWidthToHeight == null) {
            var l = currentLeft
            var t = currentTop
            var r = currentRight
            var b = currentBottom
            when (handle) {
                CropDragHandle.TOP_LEFT -> {
                    l = (l + dx).coerceIn(0f, r - MIN_CROP_SPAN)
                    t = (t + dy).coerceIn(0f, b - MIN_CROP_SPAN)
                }
                CropDragHandle.TOP_RIGHT -> {
                    r = (r + dx).coerceIn(l + MIN_CROP_SPAN, 1f)
                    t = (t + dy).coerceIn(0f, b - MIN_CROP_SPAN)
                }
                CropDragHandle.BOTTOM_LEFT -> {
                    l = (l + dx).coerceIn(0f, r - MIN_CROP_SPAN)
                    b = (b + dy).coerceIn(t + MIN_CROP_SPAN, 1f)
                }
                CropDragHandle.BOTTOM_RIGHT -> {
                    r = (r + dx).coerceIn(l + MIN_CROP_SPAN, 1f)
                    b = (b + dy).coerceIn(t + MIN_CROP_SPAN, 1f)
                }
                CropDragHandle.LEFT_EDGE -> l = (l + dx).coerceIn(0f, r - MIN_CROP_SPAN)
                CropDragHandle.RIGHT_EDGE -> r = (r + dx).coerceIn(l + MIN_CROP_SPAN, 1f)
                CropDragHandle.TOP_EDGE -> t = (t + dy).coerceIn(0f, b - MIN_CROP_SPAN)
                CropDragHandle.BOTTOM_EDGE -> b = (b + dy).coerceIn(t + MIN_CROP_SPAN, 1f)
                else -> Unit
            }
            outBounds[0] = l
            outBounds[1] = t
            outBounds[2] = r
            outBounds[3] = b
            return outBounds
        }

        // Aspect-locked drag: preserve opposite corner/edge anchor cleanly without shrinking/drift
        val uvRatio = (targetAspectWidthToHeight / imageAspect.coerceAtLeast(0.05f)).coerceIn(0.1f, 10f)
        val minW = max(MIN_CROP_SPAN, MIN_CROP_SPAN * uvRatio).coerceAtMost(1.0f)
        val minH = (minW / uvRatio).coerceAtMost(1.0f)

        fun solveCorner(
            anchorX: Float,
            anchorY: Float,
            candX: Float,
            candY: Float,
            expandLeft: Boolean,
            expandUp: Boolean
        ) {
            val maxWAvail = if (expandLeft) anchorX else (1f - anchorX)
            val maxHAvail = if (expandUp) anchorY else (1f - anchorY)
            val maxW = min(maxWAvail, maxHAvail * uvRatio).coerceAtLeast(minW)

            val rawW = if (expandLeft) (anchorX - candX) else (candX - anchorX)
            val rawH = if (expandUp) (anchorY - candY) else (candY - anchorY)
            val desiredW = max(rawW, rawH * uvRatio).coerceIn(minW, maxW)
            val desiredH = desiredW / uvRatio

            if (expandLeft) {
                outBounds[0] = (anchorX - desiredW).coerceAtLeast(0f)
                outBounds[2] = anchorX
            } else {
                outBounds[0] = anchorX
                outBounds[2] = (anchorX + desiredW).coerceAtMost(1f)
            }
            if (expandUp) {
                outBounds[1] = (anchorY - desiredH).coerceAtLeast(0f)
                outBounds[3] = anchorY
            } else {
                outBounds[1] = anchorY
                outBounds[3] = (anchorY + desiredH).coerceAtMost(1f)
            }
        }

        when (handle) {
            CropDragHandle.TOP_LEFT -> solveCorner(
                anchorX = currentRight,
                anchorY = currentBottom,
                candX = currentLeft + dx,
                candY = currentTop + dy,
                expandLeft = true,
                expandUp = true
            )
            CropDragHandle.TOP_RIGHT -> solveCorner(
                anchorX = currentLeft,
                anchorY = currentBottom,
                candX = currentRight + dx,
                candY = currentTop + dy,
                expandLeft = false,
                expandUp = true
            )
            CropDragHandle.BOTTOM_LEFT -> solveCorner(
                anchorX = currentRight,
                anchorY = currentTop,
                candX = currentLeft + dx,
                candY = currentBottom + dy,
                expandLeft = true,
                expandUp = false
            )
            CropDragHandle.BOTTOM_RIGHT -> solveCorner(
                anchorX = currentLeft,
                anchorY = currentTop,
                candX = currentRight + dx,
                candY = currentBottom + dy,
                expandLeft = false,
                expandUp = false
            )
            CropDragHandle.LEFT_EDGE, CropDragHandle.RIGHT_EDGE -> {
                val anchorX = if (handle == CropDragHandle.LEFT_EDGE) currentRight else currentLeft
                val maxWAvail = if (handle == CropDragHandle.LEFT_EDGE) anchorX else (1f - anchorX)
                val maxW = min(maxWAvail, uvRatio).coerceAtLeast(minW)
                val desiredW = if (handle == CropDragHandle.LEFT_EDGE) {
                    (anchorX - (currentLeft + dx)).coerceIn(minW, maxW)
                } else {
                    ((currentRight + dx) - anchorX).coerceIn(minW, maxW)
                }
                val desiredH = (desiredW / uvRatio).coerceIn(minH, 1f)
                val cy = ((currentTop + currentBottom) * 0.5f).coerceIn(desiredH * 0.5f, 1f - desiredH * 0.5f)
                if (handle == CropDragHandle.LEFT_EDGE) {
                    outBounds[0] = (anchorX - desiredW).coerceAtLeast(0f)
                    outBounds[2] = anchorX
                } else {
                    outBounds[0] = anchorX
                    outBounds[2] = (anchorX + desiredW).coerceAtMost(1f)
                }
                outBounds[1] = (cy - desiredH * 0.5f).coerceAtLeast(0f)
                outBounds[3] = (cy + desiredH * 0.5f).coerceAtMost(1f)
            }
            CropDragHandle.TOP_EDGE, CropDragHandle.BOTTOM_EDGE -> {
                val anchorY = if (handle == CropDragHandle.TOP_EDGE) currentBottom else currentTop
                val maxHAvail = if (handle == CropDragHandle.TOP_EDGE) anchorY else (1f - anchorY)
                val maxH = min(maxHAvail, 1f / uvRatio).coerceAtLeast(minH)
                val desiredH = if (handle == CropDragHandle.TOP_EDGE) {
                    (anchorY - (currentTop + dy)).coerceIn(minH, maxH)
                } else {
                    ((currentBottom + dy) - anchorY).coerceIn(minH, maxH)
                }
                val desiredW = (desiredH * uvRatio).coerceIn(minW, 1f)
                val cx = ((currentLeft + currentRight) * 0.5f).coerceIn(desiredW * 0.5f, 1f - desiredW * 0.5f)
                outBounds[0] = (cx - desiredW * 0.5f).coerceAtLeast(0f)
                outBounds[2] = (cx + desiredW * 0.5f).coerceAtMost(1f)
                if (handle == CropDragHandle.TOP_EDGE) {
                    outBounds[1] = (anchorY - desiredH).coerceAtLeast(0f)
                    outBounds[3] = anchorY
                } else {
                    outBounds[1] = anchorY
                    outBounds[3] = (anchorY + desiredH).coerceAtMost(1f)
                }
            }
            else -> Unit
        }
        return outBounds
    }

    /**
     * Rotates normalized crop bounds `[left, top, right, bottom]` 90° clockwise.
     */
    fun rotateCropRectClockwise(left: Float, top: Float, right: Float, bottom: Float): FloatArray =
        floatArrayOf(
            (1f - bottom).coerceIn(0f, 1f - MIN_CROP_SPAN),
            left.coerceIn(0f, 1f - MIN_CROP_SPAN),
            (1f - top).coerceIn(MIN_CROP_SPAN, 1f),
            right.coerceIn(MIN_CROP_SPAN, 1f)
        )

    /**
     * Rotates normalized crop bounds `[left, top, right, bottom]` 90° counter-clockwise.
     */
    fun rotateCropRectCounterClockwise(left: Float, top: Float, right: Float, bottom: Float): FloatArray =
        floatArrayOf(
            top.coerceIn(0f, 1f - MIN_CROP_SPAN),
            (1f - right).coerceIn(0f, 1f - MIN_CROP_SPAN),
            bottom.coerceIn(MIN_CROP_SPAN, 1f),
            (1f - left).coerceIn(MIN_CROP_SPAN, 1f)
        )

    fun swapCropAspectOnQuarterTurn(preset: CropAspectPreset): CropAspectPreset = when (preset) {
        CropAspectPreset.CLASSIC_3_2 -> CropAspectPreset.CLASSIC_2_3
        CropAspectPreset.CLASSIC_2_3 -> CropAspectPreset.CLASSIC_3_2
        CropAspectPreset.CINEMA_16_9 -> CropAspectPreset.STORIES_9_16
        CropAspectPreset.STORIES_9_16 -> CropAspectPreset.CINEMA_16_9
        CropAspectPreset.PORTRAIT_4_5 -> CropAspectPreset.FREE
        else -> preset
    }

    /**
     * Computes exact outer canvas dimensions and normalized inner photo bounds (`0..1`, top-down Y)
     * so that the photograph is framed externally with 0.00% aspect ratio distortion and 0.00% crop.
     */
    fun computeFramedLayout(
        photoWidth: Int,
        photoHeight: Int,
        frame: GalleryFrameParams,
        maxDimension: Int = 0
    ): FramedCanvasLayout {
        val safeW = max(1, photoWidth)
        val safeH = max(1, photoHeight)
        if (!frame.isActive) {
            val scale = if (maxDimension > 0 && max(safeW, safeH) > maxDimension) {
                maxDimension.toFloat() / max(safeW, safeH).toFloat()
            } else {
                1.0f
            }
            val outW = max(1, (safeW * scale).roundToInt())
            val outH = max(1, (safeH * scale).roundToInt())
            return FramedCanvasLayout(
                canvasWidth = outW,
                canvasHeight = outH,
                innerLeft = 0f,
                innerTop = 0f,
                innerRight = 1f,
                innerBottom = 1f,
                isFramed = false
            )
        }

        val t = frame.thickness.coerceIn(0.02f, 0.22f)
        val minPhotoSide = min(safeW, safeH).toFloat()
        val basePad = max(2f, minPhotoSide * t)

        // Format-authentic physical margins while maintaining 0.00% aspect distortion & 0.00% crop
        val padH: Float
        val padV: Float
        val bottomExtra: Float
        when (frame.colorMode) {
            GalleryFrameColor.FILM_35MM -> {
                val railPad = max(basePad * 1.15f, minPhotoSide * 0.135f)
                val interFramePad = max(basePad * 0.45f, minPhotoSide * 0.032f)
                if (safeW >= safeH) {
                    padH = interFramePad
                    padV = railPad
                } else {
                    padH = railPad
                    padV = interFramePad
                }
                bottomExtra = if (frame.galleryBottom) basePad * 0.65f else 0f
            }
            GalleryFrameColor.MEDIUM_120 -> {
                val carrierPad = max(basePad, minPhotoSide * 0.068f)
                padH = carrierPad
                padV = carrierPad
                bottomExtra = if (frame.galleryBottom) basePad * 0.75f else 0f
            }
            GalleryFrameColor.POLAROID_INSTANT -> {
                val cardPad = max(basePad, minPhotoSide * 0.068f)
                padH = cardPad
                padV = cardPad
                val instantChin = max(cardPad * 2.15f, minPhotoSide * 0.185f)
                bottomExtra = if (frame.galleryBottom) instantChin * 1.22f else instantChin
            }
            GalleryFrameColor.DARKROOM_SLOPPY -> {
                val paperPad = max(basePad * 1.05f, minPhotoSide * 0.072f)
                padH = paperPad
                padV = paperPad
                bottomExtra = if (frame.galleryBottom) paperPad * 0.85f else 0f
            }
            else -> {
                padH = basePad
                padV = basePad
                bottomExtra = if (frame.galleryBottom) basePad * 0.85f else 0f
            }
        }

        val minCanvasW = safeW.toFloat() + 2f * padH
        val minCanvasH = safeH.toFloat() + 2f * padV + bottomExtra

        val targetRatio = frame.canvasRatio.ratioWidthToHeight
        val rawCanvasW: Float
        val rawCanvasH: Float
        if (targetRatio == null) {
            rawCanvasW = minCanvasW
            rawCanvasH = minCanvasH
        } else {
            val minAspect = minCanvasW / minCanvasH.coerceAtLeast(1f)
            if (minAspect < targetRatio) {
                rawCanvasH = minCanvasH
                rawCanvasW = rawCanvasH * targetRatio
            } else {
                rawCanvasW = minCanvasW
                rawCanvasH = rawCanvasW / targetRatio
            }
        }

        val scale = if (maxDimension > 0 && max(rawCanvasW, rawCanvasH) > maxDimension) {
            maxDimension.toFloat() / max(rawCanvasW, rawCanvasH)
        } else {
            1.0f
        }

        val outCanvasW = max(16, (rawCanvasW * scale).roundToInt())
        val outCanvasH = max(16, (rawCanvasH * scale).roundToInt())

        // Compute normalized inner photo span directly against integer outCanvasW/outCanvasH
        // so that (innerW * outCanvasW) / (innerH * outCanvasH) == photoWidth / photoHeight identically.
        val scaledPhotoW = safeW.toFloat() * scale
        val scaledPhotoH = safeH.toFloat() * scale
        val innerW = (scaledPhotoW / outCanvasW.toFloat()).coerceIn(0.05f, 1.0f)
        val innerH = (scaledPhotoH / outCanvasH.toFloat()).coerceIn(0.05f, 1.0f)

        val innerLeft = ((1.0f - innerW) * 0.5f).coerceIn(0f, 1f - innerW)
        val innerRight = innerLeft + innerW

        val scaledBottomExtraNorm = (bottomExtra * scale) / outCanvasH.toFloat()
        val usableNormH = (1.0f - scaledBottomExtraNorm).coerceAtLeast(innerH)
        val innerTop = ((usableNormH - innerH) * 0.5f).coerceIn(0f, 1f - innerH)
        val innerBottom = innerTop + innerH

        return FramedCanvasLayout(
            canvasWidth = outCanvasW,
            canvasHeight = outCanvasH,
            innerLeft = innerLeft,
            innerTop = innerTop,
            innerRight = innerRight,
            innerBottom = innerBottom,
            isFramed = true
        )
    }

    /**
     * Fits an arbitrary canvas `(canvasWidth, canvasHeight)` into the GL viewport preserving exact aspect ratio.
     */
    fun computeViewportQuadScaleForCanvas(
        viewportWidth: Int,
        viewportHeight: Int,
        canvasWidth: Int,
        canvasHeight: Int
    ): Pair<Float, Float> {
        val viewAspect = viewportWidth.toFloat().coerceAtLeast(1f) / viewportHeight.toFloat().coerceAtLeast(1f)
        val canvasAspect = canvasWidth.toFloat().coerceAtLeast(1f) / canvasHeight.toFloat().coerceAtLeast(1f)
        return if (canvasAspect > viewAspect) {
            1.0f to (viewAspect / canvasAspect)
        } else {
            (canvasAspect / viewAspect) to 1.0f
        }
    }
}
