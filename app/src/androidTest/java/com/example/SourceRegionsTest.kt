package com.example

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.io.SourceRegions
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourceRegionsTest {
    @Test fun originalRowsAcrossExifAndStripBoundaries() {
        val device = InstrumentationRegistry.getInstrumentation()
        val app = device.targetContext
        val file = File.createTempFile("orientation", ".jpg", app.cacheDir)
        try {
            device.context.assets.open("frame.jpg").use { src -> file.outputStream().use { src.copyTo(it) } }
            val input = requireNotNull(BitmapFactory.decodeFile(file.path))
            val w = input.width
            val h = input.height
            val pixels = IntArray(w*h)
            input.getPixels(pixels, 0, w, 0, 0, w, h)
            input.recycle()
            for (orientation in 1..8) {
                ExifInterface(file).apply {
                    setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                    saveAttributes()
                }
                val width = if (orientation < 5) w else h
                val height = if (orientation < 5) h else w
                var next = 0
                requireNotNull(SourceRegions.open(app, Uri.fromFile(file), width, height)).use { source ->
                    val strip = IntArray(128 * width)
                    source.forEachBand({ false }) { start, band ->
                        assertEquals(next, start)
                        assertTrue(band.height in 1..128)
                        band.getPixels(strip, 0, width, 0, 0, width, band.height)
                        for (row in 0 until band.height) for (x in 0 until width) {
                            val y = row + start
                            val sx = when (orientation) {
                                2, 3 -> w-1-x
                                5, 6 -> y
                                7, 8 -> w-1-y
                                else -> x
                            }
                            val sy = when (orientation) {
                                3, 4 -> h-1-y
                                5, 8 -> x
                                6, 7 -> h-1-x
                                else -> y
                            }
                            if (pixels[sy*w+sx] != strip[row*width+x]) fail("EXIF $orientation at $x,$y")
                        }
                        next += band.height
                    }
                }
                assertEquals(height, next)
            }
        } finally { file.delete() }
    }
}
