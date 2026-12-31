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

/** Only orientation-normal sources can be streamed in encoded row order. */
internal class SourceRegions private constructor(
    private val decoder: BitmapRegionDecoder, val width: Int, val height: Int
) : Closeable {
    companion object {
        fun open(context: Context, uri: Uri, w: Int, h: Int): SourceRegions? {
            if (ImageIoManager.isRawMimeOrExtension(context, uri)) return null
            val resolver = context.contentResolver
            return try {
                val orientation = resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
                }
                if (orientation != 1) return null
                val decoder = resolver.openInputStream(uri)?.use {
                    if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(it)
                    else @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(it, false)
                } ?: return null
                if (decoder.width == w && decoder.height == h) SourceRegions(decoder, w, h)
                else { decoder.recycle(); null }
            } catch (_: Exception) {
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
            val bounds = Rect(0, y, width, minOf(height, y + 128))
            val band = checkNotNull(decoder.decodeRegion(bounds, options))
            try {
                check(band.width == width && band.height == bounds.height())
                consume(y, band)
            } finally {
                band.recycle()
            }
        }
    }

    override fun close() = decoder.recycle()
}
