package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gl.FortnoxGlRenderer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class TiledExportTest {
    @Test fun spatialPassesAreContinuousAcrossOddTileEdges() {
        val input = InstrumentationRegistry.getInstrumentation().context.assets.open("frame.jpg").use {
            requireNotNull(BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 }))
        }
        val params = FortnoxParams(bloomIntensity = .5f, denoise = .4f, exposure = .15f)
        fun render(limit: Int): IntArray {
            val out = requireNotNull(FortnoxGlRenderer.renderFullResolutionExport(input, params, tileLimit = limit))
            assertEquals(input.width, out.width)
            assertEquals(input.height, out.height)
            return out.pixels().also { out.recycle() }
        }
        val reference = render(2048)
        val tiled = render(127)
        val raw = input.pixels()
        assertTrue(raw.indices.count { raw[it] != reference[it] } > raw.size / 4)
        assertTrue(reference.toSet().size > 1000)
        var error = 0L
        for (i in tiled.indices) {
            for (shift in 0..16 step 8) {
                val delta = abs(((reference[i] ushr shift) and 255) - ((tiled[i] ushr shift) and 255))
                if (delta > 3) fail("Tile mismatch at ${i % input.width},${i / input.width}: $delta")
                error += delta
            }
        }
        assertTrue(error.toDouble() / (3 * tiled.size) < .1)
        // Decode the published scan, including the partial last strip and
        // boundaries crossing both the JPEG 8x8 grid and the GPU tile grid.
        val bytes = java.io.ByteArrayOutputStream()
        val encoder = com.example.io.ScanlineJpeg(bytes, input.width, input.height)
        FortnoxGlRenderer.streamExport(input, null, params, null, encoder, { false }, 127)
        val jpeg = requireNotNull(BitmapFactory.decodeByteArray(bytes.toByteArray(), 0, bytes.size()))
        assertEquals(input.width, jpeg.width)
        assertEquals(input.height, jpeg.height)
        val decoded = jpeg.pixels()
        var jpegError = 0L
        for (i in decoded.indices) for (shift in 0..16 step 8) {
            val delta = abs(((reference[i] ushr shift) and 255) - ((decoded[i] ushr shift) and 255))
            if (delta > 8) fail("JPEG discontinuity at ${i % input.width},${i / input.width}: $delta")
            jpegError += delta
        }
        assertTrue(jpegError.toDouble() / (3 * decoded.size) < 1.2)
        jpeg.recycle()

        // The band uploader must sample the original at full coordinates even
        // when the in-memory UI preview has a different resolution.
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val file = java.io.File.createTempFile("bands", ".png", app.cacheDir)
        val preview = Bitmap.createScaledBitmap(input, 40, 30, true)
        try {
            file.outputStream().use { check(input.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            val streamed = java.io.ByteArrayOutputStream()
            val source = com.example.io.SourceRegions.open(app, android.net.Uri.fromFile(file), input.width, input.height)
            requireNotNull(source).use {
                val writer = com.example.io.ScanlineJpeg(streamed, input.width, input.height)
                FortnoxGlRenderer.streamExport(preview, it, params, null, writer, { false }, 127)
            }
            assertArrayEquals(bytes.toByteArray(), streamed.toByteArray())
        } finally {
            file.delete()
            preview.recycle()
            input.recycle()
        }
    }

    private fun Bitmap.pixels() = IntArray(width * height).also {
        getPixels(it, 0, width, 0, 0, width, height)
    }
}
