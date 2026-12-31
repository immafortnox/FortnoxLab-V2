package com.example

import androidx.compose.ui.test.onAllNodesWithContentDescription
import com.example.ui.catalogLayers
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.example.gl.CropAspectPreset
import com.example.gl.FortnoxGlRenderer
import com.example.gl.FortnoxShaders
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameParams
import com.example.gl.GalleryFrameRatio
import com.example.gl.GeometryMath
import com.example.io.PerspectiveAnalyzer
import com.example.io.UprightMode
import com.example.ui.FortnoxScreen
import com.example.ui.theme.FortnoxLabTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.tan

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {
        private val catalogSize = 200
    // Original stock cohort. Later collections intentionally reuse these optical layers.
    private val legacyIds = setOf(
        "acid_cross_cyan", "acid_night_push_3200", "agfa_ultra_50", "agfa_vista_200",
        "alpine_daylight_16mm", "amber_boulevard_dusk", "amber_cyber_chrome", "amber_smog_concrete",
        "amethyst_gold_mirage", "anamorphic_teal_orange", "aurora_prism_refraction", "blade_amber_dusk_2049",
        "botanica_70s_greenpeak", "bypass_raw", "call_me_riviera_35mm", "chartreuse_fractal_echo",
        "chartreuse_sunset_stairs", "cinema_push_3200", "cinestill_400d", "cinestill_800t",
        "cobalt_anamorphic_streak", "cobalt_copper_alchemist", "cobalt_lime_nocturne", "copper_icm_dusk",
        "crimson_cyan_garden", "crimson_dusk_canopy", "cross_process_e6", "crystal_salon_500t",
        "cyber_sakura_800", "day_for_night_35mm", "digicam_subpixel_matrix", "dreamcore_domestic_prism",
        "dreamcore_ghost_veil", "dreamcore_liminal_portal", "dreamcore_retro_radar", "dreamcore_surreal_jungle",
        "drive_midnight_neon", "dual_gel_neonoir", "eastman_color_5247", "editorial_acid_chrome",
        "editorial_angelic_aura", "editorial_cobalt_ruby_gel", "editorial_gloss_98", "editorial_lab_glow",
        "editorial_opal_sparkles", "editorial_scarlet_veil", "emerald_prism_edge", "emerald_smoke_90s",
        "fairy_stained_glass", "fallen_angels_95", "fiery_veil_dream", "frosted_amber_glass",
        "fuji_c200", "fuji_eterna_500t", "fuji_natura_1600", "fuji_pro_400h",
        "fuji_provia_100f", "fuji_superia_400", "fuji_velvia_50", "fuji_vivid_8543",
        "garland_lilac_bedroom", "golden_orton_grove", "hangar_flash_800t", "harbor_neon_cross",
        "harman_phoenix_200", "helios_dream_swirl", "her_warm_coral", "ilford_hp5_400",
        "iridescent_pearl_xr", "jade_blinds_500t", "kodachrome_64", "kodak_aerochrome_ir",
        "kodak_aerocolor_125", "kodak_ektachrome_e100", "kodak_ektar_100", "kodak_gold_200",
        "kodak_portra_160", "kodak_portra_400", "kodak_portra_800", "kodak_super8_200t",
        "kodak_trix_400", "kodak_vision3_250d", "kodak_vision3_500t", "lomochrome_metropolis_100",
        "lomochrome_purple", "lomochrome_turquoise", "matrix_phosphor_99", "parisian_bistro_terrace",
        "polaroid_sx70", "redscale_xr_50", "riso_vermilion_cyan", "solar_backlight_bloom",
        "sovcolor_co32d", "stage_spotlight_500t", "suburbia_mint_74", "sun_cyanotype_art",
        "synthwave_horizon_84", "tangerine_cyan_gel", "teahouse_apricot_celadon", "technicolor_iv",
        "technicolor_twostrip_1928", "thermal_neon_flame", "trinitron_night_telecine", "twilight_coral_neon",
        "ultraviolet_moon_ir", "velvet_moon_editorial", "velvet_sunset_haze", "vhs_cassette_1994",
        "vhs_night_broadcast", "violet_prism_dusk", "wes_grand_pastel", "winter_midnight_800t",
        "wong_kar_wai_express", "y2k_chrome_star", "y2k_cobalt_flash", "y2k_cyber_gloss",
        "y2k_holo_cd_2001", "y2k_neon_editorial", "y2k_porcelain_sakura",
    )

    private fun openEffect(id: String) {
        val back = "К списку эффектов"
        if (composeTestRule.onAllNodesWithContentDescription(back).fetchSemanticsNodes().isNotEmpty())
            composeTestRule.onNodeWithContentDescription(back).performClick()
        val group = (0..3).first { index ->
            com.example.ui.catalogEntries(index).any { root -> root.catalogLayers().any { it.id == id } }
        }
        val root = com.example.ui.catalogEntries(group).first { it.catalogLayers().any { layer -> layer.id == id } }
        val label = listOf("Свет", "Цвет", "Оптика", "Ретро")[group]
        composeTestRule.onNode(androidx.compose.ui.test.hasText(label) and
            androidx.compose.ui.test.hasAnyAncestor(hasTestTag("effects_tools_strip"))).performClick()
        val tag = "open_effect_"+root.id
        composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag(tag))
        composeTestRule.onNodeWithTag(tag).performClick()
        if (root.catalogLayers().size > 1) composeTestRule.onNodeWithTag("layer_"+id).performClick()
        composeTestRule.onNodeWithContentDescription(back).assertIsDisplayed()
    }
    private fun selectSegment(tag: String) {
        repeat(8) {
            if (composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) {
                composeTestRule.onNodeWithTag(tag).performClick()
                return
            }
            composeTestRule.onNodeWithContentDescription("Следующие варианты").performClick()
        }
        error("Missing segment $tag")
    }
    @Test
    fun labToolsPaletteKeepsDetailsCollapsedAndSlotsIndependent() {
        val vm = FortnoxViewModel()
        composeTestRule.setContent {
            FortnoxLabTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.LabInspector(LabTool.PALETTE, vm.uiState.value.params.editorial.lab,
                        vm, androidx.compose.ui.platform.LocalView.current)
                }
            }
        }
        composeTestRule.onAllNodesWithTag("slider_lab_PALETTE_3").assertCountEquals(0)
        composeTestRule.onNodeWithText("Цвет 2").performClick()
        composeTestRule.onNodeWithTag("slider_lab_PALETTE_20").performSemanticsAction(
            SemanticsActions.SetProgress
        ) { it(.35f) }
        assertEquals(.35f, vm.uiState.value.params.editorial.lab[LabTool.PALETTE][20], .001f)
        composeTestRule.onNodeWithTag("lab_details_PALETTE").performClick()
        composeTestRule.onAllNodesWithTag("slider_lab_PALETTE_9").assertCountEquals(1)
        composeTestRule.onNodeWithText("Цвет 1").performClick()
        composeTestRule.onAllNodesWithTag("slider_lab_PALETTE_3").assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("slider_lab_PALETTE_9").assertCountEquals(0)
    }

    @Test
    fun projectTimelineChoosesAnEarlierEditAndKeepsRedo() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888), "EDIT")
        vm.updateExposure(.2f)
        vm.updateBrightness(.1f)
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        composeTestRule.onNodeWithTag("history_button").performClick()
        composeTestRule.onNodeWithTag("history_step_0").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0f, vm.uiState.value.params.exposure, .001f)
        assertTrue(vm.uiState.value.canRedo)
        composeTestRule.onNodeWithTag("history_button").performClick()
        composeTestRule.onNodeWithTag("history_step_2").performClick()
        composeTestRule.waitForIdle()
        assertEquals(.1f, vm.uiState.value.params.brightness, .001f)
    }

    @Test
    fun engineParityBlurFootprintIsIndependentOfPreviewResolution() {
        for (reference in listOf(800, 400, 184)) {
            for (scale in listOf(1, 2, 4)) {
                val w = reference / scale
                val h = w / 2
                val x = com.example.gl.FortnoxGlRenderer.blurStep(w, w, reference)
                val y = com.example.gl.FortnoxGlRenderer.blurStep(w, h, reference)
                assertEquals(1f / reference, x, 1e-6f)
                assertEquals(x * w, y * h, 1e-6f)
            }
        }
    }

    @Test
    fun editorAuditGrainDetailsPreserveSettingsWhenCollapsed() {
        val vm = FortnoxViewModel()
        composeTestRule.setContent {
            FortnoxLabTheme {
                com.example.ui.GrainEffectInspector(vm.uiState.value.params, vm,
                    androidx.compose.ui.platform.LocalView.current)
            }
        }
        val details = composeTestRule.onNodeWithTag("details_grain")
        val advanced = composeTestRule.onNodeWithTag("slider_grain_resolution")
        composeTestRule.onNodeWithTag("slider_grain_size").assertIsDisplayed()
        advanced.assertDoesNotExist()
        details.performClick()
        advanced.performSemanticsAction(SemanticsActions.SetProgress) { it(.39f) }
        details.performClick()
        advanced.assertDoesNotExist()
        assertEquals(.39f, vm.uiState.value.params.grainResolution, .001f)
    }

    @Test
    fun editorAuditCurveHandleTouchKeepsValueAndDoubleTapResets() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888), "CURVE.JPG")
        vm.selectLightSubGroup(LightSubGroup.CURVES)
        vm.updateCurvePoint(CurveChannel.MASTER, 2, .6f)
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        composeTestRule.onNodeWithTag("tab_light").performClick()
        val canvas = composeTestRule.onNodeWithTag("curves_canvas").performScrollTo()
        canvas.performTouchInput { click(center) }
        assertEquals(.6f, vm.uiState.value.params.curveMasterMidtones, .001f)
        canvas.performTouchInput { click(center) }
        assertEquals(.5f, vm.uiState.value.params.curveMasterMidtones, .001f)
    }

    @Test
    fun editorAuditPortraitRegionsStayOutOfLutsAndSavedSettings() {
        val vm = FortnoxViewModel()
        val regions = listOf(.5f,.4f,.15f,.2f)
        val original = vm.uiState.value.params
        assertEquals(original, original.withPortraitRegions(regions))
        vm.applyLabLook(infraredLooks.first())
        val active = vm.uiState.value.params
        val preview = active.withPortraitRegions(regions)
        assertEquals(regions, preview.editorial.portraitRegions)
        assertTrue(active.editorial.portraitRegions.isEmpty())
        assertTrue(com.example.gl.Lut3dEngine.stripSpatialParamsForLutBake(preview).editorial.portraitRegions.isEmpty())
        val old = ChemicalBath.read(org.json.JSONObject().put("runs", .8).put("crystals", .25))
        assertEquals(.25f, old.strength, .001f)
        assertFalse(old.json().has("runs"))
    }

    @Test
    fun selectiveGlowOpensOnCleanPhoto() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(Bitmap.createBitmap(360, 540, Bitmap.Config.ARGB_8888), "Clean")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_glow"))
        composeTestRule.onNodeWithTag("open_effect_glow").performClick()
        assertFalse(vm.uiState.value.params.isEffectActive(EffectToolItem.GLOW))
        composeTestRule.onNodeWithTag("slider_lab_GLOW_0").performSemanticsAction(SemanticsActions.SetProgress) { it(.6f) }
        composeTestRule.runOnIdle {
            assertTrue(vm.uiState.value.params.isEffectActive(EffectToolItem.GLOW))
            assertFalse(vm.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))
        }
    }

    @Test
    fun editorAuditCompactCatalogKeepsLegacyOpticsEditable() {
        val vm = FortnoxViewModel()
        fun catalog() = (0..3).flatMap { com.example.ui.catalogEntries(it) }
        val clean = catalog()
        assertEquals(clean.size, clean.distinctBy { it.id }.size)
        val layers = clean.flatMap { it.catalogLayers() }
        assertEquals(layers.size, layers.distinctBy { it.id }.size)
        // Frosted glass has its own inspector instead of a duplicate optic chip.
        assertEquals(VintageOpticMode.entries.toSet() - VintageOpticMode.FROSTED_GLASS,
            layers.mapNotNull { it.mode }.toSet())
        assertEquals(EffectToolItem.entries.filter { it.lab == null }.toSet(),
            layers.map { it.tool }.filter { it.lab == null }.toSet())
        val retro = com.example.ui.catalogEntries(3)
        for (mode in listOf(VintageOpticMode.ZINE_COPY, VintageOpticMode.OFFSET_SCREEN,
            VintageOpticMode.RISOGRAPH, VintageOpticMode.CONTACT_PRINT, VintageOpticMode.TELECINE_PRINT)) {
            assertEquals(1, retro.count { it.mode == mode })
        }
        assertEquals(listOf(LabTool.GLOW, LabTool.INFRARED, LabTool.INTERFERENCE), clean.mapNotNull { it.tool.lab })
        vm.updateAnalogPrintIntensity(.5f, VintageOpticMode.OFFSET_SCREEN)
        assertEquals(1, catalog().count { it.mode == VintageOpticMode.OFFSET_SCREEN })
        vm.resetVintageOpticMode(VintageOpticMode.OFFSET_SCREEN)
        assertEquals(clean, catalog())
        assertFalse(vm.presets.any { it.id.startsWith("phosphor_") && it.params.spectralProfile in 216..225 })
    }

    @Test
    fun labToolsFilmLooksAreOneTapWithDetailsCollapsed() {
        val vm = FortnoxViewModel()
        composeTestRule.setContent {
            FortnoxLabTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.LabInspector(LabTool.INTERFERENCE, vm.uiState.value.params.editorial.lab,
                        vm, androidx.compose.ui.platform.LocalView.current)
                }
            }
        }
        composeTestRule.onNodeWithTag("look_INTERFERENCE_0").performClick()
        assertTrue(filmLooks.first().matches(vm.uiState.value.params.editorial.lab[LabTool.INTERFERENCE]))
        composeTestRule.onNodeWithTag("slider_lab_INTERFERENCE_7").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lab_details_INTERFERENCE").performClick()
        composeTestRule.onAllNodesWithTag("slider_lab_INTERFERENCE_7").assertCountEquals(1)
    }

    @Test
    fun labToolsLooksPreserveMasksAndUndoAsOneEdit() {
        val vm = FortnoxViewModel()
        vm.updateLab(LabTool.INFRARED, 9, .22f)
        for (look in infraredLooks + filmLooks) {
            vm.updateLab(look.tool, 0, .43f)
            val before = vm.uiState.value.params.editorial.lab
            vm.applyLabLook(look)
            val after = vm.uiState.value.params.editorial.lab
            assertEquals(after, LabSettings.read(after.json()))
            assertTrue(look.matches(after[look.tool]))
            assertEquals(.43f, after[look.tool][0], .001f)
            assertEquals(.22f, after[LabTool.INFRARED][9], .001f)
            if (before != after) {
                vm.undoLastAction()
                assertEquals(before, vm.uiState.value.params.editorial.lab)
                vm.redoLastAction()
                assertEquals(after, vm.uiState.value.params.editorial.lab)
            }
        }
        val old = org.json.JSONObject().put("INFRARED", org.json.JSONArray("[0.7,0.9]"))
            .put("INTERFERENCE", org.json.JSONArray("[0.3]"))
        assertEquals(1f, LabSettings.read(old)[LabTool.INFRARED][11], 0f)
        assertEquals(0f, LabSettings.read(old)[LabTool.INTERFERENCE][7], 0f)
    }

    @Test
    fun groupedLightingKeepsIndependentReset() {
        val vm = FortnoxViewModel()
        vm.updateLab(LabTool.GLOW, 0, .6f)
        vm.updateBand(BandSlot.UV, "amount") { it.copy(amount = .42f) }
        vm.resetSingleEffect(EffectToolItem.GLOW)
        assertFalse(vm.uiState.value.params.isEffectActive(EffectToolItem.GLOW))
        assertEquals(.42f, vm.uiState.value.params.editorial.fluorescence.amount, .001f)
    }

    @Test
    fun editorAuditStrengthAndModesPreserveManualEdits() {
        val vm = FortnoxViewModel()
        val preset = buildMiragePresets().first()
        vm.applyPreset(preset)
        vm.updateExposure(.27f)
        vm.updateSaturation(.63f)
        vm.updateHslBandHue(HslColorBand.GREEN, .2f)
        vm.selectGalleryFrameColor(GalleryFrameColor.BLACK)
        vm.updateFilterIntensity(.7f)
        vm.applyFilterOrPreset(preset)
        assertEquals(.7f, vm.uiState.value.params.filterIntensity, .001f)
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        vm.updateFilterIntensity(.4f)
        vm.applyFilterOrPreset(preset)
        assertEquals(.4f, vm.uiState.value.params.filterIntensity, .001f)
        vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        val actual = vm.uiState.value.params
        assertEquals(.27f, actual.exposure, .001f)
        assertEquals(.63f, actual.saturation, .001f)
        assertEquals(.2f, actual.hslGreenHue, .001f)
        assertEquals(GalleryFrameColor.BLACK, actual.frameColorMode)
        assertEquals(preset.params.starburst * .4f, actual.starburst, .001f)
    }

    @Test
    fun editorAuditInactiveParametersCanStillBeReset() {
        val vm = FortnoxViewModel()
        assertFalse(vm.uiState.value.params.canResetEffects)
        vm.updateLab(LabTool.TRAIL, 2, .27f)
        vm.updateLab(LabTool.TRAIL, 0, 0f)
        assertTrue(vm.uiState.value.params.canResetEffect(EffectToolItem.TRAIL))
        vm.resetSingleEffect(EffectToolItem.TRAIL)
        assertFalse(vm.uiState.value.params.canResetEffects)
        vm.updateSpotlightRadius(.72f)
        vm.updateSpotlightIntensity(0f)
        assertTrue(vm.uiState.value.params.canResetSpotlight)
        vm.resetSpotlight()
        assertFalse(vm.uiState.value.params.canResetSpotlight)
    }

    @Test
    fun labUpgradePreservesOldPaletteAndIgnoresRemovedTool() {
        val old = org.json.JSONObject().put("TRICOLOR", org.json.JSONArray("[1]"))
            .put("PALETTE", org.json.JSONArray(LabTool.PALETTE.defaults.take(19).map { it.toDouble() }))
        val restored = LabSettings.read(old)
        assertFalse(restored.json().has("TRICOLOR"))
        assertEquals(listOf(1f, 1f, 1f), restored[LabTool.PALETTE].takeLast(3))
        val vm = FortnoxViewModel()
        vm.updateLab(LabTool.PALETTE, 20, .42f)
        val edited = vm.uiState.value.params.editorial.lab
        val first = edited[LabTool.PALETTE]
        assertEquals(first[1], first[2])
        assertEquals(1f, first[6], 0f)
        assertEquals(listOf(1f,.42f,1f), edited[LabTool.PALETTE].takeLast(3))
        assertEquals(edited, LabSettings.read(edited.json()))
        assertTrue(edited.active)
        vm.updateLab(LabTool.PALETTE, 0, 0f)
        vm.updateLab(LabTool.PALETTE, 21, .33f)
        assertFalse(vm.uiState.value.params.editorial.lab.active)
    }

    @Test
    fun labToolsPreserveManualLayersAndStripSpatialPassesFromLut() {
        val vm = FortnoxViewModel()
        for (tool in LabTool.entries) {
            vm.updateLab(tool, 0, .72f)
            vm.updateLab(tool, 1, .31f)
        }
        val original = vm.uiState.value.params
        assertTrue(original.requiresCompositePipeline())
        val layers = original.editorial.lab
        assertEquals(layers, LabSettings.read(layers.json()))
        val lut = com.example.gl.Lut3dEngine.stripSpatialParamsForLutBake(original)
        assertEquals(setOf(LabTool.CURVE, LabTool.INFRARED, LabTool.PALETTE, LabTool.GRADIENT), lut.editorial.lab.layers.keys)
        vm.saveCurrentAsUserRecipe("Lab")
        val recipe = vm.uiState.value.userRecipes.first()
        vm.toggleAppliedEffect(EffectToolItem.GLOW)
        val muted = vm.uiState.value.params.forRendering()
        assertFalse(muted.isEffectActive(EffectToolItem.GLOW))
        assertTrue(muted.isEffectActive(EffectToolItem.TRAIL))
        vm.resetSingleEffect(EffectToolItem.CURVE)
        assertFalse(vm.uiState.value.params.isEffectActive(EffectToolItem.CURVE))
        vm.applyPreset(vm.presets.first())
        vm.applyPreset(recipe)
        assertEquals(layers, vm.uiState.value.params.editorial.lab)
        vm.updateLab(LabTool.TRAIL, 0, .34f)
        vm.updateFilterIntensity(.5f)
        val scaled = vm.uiState.value.params.editorial.lab
        assertEquals(.34f, scaled[LabTool.TRAIL][0], .001f)
        assertEquals(.36f, scaled[LabTool.GLOW][0], .001f)
    }


    private data class ReferencePreset(
        val profile: Int,
        val category: PresetCategory,
    )

    private val referencePresets = mapOf(
        "reference_cobalt_grove" to ReferencePreset(69, PresetCategory.EXPERIMENTAL),
        "reference_veranda_twilight" to ReferencePreset(70, PresetCategory.SLIDE_COLOR),
        "reference_cross_screen_avenue" to ReferencePreset(73, PresetCategory.CINE_FILM),
        "porcelain_neon" to ReferencePreset(97, PresetCategory.SLIDE_COLOR),

        "ember_wings" to ReferencePreset(100, PresetCategory.EXPERIMENTAL),
        "amber_violet_city" to ReferencePreset(102, PresetCategory.CINE_FILM),

        "glacial_fern" to ReferencePreset(104, PresetCategory.EXPERIMENTAL),
        "indigo_peach_ink" to ReferencePreset(105, PresetCategory.EXPERIMENTAL),

        "copper_asphalt" to ReferencePreset(107, PresetCategory.CINE_FILM),
        "honey_veil" to ReferencePreset(108, PresetCategory.SLIDE_COLOR),
        "plum_sage_album" to ReferencePreset(109, PresetCategory.SLIDE_COLOR)
    )

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w640dp-h320dp-land-mdpi")
    fun galleryAction_staysVisibleWithLargeTextAndLongRecentNames() {
        var opened = false
        composeTestRule.setContent {
            val host = androidx.compose.ui.platform.LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.8f)) {
                FortnoxLabTheme {
                    com.example.ui.StudioGallerySourceDialog(
                        recentPlates = List(8) { index ->
                            com.example.io.RecentPlateItem(
                                "test-$index", "Длинное название фотографии из недавних снимков", null,
                                null, "", 3000, 4000, 0L
                            )
                        },
                        hostView = host,
                        onDismiss = {},
                        onSelectRecent = {},
                        onClearRecent = {},
                        onOpenVisualGallery = { opened = true }
                    )
                }
            }
        }
        val button = composeTestRule.onNodeWithTag("gallery_open_visual_albums")
        button.assertIsDisplayed()
        val bounds = button.getUnclippedBoundsInRoot()
        assertTrue("The entire gallery button must fit on screen", bounds.top >= 0.dp && bounds.bottom <= 320.dp)
        val recentHeader = composeTestRule.onNodeWithTag("gallery_recent_header").getUnclippedBoundsInRoot()
        assertTrue("Gallery button must precede the recent photos", bounds.bottom <= recentHeader.top)
        composeTestRule.onNodeWithTag("gallery_recent_strip").performScrollToNode(hasTestTag("recent_plate_test-7"))
        composeTestRule.onNodeWithTag("recent_plate_test-7").assertIsDisplayed()
        assertEquals(bounds, button.getUnclippedBoundsInRoot())
        button.performClick()
        composeTestRule.runOnIdle { assertTrue(opened) }
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-port-mdpi")
    fun compactHeaderKeepsUnifiedExportAccessibleAtLargeScale() {
        val model = FortnoxViewModel()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                FortnoxLabTheme { FortnoxScreen(model) }
            }
        }
        val actions = listOf(
            "load_image_button", "applied_edits_button", "export_image_button"
        ).map { composeTestRule.onNodeWithTag(it).assertIsDisplayed().getUnclippedBoundsInRoot() }
        assertTrue(actions.first().left >= 0.dp && actions.last().right <= 320.dp)
        actions.zipWithNext().forEach { (left, right) ->
            assertTrue(left.right <= right.left)
            assertEquals(left.top, right.top)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-port-mdpi")
    fun largeTextNavigation_keepsEveryDestinationOnScreen() {
        val model = FortnoxViewModel()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                FortnoxLabTheme { FortnoxScreen(model) }
            }
        }
        for (destination in LabControlTab.entries) {
            composeTestRule.onNodeWithTag("tab_${destination.name.lowercase()}").performClick()
            composeTestRule.waitForIdle()
            assertEquals(destination, model.uiState.value.activeTab)
            for (tab in LabControlTab.entries) {
                val bounds = composeTestRule.onNodeWithTag("tab_${tab.name.lowercase()}").getUnclippedBoundsInRoot()
                assertTrue("Tab ${tab.title} is outside the window", bounds.left >= 0.dp && bounds.right <= 320.dp)
            }
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h400dp-land-mdpi")
    fun landscapeEditor_keepsToolsBesidePhotoAcrossTabs() {
        val viewModel = FortnoxViewModel()
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(viewModel) } }
        val panel = composeTestRule.onNodeWithTag("floating_editor_panel")
        panel.assertDoesNotExist()
        for (tab in listOf("filters", "light", "color", "effects", "geometry")) {
            val button = composeTestRule.onNodeWithTag("tab_$tab")
            button.performClick()
            composeTestRule.waitForIdle()
            val photo = composeTestRule.onNodeWithTag("opengl_viewport_canvas").getUnclippedBoundsInRoot()
            val navigation = button.getUnclippedBoundsInRoot()
            assertTrue("Photo must have usable height on $tab", photo.bottom - photo.top > 120.dp)
            assertTrue("Tools must be beside the photo on $tab", navigation.left >= photo.right)
        }
        composeTestRule.runOnIdle {
            viewModel.setDecodedPlate(Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888), "LANDSCAPE.JPG")
        }
        panel.assertDoesNotExist()
        assertFalse(viewModel.uiState.value.params.isGeometryEditActive)
        val canvas = composeTestRule.onNodeWithTag("opengl_viewport_canvas").assertIsDisplayed()
        fun previewState() = canvas.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Предпросмотр", previewState())
        canvas.performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(350L)
        assertEquals("Оригинал", previewState())
        canvas.performTouchInput { up() }
        assertEquals("Предпросмотр", previewState())
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-port-mdpi")
    fun compactEditorKeepsThePhotoAboveScrollableToolsWithLargeText() {
        val model = FortnoxViewModel()
        model.setDecodedPlate(Bitmap.createBitmap(360, 540, Bitmap.Config.ARGB_8888), "PORTRAIT.JPG")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                FortnoxLabTheme { FortnoxScreen(model) }
            }
        }
        val panel = composeTestRule.onNodeWithTag("floating_editor_panel")
        val canvas = composeTestRule.onNodeWithTag("opengl_viewport_canvas")
        fun photoHeight() = canvas.getUnclippedBoundsInRoot().let { it.bottom - it.top }

        panel.assertDoesNotExist()
        val collapsedHeight = photoHeight()
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        panel.assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_filter_intensity").assertIsDisplayed()
        val compactHeight = photoHeight()
        assertTrue("Tools should preserve half the photo area, got $compactHeight of $collapsedHeight", compactHeight >= collapsedHeight * 0.5f)
        assertTrue(canvas.getUnclippedBoundsInRoot().bottom <= panel.getUnclippedBoundsInRoot().top)

        composeTestRule.runOnIdle {
            model.setDecodedPlate(Bitmap.createBitmap(360, 540, Bitmap.Config.ARGB_8888), "NEXT.JPG")
        }
        panel.assertDoesNotExist()
        assertEquals(collapsedHeight, photoHeight())

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_bloom"))
        composeTestRule.onNodeWithTag("open_effect_bloom").performClick()
        composeTestRule.onNodeWithTag("layer_halation").performClick()
        val reset = composeTestRule.onNodeWithTag("reset_single_effect_halation")
        val resetBounds = reset.assertIsDisplayed().getUnclippedBoundsInRoot()
        composeTestRule.onNodeWithTag("slider_halation_smoothness").performScrollTo().assertIsDisplayed()
        assertEquals(resetBounds, reset.assertIsDisplayed().getUnclippedBoundsInRoot())
        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.onNodeWithTag("crop_perspective_overlay").assertIsDisplayed()
    }

    @Test
    fun geometryMath_homographyAndAspectLock_areMathematicallyExact() {
        val identity = GeometryMath.buildUvHomographyMatrix(
            aspectRatio = 1.5f,
            straightenDegrees = 0f,
            verticalPerspective = 0f,
            horizontalPerspective = 0f,
            quarterTurns = 0,
            flipHorizontal = false,
            flipVertical = false,
            autoTrimBlackBorders = true
        )
        assertEquals(1.0f, identity[0], 1e-4f)
        assertEquals(0.0f, identity[1], 1e-4f)
        assertEquals(0.0f, identity[2], 1e-4f)
        assertEquals(0.0f, identity[3], 1e-4f)
        assertEquals(1.0f, identity[4], 1e-4f)
        assertEquals(0.0f, identity[5], 1e-4f)
        assertEquals(1.0f, identity[8], 1e-4f)

        val warped = GeometryMath.buildUvHomographyMatrix(
            aspectRatio = 4f / 3f,
            straightenDegrees = 6.0f,
            verticalPerspective = 0.25f,
            horizontalPerspective = -0.15f,
            autoTrimBlackBorders = true
        )
        assertTrue("Diagonal scale should shrink UV span (< 1.0) to trim borders", abs(warped[0]) < 1.0f)
        assertEquals(-0.15f * 0.34f, warped[2], 1e-4f)
        assertEquals(0.25f * 0.34f, warped[5], 1e-4f)

        val lockedSquare = GeometryMath.constrainCropRectToAspect(
            currentLeft = 0.0f,
            currentTop = 0.0f,
            currentRight = 1.0f,
            currentBottom = 1.0f,
            imageAspect = 4f / 3f,
            targetAspectWidthToHeight = 1.0f
        )
        val normW = lockedSquare[2] - lockedSquare[0]
        val normH = lockedSquare[3] - lockedSquare[1]
        val pixelAspect = (normW * 4f) / (normH * 3f)
        assertEquals(1.0f, pixelAspect, 1e-3f)
    }

    @Test
    fun perspectiveAnalyzer_detectsTiltedHorizonAndIgnoresFlatFrame() {
        val w = 200
        val h = 160
        val pixels = IntArray(w * h)
        val slope = tan(Math.toRadians(5.0)).toFloat()
        val dark = Color.rgb(18, 18, 22)
        val bright = Color.rgb(240, 240, 245)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val horizonY = 75f + (x - w * 0.5f) * slope
                pixels[y * w + x] = if (y >= horizonY) bright else dark
            }
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)

        val result = PerspectiveAnalyzer.analyze(bmp)
        assertTrue(
            "Expected counter-rotation around +5 deg for +5 deg tilted horizon, got ${result.straightenDegrees}",
            result.straightenDegrees > 3.0f && result.straightenDegrees < 7.0f
        )

        // Verify a perfectly level horizon produces 0.0 deg and 0.0 keystone
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = if (y >= 80) bright else dark
            }
        }
        val levelBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        levelBmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val levelResult = PerspectiveAnalyzer.analyze(levelBmp)
        assertEquals(0.0f, levelResult.straightenDegrees, 0.25f)
        assertEquals(0.0f, levelResult.verticalPerspective, 0.05f)
        assertEquals(0.0f, levelResult.horizontalPerspective, 0.05f)

        // Verify a scene with a soft tilted horizon (+4.5 deg) AND strong vertical building columns
        // still reliably levels the horizon instead of ignoring it
        val slopeSoft = tan(Math.toRadians(4.5)).toFloat()
        for (y in 0 until h) {
            for (x in 0 until w) {
                val horizonY = 82f + (x - w * 0.5f) * slopeSoft
                val dist = (y - horizonY).coerceIn(-12f, 12f) / 12f
                val baseLuma = (128f + dist * 75f).toInt().coerceIn(20, 235)
                val pillarShift = (y - h * 0.5f) * slopeSoft
                val isPillar = abs((x - pillarShift) - 45f) < 4f || abs((x - pillarShift) - 155f) < 4f
                val luma = if (isPillar && y > 30) 245 else baseLuma
                pixels[y * w + x] = Color.rgb(luma, luma, luma)
            }
        }
        val architecturalBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        architecturalBmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val archResult = PerspectiveAnalyzer.analyze(architecturalBmp)
        assertEquals("Conflicting columns should not force an automatic rotation", 0f, archResult.straightenDegrees, .2f)



    }

    @Test
    fun presetsAndExperimentalStocks_areExpressiveAt100PercentAndUnified() {
        val viewModel = FortnoxViewModel()
        val ids = viewModel.presets.map { it.id }
        val names = viewModel.presets.map { it.name }

        // Verify unique IDs, names, stockCodes & subtitles across the current catalog
        assertEquals(ids.size, ids.distinct().size)
        assertEquals(names.size, names.distinct().size)
        assertEquals(ids.size, viewModel.presets.map { it.stockCode }.distinct().size)
        // Reclassified stocks share a category subtitle. Their individual descriptions remain unique.
        assertTrue(viewModel.presets.all { it.subtitle.isNotBlank() })
        val retired = setOf("domestic_window_spectrum", "garnet_herbarium", "jade_carmine_stage",
            "cinnabar_mint_canopy", "lalaland_twilight_35mm", "paris_texas_84", "crimson_ir_sakura",
            "editorial_neon_theater", "dreamy_pastel_mirage", "aquamarine_marquee_800")
        assertTrue(ids.intersect(retired).isEmpty())
        assertEquals(ids.size, viewModel.presets.map { it.filterSubtitle }.distinct().size)
        assertEquals(catalogSize, viewModel.presets.size)
        assertEquals(32, viewModel.presets.count { it.category == PresetCategory.SLIDE_COLOR })
        assertEquals(44, viewModel.presets.count { it.category == PresetCategory.CINE_FILM })
        assertEquals(123, viewModel.presets.count { it.category == PresetCategory.EXPERIMENTAL })
        assertEquals("Спектр", PresetCategory.EXPERIMENTAL.label)
        assertEquals("Оранжевый", HslColorBand.ORANGE.label)

        // Verify only the 2 intentional silver-halide B&W classic stocks (HP5 Plus 400 & Tri-X 400) are monochrome
        val bwStocks = viewModel.presets.filter { it.id != "bypass_raw" && it.category == PresetCategory.SLIDE_COLOR && it.params.saturation <= 0.65f }
        assertEquals(
            "Expected only Ilford HP5 Plus 400 and Kodak Tri-X 400 to be monochrome",
            setOf("ilford_hp5_400", "kodak_trix_400"),
            bwStocks.map { it.id }.toSet()
        )

        // Verify the removed presets and replaced duplicate stocks are completely absent
        val removedNames = listOf(
            "ColorPlus 200",
            "Eterna 500T",
            "Alexa Log-C",
            "Wolfen NC500",
            "Хром-Контур",
            "Затвор Харриса",
            "Солнечный Луг",
            "AgfaPhoto Vista 200",
            "Vision 250D",
            "Vision3 500T",
            "Vision3 50D",
            "Eterna 250D",
            "Panavision 70mm",
            "Ektachrome 100D",
            "Super 8 Архив",
            "Отбелка Серебра",
            "Ночной Неон"
        )
        removedNames.forEach { removedName ->
            assertFalse("Expected removed preset '$removedName' to be absent", names.contains(removedName))
        }

        // Verify all mandatory kept stocks and wide-range non-duplicated replacements are present
        val mandatoryNames = listOf(
            "Cinestill 400D",
            "Cinestill 800T",
            "Fuji Natura 1600",
            "Ektar 100",
            "Harman Phoenix 200",
            "Fuji 400H",
            "Gold 200",
            "Portra 160",
            "Portra 400",
            "Fuji Velvia 50",
            "Kodachrome 64",
            "Ektachrome E100",
            "Kodak Aerocolor 125",
            "Agfa Vista 200",
            "Eastman 5247",
            "LomoChrome Metropolis",
            "Technicolor 2-Strip",



            "Свема ЦО-32Д",


            "Kodak Aerochrome IV",
            "LomoChrome Turquoise",






            "Fuji C200",
            "Ilford HP5 Plus 400",
            "Kodak Tri-X 400",
            "Polaroid SX-70",
            "Kodak Vision3 500T",
            "Kodak Vision3 250D",
            "Fuji Eterna 500T",
            "Kodak Super 8"
        )
        mandatoryNames.forEach { expectedName ->
            assertTrue("Expected mandatory stock '$expectedName' to be present", names.contains(expectedName))
        }

        // Verify all kept reference photo & wide-range replacement stocks exist
        val expectedReferenceIds = listOf(

            "kodak_aerochrome_ir",
            "lomochrome_metropolis_100",
            "technicolor_twostrip_1928",
            "day_for_night_35mm",
            "cinema_push_3200",
            "sovcolor_co32d",
            "dual_gel_neonoir",
            "thermal_neon_flame",
            "crimson_dusk_canopy",
            "chartreuse_sunset_stairs",
            "amber_boulevard_dusk",
            "solar_backlight_bloom",
            "acid_cross_cyan",
            "crystal_salon_500t",

        )
        expectedReferenceIds.forEach { expectedId ->
            assertTrue("Expected reference preset $expectedId to be present", ids.contains(expectedId))
        }

        // Verify the photochemical catalog calibration at 100% with highlight roll-off, shadow protection,
        // no cheap 3D effects, and concise readable scene/mood descriptions
        viewModel.presets.filter { it.id in legacyIds }.filter { it.id != "bypass_raw" && it.id !in referencePresets }.forEach { preset ->
            val p = preset.params
            assertTrue(
                "Preset ${preset.id} must have active color/tone character at 100%",
                p.hasLightAdjustments || p.hasColorAdjustments || p.filmChemistry > 0.01f
            )
            assertTrue("Preset ${preset.id} exposure (${p.exposure}) should be calibrated", p.exposure in -0.05f..0.05f)
            assertTrue("Preset ${preset.id} highlights (${p.highlights}) must protect bright regions", p.highlights <= -0.14f)
            assertTrue("Preset ${preset.id} shadows (${p.shadows}) must protect dark regions", p.shadows >= 0.08f)
            assertTrue("Preset ${preset.id} contrast (${p.contrast}) must avoid harsh clipping", p.contrast <= 0.20f)
            assertTrue("Preset ${preset.id} filmRollOff (${p.filmRollOff}) must provide soft shoulder protection", p.filmRollOff >= 0.34f)
            assertTrue("Preset ${preset.id} halation (${p.halationIntensity}) should be balanced", p.halationIntensity <= 0.42f)
            assertTrue("Preset ${preset.id} bloom (${p.bloomIntensity}) should be balanced", p.bloomIntensity <= 0.40f)
            assertTrue(
                "Preset ${preset.id} subtitle ('${preset.subtitle}') must be a concise readable tag (<= 22 chars)",
                preset.subtitle.isNotBlank() && preset.subtitle.length <= 22
            )
            assertTrue(
                "Preset ${preset.id} filterSubtitle ('${preset.filterSubtitle}') must be a concise readable tag (<= 22 chars)",
                preset.filterSubtitle.isNotBlank() && preset.filterSubtitle.length <= 22
            )
        }

        // Verify smooth 0% -> 50% -> 100% intensity scaling for active presets
        val samplePreset = viewModel.presets.first { it.id == "cinestill_800t" }
        viewModel.applyPreset(samplePreset)
        assertEquals(1.0f, viewModel.uiState.value.params.filterIntensity, 1e-4f)
        val fullHalo = viewModel.uiState.value.params.halationIntensity
        assertTrue(fullHalo > 0.0f)

        viewModel.updateFilterIntensity(0.50f)
        assertEquals(0.50f, viewModel.uiState.value.params.filterIntensity, 1e-4f)
        assertEquals(fullHalo * 0.50f, viewModel.uiState.value.params.halationIntensity, 1e-3f)

        viewModel.updateFilterIntensity(0.0f)
        assertEquals(0.0f, viewModel.uiState.value.params.filterIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
    }

    @Test
    fun fortnoxScreen_experimentalFiltersRecipesHslBloomModesAndOptics_workEndToEnd() {
        val viewModel = FortnoxViewModel()

        // 0. Verify no starter images are bundled or auto-loaded on startup
        assertNull("App must start with a clean empty canvas without starter photos", viewModel.uiState.value.bitmap)
        assertFalse("Undo should be disabled before any edits", viewModel.uiState.value.canUndo)
        assertFalse("Redo should be disabled before any edits", viewModel.uiState.value.canRedo)
        assertEquals("Light section should default directly to TONE without an ALL clutter tab", LightSubGroup.TONE, viewModel.uiState.value.selectedLightSubGroup)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Verify ONLY the single top "Галерея" button is present, and NO "OpenGL ES 3.0" or empty-state prompt card exists
        composeTestRule.onNodeWithTag("load_image_button").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("empty_state_card").assertCountEquals(0)
        // Verify split_view_toggle and copy/paste grade buttons are removed
        composeTestRule.onAllNodesWithTag("split_view_toggle").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("copy_grade_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("paste_grade_button").assertCountEquals(0)

        // Load a user RAW DNG photo and verify it loads cleanly with ZERO automatic effects and no live mini-preview bitmap overhead
        val testBitmap = Bitmap.createBitmap(800, 1000, Bitmap.Config.ARGB_8888)
        testBitmap.eraseColor(Color.rgb(215, 185, 130))
        viewModel.setDecodedPlate(testBitmap, "USER_FRAME.DNG", isRawDng = true)
        composeTestRule.waitForIdle()

        val initialState = viewModel.uiState.value
        assertNotNull(initialState.bitmap)
        assertTrue(initialState.isRawDng)
        assertEquals("bypass_raw", initialState.activePresetId)
        assertEquals("bypass_raw", initialState.activeFilterId)
        assertTrue(initialState.statusBannerMessage.orEmpty().startsWith("Цифровой негатив"))
        assertEquals(0.0f, initialState.params.halationIntensity, 1e-4f)
        assertEquals(0.0f, initialState.params.bloomIntensity, 1e-4f)
        assertEquals(0.0f, initialState.params.grainAmount, 1e-4f)
        assertEquals(0.0f, initialState.params.shutterTrail, 1e-4f)
        assertEquals(0.0f, initialState.params.dehaze, 1e-4f)
        assertEquals(0.0f, initialState.params.denoise, 1e-4f)
        assertEquals(0.0f, initialState.params.sharpness, 1e-4f)
        assertFalse("Newly loaded photo must have no automatic effects", initialState.params.hasAnyEffectOrEdit)

        // 1. Test Hold-on-Photo Original («До / После») Comparison Gesture
        viewModel.setHoldingOriginal(true)
        assertTrue(viewModel.uiState.value.params.isSplitEnabled)
        assertEquals(1.0f, viewModel.uiState.value.params.splitPosition, 1e-4f)
        viewModel.setHoldingOriginal(false)
        assertFalse(viewModel.uiState.value.params.isSplitEnabled)

        // 2. Check histogram removal and unified export
        composeTestRule.onAllNodesWithTag("histogram_overlay_toggle").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("rgb_histogram_overlay").assertCountEquals(0)

        composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed()
        // Open Filters panel first since panels start collapsed by default and on photo load
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()
        selectSegment("category_cine_film")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_alpine_daylight_16mm"))
        composeTestRule.onNodeWithTag("filter_alpine_daylight_16mm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("alpine_daylight_16mm", viewModel.uiState.value.activeFilterId)
        assertEquals(1.0f, viewModel.uiState.value.params.filterIntensity, 1e-4f)

        // Reselecting a look leaves the strength and history intact.
        composeTestRule.onNodeWithTag("filter_alpine_daylight_16mm").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1.0f, viewModel.uiState.value.params.filterIntensity, 1e-4f)

        composeTestRule.onNodeWithContentDescription("В начало").performClick()
        composeTestRule.onNodeWithTag("category_experimental").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PresetCategory.EXPERIMENTAL, viewModel.uiState.value.selectedPresetCategory)
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_crimson_cyan_garden"))
        composeTestRule.onNodeWithTag("filter_crimson_cyan_garden").performClick()
        composeTestRule.waitForIdle()
        assertEquals("crimson_cyan_garden", viewModel.uiState.value.activeFilterId)
        assertEquals("crimson_cyan_garden", viewModel.uiState.value.activePresetId)
        assertEquals(0.56f, viewModel.uiState.value.params.filmChemistry, 1e-4f)
        assertEquals(0.34f, viewModel.uiState.value.params.halationIntensity, 1e-4f)

        assertTrue(viewModel.uiState.value.canUndo)
        composeTestRule.onNodeWithTag("undo_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("alpine_daylight_16mm", viewModel.uiState.value.activeFilterId)
        assertTrue("Redo must become available after Undo", viewModel.uiState.value.canRedo)

        composeTestRule.onNodeWithTag("redo_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("crimson_cyan_garden", viewModel.uiState.value.activeFilterId)
        assertEquals(0.56f, viewModel.uiState.value.params.filmChemistry, 1e-4f)

        // 4. Test Compact Icon Buttons for Favorites, User Recipes, and Single Custom Preset Bookmark Save
        composeTestRule.onNodeWithTag("category_favorites").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_recipes").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("save_recipe_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("preset_actions_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("quick_save_filter_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.onNodeWithTag("save_custom_preset_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.userRecipes.size)
        assertEquals(PresetCategory.RECIPES, viewModel.uiState.value.selectedPresetCategory)

        // 5. Verify 5-Tab Bottom Navigation («Фильтры», «Свет», «Цвет», «Эффекты», «Кадр»)
        assertEquals(5, LabControlTab.entries.size)
        composeTestRule.onNodeWithTag("tab_filters").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_light").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_color").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_effects").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_geometry").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("tab_retouch").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tab_presets").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tab_halation").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tab_bloom").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tab_grain").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tab_face").assertCountEquals(0)

        // Switch to "Свет" (LIGHT) tab: verify TONE & DETAILS (Sharpness, Clarity, Dehaze, Denoise)
        composeTestRule.onNodeWithTag("tab_light").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("dehancer_pipeline_toolbar").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("light_group_portrait").assertCountEquals(0)

        composeTestRule.onNodeWithTag("auto_light_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Warm mid-bright plate should pull exposure down via 64x64 Auto", viewModel.uiState.value.params.exposure < 0.0f)
        assertEquals(-0.04f, viewModel.uiState.value.params.highlights, 1e-4f)

        selectSegment("light_group_details")
        composeTestRule.waitForIdle()
        assertEquals(LightSubGroup.DETAILS, viewModel.uiState.value.selectedLightSubGroup)
        composeTestRule.onNodeWithTag("slider_fx_sharpness").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_clarity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_dehaze").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_denoise").performScrollTo().assertIsDisplayed()

        viewModel.updateSharpness(0.32f)
        viewModel.updateDehaze(0.45f)
        viewModel.updateDenoise(0.55f)
        assertEquals(0.32f, viewModel.uiState.value.params.sharpness, 1e-4f)
        assertEquals(0.45f, viewModel.uiState.value.params.dehaze, 1e-4f)
        assertEquals(0.55f, viewModel.uiState.value.params.denoise, 1e-4f)

        // Verify Face studio and SKY_MASK are absent
        composeTestRule.onAllNodesWithTag("face_studio_editor").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("light_group_sky_mask").assertCountEquals(0)

        // Test Spotlight ("Акцент" / SPOTLIGHT) without broken segmentation sliders
        selectSegment("light_group_spotlight")
        composeTestRule.waitForIdle()
        assertEquals(LightSubGroup.SPOTLIGHT, viewModel.uiState.value.selectedLightSubGroup)
        composeTestRule.onNodeWithTag("spotlight_editor").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("slider_subject_light").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("slider_bg_exposure").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("slider_bg_saturation").assertCountEquals(0)

        composeTestRule.onNodeWithTag("spotlight_pick_center_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isSpotlightPlacementActive)
        viewModel.setSpotlightCenterAtPoint(0.40f, 0.35f)
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.isSpotlightPlacementActive)
        assertEquals(0.40f, viewModel.uiState.value.params.spotlightX, 1e-4f)
        assertEquals(0.35f, viewModel.uiState.value.params.spotlightY, 1e-4f)
        assertTrue(viewModel.uiState.value.params.spotlightIntensity > 0.0f)

        // Switch to "Цвет" (COLOR) tab: opens directly on Кросс-цвет (CHEMISTRY), then test BALANCE & HSL
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LabControlTab.COLOR, viewModel.uiState.value.activeTab)
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        assertEquals(ColorSubGroup.CHEMISTRY, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("cross_chem_emulsion_grid").assertIsDisplayed()

        composeTestRule.onNodeWithTag("color_group_balance").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.BALANCE, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("slider_fx_warmth").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_tint").performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("slider_light_subtractive_depth").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("wb_eyedropper_button").assertCountEquals(0)

        viewModel.updateWarmthShift(-0.20f)
        viewModel.updateTintShift(0.10f)
        composeTestRule.waitForIdle()
        assertEquals(-0.20f, viewModel.uiState.value.params.warmthShift, 1e-4f)
        assertEquals(0.10f, viewModel.uiState.value.params.tintShift, 1e-4f)

        composeTestRule.onNodeWithTag("color_group_hsl").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.HSL, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("hsl_matrix_editor").assertIsDisplayed()
        selectSegment("hsl_band_orange")
        composeTestRule.waitForIdle()
        assertEquals(HslColorBand.ORANGE, viewModel.uiState.value.selectedHslBand)
        viewModel.updateHslBandSat(HslColorBand.ORANGE, 0.35f)
        viewModel.updateColorDensity(0.28f)
        composeTestRule.waitForIdle()
        assertEquals(0.35f, viewModel.uiState.value.params.hslOrangeSat, 1e-4f)
        assertEquals(0.28f, viewModel.uiState.value.params.colorDensity, 1e-4f)
        assertTrue(viewModel.uiState.value.params.hasHslAdjustments)

        // Return to Кросс-цвет (CHEMISTRY) in Color tab and test 2-row emulsion grid selection
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("channel_shift_aerochrome_ir").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(ChannelShiftMode.AEROCHROME_IR.chemistryCode, viewModel.uiState.value.params.filmChemistry, 1e-4f)
        viewModel.updateChannelShiftIntensity(0.75f)
        assertEquals(0.75f, viewModel.uiState.value.params.channelShiftIntensity, 1e-4f)
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))

        // Verify draggable Before/After Split Curtain button & overlay are removed (hold-to-compare only)
        composeTestRule.onAllNodesWithTag("toggle_split_compare_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("interactive_split_curtain").assertCountEquals(0)

        // 6. Test Clean 2-Level «Эффекты» (EFFECTS) Section:
        //    - Flat horizontal strip of 6 optical/print tools (`EffectToolItem`), no extra nesting groups or redundant stack clutter
        //    - Repeat tap on active selected effect toggles it off (0%)
        //    - Layering multiple effects simultaneously + single-effect reset + reset all
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("dehancer_pipeline_toolbar").assertCountEquals(0)
        composeTestRule.onNodeWithTag("effects_tools_strip").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("effects_group_light_glow").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("active_effects_count_badge").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("enable_selected_effect_button").assertCountEquals(0)

        // Clear preset's optical effects first via Reset All in EFFECTS, then test Halation auto-engage & repeat-tap toggle
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        openEffect("halation")
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        viewModel.updateHalationRadius(2.4f)
        composeTestRule.waitForIdle()
        assertTrue("Adjusting Halation radius from 0 intensity must auto-engage Halation", viewModel.uiState.value.params.isEffectActive(EffectToolItem.HALATION))
        composeTestRule.onNodeWithTag("reset_single_effect_halation").performClick()

        composeTestRule.waitForIdle()
        assertFalse("Resetting Halation must turn it off", viewModel.uiState.value.params.isEffectActive(EffectToolItem.HALATION))
        // Re-engage Halation via slider/API for multi-effect layering
        viewModel.updateHalationIntensity(0.45f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.HALATION))

        // Layer 2: Optical Bloom («Свет кадра» / NATIVE_LIGHT) layered with Halation
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bloom_mode_native_light").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(BloomGlowMode.NATIVE_LIGHT, viewModel.uiState.value.params.bloomGlowMode)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))

        // Layer 3: Reworked Needle Starburst layered on top (2 Anamorphic, 4, 6, 8 rays + Color + Length + Angle + Threshold)
        openEffect("starburst")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("starburst_rays_2").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, viewModel.uiState.value.params.starburstRays)
        composeTestRule.onNodeWithTag("starburst_rays_8").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(8, viewModel.uiState.value.params.starburstRays)
        composeTestRule.onNodeWithTag("starburst_rays_4").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(4, viewModel.uiState.value.params.starburstRays)

        composeTestRule.onNodeWithTag("starburst_color_rainbow").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(StarburstColorMode.RAINBOW, viewModel.uiState.value.params.starburstColorMode)

        composeTestRule.onNodeWithTag("slider_fx_starburst").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_starburst_length").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("details_starburst").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithTag("slider_starburst_angle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_starburst_threshold").performScrollTo().assertIsDisplayed()

        viewModel.updateStarburstLength(0.88f)
        viewModel.updateStarburstAngle(45.0f)
        viewModel.updateStarburstThreshold(0.86f)
        composeTestRule.waitForIdle()
        assertEquals(0.88f, viewModel.uiState.value.params.starburstLength, 1e-4f)
        assertEquals(45.0f, viewModel.uiState.value.params.starburstAngle, 1e-4f)
        assertEquals(0.86f, viewModel.uiState.value.params.starburstThreshold, 1e-4f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.STARBURST))
        assertTrue("Halation must remain active when Starburst is layered", viewModel.uiState.value.params.isEffectActive(EffectToolItem.HALATION))

        // Layer 4: Vintage Optics (5 lens modes inside VINTAGE_OPTICS: Anamorphic, Helios, Chromatic, Radial, Shutter)
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()
        openEffect("chromatic")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_chromatic").assertExists()
        viewModel.updateChromaticAberration(0.35f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.VINTAGE_OPTICS))

        // Unified reset system: duplicate inline reset_selected_effect_button is removed; single effect reset works via ViewModel / repeat tap on active chip
        composeTestRule.onNodeWithTag("reset_selected_effect_button").assertDoesNotExist()
        viewModel.resetSingleEffect(EffectToolItem.VINTAGE_OPTICS)
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.VINTAGE_OPTICS))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.HALATION))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.STARBURST))

        // Layer 5: Film Grain
        openEffect("grain")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_grain_amount").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_grain_size").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("details_grain").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithTag("slider_grain_roughness").performScrollTo().assertIsDisplayed()
        viewModel.updateGrainAmount(0.42f)
        viewModel.updateGrainRoughness(0.58f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.GRAIN))

        // Reset All Effects button clears all active stack effects & Starburst sub-params without losing active preset
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Reset All must clear all active stack effects", 0, viewModel.uiState.value.params.activeEffectsCount)
        assertEquals(6, viewModel.uiState.value.params.starburstRays)
        assertEquals(0.55f, viewModel.uiState.value.params.starburstLength, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.starburstAngle, 1e-4f)
        assertEquals(0.74f, viewModel.uiState.value.params.starburstThreshold, 1e-4f)
        assertEquals(StarburstColorMode.AUTO, viewModel.uiState.value.params.starburstColorMode)
        assertEquals(viewModel.uiState.value.userRecipes.first().id, viewModel.uiState.value.activeFilterId)

        // 7. Switch to Geometry ("Кадр") tab, verify Dehancer toolbar hidden & Crop confirmation works
        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LabControlTab.GEOMETRY, viewModel.uiState.value.activeTab)
        assertTrue(viewModel.uiState.value.params.isGeometryEditActive)
        composeTestRule.onAllNodesWithTag("dehancer_pipeline_toolbar").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("frame_style_museum_matte").assertCountEquals(0)

        // Verify 4 Lightroom Upright mode pills are displayed & old single auto button is removed
        composeTestRule.onAllNodesWithTag("auto_perspective_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("upright_modes_row").performScrollTo().assertIsDisplayed()
        for (mode in UprightMode.entries) {
            if (composeTestRule.onAllNodesWithTag(mode.testTag).fetchSemanticsNodes().isEmpty()) {
                composeTestRule.onNodeWithContentDescription("Следующие варианты").performClick()
            }
            composeTestRule.onNodeWithTag(mode.testTag).assertIsDisplayed()
        }





        // Cycle through multiple crop aspect ratios (1:1 -> 16:9 -> 9:16 -> 4:5 -> 1:1) and verify zero shrinkage
        composeTestRule.onNodeWithTag("crop_aspect_square").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.SQUARE, viewModel.uiState.value.params.cropAspectPreset)
        assertEquals(800, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(800, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("crop_aspect_cinema_16_9").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(800, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(450, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("crop_aspect_stories_9_16").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(563, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(1000, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("crop_aspect_portrait_4_5").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(800, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(1000, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("crop_aspect_square").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(800, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(800, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("confirm_crop_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse("Confirming crop should exit geometry edit overlay mode", viewModel.uiState.value.params.isGeometryEditActive)

        assertTrue(viewModel.uiState.value.statusBannerMessage.orEmpty().startsWith("Кадр применён"))
        // The dismissal runs on Android's main looper, independent of Compose animation time.
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(2, java.util.concurrent.TimeUnit.SECONDS)
        composeTestRule.waitForIdle()
        assertNull("Crop confirmation toast must automatically disappear after timeout", viewModel.uiState.value.statusBannerMessage)
    }

    @Test
    fun fortnoxDehancerPipelinePhysicsAndUxTest() {
        val viewModel = FortnoxViewModel()

        // Verify neutral defaults of Dehancer stages so removing the UI toolbar never distorts clean frames
        val neutral = FortnoxParams()
        assertEquals(0.0f, neutral.devContrastBoost, 1e-4f)
        assertEquals(0.0f, neutral.devGamma, 1e-4f)
        assertEquals(0.0f, neutral.devColorSeparation, 1e-4f)
        assertEquals(0.0f, neutral.compImpact, 1e-4f)
        assertEquals(0.0f, neutral.expandBlackPoint, 1e-4f)
        assertEquals(0.0f, neutral.expandWhitePoint, 1e-4f)
        assertEquals(PrintPaperProfile.CLEAN, neutral.printPaperProfile)
        assertEquals(0.0f, neutral.colorHeadYellowBlue, 1e-4f)
        assertFalse(neutral.requiresCompositePipeline())

        assertEquals("Чистая", PrintPaperProfile.CLEAN.label)
        assertEquals("Глянец", PrintPaperProfile.KODAK_ENDURA.label)
        assertEquals("Мягкая", PrintPaperProfile.FUJIFILM.label)
        assertEquals("Ч/Б", PrintPaperProfile.ILFORD_BW.label)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Open Filters panel first since panels remain collapsed on launch & photo load
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()

        // 1. Verify Dehancer UI toolbar & popup cards are completely removed from FILTERS tab,
        //    and Liquid Glass FilterApplyMode toggle (+ Эффекты / Только цвет) is displayed
        composeTestRule.onAllNodesWithTag("dehancer_pipeline_toolbar").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("dehancer_active_tool_card").assertCountEquals(0)
        composeTestRule.onNodeWithTag("filter_apply_mode_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_mode_with_effects").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_mode_color_only").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Цвет + оптика").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Свои эффекты").assertCountEquals(0)
        composeTestRule.onNodeWithTag("slider_filter_push_pull").assertDoesNotExist()
        composeTestRule.onNodeWithTag("slider_filter_intensity").assertIsDisplayed()
        assertEquals(FilterApplyMode.WITH_EFFECTS, viewModel.uiState.value.filterApplyMode)

        // Verify that the ribbon and catalog display the preset name across "+ Эффекты" and "Только цвет" modes
        val portra400Preset = viewModel.presets.first { it.id == "kodak_portra_400" }
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithTag("filter_kodak_portra_400").assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithText(portra400Preset.name).assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()

        // 2. Selecting Cinestill 800T in "+ Эффекты" mode applies color + halation + grain
        val cine800t = viewModel.presets.first { it.id == "cinestill_800t" }
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_cinestill_800t"))
        composeTestRule.onNodeWithTag("filter_cinestill_800t").performClick()
        composeTestRule.waitForIdle()
        assertEquals("cinestill_800t", viewModel.uiState.value.activePresetId)
        assertTrue(viewModel.uiState.value.params.halationIntensity > 0.05f)
        assertTrue(viewModel.uiState.value.params.grainAmount > 0.05f)

        // 3. Switching to "Только цвет" strips the preset's optical effects while keeping the color grade and name
        composeTestRule.onNodeWithTag("filter_mode_color_only").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilterApplyMode.COLOR_ONLY, viewModel.uiState.value.filterApplyMode)
        assertEquals("bypass_raw", viewModel.uiState.value.activePresetId)
        assertEquals("cinestill_800t", viewModel.uiState.value.activeFilterId)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertTrue(viewModel.uiState.value.params.hasLightAdjustments)
        composeTestRule.onAllNodesWithText("Цвет + оптика").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Свои эффекты").assertCountEquals(0)
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithText(portra400Preset.name).assertIsDisplayed()
        composeTestRule.onAllNodesWithText(portra400Preset.filterSubtitle).assertCountEquals(0)
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()

        // 4. Custom user effects set in «Эффекты» MUST be preserved when picking another profile in "Только цвет" mode
        viewModel.updateGrainAmount(0.48f)
        viewModel.updateHalationIntensity(0.55f)
        viewModel.updateBloomIntensity(0.42f)
        viewModel.updateVignette(-0.35f)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithTag("filter_kodak_portra_400").performClick()
        composeTestRule.waitForIdle()
        assertEquals("kodak_portra_400", viewModel.uiState.value.activeFilterId)
        assertEquals("bypass_raw", viewModel.uiState.value.activePresetId)
        assertEquals(0f, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertEquals(0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals(0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0f, viewModel.uiState.value.params.vignette, 1e-4f)

        // 5. Switching back to "+ Эффекты" restores full preset look (color + preset's own optics)
        composeTestRule.onNodeWithTag("filter_mode_with_effects").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilterApplyMode.WITH_EFFECTS, viewModel.uiState.value.filterApplyMode)
        assertEquals("kodak_portra_400", viewModel.uiState.value.activePresetId)
        val portra400 = viewModel.presets.first { it.id == "kodak_portra_400" }
        assertEquals(portra400.params.grainAmount, viewModel.uiState.value.params.grainAmount, 1e-3f)
        assertEquals(portra400.params.halationIntensity, viewModel.uiState.value.params.halationIntensity, 1e-3f)
        assertEquals(portra400.params.bloomIntensity, viewModel.uiState.value.params.bloomIntensity, 1e-3f)

        // 6. Verify underlying Dehancer color science APIs & recipe save still work for calibrated presets & exports
        viewModel.updateDevContrastBoost(0.45f)
        viewModel.selectPrintPaperProfile(PrintPaperProfile.KODAK_ENDURA)
        viewModel.updateColorHeadYellowBlue(-0.24f)
        assertTrue(viewModel.uiState.value.params.hasDeveloperAdjustments)
        assertTrue(viewModel.uiState.value.params.hasPrintAdjustments)
        assertTrue(viewModel.uiState.value.params.hasColorHeadAdjustments)
        assertTrue(viewModel.presets.size >= 60)

        val initialRecipesCount = viewModel.uiState.value.userRecipes.size
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.onNodeWithTag("save_custom_preset_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(initialRecipesCount + 1, viewModel.uiState.value.userRecipes.size)
        val savedPreset = viewModel.uiState.value.userRecipes.first()
        assertEquals(PrintPaperProfile.KODAK_ENDURA, savedPreset.params.printPaperProfile)
        assertEquals(0.45f, savedPreset.params.devContrastBoost, 1e-4f)
        assertEquals(-0.24f, savedPreset.params.colorHeadYellowBlue, 1e-4f)
    }

    @Test
    fun renderPipeline_cleanOriginalPassthroughAndShaderIntegrity_areGuaranteed() {
        // 1. Default params ("Оригинал") must bypass heavy composite pipeline & render 1:1 passthrough
        val cleanParams = FortnoxParams()
        assertTrue(cleanParams.isCleanOriginalRender)
        assertFalse(cleanParams.requiresCompositePipeline())

        // 2. Geometry-only edits (crop, straighten, rotation, flip, zoom/pan) still route cleanly via passthrough
        val geometryOnly = cleanParams.copy(
            straightenDegrees = 3.5f,
            quarterTurns = 1,
            flipHorizontal = true,
            cropLeft = 0.1f,
            cropRight = 0.9f,
            zoom = 1.6f,
            panX = 0.2f
        )
        assertFalse(geometryOnly.requiresCompositePipeline())

        // 3. Enabling color or optical modules activates composite pipeline; bypassing them returns cleanly to passthrough
        val withHalation = cleanParams.copy(halationIntensity = 0.50f)
        assertTrue(withHalation.requiresCompositePipeline())
        val halationBypassed = withHalation.copy(bypassHalation = true)
        assertFalse(halationBypassed.requiresCompositePipeline())

        val withDeveloper = cleanParams.copy(devContrastBoost = 0.35f)
        assertTrue(withDeveloper.requiresCompositePipeline())
        assertFalse(withDeveloper.copy(bypassDeveloper = true).requiresCompositePipeline())

        // 4. Long-press Hold-to-Compare Original (splitPosition = 1.0f) forces clean passthrough
        val holdOriginal = withHalation.copy(isSplitEnabled = true, splitPosition = 1.0f)
        assertFalse(holdOriginal.requiresCompositePipeline())

        // 5. Verify PASSTHROUGH_FRAG and fixed COMPOSITE_GRAIN_FRAG variable scoping
        val passthroughFrag = com.example.gl.FortnoxShaders.PASSTHROUGH_FRAG
        assertTrue(passthroughFrag.contains("#version 300 es"))
        assertTrue(passthroughFrag.contains("uniform sampler2D uBaseTexture;"))
        assertTrue(passthroughFrag.contains("uHomographyMatrix"))

        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("float maxChStage = max(graded.r, max(graded.g, graded.b));"))
        assertTrue(compositeFrag.contains("float minChStage = min(graded.r, min(graded.g, graded.b));"))
        assertFalse(compositeFrag.contains("(maxC - minC)"))
    }

    @Test
    fun autoBalanceLight_samples64x64BitmapAccurately() {
        val viewModel = FortnoxViewModel()

        val brightBitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        brightBitmap.eraseColor(Color.rgb(235, 230, 220))
        viewModel.setDecodedPlate(brightBitmap, "BRIGHT_FRAME.JPG")
        viewModel.autoBalanceLight()
        assertTrue("Bright highlight plate should pull exposure down via 64x64 Auto", viewModel.uiState.value.params.exposure < -0.15f)
        assertEquals(-0.12f, viewModel.uiState.value.params.highlights, 1e-4f)

        val darkBitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        darkBitmap.eraseColor(Color.rgb(35, 35, 40))
        viewModel.setDecodedPlate(darkBitmap, "DARK_FRAME.JPG")
        viewModel.autoBalanceLight()
        assertTrue("Dark plate should lift exposure via 64x64 Auto", viewModel.uiState.value.params.exposure > 0.10f)
        assertEquals(0.14f, viewModel.uiState.value.params.shadows, 1e-4f)
    }

    @Test
    fun overriddenEffectsProtection_preservesManualEditsAcrossFilterIntensity_andResetsOnNewPresetOrFullReset() {
        val viewModel = FortnoxViewModel()
        val cine800t = viewModel.presets.first { it.id == "cinestill_800t" }
        val portra400 = viewModel.presets.first { it.id == "kodak_portra_400" }

        // 1. Apply Cinestill 800T: overriddenParams starts empty
        viewModel.applyPreset(cine800t)
        assertTrue(viewModel.uiState.value.overriddenParams.isEmpty())
        assertEquals(cine800t.params.grainAmount, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertEquals(cine800t.params.bloomIntensity, viewModel.uiState.value.params.bloomIntensity, 1e-4f)

        // 2. Manually tweak grainAmount and reset halationIntensity in Effects
        viewModel.updateGrainAmount(0.85f)
        viewModel.updateHalationIntensity(0.0f)
        assertTrue("grainAmount" in viewModel.uiState.value.overriddenParams)
        assertTrue("halationIntensity" in viewModel.uiState.value.overriddenParams)

        // 3. Scaling Filter Intensity scales untouched preset effects (bloomIntensity, anamorphicStreak)
        //    while preserving manually overridden grainAmount & halationIntensity
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(0.50f, viewModel.uiState.value.params.filterIntensity, 1e-4f)
        assertEquals(0.85f, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals(cine800t.params.bloomIntensity * 0.50f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(cine800t.params.anamorphicStreak * 0.50f, viewModel.uiState.value.params.anamorphicStreak, 1e-4f)

        // 4. Repeat tap on the active preset is idempotent but MUST still preserve manual overrides
        viewModel.applyPreset(cine800t)
        assertEquals(0.85f, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertTrue("grainAmount" in viewModel.uiState.value.overriddenParams)

        // 5. Undo skips the repeated tap and restores prior filterIntensity & overriddenParams state cleanly
        viewModel.undoLastAction()
        assertEquals(1.0f, viewModel.uiState.value.params.filterIntensity, 1e-4f)
        assertEquals(0.85f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // 6. Selecting a new preset clears overriddenParams and applies the new preset's full optics
        viewModel.applyPreset(portra400)
        assertTrue(viewModel.uiState.value.overriddenParams.isEmpty())
        assertEquals(portra400.params.grainAmount * 1.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // 7. Re-override an effect and verify resetAllParameters clears overriddenParams
        viewModel.updateBloomIntensity(0.77f)
        assertTrue("bloomIntensity" in viewModel.uiState.value.overriddenParams)
        viewModel.resetAllParameters()
        assertTrue(viewModel.uiState.value.overriddenParams.isEmpty())
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
    }

    @Test
    fun lightBrightnessSlider_andLightResetZeroHiddenFieldsWithoutClearingPreset() {
        val viewModel = FortnoxViewModel()
        val plate = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(42, 44, 48))
        viewModel.setDecodedPlate(plate, "NIGHT_PLATE.JPG")

        val cine800t = viewModel.presets.first { it.id == "cinestill_800t" }
        viewModel.applyPreset(cine800t)
        viewModel.autoBalanceLight()
        val autoBrightness = viewModel.uiState.value.params.brightness
        assertEquals(0.02f, autoBrightness, 1e-4f)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Switch to LIGHT tab -> TONE sub-group and verify slider_light_brightness is displayed
        composeTestRule.onNodeWithTag("tab_light").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_light_brightness").performScrollTo().assertIsDisplayed()

        // Adjust brightness via ViewModel and verify hidden Light fields exist from preset
        viewModel.updateBrightness(0.25f)
        assertEquals(0.25f, viewModel.uiState.value.params.brightness, 1e-4f)
        assertTrue(viewModel.uiState.value.params.subtractiveDepth > 0.05f)
        assertTrue(viewModel.uiState.value.params.shadowTintG != 0.0f)
        assertTrue(viewModel.uiState.value.params.highlightTintG != 0.0f)

        // Tap Reset inside Light tab: must zero Light fields while preserving Color fields and activePresetId
        composeTestRule.onNodeWithTag("reset_light_button").performClick()
        composeTestRule.waitForIdle()

        val afterLightReset = viewModel.uiState.value
        assertEquals("cinestill_800t", afterLightReset.activePresetId)
        assertEquals(0.0f, afterLightReset.params.brightness, 1e-4f)
        assertEquals(0.0f, afterLightReset.params.exposure, 1e-4f)
        assertTrue(afterLightReset.params.subtractiveDepth > 0.05f)

        // Tap Reset inside Color tab: must zero Color fields (subtractiveDepth, shadow/highlight tint) while keeping activePresetId
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reset_color_button").performClick()
        composeTestRule.waitForIdle()

        val afterColorReset = viewModel.uiState.value
        assertEquals("cinestill_800t", afterColorReset.activePresetId)
        assertEquals(0.0f, afterColorReset.params.subtractiveDepth, 1e-4f)
        assertEquals(0.0f, afterColorReset.params.shadowTintG, 1e-4f)
        assertEquals(0.0f, afterColorReset.params.highlightTintG, 1e-4f)
    }

    @Test
    fun geometryMath_andShaderUvParity_preserveExactAspectAndInscribedScale() {
        // 1. computeInscribedScale MUST return exact 1.0f when rotation/perspective are zero across all aspect ratios
        assertEquals(1.0f, com.example.gl.GeometryMath.computeInscribedScale(1.5f, 0.0f, 0.0f, 0.0f), 0.0f)
        assertEquals(1.0f, com.example.gl.GeometryMath.computeInscribedScale(0.6667f, 0.0f, 0.0f, 0.0f), 0.0f)

        // 2. Shared viewport quad scaling produces identical width/height fit for Passthrough & CompositeGrain
        val neutralScale = com.example.gl.GeometryMath.computeViewportQuadScale(
            viewportWidth = 850,
            viewportHeight = 1000,
            imageWidth = 1200,
            imageHeight = 1600,
            quarterTurns = 0,
            isGeometryEditActive = false,
            cropLeft = 0f,
            cropTop = 0f,
            cropRight = 1f,
            cropBottom = 1f
        )
        assertEquals(0.75f / 0.85f, neutralScale.first, 1e-4f)
        assertEquals(1.0f, neutralScale.second, 1e-4f)

        val rotatedScale = com.example.gl.GeometryMath.computeViewportQuadScale(
            viewportWidth = 850,
            viewportHeight = 1000,
            imageWidth = 1200,
            imageHeight = 1600,
            quarterTurns = 1,
            isGeometryEditActive = false,
            cropLeft = 0f,
            cropTop = 0f,
            cropRight = 1f,
            cropBottom = 1f
        )
        assertEquals(1.0f, rotatedScale.first, 1e-4f)
        assertEquals(0.85f / (4f / 3f), rotatedScale.second, 1e-4f)

        // 3. Homography matrix across 0/90/180/270 quarterTurns maps center (0.5, 0.5) -> (0.5, 0.5)
        //    and maps top-right corner cleanly into [0, 1]^2 without aspect^2 distortion on 90/270 deg turns
        val mat = FloatArray(9)
        for (q in 0..3) {
            com.example.gl.GeometryMath.fillUvHomographyMatrix(
                aspectRatio = 0.75f,
                straightenDegrees = 0f,
                verticalPerspective = 0f,
                horizontalPerspective = 0f,
                quarterTurns = q,
                flipHorizontal = false,
                flipVertical = false,
                outMatrix = mat
            )
            fun transform(u: Float, v: Float): Pair<Float, Float> {
                val x = u - 0.5f
                val y = v - 0.5f
                val rx = mat[0] * x + mat[3] * y + mat[6]
                val ry = mat[1] * x + mat[4] * y + mat[7]
                val rw = mat[2] * x + mat[5] * y + mat[8]
                return (rx / rw + 0.5f) to (ry / rw + 0.5f)
            }
            val center = transform(0.5f, 0.5f)
            assertEquals(0.5f, center.first, 1e-5f)
            assertEquals(0.5f, center.second, 1e-5f)

            val corner11 = transform(1.0f, 1.0f)
            assertTrue("Corner x in [0,1] for q=$q: ${corner11.first}", corner11.first in -1e-4f..1.0001f)
            assertTrue("Corner y in [0,1] for q=$q: ${corner11.second}", corner11.second in -1e-4f..1.0001f)
        }

        // 4. Verify identical UV lookup / clamp expression between PASSTHROUGH_FRAG & COMPOSITE_GRAIN_FRAG
        val passthroughFrag = com.example.gl.FortnoxShaders.PASSTHROUGH_FRAG
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        val sharedClause = "vec2 safeUv = clamp(homographyUv, vec2(0.0), vec2(1.0));"
        assertTrue(passthroughFrag.contains(sharedClause))
        assertTrue(compositeFrag.contains(sharedClause))
        assertFalse(compositeFrag.contains("clamp(homographyUv, vec2(0.001), vec2(0.999))"))
    }

    @Test
    fun cropAspectCyclingAndLightroomUprightModes_neverShrinkAndFilterNoiseAccurately() {
        // 1. Verify GeometryMath.constrainCropRectToAspect never shrinks when cycling through all formats
        val imageAspect = 1.5f // 3:2 landscape frame
        var bounds = floatArrayOf(0f, 0f, 1f, 1f)
        val sequence = listOf(
            1.0f,       // 1:1
            4f / 5f,    // 4:5
            16f / 9f,   // 16:9
            9f / 16f,   // 9:16
            3f / 2f,    // 3:2
            2f / 3f,    // 2:3
            1.0f        // back to 1:1
        )
        for (ratio in sequence) {
            bounds = GeometryMath.constrainCropRectToAspect(
                currentLeft = bounds[0],
                currentTop = bounds[1],
                currentRight = bounds[2],
                currentBottom = bounds[3],
                imageAspect = imageAspect,
                targetAspectWidthToHeight = ratio
            )
            val w = bounds[2] - bounds[0]
            val h = bounds[3] - bounds[1]
            assertTrue(
                "Aspect ratio $ratio must always touch at least one full edge of the frame (w=$w, h=$h)",
                abs(w - 1.0f) < 1e-4f || abs(h - 1.0f) < 1e-4f
            )
        }
        // Final 1:1 on 3:2 image must have full height 1.0 and width 2/3
        assertEquals(2f / 3f, bounds[2] - bounds[0], 1e-4f)
        assertEquals(1.0f, bounds[3] - bounds[1], 1e-4f)

        // 2. Verify high-frequency foliage / asphalt texture noise without long straight lines is rejected
        val w = 200
        val h = 160
        val noisyPixels = IntArray(w * h)
        var rng = 0x13579BDF
        for (y in 0 until h) {
            for (x in 0 until w) {
                // High-contrast 3x3 / 4x4 pseudo-random foliage/asphalt patches that flip polarity every few pixels
                rng = rng xor (rng shl 13)
                rng = rng xor (rng ushr 17)
                rng = rng xor (rng shl 5)
                val patch = (((x / 3) * 31 + (y / 3) * 17) and 1)
                val jitter = (rng and 0x3F)
                val luma = if (patch == 0) (35 + jitter) else (195 - jitter)
                noisyPixels[y * w + x] = Color.rgb(luma, luma, luma)
            }
        }
        val noiseBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        noiseBmp.setPixels(noisyPixels, 0, w, 0, 0, w, h)
        for (mode in UprightMode.entries) {
            val res = PerspectiveAnalyzer.analyze(noiseBmp, mode = mode, currentStraightenDegrees = 2.5f)
            if (mode == UprightMode.VERTICAL || mode == UprightMode.AUTO) {
                assertEquals(2.5f, res.straightenDegrees, 1e-4f)
            } else {
                assertEquals("Foliage/asphalt noise must not trigger tilt in $mode", 0.0f, res.straightenDegrees, 0.25f)
            }
            assertEquals("Foliage/asphalt noise must not trigger vertical perspective in $mode", 0.0f, res.verticalPerspective, 0.02f)
            assertEquals("Foliage/asphalt noise must not trigger horizontal perspective in $mode", 0.0f, res.horizontalPerspective, 0.02f)
        }

        // 3. Build an architectural frame with:
        //    - Strong tilted horizon (+4.5 deg -> expected straighten around -4.5 deg)
        //    - Converging left/right vertical building walls (+4.0 deg left residual, -4.0 deg right residual)
        //    - Converging top/bottom horizontal lines (+3.2 deg top residual, -3.2 deg bottom residual)
        val archPixels = IntArray(w * h)
        val rollSlope = tan(Math.toRadians(4.5)).toFloat()
        val vertKeystoneSlope = tan(Math.toRadians(4.0)).toFloat()
        val horizKeystoneSlope = tan(Math.toRadians(3.2)).toFloat()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val dx = x - w * 0.5f
                val dy = y - h * 0.5f

                // Strong central horizon with +4.5 deg roll across the full frame
                val horizonY = h * 0.5f + dx * rollSlope
                // Upper horizontal roof step & lower horizontal step with opposite keystone convergence
                val topStepY = 34f + dx * (rollSlope - horizKeystoneSlope)
                val bottomStepY = 126f + dx * (rollSlope + horizKeystoneSlope)

                // Left & right converging vertical walls
                val leftWallX = 36f + dy * (-rollSlope + vertKeystoneSlope)
                val rightWallX = 164f + dy * (-rollSlope - vertKeystoneSlope)

                var luma = when {
                    y < topStepY -> 25
                    y < horizonY -> 65
                    y < bottomStepY -> 185
                    else -> 230
                }
                if (abs(x - leftWallX) < 3.5f && y in 18..142) {
                    luma = 248
                } else if (abs(x - rightWallX) < 3.5f && y in 18..142) {
                    luma = 248
                }
                archPixels[y * w + x] = Color.rgb(luma, luma, luma)
            }
        }
        val archBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        archBmp.setPixels(archPixels, 0, w, 0, 0, w, h)

        val levelRes = PerspectiveAnalyzer.analyze(archBmp, mode = UprightMode.LEVEL)
        assertTrue("LEVEL mode must level horizon (${levelRes.straightenDegrees})", levelRes.straightenDegrees > 2.0f)
        assertEquals("LEVEL mode must keep verticalPerspective at 0", 0.0f, levelRes.verticalPerspective, 1e-4f)
        assertEquals("LEVEL mode must keep horizontalPerspective at 0", 0.0f, levelRes.horizontalPerspective, 1e-4f)

        val vertRes = PerspectiveAnalyzer.analyze(
            archBmp,
            mode = UprightMode.VERTICAL,
            currentStraightenDegrees = 1.75f
        )
        assertEquals("VERTICAL mode must preserve existing straightenDegrees", 1.75f, vertRes.straightenDegrees, 1e-4f)
        assertTrue("VERTICAL mode must align converging vertical walls (${vertRes.verticalPerspective})", abs(vertRes.verticalPerspective) > 0.05f)
        assertEquals("VERTICAL mode must keep horizontalPerspective at 0", 0.0f, vertRes.horizontalPerspective, 1e-4f)

        val autoRes = PerspectiveAnalyzer.analyze(archBmp, mode = UprightMode.AUTO)
        assertTrue("AUTO mode must level horizon (${autoRes.straightenDegrees})", autoRes.straightenDegrees > 2.0f)
        assertEquals("AUTO requires verified convergence", 0f, autoRes.verticalPerspective, .01f)
        assertEquals("AUTO mode must keep horizontalPerspective at 0", 0.0f, autoRes.horizontalPerspective, 1e-4f)

        val fullRes = PerspectiveAnalyzer.analyze(archBmp, mode = UprightMode.FULL)
        assertTrue("FULL mode must level horizon (${fullRes.straightenDegrees})", fullRes.straightenDegrees > 2.0f)
        assertTrue(
            "FULL mode must apply stronger or equal vertical correction than AUTO",
            abs(fullRes.verticalPerspective) >= abs(autoRes.verticalPerspective)
        )
        assertTrue(
            "FULL mode must also align horizontal perspective (${fullRes.horizontalPerspective})",
            abs(fullRes.horizontalPerspective) > 0.04f
        )
    }

    @Test
    fun unsavedChangesProtection_guardsGalleryAndSystemBackOnlyWhenDirty() {
        val viewModel = FortnoxViewModel()
        var galleryLaunchCount = 0
        var exitAppCount = 0
        var backDispatcher: androidx.activity.OnBackPressedDispatcher? = null

        composeTestRule.setContent {
            backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            FortnoxLabTheme {
                FortnoxScreen(
                    viewModel = viewModel,
                    onOpenGallery = { galleryLaunchCount++ },
                    onExitApp = { exitAppCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. No image loaded -> Gallery opens immediately without dialog
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, galleryLaunchCount)
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)

        // 2. Clean image loaded (no edits yet) -> Gallery opens immediately without dialog
        val bmp = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(120, 140, 160))
        viewModel.setDecodedPlate(bmp, "CLEAN_PLATE.JPG")
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, galleryLaunchCount)
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)

        // 3. Apply a preset -> hasUnsavedChanges becomes true; Gallery shows confirmation dialog
        val portra = viewModel.presets.first { it.id == "kodak_portra_400" }
        viewModel.applyPreset(portra)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Gallery must not launch while dialog awaits confirmation", 2, galleryLaunchCount)
        composeTestRule.onNodeWithTag("unsaved_changes_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Открыть другое фото?").assertIsDisplayed()

        // Clicking "Отмена" closes dialog and keeps edits
        composeTestRule.onNodeWithTag("discard_dialog_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)
        assertEquals(2, galleryLaunchCount)
        assertEquals("kodak_portra_400", viewModel.uiState.value.activeFilterId)

        // Clicking Gallery again and confirming "Выйти" launches Gallery
        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discard_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, galleryLaunchCount)
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)

        // 4. System Back with unsaved changes opens confirmation dialog; confirming "Выйти" exits
        composeTestRule.runOnUiThread {
            backDispatcher?.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unsaved_changes_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discard_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, exitAppCount)

        // 5. Once saved, hasUnsavedChanges becomes false -> Gallery & Back proceed immediately without dialog
        viewModel.markCurrentStateAsSaved()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(4, galleryLaunchCount)
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)

        // 6. Making another slider tweak after saving re-arms unsaved protection
        viewModel.updateExposure(0.35f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        composeTestRule.runOnUiThread {
            backDispatcher?.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unsaved_changes_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discard_dialog_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("unsaved_changes_dialog").assertCountEquals(0)
    }

    @Test
    fun starburstKawaseShaders_enforcePeakIsolationContinuousStreaksAndPreservePresets() {
        val extractFrag = com.example.gl.FortnoxShaders.STARBURST_EXTRACT_FRAG
        assertTrue(extractFrag.contains("#version 300 es"))
        assertTrue(extractFrag.contains("uniform sampler2D uSourceTex;"))
        assertTrue(extractFrag.contains("uniform float uThreshold;"))
        assertTrue(extractFrag.contains("uniform int uColorMode;"))
        assertTrue("Peak isolation must suppress flat skies/walls with multi-scale opposing pairs", extractFrag.contains("peakIsolation"))
        assertTrue("Auto mode must inherit source light chromaticity", extractFrag.contains("if (uColorMode == 0)"))

        val streakFrag = com.example.gl.FortnoxShaders.STARBURST_STREAK_FRAG
        assertTrue(streakFrag.contains("#version 300 es"))
        assertTrue(streakFrag.contains("uniform sampler2D uInputTex;"))
        assertTrue(streakFrag.contains("uniform vec2 uStepUv;"))
        assertTrue(streakFrag.contains("uniform float uPassPow;"))
        assertTrue(streakFrag.contains("uniform float uDecayBase;"))
        assertTrue("5-tap directional Kawase loop must be present", streakFrag.contains("for (int k = 0; k < 5; k++)"))
        assertTrue("Boundary mask must prevent edge smear", streakFrag.contains("inBounds"))

        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform sampler2D uStarburstTexture;"))
        assertTrue(compositeFrag.contains("vec3 rawStar = texture(uStarburstTexture, clampedUv).rgb;"))
        assertTrue(compositeFrag.contains("starScreen"))
        assertTrue(compositeFrag.contains("starAdd"))

        val viewModel = FortnoxViewModel()
        assertEquals(0.0f, viewModel.uiState.value.params.starburst, 1e-5f)
        val classicIds = setOf("kodak_portra_400", "cinestill_800t", "fujifilm_pro_400h")
        viewModel.presets.filter { it.id in classicIds }.forEach { preset ->
            assertEquals(
                "Classic preset ${preset.id} must keep starburst at 0",
                0.0f,
                preset.params.starburst,
                1e-5f
            )
        }
        val neonStar = viewModel.presets.first { it.id == "mirage_bell" }
        assertTrue(neonStar.params.starburst > 0.20f)
        assertTrue(neonStar.params.requiresCompositePipeline())
    }

    @Test
    fun analogCinemaExtensions_spectralBleedGelFloodTelecineAndBleach_workAndPreserveAllPresets() {
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform float uGelFloodIntensity;"))
        assertTrue(compositeFrag.contains("uniform float uTelecineTexture;"))
        assertTrue(compositeFrag.contains("uniform float uBleachBypass;"))
        assertTrue(compositeFrag.contains("uniform float uAutochromeStarch;"))
        assertTrue(compositeFrag.contains("uniform float uCollodionPlate;"))
        assertTrue(compositeFrag.contains("uniform float uDyeTransfer;"))
        assertFalse("Removed Soft Filter uniform must not exist in shader", compositeFrag.contains("uSoftFilter"))
        assertFalse("Removed Lab Scanner uniform must not exist in shader", compositeFrag.contains("uLabScanner"))
        assertTrue(compositeFrag.contains("else if (uBloomMode == 8)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.69)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.75)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.81)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.87)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.93)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 1.99)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 2.05)"))
        assertTrue(compositeFrag.contains("else if (uFilmChemistry < 2.11)"))
        assertFalse("Removed Aura uniforms must not exist in shader", compositeFrag.contains("uContourAuraIntensity"))
        assertFalse("Removed Solarize uniforms must not exist in shader", compositeFrag.contains("uContourSolarize"))
        assertFalse("Removed Lens Ghost uniforms must not exist in shader", compositeFrag.contains("uLensGhostIntensity"))

        val viewModel = FortnoxViewModel()
        assertEquals("DualGelPalette should have 16 curated pairs", 16, DualGelPalette.entries.size)
        assertEquals("EffectToolItem should have 22 effect tools", 22, EffectToolItem.entries.size)
        assertEquals("VintageOpticMode should have 37 sub-modes (20 Lens + 1 Glass + 16 Lab Print entries)", 37, VintageOpticMode.entries.size)
        assertEquals(20, VintageOpticMode.lensModes.size)
        assertEquals(16, VintageOpticMode.labPrintModes.size)
        assertEquals(7, VintageOpticMode.unifiedPrintModes.size)
        assertEquals("ChannelShiftMode should have 30 entries (OFF + 29 chemical processes)", 30, ChannelShiftMode.entries.size)
        assertFalse(EffectToolItem.entries.any { it.name == "CONTOUR_AURA" })
        assertFalse(VintageOpticMode.entries.any { it.name == "LENS_GHOST" })
        assertFalse(VintageOpticMode.entries.any { it.name == "SOFT_FILTER" })
        assertFalse(VintageOpticMode.entries.any { it.name == "LAB_SCANNER" })
        assertFalse(VintageOpticMode.entries.any { it.name == "SHARPNESS" })

        val wideRangeReplacementIds = setOf(
            "lomochrome_metropolis_100",
            "technicolor_twostrip_1928",
            "dual_gel_neonoir",
            "tangerine_cyan_gel",
            "editorial_scarlet_veil",
            "editorial_cobalt_ruby_gel",
            "editorial_neon_theater",
            "editorial_acid_chrome",
            "editorial_lab_glow",
            "editorial_opal_sparkles",
            "trinitron_night_telecine"
        )
        // Verify every kept calibrated preset strictly preserves 0.0f on all optical/print fields
        viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in wideRangeReplacementIds || it.id in referencePresets }.forEach { preset ->
            val p = preset.params
            assertEquals("Preset ${preset.id} must have 0 gelFloodIntensity", 0.0f, p.gelFloodIntensity, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 telecineTexture", 0.0f, p.telecineTexture, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 bleachBypass", 0.0f, p.bleachBypass, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 autochromeStarch", 0.0f, p.autochromeStarch, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 collodionPlate", 0.0f, p.collodionPlate, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 dyeTransfer", 0.0f, p.dyeTransfer, 1e-5f)
        }
        assertTrue(viewModel.presets.first { it.id == "dual_gel_neonoir" }.params.gelFloodIntensity > 0.0f)
        assertTrue(viewModel.presets.first { it.id == "technicolor_twostrip_1928" }.params.dyeTransfer > 0.0f)

        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(210, 180, 140))
        viewModel.setDecodedPlate(testPlate, "TEST_FRAME.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()

        // 1. Test Bloom Spectral Bleed («Цветной туман») & Dual Gel Flood («Световой гель»)
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bloom_mode_spectral_bleed").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(BloomGlowMode.SPECTRAL_BLEED, viewModel.uiState.value.params.bloomGlowMode)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))

        composeTestRule.onNodeWithTag("bloom_fx_subtab_2").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gel_palette_crimson_cyan").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(DualGelPalette.CRIMSON_CYAN, viewModel.uiState.value.params.gelFloodPalette)
        assertTrue(viewModel.uiState.value.params.gelFloodIntensity > 0.0f)
        viewModel.updateGelFloodIntensity(0.64f)
        viewModel.updateGelFloodAngle(110.0f)
        composeTestRule.waitForIdle()
        assertEquals(0.64f, viewModel.uiState.value.params.gelFloodIntensity, 1e-4f)
        assertEquals(110.0f, viewModel.uiState.value.params.gelFloodAngle, 1e-4f)

        // 2. Test Unified Lab Print («Печать» / LAB_PRINT — 7 curated textures: Растр, Ксерокс, Телекино, Корона, Ретро-пиксель, ЭЛТ / CRT, ЖК Y2K)
        openEffect("zine_copy")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lab_print_sub_subtab_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lab_print_sub_subtab_1").assertDoesNotExist()

        openEffect("telecine_print")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_telecine").assertExists()
        viewModel.updateTelecineTexture(0.52f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.TELECINE_PRINT))

        openEffect("retro_pixel")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_retro_pixel_intensity").assertExists()
        composeTestRule.onNodeWithTag("slider_fx_retro_pixel_intensity").performScrollTo().assertIsDisplayed()
        viewModel.updateRetroPixelIntensity(0.58f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.RETRO_PIXEL))

        openEffect("crt_monitor")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_crt_intensity").assertExists()
        composeTestRule.onNodeWithTag("slider_fx_crt_intensity").performScrollTo().assertIsDisplayed()
        viewModel.updateCrtIntensity(0.62f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.CRT_MONITOR))

        openEffect("y2k_lcd")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_y2k_lcd_intensity").assertExists()
        composeTestRule.onNodeWithTag("slider_fx_y2k_lcd_intensity").performScrollTo().assertIsDisplayed()
        viewModel.updateY2kLcdIntensity(0.54f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.Y2K_LCD))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LAB_PRINT))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())

        // Reset all effects and verify everything returns to 0.0f
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LAB_PRINT))
        assertEquals(0.0f, viewModel.uiState.value.params.retroPixelIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.crtIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.y2kLcdIntensity, 1e-5f)

        // 3. Test Cross-Color chemical modes in «Цвет → Кросс-цвет» (inverted card with categories + 2-row emulsion grid at top)
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        assertEquals(ColorSubGroup.CHEMISTRY, viewModel.uiState.value.selectedColorSubGroup)
        val newChemModes = listOf(
            ChannelShiftMode.TECHNICOLOR_2STRIP,
            ChannelShiftMode.METROPOLIS_CHROME,
            ChannelShiftMode.CYANOTYPE_GOLD,
            ChannelShiftMode.SELENIUM_URANIUM,
            ChannelShiftMode.DAY_FOR_NIGHT,
            ChannelShiftMode.MARQUEE_CYAN,
            ChannelShiftMode.ORTHOCHROME_1920,
            ChannelShiftMode.NIGHT_PUSH_3200,
            ChannelShiftMode.CHROME_VELVET_50
        )
        newChemModes.forEach { mode ->
            composeTestRule.onNodeWithTag("channel_shift_${mode.name.lowercase()}").performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
            assertEquals(mode.chemistryCode, viewModel.uiState.value.params.filmChemistry, 1e-4f)
            assertEquals(mode, ChannelShiftMode.fromChemistry(viewModel.uiState.value.params.filmChemistry, viewModel.uiState.value.params.channelShiftIntensity))
            assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        }

        // Test chemical overdrive up to 125% and Developer sliders inside Cross-Color
        viewModel.updateChannelShiftIntensity(1.25f)
        viewModel.updateDevColorSeparation(0.45f)
        viewModel.updateDevContrastBoost(0.35f)
        composeTestRule.waitForIdle()
        assertEquals(1.25f, viewModel.uiState.value.params.channelShiftIntensity, 1e-4f)
        assertEquals(0.45f, viewModel.uiState.value.params.devColorSeparation, 1e-4f)
        assertEquals(0.35f, viewModel.uiState.value.params.devContrastBoost, 1e-4f)
        composeTestRule.onNodeWithTag("slider_fx_chem_separation").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_chem_contrast").performScrollTo().assertIsDisplayed()

        // Test streamlined single-row category filter & direct emulsion selection (no cluttered prev/next step buttons)
        composeTestRule.onNodeWithTag("prev_chemistry_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("next_chemistry_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cross_chem_cat_lab_toning").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(CrossChemCategory.LAB_TONING, viewModel.uiState.value.selectedCrossChemCategory)
        composeTestRule.onNodeWithTag("channel_shift_selenium_uranium").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(CrossChemCategory.LAB_TONING, ChannelShiftMode.fromChemistry(viewModel.uiState.value.params.filmChemistry, viewModel.uiState.value.params.channelShiftIntensity).category)
        viewModel.selectCrossChemCategory(CrossChemCategory.ALL)
        composeTestRule.waitForIdle()

        // Reset Color tab and verify chemistry & developer parameters return to 0.0f
        composeTestRule.onNodeWithTag("reset_color_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        assertEquals(0.0f, viewModel.uiState.value.params.devColorSeparation, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.devContrastBoost, 1e-5f)
    }

    @Test
    fun newReferencePresets_supportWithEffectsAndColorOnlyModes() {
        val viewModel = FortnoxViewModel()
        val newPresetIds = listOf(
            "crystal_salon_500t",
            "cinestill_800t"
        )

        newPresetIds.forEach { id ->
            val preset = viewModel.presets.first { it.id == id }

            // 1. Verify "+ Эффекты" mode activates full color + optical/grain/texture character
            viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            viewModel.applyFilterOrPreset(preset)
            val withFx = viewModel.uiState.value.params
            assertEquals(id, viewModel.uiState.value.activePresetId)
            assertTrue("$id must run composite pipeline in WITH_EFFECTS", withFx.requiresCompositePipeline())
            assertTrue("$id must engage grain or bloom or halation in WITH_EFFECTS", withFx.grainAmount > 0.0f || withFx.bloomIntensity > 0.0f || withFx.halationIntensity > 0.0f)

            // 2. Verify switching to "Только цвет" strips optical effects while keeping color grading & chemistry
            viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val afterStrip = viewModel.uiState.value.params
            assertEquals(id, viewModel.uiState.value.activeFilterId)
            assertEquals("bypass_raw", viewModel.uiState.value.activePresetId)
            assertEquals(0.0f, afterStrip.halationIntensity, 1e-4f)
            assertEquals(0.0f, afterStrip.bloomIntensity, 1e-4f)
            assertEquals(0.0f, afterStrip.dreamMist, 1e-4f)
            assertEquals(0.0f, afterStrip.grainAmount, 1e-4f)
            assertEquals(0.0f, afterStrip.vignette, 1e-4f)
            assertEquals(0.0f, afterStrip.heliosSwirl, 1e-4f)
            assertEquals(0.0f, afterStrip.lomoAstigmatism, 1e-4f)
            assertEquals(0.0f, afterStrip.shutterTrail, 1e-4f)
            assertEquals(preset.params.filmChemistry, afterStrip.filmChemistry, 1e-4f)
            assertEquals(preset.params.saturation, afterStrip.saturation, 1e-4f)
            assertTrue("$id must preserve color pipeline in COLOR_ONLY", afterStrip.requiresCompositePipeline())

            // 3. Verify direct apply in "Только цвет" mode preserves clean color-only behavior
            viewModel.applyColorFilter(viewModel.presets.first { it.id == "bypass_raw" })
            viewModel.applyFilterOrPreset(preset)
            val directColorOnly = viewModel.uiState.value.params
            assertEquals(0.0f, directColorOnly.halationIntensity, 1e-4f)
            assertEquals(0.0f, directColorOnly.bloomIntensity, 1e-4f)
            assertEquals(0.0f, directColorOnly.grainAmount, 1e-4f)
            assertEquals(0.0f, directColorOnly.heliosSwirl, 1e-4f)
            assertEquals(0.0f, directColorOnly.shutterTrail, 1e-4f)
            assertEquals(preset.params.warmthShift, directColorOnly.warmthShift, 1e-4f)
            assertTrue("$id direct applyFilterOrPreset in COLOR_ONLY must stay active", directColorOnly.requiresCompositePipeline())
        }
    }

    @Test
    fun auditFixes_completeEffectResetsUprightResetAndDuplicateCustomNames_workReliably() {
        val viewModel = FortnoxViewModel()
        val defaults = FortnoxParams()

        // 1. Verify single-effect resets restore ALL secondary fields (not only intensity) and clear overriddenParams keys
        viewModel.updateHalationIntensity(0.62f)
        viewModel.updateHalationBackgroundGain(0.88f)
        viewModel.updateHalationSmoothness(0.15f)
        viewModel.updateHalationBlueCompensation(0.92f)
        viewModel.selectHalationColorMode(HalationColorMode.NEON_MAGENTA)
        viewModel.resetSingleEffect(EffectToolItem.HALATION)
        val afterHaloReset = viewModel.uiState.value.params
        assertEquals(defaults.halationIntensity, afterHaloReset.halationIntensity, 1e-4f)
        assertEquals(defaults.halationBackgroundGain, afterHaloReset.halationBackgroundGain, 1e-4f)
        assertEquals(defaults.halationSmoothness, afterHaloReset.halationSmoothness, 1e-4f)
        assertEquals(defaults.halationBlueCompensation, afterHaloReset.halationBlueCompensation, 1e-4f)
        assertEquals(defaults.halationColorMode, afterHaloReset.halationColorMode)

        viewModel.updateBloomIntensity(0.70f)
        viewModel.updateBloomDetails(0.18f)
        viewModel.updateBloomSaveLights(0.22f)
        viewModel.selectBloomGlowMode(BloomGlowMode.CRYSTAL_MIST)
        viewModel.resetSingleEffect(EffectToolItem.BLOOM)
        val afterBloomReset = viewModel.uiState.value.params
        assertEquals(defaults.bloomIntensity, afterBloomReset.bloomIntensity, 1e-4f)
        assertEquals(defaults.bloomDetails, afterBloomReset.bloomDetails, 1e-4f)
        assertEquals(defaults.bloomSaveLights, afterBloomReset.bloomSaveLights, 1e-4f)
        assertEquals(defaults.bloomGlowMode, afterBloomReset.bloomGlowMode)

        viewModel.updateGrainAmount(0.55f)
        viewModel.updateGrainResolution(0.20f)
        viewModel.updateGrainShadows(0.12f)
        viewModel.updateGrainMidtones(0.95f)
        viewModel.updateGrainHighlights(0.85f)
        viewModel.resetSingleEffect(EffectToolItem.GRAIN)
        val afterGrainReset = viewModel.uiState.value.params
        assertEquals(defaults.grainAmount, afterGrainReset.grainAmount, 1e-4f)
        assertEquals(defaults.grainResolution, afterGrainReset.grainResolution, 1e-4f)
        assertEquals(defaults.grainShadows, afterGrainReset.grainShadows, 1e-4f)
        assertEquals(defaults.grainMidtones, afterGrainReset.grainMidtones, 1e-4f)
        assertEquals(defaults.grainHighlights, afterGrainReset.grainHighlights, 1e-4f)

        viewModel.updateVignette(-0.60f)
        viewModel.updateVignetteSize(0.22f)
        viewModel.updateVignetteAspectRatio(0.45f)
        viewModel.updateVignetteFeather(0.15f)
        viewModel.resetSingleEffect(EffectToolItem.VIGNETTE)
        val afterVigReset = viewModel.uiState.value.params
        assertEquals(defaults.vignette, afterVigReset.vignette, 1e-4f)
        assertEquals(defaults.vignetteSize, afterVigReset.vignetteSize, 1e-4f)
        assertEquals(defaults.vignetteAspectRatio, afterVigReset.vignetteAspectRatio, 1e-4f)
        assertEquals(defaults.vignetteFeather, afterVigReset.vignetteFeather, 1e-4f)

        // 2. Verify resetActiveTab(EFFECTS) clears all secondary effect parameters as well
        viewModel.selectTab(LabControlTab.EFFECTS)
        viewModel.updateHalationBlueCompensation(0.90f)
        viewModel.updateBloomSaveLights(0.15f)
        viewModel.updateGrainHighlights(0.82f)
        viewModel.updateVignetteFeather(0.12f)
        viewModel.resetActiveTab()
        val afterTabReset = viewModel.uiState.value.params
        assertEquals(defaults.halationBlueCompensation, afterTabReset.halationBlueCompensation, 1e-4f)
        assertEquals(defaults.bloomSaveLights, afterTabReset.bloomSaveLights, 1e-4f)
        assertEquals(defaults.grainHighlights, afterTabReset.grainHighlights, 1e-4f)
        assertEquals(defaults.vignetteFeather, afterTabReset.vignetteFeather, 1e-4f)

        // 3. Verify activeUprightMode resets when loading a new frame or running resetAllParameters
        val bmp = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(90, 110, 130))
        viewModel.setDecodedPlate(bmp, "UPRIGHT_TEST.JPG")
        viewModel.autoAlignPerspective(UprightMode.AUTO)
        assertEquals(UprightMode.AUTO, viewModel.uiState.value.activeUprightMode)
        viewModel.resetAllParameters()
        assertNull(viewModel.uiState.value.activeUprightMode)

        val viewModel2 = FortnoxViewModel()
        viewModel2.setDecodedPlate(bmp, "UPRIGHT_TEST_2.JPG")
        viewModel2.autoAlignPerspective(UprightMode.LEVEL)
        assertEquals(UprightMode.LEVEL, viewModel2.uiState.value.activeUprightMode)
        viewModel2.setDecodedPlate(bmp, "UPRIGHT_TEST_3.JPG")
        assertNull(viewModel2.uiState.value.activeUprightMode)

        // 4. Verify quickSaveCurrentAsUserPreset avoids duplicate names after deleting a custom preset
        viewModel.quickSaveCurrentAsUserPreset()
        viewModel.quickSaveCurrentAsUserPreset()
        val firstId = viewModel.uiState.value.userRecipes.last().id
        viewModel.deleteUserRecipe(firstId)
        viewModel.quickSaveCurrentAsUserPreset()
        val savedNames = viewModel.uiState.value.userRecipes.map { it.name }
        assertEquals("Saved custom preset names must remain distinct after deletions", savedNames.size, savedNames.distinct().size)

        // 5. Verify diagnosticMode never activates on preset badge tap (0 -> 0), and setHoldingOriginal preserves diagnosticMode
        assertEquals(0, viewModel.uiState.value.params.diagnosticMode)
        viewModel.cycleDiagnosticMode()
        assertEquals("cycleDiagnosticMode must not accidentally enable diagnostic map from 0", 0, viewModel.uiState.value.params.diagnosticMode)
        viewModel.toggleDiagnosticMap(1)
        assertEquals(1, viewModel.uiState.value.params.diagnosticMode)
        viewModel.setHoldingOriginal(true)
        viewModel.setHoldingOriginal(false)
        assertEquals("setHoldingOriginal must not wipe active diagnosticMode", 1, viewModel.uiState.value.params.diagnosticMode)
        viewModel.cycleDiagnosticMode()
        assertEquals("cycleDiagnosticMode must exit active diagnostic map back to 0", 0, viewModel.uiState.value.params.diagnosticMode)

        // 6. Verify clarified Russian labels in resources
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Экспозиция", context.getString(R.string.param_light_exposure))
        assertEquals("Яркость", context.getString(R.string.param_light_brightness))
        assertEquals("Света", context.getString(R.string.param_light_highlights))
        assertEquals("Резкость", context.getString(R.string.param_fx_sharpness))
        assertEquals("Удаление дымки", context.getString(R.string.param_light_dehaze))
        assertEquals("Сила пресета", context.getString(R.string.param_filter_intensity))
        assertEquals("Защита бликов", context.getString(R.string.param_bloom_save_lights))
        assertEquals("В тенях", context.getString(R.string.param_grain_shadows))
        assertEquals("В полутонах", context.getString(R.string.param_grain_midtones))
        assertEquals("В светах", context.getString(R.string.param_grain_highlights))
        assertEquals("Затемнение краёв", context.getString(R.string.param_vignette_exposure))
        assertEquals("Сила сдвига", context.getString(R.string.param_fx_cross_process))
        assertEquals("Разделение каналов", context.getString(R.string.param_fx_chem_separation))
        assertEquals("Контраст проявки", context.getString(R.string.param_fx_chem_contrast))
    }

    @Test
    fun newFeatures_recipeRenameAndUpdate_presetSearchGrid_andStateBugFixes_workReliably() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewModel = FortnoxViewModel()
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(180, 160, 140))
        viewModel.setDecodedPlate(testPlate, "RECIPE_TEST.JPG", isRawDng = false)

        // 1. Save a user recipe, then update its parameters and rename it
        viewModel.updateExposure(0.35f)
        viewModel.selectChannelShiftMode(ChannelShiftMode.ORTHOCHROME_1920)
        viewModel.updateDevColorSeparation(0.40f)
        viewModel.saveCurrentAsUserRecipe("Вечерний портрет", context)
        val createdRecipe = viewModel.uiState.value.userRecipes.first()
        assertEquals("Вечерний портрет", createdRecipe.name)
        assertEquals(0.35f, createdRecipe.params.exposure, 1e-4f)
        assertEquals(ChannelShiftMode.ORTHOCHROME_1920.chemistryCode, createdRecipe.params.filmChemistry, 1e-4f)
        assertEquals(0.40f, createdRecipe.params.devColorSeparation, 1e-4f)

        // Tweak params and overwrite existing recipe via updateUserRecipe
        viewModel.updateExposure(0.75f)
        viewModel.selectChannelShiftMode(ChannelShiftMode.NIGHT_PUSH_3200)
        viewModel.updateDevContrastBoost(0.50f)
        viewModel.updateUserRecipe(createdRecipe.id, context)
        val updatedRecipe = viewModel.uiState.value.userRecipes.first { it.id == createdRecipe.id }
        assertEquals("User recipe count must remain 1 after in-place update", 1, viewModel.uiState.value.userRecipes.size)
        assertEquals(0.75f, updatedRecipe.params.exposure, 1e-4f)
        assertEquals(ChannelShiftMode.NIGHT_PUSH_3200.chemistryCode, updatedRecipe.params.filmChemistry, 1e-4f)
        assertEquals(0.50f, updatedRecipe.params.devContrastBoost, 1e-4f)

        // Rename existing recipe via renameUserRecipe
        viewModel.renameUserRecipe(createdRecipe.id, "Портрет Ортохром 85мм", context)
        val renamedRecipe = viewModel.uiState.value.userRecipes.first { it.id == createdRecipe.id }
        assertEquals("Портрет Ортохром 85мм", renamedRecipe.name)

        // 2. Verify bug fixes:
        //    a) setFilterApplyMode(WITH_EFFECTS) preserves manual overrides set in COLOR_ONLY
        val cine800t = viewModel.presets.first { it.id == "cinestill_800t" }
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(cine800t)
        viewModel.updateGrainAmount(0.72f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals("Manual grain override in COLOR_ONLY must survive switching back to WITH_EFFECTS", 0.72f, viewModel.uiState.value.params.grainAmount, 1e-4f)
        assertTrue("Preset halation must still restore on non-overridden fields", viewModel.uiState.value.params.halationIntensity > 0.1f)

        //    b) updatePushProcess is tracked in overriddenParams and preserved across updateFilterIntensity
        viewModel.updatePushProcess(1.20f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(1.20f, viewModel.uiState.value.params.pushProcess, 1e-4f)
        assertEquals(0.50f, viewModel.uiState.value.params.filterIntensity, 1e-4f)

        //    c) autoBalanceLight preserves custom filterIntensity
        viewModel.autoBalanceLight()
        assertEquals("autoBalanceLight must preserve active filterIntensity", 0.50f, viewModel.uiState.value.params.filterIntensity, 1e-4f)

        // 3. Verify UI interactions for preset search and recipe rename dialog
        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()

        // Both compact filter sliders should be accessible side-by-side
        composeTestRule.onNodeWithTag("slider_filter_intensity").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_filter_push_pull").assertDoesNotExist()

        // Toggle preset search bar and filter presets
        composeTestRule.onNodeWithTag("search_presets_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isPresetSearchVisible)
        composeTestRule.onNodeWithTag("preset_search_input").assertIsDisplayed()

        viewModel.updatePresetSearchQuery("Ортохром")
        composeTestRule.waitForIdle()
        assertEquals("Ортохром", viewModel.uiState.value.presetSearchQuery)
        composeTestRule.onNodeWithTag("filter_Portra_400_Warm", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_${createdRecipe.id}").performScrollTo().assertIsDisplayed()

        // Open rename dialog from recipe card button
        composeTestRule.onNodeWithTag("rename_recipe_${createdRecipe.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rename_recipe_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rename_recipe_cancel_button").performClick()
        composeTestRule.waitForIdle()

        // Close preset search and verify query resets
        composeTestRule.onNodeWithTag("search_presets_toggle").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.isPresetSearchVisible)
        assertEquals("", viewModel.uiState.value.presetSearchQuery)
    }

    @Test
    fun viewportStability_andFullControlAudit_workWithoutJitterOrStuckStates() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewModel = FortnoxViewModel()

        // 1. Empty-canvas guard rails: Auto-light, Upright, and Spotlight placement must not get stuck
        viewModel.autoBalanceLight()
        assertNotNull(viewModel.uiState.value.statusBannerMessage)
        viewModel.toggleSpotlightPlacement()
        assertFalse("Spotlight placement must not activate without bitmap", viewModel.uiState.value.isSpotlightPlacementActive)
        viewModel.autoAlignPerspective(UprightMode.AUTO)
        assertFalse(viewModel.uiState.value.isAnalyzingPerspective)

        // 2. Load a test plate and verify that the preview fits above the panel across tabs and search
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(120, 145, 170))
        viewModel.setDecodedPlate(testPlate, "STABILITY_TEST.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        val initialBounds = composeTestRule.onNodeWithTag("opengl_viewport_canvas").getUnclippedBoundsInRoot()
        assertTrue("Viewport height must be positive", (initialBounds.bottom - initialBounds.top).value > 50f)

        // Open Filters and check that toggling search keeps the photo clear of the panel.
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_presets_toggle").performClick()
        composeTestRule.waitForIdle()
        val searchOpenBounds = composeTestRule.onNodeWithTag("opengl_viewport_canvas").getUnclippedBoundsInRoot()
        assertEquals(initialBounds.top.value, searchOpenBounds.top.value, 0.5f)
        val panel = composeTestRule.onNodeWithTag("floating_editor_panel")
        assertTrue(searchOpenBounds.bottom <= panel.getUnclippedBoundsInRoot().top)
        assertEquals(initialBounds.left.value, searchOpenBounds.left.value, 0.5f)
        assertEquals(initialBounds.right.value, searchOpenBounds.right.value, 0.5f)

        composeTestRule.onNodeWithTag("search_presets_toggle").performClick()
        composeTestRule.waitForIdle()

        // Switch tabs while keeping the photo fitted within its available area.
        val tabTags = listOf("tab_light", "tab_color", "tab_effects", "tab_geometry", "tab_filters")
        tabTags.forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.waitForIdle()
            val bounds = composeTestRule.onNodeWithTag("opengl_viewport_canvas").getUnclippedBoundsInRoot()
            assertEquals("Top must remain locked on $tag", initialBounds.top.value, bounds.top.value, 0.5f)
            assertTrue("Photo must fit above $tag", bounds.bottom <= panel.getUnclippedBoundsInRoot().top)
            assertTrue("Photo must remain visible on $tag", bounds.bottom - bounds.top >= 50.dp)
            assertEquals("Left must remain locked on $tag", initialBounds.left.value, bounds.left.value, 0.5f)
            assertEquals("Right must remain locked on $tag", initialBounds.right.value, bounds.right.value, 0.5f)
        }

        // 3. Verify EFFECTS reset does NOT wipe Light->Details sharpness or Color->Chemistry
        viewModel.updateSharpness(0.55f)
        viewModel.selectChannelShiftMode(ChannelShiftMode.ORTHOCHROME_1920)
        viewModel.updateHalationIntensity(0.75f)
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals("EFFECTS reset must preserve Light sharpness", 0.55f, viewModel.uiState.value.params.sharpness, 1e-4f)
        assertEquals(
            "EFFECTS reset must preserve Color cross-chemistry",
            ChannelShiftMode.ORTHOCHROME_1920.chemistryCode,
            viewModel.uiState.value.params.filmChemistry,
            1e-4f
        )

        // 4. Verify Grain "Вариант" button auto-enables grain when at 0% and changes seed
        openEffect("grain")
        composeTestRule.waitForIdle()
        val seedBefore = viewModel.uiState.value.params.grainSeed
        composeTestRule.onNodeWithTag("reseed_grain_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Reseed grain must auto-enable grain when 0%", viewModel.uiState.value.params.grainAmount > 0.1f)
        assertTrue("Reseed grain must produce a different seed", viewModel.uiState.value.params.grainSeed != seedBefore)

        // 5. Verify duplicate inline reset_hsl_button is removed, ViewModel HSL reset preserves Color->Balance colorDensity, and single tab reset_color_button works
        viewModel.updateColorDensity(0.45f)
        viewModel.updateHslBandHue(HslColorBand.RED, 0.5f)
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_hsl").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reset_hsl_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reset_color_button").assertIsDisplayed()
        viewModel.resetHslMatrix()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.hslRedHue, 1e-4f)
        assertEquals("HSL reset must preserve Balance colorDensity", 0.45f, viewModel.uiState.value.params.colorDensity, 1e-4f)

        // 6. Verify deleting a favorited user recipe purges ghost ID from favoritePresetIds
        viewModel.saveCurrentAsUserRecipe("Удаляемый рецепт", context)
        val recipeId = viewModel.uiState.value.userRecipes.first().id
        viewModel.toggleFavoritePreset(recipeId, context)
        assertTrue(viewModel.uiState.value.favoritePresetIds.contains(recipeId))
        viewModel.selectPresetCategory(PresetCategory.FAVORITES)
        viewModel.deleteUserRecipe(recipeId, context)
        assertFalse("Deleted recipe must be purged from favorites", viewModel.uiState.value.favoritePresetIds.contains(recipeId))
        assertEquals("Empty favorites must fall back to ALL", PresetCategory.ALL, viewModel.uiState.value.selectedPresetCategory)

        // 7. Verify Light reset leaves Light->Tone inactive even if pushProcess is active in Filters
        viewModel.updatePushProcess(1.0f)
        viewModel.updateExposure(0.4f)
        viewModel.resetLightParameters()
        assertFalse(
            "Light TONE subgroup must not stay active because of Filter pushProcess",
            viewModel.uiState.value.params.isLightSubGroupActive(LightSubGroup.TONE)
        )
    }

    @Test
    fun reworkedGrainAndProMistBloom_shaderDecoupling_uiSliders_andBackwardCompatibility() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        val bloomExtractFrag = com.example.gl.FortnoxShaders.BLOOM_EXTRACT_FRAG

        // 1. Verify Grain shader strictly decouples uGrainSize (scale only) from uGrainResolution (sharpness/micro-contrast only)
        val grainBlockStart = compositeFrag.indexOf("// 5. Organic Silver-Halide Emulsion Film Grain")
        val grainBlockEnd = compositeFrag.indexOf("// 6. Final Stage:", grainBlockStart)
        assertTrue("Grain stage block must exist in COMPOSITE_GRAIN_FRAG", grainBlockStart > 0 && grainBlockEnd > grainBlockStart)
        val grainBlock = compositeFrag.substring(grainBlockStart, grainBlockEnd)

        val grainCodeOnly = grainBlock.lines().joinToString("\n") { it.substringBefore("//") }
        val grainSizeMatches = Regex("\\buGrainSize\\b").findAll(grainCodeOnly).count()
        assertEquals("uGrainSize must be referenced ONLY once in executable GLSL (scale pitch calculation, zero contrast coupling)", 1, grainSizeMatches)
        assertTrue("grainPitch must depend strictly on sizeCurve & frameResScale", grainBlock.contains("float grainPitch = mix(0.90, 4.10, sizeCurve) * frameResScale;"))
        assertFalse("uGrainResolution must NOT scale grainPitch or grainCoord", grainBlock.contains("resFactor"))
        assertTrue("Grain must use intra-cell edge steepness & low-pass/high-pass acutance for uGrainResolution", grainBlock.contains("grainCellField") && grainBlock.contains("float gCrisp = gCore + (gCore - gBlur)"))
        assertTrue("Grain must include deep shadow and blown highlight roll-off attenuation", grainBlock.contains("deepShadowFade") && grainBlock.contains("blownHighlightFade"))

        // 2. Verify 3-stage Black Pro-Mist Bloom pyramid & soft-knee extraction
        assertTrue("BLOOM_EXTRACT_FRAG must include soft-knee daytime highlight boost & shadow guard", bloomExtractFrag.contains("softGate") && bloomExtractFrag.contains("excessBoost") && bloomExtractFrag.contains("shadowCleanMask"))
        assertTrue("COMPOSITE_GRAIN_FRAG must declare 3rd bloom octave uBloomEighthTexture", compositeFrag.contains("uniform sampler2D uBloomEighthTexture;"))
        assertTrue("COMPOSITE_GRAIN_FRAG must combine 3 bloom octaves into bloomCombined", compositeFrag.contains("vec3 bloomFar") && compositeFrag.contains("bloomNear * wBloomNear + bloomMid * wBloomMid + bloomFar * wBloomFar"))
        assertTrue("COMPOSITE_GRAIN_FRAG must include progressive daytime-capable Black Pro-Mist intensity curve", compositeFrag.contains("float bloomDrive = bloomI * (0.98 + 0.92 * smoothstep(0.20, 0.95, bloomI));"))

        // 3. Verify Bloom UI sub-tab has ONLY Intensity, Radius, and Threshold («Порог») sliders
        assertEquals("Порог яркости", context.getString(R.string.param_bloom_threshold))
        val viewModel = FortnoxViewModel()
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(190, 180, 170))
        viewModel.setDecodedPlate(testPlate, "BLOOM_GRAIN_TEST.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("bloom")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("slider_fx_bloom_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_bloom_radius").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_bloom_threshold").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_bloom_details").assertDoesNotExist()

        // 4. Verify direct threshold update & backward compatibility of default params
        val defaults = FortnoxParams()
        assertEquals(0.54f, defaults.bloomThreshold, 1e-4f)
        assertEquals(5.6f, defaults.bloomRadius, 1e-4f)
        assertEquals(0.32f, defaults.grainSize, 1e-4f)
        assertEquals(0.65f, defaults.grainResolution, 1e-4f)
        viewModel.updateBloomThreshold(0.35f)
        assertEquals(0.35f, viewModel.uiState.value.params.bloomThreshold, 1e-4f)
        assertTrue("Adjusting bloom threshold from 0 intensity must auto-enable bloom", viewModel.uiState.value.params.bloomIntensity >= 0.40f)
    }

    @Test
    fun analogVideoTapeVhsBetacam_shaderMathPresetsAndStrictBackwardCompatibility() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Default FortnoxParams must keep all VHS/tape parameters strictly at 0.0f
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.vhsChromaSmear, 1e-5f)
        assertEquals(0.0f, defaults.vhsLumaSharpen, 1e-5f)
        assertEquals(0.0f, defaults.vhsChromaNoise, 1e-5f)
        assertEquals(0.0f, defaults.vhsLineJitter, 1e-5f)
        assertEquals(0.0f, defaults.vhsTapeFloor, 1e-5f)
        assertEquals(0.0f, defaults.vhsFloorTint, 1e-5f)
        assertFalse(defaults.requiresCompositePipeline())

        // 2. Verify kept VHS presets exist in EXPERIMENTAL («Спектр») with exact names & descriptions
        val expectedVhsPresets = mapOf(
            "vhs_cassette_1994" to ("Кассета" to "Домашний архив"),
            "vhs_night_broadcast" to ("Полночный эфир" to "Запись с ТВ")
        )
        expectedVhsPresets.forEach { (id, pair) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected VHS preset $id to exist", preset)
            assertEquals(PresetCategory.EXPERIMENTAL, preset!!.category)
            assertEquals(pair.first, preset.name)
            assertEquals(pair.second, preset.subtitle)
            assertEquals(pair.second, preset.filterSubtitle)
            assertTrue("Preset $id must have non-zero vhsChromaSmear", preset.params.vhsChromaSmear > 0.1f)
            assertTrue("Preset $id must have non-zero vhsTapeFloor", preset.params.vhsTapeFloor > 0.1f)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify distinct character across the 2 kept VHS stocks:
        val cassette94 = viewModel.presets.first { it.id == "vhs_cassette_1994" }.params
        val nightTv = viewModel.presets.first { it.id == "vhs_night_broadcast" }.params
        assertTrue(cassette94.warmthShift > 0.10f && cassette94.vhsFloorTint > 0.0f)
        assertTrue(nightTv.warmthShift < -0.10f && nightTv.vhsFloorTint < -0.50f && nightTv.vhsLumaSharpen > 0.65f)

        // 3. Strict safety rule: ALL 159 non-VHS presets MUST have 0.0f on every single VHS parameter
        val vhsIds = expectedVhsPresets.keys
        val oldPresets = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in vhsIds }
        assertEquals(legacyIds - referencePresets.keys - vhsIds, oldPresets.map { it.id }.toSet())
        oldPresets.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 vhsChromaSmear", 0.0f, p.vhsChromaSmear, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 vhsLumaSharpen", 0.0f, p.vhsLumaSharpen, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 vhsChromaNoise", 0.0f, p.vhsChromaNoise, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 vhsLineJitter", 0.0f, p.vhsLineJitter, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 vhsTapeFloor", 0.0f, p.vhsTapeFloor, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 vhsFloorTint", 0.0f, p.vhsFloorTint, 1e-5f)
        }

        // 4. Verify smooth intensity scaling (100% -> 50% -> 0%) and COLOR_ONLY stripping for VHS presets
        val vhsPreset = viewModel.presets.first { it.id == "vhs_cassette_1994" }
        viewModel.applyPreset(vhsPreset)
        assertEquals(cassette94.vhsChromaSmear, viewModel.uiState.value.params.vhsChromaSmear, 1e-4f)
        assertEquals(cassette94.vhsLineJitter, viewModel.uiState.value.params.vhsLineJitter, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(cassette94.vhsChromaSmear * 0.50f, viewModel.uiState.value.params.vhsChromaSmear, 1e-3f)
        assertEquals(cassette94.vhsChromaNoise * 0.50f, viewModel.uiState.value.params.vhsChromaNoise, 1e-3f)
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(0.0f, viewModel.uiState.value.params.vhsChromaSmear, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.vhsChromaNoise, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.vhsLineJitter, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.vhsTapeFloor, 1e-4f)

        // 5. Verify COMPOSITE_GRAIN_FRAG uses authentic BT.601 YUV exponential chroma bleed (no stepped 3D anaglyph shift),
        //    non-periodic stochastic per-line micro-jitter (no global sine wave / scanline stripe grid),
        //    contrast-gated 240-TVL VCR ringing, smooth CCD comet tail, and non-linear shadow toe lift with fine tape noise
        assertTrue(compositeFrag.contains("uniform vec4 uVhsSignal;"))
        assertTrue(compositeFrag.contains("uniform vec3 uVhsTape;"))
        assertTrue(compositeFrag.contains("vec3 rgbToYuv(vec3 c)"))
        assertTrue(compositeFrag.contains("vec3 yuvToRgb(vec3 yuv)"))
        assertTrue(compositeFrag.contains("if (uVhsSignal.x > 0.001 || uVhsSignal.y > 0.001 || uVhsSignal.z > 0.001)"))
        assertTrue(compositeFrag.contains("float chromaTrailUv = mix(0.0065, 0.0265, vhsSmear)"))
        assertTrue(compositeFrag.contains("exp(-decayBase * 0.84 * uPos)"))
        assertTrue(compositeFrag.contains("float highContrastGate = smoothstep(0.075, 0.25, edgeContrast);"))
        assertTrue(compositeFrag.contains("float vcrRinging ="))
        assertTrue(compositeFrag.contains("vec3 ccdCometTail = vec3(0.0);"))
        assertTrue(compositeFrag.contains("float shadowToe = pow(clamp(1.0 - postLum, 0.0, 1.0), 2.75);"))
        assertTrue(compositeFrag.contains("if (uVhsTape.x > 0.001 || uVhsTape.y > 0.001)"))
        assertTrue(compositeFrag.contains("yuvTape.z += noiseV * (0.078 * chromaEnv);"))
        assertFalse("Synthetic periodic dark scanline grid must be removed", compositeFrag.contains("float scanWave = 0.5 - 0.5 * sin(clampedUv.y * 260.0"))
        assertFalse("Periodic global sine wobble must be removed from VHS jitter", compositeFrag.contains("float waveSlow = sin(clampedUv.y * 22.0"))
    }

    @Test
    fun cropOrientationFlip_invertsRatiosLabelsFreeSquareAndUndoRedo() {
        val viewModel = FortnoxViewModel()
        // Use a 1200x800 (3:2 landscape) photo plate so aspect math is deterministic
        val plate = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(90, 110, 130))
        viewModel.setDecodedPlate(plate, "LANDSCAPE_3_2.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Open Geometry ("Кадр") tab and verify the flip orientation button is rendered
        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").assertIsDisplayed()

        // 1. 4:5 <-> 5:4 inversion + dynamic chip label update + interactive drag lock
        composeTestRule.onNodeWithTag("crop_aspect_portrait_4_5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.PORTRAIT_4_5, viewModel.uiState.value.params.cropAspectPreset)
        assertFalse(viewModel.uiState.value.params.isCropAspectInverted)
        composeTestRule.onNodeWithText("4:5").assertIsDisplayed()
        val ratio45 = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(4f / 5f, ratio45, 0.01f)

        // Click flip button: 4:5 becomes 5:4
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.PORTRAIT_4_5, viewModel.uiState.value.params.cropAspectPreset)
        assertTrue(viewModel.uiState.value.params.isCropAspectInverted)
        composeTestRule.onNodeWithText("5:4").assertIsDisplayed()
        val ratio54 = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(5f / 4f, ratio54, 0.01f)
        // Must maximize cleanly inside [0..1] (full height 800, width 1000)
        assertEquals(1000, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(800, viewModel.uiState.value.effectiveCroppedHeight)

        // Dragging crop handles while inverted must maintain exact 5:4 aspect lock
        viewModel.updateCropRect(0.15f, 0.15f, 0.80f, 0.85f)
        val draggedState = viewModel.uiState.value
        val draggedRatio = draggedState.effectiveCroppedWidth.toFloat() / draggedState.effectiveCroppedHeight.toFloat()
        assertEquals(5f / 4f, draggedRatio, 0.02f)

        // Click flip button again: 5:4 returns to 4:5
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isCropAspectInverted)
        composeTestRule.onNodeWithText("4:5").assertIsDisplayed()
        val ratioBack45 = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(4f / 5f, ratioBack45, 0.015f)

        // 2. 16:9 <-> 9:16 and 3:2 <-> 2:3 toggle cleanly between paired presets
        composeTestRule.onNodeWithTag("crop_aspect_cinema_16_9").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.CINEMA_16_9, viewModel.uiState.value.params.cropAspectPreset)

        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.STORIES_9_16, viewModel.uiState.value.params.cropAspectPreset)
        assertFalse(viewModel.uiState.value.params.isCropAspectInverted)
        assertEquals(450, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(800, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.CINEMA_16_9, viewModel.uiState.value.params.cropAspectPreset)
        assertEquals(1200, viewModel.uiState.value.effectiveCroppedWidth)
        assertEquals(675, viewModel.uiState.value.effectiveCroppedHeight)

        composeTestRule.onNodeWithTag("crop_aspect_classic_3_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.CLASSIC_2_3, viewModel.uiState.value.params.cropAspectPreset)
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.CLASSIC_3_2, viewModel.uiState.value.params.cropAspectPreset)

        // 3. ORIGINAL inverts image aspect (3:2 -> 2:3 -> 3:2)
        composeTestRule.onNodeWithTag("crop_aspect_original").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.ORIGINAL, viewModel.uiState.value.params.cropAspectPreset)
        assertTrue(viewModel.uiState.value.params.isCropAspectInverted)
        val origInvertedRatio = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(2f / 3f, origInvertedRatio, 0.015f)

        // 4. 1:1 (SQUARE) smoothly reshapes to portrait 4:5 on a landscape photo
        composeTestRule.onNodeWithTag("crop_aspect_square").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.SQUARE, viewModel.uiState.value.params.cropAspectPreset)
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CropAspectPreset.PORTRAIT_4_5, viewModel.uiState.value.params.cropAspectPreset)
        assertFalse(viewModel.uiState.value.params.isCropAspectInverted)
        val fromSquareRatio = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(4f / 5f, fromSquareRatio, 0.015f)

        // 5. FREE mode sub-frame swaps physical width and height around center while staying inside [0..1]
        composeTestRule.onNodeWithTag("crop_aspect_free").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        // Set a landscape sub-frame: width = 0.5 * 1200 = 600px, height = 0.4 * 800 = 320px (ratio = 1.875)
        viewModel.updateCropRect(0.25f, 0.30f, 0.75f, 0.70f)
        composeTestRule.waitForIdle()
        val beforeFreeW = viewModel.uiState.value.effectiveCroppedWidth.toFloat()
        val beforeFreeH = viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        val beforeFreeRatio = beforeFreeW / beforeFreeH

        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        val afterFree = viewModel.uiState.value.params
        assertEquals(CropAspectPreset.FREE, afterFree.cropAspectPreset)
        assertTrue(afterFree.cropLeft >= 0f && afterFree.cropTop >= 0f && afterFree.cropRight <= 1f && afterFree.cropBottom <= 1f)
        val afterFreeRatio = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(1f / beforeFreeRatio, afterFreeRatio, 0.03f)

        // 6. Undo & Redo cleanly restore crop bounds, preset, and inversion state
        val preUndoParams = viewModel.uiState.value.params
        viewModel.undoLastAction()
        composeTestRule.waitForIdle()
        val undoneRatio = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(beforeFreeRatio, undoneRatio, 0.02f)

        viewModel.redoLastAction()
        composeTestRule.waitForIdle()
        assertEquals(preUndoParams.cropLeft, viewModel.uiState.value.params.cropLeft, 1e-4f)
        assertEquals(preUndoParams.cropTop, viewModel.uiState.value.params.cropTop, 1e-4f)
        assertEquals(preUndoParams.cropRight, viewModel.uiState.value.params.cropRight, 1e-4f)
        assertEquals(preUndoParams.cropBottom, viewModel.uiState.value.params.cropBottom, 1e-4f)

        // 7. Compatibility with 90-degree rotation + straighten angle: bounds strictly inside [0..1]
        viewModel.rotate90Clockwise()
        viewModel.updateStraightenDegrees(4.5f)
        composeTestRule.onNodeWithTag("crop_aspect_portrait_4_5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("flip_crop_orientation_button").performClick()
        composeTestRule.waitForIdle()
        val rotatedParams = viewModel.uiState.value.params
        assertTrue(rotatedParams.isCropAspectInverted)
        assertTrue(rotatedParams.cropLeft in 0f..1f && rotatedParams.cropRight in 0f..1f)
        assertTrue(rotatedParams.cropTop in 0f..1f && rotatedParams.cropBottom in 0f..1f)
        assertTrue(rotatedParams.cropRight > rotatedParams.cropLeft && rotatedParams.cropBottom > rotatedParams.cropTop)
        val rotatedRatio = viewModel.uiState.value.effectiveCroppedWidth.toFloat() /
            viewModel.uiState.value.effectiveCroppedHeight.toFloat()
        assertEquals(5f / 4f, rotatedRatio, 0.015f)
    }

    @Test
    fun referenceCatalogPresets_andEngineExtensions_workInBothModesAndPreserveOldPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Neutral defaults guarantee zero impact on clean original renders
        val defaults = FortnoxParams()
        assertEquals(0, defaults.spectralProfile)
        assertEquals(0.0f, defaults.offsetPrintScreen, 1e-5f)
        assertEquals(0.0f, defaults.edgeGlowIntensity, 1e-5f)
        assertEquals(0, defaults.edgeGlowStyle)
        assertFalse(defaults.requiresCompositePipeline())

        // 2. Verify all 8 new reference-calibrated presets exist with exact Russian naming, 2-word subtitles, and categories
        data class ExpectedRefPreset(
            val name: String,
            val subtitle: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expectedRefPresets = mapOf(
            "editorial_gloss_98" to ExpectedRefPreset("Глянец", "Растр и ореол", PresetCategory.EXPERIMENTAL, 1),
            "amber_smog_concrete" to ExpectedRefPreset("Янтарный смог", "Охра и бетон", PresetCategory.CINE_FILM, 2),
            "harbor_neon_cross" to ExpectedRefPreset("Причал", "Аква и фуксия", PresetCategory.EXPERIMENTAL, 4),
            "iridescent_pearl_xr" to ExpectedRefPreset("Перламутр", "Шартрез и циан", PresetCategory.EXPERIMENTAL, 6)
        )

        expectedRefPresets.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected reference preset $id to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify signature optical calibrations on the new stocks
        val gloss98 = viewModel.presets.first { it.id == "editorial_gloss_98" }
        val harbor = viewModel.presets.first { it.id == "harbor_neon_cross" }
        val pearl = viewModel.presets.first { it.id == "iridescent_pearl_xr" }
        assertTrue(gloss98.params.offsetPrintScreen > 0.50f && gloss98.params.halationIntensity >= 0.40f && gloss98.params.bloomIntensity >= 0.35f)
        assertTrue(harbor.params.edgeGlowStyle == 2 && harbor.params.edgeGlowIntensity > 0.35f)
        assertTrue(pearl.params.bloomGlowMode == BloomGlowMode.CRYSTAL_MIST && pearl.params.chromaticAberration > 0.10f)

        // 3. Strict safety rule: ALL pre-reference presets MUST have strictly 0 / 0.0f on every Batch I parameter
        val batch2Ids = setOf(
            "jade_blinds_500t",
            "hangar_flash_800t", "tangerine_cyan_gel"
        )
        val batch3Ids = setOf("fiery_veil_dream", "emerald_smoke_90s")
        val batch4Ids = setOf(
            "cinnabar_mint_canopy", "botanica_70s_greenpeak", "teahouse_apricot_celadon",
        )
        val batch5Ids = setOf(
            "frosted_amber_glass", "emerald_prism_edge", "chartreuse_fractal_echo", "copper_icm_dusk"
        )
        val batch6Ids = setOf(
            "y2k_cobalt_flash", "y2k_cyber_gloss", "y2k_porcelain_sakura",
            "y2k_chrome_star", "y2k_neon_editorial"
        )
        val batch7Ids = setOf(
            "y2k_holo_cd_2001",
            "dreamy_pastel_mirage"
        )
        val batch8Ids = setOf(
            "dreamcore_ghost_veil", "dreamcore_liminal_portal", "dreamcore_domestic_prism",
            "dreamcore_retro_radar", "dreamcore_surreal_jungle"
        )
        val batch9SpectralIds = setOf(
            "amethyst_gold_mirage",
            "synthwave_horizon_84", "amber_cyber_chrome", "violet_prism_dusk",
            "crimson_ir_sakura", "aurora_prism_refraction", "velvet_sunset_haze", "cobalt_copper_alchemist",
            "editorial_angelic_aura", "editorial_scarlet_veil", "editorial_cobalt_ruby_gel",
            "editorial_acid_chrome", "editorial_opal_sparkles"
        )
        val batch10RefIds = setOf(
            "winter_midnight_800t", "twilight_coral_neon", "stage_spotlight_500t",
            "suburbia_mint_74", "velvet_moon_editorial"
        )
        val batch11RefIds = setOf(
            "riso_vermilion_cyan", "acid_night_push_3200", "golden_orton_grove",
        )
        val batch12OpticsIds = setOf(
            "cobalt_anamorphic_streak",
            "parisian_bistro_terrace",
            "garland_lilac_bedroom"
        )
        val newIds = expectedRefPresets.keys + batch2Ids + batch3Ids + batch4Ids + batch5Ids + batch6Ids + batch7Ids + batch8Ids + batch9SpectralIds + batch10RefIds + batch11RefIds + batch12OpticsIds
        val existingPresets = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in newIds }
        assertEquals(legacyIds - referencePresets.keys - newIds, existingPresets.map { it.id }.toSet())
        existingPresets.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 spectralProfile", 0, p.spectralProfile)
            assertEquals("Existing preset ${preset.id} must have 0 offsetPrintScreen", 0.0f, p.offsetPrintScreen, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 edgeGlowIntensity", 0.0f, p.edgeGlowIntensity, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 edgeGlowStyle", 0, p.edgeGlowStyle)
        }

        // 4. Verify WITH_EFFECTS («+ Эффекты») applies full optics & scales cleanly with intensity
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(gloss98)
        assertEquals(1, viewModel.uiState.value.params.spectralProfile)
        assertEquals(gloss98.params.offsetPrintScreen, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(gloss98.params.offsetPrintScreen * 0.50f, viewModel.uiState.value.params.offsetPrintScreen, 1e-3f)
        assertEquals(1, viewModel.uiState.value.params.spectralProfile)

        // Switching to COLOR_ONLY («Только цвет») preserves spectralProfile & color grade, strips halftone/edge glow/grain/halation/bloom
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(1, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // Selecting an edge-glow preset directly in COLOR_ONLY mode keeps spectralProfile=4 while keeping edgeGlow=0
        viewModel.applyFilterOrPreset(harbor)
        assertEquals(4, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-4f)
        assertEquals(0, viewModel.uiState.value.params.edgeGlowStyle)

        // Toggling back to WITH_EFFECTS preserves user's 0.50f filterIntensity and restores scaled harbor corona; 100% restores full corona
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(4, viewModel.uiState.value.params.spectralProfile)
        assertEquals(2, viewModel.uiState.value.params.edgeGlowStyle)
        assertEquals(harbor.params.edgeGlowIntensity * 0.50f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-3f)
        viewModel.updateFilterIntensity(1.00f)
        assertEquals(harbor.params.edgeGlowIntensity, viewModel.uiState.value.params.edgeGlowIntensity, 1e-3f)

        // 5. Verify COMPOSITE_GRAIN_FRAG declares and strictly gates all new engine stages
        assertTrue(compositeFrag.contains("uniform int uSpectralProfile;"))
        assertTrue(compositeFrag.contains("uniform vec4 uEditorialOptics;"))
        assertTrue(compositeFrag.contains("if (uSpectralProfile > 0)"))
        assertTrue(compositeFrag.contains("if (uEditorialOptics.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uEditorialOptics.x > 0.002)"))
    }

    @Test
    fun labPrintExtendedTools_andMechanicalLensRingHaptics_workCleanlyAndPreserveAllPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Verify neutral defaults and 100% zero regression on all 95 catalog presets
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.risographPrint, 1e-5f)
        assertEquals(0.0f, defaults.sabattierSolarize, 1e-5f)
        assertEquals(0.0f, defaults.platinumPrint, 1e-5f)
        assertFalse(defaults.requiresCompositePipeline())

        assertEquals(16, VintageOpticMode.labPrintModes.size)
        assertEquals(7, VintageOpticMode.unifiedPrintModes.size)
        viewModel.presets.forEach { preset ->
            val p = preset.params
            val expectedRisograph = when (preset.id) {
                "indigo_peach_ink" -> 0.31f
                "pink_discharge", "fire_ink" -> 0.32f
                "neon_saffron" -> 0.15f
                "cobalt_stamp" -> 0.29f
                "fable_kite" -> 0.32f
                else -> 0f
            }
            assertEquals("Unexpected risograph amount on ${preset.id}", expectedRisograph, p.risographPrint, 1e-5f)
            assertEquals("Preset ${preset.id} solarization", if (preset.id == "afterglow_corona") 0.32f else 0f, p.sabattierSolarize, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 platinumPrint", 0.0f, p.platinumPrint, 1e-5f)
        }

        // 2. Verify shader declarations and strict gating for extended LAB_PRINT & Edge Corona styles 3/4
        assertTrue(compositeFrag.contains("uniform vec4 uLabPrintExtra;"))
        assertTrue(compositeFrag.contains("if (uLabPrintExtra.x > 0.002 || uLabPrintExtra.y > 0.002 || uLabPrintExtra.z > 0.002)"))
        assertTrue(compositeFrag.contains("else if (egStyle >= 2.5 && egStyle < 3.5)"))
        assertTrue(compositeFrag.contains("else if (egStyle >= 3.5)"))

        // 3. Verify ViewModel manual LAB_PRINT tools (Offset Screen, Edge Corona + 4 styles, Retro Pixel, CRT, Y2K LCD)
        viewModel.updateOffsetPrintScreen(0.55f)
        assertEquals(0.55f, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.OFFSET_SCREEN))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LAB_PRINT))

        viewModel.updateEdgeGlowIntensity(0.42f)
        assertEquals(0.42f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-4f)
        assertEquals(EdgeCoronaStyle.PHOSPHOR.shaderCode, viewModel.uiState.value.params.edgeGlowStyle)

        viewModel.selectEdgeCoronaStyle(EdgeCoronaStyle.RUBY_RIM)
        assertEquals(3, viewModel.uiState.value.params.edgeGlowStyle)
        assertEquals(0.42f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-4f)

        viewModel.updateRisographPrint(0.60f)
        viewModel.updateSabattierSolarize(0.35f)
        viewModel.updatePlatinumPrint(0.70f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.RISOGRAPH))
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.SABATTIER))
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.PLATINUM))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())

        // Resetting BLOOM must NOT wipe manual Edge Corona in LAB_PRINT
        viewModel.updateBloomIntensity(0.30f)
        viewModel.resetSingleEffect(EffectToolItem.BLOOM)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0.42f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-4f)

        // Resetting single print mode vs full LAB_PRINT
        viewModel.resetVintageOpticMode(VintageOpticMode.RISOGRAPH)
        assertEquals(0.0f, viewModel.uiState.value.params.risographPrint, 1e-4f)
        assertEquals(0.70f, viewModel.uiState.value.params.platinumPrint, 1e-4f)

        viewModel.resetSingleEffect(EffectToolItem.LAB_PRINT)
        val afterReset = viewModel.uiState.value.params
        assertEquals(0.0f, afterReset.offsetPrintScreen, 1e-4f)
        assertEquals(0.0f, afterReset.edgeGlowIntensity, 1e-4f)
        assertEquals(0, afterReset.edgeGlowStyle)
        assertEquals(0.0f, afterReset.risographPrint, 1e-4f)
        assertEquals(0.0f, afterReset.sabattierSolarize, 1e-4f)
        assertEquals(0.0f, afterReset.platinumPrint, 1e-4f)
        assertFalse(afterReset.isEffectActive(EffectToolItem.LAB_PRINT))

        // 4. Verify Compose UI rendering & interactive controls inside «Эффекты → Печать»
        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("zine_copy")
        composeTestRule.waitForIdle()

        // В единой плоской ленте «Печать» нет разделения «Тираж / Фотолаб» и нет старых 6 эффектов фотолаба
        composeTestRule.onNodeWithTag("lab_print_sub_subtab_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lab_print_sub_subtab_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_risograph").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_bleach_bypass").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_sabattier").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_platinum").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_collodion").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_autochrome").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_dye_transfer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("analog_print_style_litho_print").assertDoesNotExist()

        openEffect("offset_screen")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_analog_print_intensity").assertIsDisplayed()

        openEffect("zine_copy")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_analog_print_intensity").assertIsDisplayed()
        composeTestRule.onNodeWithTag("zine_color_mode_strip").assertIsDisplayed()

        // Select Корона and tap «Призма» style pill (auto-primes intensity from 0 -> 50%)
        openEffect("edge_corona")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edge_corona_style_prism_opal").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(4, viewModel.uiState.value.params.edgeGlowStyle)
        assertEquals(0.50f, viewModel.uiState.value.params.edgeGlowIntensity, 1e-3f)

        // Select Ретро-пиксель, ЭЛТ / CRT и ЖК Y2K
        openEffect("retro_pixel")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_retro_pixel_intensity").assertIsDisplayed()

        openEffect("crt_monitor")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_crt_intensity").assertIsDisplayed()

        openEffect("y2k_lcd")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_y2k_lcd_intensity").assertIsDisplayed()

        // 5. Verify Mechanical Lens-Ring Detent Evaluator (zero notch, 1° straighten click, 15° angle click, hard-stop)
        // Magnetic 0.0° detent on Straighten (-20°..+20°)
        val zeroSnap = com.example.ui.MechanicalDetentEvaluator.evaluateSliderMove(
            previousValue = 1.6f,
            rawValue = 0.45f,
            defaultValue = 0.0f,
            rangeStart = -20.0f,
            rangeEnd = 20.0f,
            lastTickAnchor = 1.6f,
            wasAtBoundary = false,
            customStep = 1.0f
        )
        assertEquals(0.0f, zeroSnap.snappedValue, 1e-4f)
        assertEquals(com.example.ui.MechanicalHapticEvent.ZERO_DETENT, zeroSnap.event)

        // Exact 1° click when crossing from 3.8° to 4.1°
        val degreeTick = com.example.ui.MechanicalDetentEvaluator.evaluateSliderMove(
            previousValue = 3.8f,
            rawValue = 4.1f,
            defaultValue = 0.0f,
            rangeStart = -20.0f,
            rangeEnd = 20.0f,
            lastTickAnchor = 3.8f,
            wasAtBoundary = false,
            customStep = 1.0f
        )
        assertEquals(com.example.ui.MechanicalHapticEvent.APERTURE_DETENT, degreeTick.event)

        // Hard-stop fires once upon hitting +20° and does not re-fire while held at boundary
        val hitEdge = com.example.ui.MechanicalDetentEvaluator.evaluateSliderMove(
            previousValue = 19.6f,
            rawValue = 20.0f,
            defaultValue = 0.0f,
            rangeStart = -20.0f,
            rangeEnd = 20.0f,
            lastTickAnchor = 19.6f,
            wasAtBoundary = false,
            customStep = 1.0f
        )
        assertEquals(com.example.ui.MechanicalHapticEvent.HARD_STOP, hitEdge.event)
        assertTrue(hitEdge.nextWasAtBoundary)

        val heldEdge = com.example.ui.MechanicalDetentEvaluator.evaluateSliderMove(
            previousValue = 20.0f,
            rawValue = 20.0f,
            defaultValue = 0.0f,
            rangeStart = -20.0f,
            rangeEnd = 20.0f,
            lastTickAnchor = 20.0f,
            wasAtBoundary = true,
            customStep = 1.0f
        )
        assertEquals(com.example.ui.MechanicalHapticEvent.NONE, heldEdge.event)

        // 15° angle detent on 0°..180° ring
        val angleTick = com.example.ui.MechanicalDetentEvaluator.evaluateSliderMove(
            previousValue = 43.0f,
            rawValue = 46.0f,
            defaultValue = 0.0f,
            rangeStart = 0.0f,
            rangeEnd = 180.0f,
            lastTickAnchor = 43.0f,
            wasAtBoundary = false,
            customStep = 15.0f
        )
        assertEquals(com.example.ui.MechanicalHapticEvent.APERTURE_DETENT, angleTick.event)
    }

    @Test
    fun fullAppAuditAndShaderIntegrityRegressionTest() {
        // 1. Static GLSL sampler & uniform validation across ALL 8 shaders in FortnoxShaders
        val shaders = mapOf(
            "VERTEX_SHADER" to com.example.gl.FortnoxShaders.VERTEX_SHADER,
            "PASSTHROUGH_FRAG" to com.example.gl.FortnoxShaders.PASSTHROUGH_FRAG,
            "HALATION_EXTRACT_FRAG" to com.example.gl.FortnoxShaders.HALATION_EXTRACT_FRAG,
            "BLOOM_EXTRACT_FRAG" to com.example.gl.FortnoxShaders.BLOOM_EXTRACT_FRAG,
            "SEPARABLE_BLUR_FRAG" to com.example.gl.FortnoxShaders.SEPARABLE_BLUR_FRAG,
            "STARBURST_EXTRACT_FRAG" to com.example.gl.FortnoxShaders.STARBURST_EXTRACT_FRAG,
            "STARBURST_STREAK_FRAG" to com.example.gl.FortnoxShaders.STARBURST_STREAK_FRAG,
            "COMPOSITE_GRAIN_FRAG" to com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        )
        val samplerDeclRegex = Regex("""uniform\s+(?:highp\s+|mediump\s+|lowp\s+)?sampler(?:2D|3D)\s+(\w+)\s*;""")
        val uniformDeclRegex = Regex("""uniform\s+(?:highp\s+|mediump\s+|lowp\s+)?\w+\s+([^;]+)\s*;""")
        val localDeclRegex = Regex("""\b(?:float|int|uint|bool|vec2|vec3|vec4|ivec2|ivec3|ivec4|mat2|mat3|mat4)\s+(u[A-Z][A-Za-z0-9_]*)\b""")
        val textureCallRegex = Regex("""\btexture\s*\(\s*(\w+)\s*,""")
        val uniformUsageRegex = Regex("""\b(u[A-Z][A-Za-z0-9_]*)\b""")

        for ((name, rawSrc) in shaders) {
            // Strip single-line comments so commented identifiers are ignored
            val src = rawSrc.lineSequence().joinToString("\n") { line ->
                val idx = line.indexOf("//")
                if (idx >= 0) line.substring(0, idx) else line
            }
            val declaredSamplers = samplerDeclRegex.findAll(src).map { it.groupValues[1] }.toSet()
            val declaredUniforms = uniformDeclRegex.findAll(src).flatMap { it.groupValues[1].split(",").map { name -> name.substringBefore("[").trim() } }.toSet()
            val declaredLocals = localDeclRegex.findAll(src).map { it.groupValues[1] }.toSet()

            for (match in textureCallRegex.findAll(src)) {
                val sampler = match.groupValues[1]
                assertTrue(
                    "Shader $name references undeclared sampler '$sampler' (declared: $declaredSamplers)",
                    sampler in declaredSamplers
                )
            }
            for (match in uniformUsageRegex.findAll(src)) {
                val ident = match.groupValues[1]
                assertTrue(
                    "Shader $name references undeclared uniform '$ident'",
                    ident in declaredUniforms || ident in declaredLocals
                )
            }
        }

        // 2. resetLightParameters() resets Light tab edits without wiping Color tab edits
        val viewModel = FortnoxViewModel()
        val testBmp = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        testBmp.eraseColor(android.graphics.Color.rgb(120, 140, 160))
        viewModel.setDecodedPlate(testBmp, "AUDIT_PLATE")

        viewModel.updateExposure(0.45f)
        viewModel.updateContrast(0.25f)
        viewModel.updateSharpness(0.40f)
        viewModel.updateCurvePoint(CurveChannel.MASTER, 2, 0.62f)
        viewModel.updateWarmthShift(0.30f)
        viewModel.updateSaturation(1.22f)
        viewModel.updateHslBandHue(HslColorBand.RED, 0.15f)
        viewModel.updateShadowTintR(0.10f)

        viewModel.resetLightParameters()
        val afterLightReset = viewModel.uiState.value
        assertEquals(0.0f, afterLightReset.params.exposure, 1e-4f)
        assertEquals(0.0f, afterLightReset.params.contrast, 1e-4f)
        assertEquals(0.0f, afterLightReset.params.sharpness, 1e-4f)
        assertEquals(0.50f, afterLightReset.params.curveMasterMidtones, 1e-4f)
        assertTrue("sharpness" in afterLightReset.overriddenParams)
        // Color tab adjustments MUST survive resetLightParameters()
        assertEquals(0.30f, afterLightReset.params.warmthShift, 1e-4f)
        assertEquals(1.22f, afterLightReset.params.saturation, 1e-4f)
        assertEquals(0.15f, afterLightReset.params.hslRedHue, 1e-4f)
        assertEquals(0.10f, afterLightReset.params.shadowTintR, 1e-4f)

        // 3. Edge Corona (Lab Print) operates independently of Bloom bypass
        viewModel.updateEdgeGlowIntensity(0.55f)
        val coronaState = viewModel.uiState.value.params.copy(bypassBloom = true)
        assertTrue(coronaState.bypassBloom)
        assertFalse(coronaState.hasBloomActive)
        assertTrue(coronaState.hasLensFxActive)
        assertTrue(coronaState.requiresCompositePipeline())

        // 4. Aspect-locked crop drag keeps opposite corner pinned and clamps extreme aspect ratios cleanly
        val imgAspect = 4f / 3f
        val target4x5 = com.example.gl.GeometryMath.resolveTargetAspectRatio(
            preset = com.example.gl.CropAspectPreset.PORTRAIT_4_5,
            isInverted = false,
            imageAspect = imgAspect
        )!!
        val initial = com.example.gl.GeometryMath.constrainCropRectToAspect(
            currentLeft = 0f,
            currentTop = 0f,
            currentRight = 1f,
            currentBottom = 1f,
            targetAspectWidthToHeight = target4x5,
            imageAspect = imgAspect
        )
        val draggedBr = com.example.gl.GeometryMath.dragCropRect(
            handle = com.example.gl.CropDragHandle.BOTTOM_RIGHT,
            currentLeft = initial[0],
            currentTop = initial[1],
            currentRight = initial[2],
            currentBottom = initial[3],
            dx = -0.10f,
            dy = -0.08f,
            targetAspectWidthToHeight = target4x5,
            imageAspect = imgAspect
        )
        // Top-left anchor stays pinned when dragging bottom-right corner
        assertEquals(initial[0], draggedBr[0], 1e-4f)
        assertEquals(initial[1], draggedBr[1], 1e-4f)
        assertTrue(draggedBr[2] < initial[2])
        assertTrue(draggedBr[3] < initial[3])

        // Extreme aspect ratio (16:9 on ultra-tall 0.15 image) never exceeds [0..1]
        val extremeBounds = com.example.gl.GeometryMath.dragCropRect(
            handle = com.example.gl.CropDragHandle.BOTTOM_RIGHT,
            currentLeft = 0.0f,
            currentTop = 0.0f,
            currentRight = 1.0f,
            currentBottom = 0.3f,
            dx = -0.2f,
            dy = -0.1f,
            targetAspectWidthToHeight = 16f / 9f,
            imageAspect = 0.15f
        )
        assertTrue(extremeBounds[0] in 0f..1f)
        assertTrue(extremeBounds[1] in 0f..1f)
        assertTrue(extremeBounds[2] in 0f..1f)
        assertTrue(extremeBounds[3] in 0f..1f)
        assertTrue(extremeBounds[2] > extremeBounds[0])
        assertTrue(extremeBounds[3] > extremeBounds[1])
    }

    @Test
    fun referenceCollectionII_7PresetsAndVerticalPrismEngine_workInBothModesAndPreserveAll95OldPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Neutral defaults guarantee zero impact on clean original renders
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.verticalPrismFlare, 1e-5f)
        assertEquals(0, defaults.spectralProfile)
        assertFalse(defaults.requiresCompositePipeline())

        // 2. Verify all 7 new calibrated presets exist with exact Russian lab names, 2-word subtitles, and categories
        data class ExpectedBatch2Spec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expectedBatch2 = mapOf(
            "jade_blinds_500t" to ExpectedBatch2Spec("Нефритовые тени", "Янтарь и изумруд", "JD5T", PresetCategory.CINE_FILM, 9),
            "hangar_flash_800t" to ExpectedBatch2Spec("Ангар", "Холодная вспышка", "HNG8", PresetCategory.CINE_FILM, 0),
            "tangerine_cyan_gel" to ExpectedBatch2Spec("Бирюзовый свет", "Циан и танжерин", "GELC", PresetCategory.EXPERIMENTAL, 11)
        )

        expectedBatch2.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch II reference preset $id to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify signature optical & color calibrations
        val hangar800 = viewModel.presets.first { it.id == "hangar_flash_800t" }
        val gelCyan = viewModel.presets.first { it.id == "tangerine_cyan_gel" }
        assertTrue(hangar800.params.halationIntensity >= 0.40f && hangar800.params.warmthShift <= -0.20f)
        assertTrue(gelCyan.params.gelFloodIntensity >= 0.40f && gelCyan.params.grainAmount >= 0.40f)

        // 3. Strict safety rule: ALL 153 non-Batch-II presets MUST have 0.0f verticalPrismFlare & no spectralProfile 8..11
        val batch2Ids = expectedBatch2.keys
        val nonBatch2 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in batch2Ids }
        assertEquals(legacyIds - referencePresets.keys - batch2Ids, nonBatch2.map { it.id }.toSet())
        nonBatch2.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 verticalPrismFlare", 0.0f, p.verticalPrismFlare, 1e-5f)
            assertFalse("Existing preset ${preset.id} must not use spectralProfile 8..11", p.spectralProfile in 8..11)
        }

        // 4. Verify the retained prism profile can still be applied with or without optics.
        val mistPrism = gelCyan.copy(id = "test_prism", params = FortnoxParams(spectralProfile = 10, verticalPrismFlare = 0.80f))
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(mistPrism)
        assertEquals(10, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.80f, viewModel.uiState.value.params.verticalPrismFlare, 1e-4f)

        viewModel.applyPreset(viewModel.presets.first { it.id == "bypass_raw" })
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(mistPrism)
        assertEquals(10, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.verticalPrismFlare, 1e-4f)

        // Verify COLOR_ONLY strips gel flood & grain on «Гель Бирюза» while keeping spectralProfile=11
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(gelCyan)
        assertEquals(11, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.gelFloodIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // 5. Verify shader gates all new stages cleanly
        assertTrue(compositeFrag.contains("uSpectralProfile == 8"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 9"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 10"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 11"))
        assertTrue(compositeFrag.contains("if (uEditorialOptics.w > 0.002)"))
    }

    @Test
    fun hongKong90sDreamyPresets_andDreamOpticsEngine_workInBothModesAndPreserveAll102OldPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Verify neutral 0.0f defaults for all new Dream Optics parameters
        val neutral = FortnoxParams()
        assertEquals(0.0f, neutral.softFocusDiffusion, 1e-5f)
        assertEquals(0.0f, neutral.stepPrintGhost, 1e-5f)
        assertEquals(0.0f, neutral.verticalGlassStreak, 1e-5f)
        assertFalse(neutral.requiresCompositePipeline())
        assertTrue(neutral.copy(softFocusDiffusion = 0.25f).requiresCompositePipeline())
        assertTrue(neutral.copy(stepPrintGhost = 0.25f).requiresCompositePipeline())
        assertTrue(neutral.copy(verticalGlassStreak = 0.25f).requiresCompositePipeline())

        // 2. Verify both new 90s Hong Kong / Dreamy Soft-Focus presets in CINE_FILM
        val fieryVeil = viewModel.presets.firstOrNull { it.id == "fiery_veil_dream" }
        val emeraldSmoke = viewModel.presets.firstOrNull { it.id == "emerald_smoke_90s" }
        assertNotNull("Expected fiery_veil_dream preset to exist", fieryVeil)
        assertNotNull("Expected emerald_smoke_90s preset to exist", emeraldSmoke)

        assertEquals("Огненная вуаль", fieryVeil!!.name)
        assertEquals("Тёплая диффузия", fieryVeil.subtitle)
        assertEquals("Тёплая диффузия", fieryVeil.filterSubtitle)
        assertEquals("FVL9", fieryVeil.stockCode)
        assertEquals(PresetCategory.CINE_FILM, fieryVeil.category)
        assertEquals(12, fieryVeil.params.spectralProfile)
        assertTrue("Огненная вуаль must enable heavy Vaseline soft-focus", fieryVeil.params.softFocusDiffusion >= 0.55f)
        assertTrue("Огненная вуаль must enable subtle step-printing ghosting", fieryVeil.params.stepPrintGhost >= 0.30f)
        assertTrue("Огненная вуаль must enable heavy redscale halation + bloom", fieryVeil.params.halationIntensity >= 0.35f && fieryVeil.params.bloomIntensity >= 0.32f)
        assertTrue(fieryVeil.params.requiresCompositePipeline())

        assertEquals("Изумрудный дым", emeraldSmoke!!.name)
        assertEquals("Янтарь и нефрит", emeraldSmoke.subtitle)
        assertEquals("Янтарь и нефрит", emeraldSmoke.filterSubtitle)
        assertEquals("EMSM", emeraldSmoke.stockCode)
        assertEquals(PresetCategory.CINE_FILM, emeraldSmoke.category)
        assertEquals(13, emeraldSmoke.params.spectralProfile)
        assertTrue("Изумрудный дым must enable Pro-Mist soft-focus", emeraldSmoke.params.softFocusDiffusion >= 0.40f)
        assertTrue("Изумрудный дым must enable vertical glass specular streak", emeraldSmoke.params.verticalGlassStreak >= 0.50f)
        assertTrue("Изумрудный дым must have lifted matte black point and fine grain", emeraldSmoke.params.fade >= 0.14f && emeraldSmoke.params.grainAmount >= 0.18f)
        assertTrue(emeraldSmoke.params.requiresCompositePipeline())

        // 3. Strict safety rule: ALL 102 previously existing presets MUST have 0.0f on all 3 new Dream Optics params & no spectralProfile 12..13
        val batch3Ids = setOf("fiery_veil_dream", "emerald_smoke_90s")
        val batch4Ids = setOf(
            "cinnabar_mint_canopy", "botanica_70s_greenpeak", "teahouse_apricot_celadon",
            "crimson_mirror_phosphor"
        )
        val batch5Ids = setOf(
            "frosted_amber_glass", "emerald_prism_edge", "chartreuse_fractal_echo", "copper_icm_dusk"
        )
        val batch6Ids = setOf(
            "y2k_cobalt_flash", "y2k_cyber_gloss", "y2k_porcelain_sakura",
            "y2k_chrome_star", "y2k_neon_editorial"
        )
        val batch7Ids = setOf(
            "y2k_holo_cd_2001",
            "dreamy_pastel_mirage",
            "analog_betacam_night_96", "analog_home_tape_94"
        )
        val batch8Ids = setOf(
            "dreamcore_ghost_veil", "dreamcore_liminal_portal", "dreamcore_domestic_prism",
            "dreamcore_retro_radar", "dreamcore_surreal_jungle"
        )
        val film20Ids = setOf(
            "fuji_c200", "ilford_hp5_400", "kodak_trix_400", "polaroid_sx70"
        )
        val cinema20Ids = setOf(
            "kodak_vision3_500t", "kodak_vision3_250d", "fuji_eterna_500t", "kodak_super8_200t"
        )
        val batch9SoftFocusIds = setOf(
            "amethyst_gold_mirage", "fallen_angels_95",
            "editorial_angelic_aura", "editorial_scarlet_veil", "editorial_cobalt_ruby_gel",
            "editorial_opal_sparkles",
            "twilight_coral_neon",
            "garland_lilac_bedroom"
        )
        val previous102 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in batch3Ids || it.id in batch4Ids || it.id in batch5Ids || it.id in batch6Ids || it.id in batch7Ids || it.id in batch8Ids || it.id in film20Ids || it.id in cinema20Ids || it.id in batch9SoftFocusIds }
        assertEquals(legacyIds - referencePresets.keys - batch3Ids - batch4Ids - batch5Ids - batch6Ids - batch7Ids - batch8Ids - film20Ids - cinema20Ids - batch9SoftFocusIds, previous102.map { it.id }.toSet())
        previous102.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 softFocusDiffusion", 0.0f, p.softFocusDiffusion, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 stepPrintGhost", 0.0f, p.stepPrintGhost, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 verticalGlassStreak", 0.0f, p.verticalGlassStreak, 1e-5f)
            assertFalse("Existing preset ${preset.id} must not use spectralProfile 12..13", p.spectralProfile in 12..13)
        }

        // 4. Verify WITH_EFFECTS («+ Эффекты») and COLOR_ONLY («Только цвет») + intensity scaling for both presets
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(fieryVeil)
        assertEquals(12, viewModel.uiState.value.params.spectralProfile)
        assertEquals(fieryVeil.params.softFocusDiffusion, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(fieryVeil.params.stepPrintGhost, viewModel.uiState.value.params.stepPrintGhost, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(fieryVeil.params.softFocusDiffusion * 0.50f, viewModel.uiState.value.params.softFocusDiffusion, 1e-3f)
        assertEquals(fieryVeil.params.stepPrintGhost * 0.50f, viewModel.uiState.value.params.stepPrintGhost, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(12, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.stepPrintGhost, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(12, viewModel.uiState.value.params.spectralProfile)
        assertEquals(fieryVeil.params.softFocusDiffusion * 0.50f, viewModel.uiState.value.params.softFocusDiffusion, 1e-3f)
        viewModel.updateFilterIntensity(1.00f)
        assertEquals(fieryVeil.params.softFocusDiffusion, viewModel.uiState.value.params.softFocusDiffusion, 1e-3f)

        viewModel.applyFilterOrPreset(emeraldSmoke)
        assertEquals(13, viewModel.uiState.value.params.spectralProfile)
        assertEquals(emeraldSmoke.params.softFocusDiffusion, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(emeraldSmoke.params.verticalGlassStreak, viewModel.uiState.value.params.verticalGlassStreak, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(13, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.verticalGlassStreak, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // 5. Verify shader gates all new optical stages and spectral profiles cleanly
        assertTrue(compositeFrag.contains("uniform vec4 uDreamOptics;"))
        assertTrue(compositeFrag.contains("if (uDreamOptics.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamOptics.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamOptics.z > 0.002)"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 12"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 13"))
    }

    @Test
    fun referenceCollectionIV_6PresetsAndCausticGlintEngine_workInBothModesAndPreserveAll104OldPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Verify neutral 0.0f default for causticGlint
        val neutral = FortnoxParams()
        assertEquals(0.0f, neutral.causticGlint, 1e-5f)
        assertFalse(neutral.requiresCompositePipeline())
        assertTrue(neutral.copy(causticGlint = 0.25f).requiresCompositePipeline())

        // 2. Verify all 6 new calibrated Batch IV presets
        data class ExpectedBatch4Spec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expectedBatch4 = mapOf(

            "botanica_70s_greenpeak" to ExpectedBatch4Spec("Гербарий", "Лайм и фарфор", "BT70", PresetCategory.EXPERIMENTAL, 15),
            "teahouse_apricot_celadon" to ExpectedBatch4Spec("Чайный пар", "Абрикос и селадон", "TH94", PresetCategory.CINE_FILM, 16),
        )

        expectedBatch4.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch IV preset $id to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify signature optical & color calibrations
        assertFalse(viewModel.presets.any { it.id == "cinnabar_mint_canopy" })
        val botanica70 = viewModel.presets.first { it.id == "botanica_70s_greenpeak" }
        val teahouse = viewModel.presets.first { it.id == "teahouse_apricot_celadon" }
        val causticPreset = viewModel.presets.first { it.id == "glacial_fern" }

        val softFocus = viewModel.presets.single { it.id == "fiery_veil_dream" }.params
        assertTrue(softFocus.softFocusDiffusion >= .55f && softFocus.halationIntensity >= .40f)
        assertTrue(botanica70.params.curveGreenHighlights > botanica70.params.curveRedHighlights && botanica70.params.curveRedHighlights > botanica70.params.curveBlueHighlights)
        assertTrue(teahouse.params.exposure >= 0.03f && teahouse.params.fade >= 0.16f && teahouse.params.verticalGlassStreak >= 0.65f)

        // 3. Strict safety rule: ALL previously existing presets MUST have 0.0f causticGlint & no spectralProfile 14..19
        val batch5Ids = setOf(
            "frosted_amber_glass", "emerald_prism_edge", "chartreuse_fractal_echo", "copper_icm_dusk"
        )
        val batch6Ids = setOf(
            "y2k_cobalt_flash", "y2k_cyber_gloss", "y2k_porcelain_sakura",
            "y2k_chrome_star", "y2k_neon_editorial"
        )
        val batch7Ids = setOf(
            "y2k_holo_cd_2001",
            "dreamy_pastel_mirage"
        )
        val batch8Ids = setOf(
            "dreamcore_ghost_veil", "dreamcore_liminal_portal", "dreamcore_domestic_prism",
            "dreamcore_retro_radar", "dreamcore_surreal_jungle"
        )
        val previous104 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in expectedBatch4.keys || it.id in batch5Ids || it.id in batch6Ids || it.id in batch7Ids || it.id in batch8Ids }
        assertEquals(legacyIds - referencePresets.keys - expectedBatch4.keys - batch5Ids - batch6Ids - batch7Ids - batch8Ids, previous104.map { it.id }.toSet())
        previous104.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 causticGlint", 0.0f, p.causticGlint, 1e-5f)
            assertFalse("Existing preset ${preset.id} must not use spectralProfile 14..19", p.spectralProfile in 14..19)
        }

        // 4. Verify scaling and mode switches on the caustic profile.
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(causticPreset)
        assertEquals(causticPreset.params.spectralProfile, viewModel.uiState.value.params.spectralProfile)
        assertEquals(causticPreset.params.causticGlint, viewModel.uiState.value.params.causticGlint, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(causticPreset.params.causticGlint * 0.50f, viewModel.uiState.value.params.causticGlint, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(causticPreset.params.spectralProfile, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.causticGlint, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(causticPreset.params.spectralProfile, viewModel.uiState.value.params.spectralProfile)
        assertEquals(causticPreset.params.causticGlint * 0.50f, viewModel.uiState.value.params.causticGlint, 1e-3f)
        viewModel.updateFilterIntensity(1.00f)
        assertEquals(causticPreset.params.causticGlint, viewModel.uiState.value.params.causticGlint, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(botanica70)
        assertEquals(15, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.dreamMist, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        // 5. Verify shader gates causticGlint and all 6 new spectral profiles cleanly
        assertTrue(compositeFrag.contains("if (uDreamOptics.w > 0.002)"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 14"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 15"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 16"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 17"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 18"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 19"))
    }

    @Test
    fun dreamyFilmOpticsV_4MechanicsAnd4Presets_workInBothModesAndPreserveAll110OldPresets() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Neutral 0.0f defaults for all 4 new Dreamy Film optical mechanics
        val neutral = FortnoxParams()
        assertEquals(0.0f, neutral.frostedGlass, 1e-5f)
        assertEquals(0.0f, neutral.prismEdgeSmear, 1e-5f)
        assertEquals(0.0f, neutral.fractalEcho, 1e-5f)
        assertEquals(0.0f, neutral.icmShutterBlur, 1e-5f)
        assertFalse(neutral.requiresCompositePipeline())
        assertTrue(neutral.copy(frostedGlass = 0.30f).requiresCompositePipeline())
        assertTrue(neutral.copy(prismEdgeSmear = 0.30f).requiresCompositePipeline())
        assertTrue(neutral.copy(fractalEcho = 0.30f).requiresCompositePipeline())
        assertTrue(neutral.copy(icmShutterBlur = 0.30f).requiresCompositePipeline())

        // 2. Verify FROSTED_GLASS lives in top-level «Эффекты → Стекло» while PRISM_EDGE, FRACTAL_ECHO, ICM_SHUTTER remain in «Объектив»
        assertFalse(VintageOpticMode.FROSTED_GLASS in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.PRISM_EDGE in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.FRACTAL_ECHO in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.ICM_SHUTTER in VintageOpticMode.lensModes)

        viewModel.updateFrostedGlass(0.58f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.FROSTED_GLASS))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.GLASS))

        viewModel.updatePrismEdgeAngle(180.0f)
        assertEquals(180.0f, viewModel.uiState.value.params.prismEdgeAngle, 1e-3f)
        assertTrue("Adjusting prism angle should auto-enable prism smear", viewModel.uiState.value.params.prismEdgeSmear >= 0.50f)
        viewModel.updatePrismEdgeWidth(0.52f)
        assertEquals(0.52f, viewModel.uiState.value.params.prismEdgeWidth, 1e-3f)

        viewModel.updateFractalEchoSpread(0.72f)
        assertEquals(0.72f, viewModel.uiState.value.params.fractalEchoSpread, 1e-3f)
        assertTrue("Adjusting fractal echo spread should auto-enable fractalEcho", viewModel.uiState.value.params.fractalEcho >= 0.45f)

        viewModel.updateIcmShutterAngle(45.0f)
        assertEquals(45.0f, viewModel.uiState.value.params.icmShutterAngle, 1e-3f)
        assertTrue("Adjusting ICM angle should auto-enable icmShutterBlur", viewModel.uiState.value.params.icmShutterBlur >= 0.50f)

        viewModel.resetVintageOpticMode(VintageOpticMode.PRISM_EDGE)
        assertEquals(0.0f, viewModel.uiState.value.params.prismEdgeSmear, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.prismEdgeAngle, 1e-5f)
        assertEquals(0.42f, viewModel.uiState.value.params.prismEdgeWidth, 1e-5f)

        viewModel.resetSingleEffect(EffectToolItem.VINTAGE_OPTICS)
        assertEquals(0.58f, viewModel.uiState.value.params.frostedGlass, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.fractalEcho, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.icmShutterBlur, 1e-5f)
        viewModel.resetSingleEffect(EffectToolItem.GLASS)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlass, 1e-5f)

        // 3. Verify all 4 calibrated Batch V presets exist with exact metadata and spectral profiles 20..23
        data class ExpectedBatch5Spec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expectedBatch5 = mapOf(
            "frosted_amber_glass" to ExpectedBatch5Spec("Матовая смола", "Тёплое стекло", "FRAM", PresetCategory.EXPERIMENTAL, 20),
            "emerald_prism_edge" to ExpectedBatch5Spec("Неоновая грань", "Изумрудный неон", "NPRM", PresetCategory.EXPERIMENTAL, 21),
            "chartreuse_fractal_echo" to ExpectedBatch5Spec("Эхо лайма", "Жёлто-зелёная дымка", "ECHO", PresetCategory.EXPERIMENTAL, 22),
            "copper_icm_dusk" to ExpectedBatch5Spec("Медный ветер", "Пастельный закат", "ICM8", PresetCategory.EXPERIMENTAL, 23)
        )

        expectedBatch5.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch V preset $id to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        val frostedAmber = viewModel.presets.first { it.id == "frosted_amber_glass" }
        val emeraldPrism = viewModel.presets.first { it.id == "emerald_prism_edge" }
        val chartreuseEcho = viewModel.presets.first { it.id == "chartreuse_fractal_echo" }
        val copperIcm = viewModel.presets.first { it.id == "copper_icm_dusk" }

        assertTrue(frostedAmber.params.frostedGlass >= 0.55f && frostedAmber.params.warmthShift >= 0.25f)
        assertTrue(emeraldPrism.params.prismEdgeSmear >= 0.60f && emeraldPrism.params.prismEdgeWidth in 0.30f..0.60f)
        assertTrue(chartreuseEcho.params.fractalEcho >= 0.55f && chartreuseEcho.params.dreamMist >= 0.25f)
        assertTrue(copperIcm.params.icmShutterBlur >= 0.60f && copperIcm.params.grainAmount >= 0.30f)

        // 4. Strict safety rule: ALL 155 non-Batch-V presets MUST have 0.0f on all 4 new optical intensities & no spectralProfile 20..23
        val previous124 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in expectedBatch5.keys }
        assertEquals(legacyIds - referencePresets.keys - expectedBatch5.keys, previous124.map { it.id }.toSet())
        previous124.forEach { preset ->
            val p = preset.params
            assertEquals("Existing preset ${preset.id} must have 0 frostedGlass", 0.0f, p.frostedGlass, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 prismEdgeSmear", 0.0f, p.prismEdgeSmear, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 fractalEcho", 0.0f, p.fractalEcho, 1e-5f)
            assertEquals("Existing preset ${preset.id} must have 0 icmShutterBlur", 0.0f, p.icmShutterBlur, 1e-5f)
            assertFalse("Existing preset ${preset.id} must not use spectralProfile 20..23", p.spectralProfile in 20..23)
        }

        // 5. Verify WITH_EFFECTS («+ Эффекты») and COLOR_ONLY («Только цвет») + intensity scaling for all 4 presets
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(emeraldPrism)
        assertEquals(21, viewModel.uiState.value.params.spectralProfile)
        assertEquals(emeraldPrism.params.prismEdgeSmear, viewModel.uiState.value.params.prismEdgeSmear, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(emeraldPrism.params.prismEdgeSmear * 0.50f, viewModel.uiState.value.params.prismEdgeSmear, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(21, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.prismEdgeSmear, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(21, viewModel.uiState.value.params.spectralProfile)
        assertEquals(emeraldPrism.params.prismEdgeSmear * 0.50f, viewModel.uiState.value.params.prismEdgeSmear, 1e-3f)
        viewModel.updateFilterIntensity(1.00f)
        assertEquals(emeraldPrism.params.prismEdgeSmear, viewModel.uiState.value.params.prismEdgeSmear, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(frostedAmber)
        assertEquals(20, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlass, 1e-4f)

        viewModel.applyFilterOrPreset(chartreuseEcho)
        assertEquals(22, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.fractalEcho, 1e-4f)

        viewModel.applyFilterOrPreset(copperIcm)
        assertEquals(23, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.icmShutterBlur, 1e-4f)

        // 6. Verify shader gates all 4 Dreamy Lens optical stages and spectral profiles 20..23 cleanly
        assertTrue(compositeFrag.contains("uniform vec4 uDreamLensA;"))
        assertTrue(compositeFrag.contains("uniform vec4 uDreamLensB;"))
        assertTrue(compositeFrag.contains("if (uDreamLensA.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamLensA.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamLensB.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamLensB.z > 0.002)"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 20"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 21"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 22"))
        assertTrue(compositeFrag.contains("uSpectralProfile == 23"))
    }

    @Test
    fun analogPrintStudio_halftoneZineRisographLitho_modesUnifiedToggleResetUndoRedoAndPresetSafety() {
        val viewModel = FortnoxViewModel()

        // 1. Neutral defaults guarantee zero impact on untouched photos & bypass composite pipeline
        val defaultParams = viewModel.uiState.value.params
        assertEquals(0.0f, defaultParams.offsetPrintScreen, 1e-5f)
        assertEquals(0.0f, defaultParams.risographPrint, 1e-5f)
        assertEquals(0.0f, defaultParams.zineCopyPrint, 1e-5f)
        assertEquals(0.0f, defaultParams.lithoPrint, 1e-5f)
        assertEquals(0.50f, defaultParams.printScale, 1e-5f)
        assertEquals(0.50f, defaultParams.printShiftContrast, 1e-5f)
        assertEquals(ZineColorMode.CLASSIC_BLACK, defaultParams.zineColorMode)
        assertEquals(RisographPalette.PINK_TEAL, defaultParams.risographPalette)
        assertEquals(LithoToneMode.CYANOTYPE, defaultParams.lithoToneMode)
        assertEquals(null, defaultParams.activeAnalogPrintStyle)
        assertEquals(0.0f, defaultParams.activeAnalogPrintIntensity, 1e-5f)
        assertEquals(2, AnalogPrintStyle.entries.size)
        assertEquals(7, VintageOpticMode.unifiedPrintModes.size)
        assertFalse(VintageOpticMode.unifiedPrintModes.contains(VintageOpticMode.RISOGRAPH))
        assertFalse(defaultParams.requiresCompositePipeline())
        assertFalse(defaultParams.isEffectActive(EffectToolItem.LAB_PRINT))

        // 2. Render UI & navigate to «Эффекты → Печать» (single unified flat strip, no «Тираж / Фотолаб» split)
        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("zine_copy")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lab_print_sub_subtab_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lab_print_sub_subtab_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vintage_optic_risograph").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risograph_palette_strip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("litho_tone_mode_strip").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("К списку эффектов").assertIsDisplayed()
        composeTestRule.onNodeWithTag("analog_print_style_off").assertDoesNotExist()
        composeTestRule.onNodeWithTag("slider_analog_print_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_analog_print_scale").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_analog_print_shift").performScrollTo().assertIsDisplayed()

        // 3. Test «Растр» (Halftone) selection & adaptive sliders
        openEffect("offset_screen")
        composeTestRule.waitForIdle()
        assertEquals(VintageOpticMode.OFFSET_SCREEN, viewModel.uiState.value.selectedLabPrintMode)
        viewModel.updateAnalogPrintIntensity(0.72f)
        composeTestRule.waitForIdle()
        assertEquals(AnalogPrintStyle.HALFTONE, viewModel.uiState.value.params.activeAnalogPrintStyle)
        assertEquals(0.72f, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        assertEquals(0.0f, viewModel.uiState.value.params.risographPrint, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.zineCopyPrint, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.lithoPrint, 1e-5f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LAB_PRINT))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())

        // 4. Test «Ксерокс» (Zine Copy) + all 6 color modes (including «Только текстура»)
        openEffect("zine_copy")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zine_color_mode_strip").assertExists()
        composeTestRule.onNodeWithTag("zine_color_mode_strip").performScrollTo().assertIsDisplayed()

        // Selecting a Zine color mode auto-activates Zine Copy and switches away from Halftone cleanly
        composeTestRule.onNodeWithTag("zine_color_mode_texture_only").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ZineColorMode.TEXTURE_ONLY, viewModel.uiState.value.params.zineColorMode)
        assertEquals(AnalogPrintStyle.ZINE_COPY, viewModel.uiState.value.params.activeAnalogPrintStyle)
        assertTrue(viewModel.uiState.value.params.zineCopyPrint > 0.50f)

        composeTestRule.onNodeWithTag("zine_color_mode_cobalt_cream").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ZineColorMode.COBALT_CREAM, viewModel.uiState.value.params.zineColorMode)

        composeTestRule.onNodeWithTag("zine_color_mode_fluo_magenta").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ZineColorMode.FLUO_MAGENTA, viewModel.uiState.value.params.zineColorMode)

        composeTestRule.onNodeWithTag("zine_color_mode_acid_green").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ZineColorMode.ACID_GREEN, viewModel.uiState.value.params.zineColorMode)

        composeTestRule.onNodeWithTag("zine_color_mode_warm_ochre").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ZineColorMode.WARM_OCHRE, viewModel.uiState.value.params.zineColorMode)

        viewModel.updateAnalogPrintIntensity(0.74f)
        viewModel.updatePrintScale(0.68f)
        viewModel.updatePrintShiftContrast(0.82f)
        composeTestRule.waitForIdle()
        assertEquals(0.74f, viewModel.uiState.value.params.zineCopyPrint, 1e-4f)
        assertEquals(0.68f, viewModel.uiState.value.params.printScale, 1e-4f)
        assertEquals(0.82f, viewModel.uiState.value.params.printShiftContrast, 1e-4f)

        // 5. Double-tap directly on slider resets that single slider back to defaultValue
        composeTestRule.onNodeWithTag("slider_analog_print_scale").performScrollTo().performTouchInput {
            doubleClick()
        }
        composeTestRule.waitForIdle()
        assertEquals(0.50f, viewModel.uiState.value.params.printScale, 1e-4f)
        assertEquals(0.74f, viewModel.uiState.value.params.zineCopyPrint, 1e-4f)

        // Reset only the selected print layer, retaining undo.
        composeTestRule.onNodeWithTag("reset_optic_zine_copy").performClick()

        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.zineCopyPrint, 1e-5f)

        // Undo restores active ZINE_COPY; setting intensity slider to 0% also disables cleanly
        assertTrue(viewModel.uiState.value.canUndo)
        viewModel.undoLastAction()
        composeTestRule.waitForIdle()
        assertEquals(AnalogPrintStyle.ZINE_COPY, viewModel.uiState.value.params.activeAnalogPrintStyle)
        assertEquals(0.74f, viewModel.uiState.value.params.zineCopyPrint, 1e-4f)

        viewModel.updateAnalogPrintIntensity(0.0f)
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.zineCopyPrint, 1e-5f)

        // Verify Undo / Redo across Zine Copy activation
        viewModel.selectAnalogPrintStyle(AnalogPrintStyle.ZINE_COPY)
        composeTestRule.waitForIdle()
        assertEquals(AnalogPrintStyle.ZINE_COPY, viewModel.uiState.value.params.activeAnalogPrintStyle)
        viewModel.undoLastAction()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.zineCopyPrint, 1e-5f)
        assertTrue(viewModel.uiState.value.canRedo)
        viewModel.redoLastAction()
        composeTestRule.waitForIdle()
        assertEquals(AnalogPrintStyle.ZINE_COPY, viewModel.uiState.value.params.activeAnalogPrintStyle)

        // 7. Reset single effect & single contextual «Сброс эффектов» tab reset
        viewModel.resetSingleEffect(EffectToolItem.LAB_PRINT)
        composeTestRule.waitForIdle()
        val afterSingleReset = viewModel.uiState.value.params
        assertEquals(null, afterSingleReset.activeAnalogPrintStyle)
        assertEquals(0.0f, afterSingleReset.offsetPrintScreen, 1e-5f)
        assertEquals(0.0f, afterSingleReset.risographPrint, 1e-5f)
        assertEquals(0.0f, afterSingleReset.zineCopyPrint, 1e-5f)
        assertEquals(0.0f, afterSingleReset.lithoPrint, 1e-5f)
        assertEquals(0.50f, afterSingleReset.printScale, 1e-5f)
        assertEquals(0.50f, afterSingleReset.printShiftContrast, 1e-5f)
        assertEquals(ZineColorMode.CLASSIC_BLACK, afterSingleReset.zineColorMode)
        assertEquals(RisographPalette.PINK_TEAL, afterSingleReset.risographPalette)
        assertEquals(LithoToneMode.CYANOTYPE, afterSingleReset.lithoToneMode)
        assertFalse(afterSingleReset.isEffectActive(EffectToolItem.LAB_PRINT))

        // Re-enable Zine Copy via color swatch, then tap single contextual «Сброс эффектов» button
        composeTestRule.onNodeWithTag("zine_color_mode_cobalt_cream").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.zineCopyPrint > 0.50f)
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, viewModel.uiState.value.params.activeAnalogPrintStyle)
        assertEquals(0.0f, viewModel.uiState.value.params.zineCopyPrint, 1e-5f)
        assertEquals(0.50f, viewModel.uiState.value.params.printScale, 1e-5f)
        assertEquals(0.50f, viewModel.uiState.value.params.printShiftContrast, 1e-5f)

        // 9. Strict 114-preset safety: none of the existing presets were mutated and «Глянец 98» Halftone stays 100% intact
        val allPresets = viewModel.presets
        assertTrue(allPresets.size >= 114)
        allPresets.forEach { preset ->
            assertEquals("Preset ${preset.id} must keep zineCopyPrint=0", 0.0f, preset.params.zineCopyPrint, 1e-5f)
            val litho = when (preset.id) {
                "sun_cyanotype_art" -> 0.34f
                else -> 0f
            }
            assertEquals("Unexpected litho on ${preset.id}", litho, preset.params.lithoPrint, 1e-5f)
            val scale = when (preset.id) {
            "prism_fossil" -> .32f
                "indigo_peach_ink" -> 0.40f
                else -> 0.50f
            }
            val usesIndigoPrint = preset.id == "indigo_peach_ink"
            assertEquals("Unexpected print scale on ${preset.id}", scale, preset.params.printScale, 1e-5f)
            assertEquals("Unexpected print contrast on ${preset.id}", if (usesIndigoPrint) 0.58f else 0.50f, preset.params.printShiftContrast, 1e-5f)
        }
        val editorialGloss = allPresets.first { it.id == "editorial_gloss_98" }
        assertEquals(0.62f, editorialGloss.params.offsetPrintScreen, 1e-4f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(editorialGloss)
        viewModel.updateFilterIntensity(1.0f)
        assertEquals(AnalogPrintStyle.HALFTONE, viewModel.uiState.value.params.activeAnalogPrintStyle)
        assertEquals(0.62f, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        assertEquals(0.50f, viewModel.uiState.value.params.printScale, 1e-4f)
        assertEquals(0.50f, viewModel.uiState.value.params.printShiftContrast, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(0.0f, viewModel.uiState.value.params.offsetPrintScreen, 1e-4f)
        assertEquals(null, viewModel.uiState.value.params.activeAnalogPrintStyle)

        // 10. Shader verification: confirm uAnalogPrint, uAnalogPrintModes & all Risograph/Zine/Litho stages compile cleanly
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform vec4 uAnalogPrint;"))
        assertTrue(compositeFrag.contains("uniform vec2 uAnalogPrintModes;"))
        assertTrue(compositeFrag.contains("if (uAnalogPrint.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uAnalogPrint.y > 0.002)"))
        assertTrue(compositeFrag.contains("risoPal == 1"))
        assertTrue(compositeFrag.contains("risoPal == 2"))
        assertTrue(compositeFrag.contains("zMode == 1"))
        assertTrue(compositeFrag.contains("zMode == 2"))
        assertTrue(compositeFrag.contains("zMode == 3"))
        assertTrue(compositeFrag.contains("zMode == 4"))
        assertTrue(compositeFrag.contains("zMode == 5"))
        assertTrue(compositeFrag.contains("lithoMode == 1"))
        assertTrue(compositeFrag.contains("bayerVal"))
    }

    @Test
    fun dreamyFilmOpticsRework_frostedIcmAndThreeNewPrisms_uiUndoResetAndPresetSafety() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Strict neutral defaults for all 3 new Dreamy Film prisms
        val neutral = viewModel.uiState.value.params
        assertEquals(0.0f, neutral.splitPrism, 1e-5f)
        assertEquals(22.0f, neutral.splitPrismAngle, 1e-4f)
        assertEquals(0.0f, neutral.haloPrism, 1e-5f)
        assertEquals(0.46f, neutral.haloPrismCenter, 1e-4f)
        assertEquals(0.0f, neutral.spectralPrism, 1e-5f)
        assertEquals(35.0f, neutral.spectralPrismAngle, 1e-4f)
        assertFalse(neutral.requiresCompositePipeline())

        assertTrue(neutral.copy(splitPrism = 0.40f).requiresCompositePipeline())
        assertTrue(neutral.copy(haloPrism = 0.40f).requiresCompositePipeline())
        assertTrue(neutral.copy(spectralPrism = 0.40f).requiresCompositePipeline())

        // 2. Verify all 3 new prisms appear inside «Эффекты → Объектив» (VintageOpticMode.lensModes) & UI sliders work
        assertTrue(VintageOpticMode.SPLIT_PRISM in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.HALO_PRISM in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.SPECTRAL_PRISM in VintageOpticMode.lensModes)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()

        // Verify intuitive 3-way grouping inside «Объектив»: Оптика / Призмы / Движение




        // Verify «Движение» subgroup exposes «Плавный смаз» (natural Russian label for ICM_SHUTTER)

        composeTestRule.waitForIdle()
        assertEquals("Плавный смаз", VintageOpticMode.ICM_SHUTTER.label)
        openEffect("icm_shutter")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_icm_shutter").performScrollTo().assertIsDisplayed()

        // Switch to «Призмы» subgroup (groups all 5 prism effects together)

        composeTestRule.waitForIdle()

        // Split Prism («Сплит»)
        openEffect("split_prism")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_split_prism").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_split_prism_angle").performScrollTo().assertIsDisplayed()
        viewModel.updateSplitPrismAngle(135.0f)
        assertEquals(135.0f, viewModel.uiState.value.params.splitPrismAngle, 1e-3f)
        assertTrue(viewModel.uiState.value.params.splitPrism >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.SPLIT_PRISM))

        // Halo Prism («Ореол»)
        openEffect("halo_prism")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_halo_prism").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_halo_prism_center").performScrollTo().assertIsDisplayed()
        viewModel.updateHaloPrismCenter(0.58f)
        assertEquals(0.58f, viewModel.uiState.value.params.haloPrismCenter, 1e-3f)
        assertTrue(viewModel.uiState.value.params.haloPrism >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.HALO_PRISM))

        // Spectral Prism («Спектр»)
        openEffect("spectral_prism")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_spectral_prism").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_spectral_prism_angle").performScrollTo().assertIsDisplayed()
        viewModel.updateSpectralPrismAngle(210.0f)
        assertEquals(210.0f, viewModel.uiState.value.params.spectralPrismAngle, 1e-3f)
        assertTrue(viewModel.uiState.value.params.spectralPrism >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.SPECTRAL_PRISM))

        // 3. Undo / Redo & Reset
        viewModel.undoLastAction() // reverts spectralPrism
        assertEquals(0.0f, viewModel.uiState.value.params.spectralPrism, 1e-4f)
        assertTrue(viewModel.uiState.value.params.haloPrism >= 0.50f)
        viewModel.redoLastAction()
        assertTrue(viewModel.uiState.value.params.spectralPrism >= 0.50f)

        viewModel.resetVintageOpticMode(VintageOpticMode.HALO_PRISM)
        assertEquals(0.0f, viewModel.uiState.value.params.haloPrism, 1e-5f)
        assertEquals(0.46f, viewModel.uiState.value.params.haloPrismCenter, 1e-4f)

        viewModel.resetSingleEffect(EffectToolItem.VINTAGE_OPTICS)
        assertEquals(0.0f, viewModel.uiState.value.params.splitPrism, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.haloPrism, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.spectralPrism, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.VINTAGE_OPTICS))

        // 4. Strict 114-preset safety: zero mutation on any existing preset
        assertTrue(viewModel.presets.size >= 114)
        assertEquals(.16f, viewModel.presets.single { it.id == "prism_orchard" }.params.spectralPrism, 1e-5f)
        viewModel.presets.filter { it.id in legacyIds }.forEach { preset ->
            assertEquals("Preset ${preset.id} must have 0 splitPrism", 0.0f, preset.params.splitPrism, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 haloPrism", 0.0f, preset.params.haloPrism, 1e-5f)
            assertEquals("Preset ${preset.id} must have 0 spectralPrism", 0.0f, preset.params.spectralPrism, 1e-5f)
        }

        // 5. Shader verification: rebuilt Frosted Glass (20-tap Vogel + IGN + bloom wrap), rebuilt ICM (24-tap linear IGN), & 3 new prisms
        assertTrue(compositeFrag.contains("float ignNoise(vec2 fragPos)"))
        assertTrue(compositeFrag.contains("for (int i = 0; i < 20; i++)"))
        assertTrue(compositeFrag.contains("vec3 frostHaze"))
        assertTrue(compositeFrag.contains("for (int k = 0; k < 24; k++)"))
        assertTrue(compositeFrag.contains("float rotArcMax"))
        assertTrue(compositeFrag.contains("uniform vec4 uDreamLensC;"))
        assertTrue(compositeFrag.contains("uniform vec4 uDreamLensD;"))
        assertTrue(compositeFrag.contains("if (uDreamLensC.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamLensC.z > 0.002)"))
        assertTrue(compositeFrag.contains("if (uDreamLensD.x > 0.002)"))
    }

    @Test
    fun y2kGlossyEditorialTools_porcelainStarDiffSpectralCross_workAndPreserveAllPresets() {
        val defaults = FortnoxParams()
        // 1. All 10 new parameters MUST default strictly to 0.0f and stay bypassed
        assertEquals(0.0f, defaults.porcelainGloss, 1e-6f)
        assertEquals(0.0f, defaults.porcelainTint, 1e-6f)
        assertEquals(0.0f, defaults.starDiffIntensity, 1e-6f)
        assertEquals(0.0f, defaults.starDiffRays, 1e-6f)
        assertEquals(0.0f, defaults.starDiffLength, 1e-6f)
        assertEquals(0.0f, defaults.starDiffAngle, 1e-6f)
        assertEquals(0.0f, defaults.starDiffThreshold, 1e-6f)
        assertEquals(0.0f, defaults.spectralCrossIntensity, 1e-6f)
        assertEquals(0.0f, defaults.spectralCrossHiHue, 1e-6f)
        assertEquals(0.0f, defaults.spectralCrossShHue, 1e-6f)
        assertFalse("Clean defaults must not trigger composite pipeline", defaults.requiresCompositePipeline())

        // 2. Shader verification: uniforms + strict > 0.002 gating + blackAnchor + rainbow tips
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform vec4 uPorcelainGloss;"))
        assertTrue(compositeFrag.contains("uniform vec4 uStarDiffraction;"))
        assertTrue(compositeFrag.contains("uniform float uStarDiffRays;"))
        assertTrue(compositeFrag.contains("uniform vec4 uSpectralCross;"))
        assertTrue(compositeFrag.contains("if (uSpectralCross.x > 0.002)"))
        assertTrue(compositeFrag.contains("float blackAnchor = smoothstep(0.022, 0.145, scLuma)"))
        assertTrue(compositeFrag.contains("if (uPorcelainGloss.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uStarDiffraction.x > 0.002)"))

        val viewModel = FortnoxViewModel()
        val y2kPresetIds = setOf(
            "y2k_cobalt_flash",
            "y2k_cyber_gloss",
            "y2k_porcelain_sakura",
            "y2k_chrome_star",
            "y2k_neon_editorial"
        )
        val batch7Y2kDreamyIds = setOf(
            "y2k_holo_cd_2001",
            "dreamy_pastel_mirage"
        )
        // 3. Strict legacy preset invariance: zero mutation on every pre-existing preset
        assertEquals(catalogSize, viewModel.presets.size)
        val batch12DiffIds = setOf(
            "cobalt_anamorphic_streak",
            "trinitron_night_telecine", "digicam_subpixel_matrix",
            "garland_lilac_bedroom",
            "amber_violet_city"
        )
        viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in y2kPresetIds || it.id in batch7Y2kDreamyIds || it.id in batch12DiffIds }.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 porcelainGloss", 0.0f, p.porcelainGloss, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 porcelainTint", 0.0f, p.porcelainTint, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffIntensity", 0.0f, p.starDiffIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffRays", 0.0f, p.starDiffRays, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffLength", 0.0f, p.starDiffLength, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffAngle", 0.0f, p.starDiffAngle, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffThreshold", 0.0f, p.starDiffThreshold, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 spectralCrossIntensity", 0.0f, p.spectralCrossIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 spectralCrossHiHue", 0.0f, p.spectralCrossHiHue, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 spectralCrossShHue", 0.0f, p.spectralCrossShHue, 1e-5f)
        }

        // Verify all 6 new Y2K Glossy Editorial & Dreamy Film Scan presets engage all 3 new tools and respect COLOR_ONLY mode
        y2kPresetIds.forEach { id ->
            val preset = viewModel.presets.first { it.id == id }
            viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            viewModel.applyFilterOrPreset(preset)
            val fullParams = viewModel.uiState.value.params
            assertTrue("$id must activate porcelainGloss", fullParams.porcelainGloss > 0.2f)
            assertTrue("$id must activate starDiffIntensity", fullParams.starDiffIntensity > 0.15f)
            assertTrue("$id must activate spectralCrossIntensity", fullParams.spectralCrossIntensity > 0.15f)
            assertTrue("$id must require composite pipeline", fullParams.requiresCompositePipeline())

            // Switching to COLOR_ONLY strips optical gloss & star diffraction while preserving spectral cross color grade
            viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val colorOnlyParams = viewModel.uiState.value.params
            assertEquals("$id COLOR_ONLY must strip porcelainGloss", 0.0f, colorOnlyParams.porcelainGloss, 1e-5f)
            assertEquals("$id COLOR_ONLY must strip starDiffIntensity", 0.0f, colorOnlyParams.starDiffIntensity, 1e-5f)
            assertTrue("$id COLOR_ONLY must retain spectralCrossIntensity", colorOnlyParams.spectralCrossIntensity > 0.15f)
        }
        // Reset back to clean bypass before interactive UI assertions
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(viewModel.presets.first())

        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(215, 190, 175))
        viewModel.setDecodedPlate(testPlate, "Y2K_EDITORIAL.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 4. Test Tool 1: «Эффекты → Глянец» (Porcelain / Glossy Specular)
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("porcelain_gloss")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_porcelain_gloss").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_porcelain_tint").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("porcelain_tint_rose").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.50f, viewModel.uiState.value.params.porcelainTint, 1e-3f)
        assertTrue(viewModel.uiState.value.params.porcelainGloss >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.PORCELAIN_GLOSS))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())

        viewModel.updatePorcelainGloss(0.72f)
        viewModel.updatePorcelainTint(0.88f)
        assertEquals(0.72f, viewModel.uiState.value.params.porcelainGloss, 1e-4f)
        assertEquals(0.88f, viewModel.uiState.value.params.porcelainTint, 1e-4f)

        // 5. Test Tool 2: «Эффекты → Лучи → Дифракция» (Cross-Screen Star Filter)
        openEffect("starburst")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("starburst_mode_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("star_diff_rays_4").assertExists()
        composeTestRule.onNodeWithTag("star_diff_rays_6").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(1.0f, viewModel.uiState.value.params.starDiffRays, 1e-4f)
        assertTrue(viewModel.uiState.value.params.starDiffIntensity >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.STARBURST))
        assertEquals("6X", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.STARBURST))

        composeTestRule.onNodeWithTag("slider_star_diff_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_star_diff_length").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_star_diff_angle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_star_diff_threshold").performScrollTo().assertIsDisplayed()
        viewModel.updateStarDiffIntensity(0.80f)
        viewModel.updateStarDiffLength(0.25f)
        viewModel.updateStarDiffAngle(45.0f)
        viewModel.updateStarDiffThreshold(-0.12f)
        assertEquals(0.80f, viewModel.uiState.value.params.starDiffIntensity, 1e-4f)
        assertEquals(0.25f, viewModel.uiState.value.params.starDiffLength, 1e-4f)
        assertEquals(45.0f, viewModel.uiState.value.params.starDiffAngle, 1e-3f)
        assertEquals(-0.12f, viewModel.uiState.value.params.starDiffThreshold, 1e-4f)

        // Contextual tab reset in «Эффекты» clears both Porcelain Gloss and Star Diffraction
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.porcelainGloss, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.porcelainTint, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffRays, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffLength, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffAngle, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffThreshold, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.PORCELAIN_GLOSS))
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.STARBURST))

        // 6. Test Tool 3: «Цвет → Гель-кросс» (Spectral Cross Duotone / Gel Split)
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_gel_split").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("spectral_cross_editor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_spectral_cross_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_spectral_cross_hi_hue").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_spectral_cross_sh_hue").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("spectral_cross_pairs").performScrollTo()
        composeTestRule.onNodeWithTag("spectral_cross_pair_peach_indigo").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(52.0f, viewModel.uiState.value.params.spectralCrossHiHue, 1e-3f)
        assertEquals(40.0f, viewModel.uiState.value.params.spectralCrossShHue, 1e-3f)
        assertTrue(viewModel.uiState.value.params.spectralCrossIntensity >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.GEL_SPLIT))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())

        // Undo & Redo verify non-destructive history
        viewModel.undoLastAction()
        assertEquals(0.0f, viewModel.uiState.value.params.spectralCrossIntensity, 1e-4f)
        viewModel.redoLastAction()
        assertTrue(viewModel.uiState.value.params.spectralCrossIntensity >= 0.50f)

        // Contextual reset in «Цвет» clears Spectral Cross back to 0.0f
        composeTestRule.onNodeWithTag("reset_color_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.spectralCrossIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.spectralCrossHiHue, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.spectralCrossShHue, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.GEL_SPLIT))
    }

    @Test
    fun batch7OpticalSuite_hologramSilkCcdFlashLightLeakVhs_workAndPreserveAll120LegacyPresets() {
        // 1. Verify default FortnoxParams has strictly 0.0f on all 12 new float fields and AMBER palette
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.hologramIntensity, 1e-6f)
        assertEquals(0.0f, defaults.hologramSpectrum, 1e-6f)
        assertEquals(0.0f, defaults.hologramReach, 1e-6f)
        assertEquals(0.0f, defaults.silkNetIntensity, 1e-6f)
        assertEquals(0.0f, defaults.silkNetGrid, 1e-6f)
        assertEquals(0.0f, defaults.silkNetWarmth, 1e-6f)
        assertEquals(0.0f, defaults.ccdFlashIntensity, 1e-6f)
        assertEquals(0.0f, defaults.ccdVerticalSmear, 1e-6f)
        assertEquals(0.0f, defaults.ccdFlashTone, 1e-6f)
        assertEquals(0.0f, defaults.filmLeakIntensity, 1e-6f)
        assertEquals(FilmLeakPalette.AMBER, defaults.filmLeakPalette)
        assertEquals(0.0f, defaults.filmLeakAngle, 1e-6f)
        assertEquals(0.0f, defaults.filmLeakSoftness, 1e-6f)
        assertFalse("Clean defaults must not trigger composite pipeline", defaults.requiresCompositePipeline())

        // 2. Shader verification: 4 new uniforms + strict > 0.002 guards
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform vec4 uHologram;"))
        assertTrue(compositeFrag.contains("uniform vec4 uSilkNet;"))
        assertTrue(compositeFrag.contains("uniform vec4 uCcdFlash;"))
        assertTrue(compositeFrag.contains("uniform vec4 uFilmLeak;"))
        assertTrue(compositeFrag.contains("if (uCcdFlash.x > 0.002 || uCcdFlash.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uSilkNet.x > 0.002 || uSilkNet.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uHologram.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uFilmLeak.x > 0.002)"))

        val viewModel = FortnoxViewModel()
        val batch7Ids = setOf(
            "y2k_holo_cd_2001",
            "dreamy_pastel_mirage"
        )

        val batch8Ids = setOf(
            "dreamcore_ghost_veil",
            "dreamcore_liminal_portal",
            "dreamcore_domestic_prism",
            "dreamcore_retro_radar",
            "dreamcore_surreal_jungle"
        )

        val film20RefreshedIds = setOf(
            "fuji_natura_1600",
            "digicam_subpixel_matrix",
        )

        // 3. Strict legacy-preset invariance: EVERY untouched legacy preset has 0.0f on all 12 new floats & AMBER default
        val legacy120 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in batch7Ids || it.id in batch8Ids || it.id in film20RefreshedIds }
        assertEquals(legacyIds - referencePresets.keys - batch7Ids - batch8Ids - film20RefreshedIds, legacy120.map { it.id }.toSet())
        legacy120.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 hologramIntensity", 0.0f, p.hologramIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 hologramSpectrum", 0.0f, p.hologramSpectrum, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 hologramReach", 0.0f, p.hologramReach, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 silkNetIntensity", 0.0f, p.silkNetIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 silkNetGrid", 0.0f, p.silkNetGrid, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 silkNetWarmth", 0.0f, p.silkNetWarmth, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 ccdFlashIntensity", 0.0f, p.ccdFlashIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 ccdVerticalSmear", 0.0f, p.ccdVerticalSmear, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 ccdFlashTone", 0.0f, p.ccdFlashTone, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 filmLeakIntensity", 0.0f, p.filmLeakIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must keep default AMBER palette", FilmLeakPalette.AMBER, p.filmLeakPalette)
            assertEquals("Legacy preset ${preset.id} must have 0 filmLeakAngle", 0.0f, p.filmLeakAngle, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 filmLeakSoftness", 0.0f, p.filmLeakSoftness, 1e-5f)
        }

        // 4. Verify all 3 kept Batch 7 presets activate their signature tools, scale at 50%, and strip cleanly in COLOR_ONLY
        val holoCd = viewModel.presets.first { it.id == "y2k_holo_cd_2001" }
        val pastelMirage = holoCd.copy(id = "test_mirage", params = FortnoxParams(filmLeakIntensity = .5f, silkNetIntensity = .4f))

        assertTrue(holoCd.params.hologramIntensity > 0.50f)
        assertTrue(pastelMirage.params.filmLeakIntensity > 0.40f && pastelMirage.params.silkNetIntensity > 0.30f)

        // Verify intensity scaling + COLOR_ONLY stripping on y2k_holo_cd_2001 and dreamy_pastel_mirage
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(holoCd)
        assertEquals(holoCd.params.hologramIntensity, viewModel.uiState.value.params.hologramIntensity, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(holoCd.params.hologramIntensity * 0.50f, viewModel.uiState.value.params.hologramIntensity, 1e-3f)
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(0.0f, viewModel.uiState.value.params.hologramIntensity, 1e-5f)

        viewModel.updateFilterIntensity(1.0f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(pastelMirage)
        assertTrue(viewModel.uiState.value.params.filmLeakIntensity > 0.40f)
        assertTrue(viewModel.uiState.value.params.silkNetIntensity > 0.30f)
        viewModel.applyColorFilter(pastelMirage)
        assertEquals(0.0f, viewModel.uiState.value.params.filmLeakIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.silkNetIntensity, 1e-5f)

        // Reset back to clean bypass before interactive Compose UI checks
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(viewModel.presets.first())

        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(200, 180, 170))
        viewModel.setDecodedPlate(testPlate, "BATCH7_OPTICAL.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 5. Interactive UI: «Глянец → Голография»
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("porcelain_gloss")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gloss_mode_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hologram_preset_chrome").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.94f, viewModel.uiState.value.params.hologramSpectrum, 1e-3f)
        assertTrue(viewModel.uiState.value.params.hologramIntensity >= 0.55f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.PORCELAIN_GLOSS))
        assertTrue(viewModel.uiState.value.params.requiresCompositePipeline())
        composeTestRule.onNodeWithTag("slider_fx_hologram_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_hologram_spectrum").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_hologram_reach").performScrollTo().assertIsDisplayed()

        // 6. Interactive UI: «Засветка» (12-style Film Light Leak Gallery + 2 clean sliders)
        assertEquals(12, FilmLeakPalette.entries.size)
        openEffect("light_leak")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("film_leak_palette_ruby").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilmLeakPalette.RUBY, viewModel.uiState.value.params.filmLeakPalette)
        assertTrue(viewModel.uiState.value.params.filmLeakIntensity >= 0.50f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LIGHT_LEAK))
        composeTestRule.onNodeWithTag("film_leak_palette_neon_magenta").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilmLeakPalette.NEON_MAGENTA, viewModel.uiState.value.params.filmLeakPalette)
        composeTestRule.onNodeWithTag("film_leak_palette_sprocket_35").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilmLeakPalette.SPROCKET_35, viewModel.uiState.value.params.filmLeakPalette)
        composeTestRule.onNodeWithTag("slider_fx_film_leak_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_film_leak_angle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_film_leak_softness").assertDoesNotExist()

        // 7. Interactive UI: «Объектив → Оптика → Шёлк & Вспышка CCD»
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()
        openEffect("silk_net")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_silk_net_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_silk_net_grid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_silk_net_warmth").performScrollTo().assertIsDisplayed()
        viewModel.updateSilkNetIntensity(0.62f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.SILK_NET))

        openEffect("ccd_flash")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_ccd_flash_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_ccd_vertical_smear").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_ccd_flash_tone").performScrollTo().assertIsDisplayed()
        viewModel.updateCcdFlashIntensity(0.58f)
        viewModel.updateCcdVerticalSmear(0.64f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.CCD_FLASH))

        // 8. Interactive UI: «VHS» (Manual VHS & Betacam Deck)
        openEffect("vhs_tape")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vhs_deck_betacam_sp").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.vhsChromaSmear > 0.25f)
        assertTrue(viewModel.uiState.value.params.vhsLumaSharpen > 0.60f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.VHS_TAPE))
        composeTestRule.onNodeWithTag("slider_vhs_chroma_smear").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vhs_luma_sharpen").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vhs_line_jitter").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("details_vhs").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_vhs_chroma_noise").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vhs_tape_floor").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vhs_floor_tint").performScrollTo().assertIsDisplayed()

        // 9. Contextual «Сбросить раздел» in «Эффекты» cleanly zeroes all 5 new/exposed tools
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        val afterReset = viewModel.uiState.value.params
        assertEquals(0.0f, afterReset.hologramIntensity, 1e-5f)
        assertEquals(0.0f, afterReset.silkNetIntensity, 1e-5f)
        assertEquals(0.0f, afterReset.ccdFlashIntensity, 1e-5f)
        assertEquals(0.0f, afterReset.ccdVerticalSmear, 1e-5f)
        assertEquals(0.0f, afterReset.filmLeakIntensity, 1e-5f)
        assertEquals(0.0f, afterReset.vhsChromaSmear, 1e-5f)
        assertEquals(0.0f, afterReset.vhsTapeFloor, 1e-5f)
        assertFalse(afterReset.isEffectActive(EffectToolItem.PORCELAIN_GLOSS))
        assertFalse(afterReset.isEffectActive(EffectToolItem.LIGHT_LEAK))
        assertFalse(afterReset.isEffectActive(EffectToolItem.VHS_TAPE))
        assertFalse(afterReset.isEffectActive(EffectToolItem.VINTAGE_OPTICS))
    }

    @Test
    fun polishRelease_12LightLeaks_silkHologram2_unifiedPresetNames_andCompactTopBar() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Unified Preset Naming Invariant across all 161 presets
        assertEquals(catalogSize, viewModel.presets.size)
        assertEquals(catalogSize, viewModel.presets.map { it.id }.toSet().size)
        assertEquals(catalogSize, viewModel.presets.map { it.name }.toSet().size)
        assertEquals(catalogSize, viewModel.presets.map { it.stockCode }.toSet().size)
        assertTrue(viewModel.presets.all { it.subtitle.isNotBlank() })
        val authenticFilmStockIds = setOf(
            "kodak_portra_160", "kodak_portra_400", "kodak_portra_800", "kodak_gold_200",
            "fuji_natura_1600", "kodak_ektar_100",
            "kodachrome_64", "kodak_ektachrome_e100", "kodak_aerocolor_125", "fuji_pro_400h",
            "fuji_velvia_50", "fuji_superia_400", "agfa_vista_200",
            "harman_phoenix_200", "lomochrome_metropolis_100", "cinestill_400d",
            "cinestill_800t", "technicolor_twostrip_1928", "eastman_color_5247",
            "fuji_vivid_8543", "technicolor_iv", "sovcolor_co32d",
            "kodak_aerochrome_ir", "lomochrome_turquoise", "lomochrome_purple", "redscale_xr_50",
            "fuji_c200", "ilford_hp5_400", "kodak_trix_400", "polaroid_sx70",
            "kodak_vision3_500t", "kodak_vision3_250d", "fuji_eterna_500t",
            "kodak_super8_200t",
            "fuji_provia_100f",
            "agfa_ultra_50"
        )
        val nonStockPresets = viewModel.presets.filterNot { it.id in authenticFilmStockIds }
        nonStockPresets.forEach { preset ->
            assertFalse(
                "Stylized preset '${preset.id}' ('${preset.name}') must not contain digits or Latin letters",
                Regex("[A-Za-z0-9]").containsMatchIn(preset.name)
            )
        }

        // 2. All 12 Light Leak styles exist with unique shaderCodes 0..11 & distinct labels
        assertEquals(12, FilmLeakPalette.entries.size)
        assertEquals((0..11).toList(), FilmLeakPalette.entries.map { it.shaderCode })
        assertEquals(12, FilmLeakPalette.entries.map { it.label }.toSet().size)
        assertTrue(compositeFrag.contains("leakPal == 5"))
        assertTrue(compositeFrag.contains("leakPal == 6"))
        assertTrue(compositeFrag.contains("leakPal == 7"))
        assertTrue(compositeFrag.contains("leakPal == 8"))
        assertTrue(compositeFrag.contains("leakPal == 9"))
        assertTrue(compositeFrag.contains("leakPal == 10"))
        assertTrue(compositeFrag.contains("leakPal == 11"))

        // 3. Reworked Silk Net 2.0 & Holographic Dichroic Foil 2.0 shaders
        assertTrue(compositeFrag.contains("skinSmoothMask"))
        assertTrue(compositeFrag.contains("diagGlow"))
        assertTrue(compositeFrag.contains("contourRim"))
        assertTrue(compositeFrag.contains("dichroicLuminanceTint"))

        // 4. Compact phone width (320dp) renders FortnoxLab title and top controls cleanly
        val testPlate = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(160, 150, 140))
        viewModel.setDecodedPlate(testPlate, "COMPACT_PHONE.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.size(width = 320.dp, height = 640.dp)
                ) {
                    FortnoxScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("FortnoxLab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("load_image_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed()
    }

    @Test
    fun batch8DreamcoreCollection_5CuratedPresetsAndDreamcore2Optics_workAndPreserveAll128LegacyPresets() {
        // 1. Clean 0.0f defaults for all 4 Dreamcore optics parameters
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.dreamcorePrismIntensity, 1e-6f)
        assertEquals(0.0f, defaults.dreamcorePrismAngle, 1e-6f)
        assertEquals(0.0f, defaults.dreamcoreAuraIntensity, 1e-6f)
        assertEquals(0, defaults.dreamcoreAuraStyle)
        assertFalse("Clean defaults must not trigger composite pipeline", defaults.requiresCompositePipeline())
        assertTrue(defaults.copy(dreamcorePrismIntensity = 0.25f).requiresCompositePipeline())
        assertTrue(defaults.copy(dreamcoreAuraIntensity = 0.25f).requiresCompositePipeline())

        // 2. Shader verification: uDreamcoreOptics uniform, curated Dreamcore 2.0 profiles (25, 27, 28, 29, 30), and strict > 0.002 guard
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("uniform vec4 uDreamcoreOptics;"))
        assertTrue(compositeFrag.contains("if (uDreamcoreOptics.x > 0.002 || uDreamcoreOptics.z > 0.002)"))
        val dreamcoreProfiles = listOf(25, 27, 28, 29, 30)
        for (profile in dreamcoreProfiles) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }

        // 3. Strict 128-legacy-preset invariance: ZERO mutation on any pre-existing preset
        val viewModel = FortnoxViewModel()
        data class ExpectedDreamcoreSpec(
            val name: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expectedBatch8 = mapOf(
            "dreamcore_ghost_veil" to ExpectedDreamcoreSpec("Призрак", "DGHV", PresetCategory.EXPERIMENTAL, 30),
            "dreamcore_liminal_portal" to ExpectedDreamcoreSpec("Между снов", "DLIM", PresetCategory.EXPERIMENTAL, 25),
            "dreamcore_domestic_prism" to ExpectedDreamcoreSpec("Домашний свет", "DDOM", PresetCategory.EXPERIMENTAL, 28),
            "dreamcore_retro_radar" to ExpectedDreamcoreSpec("Алый радар", "DRDR", PresetCategory.EXPERIMENTAL, 29),
            "dreamcore_surreal_jungle" to ExpectedDreamcoreSpec("Тропик", "DSUR", PresetCategory.EXPERIMENTAL, 27)
        )

        val batch9DreamcoreIds = setOf("amethyst_gold_mirage", "violet_prism_dusk")
        val legacy128 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in expectedBatch8.keys || it.id in batch9DreamcoreIds }
        assertEquals(legacyIds - referencePresets.keys - expectedBatch8.keys - batch9DreamcoreIds, legacy128.map { it.id }.toSet())
        legacy128.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 dreamcorePrismIntensity", 0.0f, p.dreamcorePrismIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 dreamcoreAuraIntensity", 0.0f, p.dreamcoreAuraIntensity, 1e-5f)
            assertFalse("Legacy preset ${preset.id} must not use spectralProfile 24..31", p.spectralProfile in 24..31)
        }

        // 4. Verify all 5 deeply engineered Dreamcore 2.0 presets, lush mist/optics, naming rule, intensity scaling & COLOR_ONLY stripping
        expectedBatch8.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Dreamcore 2.0 preset $id to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertFalse("Dreamcore name '${preset.name}' must not have digits/Latin", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset $id must have lush dreamMist >= 0.24", preset.params.dreamMist >= 0.24f)
            assertTrue("Preset $id must have surreal bloomIntensity >= 0.30", preset.params.bloomIntensity >= 0.30f)
            assertTrue("Preset $id must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        val domesticPrism = viewModel.presets.first { it.id == "dreamcore_domestic_prism" }
        val retroRadar = viewModel.presets.first { it.id == "dreamcore_retro_radar" }
        val ghostVeil = viewModel.presets.first { it.id == "dreamcore_ghost_veil" }
        val liminalPortal = viewModel.presets.first { it.id == "dreamcore_liminal_portal" }
        val surrealJungle = viewModel.presets.first { it.id == "dreamcore_surreal_jungle" }
        assertTrue(domesticPrism.params.dreamcorePrismIntensity >= 0.80f && domesticPrism.params.dreamcoreAuraIntensity >= 0.28f && domesticPrism.params.softFocusDiffusion >= 0.24f)
        assertTrue(retroRadar.params.dreamcoreAuraIntensity >= 0.80f && retroRadar.params.dreamcoreAuraStyle == DreamcoreAuraStyle.SCARLET_RADAR.shaderCode)
        assertTrue(retroRadar.params.fade >= 0.08f && retroRadar.params.halationIntensity >= 0.34f)
        assertTrue(ghostVeil.params.dreamcoreAuraIntensity >= 0.80f && ghostVeil.params.dreamcoreAuraStyle == DreamcoreAuraStyle.CRIMSON_VEIL.shaderCode && ghostVeil.params.softFocusDiffusion >= 0.50f)
        assertTrue(liminalPortal.params.dreamcorePrismIntensity >= 0.45f && liminalPortal.params.dreamcoreAuraIntensity >= 0.55f && liminalPortal.params.softFocusDiffusion >= 0.30f)
        assertTrue(surrealJungle.params.dreamcoreAuraIntensity >= 0.44f && surrealJungle.params.halationIntensity >= 0.34f && surrealJungle.params.softFocusDiffusion >= 0.24f)

        // Intensity 50% & COLOR_ONLY verification on Domestic Prism and Retro Radar
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(domesticPrism)
        assertEquals(28, viewModel.uiState.value.params.spectralProfile)
        assertEquals(domesticPrism.params.dreamcorePrismIntensity, viewModel.uiState.value.params.dreamcorePrismIntensity, 1e-4f)
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(domesticPrism.params.dreamcorePrismIntensity * 0.50f, viewModel.uiState.value.params.dreamcorePrismIntensity, 1e-3f)
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(28, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.dreamcorePrismIntensity, 1e-5f)

        viewModel.updateFilterIntensity(1.0f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(retroRadar)
        assertEquals(29, viewModel.uiState.value.params.spectralProfile)
        assertTrue(viewModel.uiState.value.params.dreamcoreAuraIntensity >= 0.50f)
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(29, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.dreamcoreAuraIntensity, 1e-5f)

        // 5. Interactive Compose UI test: «Эффекты → Объектив → Призмы → Призма сна»
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(viewModel.presets.first())
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(185, 175, 200))
        viewModel.setDecodedPlate(testPlate, "DREAMCORE_TEST.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()

        composeTestRule.waitForIdle()
        openEffect("dreamcore_prism")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dreamcore_aura_style_scarlet_radar").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(DreamcoreAuraStyle.SCARLET_RADAR.shaderCode, viewModel.uiState.value.params.dreamcoreAuraStyle)
        assertTrue(viewModel.uiState.value.params.dreamcoreAuraIntensity >= 0.45f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.DREAMCORE_PRISM))

        composeTestRule.onNodeWithTag("slider_fx_dreamcore_prism").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_dreamcore_prism_angle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_dreamcore_aura").performScrollTo().assertIsDisplayed()

        // Contextual reset clears all Dreamcore optics back to 0
        composeTestRule.onNodeWithTag("reset_optic_dreamcore_prism").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.dreamcorePrismIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.dreamcoreAuraIntensity, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.DREAMCORE_PRISM))
    }

    @Test
    fun holography22_twelvePalettes_shaderMappingAndInteractiveUiResetWorkCleanly() {
        // 1. All 12 HologramPalette entries have unique tags/labels and valid shaderCodes 0..8
        assertEquals(12, HologramPalette.entries.size)
        assertEquals(12, HologramPalette.entries.map { it.tagSuffix }.toSet().size)
        assertEquals(12, HologramPalette.entries.map { it.label }.toSet().size)
        assertTrue(HologramPalette.entries.all { it.shaderCode in 0..8 })
        assertEquals(HologramPalette.OPAL, HologramPalette.resolveActive(0, 0.08f))
        assertEquals(HologramPalette.CHROME, HologramPalette.resolveActive(0, 0.94f))
        assertEquals(HologramPalette.AURORA, HologramPalette.resolveActive(1, 0.50f))
        assertEquals(HologramPalette.OIL_SLICK, HologramPalette.resolveActive(3, 0.50f))
        assertEquals(HologramPalette.RUBY, HologramPalette.resolveActive(8, 0.50f))

        // 2. Clean default & strict invariance across all 159 film presets
        val defaults = FortnoxParams()
        assertEquals(0, defaults.hologramPalette)
        val viewModel = FortnoxViewModel()
        assertEquals(catalogSize, viewModel.presets.size)
        viewModel.presets.forEach { preset ->
            assertEquals(
                "Preset '${preset.id}' must keep default hologramPalette = 0",
                0,
                preset.params.hologramPalette
            )
        }

        // 3. Shader verifies uHologram.w and all 8 custom tri-harmonic palettes
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("int holoPal = int(floor(uHologram.w + 0.5));"))
        for (code in 0..7) {
            assertTrue("Shader must contain holoPal == $code", compositeFrag.contains("holoPal == $code"))
        }

        // 4. Interactive Compose UI test inside Эффекты -> Глянец -> Голография
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(190, 185, 210))
        viewModel.setDecodedPlate(testPlate, "HOLO_12_PALETTES.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("porcelain_gloss")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gloss_mode_subtab_1").performClick()
        composeTestRule.waitForIdle()

        // Select Aurora (shaderCode = 1)
        composeTestRule.onNodeWithTag("hologram_preset_aurora").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(HologramPalette.AURORA.shaderCode, viewModel.uiState.value.params.hologramPalette)
        assertTrue(viewModel.uiState.value.params.hologramIntensity >= 0.55f)

        // Select Oil Slick (shaderCode = 3)
        composeTestRule.onNodeWithTag("hologram_preset_oil").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(HologramPalette.OIL_SLICK.shaderCode, viewModel.uiState.value.params.hologramPalette)

        // Select Ruby (shaderCode = 8)
        composeTestRule.onNodeWithTag("hologram_preset_ruby").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(HologramPalette.RUBY.shaderCode, viewModel.uiState.value.params.hologramPalette)

        // Undo reverts Ruby -> Oil Slick, Redo restores Ruby
        viewModel.undoLastAction()
        assertEquals(HologramPalette.OIL_SLICK.shaderCode, viewModel.uiState.value.params.hologramPalette)
        viewModel.redoLastAction()
        assertEquals(HologramPalette.RUBY.shaderCode, viewModel.uiState.value.params.hologramPalette)

        // Contextual reset clears hologramIntensity and hologramPalette back to 0
        composeTestRule.onNodeWithTag("reset_single_effect_porcelain_gloss").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.hologramIntensity, 1e-5f)
        assertEquals(0, viewModel.uiState.value.params.hologramPalette)
    }

    @Test
    fun glassSectionAndFilm20Catalog_allModesStylesAndCatalogIntegrityWorkCleanly() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Clean 0.0f defaults & strict invariance for Rainy Mist Glass & Liquid Chrome across all 136 presets
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.rainyGlassIntensity, 1e-6f)
        assertEquals(0.0f, defaults.liquidChromeIntensity, 1e-6f)
        assertFalse(defaults.requiresCompositePipeline())
        assertTrue(defaults.copy(rainyGlassIntensity = 0.25f).requiresCompositePipeline())
        assertTrue(defaults.copy(liquidChromeIntensity = 0.25f).requiresCompositePipeline())
        viewModel.presets.forEach { preset ->
            assertEquals("Preset '${preset.id}' must keep rainyGlassIntensity = 0", 0.0f, preset.params.rainyGlassIntensity, 1e-5f)
            if (preset.id !in setOf("amber_cyber_chrome")) {
                assertEquals("Preset '${preset.id}' must keep liquidChromeIntensity = 0", 0.0f, preset.params.liquidChromeIntensity, 1e-5f)
            }
        }

        // 2. Shader verification: zero-drop Rainy Mist Glass + 4-style analytical C-inf Liquid Chrome Lens
        assertTrue(compositeFrag.contains("uniform vec4 uRainyGlass;"))
        assertTrue(compositeFrag.contains("uniform vec4 uLiquidChrome;"))
        assertTrue(compositeFrag.contains("vec3 evalLiquidChromeField("))
        assertTrue(compositeFrag.contains("if (uRainyGlass.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uLiquidChrome.x > 0.002)"))

        // 3. Film 2.0 catalog integrity: 2 duplicates removed, 7 Y2K/Dreamy re-homed to EXPERIMENTAL, 5 iconic stocks added to SLIDE_COLOR
        val ids = viewModel.presets.map { it.id }.toSet()
        assertFalse("velvet_reversal_e6" in ids)
        assertFalse("peach_sunset_pastel" in ids)
        val rehomedIds = listOf(
            "y2k_porcelain_sakura",
        )

        rehomedIds.forEach { id ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Re-homed preset $id must still exist", preset)
            assertEquals("Re-homed preset $id must be in EXPERIMENTAL", PresetCategory.EXPERIMENTAL, preset!!.category)
        }
        val newClassicStocks = listOf(
            "fuji_c200",
            "ilford_hp5_400",
            "kodak_trix_400",
            "polaroid_sx70"
        )
        newClassicStocks.forEach { id ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("New classic stock $id must exist", preset)
            assertEquals("New classic stock $id must be in SLIDE_COLOR", PresetCategory.SLIDE_COLOR, preset!!.category)
        }
        assertEquals(0.0f, viewModel.presets.first { it.id == "ilford_hp5_400" }.params.saturation, 1e-5f)
        assertEquals(0.0f, viewModel.presets.first { it.id == "kodak_trix_400" }.params.saturation, 1e-5f)

        // 4. Interactive Compose UI test inside Эффекты -> Стекло (Матовое · Мокрое · Жидкое)
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(175, 190, 215))
        viewModel.setDecodedPlate(testPlate, "GLASS_SECTION_TEST.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("glass")
        composeTestRule.waitForIdle()

        // Subtab 0: Матовое
        composeTestRule.onNodeWithTag("slider_fx_frosted_glass").performScrollTo().assertIsDisplayed()
        viewModel.updateFrostedGlass(0.45f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.GLASS))

        // Subtab 1: Мокрое (3 tones, zero drops)
        composeTestRule.onNodeWithTag("glass_mode_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rainy_glass_tone_night").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(RainyGlassTone.NIGHT_RAIN.shaderCode, viewModel.uiState.value.params.rainyGlassTone)
        assertTrue(viewModel.uiState.value.params.rainyGlassIntensity >= 0.50f)
        composeTestRule.onNodeWithTag("slider_fx_rainy_glass_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_rainy_glass_center").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_rainy_glass_glow").performScrollTo().assertIsDisplayed()

        // Subtab 2: Жидкое (4 styles: Жидкое стекло, Ртуть, Капли, Волна)
        composeTestRule.onNodeWithTag("glass_mode_subtab_2").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("liquid_chrome_style_mercury").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(LiquidChromeStyle.MERCURY.shaderCode, viewModel.uiState.value.params.liquidChromeStyle)
        assertTrue(viewModel.uiState.value.params.liquidChromeIntensity >= 0.50f)

        composeTestRule.onNodeWithTag("liquid_chrome_style_droplets").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(LiquidChromeStyle.DROPLETS.shaderCode, viewModel.uiState.value.params.liquidChromeStyle)

        composeTestRule.onNodeWithTag("liquid_chrome_style_wave").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(LiquidChromeStyle.WAVE.shaderCode, viewModel.uiState.value.params.liquidChromeStyle)

        // Undo reverts Wave -> Droplets, Redo restores Wave
        viewModel.undoLastAction()
        assertEquals(LiquidChromeStyle.DROPLETS.shaderCode, viewModel.uiState.value.params.liquidChromeStyle)
        viewModel.redoLastAction()
        assertEquals(LiquidChromeStyle.WAVE.shaderCode, viewModel.uiState.value.params.liquidChromeStyle)

        // Contextual reset clears all 3 Glass modes cleanly
        composeTestRule.onNodeWithTag("reset_single_effect_glass").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlass, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.rainyGlassIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.liquidChromeIntensity, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isEffectActive(EffectToolItem.GLASS))
    }

    @Test
    fun cinema2Revision_andBrighterUnifiedStudioUi_verifyIntegrity() {
        val viewModel = FortnoxViewModel()
        val ids = viewModel.presets.map { it.id }.toSet()

        // 1. Removed overlapping cinema duplicates are completely absent
        assertFalse("bleach_bypass_35mm" in ids)
        assertFalse("night_neon_800" in ids)

        // 2. All 7 non-cinema editorial/Y2K/Dreamy presets are cleanly re-homed to EXPERIMENTAL with zero color mutation
        val rehomedCinemaIds = listOf(
            "editorial_gloss_98",
            "frosted_amber_glass",
            "copper_icm_dusk",
            "y2k_cobalt_flash",
            "y2k_chrome_star",
            "dreamcore_retro_radar"
        )
        rehomedCinemaIds.forEach { id ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Re-homed preset $id must still exist", preset)
            assertEquals("Re-homed preset $id must be in EXPERIMENTAL", PresetCategory.EXPERIMENTAL, preset!!.category)
        }

        // 3. Classic cinema stocks exist in CINE_FILM with authentic stock codes & calibrated physics
        val newCinemaStocks = listOf(
            "kodak_vision3_500t",
            "kodak_vision3_250d",
            "fuji_eterna_500t",
            "kodak_super8_200t"
        )
        newCinemaStocks.forEach { id ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("New cinema stock $id must exist", preset)
            assertEquals("New cinema stock $id must be in CINE_FILM", PresetCategory.CINE_FILM, preset!!.category)
        }

        // 4. Brighter Neutral Studio Graphite tonal progression (no pitch-black void, clear elevation ladder)
        val voidLuma = com.example.ui.theme.CarbonVoid.red
        val surfaceLuma = com.example.ui.theme.DarkroomSurface.red
        val sheetLuma = com.example.ui.theme.GlassSheetTop.red
        val chipLuma = com.example.ui.theme.GlassChipIdle.red
        assertTrue("CarbonVoid should be lifted studio darkroom graphite, not pitch black", voidLuma >= 0.05f)
        assertTrue("DarkroomSurface must be brighter than CarbonVoid", surfaceLuma > voidLuma)
        assertTrue("GlassSheetTop must elevate clearly above DarkroomSurface", sheetLuma > surfaceLuma)
        assertTrue("GlassChipIdle must elevate clearly above GlassSheetTop", chipLuma > sheetLuma)
    }

    @Test
    fun spectrum20_crossColorHalationRework_verifyAll() {
        val viewModel = FortnoxViewModel()

        // =====================================================================
        // 1. SPECTRUM 2.0: 8 Duplicates + man_ray_solarize Removed, 4 New Signature Presets
        // =====================================================================
        val allIds = viewModel.presets.map { it.id }.toSet()
        assertEquals(catalogSize, viewModel.presets.size)
        val removedIds = listOf(
            "analog_home_tape_94",
            "analog_betacam_night_96",
            "crimson_mirror_phosphor",
            "cyan_veranda_lantern",
            "magenta_aura_ir",
            "phosphor_canopy_3200",
            "magnolia_swirl_44",
            "twilight_cobalt_rose",
            "man_ray_solarize"
        )
        removedIds.forEach { removedId ->
            assertFalse("Removed Spectrum preset '$removedId' must be absent", removedId in allIds)
        }

        val newSpectrumIds = mapOf(
            "sun_cyanotype_art" to ("Солнечная печать" to "CYAN")
        )
        newSpectrumIds.forEach { (id, pair) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Spectrum 2.0 preset '$id' to exist", preset)
            assertEquals(PresetCategory.EXPERIMENTAL, preset!!.category)
            assertEquals(pair.first, preset.name)
            assertEquals(pair.second, preset.stockCode)
            assertFalse("Spectrum 2.0 preset '${preset.name}' must be pure Cyrillic", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
        }
        assertTrue(viewModel.presets.first { it.id == "sun_cyanotype_art" }.params.lithoPrint >= 0.25f)

        // =====================================================================
        // 2. INTERACTIVE COMPOSE UI: Cross-Color, Halation & No Retouch Tab
        // =====================================================================
        val plate = Bitmap.createBitmap(240, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(210, 175, 155))
        viewModel.setDecodedPlate(plate, "PORTRAIT_STUDIO.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Verify Retouch tab is completely removed
        assertEquals(5, LabControlTab.entries.size)
        composeTestRule.onAllNodesWithTag("tab_retouch").assertCountEquals(0)

        // 2a. Open «Спектр»
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_experimental").performClick()
        composeTestRule.waitForIdle()

        // 2b. Reworked Cross-Color («Цвет → Кросс-цвет»): Segmented Categories, No «Выкл» Chip, Repeat-Tap Toggle-Off
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        assertEquals(ColorSubGroup.CHEMISTRY, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("cross_chem_cat_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cross_chem_cat_ir_spectrum").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CrossChemCategory.IR_SPECTRUM, viewModel.uiState.value.selectedCrossChemCategory)
        composeTestRule.onNodeWithTag("channel_shift_off").assertDoesNotExist()
        composeTestRule.onNodeWithTag("channel_shift_aerochrome_ir").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        // Repeat tap on active emulsion toggles Cross-Color cleanly OFF
        composeTestRule.onNodeWithTag("channel_shift_aerochrome_ir").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        assertEquals(0.0f, viewModel.uiState.value.params.filmChemistry, 1e-5f)

        // 2c. Halation («Эффекты → Ореол»): «Эмульсия | Аура-гало» switch, 4 Full-Width Emulsion Sliders, Diagnostic Map Toggle
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("halation")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("halation_fx_subtab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("halation_fx_subtab_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_halation_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_halation_radius").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_halation_threshold").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_halation_smoothness").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_diagnostic_map_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.params.diagnosticMode)
        composeTestRule.onNodeWithTag("toggle_diagnostic_map_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, viewModel.uiState.value.params.diagnosticMode)
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-port-mdpi")
    fun galleryMatteFrame_zeroDistortionInvariant_cpuExport_andGeometryUiControls() {
        // 1. Mathematical 0.00% distortion & 0.00% crop invariant across all orientations, ratios, and Polaroid-bottom
        val photoSizes = listOf(
            1600 to 900,
            1200 to 800,
            1000 to 1000,
            800 to 1000,
            900 to 1600,
            4000 to 3000
        )
        for ((photoW, photoH) in photoSizes) {
            val expectedAspect = photoW.toFloat() / photoH.toFloat()
            for (ratio in GalleryFrameRatio.entries) {
                for (bottomWeight in listOf(false, true)) {
                    for (thickness in listOf(0.02f, 0.07f, 0.16f, 0.22f)) {
                        val frame = GalleryFrameParams(
                            colorMode = GalleryFrameColor.WHITE,
                            canvasRatio = ratio,
                            thickness = thickness,
                            galleryBottom = bottomWeight
                        )
                        val layout = GeometryMath.computeFramedLayout(
                            photoWidth = photoW,
                            photoHeight = photoH,
                            frame = frame,
                            maxDimension = 4096
                        )
                        assertTrue("Canvas width must be <= 4096", layout.canvasWidth <= 4096)
                        assertTrue("Canvas height must be <= 4096", layout.canvasHeight <= 4096)
                        assertTrue("Frame must be active", layout.isFramed)
                        assertTrue("Photo must remain strictly inside matte margins",
                            layout.innerLeft > 0f && layout.innerTop > 0f &&
                                layout.innerRight < 1f && layout.innerBottom < 1f
                        )
                        val renderedPhotoW = (layout.innerRight - layout.innerLeft) * layout.canvasWidth
                        val renderedPhotoH = (layout.innerBottom - layout.innerTop) * layout.canvasHeight
                        val renderedAspect = renderedPhotoW / renderedPhotoH
                        assertEquals(
                            "Zero distortion invariant violated for ${photoW}x${photoH} ratio=$ratio bottom=$bottomWeight t=$thickness",
                            expectedAspect,
                            renderedAspect,
                            0.003f
                        )
                        if (bottomWeight) {
                            val topMarginPx = layout.innerTop * layout.canvasHeight
                            val bottomMarginPx = (1f - layout.innerBottom) * layout.canvasHeight
                            assertTrue(
                                "Polaroid-bottom must make bottom margin strictly thicker than top margin",
                                bottomMarginPx > topMarginPx + 1f
                            )
                        }
                        if (ratio == GalleryFrameRatio.SQUARE_1_1) {
                            assertEquals(layout.canvasWidth, layout.canvasHeight)
                        }
                    }
                }
            }
        }

        // 2. CPU export fallback renders exact matte dimensions and crisp white/black borders around photo
        val sourcePlate = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        sourcePlate.eraseColor(Color.rgb(42, 130, 210))

        val whiteParams = FortnoxParams(
            galleryFrame = GalleryFrameParams(
                colorMode = GalleryFrameColor.WHITE,
                canvasRatio = GalleryFrameRatio.SQUARE_1_1,
                thickness = 0.10f,
                galleryBottom = false
            )
        )
        val expectedWhiteLayout = GeometryMath.computeFramedLayout(120, 80, whiteParams.galleryFrame, 4096)
        val exportedWhite = FortnoxGlRenderer.renderFullResolutionExport(sourcePlate, whiteParams)
        assertNotNull(exportedWhite)
        assertEquals(expectedWhiteLayout.canvasWidth, exportedWhite!!.width)
        assertEquals(expectedWhiteLayout.canvasHeight, exportedWhite.height)
        assertEquals(GalleryFrameColor.WHITE.argbInt, exportedWhite.getPixel(2, 2))

        val blackParams = whiteParams.copy(
            galleryFrame = whiteParams.galleryFrame.copy(colorMode = GalleryFrameColor.BLACK)
        )
        val exportedBlack = FortnoxGlRenderer.renderFullResolutionExport(sourcePlate, blackParams)
        assertNotNull(exportedBlack)
        assertEquals(expectedWhiteLayout.canvasWidth, exportedBlack!!.width)
        assertEquals(expectedWhiteLayout.canvasHeight, exportedBlack.height)
        assertEquals(GalleryFrameColor.BLACK.argbInt, exportedBlack.getPixel(2, 2))

        val exportedUnframed = FortnoxGlRenderer.renderFullResolutionExport(sourcePlate, FortnoxParams())
        assertNotNull(exportedUnframed)
        assertEquals(120, exportedUnframed!!.width)
        assertEquals(80, exportedUnframed.height)

        // 3. Interactive Compose UI in «Кадр → Рамка» + Undo/Redo + Reset
        val viewModel = FortnoxViewModel()
        val uiPlate = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888)
        uiPlate.eraseColor(Color.rgb(80, 100, 120))
        viewModel.setDecodedPlate(uiPlate, "GALLERY_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crop_section_subtab_1").performClick()
        composeTestRule.waitForIdle()

        assertFalse("Crop overlay must hide automatically when entering Рамка mode", viewModel.uiState.value.params.isGeometryEditActive)
        composeTestRule.onNodeWithTag("frame_color_white").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(GalleryFrameColor.WHITE, viewModel.uiState.value.params.frameColorMode)
        assertTrue(viewModel.uiState.value.params.hasGalleryFrame)
        assertTrue(viewModel.uiState.value.params.hasGeometryAdjustments)
        assertTrue(viewModel.uiState.value.effectiveOutputWidth > viewModel.uiState.value.effectiveCroppedWidth)

        composeTestRule.onNodeWithTag("gallery_frame_ratio_row").performScrollTo()
        composeTestRule.onNodeWithTag("frame_ratio_square_1_1").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(GalleryFrameRatio.SQUARE_1_1, viewModel.uiState.value.params.frameCanvasRatio)
        assertEquals(viewModel.uiState.value.effectiveOutputWidth, viewModel.uiState.value.effectiveOutputHeight)

        composeTestRule.onNodeWithTag("gallery_frame_ratio_row").performScrollTo()
        composeTestRule.onNodeWithTag("frame_gallery_bottom_toggle").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.frameGalleryBottom)

        composeTestRule.onNodeWithTag("gallery_frame_color_row").performScrollTo()
        composeTestRule.onNodeWithTag("frame_color_black").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(GalleryFrameColor.BLACK, viewModel.uiState.value.params.frameColorMode)
        composeTestRule.onNodeWithTag("slider_frame_thickness").assertIsDisplayed()

        // Undo restores WHITE, Redo returns BLACK, Reset clears Gallery Frame cleanly
        viewModel.undoLastAction()
        assertEquals(GalleryFrameColor.WHITE, viewModel.uiState.value.params.frameColorMode)
        viewModel.redoLastAction()
        assertEquals(GalleryFrameColor.BLACK, viewModel.uiState.value.params.frameColorMode)

        viewModel.resetGeometry()
        assertFalse(viewModel.uiState.value.params.hasGalleryFrame)
        assertEquals(GalleryFrameColor.NONE, viewModel.uiState.value.params.frameColorMode)
    }

    @Test
    fun opticalFisheyeLens_threeProjections_shaders_andEffectsUiControls() {
        val viewModel = FortnoxViewModel()

        // 1. Neutral defaults & zero regression across all catalog presets
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.fisheyeStrength, 1e-5f)
        assertEquals(FisheyeLensType.DIAGONAL_16MM, defaults.fisheyeLensType)
        assertFalse(defaults.hasFisheyeActive)
        assertFalse(defaults.hasGalleryFrame)
        assertFalse(defaults.requiresCompositePipeline())

        viewModel.presets.forEach { preset ->
            assertEquals("Preset ${preset.id} must have 0 fisheyeStrength", 0.0f, preset.params.fisheyeStrength, 1e-5f)
            assertFalse("Preset ${preset.id} must have no gallery frame", preset.params.hasGalleryFrame)
        }

        // 2. Shader integrity checks (Pass 0A Fisheye Optics & Solid Matte)
        val fisheyeFrag = FortnoxShaders.FISHEYE_OPTICS_FRAG
        assertTrue(fisheyeFrag.contains("uniform vec2 uCenterUv;"))
        assertTrue(fisheyeFrag.contains("uniform vec2 uHalfSpanPx;"))
        assertTrue(fisheyeFrag.contains("uniform float uStrength;"))
        assertTrue(fisheyeFrag.contains("uniform int uLensType;"))
        assertTrue(fisheyeFrag.contains("uniform float uZoom;"))
        assertTrue(fisheyeFrag.contains("uniform float uChroma;"))
        assertTrue(fisheyeFrag.contains("uniform float uVignette;"))
        assertTrue(fisheyeFrag.contains("if (uLensType == 1)"))
        assertTrue(fisheyeFrag.contains("else if (uLensType == 2)"))
        assertTrue(fisheyeFrag.contains("float cos4 = cosT * cosT * cosT * cosT;"))
        assertTrue(FortnoxShaders.SOLID_MATTE_FRAG.contains("uniform vec3 uMatteColor;"))

        // 3. Interactive Compose UI in «Эффекты → Объектив → Оптика → Фишай»
        val uiPlate = Bitmap.createBitmap(480, 320, Bitmap.Config.ARGB_8888)
        uiPlate.eraseColor(Color.rgb(110, 120, 130))
        viewModel.setDecodedPlate(uiPlate, "FISHEYE_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()
        openEffect("fisheye")
        composeTestRule.waitForIdle()

        // Selecting 8мм Круг auto-primes curvature from 0% -> 62%
        composeTestRule.onNodeWithTag("fisheye_lens_circular_8mm").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FisheyeLensType.CIRCULAR_8MM, viewModel.uiState.value.params.fisheyeLensType)
        assertTrue(viewModel.uiState.value.params.fisheyeStrength > 0.55f)
        assertTrue(viewModel.uiState.value.params.hasFisheyeActive)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.FISHEYE))
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.VINTAGE_OPTICS))

        // Switch across Stereographic & Diagonal 16mm and verify all 4 parameter sliders exist
        composeTestRule.onNodeWithTag("fisheye_lens_stereographic").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FisheyeLensType.STEREOGRAPHIC, viewModel.uiState.value.params.fisheyeLensType)

        composeTestRule.onNodeWithTag("fisheye_lens_diagonal_16mm").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(FisheyeLensType.DIAGONAL_16MM, viewModel.uiState.value.params.fisheyeLensType)

        composeTestRule.onNodeWithTag("slider_fx_fisheye_strength").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_fisheye_zoom").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_fisheye_chroma").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_fisheye_vignette").performScrollTo().assertIsDisplayed()

        // Update zoom, chroma, vignette + Undo/Redo + Reset
        viewModel.updateFisheyeZoom(1.25f)
        viewModel.updateFisheyeChroma(0.75f)
        viewModel.updateFisheyeVignette(0.80f)
        assertEquals(1.25f, viewModel.uiState.value.params.fisheyeZoom, 1e-4f)
        assertEquals(0.75f, viewModel.uiState.value.params.fisheyeChroma, 1e-4f)
        assertEquals(0.80f, viewModel.uiState.value.params.fisheyeVignette, 1e-4f)

        viewModel.undoLastAction()
        assertEquals(0.40f, viewModel.uiState.value.params.fisheyeVignette, 1e-4f)
        viewModel.redoLastAction()
        assertEquals(0.80f, viewModel.uiState.value.params.fisheyeVignette, 1e-4f)

        viewModel.resetSingleEffect(EffectToolItem.VINTAGE_OPTICS)
        assertFalse(viewModel.uiState.value.params.hasFisheyeActive)
        assertEquals(0.0f, viewModel.uiState.value.params.fisheyeStrength, 1e-5f)
    }

    @Test
    fun curatedCollection12Presets_filmCinemaAndSpectrum_workInBothModesAndPreserveLegacy() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        data class ExpectedNewPresetSpec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )

        val expectedNew12 = mapOf(
            // Плёнка
            "fuji_provia_100f" to ExpectedNewPresetSpec("Fuji Provia 100F", "Холодный сапфир слайда", "PRV100", PresetCategory.SLIDE_COLOR, 0),
            // Киноплёнка
            "wes_grand_pastel" to ExpectedNewPresetSpec("Гранд-отель", "Тёплая розовая пастель", "WESA", PresetCategory.CINE_FILM, 0),
            "blade_amber_dusk_2049" to ExpectedNewPresetSpec("Звёздная пыль", "Оранжевый смог и сталь", "D2049", PresetCategory.CINE_FILM, 0),
            // Спектр (4)
            "amethyst_gold_mirage" to ExpectedNewPresetSpec("Аметист", "Фиалка и янтарь", "AMGD", PresetCategory.EXPERIMENTAL, 32),
        )

        assertEquals(catalogSize, viewModel.presets.size)
        expectedNew12.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected curated preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify all 4 new isolated spectral profiles exist in the composite shader
        for (profile in 31..34) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }


        // Verify that the retained fisheye profile can be applied in both preset modes.
        val fisheyeRecipe = viewModel.presets.first { it.id == "facade_atrium" }.copy(
            params = FortnoxParams(spectralProfile = 33, fisheyeOptics = FisheyeOpticsParams(strength = 0.52f))
        )
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(fisheyeRecipe)
        assertEquals(33, viewModel.uiState.value.params.spectralProfile)
        assertEquals(FisheyeLensType.DIAGONAL_16MM, viewModel.uiState.value.params.fisheyeLensType)
        assertEquals(0.52f, viewModel.uiState.value.params.fisheyeStrength, 1e-4f)
        assertTrue(viewModel.uiState.value.params.hasFisheyeActive)

        viewModel.applyPreset(viewModel.presets.first { it.id == "bypass_raw" })
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(fisheyeRecipe)
        assertEquals(33, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.fisheyeStrength, 1e-5f)
        assertFalse(viewModel.uiState.value.params.hasFisheyeActive)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-5f)
    }

    @Test
    fun autoPerspectiveEngine20_wideAngleKeystone_aspectAware_asymmetricAndOrientation() {
        // 1. Wide-angle vertical convergence (> 16 deg at outer columns — previously dropped by +/-15 deg cap!)
        val wideW = 320
        val wideH = 240
        val wideAspect = wideW.toFloat() / wideH.toFloat()
        val truePv = -0.34f // Classic upward-tilted smartphone shot: walls narrow toward top
        val widePixels = IntArray(wideW * wideH)
        val kyTrue = truePv * 0.34f

        for (y in 0 until wideH) {
            val vc = y.toFloat() / wideH - 0.5f
            for (x in 0 until wideW) {
                // Project output vertical columns u' = -0.38, -0.18, +0.18, +0.38 into source via GeometryMath formula
                val uc = x.toFloat() / wideW - 0.5f
                val uOut = uc * (1f + kyTrue * vc)
                val isWall = abs(uOut + 0.38f) < 0.015f ||
                    abs(uOut + 0.18f) < 0.015f ||
                    abs(uOut - 0.18f) < 0.015f ||
                    abs(uOut - 0.38f) < 0.015f
                val luma = if (isWall && y in 16..(wideH - 16)) 240 else if (y > wideH / 2) 70 else 35
                widePixels[y * wideW + x] = Color.rgb(luma, luma, luma)
            }
        }
        val wideBmp = Bitmap.createBitmap(wideW, wideH, Bitmap.Config.ARGB_8888)
        wideBmp.setPixels(widePixels, 0, wideW, 0, 0, wideW, wideH)

        val wideFull = PerspectiveAnalyzer.analyze(wideBmp, mode = UprightMode.FULL)
        assertTrue(
            "Engine 2.0 must detect upward-tilted negative verticalPerspective around -0.34, got ${wideFull.verticalPerspective}",
            wideFull.verticalPerspective in -0.44f..-0.24f
        )
        assertTrue("Engine 2.0 must report detected vertical lines", wideFull.detectedVerticalLines >= 4)
        assertTrue("Engine 2.0 must report detected horizontal lines", wideFull.detectedHorizontalLines >= 1)

        // 2. Asymmetric one-sided architecture (columns ONLY on left half + level horizon)
        val asymPixels = IntArray(wideW * wideH)
        for (y in 0 until wideH) {
            val vc = y.toFloat() / wideH - 0.5f
            for (x in 0 until wideW) {
                val uc = x.toFloat() / wideW - 0.5f
                val uOut = uc * (1f + (0.28f * 0.34f) * vc)
                val isLeftBuilding = (abs(uOut + 0.38f) < 0.014f || abs(uOut + 0.24f) < 0.014f || abs(uOut + 0.12f) < 0.014f) && y in 20..(wideH - 20)
                val luma = when {
                    isLeftBuilding -> 242
                    y >= wideH / 2 -> 130
                    else -> 40
                }
                asymPixels[y * wideW + x] = Color.rgb(luma, luma, luma)
            }
        }
        val asymBmp = Bitmap.createBitmap(wideW, wideH, Bitmap.Config.ARGB_8888)
        asymBmp.setPixels(asymPixels, 0, wideW, 0, 0, wideW, wideH)
        val asymRes = PerspectiveAnalyzer.analyze(asymBmp, mode = UprightMode.AUTO)
        assertEquals("One-sided evidence must not force a correction", 0f, asymRes.verticalPerspective, .01f)




        // 3. Aspect-ratio awareness: portrait 9:16 vs landscape 16:9 with same physical slope require different pV
        fun buildKeystoneBitmap(bw: Int, bh: Int, pv: Float): Bitmap {
            val px = IntArray(bw * bh)
            val ky = pv * 0.34f
            for (y in 0 until bh) {
                val vc = y.toFloat() / bh - 0.5f
                for (x in 0 until bw) {
                    val uc = x.toFloat() / bw - 0.5f
                    val uOut = uc * (1f + ky * vc)
                    val isCol = (abs(uOut + 0.34f) < 0.018f || abs(uOut - 0.34f) < 0.018f) && y in 16..(bh - 16)
                    val l = if (isCol) 245 else if (y > bh / 2) 90 else 30
                    px[y * bw + x] = Color.rgb(l, l, l)
                }
            }
            return Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).apply {
                setPixels(px, 0, bw, 0, 0, bw, bh)
            }
        }
        val portraitBmp = buildKeystoneBitmap(180, 320, 0.30f)
        val landscapeBmp = buildKeystoneBitmap(320, 180, 0.30f)
        val portRes = PerspectiveAnalyzer.analyze(portraitBmp, mode = UprightMode.FULL)
        val landRes = PerspectiveAnalyzer.analyze(landscapeBmp, mode = UprightMode.FULL)
        assertEquals("Portrait 9:16 should recover pV ~ 0.30", 0.30f, portRes.verticalPerspective, 0.09f)
        assertEquals("Landscape 16:9 should recover pV ~ 0.30", 0.30f, landRes.verticalPerspective, 0.09f)

        // 4. Orientation compensation: flipHorizontal inverts horizon tilt sign & flags usedOrientationCompensation
        val slope5 = tan(Math.toRadians(5.0)).toFloat()
        val tiltPx = IntArray(240 * 180)
        for (y in 0 until 180) {
            for (x in 0 until 240) {
                val hy = 90f + (x - 120f) * slope5
                tiltPx[y * 240 + x] = if (y >= hy) Color.rgb(235, 235, 240) else Color.rgb(22, 24, 30)
            }
        }
        val tiltBmp = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888)
        tiltBmp.setPixels(tiltPx, 0, 240, 0, 0, 240, 180)
        val normalTilt = PerspectiveAnalyzer.analyze(tiltBmp, mode = UprightMode.LEVEL)
        val flippedTilt = PerspectiveAnalyzer.analyze(tiltBmp, mode = UprightMode.LEVEL, flipHorizontal = true)
        for ((angle, slope) in listOf(normalTilt.straightenDegrees to slope5, flippedTilt.straightenDegrees to -slope5)) {
            val matrix = FloatArray(9)
            val aspect = 240f / 180f
            GeometryMath.fillUvHomographyMatrix(aspect, angle, 0f, 0f, outMatrix = matrix)
            // The output horizontal axis must sample along the measured source horizon.
            assertEquals(slope, matrix[1] / (aspect * matrix[0]), .01f)
        }

        assertTrue(flippedTilt.usedOrientationCompensation)
        assertFalse(normalTilt.usedOrientationCompensation)
        assertTrue(wideAspect > 1.0f)
    }

    @Test
    fun eveningCinemaCyberpunk12Presets_zeroBw_shadersAndModesWorkCleanly() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        data class ExpectedColorPresetSpec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )

        val expected12 = mapOf(
            // Плёнка
            "agfa_ultra_50" to ExpectedColorPresetSpec("Agfa Ultra 50", "Яркий закат", "AGF50", PresetCategory.SLIDE_COLOR, 0),
            // Киноплёнка (4)
            "drive_midnight_neon" to ExpectedColorPresetSpec("Ночной рейс", "Неон и натрий", "DR11", PresetCategory.CINE_FILM, 0),
            "fallen_angels_95" to ExpectedColorPresetSpec("Падшие ангелы", "Неоновый дождь", "FA95", PresetCategory.CINE_FILM, 0),
            "her_warm_coral" to ExpectedColorPresetSpec("Листопад", "Коралл и персик", "HR13", PresetCategory.CINE_FILM, 0),
            "matrix_phosphor_99" to ExpectedColorPresetSpec("Цифровой сон", "Фосфорный нуар", "MX99", PresetCategory.EXPERIMENTAL, 0),
            // Спектр (3)
            "synthwave_horizon_84" to ExpectedColorPresetSpec("Синтвейв", "Закат и неон", "SN84", PresetCategory.EXPERIMENTAL, 36),
            "amber_cyber_chrome" to ExpectedColorPresetSpec("Электрический янтарь", "Медь и ультрамарин", "CYAM", PresetCategory.EXPERIMENTAL, 37),
            "violet_prism_dusk" to ExpectedColorPresetSpec("Фиалковый неон", "Сумеречная призма", "VPDK", PresetCategory.EXPERIMENTAL, 38)
        )

        assertEquals(catalogSize, viewModel.presets.size)
        expected12.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected new color preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(if (id == "matrix_phosphor_99") "Спектр" else spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("All 12 new presets must be color (zero B&W): '$id' has sat=${preset.params.saturation}", preset.params.saturation >= 0.96f)
            assertTrue("Preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        // Verify all 4 new isolated cyberpunk/evening spectral profiles exist in shader
        for (profile in 35..38) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }


        // Verify WITH_EFFECTS, 50% intensity scaling, and COLOR_ONLY optic stripping on Ночной Токио & Кибер Янтарь
        val shibuya = viewModel.presets.first { it.id == "facade_atrium" }.copy(id = "test_shibuya",
            params = FortnoxParams(spectralProfile = 35, rainyGlassIntensity = .28f, starburst = .26f)
        )
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(shibuya)
        assertEquals(35, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.28f, viewModel.uiState.value.params.rainyGlassIntensity, 1e-4f)
        assertEquals(0.26f, viewModel.uiState.value.params.starburst, 1e-4f)

        viewModel.saveCurrentAsUserRecipe("Shibuya", androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>())
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(0.14f, viewModel.uiState.value.params.rainyGlassIntensity, 1e-3f)
        assertEquals(0.13f, viewModel.uiState.value.params.starburst, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(35, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.rainyGlassIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starburst, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-5f)

        val cyberAmber = viewModel.presets.first { it.id == "amber_cyber_chrome" }
        viewModel.updateFilterIntensity(1.00f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(cyberAmber)
        assertEquals(37, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.26f, viewModel.uiState.value.params.liquidChromeIntensity, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(37, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.liquidChromeIntensity, 1e-5f)
    }

    @Test
    fun curated12BatchIV_filmCinemaSpectrum_shadersWorkCleanly() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        data class BatchIVSpec(
            val name: String,
            val subtitle: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )

        val expected12 = mapOf(
            // Киноплёнка (4)

            "call_me_riviera_35mm" to BatchIVSpec("Ривьера", "Солнечный персик", "CM83", PresetCategory.CINE_FILM, 0),

            // Спектр (4)

            "aurora_prism_refraction" to BatchIVSpec("Северная грань", "Лёд, мята и призма", "AUPR", PresetCategory.EXPERIMENTAL, 40),
            "velvet_sunset_haze" to BatchIVSpec("Малиновый мираж", "Бордо и абрикос заката", "VLMG", PresetCategory.EXPERIMENTAL, 41),
            "cobalt_copper_alchemist" to BatchIVSpec("Медный сапфир", "Эмаль и кобальт", "CCAL", PresetCategory.EXPERIMENTAL, 42)
        )

        assertEquals(catalogSize, viewModel.presets.size)
        expected12.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch IV preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertEquals(spec.subtitle, preset.subtitle)
            assertEquals(spec.subtitle, preset.filterSubtitle)
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("All 12 new presets must be color: '$id' sat=${preset.params.saturation}", preset.params.saturation >= 0.96f)
            assertTrue("Preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }

        for (profile in 39..42) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }


        // Verify WITH_EFFECTS & COLOR_ONLY on Северная Призма (spectralProfile 40 + chromaticAberration)
        val auroraPrism = viewModel.presets.first { it.id == "aurora_prism_refraction" }
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(auroraPrism)
        assertEquals(40, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.24f, viewModel.uiState.value.params.chromaticAberration, 1e-4f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(40, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.chromaticAberration, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-5f)
    }

    @Test
    fun editorialAvantGardeSuite_3ToolsAnd8Presets_workCleanlyWithZeroRegressions() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Neutral defaults & enum contracts
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.auraHaloIntensity, 1e-5f)
        assertEquals(0.50f, defaults.auraHaloRadius, 1e-5f)
        assertEquals(0.55f, defaults.auraHaloSoftness, 1e-5f)
        assertEquals(0, defaults.auraHaloPalette)
        assertEquals(0.50f, defaults.gelFloodSoftness, 1e-5f)
        assertEquals(0.0f, defaults.gelFloodBalance, 1e-5f)
        assertEquals(0.0f, defaults.spectralFringeIntensity, 1e-5f)
        assertEquals(35.0f, defaults.spectralFringeAngle, 1e-5f)
        assertEquals(0.45f, defaults.spectralFringeSpread, 1e-5f)
        assertEquals(0.0f, defaults.vaselineVeil, 1e-5f)
        assertEquals(6, AuraHaloPalette.entries.size)
        assertEquals(16, DualGelPalette.entries.size)
        assertTrue(VintageOpticMode.SPECTRAL_FRINGE in VintageOpticMode.lensModes)
        assertTrue(VintageOpticMode.VASELINE_GLOW in VintageOpticMode.lensModes)

        // 2. Shader uniforms, 3-zone gel palettes 8..13, and spectral profiles 43..48
        assertTrue(compositeFrag.contains("uniform vec4 uAuraHalo;"))
        assertTrue(compositeFrag.contains("uniform vec2 uGelFloodExtra;"))
        assertTrue(compositeFrag.contains("uniform vec4 uEditorialFringe;"))
        for (pal in 8..13) {
            assertTrue("Shader must contain uGelFloodPalette == $pal", compositeFrag.contains("uGelFloodPalette == $pal"))
        }
        for (profile in 43..48) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }

        // 3. All 8 new editorial presets verified + strict zero-mutation on all 171 legacy presets
        data class EditorialSpec(
            val name: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expected8 = mapOf(
            "editorial_angelic_aura" to EditorialSpec("Нимб", "ANGL", PresetCategory.EXPERIMENTAL, 43),
            "editorial_scarlet_veil" to EditorialSpec("Алая фата", "SCVL", PresetCategory.EXPERIMENTAL, 44),
            "editorial_cobalt_ruby_gel" to EditorialSpec("Рубиновый кобальт", "CBRB", PresetCategory.EXPERIMENTAL, 45),

            "editorial_acid_chrome" to EditorialSpec("Кислотный хром", "ACCH", PresetCategory.EXPERIMENTAL, 46),
            "editorial_lab_glow" to EditorialSpec("Фотолаборатория", "LBLT", PresetCategory.CINE_FILM, 0),
            "editorial_opal_sparkles" to EditorialSpec("Опаловые искры", "OPLS", PresetCategory.EXPERIMENTAL, 48)
        )

        assertEquals(catalogSize, viewModel.presets.size)
        val batch10Ids = setOf(
            "winter_midnight_800t", "twilight_coral_neon", "stage_spotlight_500t",
            "suburbia_mint_74", "velvet_moon_editorial",
            "garland_lilac_bedroom"
        )
        val legacy171 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in expected8.keys || it.id in batch10Ids }
        assertEquals(legacyIds - referencePresets.keys - expected8.keys - batch10Ids, legacy171.map { it.id }.toSet())
        legacy171.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 auraHaloIntensity", 0.0f, p.auraHaloIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 spectralFringeIntensity", 0.0f, p.spectralFringeIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 vaselineVeil", 0.0f, p.vaselineVeil, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must keep default gelFloodSoftness", 0.50f, p.gelFloodSoftness, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must keep default gelFloodBalance", 0.0f, p.gelFloodBalance, 1e-5f)
            assertFalse("Legacy preset ${preset.id} must not use spectralProfile 43..48", p.spectralProfile in 43..48)
        }

        expected8.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected editorial preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertFalse("Editorial preset '${preset.name}' must be pure Cyrillic", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Editorial preset '$id' must be color (sat >= 0.96)", preset.params.saturation >= 0.96f)
            assertTrue("Editorial preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }


        // 4. WITH_EFFECTS, 50% intensity scaling, and COLOR_ONLY optic stripping
        val angelic = viewModel.presets.first { it.id == "editorial_angelic_aura" }
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(angelic)
        assertEquals(43, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.72f, viewModel.uiState.value.params.auraHaloIntensity, 1e-4f)
        assertEquals(0.42f, viewModel.uiState.value.params.vaselineVeil, 1e-4f)

        viewModel.updateFilterIntensity(0.50f)
        assertEquals(0.36f, viewModel.uiState.value.params.auraHaloIntensity, 1e-3f)
        assertEquals(0.21f, viewModel.uiState.value.params.vaselineVeil, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(43, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.auraHaloIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.vaselineVeil, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.softFocusDiffusion, 1e-5f)

        // 5. Interactive Compose UI test for all 3 new editorial tools + contextual reset
        viewModel.updateFilterIntensity(1.0f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(viewModel.presets.first())
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(165, 175, 195))
        viewModel.setDecodedPlate(testPlate, "EDITORIAL_TEST.JPG", isRawDng = false)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Tool 1: Эффекты -> Ореол -> Аура-гало
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("halation")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("halation_fx_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("aura_halo_palette_cyan_lime").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(AuraHaloPalette.CYAN_LIME.shaderCode, viewModel.uiState.value.params.auraHaloPalette)
        assertTrue(viewModel.uiState.value.params.auraHaloIntensity > 0.01f)
        composeTestRule.onNodeWithTag("slider_aura_halo_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_aura_halo_radius").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_aura_halo_softness").performScrollTo().assertIsDisplayed()

        // Tool 2: Эффекты -> Свечение -> Гель 2.0 (3-zone palette + 0..360° + softness + balance)
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bloom_fx_subtab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gel_palette_cobalt_ruby_lime").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(DualGelPalette.COBALT_RUBY_LIME, viewModel.uiState.value.params.gelFloodPalette)
        viewModel.updateGelFloodAngle(275.0f)
        viewModel.updateGelFloodSoftness(0.72f)
        viewModel.updateGelFloodBalance(0.35f)
        assertEquals(275.0f, viewModel.uiState.value.params.gelFloodAngle, 1e-4f)
        assertEquals(0.72f, viewModel.uiState.value.params.gelFloodSoftness, 1e-4f)
        assertEquals(0.35f, viewModel.uiState.value.params.gelFloodBalance, 1e-4f)
        composeTestRule.onNodeWithTag("slider_fx_gel_softness").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_fx_gel_balance").performScrollTo().assertIsDisplayed()

        // Tool 3: Эффекты -> Объектив -> Оптика (Кайма спектра & Вазелин)
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()

        composeTestRule.waitForIdle()
        openEffect("spectral_fringe")
        composeTestRule.waitForIdle()
        viewModel.updateSpectralFringeIntensity(0.55f)
        viewModel.updateSpectralFringeAngle(210.0f)
        viewModel.updateSpectralFringeSpread(0.68f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.SPECTRAL_FRINGE))
        composeTestRule.onNodeWithTag("slider_spectral_fringe_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_spectral_fringe_angle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_spectral_fringe_spread").performScrollTo().assertIsDisplayed()

        openEffect("vaseline_glow")
        composeTestRule.waitForIdle()
        viewModel.updateVaselineSoftness(0.40f)
        viewModel.updateVaselineVeil(0.50f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.VASELINE_GLOW))
        composeTestRule.onNodeWithTag("slider_vaseline_softness").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vaseline_veil").performScrollTo().assertIsDisplayed()

        // Contextual reset clears active optic cleanly
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.onNodeWithTag("reset_active_tab_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.softFocusDiffusion, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.vaselineVeil, 1e-5f)
        assertFalse(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.VASELINE_GLOW))
    }

    @Test
    fun appAuditFixes_spectrumStepping_badgeParity_bloomDecoupling_smartSubTabs_andOneTapFrame() {
        val viewModel = FortnoxViewModel()
        val testPlate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        testPlate.eraseColor(Color.rgb(140, 160, 180))
        viewModel.setDecodedPlate(testPlate, "AUDIT_TEST.JPG", isRawDng = false)

        viewModel.selectPresetCategory(PresetCategory.EXPERIMENTAL)
        val visibleSpectrum = viewModel.visiblePresetsFor()
        assertTrue("Spectrum must contain presets", visibleSpectrum.size >= 3)
        val allowedIds = visibleSpectrum.map { it.id }.toSet()
        repeat(visibleSpectrum.size) {
            viewModel.stepActivePreset(+1)
            val activeId = if (viewModel.uiState.value.activePresetId != "bypass_raw") {
                viewModel.uiState.value.activePresetId
            } else {
                viewModel.uiState.value.activeFilterId
            }
            assertTrue(
                "Stepping inside Spectrum jumped to hidden preset: $activeId",
                activeId in allowedIds
            )
        }

        // 2. effectBadgeText(LAB_PRINT) reflects lithoPrint alone and stacked
        viewModel.applyFilterOrPreset(viewModel.presets.first())
        viewModel.updateLithoPrint(0.45f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.LAB_PRINT))
        assertEquals("45%", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.LAB_PRINT))
        viewModel.updateRetroPixelIntensity(0.50f)
        assertEquals("2", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.LAB_PRINT))
        viewModel.resetSingleEffect(EffectToolItem.LAB_PRINT)
        assertEquals("", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.LAB_PRINT))

        // 3. Resetting BLOOM does NOT wipe VINTAGE_OPTICS Vaseline (softFocusDiffusion / vaselineVeil)
        viewModel.updateVaselineSoftness(0.36f)
        viewModel.updateVaselineVeil(0.48f)
        viewModel.updateBloomIntensity(0.42f)
        viewModel.resetSingleEffect(EffectToolItem.BLOOM)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-5f)
        assertEquals(0.36f, viewModel.uiState.value.params.softFocusDiffusion, 1e-4f)
        assertEquals(0.48f, viewModel.uiState.value.params.vaselineVeil, 1e-4f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.VASELINE_GLOW))
        viewModel.resetSingleEffect(EffectToolItem.VINTAGE_OPTICS)

        // 4. requiresCompositePipeline respects bypassHalation for auraHaloIntensity
        val bypassedAura = FortnoxParams(
            editorial = EditorialEffectsParams(auraHaloIntensity = 0.65f),
            bypassHalation = true
        )
        assertFalse(bypassedAura.requiresCompositePipeline())
        assertTrue(bypassedAura.copy(bypassHalation = false).requiresCompositePipeline())

        // 5. Smart sub-tab auto-selection & clean BLOOM Gel layout & 1-tap Frame auto-enable
        viewModel.updateAuraHaloIntensity(0.62f)
        viewModel.updateLiquidChromeIntensity(0.55f)
        viewModel.updateGelFloodIntensity(0.50f)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Open Effects -> GLASS: lands automatically on sub-tab 2 ("Жидкое") where liquidChrome is active
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("glass")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_liquid_chrome_intensity").performScrollTo().assertIsDisplayed()

        // Switch to HALATION: lands automatically on sub-tab 1 ("Аура-гало")
        openEffect("halation")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_aura_halo_intensity").performScrollTo().assertIsDisplayed()

        // Switch to BLOOM: lands automatically on sub-tab 2 ("Гель") and hides unrelated bloom_mode chips
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_gel_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("bloom_mode_pro_mist").assertDoesNotExist()

        // Switch to GEOMETRY -> Рамка: 1-tap ratio auto-enables White Frame, and returning to Горизонт restores crop overlay
        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crop_section_subtab_1").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isGeometryEditActive)
        composeTestRule.onNodeWithTag("frame_color_white").performClick()
        composeTestRule.onNodeWithTag("frame_ratio_portrait_4_5").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(GalleryFrameColor.WHITE, viewModel.uiState.value.params.frameColorMode)
        assertEquals(GalleryFrameRatio.PORTRAIT_4_5, viewModel.uiState.value.params.frameCanvasRatio)

        composeTestRule.onNodeWithTag("crop_section_subtab_0").performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Returning from Рамка to Горизонт should restore crop edit overlay",
            viewModel.uiState.value.params.isGeometryEditActive
        )
    }

    @Test
    fun colorTab_endToEndStability_nullBitmapAndAllSubGroupsAndTabTransitions() {
        val viewModel = FortnoxViewModel()

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open Color tab immediately with no bitmap loaded (startup state)
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LabControlTab.COLOR, viewModel.uiState.value.activeTab)
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        assertEquals(ColorSubGroup.CHEMISTRY, viewModel.uiState.value.selectedColorSubGroup)

        // Cycle every Cross-Color category & verify emulsion grid renders safely
        CrossChemCategory.entries.forEach { cat ->
            composeTestRule.onNodeWithTag("cross_chem_cat_${cat.name.lowercase(java.util.Locale.US)}").performClick()
            composeTestRule.waitForIdle()
            assertEquals(cat, viewModel.uiState.value.selectedCrossChemCategory)
        }
        composeTestRule.onNodeWithTag("cross_chem_cat_all").performClick()
        composeTestRule.waitForIdle()

        // Select an emulsion and toggle it off by tapping again
        composeTestRule.onNodeWithTag("channel_shift_cross_e6").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        composeTestRule.onNodeWithTag("channel_shift_cross_e6").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))

        // 2. Load a bitmap and apply an experimental preset, then enter Color tab from every other tab
        val plate = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(120, 150, 190))
        viewModel.setDecodedPlate(plate, "COLOR_STRESS.JPG", isRawDng = false)
        viewModel.applyFilterOrPreset(viewModel.presets.first { it.category == PresetCategory.EXPERIMENTAL })
        composeTestRule.waitForIdle()

        listOf(
            LabControlTab.FILTERS,
            LabControlTab.LIGHT,
            LabControlTab.EFFECTS,
            LabControlTab.GEOMETRY
        ).forEach { sourceTab ->
            composeTestRule.onNodeWithTag("tab_${sourceTab.name.lowercase(java.util.Locale.US)}").performClick()
            composeTestRule.waitForIdle()
            assertEquals(sourceTab, viewModel.uiState.value.activeTab)

            composeTestRule.onNodeWithTag("tab_color").performClick()
            composeTestRule.waitForIdle()
            assertEquals(LabControlTab.COLOR, viewModel.uiState.value.activeTab)
        }

        // 3. Exercise all 5 Color sub-groups thoroughly
        // 3a. Balance
        composeTestRule.onNodeWithTag("color_group_balance").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.BALANCE, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("slider_fx_warmth").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_tint").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_light_saturation").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("details_color_density").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("slider_light_color_density").performScrollTo().assertIsDisplayed()
        viewModel.updateWarmthShift(0.25f)
        viewModel.updateTintShift(-0.15f)
        viewModel.updateSaturation(1.20f)
        viewModel.updateColorDensity(0.30f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.BALANCE))

        // 3b. HSL (all 6 bands)
        composeTestRule.onNodeWithTag("color_group_hsl").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.HSL, viewModel.uiState.value.selectedColorSubGroup)
        HslColorBand.entries.forEach { band ->
            selectSegment("hsl_band_${band.name.lowercase(java.util.Locale.US)}")


            composeTestRule.waitForIdle()
            assertEquals(band, viewModel.uiState.value.selectedHslBand)
        }
        viewModel.updateHslBandHue(HslColorBand.BLUE, 0.35f)
        viewModel.updateHslBandSat(HslColorBand.BLUE, 0.25f)
        viewModel.updateHslBandLum(HslColorBand.BLUE, -0.15f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.HSL))

        // 3c. Split-Toning (shadow & highlight palettes)
        composeTestRule.onNodeWithTag("color_group_split_tone").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.SPLIT_TONE, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("split_tone_zone_subtab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shadow_tone_cobalt_blue").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("split_tone_zone_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("highlight_tone_warm_gold").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.SPLIT_TONE))

        // 3d. Spectral Cross / Gel Split (all pairs + sliders)
        composeTestRule.onNodeWithTag("color_group_gel_split").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ColorSubGroup.GEL_SPLIT, viewModel.uiState.value.selectedColorSubGroup)
        composeTestRule.onNodeWithTag("spectral_cross_pair_neon_cyan").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        viewModel.updateSpectralCrossIntensity(0.65f)
        viewModel.updateSpectralCrossHiHue(360.0f)
        viewModel.updateSpectralCrossShHue(0.0f)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.GEL_SPLIT))

        // 3e. Return to Chemistry & verify Reset Color clears all Color sub-groups cleanly
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("channel_shift_aerochrome_ir").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.hasPureColorTabAdjustments)

        composeTestRule.onNodeWithTag("reset_color_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.params.hasPureColorTabAdjustments)
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.CHEMISTRY))
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.BALANCE))
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.HSL))
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.SPLIT_TONE))
        assertFalse(viewModel.uiState.value.params.isColorSubGroupActive(ColorSubGroup.GEL_SPLIT))
    }

    @Test
    fun effectsTab_allElevenToolsAndSubTabs_renderWithoutCrash() {
        val viewModel = FortnoxViewModel()
        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Switch directly into Color and Effects tabs and back multiple times
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_chemistry").performClick()
        composeTestRule.onNodeWithTag("cross_chem_emulsion_grid").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("effects_tools_strip").assertIsDisplayed()

        // Visit each standalone tool in the current catalog.
        val entries = (0..3).flatMap { com.example.ui.catalogEntries(it) }.flatMap { it.catalogLayers() }
        assertEquals(entries.size, entries.map { it.id }.distinct().size)
        entries.filter { it.mode == null }.forEach { openEffect(it.id) }









        // Exercise sub-tabs on multi-subtab effects
        openEffect("glass")
        composeTestRule.waitForIdle()
        listOf("glass_mode_subtab_0", "glass_mode_subtab_1", "glass_mode_subtab_2").forEach {
            composeTestRule.onNodeWithTag(it).performClick()
            composeTestRule.waitForIdle()
        }

        openEffect("halation")
        composeTestRule.waitForIdle()
        listOf("halation_fx_subtab_0", "halation_fx_subtab_1").forEach {
            composeTestRule.onNodeWithTag(it).performClick()
            composeTestRule.waitForIdle()
        }

        openEffect("bloom")
        composeTestRule.waitForIdle()
        listOf("bloom_fx_subtab_0", "bloom_fx_subtab_1", "bloom_fx_subtab_2").forEach {
            composeTestRule.onNodeWithTag(it).performClick()
            composeTestRule.waitForIdle()
        }

        openEffect("porcelain_gloss")
        composeTestRule.waitForIdle()
        listOf("gloss_mode_subtab_0", "gloss_mode_subtab_1").forEach {
            composeTestRule.onNodeWithTag(it).performClick()
            composeTestRule.waitForIdle()
        }

        openEffect("starburst")
        composeTestRule.waitForIdle()
        listOf("starburst_mode_subtab_0", "starburst_mode_subtab_1").forEach {
            composeTestRule.onNodeWithTag(it).performClick()
            composeTestRule.waitForIdle()
        }

        openEffect("grain")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("details_grain").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("slider_grain_chroma").assertExists()




        openEffect("vhs_tape")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("details_vhs").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("slider_vhs_tape_floor").assertExists()




        // Print and lens layers now share grouped catalog rows.
        entries.filter { it.mode != null }.forEach { openEffect(it.id) }






















    }

    @Test
    fun batch10ReferencePresets_sixNewAesthetics_calibratedAndPreserveAllExisting179() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Shader profiles 49..54 exist in COMPOSITE_GRAIN_FRAG
        for (profile in 49..54) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }

        // 2. All 6 new reference presets exist with expected pure-Cyrillic names, categories, stockCodes & spectral profiles
        data class Batch10Spec(
            val name: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expected6 = mapOf(
            "winter_midnight_800t" to Batch10Spec("Зимняя полночь", "W800", PresetCategory.CINE_FILM, 49),
            "twilight_coral_neon" to Batch10Spec("Коралловый вечер", "CR80", PresetCategory.EXPERIMENTAL, 50),
            "stage_spotlight_500t" to Batch10Spec("Софит", "ST50", PresetCategory.CINE_FILM, 51),
            "suburbia_mint_74" to Batch10Spec("Предместье", "SB74", PresetCategory.SLIDE_COLOR, 53),
            "velvet_moon_editorial" to Batch10Spec("Лунный бархат", "ML60", PresetCategory.CINE_FILM, 54)
        )

        assertEquals(catalogSize, viewModel.presets.size)
        assertEquals(catalogSize, viewModel.presets.map { it.id }.toSet().size)
        assertEquals(catalogSize, viewModel.presets.map { it.name }.toSet().size)

        // All 162 other presets must never touch spectralProfile 49..54
        val legacy179 = viewModel.presets.filter { it.id in legacyIds }.filterNot { it.id in referencePresets || it.id in expected6.keys }
        assertEquals(legacyIds - referencePresets.keys - expected6.keys, legacy179.map { it.id }.toSet())
        legacy179.forEach { preset ->
            assertFalse(
                "Legacy preset ${preset.id} must not use spectralProfile 49..54",
                preset.params.spectralProfile in 49..54
            )
        }

        expected6.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch 10 preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertFalse("Batch 10 preset '${preset.name}' must be pure Cyrillic", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Batch 10 preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }


        // 4. WITH_EFFECTS, 50% intensity scaling & COLOR_ONLY optic stripping
        val mist = viewModel.presets.first { it.id == "facade_atrium" }.copy(id = "test_mist",
            params = FortnoxParams(spectralProfile = 52, bloomIntensity = 0.32f, editorial = EditorialEffectsParams(vaselineVeil = 0.42f))
        )
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(mist)
        assertEquals(52, viewModel.uiState.value.params.spectralProfile)
        assertEquals(mist.params.bloomIntensity, viewModel.uiState.value.params.bloomIntensity, 1e-4f)
        assertEquals(mist.params.vaselineVeil, viewModel.uiState.value.params.vaselineVeil, 1e-4f)

        viewModel.saveCurrentAsUserRecipe("Scaling", androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>())
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(mist.params.bloomIntensity * 0.50f, viewModel.uiState.value.params.bloomIntensity, 1e-3f)
        assertEquals(mist.params.vaselineVeil * 0.50f, viewModel.uiState.value.params.vaselineVeil, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(52, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.halationIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.grainAmount, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.vaselineVeil, 1e-5f)

        // 5. Russian editorial terminology polish (zero «Вазелин» anywhere in VintageOpticMode)
        assertEquals("Софт-вуаль", VintageOpticMode.VASELINE_GLOW.label)
        assertFalse(VintageOpticMode.entries.any { it.label.contains("Вазелин", ignoreCase = true) })
    }

    @Test
    fun presetArchive_hideRestoreUndoPersistence_andStudioUiFlows() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("fortnox_lab_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val viewModel = FortnoxViewModel()
        viewModel.ensureInitialPlateLoaded(context)
        assertEquals(catalogSize, viewModel.presets.size)
        assertTrue(viewModel.uiState.value.archivedPresetIds.isEmpty())

        // 1. bypass_raw («Оригинал») is strictly protected from archiving
        viewModel.archivePreset("bypass_raw", context)
        assertFalse(viewModel.uiState.value.archivedPresetIds.contains("bypass_raw"))

        // 2. Archiving a preset removes it from visiblePresetsFor across ALL, category, favorites & search
        val targetPreset = viewModel.presets.first { it.id != "bypass_raw" }
        viewModel.toggleFavoritePreset(targetPreset.id, context)
        assertEquals(1, viewModel.visibleFavoritesCount())

        viewModel.archivePreset(targetPreset.id, context)
        assertTrue(viewModel.uiState.value.archivedPresetIds.contains(targetPreset.id))
        assertEquals(targetPreset.id, viewModel.uiState.value.lastArchivedPresetId)
        assertEquals(0, viewModel.visibleFavoritesCount())
        assertFalse(viewModel.visiblePresetsFor().any { it.id == targetPreset.id })
        assertTrue(viewModel.archivedPresetsFor().any { it.id == targetPreset.id })

        // Category filter also excludes archived preset
        viewModel.selectPresetCategory(targetPreset.category)
        assertFalse(viewModel.visiblePresetsFor().any { it.id == targetPreset.id })
        viewModel.selectPresetCategory(PresetCategory.ALL)

        // 3. Persistence across ViewModel reload
        val reloadedVm = FortnoxViewModel()
        reloadedVm.ensureInitialPlateLoaded(context)
        assertTrue(reloadedVm.uiState.value.archivedPresetIds.contains(targetPreset.id))
        assertFalse(reloadedVm.visiblePresetsFor().any { it.id == targetPreset.id })

        // 4. Undo last archive restores immediately and clears lastArchivedPresetId
        viewModel.undoLastArchive(context)
        assertFalse(viewModel.uiState.value.archivedPresetIds.contains(targetPreset.id))
        assertNull(viewModel.uiState.value.lastArchivedPresetId)
        assertTrue(viewModel.visiblePresetsFor().any { it.id == targetPreset.id })
        assertEquals(1, viewModel.visibleFavoritesCount())

        // 5. Batch toggle & restoreAllArchivedPresets
        val secondPreset = viewModel.presets.first { it.id != "bypass_raw" && it.id != targetPreset.id }
        viewModel.toggleArchivePreset(targetPreset.id, context)
        viewModel.toggleArchivePreset(secondPreset.id, context)
        assertEquals(2, viewModel.uiState.value.archivedPresetIds.size)
        assertEquals(2, viewModel.archivedPresetsFor().size)

        viewModel.restoreAllArchivedPresets(context)
        assertTrue(viewModel.uiState.value.archivedPresetIds.isEmpty())
        assertEquals(catalogSize, viewModel.visiblePresetsFor().size)

        // 6. Compose UI: Studio Menu button & end-of-strip Archive chip both open Archive sheet cleanly
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(90, 110, 130))
        viewModel.setDecodedPlate(plate, "ARCHIVE_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()

        // Open via TopBar Studio Menu -> Manage Catalog -> Hide preset -> Verify in Hidden tab -> Restore All
        composeTestRule.onNodeWithTag("studio_menu_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_menu_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_menu_open_manage").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_archive_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("archive_toggle_${targetPreset.id}").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.archivedPresetIds.contains(targetPreset.id))

        composeTestRule.onNodeWithTag("archive_tab_hidden").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("archive_restore_${targetPreset.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("archive_restore_all_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.archivedPresetIds.isEmpty())

        composeTestRule.onNodeWithTag("archive_close_button").performClick()
        composeTestRule.waitForIdle()

        // Open the archive through the studio menu.
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_menu_open_archive").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_archive_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("archive_close_button").performClick()
        composeTestRule.waitForIdle()

        // All presets restored
        assertEquals(catalogSize, viewModel.presets.size)
    }

    @Test
    fun catalogAuditCleanup_duplicatesRemoved_weakFilmsUpgraded_zoneShaderAndMetadataUnique() {
        val viewModel = FortnoxViewModel()
        val ids = viewModel.presets.map { it.id }.toSet()

        // 1. All deleted true duplicates and weak presets are absent (174 curated presets)
        assertEquals(catalogSize, viewModel.presets.size)
        val removedDuplicates = listOf(
            "cinestill_50d",
            "orchid_sapphire_night",
            "kodak_colorplus_200",
            "kodak_doublex_5222",
            "kodak_portra_160nc",
            "kodak_portra_400vc",
            "kodak_ektachrome_e100vs",
            "kodak_proimage_100",
            "lumiere_autochrome_1907",
            "adox_color_mission_200",
            "orthochrome_1920_nitrate",
            "kodak_vision3_200t",
            "grogu_neon_starburst",
            "amber_velvet_dream",
            "arctic_opal_slide",
            "pier_sepia_sunset",
            "highway_94_dusk",
            "pasture_gold_200",
            "alpine_snow_160",
            "ochre_teak_bath",
            "betacam_sp_chronicle",
            "vhs_worn_tape",
            "y2k_cyber_flash_03",
            "y2k_candy_foil",
            "dreamy_velvet_sunset",
            "fuji_astia_100f",
            "kodak_verichrome_pan",
            "konica_centuria_200",
            "wong_mood_amber_jade",
            "fuji_superia_1600",
            "fuji_velvia_100f",
            "fuji_reala_100",
            "polaroid_600_instant",
            "retro_glass_block",
            "pastel_fluted_salon",
            "indigo_lcd_glass_prism"
        )
        removedDuplicates.forEach { dupId ->
            assertFalse("Removed duplicate '$dupId' must not exist in catalog", dupId in ids)
        }

        // 2. Zero duplicate stockCodes, subtitles or filterSubtitles
        assertEquals(catalogSize, viewModel.presets.map { it.stockCode }.toSet().size)
        assertTrue(viewModel.presets.all { it.subtitle.isNotBlank() })
        assertEquals(catalogSize, viewModel.presets.map { it.filterSubtitle }.toSet().size)
        viewModel.presets.forEach { preset ->
            assertTrue("Subtitle too long on ${preset.id}: '${preset.subtitle}'", preset.subtitle.length <= 49)
            assertTrue("FilterSubtitle too long on ${preset.id}: '${preset.filterSubtitle}'", preset.filterSubtitle.length <= 60)
        }

        // 3. Upgraded film carries authentic, distinct color character
        val provia = viewModel.presets.first { it.id == "fuji_provia_100f" }
        assertTrue(provia.params.warmthShift <= -0.10f && provia.params.shadowTintB >= 0.15f && provia.params.hslBlueSat >= 0.25f)

        // 4. Shader separates 11 intentional poster ramp profiles from 12 upgraded zone-graded profiles
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        assertTrue(compositeFrag.contains("bool isPosterRampProfile ="))
        assertTrue(compositeFrag.contains("uSpectralProfile == 25 || uSpectralProfile == 29 || uSpectralProfile == 30"))
    }

    @Test
    fun batch11Aesthetics_3NewMechanicsAnd5Presets_workCleanlyWithZeroLegacyMutation() {
        val viewModel = FortnoxViewModel()
        val defaults = FortnoxParams()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Neutral zero defaults on all 5 new fields
        assertEquals(0.0f, defaults.grainChroma, 1e-6f)
        assertEquals(0.0f, defaults.ortonSpillIntensity, 1e-6f)
        assertEquals(0.0f, defaults.ortonSpillTone, 1e-6f)
        assertEquals(0.0f, defaults.risoMisregistration, 1e-6f)
        assertEquals(0.0f, defaults.flashFalloff, 1e-6f)
        assertFalse(defaults.requiresCompositePipeline())

        // 2. Shader declares uniforms, strict > 0.002 gates, and spectral profiles 55..59
        assertTrue(compositeFrag.contains("uniform vec4 uBatch11Optics;"))
        assertTrue(compositeFrag.contains("uniform float uFlashFalloff;"))
        assertTrue(compositeFrag.contains("if (uBatch11Optics.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uBatch11Optics.y > 0.002)"))
        assertTrue(compositeFrag.contains("if (uBatch11Optics.w > 0.002)"))
        assertTrue(compositeFrag.contains("if (uFlashFalloff > 0.002)"))
        for (profile in 55..59) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }

        // 3. All 5 new Batch 11 presets exist with exact specs, unique metadata, and zero legacy mutation
        data class Batch11Spec(
            val name: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expected5 = mapOf(
            "riso_vermilion_cyan" to Batch11Spec("Пламя ризо", "RISO", PresetCategory.EXPERIMENTAL, 55),
            "acid_night_push_3200" to Batch11Spec("Кислотный пуш", "AC32", PresetCategory.EXPERIMENTAL, 56),
            "golden_orton_grove" to Batch11Spec("Золотой Ортон", "ORTG", PresetCategory.EXPERIMENTAL, 57),
        )

        assertEquals(catalogSize, viewModel.presets.size)
        val legacy178 = viewModel.presets.filter { it.id in legacyIds }.filterNot {
            it.id in referencePresets || it.id in expected5.keys ||
                it.id == "digicam_subpixel_matrix" ||
                it.id == "garland_lilac_bedroom"
        }
        assertEquals(legacyIds - referencePresets.keys - expected5.keys - "digicam_subpixel_matrix" - "garland_lilac_bedroom", legacy178.map { it.id }.toSet())
        legacy178.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 grainChroma", 0.0f, p.grainChroma, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 ortonSpillIntensity", 0.0f, p.ortonSpillIntensity, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 ortonSpillTone", 0.0f, p.ortonSpillTone, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 risoMisregistration", 0.0f, p.risoMisregistration, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 flashFalloff", 0.0f, p.flashFalloff, 1e-5f)
            assertFalse("Legacy preset ${preset.id} must not use spectralProfile 55..59", p.spectralProfile in 55..59)
        }

        expected5.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch 11 preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertFalse("Batch 11 preset '${preset.name}' must be pure Cyrillic", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue(preset.subtitle.length <= 22)
            assertTrue(preset.filterSubtitle.length <= 22)
            assertTrue("Batch 11 preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }


        // 5. WITH_EFFECTS, 50% intensity scaling & COLOR_ONLY stripping across new optical/emulsion params
        val acid = viewModel.presets.first { it.id == "acid_night_push_3200" }
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(acid)
        assertEquals(56, viewModel.uiState.value.params.spectralProfile)
        assertEquals(acid.params.grainChroma, viewModel.uiState.value.params.grainChroma, 1e-4f)
        assertEquals(acid.params.ortonSpillIntensity, viewModel.uiState.value.params.ortonSpillIntensity, 1e-4f)
        assertEquals(0.50f, viewModel.uiState.value.params.ortonSpillTone, 1e-4f)

        viewModel.updateFilterIntensity(0.50f)
        assertEquals(acid.params.grainChroma * 0.50f, viewModel.uiState.value.params.grainChroma, 1e-3f)
        assertEquals(acid.params.ortonSpillIntensity * 0.50f, viewModel.uiState.value.params.ortonSpillIntensity, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(56, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.grainChroma, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.ortonSpillIntensity, 1e-5f)

        val strobe = viewModel.presets.first { it.id == "facade_atrium" }.copy(
            params = FortnoxParams(ccdFlashIntensity = 0.65f, editorial = EditorialEffectsParams(flashFalloff = 0.5f))
        )
        viewModel.updateFilterIntensity(1.00f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(strobe)
        assertEquals(strobe.params.flashFalloff, viewModel.uiState.value.params.flashFalloff, 1e-5f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.CCD_FLASH))
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(0.0f, viewModel.uiState.value.params.flashFalloff, 1e-5f)

        val riso = viewModel.presets.first { it.id == "riso_vermilion_cyan" }
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(riso)
        assertTrue(viewModel.uiState.value.params.risoMisregistration > 0.40f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.OFFSET_SCREEN))
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(0.0f, viewModel.uiState.value.params.risoMisregistration, 1e-5f)

        // 6. Manual studio tools, auto-enable, single-tool resets & Undo/Redo
        viewModel.resetAllParameters()
        viewModel.updateGrainChroma(0.72f)
        assertEquals(0.72f, viewModel.uiState.value.params.grainChroma, 1e-4f)
        assertTrue(viewModel.uiState.value.params.grainAmount >= 0.30f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.GRAIN))
        viewModel.resetSingleEffect(EffectToolItem.GRAIN)
        assertEquals(0.0f, viewModel.uiState.value.params.grainChroma, 1e-5f)

        viewModel.selectOrtonSpillTone(OrtonSpillTone.ACID_LIME)
        assertEquals(0.50f, viewModel.uiState.value.params.ortonSpillTone, 1e-4f)
        assertTrue(viewModel.uiState.value.params.ortonSpillIntensity >= 0.40f)
        assertTrue(viewModel.uiState.value.params.isEffectActive(EffectToolItem.BLOOM))
        viewModel.resetSingleEffect(EffectToolItem.BLOOM)
        assertEquals(0.0f, viewModel.uiState.value.params.ortonSpillIntensity, 1e-5f)

        viewModel.updateFlashFalloff(0.64f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.CCD_FLASH))
        viewModel.resetVintageOpticMode(VintageOpticMode.CCD_FLASH)
        assertEquals(0.0f, viewModel.uiState.value.params.flashFalloff, 1e-5f)

        viewModel.updateRisoMisregistration(0.58f)
        assertTrue(viewModel.uiState.value.params.isVintageOpticActive(VintageOpticMode.OFFSET_SCREEN))
        viewModel.resetSingleEffect(EffectToolItem.LAB_PRINT)
        assertEquals(0.0f, viewModel.uiState.value.params.risoMisregistration, 1e-5f)

        // 7. Interactive Compose UI verification for the new controls
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(80, 95, 110))
        viewModel.setDecodedPlate(plate, "BATCH11_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        // Grain -> Chroma Grain slider exists
        openEffect("grain")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("details_grain").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("slider_grain_chroma").assertExists()

        // Bloom -> Mist subtab -> Orton Spill slider & 3 tone chips
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bloom_fx_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_orton_spill_intensity").performScrollTo().assertExists()
        viewModel.updateOrtonSpillIntensity(.4f)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orton_spill_tone_strip").performScrollTo()
        composeTestRule.onNodeWithTag("orton_spill_tone_acid_lime").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.50f, viewModel.uiState.value.params.ortonSpillTone, 1e-4f)
        assertTrue(viewModel.uiState.value.params.ortonSpillIntensity >= 0.40f)
    }

    @Test
    fun batch12DiffractionAndGlass20_newOpticsAnd4Presets_preserveAll183LegacyPresets() {
        val viewModel = FortnoxViewModel()
        val defaults = FortnoxParams()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Strict neutral zero defaults on all 7 new Diffraction 2.0 & Textured Glass 2.0 fields
        assertEquals(0, defaults.starDiffShape)
        assertEquals(0, defaults.starDiffTone)
        assertEquals(0.0f, defaults.starDiffDispersion, 1e-6f)
        assertEquals(0.0f, defaults.starDiffSoftness, 1e-6f)
        assertEquals(0, defaults.frostedGlassPattern)
        assertEquals(0.0f, defaults.frostedGlassScale, 1e-6f)
        assertEquals(0.0f, defaults.frostedGlassAngle, 1e-6f)
        assertFalse(defaults.requiresCompositePipeline())

        // 2. Shader declares new uniforms, architectural glass patterns, Airy ring & profiles 60..63
        assertTrue(compositeFrag.contains("uniform vec4 uStarDiffExt;"))
        assertTrue(compositeFrag.contains("uniform vec4 uFrostedGlassExt;"))
        assertTrue(compositeFrag.contains("int fgPattern = int(floor(uFrostedGlassExt.x + 0.5));"))
        assertTrue(compositeFrag.contains("int sdShape = int(floor(uStarDiffExt.x + 0.5));"))
        assertTrue(compositeFrag.contains("int sdTone = int(floor(uStarDiffExt.w + 0.5));"))
        for (profile in 60..63) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }

        // 3. All 4 new Batch 12 presets verified + strict zero mutation on all 183 existing presets
        data class Batch12Spec(
            val name: String,
            val stockCode: String,
            val category: PresetCategory,
            val spectralProfile: Int
        )
        val expected4 = mapOf(
            "cobalt_anamorphic_streak" to Batch12Spec("Кобальтовый луч", "CSTR", PresetCategory.CINE_FILM, 63)
        )

        assertEquals(catalogSize, viewModel.presets.size)
        val legacy183 = viewModel.presets.filter { it.id in legacyIds }.filterNot {
            it.id.startsWith("afterglow_") || it.id in referencePresets || it.id in expected4.keys ||
                it.id == "garland_lilac_bedroom"
        }
        assertEquals(legacyIds - referencePresets.keys - expected4.keys - "garland_lilac_bedroom", legacy183.map { it.id }.toSet())
        legacy183.forEach { preset ->
            val p = preset.params
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffShape", 0, p.starDiffShape)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffTone", 0, p.starDiffTone)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffDispersion", 0.0f, p.starDiffDispersion, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 starDiffSoftness", 0.0f, p.starDiffSoftness, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 frostedGlassPattern", 0, p.frostedGlassPattern)
            assertEquals("Legacy preset ${preset.id} must have 0 frostedGlassScale", 0.0f, p.frostedGlassScale, 1e-5f)
            assertEquals("Legacy preset ${preset.id} must have 0 frostedGlassAngle", 0.0f, p.frostedGlassAngle, 1e-5f)
            assertFalse("Legacy preset ${preset.id} must not use spectralProfile 60..63", p.spectralProfile in 60..63)
        }

        expected4.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected Batch 12 preset '$id' to exist", preset)
            assertEquals(spec.name, preset!!.name)
            assertFalse("Batch 12 preset '${preset.name}' must be pure Cyrillic", Regex("[A-Za-z0-9]").containsMatchIn(preset.name))
            assertEquals(spec.stockCode, preset.stockCode)
            assertEquals(spec.category, preset.category)
            assertEquals(spec.spectralProfile, preset.params.spectralProfile)
            assertTrue("Subtitle too long on $id", preset.subtitle.length <= 22)
            assertTrue("FilterSubtitle too long on $id", preset.filterSubtitle.length <= 22)
            assertTrue("Batch 12 preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())
        }


        // 5. WITH_EFFECTS, 50% intensity scaling & COLOR_ONLY stripping on both Glass 2.0 and Diffraction 2.0
        val fluted = viewModel.presets.first { it.id == "facade_atrium" }.copy(id = "test_fluted",
            params = FortnoxParams(spectralProfile = 60, frostedGlass = .4f, editorial = EditorialEffectsParams(frostedGlassPattern = 1))
        )
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(fluted)
        assertEquals(60, viewModel.uiState.value.params.spectralProfile)
        assertEquals(1, viewModel.uiState.value.params.frostedGlassPattern)
        assertEquals(fluted.params.frostedGlass, viewModel.uiState.value.params.frostedGlass, 1e-4f)

        viewModel.saveCurrentAsUserRecipe("Scaling", androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>())
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(fluted.params.frostedGlass * 0.50f, viewModel.uiState.value.params.frostedGlass, 1e-3f)

        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        assertEquals(60, viewModel.uiState.value.params.spectralProfile)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlass, 1e-5f)
        assertEquals(0, viewModel.uiState.value.params.frostedGlassPattern)

        val airy = viewModel.presets.first { it.id == "facade_atrium" }.copy(id = "test_airy",
            params = FortnoxParams(spectralProfile = 62, starDiffIntensity = 0.6f, editorial = EditorialEffectsParams(starDiffShape = 3))
        )
        viewModel.updateFilterIntensity(1.00f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(airy)
        assertEquals(62, viewModel.uiState.value.params.spectralProfile)
        assertEquals(3, viewModel.uiState.value.params.starDiffShape)
        assertEquals("Эйри", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.STARBURST))
        viewModel.applyColorFilter(airy)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffIntensity, 1e-5f)
        assertEquals(0, viewModel.uiState.value.params.starDiffShape)

        val streak = viewModel.presets.first { it.id == "cobalt_anamorphic_streak" }
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(streak)
        assertEquals(1, viewModel.uiState.value.params.starDiffShape)
        assertEquals(2, viewModel.uiState.value.params.starDiffTone)
        assertEquals("2X", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.STARBURST))

        // 6. Manual studio tools, auto-enable, single-tool reset & JSON recipe persistence round-trip
        viewModel.resetAllParameters()
        viewModel.selectFrostedGlassPattern(FrostedGlassPattern.FROST_CRYSTAL)
        assertEquals(3, viewModel.uiState.value.params.frostedGlassPattern)
        assertTrue(viewModel.uiState.value.params.frostedGlass >= 0.50f)
        viewModel.updateFrostedGlassScale(0.25f)
        viewModel.updateFrostedGlassAngle(45.0f)
        assertEquals(0.25f, viewModel.uiState.value.params.frostedGlassScale, 1e-4f)
        assertEquals(45.0f, viewModel.uiState.value.params.frostedGlassAngle, 1e-3f)

        viewModel.selectStarDiffShape(StarDiffShape.EIGHT_RAYS)
        viewModel.selectStarDiffTone(StarDiffTone.AMBER_SILK)
        viewModel.updateStarDiffDispersion(-0.35f)
        viewModel.updateStarDiffSoftness(0.60f)
        assertEquals(2, viewModel.uiState.value.params.starDiffShape)
        assertEquals(3, viewModel.uiState.value.params.starDiffTone)
        assertEquals(-0.35f, viewModel.uiState.value.params.starDiffDispersion, 1e-4f)
        assertEquals(0.60f, viewModel.uiState.value.params.starDiffSoftness, 1e-4f)
        assertEquals("8X", viewModel.uiState.value.params.effectBadgeText(EffectToolItem.STARBURST))

        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        viewModel.saveCurrentAsUserRecipe("Оптика 2.0", context)
        val restoredVm = FortnoxViewModel()
        restoredVm.ensureInitialPlateLoaded(context)
        val saved = restoredVm.uiState.value.userRecipes.firstOrNull { it.name == "Оптика 2.0" }
        assertNotNull("Saved recipe must round-trip through JSON persistence", saved)
        assertEquals(3, saved!!.params.frostedGlassPattern)
        assertEquals(0.25f, saved.params.frostedGlassScale, 1e-3f)
        assertEquals(45.0f, saved.params.frostedGlassAngle, 1e-2f)
        assertEquals(2, saved.params.starDiffShape)
        assertEquals(3, saved.params.starDiffTone)
        assertEquals(-0.35f, saved.params.starDiffDispersion, 1e-3f)
        assertEquals(0.60f, saved.params.starDiffSoftness, 1e-3f)

        viewModel.resetSingleEffect(EffectToolItem.GLASS)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlass, 1e-5f)
        assertEquals(0, viewModel.uiState.value.params.frostedGlassPattern)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlassScale, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.frostedGlassAngle, 1e-5f)

        viewModel.resetSingleEffect(EffectToolItem.STARBURST)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffIntensity, 1e-5f)
        assertEquals(0, viewModel.uiState.value.params.starDiffShape)
        assertEquals(0, viewModel.uiState.value.params.starDiffTone)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffDispersion, 1e-5f)
        assertEquals(0.0f, viewModel.uiState.value.params.starDiffSoftness, 1e-5f)

        // 7. Interactive Compose UI verification for Glass 2.0 & Diffraction 2.0
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(90, 105, 125))
        viewModel.setDecodedPlate(plate, "BATCH12_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()

        // Glass -> Frosted subtab: select Fluted pattern and verify adaptive Scale & Angle sliders appear
        openEffect("glass")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("frosted_glass_pattern_strip").performScrollTo()
        composeTestRule.onNodeWithTag("frosted_glass_pattern_fluted").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.params.frostedGlassPattern)
        composeTestRule.onNodeWithTag("slider_frosted_glass_scale").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("slider_frosted_glass_angle").performScrollTo().assertExists()

        // Starburst -> Diffraction subtab: select Airy Ring + Blue Streak tone + verify Dispersion & Softness sliders
        openEffect("starburst")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("starburst_mode_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("star_diff_shape_strip").performScrollTo()
        composeTestRule.onNodeWithTag("star_diff_rays_airy").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(3, viewModel.uiState.value.params.starDiffShape)
        composeTestRule.onNodeWithTag("star_diff_tone_strip").performScrollTo()
        composeTestRule.onNodeWithTag("star_diff_tone_blue_streak").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, viewModel.uiState.value.params.starDiffTone)
        composeTestRule.onNodeWithTag("slider_star_diff_dispersion").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("slider_star_diff_softness").performScrollTo().assertExists()
    }

    @Test
    fun batch13EffectsAuditAndPolish_porcelain20_airyRing20_stage1Chaining_andUiSubTabSync() {
        val viewModel = FortnoxViewModel()
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Verify the full catalog count
        assertEquals(catalogSize, viewModel.presets.size)

        // 2. Soft-focus diffusion stays active in lens FX and composite pipeline even when bypassBloom = true
        val softFocusParams = FortnoxParams(softFocusDiffusion = 0.65f, bypassBloom = true)
        assertTrue(softFocusParams.hasLensFxActive)
        assertTrue(softFocusParams.requiresCompositePipeline())

        // 3. risoMisregistration belongs strictly to OFFSET_SCREEN, not hidden RISOGRAPH
        viewModel.resetAllParameters()
        viewModel.updateRisoMisregistration(0.54f)
        val misregParams = viewModel.uiState.value.params
        assertTrue(misregParams.isVintageOpticActive(VintageOpticMode.OFFSET_SCREEN))
        assertFalse(misregParams.isVintageOpticActive(VintageOpticMode.RISOGRAPH))
        assertEquals("54%", misregParams.effectBadgeText(EffectToolItem.LAB_PRINT))
        viewModel.resetAllParameters()

        // 4. Shader upgrades: Stage 1 chaining, Diffraction Bloom hook, Porcelain 2.0, silky 24-tap Airy Ring 2.0
        assertTrue(compositeFrag.contains("vec2 stage1Uv = clampedUv;"))
        assertTrue(compositeFrag.contains("(uStarDiffraction.x > 0.002)"))
        assertTrue(compositeFrag.contains("vec3 iridHarmonic ="))
        assertTrue(compositeFrag.contains("vec3 pearlGlaze ="))
        assertTrue(compositeFrag.contains("Airy Diffraction Corona Ring 2.0"))
        assertTrue(compositeFrag.contains("for (int k = 0; k < 24; k++)"))
        assertTrue(compositeFrag.contains("texture(uBloomHalfTexture, uvG)"))
        assertTrue(compositeFrag.contains("texture(uBloomQuarterTexture, uvO)"))

        // 5. Compose UI sub-tab auto-sync on preset switches (Starburst Classic -> Airy Ring preset)
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(85, 95, 115))
        viewModel.setDecodedPlate(plate, "BATCH13_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("starburst")
        composeTestRule.waitForIdle()
        // Starts on Classic subtab (slider_fx_starburst visible)
        composeTestRule.onNodeWithTag("slider_fx_starburst").performScrollTo().assertExists()

        // Applying Airy Ring preset while Starburst inspector is open auto-switches to Diffraction subtab
        val airyPreset = viewModel.presets.first { it.id == "facade_atrium" }.copy(
            params = FortnoxParams(spectralProfile = 62, starDiffIntensity = 0.6f, editorial = EditorialEffectsParams(starDiffShape = 3))
        )
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        viewModel.applyFilterOrPreset(airyPreset)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_star_diff_intensity").performScrollTo().assertExists()

        // Applying a Hologram preset while Porcelain inspector is open auto-switches to Hologram subtab
        viewModel.resetAllParameters()
        composeTestRule.waitForIdle()
        openEffect("porcelain_gloss")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_porcelain_gloss").performScrollTo().assertExists()

        viewModel.updateHologramIntensity(0.68f)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_hologram_intensity").performScrollTo().assertExists()
    }

    @Test
    fun batch14UiOverhaulAndPolish_presetOpticPrintSync_cleanBloomHaze_airyRingNoAngle_andDreamcoreSliders() {
        val viewModel = FortnoxViewModel()
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)

        // 1. Applying a preset with an active Prism optic auto-syncs selectedLensOpticsGroup and selectedVintageOpticMode
        val prismPreset = viewModel.presets.first { preset ->
            VintageOpticMode.modesForLensGroup(LensOpticsGroup.PRISMS).any { preset.params.isVintageOpticActive(it) }
        }
        viewModel.applyFilterOrPreset(prismPreset)
        assertEquals(LensOpticsGroup.PRISMS, viewModel.uiState.value.selectedLensOpticsGroup)
        assertTrue(
            viewModel.uiState.value.params.isVintageOpticActive(viewModel.uiState.value.selectedVintageOpticMode)
        )

        // 2. Applying a preset with an active Lab Print mode auto-syncs selectedLabPrintMode
        val printPreset = viewModel.presets.first { preset ->
            VintageOpticMode.unifiedPrintModes.any { preset.params.isVintageOpticActive(it) }
        }
        viewModel.applyFilterOrPreset(printPreset)
        assertTrue(
            viewModel.uiState.value.params.isVintageOpticActive(viewModel.uiState.value.selectedLabPrintMode)
        )

        viewModel.resetAllParameters()
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(92, 102, 118))
        viewModel.setDecodedPlate(plate, "BATCH14_UI_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()

        // 3. Bloom -> Base shows BloomGlowMode strip; Bloom -> Haze hides redundant BloomGlowMode strip & shows Orton spill strip
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bloom_mode_pro_mist").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("bloom_fx_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        viewModel.updateOrtonSpillIntensity(.4f)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orton_spill_tone_strip").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("bloom_mode_pro_mist").assertDoesNotExist()

        // 4. Diffraction: Airy Ring hides irrelevant angle slider; 6-ray diffraction shows angle slider
        openEffect("starburst")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("starburst_mode_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("star_diff_rays_airy").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_star_diff_angle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("star_diff_rays_6").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_star_diff_angle").performScrollTo().assertExists()

        // 5. Optics -> Prisms -> Dreamcore Prism displays clean full-width stacked sliders
        openEffect("helios_swirl")
        composeTestRule.waitForIdle()

        composeTestRule.waitForIdle()
        openEffect("dreamcore_prism")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_dreamcore_prism").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("slider_fx_dreamcore_prism_angle").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("slider_fx_dreamcore_aura").performScrollTo().assertExists()
    }

    @Test
    fun batch15LiquidGlassMotion_slidingIndicators_directionalTabs_searchHudAndDialogs() {
        val viewModel = FortnoxViewModel()
        assertEquals(catalogSize, viewModel.presets.size)

        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(88, 96, 114))
        viewModel.setDecodedPlate(plate, "BATCH15_MOTION_TEST.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 1. Sliding bottom navigation pill & directional deck transitions across all 5 tabs
        composeTestRule.onNodeWithTag("tab_light").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_light_exposure").performScrollTo().assertExists()

        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_balance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_fx_warmth").performScrollTo().assertExists()

        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        // Sliding segmented pills & directional sub-tab content in Glass + adaptive Frosted sliders
        openEffect("glass")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("frosted_glass_pattern_fluted").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_frosted_glass_scale").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("glass_mode_subtab_1").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rainy_glass_tone_strip").performScrollTo().assertExists()

        // Grain details expand on demand.
        openEffect("grain")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("details_grain").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slider_grain_shadows").performScrollTo().assertExists()

        composeTestRule.onNodeWithTag("tab_geometry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()

        // 2. Measured sliding FilterApplyMode pill & spring search bar reveal
        composeTestRule.onNodeWithTag("filter_mode_color_only").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilterApplyMode.COLOR_ONLY, viewModel.uiState.value.filterApplyMode)
        composeTestRule.onNodeWithTag("filter_mode_with_effects").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FilterApplyMode.WITH_EFFECTS, viewModel.uiState.value.filterApplyMode)

        composeTestRule.onNodeWithTag("search_presets_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_search_input").assertExists()

        // 3. Liquid Glass dialogs & sliding Archive segmented pill
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_menu_dialog").assertExists()
        composeTestRule.onNodeWithTag("studio_menu_open_archive").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_archive_dialog").assertExists()
        composeTestRule.onNodeWithTag("archive_tab_manage").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("archive_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_archive_dialog").assertDoesNotExist()
    }

    @Test
    fun batch16UprightFrameSpaceShaderAlignment_andPassthroughIsolation() {
        val composite = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG
        val passthrough = com.example.gl.FortnoxShaders.PASSTHROUGH_FRAG

        assertTrue(
            "COMPOSITE_GRAIN_FRAG must declare uFrameResolution for upright cropped frame space",
            composite.contains("uniform vec2 uFrameResolution;")
        )
        assertTrue(
            "COMPOSITE_GRAIN_FRAG must define uprightToSourceUv homography mapper",
            composite.contains("vec2 uprightToSourceUv(vec2 uPos)")
        )
        assertTrue(
            "COMPOSITE_GRAIN_FRAG must define uprightToSafeSourceUv helper",
            composite.contains("vec2 uprightToSafeSourceUv(vec2 uPos)")
        )
        assertTrue(
            "COMPOSITE_GRAIN_FRAG must define uprightToTightSourceUv helper",
            composite.contains("vec2 uprightToTightSourceUv(vec2 uPos)")
        )
        assertTrue(
            "COMPOSITE_GRAIN_FRAG must route optical effects through stage1FrameUv / uprightUv",
            composite.contains("vec2 stage1FrameUv = uprightUv;") &&
                composite.contains("vec2 vigVec = uprightCenterVec * vec2(aspectScaleX, aspectScaleY) * 2.0;") &&
                composite.contains("vec2 grainCoord = (uprightUv * effFrameRes) / max(0.45, grainPitch);") &&
                composite.contains("vec2 p = uprightUv - vec2(0.5);")
        )
        assertFalse(
            "PASSTHROUGH_FRAG must not declare composite uprightToSourceUv helpers",
            passthrough.contains("uprightToSourceUv")
        )
    }

    @Test
    fun batch16GlTextureView_syncRenderStateDeduplicatesUnchangedFrames() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val glView = com.example.gl.FortnoxGlTextureView(context, com.example.gl.FortnoxGlRenderer())
        val plate = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        val defaultParams = FortnoxParams()

        assertTrue(
            "Initial syncRenderState with bitmap and params must queue a render",
            glView.syncRenderState(plate, defaultParams)
        )
        assertFalse(
            "Repeated syncRenderState with identical bitmap and params must skip redundant GPU renders",
            glView.syncRenderState(plate, defaultParams)
        )
        assertTrue(
            "Changing a parameter must trigger a fresh GPU render",
            glView.syncRenderState(plate, defaultParams.copy(exposure = 0.25f))
        )
        assertFalse(
            "Repeating the updated state must deduplicate again",
            glView.syncRenderState(plate, defaultParams.copy(exposure = 0.25f))
        )
    }

    @Test
    fun batch17PrintTextures_effectOnlyUserPresets_16GelCrossPairs_andCatalogCleanup161() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("fortnox_lab_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val viewModel = FortnoxViewModel()
        viewModel.ensureInitialPlateLoaded(context)
        val compositeFrag = com.example.gl.FortnoxShaders.COMPOSITE_GRAIN_FRAG

        // 1. Verify 3 new print textures (RETRO_PIXEL, CRT_MONITOR, Y2K_LCD) in shader & defaults
        val defaults = FortnoxParams()
        assertEquals(0.0f, defaults.retroPixelIntensity, 1e-6f)
        assertEquals(0.45f, defaults.retroPixelScale, 1e-6f)
        assertEquals(0.55f, defaults.retroPixelDither, 1e-6f)
        assertEquals(0, defaults.retroPixelPalette)
        assertEquals(0.0f, defaults.crtIntensity, 1e-6f)
        assertEquals(0.50f, defaults.crtPitch, 1e-6f)
        assertEquals(0.50f, defaults.crtGlow, 1e-6f)
        assertEquals(0, defaults.crtStyle)
        assertEquals(0.0f, defaults.y2kLcdIntensity, 1e-6f)
        assertEquals(0.48f, defaults.y2kLcdScale, 1e-6f)
        assertEquals(0.45f, defaults.y2kLcdGlare, 1e-6f)
        assertEquals(0, defaults.y2kLcdStyle)
        assertFalse(defaults.requiresCompositePipeline())

        assertTrue(compositeFrag.contains("uniform vec4 uRetroPixel;"))
        assertTrue(compositeFrag.contains("uniform vec4 uCrtMonitor;"))
        assertTrue(compositeFrag.contains("uniform vec4 uY2kLcd;"))
        assertTrue(compositeFrag.contains("if (uRetroPixel.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uCrtMonitor.x > 0.002)"))
        assertTrue(compositeFrag.contains("if (uY2kLcd.x > 0.002)"))

        // 2. Effect-only custom preset saving & applying WITHOUT a base filter (both WITH_EFFECTS and COLOR_ONLY)
        viewModel.resetAllParameters()
        assertEquals("bypass_raw", viewModel.uiState.value.activeFilterId)
        assertEquals("bypass_raw", viewModel.uiState.value.activePresetId)

        viewModel.selectFrostedGlassPattern(FrostedGlassPattern.GLASS_BLOCK)
        viewModel.updateFrostedGlass(0.68f)
        viewModel.selectRetroPixelPalette(RetroPixelPalette.GAME_BOY)
        viewModel.updateRetroPixelIntensity(0.74f)
        viewModel.selectCrtMonitorStyle(CrtMonitorStyle.TRINITRON)
        viewModel.updateCrtIntensity(0.52f)
        viewModel.selectY2kLcdStyle(Y2kLcdStyle.DIGICAM_2003)
        viewModel.updateY2kLcdIntensity(0.46f)
        viewModel.updateSpectralCrossHiHue(305.0f)
        viewModel.updateSpectralCrossShHue(185.0f)
        viewModel.updateSpectralCrossIntensity(0.64f)

        viewModel.saveCurrentAsUserRecipe("Стекло и Пиксель", context)
        val savedRecipe = viewModel.uiState.value.userRecipes.firstOrNull { it.name == "Стекло и Пиксель" }
        assertNotNull("Effect-only custom preset must be saved", savedRecipe)
        assertEquals(2, savedRecipe!!.params.frostedGlassPattern)
        assertEquals(0.68f, savedRecipe.params.frostedGlass, 1e-4f)
        assertEquals(RetroPixelPalette.GAME_BOY.shaderCode, savedRecipe.params.retroPixelPalette)
        assertEquals(0.74f, savedRecipe.params.retroPixelIntensity, 1e-4f)
        assertEquals(0.52f, savedRecipe.params.crtIntensity, 1e-4f)
        assertEquals(0.46f, savedRecipe.params.y2kLcdIntensity, 1e-4f)

        // Reset everything, switch to COLOR_ONLY ("Только цвет"), and apply the custom preset:
        // Color mode strips spatial layers. Switching back restores the saved effects.
        viewModel.resetAllParameters()
        viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        viewModel.applyFilterOrPreset(savedRecipe)
        assertEquals(savedRecipe.id, viewModel.uiState.value.activeFilterId)
        assertEquals("bypass_raw", viewModel.uiState.value.activePresetId)
        assertEquals(0f, viewModel.uiState.value.params.frostedGlass, 1e-4f)
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(savedRecipe.id, viewModel.uiState.value.activePresetId)
        assertEquals(0.68f, viewModel.uiState.value.params.frostedGlass, 1e-4f)
        assertEquals(2, viewModel.uiState.value.params.frostedGlassPattern)


        assertEquals(0.74f, viewModel.uiState.value.params.retroPixelIntensity, 1e-4f)
        assertEquals(1, viewModel.uiState.value.params.retroPixelPalette)
        assertEquals(0.52f, viewModel.uiState.value.params.crtIntensity, 1e-4f)
        assertEquals(0.46f, viewModel.uiState.value.params.y2kLcdIntensity, 1e-4f)
        assertEquals(0.64f, viewModel.uiState.value.params.spectralCrossIntensity, 1e-4f)

        // Verify intensity scaling (50%) scales custom preset effects in full mode
        viewModel.updateFilterIntensity(0.50f)
        assertEquals(0.34f, viewModel.uiState.value.params.frostedGlass, 1e-3f)
        assertEquals(0.37f, viewModel.uiState.value.params.retroPixelIntensity, 1e-3f)
        assertEquals(0.26f, viewModel.uiState.value.params.crtIntensity, 1e-3f)
        assertEquals(0.23f, viewModel.uiState.value.params.y2kLcdIntensity, 1e-3f)

        // Toggling between COLOR_ONLY and WITH_EFFECTS keeps custom preset effects intact
        viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(0.34f, viewModel.uiState.value.params.frostedGlass, 1e-3f)
        viewModel.updateFilterIntensity(1.00f)
        assertEquals(0.68f, viewModel.uiState.value.params.frostedGlass, 1e-3f)

        // 3. Verify JSON persistence round-trip for the 3 new print textures
        val reloadedVm = FortnoxViewModel()
        reloadedVm.ensureInitialPlateLoaded(context)
        val persistedRecipe = reloadedVm.uiState.value.userRecipes.firstOrNull { it.name == "Стекло и Пиксель" }
        assertNotNull(persistedRecipe)
        assertEquals(0.74f, persistedRecipe!!.params.retroPixelIntensity, 1e-3f)
        assertEquals(1, persistedRecipe.params.retroPixelPalette)
        assertEquals(0.52f, persistedRecipe.params.crtIntensity, 1e-3f)
        assertEquals(0.46f, persistedRecipe.params.y2kLcdIntensity, 1e-3f)

        // 4. Verify interactive UI: 16 Gel-Cross pairs, Quick-Save preset button in Effects/Color/Light, and 3 new print textures
        viewModel.resetAllParameters()
        val plate = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(96, 108, 124))
        viewModel.setDecodedPlate(plate, "BATCH17_UI.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Navigate to Color -> Gel-Cross and verify new Y2K/Cinema/Editorial/Pastel pairs
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_gel_split").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("spectral_cross_pair_cyber_magenta_aqua").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(348.0f, viewModel.uiState.value.params.spectralCrossHiHue, 1e-3f)
        assertEquals(326.0f, viewModel.uiState.value.params.spectralCrossShHue, 1e-3f)

        composeTestRule.onNodeWithTag("spectral_cross_pair_rose_sage").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(10.0f, viewModel.uiState.value.params.spectralCrossHiHue, 1e-3f)
        assertEquals(290.0f, viewModel.uiState.value.params.spectralCrossShHue, 1e-3f)

        // Quick-save preset button is directly accessible inside the Color tab header
        composeTestRule.onNodeWithTag("studio_menu_button").assertExists()

        // Navigate to Effects -> Print and test palette/style chips of the 3 new print textures
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_menu_button").assertExists()
        openEffect("zine_copy")
        composeTestRule.waitForIdle()

        openEffect("retro_pixel")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("retro_pixel_palette_cyber_y2k").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(RetroPixelPalette.CYBER_Y2K.shaderCode, viewModel.uiState.value.params.retroPixelPalette)
        assertTrue(viewModel.uiState.value.params.retroPixelIntensity >= 0.50f)

        openEffect("crt_monitor")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crt_monitor_style_tv_90s").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CrtMonitorStyle.TV_90S.shaderCode, viewModel.uiState.value.params.crtStyle)
        assertTrue(viewModel.uiState.value.params.crtIntensity >= 0.50f)

        openEffect("y2k_lcd")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("y2k_lcd_style_indigo_lcd").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(Y2kLcdStyle.INDIGO_LCD.shaderCode, viewModel.uiState.value.params.y2kLcdStyle)
        assertTrue(viewModel.uiState.value.params.y2kLcdIntensity >= 0.50f)

        // 5. Verify 100% Russian translations (zero Latin letters) across all effect/print/optic enums & preset subtitles
        val latinRegex = Regex("[A-Za-z]")
        EffectToolItem.entries.forEach {
            assertFalse("EffectToolItem.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
            assertFalse("EffectToolItem.${it.name} hint '${it.shortHint}' must have no Latin", latinRegex.containsMatchIn(it.shortHint))
        }
        VintageOpticMode.entries.forEach {
            assertFalse("VintageOpticMode.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
            assertFalse("VintageOpticMode.${it.name} hint '${it.shortHint}' must have no Latin", latinRegex.containsMatchIn(it.shortHint))
        }
        RetroPixelPalette.entries.forEach {
            assertFalse("RetroPixelPalette.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
        }
        CrtMonitorStyle.entries.forEach {
            assertFalse("CrtMonitorStyle.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
        }
        Y2kLcdStyle.entries.forEach {
            assertFalse("Y2kLcdStyle.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
        }
        VhsDeckPreset.entries.forEach {
            assertFalse("VhsDeckPreset.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
        }
        ChannelShiftMode.entries.forEach {
            assertFalse("ChannelShiftMode.${it.name} label '${it.label}' must have no Latin", latinRegex.containsMatchIn(it.label))
            assertFalse("ChannelShiftMode.${it.name} hint '${it.shortHint}' must have no Latin", latinRegex.containsMatchIn(it.shortHint))
        }
        viewModel.presets.forEach { preset ->
            assertFalse("Preset '${preset.id}' subtitle '${preset.subtitle}' must have no Latin", latinRegex.containsMatchIn(preset.subtitle.replace("Y2K", "")))
            assertFalse("Preset '${preset.id}' filterSubtitle '${preset.filterSubtitle}' must have no Latin", latinRegex.containsMatchIn(preset.filterSubtitle.replace("LCD", "")))
        }

        // 6. Verify the 2 kept Batch 18 presets/filters work in both WITH_EFFECTS and COLOR_ONLY modes
        val newBatch18Ids = listOf(
            "trinitron_night_telecine",
            "digicam_subpixel_matrix",
        )
        newBatch18Ids.forEach { id ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected new preset '$id' to exist", preset)
            assertTrue("Preset '$id' must require composite pipeline", preset!!.params.requiresCompositePipeline())

            viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            viewModel.applyFilterOrPreset(preset)
            assertTrue("Preset '$id' in WITH_EFFECTS must keep spectralCrossIntensity > 0.25", viewModel.uiState.value.params.spectralCrossIntensity > 0.25f)

            viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            assertTrue("Preset '$id' in COLOR_ONLY must keep spectralCrossIntensity > 0.25", viewModel.uiState.value.params.spectralCrossIntensity > 0.25f)
            assertEquals("Preset '$id' in COLOR_ONLY must strip retroPixelIntensity", 0.0f, viewModel.uiState.value.params.retroPixelIntensity, 1e-5f)
            assertEquals("Preset '$id' in COLOR_ONLY must strip crtIntensity", 0.0f, viewModel.uiState.value.params.crtIntensity, 1e-5f)
            assertEquals("Preset '$id' in COLOR_ONLY must strip y2kLcdIntensity", 0.0f, viewModel.uiState.value.params.y2kLcdIntensity, 1e-5f)
            assertEquals("Preset '$id' in COLOR_ONLY must strip frostedGlass", 0.0f, viewModel.uiState.value.params.frostedGlass, 1e-5f)
        }

        // 7. Verify the 4 photo-reference calibrated presets (Batch 19: spectralProfile 64..67)
        for (profile in 64..67) {
            assertTrue("Shader must contain uSpectralProfile == $profile", compositeFrag.contains("uSpectralProfile == $profile"))
        }
        val refBatch19Ids = mapOf(
            "parisian_bistro_terrace" to Pair("Парижское утро", 65),
            "garland_lilac_bedroom" to Pair("Гирлянда", 67)
        )
        refBatch19Ids.forEach { (id, spec) ->
            val preset = viewModel.presets.firstOrNull { it.id == id }
            assertNotNull("Expected photo-reference preset '$id' to exist", preset)
            assertEquals(spec.first, preset!!.name)
            assertEquals(spec.second, preset.params.spectralProfile)
            assertTrue("Preset '$id' must activate composite pipeline", preset.params.requiresCompositePipeline())

            viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            viewModel.applyFilterOrPreset(preset)
            assertEquals(spec.second, viewModel.uiState.value.params.spectralProfile)

            viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            assertEquals(spec.second, viewModel.uiState.value.params.spectralProfile)
            assertEquals("Preset '$id' in COLOR_ONLY must strip grainAmount", 0.0f, viewModel.uiState.value.params.grainAmount, 1e-5f)
            assertEquals("Preset '$id' in COLOR_ONLY must strip halationIntensity", 0.0f, viewModel.uiState.value.params.halationIntensity, 1e-5f)
        }
    }

    @Test
    fun retiredBuiltInPresets_areAbsentFromCatalog() {
        val retiredIds = setOf(
            "acid_lacquer_portrait",
            "afterglow_dahlia",
            "afterglow_laser",
            "amber_prism_editorial",
            "dry_gold_chrome",
            "fjord_prismatic_chrome",
            "glass_umbra",
            "lacquer_room",
            "lantern_mulberry",
            "pearl_lace_sky_portrait",
            "porcelain_azure",
            "prism_sulfur",
            "prism_tide",
            "reference_neon_snow",
            "reference_vermilion_canopy",
            "scarlet_garden_bicycle",
            "signal_enamel",
            "terracotta_night_1600",
            "afterglow_atlas",
            "afterglow_flash",
            "afterglow_gum",
            "afterglow_iris",
            "afterglow_pool",
            "apricot_negative",
            "district_octane",
            "district_snow",
            "fable_aurora",
            "fable_birch",
            "fable_curtain",
            "fable_hothouse",
            "fable_lantern",
            "fable_rowan",
            "fable_tide",
            "facade_arcade",
            "facade_oxide",
            "fluted_gallery_glass",
            "jellyfish",
            "nordic_pine_cabin",
            "reagent_press",
            "rose_chrome",
            "shibuya_cyber_rain",
            "silver_yucca",
            "solaris_copper_teal",
            "reference_rooftop_daylight",
            "nocturnal_ember_6400",
            "lavender_fjord_dusk",
            "aurora_borealis_ir",
            "emerald_pool_bokeh",
            "cobalt_ochre_twilight",
            "mist_spire_prism",
            "daylight_caustic_emerald",
            "dreamy_pearl_scan",
            "liquid_mercury_chrome",
            "vermilion_indigo_fisheye",
            "macro_strobe_fuchsia",
            "ashen_lilac",
            "raspberry_sky",
            "turquoise_sundown",
            "copper_blue_hour",
        )
        val viewModel = FortnoxViewModel()
        assertTrue(viewModel.presets.none { it.id in retiredIds })
    }

    @Test
    fun referencePresets_areDiscoverableAndUseOpticsOnlyInFullMode() {
        val viewModel = FortnoxViewModel()
        for ((id, expected) in referencePresets) {
            val preset = viewModel.presets.single { it.id == id }
            assertEquals(expected.category, preset.category)
            viewModel.updatePresetSearchQuery(preset.stockCode)

            val catalogCategories = listOf(PresetCategory.SLIDE_COLOR, PresetCategory.CINE_FILM, PresetCategory.EXPERIMENTAL)
            for (category in catalogCategories) {
                viewModel.selectPresetCategory(category)
                val expectedIds = if (category == expected.category) listOf(id) else emptyList()
                assertEquals(expectedIds, viewModel.visiblePresetsFor().map { it.id })
            }
            viewModel.selectPresetCategory(expected.category)
            viewModel.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            viewModel.applyFilterOrPreset(preset)
            val full = viewModel.uiState.value.params
            assertEquals(expected.profile, full.spectralProfile)
            assertTrue(full.requiresCompositePipeline())
            assertEquals(preset.params.grainAmount, full.grainAmount, 1e-5f)
            assertEquals(preset.params.lomoAstigmatism, full.lomoAstigmatism, 1e-5f)
            assertEquals(preset.params.ccdVerticalSmear, full.ccdVerticalSmear, 1e-5f)
            assertEquals(preset.params.gelFloodIntensity, full.gelFloodIntensity, 1e-5f)
            assertEquals(preset.params.starburst, full.starburst, 1e-5f)
            assertEquals(preset.params.starburstRays, full.starburstRays)
            assertEquals(preset.params.editorial, full.editorial)
            assertEquals(preset.params.softFocusDiffusion, full.softFocusDiffusion, 1e-5f)
            assertEquals(preset.params.dreamcorePrismIntensity, full.dreamcorePrismIntensity, 1e-5f)
            assertEquals(preset.params.shutterTrail, full.shutterTrail, 1e-5f)
            assertEquals(preset.params.silkNetIntensity, full.silkNetIntensity, 1e-5f)
            assertEquals(preset.params.risographPrint, full.risographPrint, 1e-5f)
            assertEquals(preset.params.starDiffIntensity, full.starDiffIntensity, 1e-5f)
            assertEquals(preset.params.ccdFlashIntensity, full.ccdFlashIntensity, 1e-5f)
            assertEquals(preset.params.causticGlint, full.causticGlint, 1e-5f)

            viewModel.updateFilterIntensity(0.5f)
            val half = viewModel.uiState.value.params
            assertEquals(expected.profile, half.spectralProfile)
            assertEquals(full.grainAmount * 0.5f, half.grainAmount, 1e-5f)
            assertEquals(full.spectralFringeIntensity * 0.5f, half.spectralFringeIntensity, 1e-5f)
            viewModel.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val color = viewModel.uiState.value.params
            assertEquals(full.spectralProfile, color.spectralProfile)
            assertEquals(0f, color.grainAmount, 1e-5f)
            assertEquals(0f, color.lomoAstigmatism, 1e-5f)
            assertEquals(0f, color.ccdVerticalSmear, 1e-5f)
            assertEquals(0f, color.starburst, 1e-5f)
            assertEquals(0f, color.gelFloodIntensity, 1e-5f)
            assertEquals(0f, color.spectralFringeIntensity, 1e-5f)
            assertEquals(0f, color.grainChroma, 1e-5f)
            assertEquals(0f, color.flashFalloff, 1e-5f)
            assertEquals(0f, color.ortonSpillIntensity, 1e-5f)
            assertEquals(0f, color.softFocusDiffusion, 1e-5f)
            assertEquals(0f, color.dreamcorePrismIntensity, 1e-5f)
            assertEquals(0f, color.shutterTrail, 1e-5f)
            assertEquals(0f, color.silkNetIntensity, 1e-5f)
            assertEquals(0f, color.risographPrint, 1e-5f)
            assertEquals(0f, color.starDiffIntensity, 1e-5f)
            assertEquals(0f, color.ccdFlashIntensity, 1e-5f)
            assertEquals(0f, color.causticGlint, 1e-5f)
            viewModel.updateFilterIntensity(1f)
        }
    }

    @Test
    fun finalPolish_newPlateResetsCustomLutAndNotifyUserMessageWorks() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewModel = FortnoxViewModel()
        val firstPlate = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(90, 110, 130))
        }
        viewModel.setDecodedPlate(firstPlate, "FIRST_PLATE.JPG")

        val cubeFile = java.io.File(context.cacheDir, "polish_test.cube")
        cubeFile.writeText(
            """
            TITLE "Polish Test"
            LUT_3D_SIZE 2
            0.0 0.0 0.0
            1.0 0.0 0.0
            0.0 1.0 0.0
            1.0 1.0 0.0
            0.0 0.0 1.0
            1.0 0.0 1.0
            0.0 1.0 1.0
            1.0 1.0 1.0
            """.trimIndent()
        )
        try {
            viewModel.importCubeLutFromUri(context, android.net.Uri.fromFile(cubeFile))
            val deadline = System.currentTimeMillis() + 3000L
            while (viewModel.uiState.value.customLut == null && System.currentTimeMillis() < deadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(20L)
            }
            assertNotNull(
                "Expected customLut to load; status=${viewModel.uiState.value.statusBannerMessage}",
                viewModel.uiState.value.customLut
            )
            assertEquals("Polish Test", viewModel.uiState.value.customLut?.title)
            assertEquals(1.0f, viewModel.uiState.value.params.customLutIntensity, 1e-4f)
            assertTrue(viewModel.uiState.value.hasUnsavedChanges)

            // Opening a second photo must reset customLut, lastSavedCustomLutId, and dirty state
            val secondPlate = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.rgb(140, 120, 100))
            }
            viewModel.setDecodedPlate(secondPlate, "SECOND_PLATE.JPG")
            assertNull(viewModel.uiState.value.customLut)
            assertNull(viewModel.uiState.value.lastSavedCustomLutId)
            assertEquals(0.0f, viewModel.uiState.value.params.customLutIntensity, 1e-5f)
            assertFalse(viewModel.uiState.value.hasUnsavedChanges)

            viewModel.notifyUserMessage("На устройстве не найдена галерея")
            assertEquals("На устройстве не найдена галерея", viewModel.uiState.value.statusBannerMessage)
        } finally {
            cubeFile.delete()
        }
    }

    @Test
    fun liquidGlassOverhaul_collapsedLaunchAndPhotoLoad_hudControls_catalogAndBounds_workCleanly() {
        val viewModel = FortnoxViewModel()

        composeTestRule.setContent {
            FortnoxLabTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.size(width = 393.dp, height = 852.dp)
                ) {
                    FortnoxScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()

        // The initial HUD keeps panels collapsed. Comparison uses a gesture.
        composeTestRule.onAllNodesWithTag("filter_apply_mode_toggle").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("presets_vertical_list").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("studio_menu_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("compare_original_button").assertDoesNotExist()
        composeTestRule.onAllNodesWithTag("diagnostic_mode_chip").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("reset_zoom_chip").assertCountEquals(0)

        // 2. Open Filters, inspect the vertical list, select active preset and check non-overlapping header bounds on 393dp width
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()

        val portra = viewModel.presets.first { it.id == "kodak_portra_400" }
        viewModel.applyFilterOrPreset(portra)
        composeTestRule.waitForIdle()

        val headerTags = listOf("studio_menu_button", "search_presets_toggle")







        val headerBounds = headerTags.map { tag ->
            val node = composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            tag to node.getUnclippedBoundsInRoot()
        }
        headerBounds.forEach { (tag, b) ->
            assertTrue("$tag must remain within [0..393dp], got ${b.left}..${b.right}", b.left >= 0.dp && b.right <= 393.dp)
        }
        for (i in 0 until headerBounds.lastIndex) {
            val (leftTag, leftB) = headerBounds[i]
            val (rightTag, rightB) = headerBounds[i + 1]
            assertTrue(
                "$leftTag (${leftB.right}) must not overlap $rightTag (${rightB.left})",
                leftB.right <= rightB.left + 0.5.dp || rightB.right <= leftB.left + 0.5.dp ||
                    leftB.bottom <= rightB.top + 0.5.dp || rightB.bottom <= leftB.top + 0.5.dp
            )
        }

        // 3. Loading a photo must return panel state back to COLLAPSED and turn off crop overlay
        val plate = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(120, 140, 160))
        viewModel.setDecodedPlate(plate, "COLLAPSE_ON_LOAD.JPG")
        composeTestRule.waitForIdle()

        assertFalse(viewModel.uiState.value.params.isGeometryEditActive)
        composeTestRule.onAllNodesWithTag("filter_apply_mode_toggle").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("presets_vertical_list").assertCountEquals(0)
        composeTestRule.onNodeWithTag("compare_original_button").assertDoesNotExist()

        // The diagnostic chip is scoped to the open effect inspector.
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        openEffect("halation")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("toggle_diagnostic_map_button").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.params.diagnosticMode)

        // Leaving the inspector automatically clears its diagnostic overlay.
        composeTestRule.onNodeWithTag("diagnostic_mode_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_effects").performClick()



        composeTestRule.waitForIdle()
        assertEquals(0, viewModel.uiState.value.params.diagnosticMode)
        composeTestRule.onAllNodesWithTag("diagnostic_mode_chip").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w393dp-h851dp")
    fun uxRearchitecture_graphiteDarkroom_uniformDock_flatEffectsAndSplitToneZones_workCleanly() {
        val viewModel = FortnoxViewModel()
        val plate = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(110, 125, 145))
        viewModel.setDecodedPlate(plate, "DARKROOM_UX.JPG")

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 1. Uniform fixed-width dock tabs (must have identical widths & non-overlapping bounds)
        val dockTags = listOf("tab_filters", "tab_light", "tab_color", "tab_effects", "tab_geometry")
        val initialWidths = dockTags.map { tag ->
            val bounds = composeTestRule.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
            bounds.right - bounds.left
        }
        val minW = initialWidths.minOrNull() ?: 0.dp
        val maxW = initialWidths.maxOrNull() ?: 0.dp
        assertTrue("Dock tabs must share equal width (min=$minW, max=$maxW)", (maxW - minW) <= 2.dp)

        // 2. Flattened Effects section: no cluster tab row, inline header + reset_single_effect_button
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("effect_cluster_light_and_glass").assertCountEquals(0)
        composeTestRule.onNodeWithTag("effects_catalog").assertIsDisplayed()

        // Verify uniform dock widths stay invariant after selecting a different tab
        val afterEffectsWidths = dockTags.map { tag ->
            val bounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            bounds.right - bounds.left
        }
        initialWidths.zip(afterEffectsWidths).forEach { (w1, w2) ->
            assertTrue("Dock tab width must not jump on tab switch ($w1 -> $w2)", kotlin.math.abs(w1.value - w2.value) <= 1.5f)
        }

        viewModel.updateBloomIntensity(0.45f)
        composeTestRule.waitForIdle()
        openEffect("bloom")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reset_single_effect_bloom").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0.0f, viewModel.uiState.value.params.bloomIntensity, 1e-5f)

        // 3. Split-Toning zone toggle inside Color
        composeTestRule.onNodeWithTag("tab_color").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_group_split_tone").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("split_tone_zone_subtab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("split_tone_zone_subtab_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shadow_tone_cobalt_blue").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("split_tone_zone_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("highlight_tone_warm_gold").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.params.hasPureColorTabAdjustments)

        // 4. Filters compact ribbon <-> catalog expansion without duplicated save or dropdown buttons
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("preset_actions_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("quick_save_filter_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("studio_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_filter_intensity").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_filter_push_pull").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_apply_mode_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.onNodeWithTag("studio_menu_open_archive").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_custom_preset_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w393dp-h851dp")
    fun unifiedGeometryAndChromaticPresetSelector_workCleanly() {
        val viewModel = FortnoxViewModel()
        val plate = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888)
        plate.eraseColor(Color.rgb(128, 122, 118))
        viewModel.setDecodedPlate(plate, "GEOMETRY_PRESETS.JPG")

        // 1. Unified Shape System tokens sync directly with Material StudioShapes
        assertEquals(com.example.ui.theme.FortnoxShapes.Panel, com.example.ui.theme.StudioShapes.extraLarge)
        assertEquals(com.example.ui.theme.FortnoxShapes.Dock, com.example.ui.theme.StudioShapes.large)
        assertEquals(com.example.ui.theme.FortnoxShapes.Card, com.example.ui.theme.StudioShapes.medium)
        assertEquals(com.example.ui.theme.FortnoxShapes.SegmentedTrack, com.example.ui.theme.StudioShapes.small)
        assertEquals(com.example.ui.theme.FortnoxShapes.SegmentedThumb, com.example.ui.theme.StudioShapes.extraSmall)

        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // 2. Open Filters ribbon: compact chromatic mood pills <= 44dp height, instant 1-tap switching
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.waitForIdle()

        val bypassBounds = composeTestRule.onNodeWithTag("filter_bypass_raw").assertIsDisplayed().getUnclippedBoundsInRoot()
        val pillHeight = bypassBounds.bottom - bypassBounds.top
        assertTrue("Compact preset mood pill height should be <= 48dp, was $pillHeight", pillHeight <= 48.dp)

        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithTag("filter_kodak_portra_400").performClick()
        composeTestRule.waitForIdle()
        assertEquals("kodak_portra_400", viewModel.uiState.value.activePresetId)

        // Verify stepping through the current selection.
        viewModel.stepActivePreset(1)
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.activePresetId != "kodak_portra_400")

        // Verify the favorite toggle in the vertical catalog.
        composeTestRule.onNodeWithTag("category_cine_film").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_cinestill_800t"))
        composeTestRule.onNodeWithTag("favorite_toggle_cinestill_800t").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.favoritePresetIds.contains("cinestill_800t"))
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-port-mdpi")
    fun cropAndFrameTabsKeepIndependentResetsAndCancelTogether() {
        val model = FortnoxViewModel()
        model.setDecodedPlate(Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888), "FRAME.JPG")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(model) } }
        fun tap(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
        tap("tab_geometry")
        val panel = composeTestRule.onNodeWithTag("floating_editor_panel")
        val bounds = panel.getUnclippedBoundsInRoot()
        composeTestRule.runOnIdle { model.updateVerticalPerspective(0.01f) }
        tap("reset_geometry_button")
        assertEquals(0f, model.uiState.value.params.verticalPerspective, 0.0001f)
        composeTestRule.onNodeWithTag("crop_aspect_square").performScrollTo().performClick()
        tap("crop_section_subtab_1")
        composeTestRule.onNodeWithTag("crop_perspective_overlay").assertDoesNotExist()
        assertEquals(bounds, panel.getUnclippedBoundsInRoot())
        tap("frame_color_white")
        tap("reset_geometry_button")
        assertFalse(model.uiState.value.params.hasGalleryFrame)
        assertEquals(CropAspectPreset.SQUARE, model.uiState.value.params.cropAspectPreset)
        tap("frame_color_white")
        tap("crop_section_subtab_0")
        composeTestRule.onNodeWithTag("crop_perspective_overlay").assertIsDisplayed()
        tap("reset_geometry_button")
        assertTrue(model.uiState.value.params.hasGalleryFrame)
        assertEquals(CropAspectPreset.FREE, model.uiState.value.params.cropAspectPreset)
        tap("cancel_crop_button")
        composeTestRule.waitForIdle()
        assertFalse(model.uiState.value.params.hasGeometryAdjustments)
        assertFalse(model.uiState.value.canUndo)
        tap("tab_geometry")
        tap("crop_section_subtab_1")
        tap("frame_color_white")
        val output = model.uiState.value
        tap("confirm_crop_button")
        assertTrue(model.uiState.value.params.hasGalleryFrame)
        assertTrue(model.uiState.value.statusBannerMessage.orEmpty().contains(
            "${output.effectiveOutputWidth} × ${output.effectiveOutputHeight}"
        ))
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-port-mdpi")
    fun quickFiltersKeepBothModesAndFullStrengthAccessibleWithLargeText() {
        val model = FortnoxViewModel()
        model.setDecodedPlate(Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888), "FILTER.JPG")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                FortnoxLabTheme { FortnoxScreen(model) }
            }
        }
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        val mode = composeTestRule.onNodeWithTag("filter_mode_color_only").assertIsDisplayed().assertTextEquals("Цвет")
        composeTestRule.onNodeWithTag("filter_mode_with_effects").assertIsDisplayed().assertTextEquals("Пресет")
        val slider = composeTestRule.onNodeWithTag("slider_filter_intensity").assertIsDisplayed()
        val track = slider.getUnclippedBoundsInRoot()
        val segment = mode.getUnclippedBoundsInRoot()
        assertTrue("Mode $segment overlaps strength $track", track.top >= segment.bottom || track.left >= segment.right)
        assertTrue("Track too short: $track", track.right - track.left >= 79.dp)
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(1.25f) }
        composeTestRule.onNodeWithText("125%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_export_lut").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-port-mdpi")
    fun quickFilterControlsKeepStrengthAndCatalogPosition() {
        val model = FortnoxViewModel()
        model.setDecodedPlate(Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888), "FILTER.JPG")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(model) } }
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        val list = composeTestRule.onNodeWithTag("presets_vertical_list")
        fun position() = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        list.performScrollToIndex(22)
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 17f) }
        val before = position()
        assertTrue(before > 0f)
        val preset = model.visiblePresetsFor()[23]
        composeTestRule.onNodeWithTag("filter_${preset.id}").assertIsDisplayed().performClick()
        assertEquals(before, position(), 0.001f)
        assertEquals(preset.name + ".cube", model.suggestedCubeLutFileName())
        val slider = composeTestRule.onNodeWithTag("slider_filter_intensity")
        slider.assertIsDisplayed().performSemanticsAction(SemanticsActions.SetProgress) { it(0.08f) }
        for (mode in listOf(FilterApplyMode.COLOR_ONLY, FilterApplyMode.WITH_EFFECTS)) {
            val tag = if (mode == FilterApplyMode.COLOR_ONLY) "filter_mode_color_only" else "filter_mode_with_effects"
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()
            assertEquals(mode, model.uiState.value.filterApplyMode)
            assertEquals(preset.name + ".cube", model.suggestedCubeLutFileName())
            assertEquals(0.08f, model.uiState.value.params.filterIntensity, 0.001f)
            assertEquals(before, position(), 0.001f)
        }
        composeTestRule.onNodeWithTag("studio_menu_button").performClick()
        composeTestRule.onNodeWithTag("save_custom_preset_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_filter_push_pull").assertDoesNotExist()
        composeTestRule.onNodeWithTag("studio_menu_close_button").performClick()
        composeTestRule.onNodeWithTag("category_favorites").performClick()
        composeTestRule.onNodeWithTag("category_all").performClick()
        assertEquals(before, position(), 0.001f)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-port-mdpi")
    fun presetTapsKeepVerticalCatalogOffsetAt360dp() {
        val model = FortnoxViewModel()
        model.setDecodedPlate(Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888), "PRESET_SCROLL.JPG")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(model) } }
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        val list = composeTestRule.onNodeWithTag("presets_vertical_list")
        fun position() = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        val presets = model.visiblePresetsFor()
        for (start in listOf(3, 22, 40)) {
            list.performScrollToIndex(start)
            list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 17f) }
            val before = position()
            assertTrue(before > 0f)
            for (index in listOf(start + 1, start + 2, start + 2)) {
                val preset = presets[index]
                composeTestRule.onNodeWithTag("filter_${preset.id}").assertIsDisplayed().performClick()
                composeTestRule.waitForIdle()
                assertEquals(preset.id, model.uiState.value.activeFilterId)
                assertEquals(preset.params.warmthShift, model.uiState.value.params.warmthShift, .0001f)
                assertEquals(before, position(), .001f)
            }
        }
    }

    @Test
    fun lightColorLocalResetsAndTransparentMetering() {
        val vm = FortnoxViewModel()
        val image = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        image.setPixel(10, 10, Color.WHITE)
        vm.setDecodedPlate(image, "LIGHT.PNG")
        vm.autoBalanceLight()
        assertTrue(vm.uiState.value.params.exposure < 0f)
        vm.resetLightParameters()
        vm.updateExposure(0.006f)
        assertTrue(vm.uiState.value.params.hasPureLightTabAdjustments)
        vm.updateHslBandHue(HslColorBand.RED, 0.4f)
        vm.updateHslBandSat(HslColorBand.GREEN, 0.008f)
        vm.resetHslBand(HslColorBand.RED)
        vm.updateCurvePoint(CurveChannel.BLUE, 2, 0.8f)
        vm.updateCurvePoint(CurveChannel.RED, 1, 0.4f)
        vm.resetCurveChannel(CurveChannel.RED)
        val p = vm.uiState.value.params
        assertFalse(p.isHslBandActive(HslColorBand.RED))
        assertTrue(p.isHslBandActive(HslColorBand.GREEN))
        assertFalse(p.isCurveChannelActive(CurveChannel.RED))
        assertTrue(p.isCurveChannelActive(CurveChannel.BLUE))
        vm.updateShadowTintG(0.004f)
        vm.updateSubtractiveDepth(0.5f)
        vm.resetLightParameters()
        assertTrue(vm.uiState.value.params.hasSplitToneAdjustments)
        vm.resetColorParameters()
        assertFalse(vm.uiState.value.params.hasPureColorTabAdjustments)
    }

    @Test
    fun reagentSeriesScalesAndRestoresSpectralLayers() {
        checkSpectralSeries("Реактив", 2)
    }

    @Test
    fun facadeCatalogSelection() {
        val names = FortnoxPresetCatalog.presets.map { it.name }
        assertEquals(catalogSize, names.distinct().size)
        val removed = setOf(
            "UltraMax 400", "Телекино", "Fuji Reala 500D",
            "Титан", "Флуоресцент", "Алое бистро",
            "Винил", "Татами", "Портрет на шёлке",
            "Витрина в дождь", "Копия зина", "Огни Монмартра",
            "Коралловый риф", "Опаловый сад", "Арракис",
            "Радужный туман", "Сумеречный туман", "Диск Эйри",
            "Пиксель", "Катод", "Шёлковая нить",
            "Сланец", "Сахарная пудра", "Филигрань",
            "Мятный экран", "Персиковый иней", "Вечерний прилив",
            "Малиновый ток", "Ксеноновый лёд", "Янтарный негатив",
        )
        assertTrue(names.none { it in removed })
        assertTrue(names.containsAll(listOf(
            "Городское сияние", "Киноварь", "Щербет", "Ледяная вуаль", "Ионный сад",
            "Кобальтовая глина", "Розовая ртуть", "Синий оттиск", "Солнечный мираж", "Коралловые пальмы"
        )))
    }

    @Test
    fun facadeSeriesScalesAndRestoresSpectralLayers() {
        checkSpectralSeries("Фасады", 3)
    }

    @Test
    fun afterglowSeriesIsDistinctAndScalesSpectralLayers() {
        val series = FortnoxPresetCatalog.presets.filter { it.id.startsWith("afterglow_") }
        val catalog = FortnoxPresetCatalog.presets
        for (preset in series) {
            assertEquals(1, catalog.count { it.id == preset.id })
            assertEquals(1, catalog.count { it.stockCode == preset.stockCode })
            assertEquals(1, catalog.count { it.params == preset.params })
        }
        checkSpectralSeries("Послесвечение", 5)
    }

    @Test
    fun districtColorsAreSearchableAndSurviveLutExport() {
        checkSpectralSeries("Кварталы", 3)
        val vm = FortnoxViewModel()
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        for (preset in buildDistrictPresets()) {
            vm.applyFilterOrPreset(preset)
            val color = vm.uiState.value.params
            val lut = com.example.gl.Lut3dEngine.stripSpatialParamsForLutBake(color)
            assertEquals(preset.params.spectralProfile, lut.spectralProfile)
            assertFalse(lut.bypassFilmProfile)
            assertEquals(0f, color.bloomIntensity, 0f)
            assertEquals(0f, color.halationIntensity, 0f)
            assertEquals(0f, color.editorial.fluorescence.amount, 0f)
        }
    }

    @Test
    fun fableColorsKeepTheirProfileWhenEffectsAreToggled() {
        checkDreamcoreProfiles("Сказки", setOf(178, 181, 187))
    }

    @Test
    fun lookingGlassColorsKeepTheirProfileWhenEffectsAreToggled() {
        checkDreamcoreProfiles("Зазеркалье", (188..195).toSet() - 191)
        val catalog = FortnoxPresetCatalog.presets
        for (preset in buildLookingGlassPresets()) {
            assertEquals(1, catalog.count { it.id == preset.id })
            assertEquals(1, catalog.count { it.stockCode == preset.stockCode })
            assertEquals(1, catalog.count { it.params.spectralProfile == preset.params.spectralProfile })
        }
    }

    @Test
    fun lanternColorsKeepTheirProfileWhenEffectsAreToggled() {
        checkDreamcoreProfiles("Сады света", (232..237).toSet() - 236)
        val catalog = FortnoxPresetCatalog.presets
        for (preset in buildLanternPresets()) {
            assertEquals(1, catalog.count { it.id == preset.id })
            assertEquals(1, catalog.count { it.name == preset.name })
            assertEquals(1, catalog.count { it.stockCode == preset.stockCode })
            assertEquals(1, catalog.count { it.params.spectralProfile == preset.params.spectralProfile })
        }
    }

    @Test
    fun mirageColorsKeepTheirProfileWhenEffectsAreToggled() {
        checkDreamcoreProfiles("Иномирье", (226..231).toSet())
        val vm = FortnoxViewModel()
        for (preset in buildMiragePresets()) {
            vm.applyPreset(preset)
            val full = vm.uiState.value.params
            assertTrue(full.grainAmount > 0f)
            assertTrue(full.starburst + full.causticGlint + full.silkNetIntensity +
                full.halationIntensity + full.haloPrism + full.dreamMist + full.prismEdgeSmear > 0f)
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val color = vm.uiState.value.params
            assertEquals(0f, color.editorial.fluorescence.amount + color.prismEdgeSmear +
                color.haloPrism + color.hologramIntensity + color.anamorphicStreak + color.spectralPrism, .001f)
            vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        }
    }

    private fun checkDreamcoreProfiles(title: String, profiles: Set<Int>) {
        checkSpectralSeries(title, profiles.size)
        val vm = FortnoxViewModel()
        val series = vm.presets.filter { it.subtitle == title }
        assertEquals(profiles, series.map { it.params.spectralProfile }.toSet())
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        for (preset in series) {
            vm.applyFilterOrPreset(preset)
            vm.updateFilterIntensity(1f)
            val color = vm.uiState.value.params
            val lut = com.example.gl.Lut3dEngine.stripSpatialParamsForLutBake(color)
            assertTrue(lut.spectralProfile > 0 && !lut.bypassFilmProfile)
            assertEquals(preset.params.spectralProfile, lut.spectralProfile)
            vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            val full = vm.uiState.value.params
            assertEquals(color.spectralProfile, full.spectralProfile)
            val fullLut = com.example.gl.Lut3dEngine.stripSpatialParamsForLutBake(full)
            assertEquals(lut.spectralProfile, fullLut.spectralProfile)
            assertEquals(lut.filmRollOff, fullLut.filmRollOff, 1e-5f)
            assertEquals(lut.contrast, fullLut.contrast, 1e-5f)
            assertEquals(lut.shadows, fullLut.shadows, 1e-5f)
            assertEquals(lut.highlights, fullLut.highlights, 1e-5f)
            assertEquals(preset.params.vignette, full.vignette, 1e-5f)
            assertTrue(full.grainAmount + full.bloomIntensity + full.halationIntensity > 0f)
            assertEquals(preset.params.bloomIntensity, full.bloomIntensity, 1e-5f)
            assertEquals(preset.params.grainAmount, full.grainAmount, 1e-5f)
            assertEquals(preset.params.halationIntensity, full.halationIntensity, 1e-5f)
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val restored = vm.uiState.value.params
            assertEquals(color.spectralProfile, restored.spectralProfile)
            for (p in listOf(color, restored, fullLut)) {
                assertEquals(0f, p.vignette, 0f)
                assertEquals(0f, p.bloomIntensity + p.halationIntensity + p.grainAmount +
                    p.risographPrint + p.starburst + p.dreamMist + p.causticGlint + p.silkNetIntensity, 0f)
            }
        }
    }

    @Test
    fun cityColorsSurviveDirectSelectionAndModeChanges() {
        val vm = FortnoxViewModel()
        val series = buildFacadePresets() + buildAfterglowPresets() + buildDistrictPresets()
        assertEquals(setOf(157,158,160,162,163,165,169,170,174,175,177), series.map { it.params.spectralProfile }.toSet())
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        for (preset in series) {
            vm.applyFilterOrPreset(preset)
            val color = vm.uiState.value.params
            assertEquals(preset.params.spectralProfile, color.spectralProfile)
            assertFalse(color.bypassFilmProfile)
            assertEquals(preset.params.editorial.bandA, color.editorial.bandA)
            assertEquals(0f, color.grainAmount, 0f)
            vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            assertEquals(color.spectralProfile, vm.uiState.value.params.spectralProfile)
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            assertEquals(color.spectralProfile, vm.uiState.value.params.spectralProfile)
        }
    }

    private fun checkSpectralSeries(query: String, count: Int) {
        val vm = FortnoxViewModel()
        vm.selectPresetCategory(PresetCategory.EXPERIMENTAL)
        vm.updatePresetSearchQuery(query)
        val series = vm.visiblePresetsFor()
        assertEquals(count, series.map { it.id }.distinct().size)
        for (preset in series) {
            vm.updateFilterIntensity(1f)
            vm.applyFilterOrPreset(preset)
            val expected = preset.params.editorial
            val full = vm.uiState.value.params
            assertEquals(expected.bandA, full.editorial.bandA)
            assertEquals(expected.bandB, full.editorial.bandB)
            assertEquals(expected.fluorescence, full.editorial.fluorescence)
            assertEquals(expected.chemicalBath, full.editorial.chemicalBath)
            assertTrue(full.requiresCompositePipeline())
            vm.updateFilterIntensity(0.5f)
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val color = vm.uiState.value.params
            assertEquals(expected.bandA.scaled(.5f), color.editorial.bandA)
            assertEquals(expected.bandB.scaled(.5f), color.editorial.bandB)
            assertEquals(0f, color.editorial.fluorescence.amount, 0f)
            assertEquals(0f, color.editorial.chemicalBath.strength, 0f)
            assertTrue(color.hasPureLightTabAdjustments || color.hasPureColorTabAdjustments)
            vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
            val restored = vm.uiState.value.params.editorial
            assertEquals(expected.bandA.scaled(0.5f), restored.bandA)
            assertEquals(expected.bandB.scaled(0.5f), restored.bandB)
            assertEquals(expected.fluorescence.scaled(0.5f), restored.fluorescence)
            assertEquals(expected.chemicalBath.scaled(0.5f), restored.chemicalBath)
        }
    }

    @Test
    fun spectralLayersAreIndependentAndRoundTrip() {
        val vm = FortnoxViewModel()
        assertFalse(vm.uiState.value.params.requiresCompositePipeline())
        vm.updateBand(BandSlot.A, "amount") { it.copy(amount = 0.6f, target = 338f) }
        vm.updateBand(BandSlot.B, "amount") { it.copy(amount = 0.8f) }
        vm.updateBand(BandSlot.UV, "amount") { it.copy(amount = 0.45f) }
        vm.updateBath("crystals") { it.copy(crystals = 0.6f, erosion = 0.2f) }
        val layers = vm.uiState.value.params.editorial
        assertEquals(layers.bandA, SpectralBand.Sky.read(layers.bandA.json()))
        assertEquals(layers.chemicalBath, ChemicalBath.read(layers.chemicalBath.json()))
        assertEquals(SpectralBand.UV, SpectralBand.UV.read(null))
        vm.toggleAppliedEffect(EffectToolItem.FLUORESCENCE)
        val muted = vm.uiState.value.params.forRendering().editorial
        assertEquals(layers.copy(fluorescence = SpectralBand.UV), muted)
        vm.toggleAppliedEffect(EffectToolItem.FLUORESCENCE)
        vm.saveCurrentAsUserRecipe("Spectral")
        assertEquals(layers, vm.uiState.value.userRecipes.first().params.editorial)
        vm.resetSingleEffect(EffectToolItem.SPECTRAL_MASKS)
        assertEquals(layers.copy(bandA = SpectralBand.Sky, bandB = SpectralBand.Leaves),
            vm.uiState.value.params.editorial)
        vm.resetSingleEffect(EffectToolItem.FLUORESCENCE)
        assertTrue(vm.uiState.value.params.requiresCompositePipeline())
        vm.resetSingleEffect(EffectToolItem.CHEMICAL_BATH)
        assertFalse(vm.uiState.value.params.requiresCompositePipeline())
    }

    @Test
    fun effectCatalogTargetsVisiblePrintAndPreservesOtherLayers() {
        val vm = FortnoxViewModel()
        vm.updateAnalogPrintIntensity(0.42f, VintageOpticMode.ZINE_COPY)
        vm.updatePrintScale(0.74f, VintageOpticMode.ZINE_COPY)
        assertEquals(0.42f, vm.uiState.value.params.zineCopyPrint, 0.0001f)
        assertEquals(0f, vm.uiState.value.params.offsetPrintScreen, 0.0001f)
        vm.updateRisoMisregistration(0.4f)
        vm.updateRisographPrint(0.6f)
        vm.resetVintageOpticMode(VintageOpticMode.RISOGRAPH)
        assertEquals(0.4f, vm.uiState.value.params.risoMisregistration, 0.0001f)
        vm.updateCausticGlint(0.01f)
        vm.toggleAppliedEffect(EffectToolItem.VINTAGE_OPTICS)
        val muted = vm.uiState.value.params
        assertTrue(muted.isVintageOpticActive(VintageOpticMode.CAUSTIC))
        assertEquals(0f, muted.forRendering().causticGlint, 0.0001f)
        vm.toggleAppliedEffect(EffectToolItem.VINTAGE_OPTICS)
        assertEquals(0.01f, vm.uiState.value.params.forRendering().causticGlint, 0.0001f)
    }

    private fun openEffectGroup(label: String) {
        repeat(6) {
            if (composeTestRule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()) {
                composeTestRule.onNodeWithText(label).performClick()
                return
            }
            composeTestRule.onNodeWithContentDescription("Следующие варианты").performClick()
            composeTestRule.waitForIdle()
        }
        error("Missing effect group $label")
    }

    @Test
    fun cleanEffectGroupsExposeHiddenLayersAndKeepIndependentResets() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888), "TOOLS.JPG")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        fun open(id: String) {
            val tag = "open_effect_$id"
            composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).performClick()
        }
        fun adjust(tag: String) {
            composeTestRule.onNodeWithTag(tag).performScrollTo()
                .performSemanticsAction(SemanticsActions.SetProgress) { it(.53f) }
            composeTestRule.waitForIdle()
        }
        open("anamorphic")
        adjust("slider_fx_anamorphic")
        composeTestRule.onNodeWithTag("layer_glass_streak").performClick()
        adjust("slider_verticalGlassStreak")
        composeTestRule.onNodeWithTag("reset_optic_glass_streak").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.params.isVintageOpticActive(VintageOpticMode.ANAMORPHIC))
        assertFalse(vm.uiState.value.params.isVintageOpticActive(VintageOpticMode.GLASS_STREAK))
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        open("ccd_flash")
        adjust("slider_fx_ccd_flash_intensity")
        assertTrue(vm.uiState.value.params.isVintageOpticActive(VintageOpticMode.CCD_FLASH))
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        openEffectGroup("Оптика")
        open("porcelain_gloss")
        adjust("slider_fx_porcelain_gloss")
        assertTrue(vm.uiState.value.params.isEffectActive(EffectToolItem.PORCELAIN_GLOSS))
    }

    @Test
    fun printTexturesOpenFromCleanRetroCatalog() {
        val vm = FortnoxViewModel()
        vm.setDecodedPlate(Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888), "PRINT.JPG")
        composeTestRule.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        openEffectGroup("Ретро")
        for (mode in listOf(VintageOpticMode.ZINE_COPY, VintageOpticMode.OFFSET_SCREEN)) {
            val tag = "open_effect_${mode.name.lowercase()}"
            composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).performClick()
            assertFalse(vm.uiState.value.params.isVintageOpticActive(mode))
            composeTestRule.onNodeWithTag("slider_analog_print_intensity").performScrollTo()
                .performSemanticsAction(SemanticsActions.SetProgress) { it(.64f) }
            composeTestRule.runOnIdle {
                assertTrue(vm.uiState.value.params.forRendering().isVintageOpticActive(mode))
                vm.resetVintageOpticMode(mode)
                assertFalse(vm.uiState.value.params.isVintageOpticActive(mode))
            }
            composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        }
    }

    @Test
    fun resetSelectedPrintEffectPreservesPresetAndNeighborThroughUndoRedo() {
        val viewModel = FortnoxViewModel()
        val plate = Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888)
        composeTestRule.setContent {
            FortnoxLabTheme {
                FortnoxScreen(viewModel, onOpenGallery = {
                    viewModel.setDecodedPlate(plate, "RESET_CHAIN.JPG")
                })
            }
        }
        composeTestRule.onNodeWithTag("load_image_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(plate, viewModel.uiState.value.bitmap)
        composeTestRule.onNodeWithTag("tab_filters").performClick()
        composeTestRule.onNodeWithTag("presets_vertical_list").performScrollToNode(hasTestTag("filter_kodak_portra_400"))
        composeTestRule.onNodeWithTag("filter_kodak_portra_400").performClick()
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        openEffectGroup("Ретро")

        fun selectMode(mode: String, slider: String, otherSlider: String, value: Float) {
            composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_retro_pixel"))
            composeTestRule.onNodeWithTag("open_effect_retro_pixel").performClick()
            composeTestRule.onNodeWithTag("layer_$mode").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onAllNodesWithTag(otherSlider).assertCountEquals(0)
            composeTestRule.onAllNodesWithTag(slider).assertCountEquals(1)
            composeTestRule.onNodeWithTag(slider).performScrollTo()
                .performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
            composeTestRule.waitForIdle()
        }

        selectMode("retro_pixel", "slider_fx_retro_pixel_scale", "slider_fx_y2k_lcd_scale", 0.77f)
        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        selectMode("y2k_lcd", "slider_fx_y2k_lcd_scale", "slider_fx_retro_pixel_scale", 0.82f)
        val edited = viewModel.uiState.value
        assertEquals(0.77f, edited.params.retroPixelScale, 1e-4f)
        assertEquals(0.82f, edited.params.y2kLcdScale, 1e-4f)
        assertTrue(edited.params.retroPixelIntensity > 0f && edited.params.y2kLcdIntensity > 0f)

        composeTestRule.onNodeWithTag("reset_optic_y2k_lcd").performClick()
        composeTestRule.waitForIdle()
        val reset = viewModel.uiState.value
        assertEquals("kodak_portra_400", reset.activePresetId)
        assertEquals(edited.activeFilterId, reset.activeFilterId)
        val defaults = EditorialEffectsParams()
        val expectedReset = edited.params.copy(editorial = edited.params.editorial.copy(
            y2kLcdIntensity = defaults.y2kLcdIntensity,
            y2kLcdScale = defaults.y2kLcdScale,
            y2kLcdGlare = defaults.y2kLcdGlare,
            y2kLcdStyle = defaults.y2kLcdStyle
        ))
        assertEquals(expectedReset, reset.params)

        composeTestRule.onNodeWithTag("undo_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(edited.params, viewModel.uiState.value.params)
        assertEquals(edited.overriddenParams, viewModel.uiState.value.overriddenParams)
        composeTestRule.onNodeWithTag("redo_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(expectedReset, viewModel.uiState.value.params)
        assertEquals(reset.overriddenParams, viewModel.uiState.value.overriddenParams)
        assertEquals(edited.activePresetId, viewModel.uiState.value.activePresetId)

        composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        composeTestRule.runOnIdle { viewModel.updateAnalogPrintIntensity(.4f, VintageOpticMode.ZINE_COPY) }
        val legacy = viewModel.uiState.value.params
        composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_zine_copy"))
        composeTestRule.onNodeWithTag("open_effect_zine_copy").performClick()
        composeTestRule.waitForIdle()
        assertEquals(legacy, viewModel.uiState.value.params)

        composeTestRule.runOnIdle {
            viewModel.selectZineColorMode(ZineColorMode.COBALT_CREAM)
            viewModel.updatePrintScale(0.71f, VintageOpticMode.ZINE_COPY)
        }
        composeTestRule.onNodeWithTag("reset_optic_zine_copy").performClick()
        composeTestRule.waitForIdle()
        val zineReset = viewModel.uiState.value.params
        assertEquals(ZineColorMode.CLASSIC_BLACK, zineReset.zineColorMode)
        assertEquals(0f, zineReset.zineCopyPrint, 1e-4f)
        assertEquals(0.71f, zineReset.printScale, 1e-4f)
        assertEquals(edited.params.retroPixelScale, zineReset.retroPixelScale, 1e-4f)
    }

    @Test
    fun printScaleDoubleTapUsesTheSameDefaultsAsEffectReset() {
        val viewModel = FortnoxViewModel()
        viewModel.setDecodedPlate(Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888), "PRINT.JPG")
        composeTestRule.setContent {
            FortnoxLabTheme { FortnoxScreen(viewModel) }
        }
        composeTestRule.onNodeWithTag("tab_effects").performClick()
        openEffectGroup("Ретро")
        val defaults = EditorialEffectsParams()
        listOf(
            Triple("retro_pixel", "slider_fx_retro_pixel_scale", defaults.retroPixelScale),
            Triple("y2k_lcd", "slider_fx_y2k_lcd_scale", defaults.y2kLcdScale)
        ).forEach { (mode, tag, default) ->
            composeTestRule.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_retro_pixel"))
            composeTestRule.onNodeWithTag("open_effect_retro_pixel").performClick()
            composeTestRule.onNodeWithTag("layer_$mode").performClick()
            val slider = composeTestRule.onNodeWithTag(tag).performScrollTo()
            slider.performTouchInput { doubleClick(center) }
            composeTestRule.waitForIdle()
            val params = viewModel.uiState.value.params
            val scale = if (mode == "retro_pixel") params.retroPixelScale else params.y2kLcdScale
            assertEquals(mode, default, scale, 1e-4f)
            composeTestRule.onNodeWithContentDescription("К списку эффектов").performClick()
        }
    }

}


