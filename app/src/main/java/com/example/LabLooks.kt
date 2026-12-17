package com.example

// Strength and per-region amounts stay under the photographer's control.
internal data class LabLook(val name: String, val tool: LabTool, val values: List<Float>) {
    fun matches(current: List<Float>) = current.first() > 0f && values.indices.all { i ->
        i == 0 || (tool == LabTool.INFRARED && i in 8..10) || values[i] == current[i]
    }

    fun applyTo(current: List<Float>) = values.mapIndexed { i, value ->
        when {
            i == 0 && current[0] > 0f -> current[0]
            tool == LabTool.INFRARED && i in 8..10 -> current[i]
            else -> value
        }
    }
}

private fun ir(name: String, foliage: Int, sky: Int, skin: Int, gray: Int,
               lift: Float, depth: Float, tint: Float, saturation: Float, strength: Float = .9f) =
    LabLook(name, LabTool.INFRARED, listOf(strength, foliage/360f, sky/360f, skin/360f, gray/360f,
        lift, depth, tint, 1f, 1f, 1f, saturation))

private fun film(name: String, phase: Float, relief: Float, angle: Int, frequency: Float,
                 gloss: Float, shadows: Float, skin: Float) =
    LabLook(name, LabTool.INTERFERENCE, listOf(.72f, phase, relief, angle/360f, frequency, gloss, shadows, skin))

internal val infraredLooks = listOf(
    ir("Аэрохром", 345,196,30,222,.55f,.38f,.17f,1f),
    ir("Снег", 185,229,26,215,1f,.88f,.09f,1f,.95f),
    ir("Амбра", 42,265,14,338,.71f,.55f,.32f,1f),
    ir("Глициния", 276,49,28,293,.68f,.24f,.21f,.86f),
    ir("Кармин", 5,234,23,214,.32f,.86f,.16f,.98f),
    ir("Цианотипия", 204,225,32,207,.83f,.72f,.63f,.75f),
    ir("Малахит", 163,12,34,179,.48f,.33f,.28f,.93f),
    ir("Лунный свет", 230,207,29,243,.96f,.98f,.11f,.14f)
)

internal val filmLooks = listOf(
    film("Опал", .33f,.18f,35,.09f,.64f,.75f,.82f),
    film("Бензин", .78f,.91f,125,.54f,.35f,.18f,.32f),
    film("Перламутр", .08f,.08f,72,.025f,.86f,.92f,1f),
    film("Аврора", .57f,.46f,94,.29f,.68f,.38f,.67f),
    film("Дихроик", .96f,0f,156,.68f,.26f,.46f,.58f),
    film("Патина", .22f,.76f,9,.16f,.13f,.52f,.76f),
    film("Голограмма", .64f,.13f,42,.94f,.76f,.6f,.43f)
)
