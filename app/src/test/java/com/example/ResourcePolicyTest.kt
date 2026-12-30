package com.example

import android.graphics.Bitmap
import com.example.io.ImageIoManager
import com.example.io.PerspectiveAnalyzer
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResourcePolicyTest {
    @Test fun previewBudgetHonorsBothHeapAndLowRamFlag() {
        val mb = 1024L * 1024
        assertEquals(1280, ImageIoManager.previewLimit(512 * mb, true))
        assertEquals(1280, ImageIoManager.previewLimit(128 * mb, false))
        assertEquals(1600, ImageIoManager.previewLimit(192 * mb, false))
        assertEquals(1920, ImageIoManager.previewLimit(256 * mb, false))
    }

    @Test fun cancelledGeometryStopsScanningWithoutOwningInput() {
        val source = Bitmap.createBitmap(960, 640, Bitmap.Config.ARGB_8888)
        var checks = 0
        try {
            PerspectiveAnalyzer.analyze(source, checkpoint = {
                if (++checks == 3) throw CancellationException()
            })
            fail("Obsolete geometry completed")
        } catch (_: CancellationException) {
            assertEquals(3, checks)
            assertFalse(source.isRecycled)
        } finally {
            source.recycle()
        }
    }
}
