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
        input.recycle()
    }

    private fun Bitmap.pixels() = IntArray(width * height).also {
        getPixels(it, 0, width, 0, 0, width, height)
    }
}
