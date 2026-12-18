package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.media.FaceDetector
import java.util.WeakHashMap
import kotlin.math.roundToInt

// The preview and full-resolution export share the same normalized source coordinates.
// Only render copies carry these ellipses. Recipes, undo snapshots and LUTs stay image-independent.
internal object PortraitRegions {
    private val cache = WeakHashMap<Bitmap, List<Float>>()

    @Synchronized
    fun detect(source: Bitmap): List<Float> {
        cache[source]?.let { return it }
        if (source.isRecycled || minOf(source.width, source.height) < 40) return emptyList()
        val scale = minOf(1f, 640f / maxOf(source.width, source.height))
        val w = (source.width * scale).roundToInt() and -2
        val h = (source.height * scale).roundToInt()
        if (minOf(w, h) < 40) return emptyList()
        val regions = try {
            val small = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            try {
                Canvas(small).drawBitmap(source, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                val faces = arrayOfNulls<FaceDetector.Face>(4)
                val count = FaceDetector(w, h, faces.size).findFaces(small, faces)
                buildList<Float> {
                    val eyes = PointF()
                    for (index in 0 until count) {
                        val face = faces[index] ?: continue
                        if (face.confidence() < FaceDetector.Face.CONFIDENCE_THRESHOLD) continue
                        face.getMidPoint(eyes)
                        val distance = face.eyesDistance()
                        if (distance < 4f || !distance.isFinite()) continue
                        add(eyes.x / w)
                        add((eyes.y + .32f * distance) / h)
                        add(1.18f * distance / w)
                        add(1.54f * distance / h)
                    }
                }
            } finally {
                small.recycle()
            }
        } catch (_: RuntimeException) {
            emptyList()
        } catch (_: LinkageError) {
            emptyList()
        }
        cache[source] = regions
        return regions
    }
}

internal fun FortnoxParams.withPortraitRegions(regions: List<Float>): FortnoxParams =
    if (regions.isEmpty() || !isEffectActive(EffectToolItem.INFRARED)) this
    else copy(editorial = editorial.copy(portraitRegions = regions))
