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
@Config(sdk = [36], shadows = [AtomicRenameShadow::class])
class EditorStabilityTest {
    private fun photo() = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)

    @Test fun oldDraftWithoutToneRotationsKeepsItsOriginalSettings() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val vm = FortnoxViewModel()
        vm.applyPreset(requireNotNull(DraftLooks.resolve("afterglow_dahlia")))
        val expected = vm.history()
        DraftStore.write(app, "before_ranges", expected)
        val file = File(app.noBackupFilesDir, "edits/before_ranges.gz")
        val oldJson = java.util.zip.GZIPInputStream(file.inputStream()).bufferedReader().use {
            it.readText().replace("\"toneRotations\":{},", "")
        }
        assertFalse(oldJson.contains("toneRotations"))
        java.util.zip.GZIPOutputStream(file.outputStream()).bufferedWriter().use { it.write(oldJson) }
        vm.restore(requireNotNull(DraftStore.read(app, "before_ranges")))
        assertEquals(expected.current.params, vm.uiState.value.params)
        assertEquals("afterglow_dahlia", vm.uiState.value.activePresetId)
        assertTrue(vm.uiState.value.params.toneRotations.isEmpty())
    }

    @Test fun tonalRangesAreEditableInBothModesAndResetIndependently() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val vm = FortnoxViewModel()
        for (look in tonalLooks()) {
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            vm.applyFilterOrPreset(look)
            val color = vm.uiState.value.params
            assertEquals(look.params.toneRotations, color.toneRotations)
            assertTrue(color.requiresCompositePipeline())
            assertEquals(0f, color.bloomIntensity + color.halationIntensity, .001f)
            vm.updateToneRotation(HslColorBand.GREEN, false, -71f)
            vm.updateToneRotation(HslColorBand.GREEN, true, 115f)
            vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            val edited = vm.uiState.value.params
            assertEquals(ToneRotation(-71f, 115f), edited.toneRotations[HslColorBand.GREEN])
            assertTrue(edited.bloomIntensity + edited.halationIntensity > 0f)
            DraftStore.write(app, "ranges", vm.history())
            assertEquals(edited, requireNotNull(DraftStore.read(app, "ranges")).current.params)
            vm.resetHslBand(HslColorBand.GREEN)
            assertFalse(vm.uiState.value.params.isHslBandActive(HslColorBand.GREEN))
            assertTrue(vm.uiState.value.params.isHslBandActive(HslColorBand.BLUE))
            vm.resetHslMatrix()
            assertFalse(vm.uiState.value.params.hasHslAdjustments)
            vm.applyFilterOrPreset(vm.presets.first())
            assertTrue(vm.uiState.value.params.isCleanOriginalRender)
        }
    }

    @Test fun deletedLookDraftKeepsImageModesStrengthAndManualEdits() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        for (id in listOf("amber_prism_editorial", "nordic_pine_cabin", "prism_tide")) {
            val original = requireNotNull(DraftLooks.resolve(id))
            val vm = FortnoxViewModel()
            assertFalse(vm.presets.any { it.id == id })
            vm.applyPreset(original)
            vm.updateFilterIntensity(.6f)
            vm.updateExposure(.23f)
            vm.updateDevGamma(-.27f)
            vm.updateColorHeadYellowBlue(.43f)
            vm.updateGrainAmount(.37f)
            val project = vm.history()
            DraftStore.write(app, "removed", project)
            val restored = FortnoxViewModel()
            restored.restore(requireNotNull(DraftStore.read(app, "removed")))
            assertEquals(project.current.params, restored.uiState.value.params)
            assertEquals(id, restored.uiState.value.activePresetId)
            restored.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            assertEquals(0f, restored.uiState.value.params.bloomIntensity, .001f)
            DraftStore.write(app, "removed", restored.history())
            restored.restore(requireNotNull(DraftStore.read(app, "removed")))
            restored.updateFilterIntensity(.8f)
            restored.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            restored.updateFilterIntensity(.4f)
            val p = restored.uiState.value.params
            assertEquals(.4f, p.filterIntensity, .001f)
            assertEquals(original.params.bloomIntensity * .4f, p.bloomIntensity, .001f)
            assertEquals(.23f, p.exposure, .001f)
            assertEquals(-.27f, p.devGamma, .001f)
            assertEquals(.43f, p.colorHeadYellowBlue, .001f)
            assertEquals(.37f, p.grainAmount, .001f)
            assertEquals(original.params.spectralProfile, p.spectralProfile)
        }
    }

    @Test fun selectableChemistrySkipsStageButDraftRetainsExactRecipe() {
        val vm = FortnoxViewModel()
        val app = ApplicationProvider.getApplicationContext<Context>()
        vm.setDecodedPlate(photo(), "Legacy")
        vm.selectChannelShiftMode(ChannelShiftMode.STAGE_AURA)
        vm.updateChannelShiftIntensity(.63f)
        val original = vm.uiState.value.params
        DraftStore.write(app, "stage", vm.history())
        val restored = requireNotNull(DraftStore.read(app, "stage")).current.params
        assertEquals(original.normalizedForDirtyCheck(), restored)
        assertEquals(.48f, restored.filmChemistry, 0f)
        assertEquals(ChannelShiftMode.STAGE_AURA,
            ChannelShiftMode.fromChemistry(restored.filmChemistry, restored.channelShiftIntensity))
        CrossChemCategory.entries.forEach { category ->
            val modes = ChannelShiftMode.selectable(category)
            assertFalse(ChannelShiftMode.STAGE_AURA in modes)
            vm.selectCrossChemCategory(category)
            repeat(modes.size + 1) {
                vm.stepChannelShiftMode(1)
                assertTrue(vm.uiState.value.params.filmChemistry in modes.map { it.chemistryCode })
            }
        }
    }

    @Test fun timelineJumpPreservesRedoUntilNewEdit() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(photo(), "A")
        vm.updateExposure(.2f)
        vm.updateBrightness(.3f)
        vm.updateSaturation(1.3f)
        val last = vm.uiState.value.params
        assertEquals(listOf("Оригинал", "Экспозиция", "Яркость", "Насыщенность"), vm.historyLabels(vm.history()))
        vm.jumpToEdit(0)
        assertFalse(vm.uiState.value.canUndo)
        vm.jumpToEdit(3)
        assertEquals(last, vm.uiState.value.params)
        vm.jumpToEdit(1)
        vm.redoLastAction()
        assertEquals(.3f, vm.uiState.value.params.brightness, .001f)
        vm.updateContrast(.14f)
        assertFalse(vm.uiState.value.canRedo)
        repeat(40) { if (it % 2 == 0) vm.updateExposure(it / 50f) else vm.updateBrightness(it / 100f) }
        assertEquals(31, vm.history().steps.size)
    }

    @Test fun draftKeepsLayersCropLutAndTimelineAcrossReload() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val p = FortnoxParams(exposure = .4f, quarterTurns = 1, cropLeft = .2f,
            disabledEffects = setOf(EffectToolItem.BLOOM), zoom = 3f,
            editorial = EditorialEffectsParams(lab = LabSettings(mapOf(LabTool.INFRARED to LabTool.INFRARED.defaults))))
        val lut = com.example.gl.Lut3dData("test", "LUT", 2, rgbData = FloatArray(24) { it / 24f })
        val a = UndoHistoryEntry(p, FilterApplyMode.COLOR_ONLY, null, "bypass_raw", "bypass_raw",
            setOf("exposure"), lut)
        val project = EditProject(listOf(a, a.copy(params = p.copy(exposure = .7f))), 0)
        DraftStore.write(app, "test_image", project)
        val restored = requireNotNull(DraftStore.read(app, "test_image"))
        assertEquals(a.copy(params = p.normalizedForDirtyCheck()), restored.current)
        assertEquals(.7f, restored.steps.last().params.exposure, .001f)
        assertSame(restored.current.customLut, restored.steps.last().customLut)
        assertArrayEquals(lut.rgbData, restored.current.customLut!!.rgbData, .00001f)
        RecentPlatesStore.clearAll(app)
        assertNull(DraftStore.read(app, "test_image"))
    }

    @Test fun glowPrecisionRequiresCapabilityAndMemory() {
        val extension = listOf("GL_EXT_color_buffer_half_float")
        assertFalse(FortnoxGlRenderer.supportsFloatGlow(emptyList(), 512L shl 20))
        assertFalse(FortnoxGlRenderer.supportsFloatGlow(extension, 128L shl 20))
        assertTrue(FortnoxGlRenderer.supportsFloatGlow(extension, 256L shl 20))
    }

    @Test fun draftsSurviveRecentPhotoEviction() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        RecentPlatesStore.clearAll(app)
        val first = RecentPlatesStore.recordRecent(app, null, photo(), "Test", 120, 80).first()
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(photo(), "Test")
        vm.updateExposure(.3f)
        DraftStore.write(app, first.id, vm.history())
        repeat(12) { RecentPlatesStore.recordRecent(app, null, photo(), "Next", 120, 80) }
        val recent = RecentPlatesStore.loadRecent(app)
        assertTrue(recent.single { it.id == first.id }.hasDraft)
        assertEquals(10, recent.count { !it.hasDraft })
        assertEquals(vm.history(), DraftStore.read(app, first.id))
        RecentPlatesStore.clearAll(app)
    }

    @Test fun prismCatalogKeepsUniqueGradesInBothModes() {
        val grades = buildPrismPresets()
        assertEquals(mapOf(PresetCategory.EXPERIMENTAL to 2, PresetCategory.SLIDE_COLOR to 3,
            PresetCategory.CINE_FILM to 3), grades.groupingBy { it.category }.eachCount())
        val vm = FortnoxViewModel()
        for (grade in grades) {
            val profile = grade.params.spectralProfile
            assertTrue(profile in 238..247)
            assertEquals(1, vm.presets.count { it.id == grade.id || it.name == grade.name ||
                it.stockCode == grade.stockCode || it.params.spectralProfile == profile })
            vm.applyPreset(grade)
            for (mode in listOf(FilterApplyMode.COLOR_ONLY, FilterApplyMode.WITH_EFFECTS)) {
                vm.setFilterApplyMode(mode)
                val state = vm.uiState.value
                assertEquals(profile, state.params.spectralProfile)
                assertEquals(mode == FilterApplyMode.WITH_EFFECTS, state.params.hasActiveEffects)
                assertFalse(state.params.bypassFilmProfile)
                assertTrue(state.params.requiresCompositePipeline())
                assertTrue(grade in vm.visiblePresetsFor(state.copy(selectedPresetCategory = grade.category)))
            }
        }
    }

    @Test fun commonShaderExcludesOnlyLegacyProfileBranches() {
        val common = com.example.gl.FortnoxShaders.STANDARD_FRAG
        val full = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(common.length < full.length * .85)
        assertFalse(common.contains("uSpectralProfile == 83)"))
        assertTrue(full.contains("uSpectralProfile == 83)"))
        assertTrue(common.contains("uSpectralProfile >= 84"))
        assertTrue(common.contains("perceptualVibrance"))
        assertEquals(200, FortnoxPresetCatalog.presets.size)
        assertFalse(FortnoxPresetCatalog.presets.any { it.id == "solaris_copper_teal" })
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun autosaveRestoresOnReopeningRecentAfterViewModelReplacement() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        RecentPlatesStore.clearAll(app)
        val file = File.createTempFile("draft", ".png", app.cacheDir)
        file.outputStream().use { photo().compress(Bitmap.CompressFormat.PNG, 100, it) }
        fun awaitState(ready: () -> Boolean) {
            repeat(250) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (ready()) return
                Thread.sleep(20)
            }
            fail("Photo or autosave did not finish")
        }
        try {
            val vm = FortnoxViewModel()
            vm.ensureInitialPlateLoaded(app)
            vm.loadFromUri(app, Uri.fromFile(file))
            awaitState { vm.uiState.value.recentPlates.isNotEmpty() }
            vm.updateExposure(.35f)
            vm.updateBrightness(.1f)
            vm.undoLastAction()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofMillis(800))
            awaitState { vm.uiState.value.recentPlates.first().hasDraft }
            val second = FortnoxViewModel()
            second.ensureInitialPlateLoaded(app)
            second.openRecentPlate(app, vm.uiState.value.recentPlates.first())
            awaitState { second.uiState.value.bitmap != null }
            assertEquals(.35f, second.uiState.value.params.exposure, .001f)
            assertEquals(0f, second.uiState.value.params.brightness, .001f)
            assertTrue(second.uiState.value.canRedo)
            second.redoLastAction()
            assertEquals(.1f, second.uiState.value.params.brightness, .001f)
        } finally {
            file.delete()
            RecentPlatesStore.clearAll(app)
        }
    }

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

    @Test fun exportDimensionsFollowOriginalCropAndFrame() {
        val full = FortnoxUiState(imageWidth = 6000, imageHeight = 4000)
        assertEquals(6000, full.effectiveOutputWidth)
        assertEquals(4000, full.effectiveOutputHeight)
        val rotated = full.copy(params = FortnoxParams(quarterTurns = 1, cropBottom = .5f))
        assertEquals(4000, rotated.effectiveOutputWidth)
        assertEquals(3000, rotated.effectiveOutputHeight)
        val frame = GalleryFrameParams(colorMode = GalleryFrameColor.WHITE, galleryBottom = true)
        val framed = full.copy(params = full.params.copy(galleryFrame = frame))
        assertTrue(framed.effectiveOutputWidth > full.effectiveOutputWidth)
        assertTrue(framed.effectiveOutputHeight > full.effectiveOutputHeight)
    }

    @Test fun exportPreservesLongSideAbove4096() {
        val source = Bitmap.createBitmap(6017, 64, Bitmap.Config.ARGB_8888)
        val result = requireNotNull(FortnoxGlRenderer.renderFullResolutionExport(source, FortnoxParams()))
        assertEquals(6017, result.width)
        assertEquals(64, result.height)
        assertFalse(source.isRecycled)
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun exportOddCropMatchesReadoutWithoutMutatingSource() {
        val source = Bitmap.createBitmap(101, 83, Bitmap.Config.ARGB_8888)
        source.eraseColor(android.graphics.Color.RED)
        val params = FortnoxParams(cropLeft = .5f)
        val state = FortnoxUiState(imageWidth = 101, imageHeight = 83, params = params)
        val image = requireNotNull(FortnoxGlRenderer.renderFullResolutionExport(source, params))
        assertEquals(51, state.effectiveOutputWidth)
        assertEquals(state.effectiveOutputWidth, image.width)
        assertEquals(state.effectiveOutputHeight, image.height)
        assertEquals(android.graphics.Color.RED, image.getPixel(20, 20))
        assertFalse(source.isRecycled)
    }

    @Test fun exportLimitAppliesToFinalCanvasWithoutUpscaling() {
        val source = photo()
        fun render(params: FortnoxParams, limit: Int) =
            requireNotNull(FortnoxGlRenderer.renderFullResolutionExport(source, params, maxDimension = limit))
        val crop = FortnoxParams(cropRight = .5f, cropBottom = .5f)
        val small = render(crop, 90)
        assertEquals(60, small.width)
        assertEquals(40, small.height)
        val rotated = render(crop.copy(quarterTurns = 1), 48)
        assertEquals(32, rotated.width)
        assertEquals(48, rotated.height)
        val framed = render(crop.copy(galleryFrame = GalleryFrameParams(colorMode = GalleryFrameColor.WHITE)), 60)
        assertEquals(60, maxOf(framed.width, framed.height))
        assertFalse(source.isRecycled)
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

    @Test fun previewFailureRecoveryIsBoundedPerSelection() {
        val renderer = FortnoxGlRenderer()
        val delivery = com.example.gl.PreviewDelivery()
        renderer.submitPreview(null, FortnoxParams(spectralProfile = 190), null)
        val first = requireNotNull(renderer.latestPreview())
        assertTrue(delivery.retry(first))
        assertFalse(delivery.retry(first))
        assertTrue(delivery.failed)

        renderer.submitPreview(null, FortnoxParams(), null)
        val original = requireNotNull(renderer.latestPreview())
        assertFalse(renderer.isCurrent(first))
        assertTrue(delivery.retry(original))
        assertFalse(delivery.failed)
        delivery.reset()
        assertTrue(delivery.retry(original))
    }

    @Test fun previewLatestSelectionWinsAcrossTabsOriginalAndRepeatedTaps() {
        val vm = FortnoxViewModel()
        val renderer = FortnoxGlRenderer()
        val view = com.example.gl.FortnoxGlTextureView(ApplicationProvider.getApplicationContext(), renderer)
        fun sync() {
            val state = vm.uiState.value
            view.syncRenderState(null, state.params.forRendering(), state.customLut)
        }
        fun select(id: String): FortnoxGlRenderer.PreviewFrame {
            val preset = vm.presets.single { it.id == id }
            vm.selectPresetCategory(preset.category)
            vm.applyFilterOrPreset(preset)
            sync()
            val frame = requireNotNull(renderer.latestPreview())
            assertEquals(preset.params.spectralProfile, frame.params.spectralProfile)
            return frame
        }
        try {
            for (mode in FilterApplyMode.entries) {
                vm.setFilterApplyMode(mode)
                val first = select("glass_gilt")
                view.onPause()
                val pending = List(60) { i ->
                    select(listOf("cobalt_anamorphic_streak", "prism_walnut", "prism_corridor")[i % 3])
                }
                view.onResume()
                val latest = select("glass_gilt")
                assertFalse(renderer.isCurrent(first))
                assertTrue(pending.none(renderer::isCurrent))
                LabControlTab.entries.forEach { vm.selectTab(it); sync() }
                vm.selectTab(LabControlTab.FILTERS)
                sync()
                assertTrue(renderer.isCurrent(latest))
                val repeated = select("glass_gilt")
                assertEquals(1f, repeated.params.filterIntensity, .001f)
                assertTrue(renderer.isCurrent(latest))
                val raw = select("bypass_raw")
                assertTrue(raw.params.isCleanOriginalRender)
                assertFalse(renderer.isCurrent(repeated))
                assertTrue(renderer.isCurrent(raw))
            }
        } finally {
            view.shutdown()
        }
    }

    @Test fun formerNamesResolveToTheirOriginalIds() {
        val vm = FortnoxViewModel()
        for (id in listOf("glass_gilt", "lantern_salt", "district_pool", "prism_fern",
            "prism_walnut", "prism_corridor", "prism_platform")) {
            val preset = vm.presets.single { it.id == id }
            vm.updatePresetSearchQuery(requireNotNull(preset.previousName))
            assertTrue(preset in vm.visiblePresetsFor())
            assertEquals(1, vm.presets.count { it.name == preset.name })
        }
    }

    @Test fun previewAcceptsClearingAndRevertingTheLastFrameWithoutReplayingOldLuts() {
        val renderer = FortnoxGlRenderer()
        val params = FortnoxParams()
        val plate = photo()
        val lut = Lut3dEngine.parseCubeLut(("LUT_3D_SIZE 2\n" + "0 1 0\n".repeat(8)).byteInputStream()).getOrThrow()
        assertTrue(renderer.submitPreview(plate, params, null))
        assertTrue(renderer.submitPreview(plate, params, lut))
        val first = renderer.latestPreview()
        assertTrue(renderer.submitPreview(plate, params, lut.copy(domainMaxR = .8f)))
        assertFalse(renderer.isCurrent(first))
        assertTrue(renderer.submitPreview(plate, params, null))
        assertFalse(renderer.submitPreview(plate, params, null))
        assertTrue(renderer.submitPreview(null, params, null))
    }
}
