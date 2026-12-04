package com.example

import androidx.compose.runtime.Immutable

enum class SkySource(val label: String, val shaderCode: Int) {
    AUTO("Авто", 0),
    BLUE("Голубое", 1),
    CLOUDY("Пасмурное", 2),
    SUNSET("Закат", 3),
    TWILIGHT("Сумерки", 4),
    UPPER_FRAME("Верх кадра", 5)
}

enum class SkyPalette(val label: String, val darkHex: Long, val brightHex: Long) {
    SCARLET("Алый", 0xFF8B152B, 0xFFFF4129),
    LILAC("Сирень", 0xFF463087, 0xFFCF95FF),
    MINT("Мята", 0xFF075852, 0xFF82F4CA),
    PEACH("Персик", 0xFFAD455C, 0xFFFFB382),
    INDIGO("Индиго", 0xFF181461, 0xFF625BD9),
    PINK("Розовый", 0xFF962765, 0xFFFF8AB7)
}

@Immutable
data class SkyRecolorParams(
    val intensity: Float = 0f,
    val source: SkySource = SkySource.AUTO,
    val palette: SkyPalette = SkyPalette.SCARLET,
    val lowerEdge: Float = 0.68f
)

internal fun buildSkyPresets(): List<FilmPreset> = listOf(
    skyPreset("sky_scarlet_clouds", "Киноварный купол", "Алый дневной свод", "Алое небо", "KYCP",
        SkySource.BLUE, SkyPalette.SCARLET, 0.98f),
    skyPreset("sky_lilac_overcast", "Сиреневый туман", "Сиреневые облака", "Мягкие лиловые света", "LLOV",
        SkySource.CLOUDY, SkyPalette.LILAC, 0.88f),
    skyPreset("sky_mint_sunset", "Мятный закат", "Мятный цвет заката", "Зелёный вечерний свет", "MNSK",
        SkySource.SUNSET, SkyPalette.MINT, 0.92f),
    skyPreset("sky_indigo_twilight", "Индиговые сумерки", "Индиго после заката", "Ночной фиолетовый", "IGTW",
        SkySource.TWILIGHT, SkyPalette.INDIGO, 0.90f),
    skyPreset("sky_pink_horizon", "Розовый горизонт", "Розовое небо", "Пастельные облака", "PKHZ",
        SkySource.AUTO, SkyPalette.PINK, 0.82f)
)

private fun skyPreset(
    id: String,
    name: String,
    subtitle: String,
    filterSubtitle: String,
    stockCode: String,
    source: SkySource,
    palette: SkyPalette,
    intensity: Float
) = FilmPreset(
    id = id,
    name = name,
    subtitle = subtitle,
    filterSubtitle = filterSubtitle,
    stockCode = stockCode,
    category = PresetCategory.EXPERIMENTAL,
    accentHex = palette.brightHex,
    params = FortnoxParams(sky = SkyRecolorParams(intensity = intensity, source = source, palette = palette))
)
