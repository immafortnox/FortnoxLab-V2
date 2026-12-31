package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.FortnoxScreen
import com.example.ui.theme.FortnoxLabTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h880dp-port-mdpi")
class RapidSwitchTest {
    @Test fun producerCanSubmitWhileDriverIsBlockedAndObsoleteRequestNeverSwaps() {
        val lock = Any()
        val started = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        val seconds = java.util.concurrent.TimeUnit.SECONDS
        var revision = 1
        try {
            val driver = pool.submit<Boolean?> {
                com.example.gl.swapCurrent(lock, { revision == 1 }, true) {
                    started.countDown()
                    release.await(10, seconds)
                }
            }
            check(started.await(3, seconds))
            pool.submit { synchronized(lock) { repeat(100) { revision++ } } }.get(2, seconds)
            release.countDown()
            assertEquals(true, driver.get(3, seconds))
            val delivered = mutableListOf<Int>()
            for (id in 2..101) {
                com.example.gl.swapCurrent(lock, { revision == id }, true) { delivered.add(id) }
            }
            assertEquals(listOf(101), delivered)
        } finally {
            release.countDown()
            pool.shutdownNow()
        }
    }

    @Test fun rapidLookChangesPreserveFinalStrength() {
        val vm = FortnoxViewModel()
        vm.selectPresetCategory(PresetCategory.ALL)
        val looks = vm.visiblePresetsFor().filterNot { it.id == "bypass_raw" }
        repeat(128) { index ->
            val look = looks[index % looks.size]
            vm.applyFilterOrPreset(look)
            vm.updateFilterIntensity(.02f)
            assertEquals(look.id, vm.uiState.value.activePresetId)
            assertEquals(.02f, vm.uiState.value.params.filterIntensity, .0001f)
        }
    }

    @get:Rule val compose = createComposeRule()

    @Test fun returnBeforeRecompositionKeepsCatalogOpenAndViewportStill() {
        val vm = FortnoxViewModel()
        compose.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        val filters = compose.onNodeWithTag("tab_filters")
        filters.performClick()
        val viewport = compose.onNodeWithTag("opengl_viewport_canvas")
        val bounds = viewport.getUnclippedBoundsInRoot()
        // Deliver both clicks in a single main-thread turn, before a new composition.
        fun SemanticsNodeInteraction.clickAction() =
            requireNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)
        val toEffects = compose.onNodeWithTag("tab_effects").clickAction()
        val back = filters.clickAction()
        compose.runOnIdle { toEffects(); back() }
        compose.onNodeWithTag("presets_vertical_list").assertIsDisplayed()
        assertEquals(bounds, viewport.getUnclippedBoundsInRoot())
    }

    @Test fun layerChangesKeepIndependentSettingsAndCatalogPosition() {
        val vm = FortnoxViewModel()
        compose.setContent { FortnoxLabTheme { FortnoxScreen(vm) } }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performClick()
        tap("tab_effects")
        val list = compose.onNodeWithTag("effects_catalog")
        val tag = "open_effect_anamorphic"
        list.performScrollToNode(hasTestTag(tag))
        val row = compose.onNodeWithTag(tag)
        val bounds = row.getUnclippedBoundsInRoot()
        row.performClick()
        tap("layer_glass_streak")
        tap("layer_anamorphic")
        compose.onNodeWithTag("layer_anamorphic").assertIsSelected()
        compose.onNodeWithContentDescription("К списку эффектов").performClick()
        tap("tab_filters")
        tap("tab_effects")
        assertEquals(bounds, row.assertIsDisplayed().getUnclippedBoundsInRoot())
    }

    @Test fun staleFrameCannotPassTheSwapBoundary() {
        val renderer = com.example.gl.FortnoxGlRenderer()
        val lock = Any()
        fun submit(value: Float) = synchronized(lock) {
            renderer.submitPreview(null, FortnoxParams(filterIntensity = value), null)
            requireNotNull(renderer.latestPreview())
        }
        val first = submit(.7f)
        val middle = submit(.2f)
        val last = submit(.7f)
        val swaps = mutableListOf<com.example.gl.FortnoxGlRenderer.PreviewFrame>()
        for (frame in listOf(first, middle, last)) {
            com.example.gl.presentIfCurrent(lock, { renderer.isCurrent(frame) }) {
                check(Thread.holdsLock(lock))
                swaps.add(frame)
            }
        }
        assertEquals(listOf(last), swaps)
    }

    @Test fun lowIntensitySurvivesRapidLookChanges() {
        val vm = FortnoxViewModel()
        val (a, b) = vm.visiblePresetsFor().filterNot { it.id == "bypass_raw" }
        for (mode in FilterApplyMode.entries) {
            vm.setFilterApplyMode(mode)
            vm.applyFilterOrPreset(a)
            for (amount in listOf(.09f, .03f, 0f)) {
                vm.updateFilterIntensity(amount)
                vm.applyFilterOrPreset(b)
                vm.applyFilterOrPreset(a)
                assertEquals(amount, vm.uiState.value.params.filterIntensity, .0001f)
            }
        }
    }
}
