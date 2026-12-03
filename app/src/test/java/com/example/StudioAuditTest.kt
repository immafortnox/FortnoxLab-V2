package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioAuditTest {
    @Test
    fun builtInLooksHaveUniqueCatalogAndAppliedParameters() {
        val editor = FortnoxViewModel()
        val presets = editor.presets
        fun <T> assertUnique(title: String, key: (FilmPreset) -> T) {
            val duplicates = presets.groupBy(key).values
                .filter { it.size > 1 }
                .map { group -> group.map { it.name } }
            assertTrue("$title: $duplicates", duplicates.isEmpty())
        }

        assertUnique("Preset ID") { it.id }
        assertUnique("Name") { it.name.trim().lowercase(java.util.Locale.ROOT) }
        assertUnique("Stock code") { it.stockCode.uppercase(java.util.Locale.ROOT) }
        assertUnique("Catalog parameters") { it.params.normalizedForDirtyCheck() }

        FilterApplyMode.entries.forEach { mode ->
            editor.setFilterApplyMode(mode)
            assertUnique("Applied settings in $mode") { preset ->
                editor.resetAllParameters()
                editor.applyFilterOrPreset(preset)
                editor.uiState.value.params.normalizedForDirtyCheck()
            }
        }
    }

    @Test
    fun allEffectGroupsSupportExplicitResetUndoAndRedo() {
        val edits: Map<EffectToolItem, FortnoxViewModel.(Float) -> Unit> = mapOf(
            EffectToolItem.GLASS to FortnoxViewModel::updateFrostedGlass,
            EffectToolItem.HALATION to FortnoxViewModel::updateHalationIntensity,
            EffectToolItem.BLOOM to FortnoxViewModel::updateBloomIntensity,
            EffectToolItem.PORCELAIN_GLOSS to FortnoxViewModel::updatePorcelainGloss,
            EffectToolItem.STARBURST to FortnoxViewModel::updateStarburst,
            EffectToolItem.LIGHT_LEAK to FortnoxViewModel::updateFilmLeakIntensity,
            EffectToolItem.GRAIN to FortnoxViewModel::updateGrainAmount,
            EffectToolItem.VINTAGE_OPTICS to FortnoxViewModel::updateAnamorphicStreak,
            EffectToolItem.VHS_TAPE to FortnoxViewModel::updateVhsChromaSmear,
            EffectToolItem.LAB_PRINT to FortnoxViewModel::updateOffsetPrintScreen,
            EffectToolItem.VIGNETTE to FortnoxViewModel::updateVignette
        )
        assertEquals(EffectToolItem.entries.toSet(), edits.keys)

        edits.forEach { (tool, edit) ->
            val editor = FortnoxViewModel()
            editor.updateExposure(0.35f)
            editor.selectEffectTool(tool)
            editor.edit(0.45f)
            val edited = editor.uiState.value.params
            assertTrue("$tool should become active", edited.isEffectActive(tool))

            editor.selectEffectTool(tool)
            assertEquals("$tool changed while reselecting it", edited, editor.uiState.value.params)

            editor.resetSingleEffect(tool)
            val reset = editor.uiState.value.params
            assertFalse("$tool should be inactive after reset", reset.isEffectActive(tool))
            assertEquals("Exposure changed when resetting $tool", edited.exposure, reset.exposure, 0f)
            editor.undoLastAction()
            assertEquals(edited, editor.uiState.value.params)
            editor.redoLastAction()
            assertEquals(reset, editor.uiState.value.params)
        }
    }
}
