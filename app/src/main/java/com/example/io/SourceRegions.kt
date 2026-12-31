package com.example.io

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.ColorSpace
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.Closeable

/** Read horizontal output strips in display order, including rotated portraits. */
internal class SourceRegions private constructor(
    private val decoder: BitmapRegionDecoder, private val orientation: Int, val width: Int, val height: Int
) : Closeable {
    companion object {
        fun open(context: Context, uri: Uri, w: Int, h: Int): SourceRegions? {
            if (ImageIoManager.isRawMimeOrExtension(context, uri)) return null
            val resolver = context.contentResolver
            return try {
                val tag = resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
                } ?: return null
                // ExifInterface can synthesize ORIENTATION_UNDEFINED for files
                // without metadata. Display these in encoded order like ImageDecoder.
                val orientation = when (tag) {
                    ExifInterface.ORIENTATION_UNDEFINED -> ExifInterface.ORIENTATION_NORMAL
                    in 1..8 -> tag
                    else -> return null
                }
                val decoder = resolver.openInputStream(uri)?.use {
                    if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(it)
                    else @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(it, false)
                } ?: return null
                val swapped = orientation >= 5
                if (decoder.width == (if (swapped) h else w) && decoder.height == (if (swapped) w else h))
                    SourceRegions(decoder, orientation, w, h)
                else { decoder.recycle(); null }
            } catch (error: Exception) {
                android.util.Log.w("SourceRegions", "No region decoder for source", error)
                null
            }
        }
    }

    fun forEachBand(cancelled: () -> Boolean, consume: (Int, Bitmap) -> Unit) {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            if (Build.VERSION.SDK_INT >= 26) inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        }
        for (y in 0 until height step 128) {
            check(!cancelled())
            val end = minOf(height, y + 128)
            val reversed = orientation == 3 || orientation == 4 || orientation == 7 || orientation == 8
            val startRow = if (reversed) height - end else y
            val endRow = if (reversed) height - y else end
            // Decode extra MCU rows to keep chroma upsampling continuous across region edges.
            val lo = maxOf(0, startRow - 16) / 16 * 16
            val hi = minOf(height, (endRow + 31) / 16 * 16)
            val bounds = if (orientation >= 5) Rect(lo, 0, hi, width) else Rect(0, lo, width, hi)
            val raw = checkNotNull(decoder.decodeRegion(bounds, options))
            try {
                val oriented = ImageIoManager.applyExifOrientation(raw, orientation, strict = true)
                try {
                    check(oriented.width == width && oriented.height == hi - lo)
                    val top = if (reversed) hi - endRow else startRow - lo
                    val band = Bitmap.createBitmap(oriented, 0, top, width, end - y)
                    try { consume(y, band) } finally { if (band !== oriented) band.recycle() }
                } finally { if (oriented !== raw) oriented.recycle() }
            } finally { if (!raw.isRecycled) raw.recycle() }
        }
    }

    override fun close() = decoder.recycle()
}
