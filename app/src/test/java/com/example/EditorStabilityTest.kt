package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.gl.FortnoxGlRenderer
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameParams
import com.example.gl.Lut3dEngine
import com.example.io.RecentPlatesStore
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditorStabilityTest {
    private fun photo() = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)

    @Test fun historyRestoresBothModesAndIgnoresDuplicateSliderEvents() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(photo(), "A")
        vm.applyFilterOrPreset(vm.presets.first { it.id == "kodak_portra_400" })
        val full = vm.uiState.value
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        val color = vm.uiState.value
        vm.undoLastAction()
        assertEquals(full.filterApplyMode, vm.uiState.value.filterApplyMode)
        assertEquals(full.params, vm.uiState.value.params)
        vm.updateFilterIntensity(full.params.filterIntensity)
        vm.updateExposure(full.params.exposure)
        assertTrue(vm.uiState.value.canRedo)
        vm.redoLastAction()
        assertEquals(color.params, vm.uiState.value.params)
        assertEquals(color.filterApplyMode, vm.uiState.value.filterApplyMode)
        vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        vm.undoLastAction()
        assertEquals(color.filterApplyMode, vm.uiState.value.filterApplyMode)
        assertEquals(color.params, vm.uiState.value.params)
    }

    @Test fun exportOnlyMarksTheCapturedLookOnTheSamePlate() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(photo(), "A")
        vm.updateExposure(0.4f)
        vm.updateGrainAmount(0.55f)
        vm.toggleAppliedEffect(EffectToolItem.GRAIN)
        val captured = vm.uiState.value
        assertFalse(captured.withSavedLook(captured).hasUnsavedChanges)
        vm.updateExposure(0.6f)
        assertTrue(vm.uiState.value.withSavedLook(captured).hasUnsavedChanges)
        vm.setDecodedPlate(captured.bitmap!!, "B")
        val other = vm.uiState.value
        assertSame(other, other.withSavedLook(captured))
        assertFalse(other.hasUnsavedChanges)
    }

    @Test fun resetAfterClosingCropDoesNotLeaveAnInvisibleCropOverlay() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(photo(), "A")
        vm.selectTab(LabControlTab.GEOMETRY)
        vm.beginGeometrySession()
        vm.updateStraightenDegrees(4f)
        vm.confirmGeometryCrop()
        vm.resetAllParameters()
        vm.onTransformGesture(2f, 0f, 0f)
        assertEquals(2f, vm.uiState.value.params.zoom, 0f)
        assertFalse(vm.uiState.value.params.isGeometryEditActive)
    }

    @Test fun reopeningCachedPlateKeepsOriginalIdentityAndClearRemovesOrphans() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = photo()
        val original = Uri.parse("content://gallery/original")
        val first = RecentPlatesStore.recordRecent(context, original, bitmap, "A", 120, 80).first()
        val cache = RecentPlatesStore.cachedUri(context, first)!!
        val again = RecentPlatesStore.recordRecent(context, cache, bitmap, "cache", 120, 80, first.id)
        assertEquals(first.id, again.single().id)
        assertEquals(original.toString(), again.single().sourceUriString)
        File(first.thumbPath).delete()
        RecentPlatesStore.clearAll(context)
        assertFalse(File(first.cachedPlatePath!!).exists())
    }

    @Test fun cpuFallbackDoesNotSilentlyDiscardGrading() {
        val source = photo()
        val plain = FortnoxParams(galleryFrame = GalleryFrameParams(colorMode = GalleryFrameColor.WHITE))
        val matte = FortnoxGlRenderer.renderFullResolutionExport(source, plain)
        assertNotNull(matte)
        assertTrue(matte!!.width > source.width)
        assertNull(FortnoxGlRenderer.renderFullResolutionExport(source, plain.copy(exposure = 0.4f)))
        assertNull(FortnoxGlRenderer.renderFullResolutionExport(source, plain.copy(straightenDegrees = 10f)))
    }

    @Test fun cubeRoundTripIsBoundedAndPreservesTitlesAndPrecision() {
        val values = FloatArray(33 * 33 * 33 * 3) { (it % 777) / 776f }
        val bytes = ByteArrayOutputStream()
        Lut3dEngine.writeCubeFile(bytes, "Сад #2", 33, values)
        val restored = Lut3dEngine.parseCubeLut(bytes.toByteArray().inputStream()).getOrThrow()
        assertEquals("Сад #2", restored.title)
        assertArrayEquals(values, restored.rgbData, 0.000001f)
        val data = "0 1 0\n".repeat(8)
        fun parse(s: String) = Lut3dEngine.parseCubeLut(s.byteInputStream())
        assertTrue(parse("\uFEFFLUT_3D_SIZE 2\n$data").isSuccess)
        assertTrue(parse("LUT_3D_SIZE 2\n$data$data").isFailure)
        assertTrue(parse("LUT_3D_SIZE 2\nDOMAIN_MIN 1 0 0\n$data").isFailure)
        assertTrue(parse("LUT_3D_SIZE 2\n1e999 0 1\n" + "1 1 1\n".repeat(7)).isFailure)
        assertTrue(parse("LUT_1D_SIZE 2\nLUT_3D_SIZE 2\n$data").isFailure)
    }

    @Test fun replacingAnImageDoesNotImportThePreviousLut() {
        val vm = FortnoxViewModel()
        val app = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("test", ".cube", app.cacheDir)
        try {
            file.writeText("LUT_3D_SIZE 2\n" + "0 1 0\n".repeat(8))
            vm.setDecodedPlate(photo(), "A")
            vm.importCubeLutFromUri(app, Uri.fromFile(file))
            vm.setDecodedPlate(photo(), "B")
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertNull(vm.uiState.value.customLut)
            assertFalse(vm.uiState.value.canUndo)
        } finally {
            file.delete()
        }
    }

    @Test fun previewAcceptsClearingAndRevertingTheLastFrameWithoutReplayingOldLuts() {
        val renderer = FortnoxGlRenderer()
        val params = FortnoxParams()
        val plate = photo()
        val lut = Lut3dEngine.parseCubeLut(("LUT_3D_SIZE 2\n" + "0 1 0\n".repeat(8)).byteInputStream()).getOrThrow()
        assertTrue(renderer.submitPreview(plate, params, null))
        assertTrue(renderer.submitPreview(plate, params, lut))
        assertTrue(renderer.submitPreview(plate, params, null))
        assertFalse(renderer.submitPreview(plate, params, null))
        assertTrue(renderer.submitPreview(null, params, null))
    }
}
