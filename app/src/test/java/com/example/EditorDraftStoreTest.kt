package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.gl.Lut3dData
import com.example.io.EditorDraft
import com.example.io.EditorDraftStore
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EditorDraftStoreTest {
    @Test
    fun restoresOriginalBytesAndFullEditAfterSourceDisappears() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = File.createTempFile("draft-source", ".dng", context.cacheDir)
        val originalBytes = byteArrayOf(1, 4, 9)
        source.writeBytes(originalBytes)
        val params = FortnoxParams(exposure = 0.4f, cropLeft = 0.15f, flipHorizontal = true)
        val draft = EditorDraft(
            source = Uri.fromFile(source).toString(),
            name = "RAW",
            params = params,
            presetId = "stock",
            filterId = "stock",
            exportFormat = ExportQualityPreset.PNG_LOSSLESS,
            raw = true
        )
        val lut = Lut3dData(
            id = "draft-lut",
            title = "Example",
            size = 2,
            domainMinR = -0.5f,
            rgbData = FloatArray(24) { it / 24f }
        )

        EditorDraftStore(context).write(draft, lut)
        source.delete()

        val reopened = EditorDraftStore(context)
        val saved = requireNotNull(reopened.read())
        assertEquals(draft, saved.copy(cachedSource = null, cachedLut = null))
        val restoredSource = reopened.source(saved)
        assertNotEquals(draft.source, restoredSource.toString())
        assertArrayEquals(originalBytes, File(requireNotNull(restoredSource.path)).readBytes())

        val restoredLut = requireNotNull(reopened.readLut(saved))
        assertEquals(lut, restoredLut)
        assertArrayEquals(lut.rgbData, restoredLut.rgbData, 0f)
    }
}
