package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogWorkflowTest {
    @Test fun catalogModesAndRepeatedTaps() {
        val vm = FortnoxViewModel()
        assertEquals(200, vm.presets.distinctBy { it.id }.size)
        assertEquals("bypass_raw", vm.presets.first().id)
        val missing = mutableListOf<String>()
        for (look in vm.presets.drop(1)) {
            vm.applyPreset(look)
            val full = vm.uiState.value.params
            vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
            val color = vm.uiState.value.params
            assertEquals(look.id, full.spectralProfile, color.spectralProfile)
            assertEquals(look.id, 0f, color.grainAmount, 0f)
            assertEquals(look.id, 0f, color.bloomIntensity, 0f)
            assertEquals(look.id, 0f, color.halationIntensity, 0f)
            if (full == color) missing.add(look.id)
            vm.applyFilterOrPreset(look)
            assertEquals(color, vm.uiState.value.params)
        }
        assertTrue(missing.toString(), missing.isEmpty())
    }

    @Test fun filteredNavigationStartsAtFirstAndRecipesRespectMode() {
        val vm = FortnoxViewModel()
        vm.updatePresetSearchQuery("  Льняное-ЛЕТО ")
        vm.stepActivePreset(1)
        assertEquals("prism_linen", vm.uiState.value.activeFilterId)
        vm.updatePresetSearchQuery("")
        vm.updateFilterIntensity(.5f)
        vm.saveCurrentAsUserRecipe("Лён")
        val recipe = vm.uiState.value.userRecipes.single()
        vm.applyPreset(vm.presets.first())
        vm.setFilterApplyMode(FilterApplyMode.COLOR_ONLY)
        vm.updatePresetSearchQuery("лен")
        vm.stepActivePreset(1)
        assertEquals(recipe.id, vm.uiState.value.activeFilterId)
        assertEquals("bypass_raw", vm.uiState.value.activePresetId)
        assertEquals(0f, vm.uiState.value.params.grainAmount, 0f)
        vm.setFilterApplyMode(FilterApplyMode.WITH_EFFECTS)
        assertEquals(recipe.params.grainAmount, vm.uiState.value.params.grainAmount, .0001f)
    }

    @Test fun removeOnlyInactiveSeriesAndNeverFollowStoredPaths() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val root = File(app.filesDir, "fortnox_recent_plates").apply { mkdirs() }
        val original = File(app.filesDir, "external.jpg").apply { writeText("original") }
        fun frame(key: String): RecentPlateItem {
            val id = "plate_$key"
            File(root, "$id.image").writeText("copy")
            DraftStore.write(app, id, blankProject())
            return RecentPlateItem(id, key, null, original.path, original.path, 1, 1, 0, seriesId = key)
        }
        val a = frame("one")
        val b = frame("two")
        RecentPlatesStore.addSeries(app, listOf(a, b))
        SeriesStore.remember(app, b.id)
        assertTrue(runCatching { RecentPlatesStore.removeSeries(app, "two") }.isFailure)
        assertTrue(RecentPlatesStore.seriesBytes(app, "one", listOf(a, b)) > 4)
        RecentPlatesStore.removeSeries(app, "one")
        assertEquals(listOf(b.id), RecentPlatesStore.loadRecent(app).map { it.id })
        assertTrue(original.exists())
        assertTrue(DraftStore.exists(app, b.id))
        assertFalse(DraftStore.exists(app, a.id))
        assertFalse(File(root, "plate_one.image").exists())
    }

    @Test fun cancellationBeforePublishLeavesCurrentFileInQueue() = runBlocking {
        var stop = false
        val result = runBatch(listOf("a", "b"), ExportQualityPreset.JPG_MAX, { stop }, {}) {
            stop = true
            false
        }
        assertTrue(result.failed.isEmpty())
        assertEquals(listOf("a", "b"), result.remaining)
    }
}
