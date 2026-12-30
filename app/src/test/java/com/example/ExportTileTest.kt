package com.example

import com.example.gl.forEachExportTile
import org.junit.Assert.*
import org.junit.Test

class ExportTileTest {
    @Test fun oddCropCoversEveryPixelOnceWithGlobalSampleCenters() {
        val w = 5101
        val h = 301
        val visited = BooleanArray(w * h)
        forEachExportTile(w, h, 127) { tile ->
            assertTrue(tile.width in 1..127 && tile.height in 1..127)
            for (y in 0 until tile.height) for (x in 0 until tile.width) {
                val i = (tile.top + y) * w + tile.left + x
                assertFalse(visited[i])
                visited[i] = true
                val u = ((2f * (x + .5f) / tile.width - 1 - tile.offsetX) / tile.scaleX + 1) * w / 2
                val v = ((2f * (y + .5f) / tile.height - 1 - tile.offsetY) / tile.scaleY + 1) * h / 2
                assertEquals(tile.left + x + .5f, u, .002f)
                assertEquals(tile.top + y + .5f, v, .002f)
            }
        }
        assertTrue(visited.all { it })
    }
}
