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
    @Test fun fullCatalogOnControlCollage() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val input = File(cache, "control-collage.jpg")
        assumeTrue("Missing control collage", input.isFile)
        val source = requireNotNull(BitmapFactory.decodeFile(input.path))
        val output = File(cache, "catalog-review").apply { mkdirs() }
        val priority = listOf(
            "prism_tide", "prism_corridor", "prism_walnut", "amber_prism_editorial",
            "copper_icm_dusk", "editorial_opal_sparkles", "cobalt_anamorphic_streak",
            "porcelain_azure", "lacquer_room", "dry_gold_chrome", "sodium_blue_hour"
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
