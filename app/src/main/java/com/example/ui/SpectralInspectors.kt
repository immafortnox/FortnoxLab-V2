package com.example.ui

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
