package com.example

import android.content.Context
import com.example.io.ImageIoManager
import com.example.io.RecentPlatesStore
import com.example.io.RecentPlateItem
import kotlin.math.*

/** Measure originals, before applying the reference recipe. No bitmap survives analysis. */
internal class SeriesMatch private constructor(
    private val mid: Float, private val white: Float,
    private val rb: Float, private val mg: Float, private val confidence: Float
) {
    companion object {
        private val linear = FloatArray(256) {
            val s = it / 255f
            if (s <= .04045f) s / 12.92f else ((s + .055f) / 1.055f).pow(2.4f)
        }

        fun measure(pixels: IntArray): SeriesMatch? {
            val y = FloatArray(pixels.size)
            val rb = FloatArray(y.size)
            val mg = FloatArray(y.size)
            var n = 0
            var k = 0
            for (pixel in pixels) {
                if (pixel ushr 24 < 250) continue
                val r = pixel ushr 16 and 255
                val g = pixel ushr 8 and 255
                val b = pixel and 255
                val lum = .2126f * linear[r] + .7152f * linear[g] + .0722f * linear[b]
                y[n++] = lum
                // Estimate casts only from near-neutral midtones, excluding warm skin.
                if (lum !in .04f.. .65f || maxOf(r,g,b) - minOf(r,g,b) > 32 ||
                    (r > g && g > b && r - b > 18)) continue
                rb[k] = (r - b) / 255f
                mg[k++] = ((r + b) * .5f - g) / 255f
            }
            if (n < 64) return null
            y.sort(0,n)
            if (y[n/2] !in .008f.. .95f) return null
            rb.sort(0,k)
            mg.sort(0,k)
            return SeriesMatch(y[n/2], y[n*95/100], rb[k/2], mg[k/2], min(1f, 5f*k/n))
        }

        suspend fun read(app: Context, item: RecentPlateItem): SeriesMatch? {
            val uri = checkNotNull(RecentPlatesStore.cachedUri(app, item))
            val bitmap = checkNotNull(ImageIoManager.decodeFromUri(app, uri, 256)).bitmap
            return try {
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                measure(pixels)
            } finally { bitmap.recycle() }
        }
    }

    fun adapt(reference: UndoHistoryEntry, target: SeriesMatch): UndoHistoryEntry {
        val p = reference.params
        // toneExposure applies exp2(.68 * exposure) in encoded space.
        val headroom = ((1f - target.white) * 2f).coerceIn(0f, .65f)
        val ev = (log2(mid / target.mid) / (2.2f * .68f)).coerceIn(-.65f, headroom)
        val weight = min(confidence, target.confidence)
        val warmth = ((rb - target.rb) * weight / .27f).coerceIn(-.28f, .28f)
        val tint = (((mg - target.mg) * weight + warmth * .024f) / .154f).coerceIn(-.25f, .25f)
        return reference.copy(params = p.copy(
            exposure = (p.exposure + ev).coerceIn(-1f,1f),
            warmthShift = (p.warmthShift + warmth).coerceIn(-1f,1f),
            tintShift = (p.tintShift + tint).coerceIn(-1f,1f)
        ), overriddenParams = reference.overriddenParams + setOf("exposure", "warmthShift", "tintShift"))
    }
}
