package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gl.FortnoxGlRenderer
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Opt-in. Supply only the approved six-scene collage in the debug app's cache.
 * Keep the input and the review images off the repository and out of backups.
 */
@RunWith(AndroidJUnit4::class)
class CatalogRenderTest {
    @Test fun tonalRangeColorModeOnControlCollage() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val input = File(cache, "control-collage.jpg")
        assumeTrue("Missing control collage", input.isFile)
        val source = requireNotNull(BitmapFactory.decodeFile(input.path))
        val output = File(cache, "catalog-review").apply { mkdirs() }
        val vm = FortnoxViewModel()
        val results = mutableListOf<Bitmap>()
        try {
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            for (look in vm.presets.filter { it.id.startsWith("range_") }) {
                vm.applyFilterOrPreset(look)
                val params = vm.uiState.value.params.forRendering()
                val result = checkNotNull(FortnoxGlRenderer.renderFullResolutionExport(source, params))
                results.add(result)
                File(output, "${look.id}-color.png").outputStream().buffered().use {
                    check(result.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            assertEquals(2, results.size)
            // Check each scene separately. Keep PNGs for visual review.
            for (row in 0..1) for (col in 0..2) {
                val edges = listOf(0, 452, 905, 1280)
                val x0 = edges[col] * source.width / 1280
                val x1 = edges[col+1] * source.width / 1280
                val split = 585 * source.height / 1186
                val y0 = if (row == 0) 0 else split
                val y1 = if (row == 0) split else source.height
                var changed = 0
                var samples = 0
                for (y in y0 until y1 step 4) for (x in x0 until x1 step 4) {
                    val a = results[0].getPixel(x, y)
                    val b = results[1].getPixel(x, y)
                    if ((0..16 step 8).any {
                        kotlin.math.abs(((a shr it) and 255) - ((b shr it) and 255)) > 8
                    }) changed++
                    samples++
                }
                check(changed * 1000 > samples) { "Indistinguishable color renders in scene $row/$col" }
            }
        } finally {
            results.forEach { if (it !== source) it.recycle() }
            source.recycle()
        }
    }

    @Test fun fullCatalogOnControlCollage() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val input = File(cache, "control-collage.jpg")
        assumeTrue("Missing control collage", input.isFile)
        val source = requireNotNull(BitmapFactory.decodeFile(input.path))
        val output = File(cache, "catalog-review").apply { mkdirs() }
        val priority = listOf(
            "prism_corridor", "prism_walnut",
            "copper_icm_dusk", "editorial_opal_sparkles", "cobalt_anamorphic_streak",
            "sodium_blue_hour"
        )
        val catalog = FortnoxPresetCatalog.presets.associateBy { it.id }
        val order = priority.filter { it in catalog } + (catalog.keys - priority.toSet())
        assertEquals(catalog.size, order.distinct().size)
        try {
            for ((index, id) in order.withIndex()) {
                val recipe = catalog.getValue(id).params.forRendering()
                val params = if (recipe.isEffectActive(EffectToolItem.INFRARED))
                    recipe.withPortraitRegions(PortraitRegions.detect(source)) else recipe
                val image = checkNotNull(FortnoxGlRenderer.renderFullResolutionExport(source, params)) {
                    "Full export failed for $id"
                }
                try {
                    val file = File(output, "${index.toString().padStart(3, '0')}-$id.png")
                    file.outputStream().buffered().use {
                        check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                } finally {
                    if (image !== source) image.recycle()
                }
            }
        } finally {
            source.recycle()
        }
    }
}
