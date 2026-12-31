package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.gl.Lut3dData
import com.example.io.RecentPlatesStore
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [AtomicRenameShadow::class])
class SeriesTest {
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private val blank = blankProject()
    private val source = blank.current.copy(
        params = FortnoxParams(
            brightness = .23f, exposure = .65f, warmthShift = -.4f, tintShift = .5f,
            cropLeft = .2f, quarterTurns = 1, spotlightX = .15f, spotlightIntensity = .6f,
            grainAmount = .7f, saturation = 1.2f, curveRedBlack = .15f,
            bloomIntensity = .5f, chromaticAberration = .3f, filterIntensity = .72f,
            editorial = EditorialEffectsParams(grainChroma = .3f, customLutIntensity = .4f),
            disabledEffects = setOf(EffectToolItem.GRAIN, EffectToolItem.GLASS)
        ),
        customLut = Lut3dData("series", "Table", 2, rgbData = FloatArray(24))
    )

    @Test fun transferIsSelectiveAndProtectsLocalAdjustments() {
        val local = FortnoxParams(exposure = -.2f, warmthShift = .15f, cropLeft = .1f,
            spotlightX = .39f, spotlightIntensity = .2f, quarterTurns = 2)
        val target = EditProject(listOf(blank.current.copy(params = local)), 0)
        val applied = target.transferred(source, TransferGroup.defaults)
        assertEquals(1, applied.index)
        assertEquals(local, applied.steps.first().params)
        assertEquals(source.params.copy(exposure = local.exposure, warmthShift = local.warmthShift, tintShift = local.tintShift,
            cropLeft = local.cropLeft, quarterTurns = local.quarterTurns, spotlightX = local.spotlightX,
            spotlightIntensity = local.spotlightIntensity), applied.current.params)
        assertEquals(source.customLut, applied.current.customLut)
        assertEquals(source, target.transferred(source, TransferGroup.entries.toSet()).current)
        assertEquals(target, target.transferred(source, emptySet()))
        val grain = target.transferred(source, setOf(TransferGroup.GRAIN)).current
        assertNull(grain.customLut)
        assertEquals(local.copy(grainAmount = .7f, editorial = local.editorial.copy(grainChroma = .3f),
            disabledEffects = setOf(EffectToolItem.GRAIN)), grain.params)
        val look = target.transferred(source, setOf(TransferGroup.LOOK)).current
        assertEquals(local.copy(filterIntensity = .72f, editorial = local.editorial.copy(customLutIntensity = .4f)), look.params)
        assertEquals(source.customLut, look.customLut)
    }

    @Test fun syncUndoKeepsRedoAndLaterEditsAndRollsBackFailedWrite() {
        RecentPlatesStore.clearAll(app)
        val before = EditProject(listOf(blank.current, source.copy(customLut = null)), 0)
        DraftStore.write(app, "a", before)
        SeriesUndo.sync(app, "set", listOf("a", "b", "c"), source, TransferGroup.defaults) {}
        assertEquals(source.customLut, DraftStore.read(app, "b")!!.current.customLut)
        DraftStore.write(app, "b", before)
        assertEquals(setOf("a", "c"), SeriesUndo.undo(app, "set"))
        assertEquals(before, DraftStore.read(app, "a"))
        assertEquals(before, DraftStore.read(app, "b"))
        assertNull(DraftStore.read(app, "c"))
        assertThrows(IllegalStateException::class.java) {
            SeriesUndo.sync(app, "set", listOf("a", "b"), source, TransferGroup.defaults) { error("interrupted") }
        }
        assertEquals(before, DraftStore.read(app, "a"))
        assertFalse(SeriesUndo.available(app, "set"))
    }

    @Test fun batchStopsBetweenFilesAndRetriesOnlyFailures() = runBlocking {
        val ids = listOf("a", "b", "c", "d", "e", "f")
        val done = mutableListOf<Int>()
        val visited = mutableListOf<String>()
        val result = runBatch(ids, { done.size == 4 }, { done.add(it) }) {
            visited.add(it)
            if (it == "b") error("decode")
            it != "d"
        }
        assertEquals(listOf(1,2,3,4), done)
        assertEquals(listOf("e","f"), result.remaining)
        assertEquals(listOf("b","d"), result.failed)
        assertEquals(2, result.saved)
        val retry = runBatch(result.failed, { false }, {}) { visited.add(it) }
        assertEquals(2, retry.saved)
        assertEquals(listOf("a","b","c","d","b","d"), visited)
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun publishesSuccessfulBatchFilesAndRemovesBrokenPendingItem() {
        RecentPlatesStore.clearAll(app)
        val exported = mutableListOf<File>()
        var attempts = 0
        val provider = object : android.content.ContentProvider() {
            override fun onCreate() = true
            override fun getType(uri: Uri) = "image/jpeg"
            override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
                               selectionArgs: Array<out String>?, sortOrder: String?): android.database.Cursor? = null
            override fun insert(uri: Uri, values: android.content.ContentValues?): Uri {
                assertEquals("image/jpeg", values?.getAsString(android.provider.MediaStore.Images.Media.MIME_TYPE))
                val file = File.createTempFile("export", ".jpg", app.cacheDir)
                exported.add(file)
                return android.content.ContentUris.withAppendedId(uri, exported.size.toLong())
            }
            override fun openFile(uri: Uri, mode: String): android.os.ParcelFileDescriptor {
                if (++attempts == 2) throw java.io.FileNotFoundException()
                return android.os.ParcelFileDescriptor.open(exported.last(), android.os.ParcelFileDescriptor.MODE_WRITE_ONLY)
            }
            override fun update(uri: Uri, values: android.content.ContentValues?, selection: String?,
                                selectionArgs: Array<out String>?) = 1
            override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
                exported.last().delete()
                return 1
            }
        }
        provider.attachInfo(app, android.content.pm.ProviderInfo().apply { authority = "media" })
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal("media", provider)
        val originals = List(6) { i ->
            File.createTempFile("source$i", ".jpg", app.cacheDir).also { file ->
                file.outputStream().use { Bitmap.createBitmap(if (i == 0) 5101 else 60 + i, 80, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.JPEG, 95, it) }
            }
        }
        try {
            val vm = FortnoxViewModel()
            vm.ensureInitialPlateLoaded(app)
            vm.importPhotos(app, originals.map(Uri::fromFile))
            await { vm.series.value.frames.size == 6 }
            val ids = vm.series.value.frames.map { it.id }
            vm.exportSeries(app, ids.toSet())
            await { vm.series.value.result != null && !vm.series.value.busy }
            val partial = vm.series.value.result!!
            assertEquals(5, partial.saved)
            assertEquals(listOf(ids[1]), partial.failed)
            assertFalse(exported[1].exists())
            vm.exportSeries(app, partial.failed.toSet())
            await { !vm.series.value.busy }
            assertEquals(6, vm.series.value.result!!.saved)
            assertTrue(vm.series.value.result!!.failed.isEmpty())
            assertEquals(7, attempts)
            val widths = exported.filter { it.exists() }.map {
                val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(it.path, options)
                assertEquals("image/jpeg", options.outMimeType)
                val exif = ExifInterface(it.path)
                assertEquals(ExifInterface.ORIENTATION_NORMAL, exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
                assertEquals(1, exif.getAttributeInt(ExifInterface.TAG_COLOR_SPACE, 0))
                assertEquals(options.outWidth, exif.getAttributeInt(ExifInterface.TAG_PIXEL_X_DIMENSION, 0))
                assertEquals(options.outHeight, exif.getAttributeInt(ExifInterface.TAG_PIXEL_Y_DIMENSION, 0))
                options.outWidth
            }
            assertTrue(5101 in widths)
            vm.dismissResult()
            vm.savePhoto(app)
            vm.savePhoto(app)
            await { !vm.uiState.value.isSavingPhoto }
            assertEquals(8, attempts)
            assertEquals("Фото сохранено", vm.uiState.value.statusBannerMessage)
            assertEquals(5101, android.graphics.BitmapFactory.decodeFile(exported.last().path).width)
            assertTrue(vm.uiState.value.bitmap!!.width < 5101)
            vm.series.value.frames.forEachIndexed { i, frame ->
                assertArrayEquals(originals[i].readBytes(), File(frame.cachedPlatePath!!).readBytes())
            }
            val uri = requireNotNull(vm.uiState.value.sourceUri)
            assertTrue(File(requireNotNull(uri.path)).delete())
            vm.savePhoto(app)
            await { !vm.uiState.value.isSavingPhoto }
            assertEquals(8, attempts)
            assertTrue(vm.uiState.value.statusBannerMessage.orEmpty().contains("Не удалось"))

        } finally {
            (originals + exported).forEach { it.delete() }
            RecentPlatesStore.clearAll(app)
        }
    }

    private fun await(condition: () -> Boolean) {
        repeat(500) {
            ShadowLooper.idleMainLooper()
            if (condition()) return
            Thread.sleep(15)
        }
        fail("Series operation timed out")
    }

    @Test fun multiImportSwitchRestartSyncAndIndependentHistory() {
        RecentPlatesStore.clearAll(app)
        // Empty bitmap fixtures exercise storage and navigation only, never grading or rendering.
        val files = List(12) { i ->
            File.createTempFile("frame$i", ".jpg", app.cacheDir).also { file ->
                file.outputStream().use { Bitmap.createBitmap(120 + i, 80, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.JPEG, 98, it) }
            }
        }
        try {
            val vm = FortnoxViewModel()
            vm.ensureInitialPlateLoaded(app)
            vm.importPhotos(app, files.map(Uri::fromFile))
            await { vm.series.value.frames.size == 12 }
            val frames = vm.series.value.frames
            frames.forEachIndexed { i, frame ->
                assertArrayEquals(files[i].readBytes(), File(frame.cachedPlatePath!!).readBytes())
            }
            vm.updateExposure(.35f)
            vm.updateBrightness(.1f)
            for (i in 1..5) vm.openRecentPlate(app, frames[i])
            await { vm.series.value.active == frames[5].id }
            assertEquals(0f, vm.uiState.value.params.exposure)
            vm.updateExposure(-.25f)
            vm.updateBrightness(.2f)
            vm.undoLastAction()
            vm.openRecentPlate(app, frames[0])
            await { vm.series.value.active == frames[0].id }
            assertEquals(.35f, vm.uiState.value.params.exposure)
            vm.syncFrames(app, setOf(frames[0].id, frames[5].id), TransferGroup.defaults)
            await { vm.series.value.canUndo && !vm.series.value.busy }
            assertNull(DraftStore.read(app, frames[3].id))
            vm.openRecentPlate(app, frames[5])
            await { vm.series.value.active == frames[5].id }
            assertEquals(-.25f, vm.uiState.value.params.exposure)
            assertEquals(.1f, vm.uiState.value.params.brightness)
            vm.selectTab(LabControlTab.COLOR)
            vm.flushDraft(app)
            val restored = FortnoxViewModel()
            restored.ensureInitialPlateLoaded(app)
            await { restored.series.value.active == frames[5].id }
            assertTrue(restored.series.value.canUndo)
            restored.undoSync(app)
            await { !restored.series.value.busy }
            assertEquals(0f, restored.uiState.value.params.brightness)
            assertTrue(restored.uiState.value.canRedo)
            restored.redoLastAction()
            assertEquals(.2f, restored.uiState.value.params.brightness)
            assertEquals(.1f, DraftStore.read(app, frames.first().id)!!.current.params.brightness)
        } finally {
            files.forEach { it.delete() }
            RecentPlatesStore.clearAll(app)
        }
    }
}
