package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.io.RecentPlateItem
import com.example.ui.SeriesStrip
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
        val export = compose.onNodeWithTag("series_export").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(export.right <= 320.dp)
        compose.onNodeWithTag("series_sync").performClick()
        compose.onNodeWithTag("copy_LOOK").assertIsSelected()
        compose.onNodeWithTag("copy_EXPOSURE").performScrollTo().assertIsNotSelected().performClick().assertIsSelected()
        compose.onNodeWithTag("copy_MASK").performScrollTo().assertIsNotSelected()
        compose.onNodeWithTag("series_apply").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithContentDescription("Отмена").performClick()
        compose.onNodeWithTag("series_export").performClick()
        compose.onNodeWithText("JPG 2K").performScrollTo().performClick()
        compose.onNodeWithTag("series_apply").assertIsDisplayed()
    }
}
