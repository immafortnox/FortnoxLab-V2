package com.example.ui

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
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
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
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
        angle("Ширина диапазона", "width", band.width, initial.width) { b, v -> b.copy(width = v) }
        angle(if (uv) "Цвет свечения" else "Новый оттенок", "target", band.target, initial.target) {
            b, v -> b.copy(target = v)
        }
    }
}

@Composable
internal fun ChemicalInspector(bath: ChemicalBath, vm: FortnoxViewModel, host: View) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)
    ) {
        @Composable
        fun control(label: String, id: String, value: Float, default: Float = 0f,
                    change: (ChemicalBath, Float) -> ChemicalBath) {
            StudioParameterSlider(label, value, default, 0f..1f, "${(value * 100).roundToInt()}%",
                StudioAccent, "slider_bath_$id", host
            ) { v -> vm.updateBath(id) { change(it, v) } }
        }
        control("Цветные кристаллы", "crystals", bath.crystals) { b, v -> b.copy(crystals = v) }
        control("Вымывание красителя", "erosion", bath.erosion) { b, v -> b.copy(erosion = v) }
        control("Масштаб фактуры", "scale", bath.scale, ChemicalBath().scale) { b, v -> b.copy(scale = v) }
    }
}

@Composable
internal fun LabInspector(tool: LabTool, settings: LabSettings, vm: FortnoxViewModel, host: View) {
    val values = settings[tool]
    val slot = rememberSaveable(tool) { mutableIntStateOf(0) }
    val expanded = rememberSaveable(tool) { mutableStateOf(false) }

    @Composable
    fun slider(index: Int, label: String = tool.controls[index].label) {
        val spec = tool.controls[index]
        val v = values[index]
        val text = when (spec.unit) {
            "hue", "°" -> "${(v * 360).roundToInt()}°"
            "±" -> "${(v * 200 - 100).roundToInt()}%"
            else -> "${(v * 100).roundToInt()}%"
        }
        val signed = spec.unit == "±"
        StudioParameterSlider(label, if (signed) 2f * v - 1f else v,
            if (signed) 0f else spec.initial, if (signed) -1f..1f else 0f..1f, text, StudioAccent,
            "slider_${tool.key}_$index", host, hueTrack = spec.unit == "hue",
            onValueChange = { vm.updateLab(tool, index, if (signed) (it + 1f) / 2f else it) })
    }

    val looks = when (tool) {
        LabTool.INFRARED -> com.example.infraredLooks
        LabTool.INTERFERENCE -> com.example.filmLooks
        else -> emptyList()
    }
    if (looks.isNotEmpty()) {
        HorizontalGlassStrip(scrollResetKey = tool) {
            looks.forEachIndexed { index, look ->
                val tag = "look_${tool.name}_$index"
                if (tool == LabTool.INFRARED) {
                    val colors = androidx.compose.runtime.remember(look) {
                        listOf(1, 2).map { region ->
                            Color.hsv(look.values[region] * 360f, look.values[11] * .8f, .96f)
                        }
                    }
                    LiquidGlassSwatchChip(look.name, colors.first(), look.matches(values), tag,
                        onClick = { vm.applyLabLook(look) },
                        swatchBrush = androidx.compose.ui.graphics.Brush.linearGradient(colors))
                } else {
                    LiquidGlassChip(look.name, look.matches(values), testTag = tag,
                        onClick = { vm.applyLabLook(look) })
                }
            }
        }
    }
    val padding = FortnoxGlassMetrics.ContentHorizontalPadding
    Column(Modifier.fillMaxWidth().padding(horizontal = padding)) {
        slider(0, if (tool == LabTool.PALETTE || tool == LabTool.INFRARED) "Общая сила" else "Сила")
    }
    val labels = when (tool) {
        LabTool.PALETTE -> listOf("Цвет 1", "Цвет 2", "Цвет 3")
        LabTool.INFRARED -> listOf("Листва", "Небо", "Кожа", "Серые тона")
        else -> emptyList()
    }
    if (labels.isNotEmpty()) {
        GlassSegments(labels, slot.intValue, leadingWidth = 18.dp) { i, cell ->
            val hue = values[if (tool == LabTool.PALETTE) 2 + 6 * i else 1 + i]
            LiquidGlassChip(labels[i], slot.intValue == i, onClick = { slot.intValue = i },
                modifier = cell, segment = true, leadingContent = {
                    Box(Modifier.size(10.dp).background(Color.hsv(hue * 360f, .72f, .95f), CircleShape))
                })
        }
    }
    val offset = slot.intValue * 6
    val (main, extra) = when (tool) {
        LabTool.GLOW -> listOf(1, 5, 3) to listOf(2, 4, 6)
        LabTool.GRADIENT -> listOf(1, 2, 3) to listOf(4, 5, 6)
        LabTool.CURVE -> listOf(1, 4, 5, 6) to listOf(2, 3, 7)
        LabTool.PALETTE -> listOf(offset + 1, offset + 2, 19 + slot.intValue) to (3..6).map { offset + it }
        LabTool.INFRARED -> when (slot.intValue) {
            0 -> listOf(1, 8, 5)
            1 -> listOf(2, 9, 6)
            2 -> listOf(3, 10)
            else -> listOf(4, 7)
        } to listOf(11)
        LabTool.INTERFERENCE -> listOf(1, 3) to listOf(4, 2, 5, 6, 7)
        LabTool.TRAIL -> listOf(1, 2) to listOf(3, 4, 5, 6)
        LabTool.ASTIGMATISM -> listOf(1, 2) to listOf(3, 4, 5, 6)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = padding),
        verticalArrangement = Arrangement.spacedBy(FortnoxGlassMetrics.SliderGap)) {
        if (tool == LabTool.GRADIENT || tool == LabTool.CURVE) {
            val curve = tool == LabTool.CURVE
            val tones = if (curve) 4 else 1
            val pivot = .16f + .68f * values[if (curve) 3 else 4]
            val saturation = values[if (curve) 7 else 5]
            val colors = List(33) { step ->
                val x = step / 32f
                val i = if (x < pivot) tones else tones + 1
                val t = if (x < pivot) x / pivot else (x - pivot) / (1f - pivot)
                val delta = (values[i + 1] - values[i] + 1.5f) % 1f - .5f
                val hue = (values[i] + delta * t * t * (3 - 2 * t) + 1f) % 1f
                Color.hsv(hue * 360f, saturation, .95f)
            }
            Box(Modifier.fillMaxWidth().height(8.dp).background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(colors), CircleShape))
        }
        for (index in main) {
            if (tool == LabTool.INFRARED && index <= 4) slider(index, "Оттенок")
            else if (tool == LabTool.INFRARED && index in 8..10) slider(index, "Сила окраски")
            else slider(index)
        }
        if (extra.isNotEmpty()) {
            LiquidGlassChip(if (expanded.value) "Свернуть" else "Тонкая настройка",
                onClick = { expanded.value = !expanded.value },
                isActive = extra.any { values[it] != tool.defaults[it] },
                testTag = "lab_details_${tool.name}")
            if (expanded.value) for (index in extra) {
                if (tool == LabTool.INFRARED) slider(index, "Общая насыщенность") else slider(index)
            }
        }
    }
}
