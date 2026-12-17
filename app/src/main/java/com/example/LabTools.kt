package com.example

import org.json.JSONArray
import org.json.JSONObject

// All controls use unit coordinates. Angles cover one turn, bipolar controls centre at 0.5.
data class LabControl(val label: String, val initial: Float, val unit: String = "%")
private fun hue(label: String, degrees: Int) = LabControl(label, degrees / 360f, "hue")
private fun knob(label: String, value: Float = .5f) = LabControl(label, value)
private fun angle(degrees: Int) = LabControl("Угол", degrees / 360f, "°")
private fun bipolar(label: String) = LabControl(label, .5f, "±")

enum class LabTool(val spatial: Boolean, vararg fields: LabControl) {
    CURVE(false, hue("Исходный оттенок", 215), knob("Ширина диапазона", .32f), knob("Положение полутонов", .5f),
        hue("Тени", 270), hue("Полутона", 174), hue("Света", 24), knob("Насыщенность", .78f)),
    INFRARED(false, hue("Листва", 345), hue("Небо", 196), hue("Кожа", 30),
        hue("Нейтральные", 222), knob("Осветление", .55f), knob("Затемнение", .38f),
        knob("Сила тонирования", .17f)),
    PALETTE(false, hue("Исходный оттенок", 0), hue("Новый оттенок", 320), knob("Ширина диапазона", .24f),
        bipolar("Насыщенность"), bipolar("Яркость"), knob("Разброс оттенков", .7f)),
    INTERFERENCE(true, knob("Сдвиг цвета"), knob("Рельеф", .28f), angle(35),
        knob("Частота полос", .36f), knob("Блеск", .58f), knob("Защита теней", 0f), knob("Защита кожи", 0f)),
    TRAIL(true, knob("Длина", .35f), angle(0), knob("Разбег цветов", .65f),
        bipolar("Изгиб"), knob("Порог яркости", .36f), knob("Сохранение деталей", 0f)),
    ASTIGMATISM(true, knob("Радиус", .32f), angle(45), knob("Порог яркости", .66f),
        knob("Изгиб у краёв", .75f), knob("Поперечный луч", .28f), knob("Мягкость", .5f)),
    GRADIENT(false, hue("Тени", 255), hue("Полутона", 333), hue("Света", 42),
        knob("Положение полутонов"), knob("Насыщенность", .85f), knob("Исходные цвета", .12f)),
    GLOW(true, hue("Исходный оттенок", 25), knob("Порог яркости", .42f), knob("Радиус", .38f),
        knob("Ширина диапазона", .18f), hue("Цвет свечения", 39), knob("Мягкость порога", .42f));

    val controls = listOf(knob("Сила", 0f)) + fields + when (name) {
        "PALETTE" -> listOf(120, 220).flatMap {
            listOf(hue("Исходный оттенок", it), hue("Новый оттенок", it), knob("Ширина диапазона", .24f),
                bipolar("Насыщенность"), bipolar("Яркость"), knob("Разброс оттенков", 1f))
        } + List(3) { knob("Сила замены", 1f) }
        "INFRARED" -> listOf(knob("Сила окраски", 1f), knob("Сила окраски", 1f), knob("Сила окраски", 1f), knob("Насыщенность", 1f))
        else -> emptyList()
    }
    val defaults = controls.map { it.initial }
    val key = "lab_$name"
}

data class LabSettings(val layers: Map<LabTool, List<Float>> = emptyMap()) {
    operator fun get(tool: LabTool) = layers[tool] ?: tool.defaults
    val active get() = layers.values.any { it.first() > 0f }

    fun set(tool: LabTool, values: List<Float>): LabSettings {
        require(values.size == tool.controls.size)
        val safe = values.mapIndexed { i, v -> if (v.isFinite()) v.coerceIn(0f,1f) else tool.defaults[i] }
        return LabSettings(if (safe == tool.defaults) layers - tool else layers + (tool to safe))
    }

    fun colorOnly() = LabSettings(layers.filterKeys { !it.spatial })

    fun applied(current: LabSettings, overrides: Set<String>, scale: Float): LabSettings {
        var result = LabSettings()
        for (tool in LabTool.entries) {
            val values = when {
                tool.key in overrides -> current[tool]
                tool in layers -> listOf(this[tool].first() * scale) + this[tool].drop(1)
                else -> continue
            }
            result = result.set(tool, values)
        }
        return result
    }

    fun json() = JSONObject().also { obj ->
        layers.forEach { (tool, values) -> obj.put(tool.name, JSONArray(values.map { it.toDouble() })) }
    }

    companion object {
        fun read(obj: JSONObject?): LabSettings {
            var result = LabSettings()
            for (tool in LabTool.entries) {
                val arr = obj?.optJSONArray(tool.name) ?: continue
                result = result.set(tool, tool.defaults.mapIndexed { i, v -> arr.optDouble(i, v.toDouble()).toFloat() })
            }
            return result
        }
    }
}
