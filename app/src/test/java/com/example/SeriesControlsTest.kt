package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.io.RecentPlateItem
import com.example.ui.SeriesStrip
import com.example.ui.SeriesReview
import com.example.ui.theme.FortnoxLabTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h700dp-port-mdpi")
class SeriesControlsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun swipeFromOutsideFavoritesSelectsFirstAndWraps() {
        val vm = FortnoxViewModel()
        val subset = vm.presets.drop(3).take(3)
        vm.ensureInitialPlateLoaded(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        subset.forEach { vm.toggleFavoritePreset(it.id) }
        vm.selectPresetCategory(PresetCategory.FAVORITES)
        compose.setContent { FortnoxLabTheme { com.example.ui.FortnoxScreen(vm) } }
        compose.onNodeWithTag("tab_filters").performClick()
        val list = compose.onNodeWithTag("presets_vertical_list")
        compose.waitForIdle()
        org.junit.Assert.assertEquals(subset, vm.visiblePresetsFor())
        list.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        org.junit.Assert.assertEquals(subset.first().id, vm.uiState.value.activeFilterId)
        list.performTouchInput { swipeRight() }
        compose.waitForIdle()
        org.junit.Assert.assertEquals(subset.last().id, vm.uiState.value.activeFilterId)
    }

    @Test fun exportSwitchesScopeAndFormatWithoutChangingSelection() {
        val frames = List(6) { RecentPlateItem("id$it", "Фото $it", null, null, "", 120, 80, 0, seriesId = "series") }
        val vm = FortnoxViewModel()
        val session = SeriesSession(frames, "id0", setOf("id1", "id2"))
        compose.setContent {
            FortnoxLabTheme { SeriesReview(vm, session, false, ExportQualityPreset.JPG_MAX, {}) {} }
        }
        compose.onNodeWithText("Выбрано · 2").assertIsSelected()
        compose.onNodeWithText("Серия · 6").performClick().assertIsSelected()
        compose.onNodeWithText("JPG 2K").performClick().assertIsSelected()
        compose.onNodeWithText("Сохранить · 6").assertIsDisplayed()
        compose.onNodeWithTag("export_lut").assertDoesNotExist()
        compose.onNodeWithText("Кадр").performClick().assertIsSelected()
        compose.onNodeWithTag("export_lut").assertIsDisplayed()
        compose.onNodeWithText("JPG 2K").assertIsSelected()
    }

    @Test fun singleExportKeepsCloseAndSaveApartAtLargeFont() {
        val vm = FortnoxViewModel()
        var dismissed = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                FortnoxLabTheme {
                    SeriesReview(vm, SeriesSession(), false, ExportQualityPreset.JPG_MAX, {}) { dismissed = true }
                }
            }
        }
        fun bounds(tag: String) = compose.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
        val panel = bounds("series_dialog")
        val close = bounds("series_close")
        val save = bounds("series_apply")
        assertTrue(panel.left >= 16.dp && panel.right <= 304.dp)
        assertTrue(close.bottom <= save.top && save.bottom < panel.bottom)
        assertTrue(bounds("export_lut").right <= save.left)
        compose.onNodeWithTag("series_close").performClick()
        compose.runOnIdle { assertTrue(dismissed) }
    }

    @Test fun selectionReviewScrollsAndKeepsApplyVisible() {
        val frames = List(120) {
            RecentPlateItem("id$it", "Фото $it", null, null, "", 120, 80, 0, seriesId = "series")
        }
        val vm = FortnoxViewModel()
        val state = SeriesSession(frames, "id0", setOf("id1", "id2"))
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                FortnoxLabTheme { SeriesStrip(vm, state, true, ExportQualityPreset.JPG_MAX, false) }
            }
        }
        val export = compose.onNodeWithTag("series_select").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(export.right <= 320.dp)
        compose.onNodeWithTag("series_sync").performClick()
        compose.onNodeWithTag("copy_LOOK").assertIsOn()
        compose.onNodeWithTag("copy_EXPOSURE").performScrollTo().assertIsOff().performClick().assertIsOn()
        compose.onNodeWithTag("copy_MASK").performScrollTo().assertIsOff()
        compose.onNodeWithTag("series_apply").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithContentDescription("Отмена").performClick()
        compose.onNodeWithTag("series_select").performClick()
        compose.onNodeWithContentDescription("Завершить выбор").assertExists()
    }
}
