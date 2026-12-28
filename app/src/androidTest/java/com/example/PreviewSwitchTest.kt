package com.example

import android.graphics.BitmapFactory
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.descendants
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.gl.FortnoxGlTextureView
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Same private input as CatalogRenderTest. Read the composited TextureView, not an export. */
@RunWith(AndroidJUnit4::class)
class PreviewSwitchTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun latestLookReachesTheTextureAfterRapidSwitches() {
        val file = File(compose.activity.cacheDir, "control-collage.jpg")
        assumeTrue("Missing control collage", file.isFile)
        val plate = requireNotNull(BitmapFactory.decodeFile(file.path))
        val vm = compose.runOnIdle {
            ViewModelProvider(compose.activity)[FortnoxViewModel::class.java].also {
                it.setDecodedPlate(plate, file.name)
                it.selectPresetCategory(PresetCategory.ALL)
            }
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performClick()
        tap("tab_filters")
        val view = compose.runOnIdle {
            (compose.activity.window.decorView as android.view.ViewGroup).descendants.filterIsInstance<FortnoxGlTextureView>().single()
        }
        fun stamp() = compose.runOnUiThread { view.surfaceTexture?.timestamp ?: 0L }
        fun pixels(): IntArray = compose.runOnUiThread {
            val image = requireNotNull(view.getBitmap(160, 160))
            IntArray(160 * 160).also {
                image.getPixels(it, 0, 160, 0, 0, 160, 160)
                image.recycle()
            }
        }
        fun changed(a: IntArray, b: IntArray) = a.indices.count { a[it] != b[it] }
        fun awaitFrame(previous: Long, expected: IntArray? = null): IntArray {
            var result = intArrayOf()
            var seen = previous
            compose.waitUntil(timeoutMillis = 30000) {
                val timestamp = stamp()
                if (timestamp == 0L || timestamp == seen) false else {
                    seen = timestamp
                    result = pixels()
                    result.count { it ushr 24 != 0 } > 500 &&
                        (expected == null || changed(result, expected) < 20)
                }
            }
            return result
        }
        fun strength(amount: Float) = compose.onNodeWithTag("slider_filter_intensity")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(amount) }
        val list = compose.onNodeWithTag("presets_vertical_list")
        val (a, b) = vm.visiblePresetsFor().filterNot { it.id == "bypass_raw" }
        fun select(id: String) {
            list.performScrollToNode(hasTestTag("filter_$id"))
            tap("filter_$id")
        }
        // Establish the reference after the panel has reached its final dimensions.
        awaitFrame(0)
        val beforeFirstLook = stamp()
        select(b.id)
        awaitFrame(beforeFirstLook)
        val initial = stamp()
        select("bypass_raw")
        val raw = awaitFrame(initial)
        for (mode in FilterApplyMode.entries) {
            tap(if (mode == FilterApplyMode.COLOR_ONLY) "filter_mode_color_only" else "filter_mode_with_effects")
            val start = stamp()
            select(a.id)
            val full = awaitFrame(start)
            val beforeStrength = stamp()
            strength(.68f)
            val reference = awaitFrame(beforeStrength)
            assertTrue(changed(full, reference) > 100)
            assertTrue(changed(reference, raw) > 100)
            val beforeB = stamp()
            select(b.id)
            assertTrue(changed(reference, awaitFrame(beforeB)) > 100)
            strength(.31f)
            // Do not wait for GPU completion between taps. Begin on B so a stale B cannot pass.
            val beforeBurst = stamp()
            repeat(4) { select(a.id); select(b.id) }
            tap("tab_effects")
            tap("tab_filters")
            select(a.id)
            strength(.68f)
            awaitFrame(beforeBurst, reference)
            compose.onNodeWithTag("filter_${a.id}").assertIsSelected()
            val beforeOriginal = stamp()
            select("bypass_raw")
            awaitFrame(beforeOriginal, raw)
        }
    }
}
