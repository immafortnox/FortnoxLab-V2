package com.example

import com.example.io.ScanlineJpeg
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO
import org.junit.Assert.*
import org.junit.Test

class ScanlineJpegTest {
    @Test fun oddSizeKeepsDetailAcrossStrips() {
        val width = 5101
        val height = 303
        val output = ByteArrayOutputStream()
        val writer = ScanlineJpeg(output, width, height)
        val pixels = java.util.Random(77).ints(width.toLong() * height).toArray()
        for (y in 0 until height step 128) {
            val rows = minOf(height - y, 128)
            writer.writeRows(pixels.copyOfRange(y * width, (y + rows) * width), rows)
        }
        writer.finish()
        val decoded = ImageIO.read(output.toByteArray().inputStream())
        assertEquals(width, decoded.width)
        assertEquals(height, decoded.height)
        var error = 0L
        pixels.forEachIndexed { i, pixel ->
            val other = decoded.getRGB(i % width, i / width)
            for (s in 0..16 step 8) {
                val delta = kotlin.math.abs(((pixel shr s) and 255) - ((other shr s) and 255))
                assertTrue(delta <= 6)
                error += delta
            }
        }
        assertTrue(error < pixels.size * 3L)
    }

    @Test(expected = IOException::class) fun cancelledScanCannotBePublished() {
        val writer = ScanlineJpeg(ByteArrayOutputStream(), 17, 19)
        writer.writeRows(IntArray(17 * 8), 8)
        writer.finish()
    }
}
