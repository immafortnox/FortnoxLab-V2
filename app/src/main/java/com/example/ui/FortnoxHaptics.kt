package com.example.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.abs
import kotlin.math.floor

/**
 * Tactile feedback engine tuned to feel like precision mechanical camera lens rings:
 * - [apertureDetent]: crisp light micro-click for fine ring steps (f-stop clicks / 1° ticks).
 * - [zeroDetent]: authoritative ball-bearing notch when snapping into 0 / default / 0.0° / 50% center.
 * - [hardStop]: subtle mechanical end-stop bump when reaching a slider or crop boundary.
 * - [shutterConfirm]: deliberate confirmation pulse on lock, flip, save, or double-tap reset.
 * - [heavyReset]: deeper reset pulse when clearing a full tool or tab.
 */
object FortnoxHaptics {

    fun apertureDetent(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun zeroDetent(view: View) {
        val code = when {
            Build.VERSION.SDK_INT >= 34 -> HapticFeedbackConstants.SEGMENT_TICK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONTEXT_CLICK
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun hardStop(view: View) {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(code)
    }

    fun shutterConfirm(view: View) {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(code)
    }

    fun heavyReset(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

/**
 * Pure mechanical detent classification for continuous sliders and dials.
 */
enum class MechanicalHapticEvent {
    NONE,
    APERTURE_DETENT,
    ZERO_DETENT,
    HARD_STOP
}

data class MechanicalSliderStepResult(
    val snappedValue: Float,
    val nextAnchorValue: Float,
    val nextWasAtBoundary: Boolean,
    val event: MechanicalHapticEvent
)

/**
 * Evaluates magnetic zero/default snapping, calibrated discrete degree/percent ticks,
 * and physical hard-stop boundaries like an analog aperture / focus ring.
 */
object MechanicalDetentEvaluator {

    fun evaluateSliderMove(
        previousValue: Float,
        rawValue: Float,
        defaultValue: Float,
        rangeStart: Float,
        rangeEnd: Float,
        lastTickAnchor: Float,
        wasAtBoundary: Boolean,
        customStep: Float? = null
    ): MechanicalSliderStepResult {
        val span = (rangeEnd - rangeStart).coerceAtLeast(1e-4f)
        val clamped = rawValue.coerceIn(rangeStart, rangeEnd)
        val hasInteriorNotch = (defaultValue - rangeStart) / span in 0.04f..0.96f
        val snapRadius = span * 0.018f

        // 1. Magnetic zero / default ball-bearing detent
        val enteredNotch = hasInteriorNotch &&
            abs(clamped - defaultValue) <= snapRadius &&
            abs(previousValue - defaultValue) > snapRadius * 0.55f
        val crossedNotch = hasInteriorNotch &&
            ((previousValue < defaultValue && clamped > defaultValue) ||
                (previousValue > defaultValue && clamped < defaultValue))

        if (enteredNotch || (crossedNotch && abs(clamped - defaultValue) <= snapRadius * 1.45f)) {
            return MechanicalSliderStepResult(
                snappedValue = defaultValue,
                nextAnchorValue = defaultValue,
                nextWasAtBoundary = false,
                event = MechanicalHapticEvent.ZERO_DETENT
            )
        }

        // 2. Physical mechanical hard-stop at range edges (fires once on contact)
        val edgeEps = span * 0.004f
        val isAtBoundary = (clamped - rangeStart) <= edgeEps || (rangeEnd - clamped) <= edgeEps
        if (isAtBoundary && !wasAtBoundary) {
            val edgeValue = if ((clamped - rangeStart) <= edgeEps) rangeStart else rangeEnd
            return MechanicalSliderStepResult(
                snappedValue = edgeValue,
                nextAnchorValue = edgeValue,
                nextWasAtBoundary = true,
                event = MechanicalHapticEvent.HARD_STOP
            )
        }

        // 3. Calibrated discrete ring ticks (e.g. every 1° on Straighten or every 15° on Angle)
        if (customStep != null && customStep > 0f) {
            val prevBucket = floor((lastTickAnchor / customStep) + 0.0001f).toInt()
            val curBucket = floor((clamped / customStep) + 0.0001f).toInt()
            if (curBucket != prevBucket) {
                val snappedTick = curBucket * customStep
                val isMajorNotch = hasInteriorNotch && abs(snappedTick - defaultValue) < customStep * 0.25f
                return MechanicalSliderStepResult(
                    snappedValue = clamped,
                    nextAnchorValue = clamped,
                    nextWasAtBoundary = isAtBoundary,
                    event = if (isMajorNotch) MechanicalHapticEvent.ZERO_DETENT else MechanicalHapticEvent.APERTURE_DETENT
                )
            }
            return MechanicalSliderStepResult(
                snappedValue = clamped,
                nextAnchorValue = lastTickAnchor,
                nextWasAtBoundary = isAtBoundary,
                event = MechanicalHapticEvent.NONE
            )
        }

        // 4. Default continuous aperture ticks (every 4% of full travel)
        val stepDelta = span * 0.04f
        return if (abs(clamped - lastTickAnchor) >= stepDelta) {
            MechanicalSliderStepResult(
                snappedValue = clamped,
                nextAnchorValue = clamped,
                nextWasAtBoundary = isAtBoundary,
                event = MechanicalHapticEvent.APERTURE_DETENT
            )
        } else {
            MechanicalSliderStepResult(
                snappedValue = clamped,
                nextAnchorValue = lastTickAnchor,
                nextWasAtBoundary = isAtBoundary,
                event = MechanicalHapticEvent.NONE
            )
        }
    }
}
