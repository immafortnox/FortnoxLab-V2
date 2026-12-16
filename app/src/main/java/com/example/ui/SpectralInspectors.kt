package com.example.ui

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.LabTool
import com.example.LabSettings
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.BandSlot
import com.example.ChemicalBath
import com.example.EditorialEffectsParams
import com.example.FortnoxViewModel
import com.example.SpectralBand
import com.example.ui.theme.StudioAccent
import kotlin.math.roundToInt

@Composable
internal fun BandInspector(
    slot: BandSlot, params: EditorialEffectsParams, vm: FortnoxViewModel, host: View
) {
    val band = slot.current(params)
    val initial = slot.initial
    val uv = slot == BandSlot.UV
    if (!uv) {
        EffectSectionHeader(
            if (slot == BandSlot.A) "Диапазон 1" else "Диапазон 2",
            band != initial, "reset_${slot.key}"
        ) { vm.updateBand(slot, "reset") { initial } }
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        @Composable
        fun angle(label: String, id: String, value: Float, default: Float,
                  change: (SpectralBand, Float) -> SpectralBand) {
            val hue = id != "width"
            StudioParameterSlider(
                label, value, default, if (hue) 0f..360f else 5f..120f,
                "${value.roundToInt()}°", StudioAccent, "slider_${slot.key}_$id", host,
                hueTrack = hue, onValueChange = { v -> vm.updateBand(slot, id) { change(it, v) } }
            )
        }
        StudioParameterSlider(
            if (uv) "Сила свечения" else "Сила окрашивания", band.amount, 0f, 0f..1f,
            "${(band.amount * 100).roundToInt()}%", StudioAccent, "slider_${slot.key}_amount", host
        ) { v -> vm.updateBand(slot, "amount") { it.copy(amount = v) } }
        angle("Исходный оттенок", "source", band.source, initial.source) { b, v -> b.copy(source = v) }
        angle("Допуск", "width", band.width, initial.width) { b, v -> b.copy(width = v) }
        angle(if (uv) "Цвет свечения" else "Новый оттенок", "target", band.target, initial.target) {
            b, v -> b.copy(target = v)
        }
    }
}

@Composable
internal fun ChemicalInspector(bath: ChemicalBath, vm: FortnoxViewModel, host: View) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        @Composable
        fun control(label: String, id: String, value: Float, default: Float = 0f,
                    change: (ChemicalBath, Float) -> ChemicalBath) {
            StudioParameterSlider(label, value, default, 0f..1f, "${(value * 100).roundToInt()}%",
                StudioAccent, "slider_bath_$id", host
            ) { v -> vm.updateBath(id) { change(it, v) } }
        }
        control("Цветные кристаллы", "crystals", bath.crystals) { b, v -> b.copy(crystals = v) }
        control("Потёки", "runs", bath.runs) { b, v -> b.copy(runs = v) }
        control("Вымывание красителя", "erosion", bath.erosion) { b, v -> b.copy(erosion = v) }
        control("Масштаб фактуры", "scale", bath.scale, ChemicalBath().scale) { b, v -> b.copy(scale = v) }
    }
}

private val infraredStocks = listOf(
    "Аэрохром" to listOf(.9f,345/360f,196/360f,30/360f,222/360f,.55f,.38f,.17f),
    "Снег" to listOf(.95f,185/360f,229/360f,26/360f,215/360f,1f,.88f,.09f),
    "Амбра" to listOf(.9f,42/360f,265/360f,14/360f,338/360f,.71f,.55f,.32f)
)

@Composable
internal fun LabInspector(tool: LabTool, settings: LabSettings,
                          vm: FortnoxViewModel, host: View) {
    val values = settings[tool]
    val slotIndex = rememberSaveable(tool) { mutableIntStateOf(0) }
    if (tool == LabTool.PALETTE) {
        val labels = listOf("Цвет 1", "Цвет 2", "Цвет 3")
        GlassSegments(labels, slotIndex.intValue) { i, slot ->
            LiquidGlassChip(labels[i], slotIndex.intValue == i, onClick = { slotIndex.intValue = i },
                modifier = slot, segment = true)
        }
    }
    if (tool == LabTool.INFRARED) {
        val selected = infraredStocks.indexOfFirst { it.second == values.take(8) }
        GlassSegments(infraredStocks.map { it.first }, selected.coerceAtLeast(0)) { i, slot ->
            LiquidGlassChip(infraredStocks[i].first, selected == i,
                onClick = { vm.applyInfraredStock(infraredStocks[i].second + values.drop(8)) }, modifier = slot, segment = true)
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        tool.controls.forEachIndexed { index, spec ->
            if (tool == LabTool.PALETTE && index > 0 && (index - 1) / 6 != slotIndex.intValue)
                return@forEachIndexed
            val v = values[index]
            val text = when (spec.unit) {
                "hue", "°" -> "${(v * 360).roundToInt()}°"
                "±" -> "${(v * 200 - 100).roundToInt()}%"
                else -> "${(v * 100).roundToInt()}%"
            }
            StudioParameterSlider(spec.label, v, spec.initial, 0f..1f, text, StudioAccent,
                "slider_${tool.key}_$index", host, hueTrack = spec.unit == "hue",
                onValueChange = { vm.updateLab(tool, index, it) })
        }
    }
}
