package com.example

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.example.ui.FortnoxScreen
import com.example.ui.SeriesReview
import com.example.ui.SeriesStatus
import com.example.ui.SeriesStrip
import com.example.ui.StudioGallerySourceDialog
import com.example.io.RecentPlateItem
import androidx.compose.runtime.mutableStateOf
import org.robolectric.shadows.ShadowDialog
import com.example.ui.theme.FortnoxLabTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VisualAuditTest {
    @get:Rule val compose = createComposeRule()

    @Test @Config(sdk = [36], qualifiers = "w320dp-h640dp-port-mdpi")
    fun narrow() = audit("small", 1.5f)

    @Test @Config(sdk = [36], qualifiers = "w800dp-h390dp-land-mdpi")
    fun landscape() = audit("wide", 1f)

    @Test @Config(sdk = [36], qualifiers = "w412dp-h880dp-port-mdpi")
    fun regular() = audit("normal", 1f)

    private fun audit(device: String, scale: Float) {
        val vm = FortnoxViewModel()
        lateinit var view: android.view.View
        val overlay = mutableStateOf("")
        val frames = List(8) { RecentPlateItem("plate_$it", "Снимок $it.jpg", null, null, "",
            1200, 1600, 0, seriesId = "test") }
        val session = SeriesSession(frames, frames.first().id, setOf("plate_1", "plate_3"))
        compose.setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                FortnoxLabTheme {
                    if (overlay.value == "strip") SeriesStrip(vm, session, true, false)
                    else FortnoxScreen(vm)
                    when (overlay.value) {
                        "progress" -> SeriesStatus(vm, session.copy(progress = SeriesProgress("Экспорт", 3, 8)))
                        "errors" -> SeriesStatus(vm, session.copy(result = BatchResult(5, listOf("plate_1"),
                            listOf("plate_5", "plate_6"))))
                        "gallery" -> StudioGallerySourceDialog(frames, view, {}, {}, {}, onRemoveSeries = {}) {}
                        "sync", "export" -> SeriesReview(vm,
                            session,
                            overlay.value == "sync") {}
                    }
                }
            }
        }
        fun capture(name: String, node: SemanticsNodeInteraction = compose.onRoot()) {
            compose.waitForIdle()
            node.assertIsDisplayed()
            val image = compose.runOnIdle {
                val root = if (overlay.value in listOf("", "strip") && name !in listOf("menu", "manage")) view else
                    requireNotNull(ShadowDialog.getLatestDialog().window).decorView
                Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also {
                    root.draw(android.graphics.Canvas(it))
                }
            }
            File(System.getProperty("java.io.tmpdir"), "audit-$device-$name.png").outputStream().use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        capture("home")
        for (tab in LabControlTab.entries) {
            val key = tab.name.lowercase()
            compose.onNodeWithTag("tab_$key").performClick()
            capture(key)
            if (tab == LabControlTab.LIGHT) {
                for (group in LightSubGroup.entries.drop(1)) {
                    compose.runOnIdle { vm.selectLightSubGroup(group) }
                    capture("light-" + group.name.lowercase())
                }
            }
            if (tab == LabControlTab.COLOR) {
                for (group in ColorSubGroup.entries.filterNot { it == ColorSubGroup.BALANCE }) {
                    compose.runOnIdle { vm.selectColorSubGroup(group) }
                    capture("color-" + group.name.lowercase())
                }
            }
            if (tab == LabControlTab.GEOMETRY) {
                compose.onNodeWithTag("crop_section_subtab_1").performClick()
                capture("frames")
            }
            if (tab == LabControlTab.EFFECTS) {
                compose.onNodeWithTag("effects_catalog").performScrollToNode(hasTestTag("open_effect_anamorphic"))
                compose.onNodeWithTag("open_effect_anamorphic").performClick()
                capture("optics")
                compose.onNodeWithContentDescription("К списку эффектов").performClick()
            }
            if (tab == LabControlTab.FILTERS) {
                compose.onNodeWithTag("search_presets_toggle").performClick()
                capture("search")
                compose.onNodeWithTag("search_presets_toggle").performClick()
                compose.onNodeWithTag("studio_menu_button").performClick()
                capture("menu", compose.onNodeWithTag("studio_menu_dialog"))
                compose.onNodeWithTag("studio_menu_open_manage").performScrollTo().performClick()
                capture("manage", compose.onNodeWithTag("preset_archive_dialog"))
                compose.onNodeWithTag("archive_close_button").performClick()
            }
        }
        for (dialog in listOf("gallery", "sync", "export", "progress", "errors", "strip")) {
            compose.runOnIdle { overlay.value = dialog }
            capture(dialog, when (dialog) {
                "strip" -> compose.onNodeWithTag("series_strip")
                "gallery" -> compose.onNodeWithTag("gallery_source_sheet")
                "progress" -> compose.onNodeWithText("Остановить")
                "errors" -> compose.onNodeWithText("Повторить неудачные")
                else -> compose.onNodeWithTag("series_apply")
            })
            compose.runOnIdle { overlay.value = "" }
            compose.waitForIdle()
        }
    }
}
