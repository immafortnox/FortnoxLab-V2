package com.example

import androidx.compose.runtime.Immutable

internal const val SKY_MASK_DIAGNOSTIC = 3

enum class SkySource(val label: String, val shaderCode: Int) {
    AUTO("Авто", 0),
    BLUE("Голубое", 1),
    CLOUDY("Пасмурное", 2),
    SUNSET("Закат", 3),
    TWILIGHT("Сумерки", 4),
    UPPER_FRAME("Верх кадра", 5)
}

enum class SkyPalette(val label: String, vararg colors: Long) {
    SCARLET("Алый", 0xFF8B152B, 0xFFFF4129),
    LILAC("Сирень", 0xFF463087, 0xFFCF95FF),
    MINT("Мята", 0xFF075852, 0xFF82F4CA),
    PEACH("Персик", 0xFFAD455C, 0xFFFFB382),
    INDIGO("Индиго", 0xFF181461, 0xFF625BD9),
    PINK("Розовый", 0xFF962765, 0xFFFF8AB7),

    // Stops run from the zenith to the horizon.
    DREAMCORE("Дримкор", 0xFF7575C5, 0xFFBEADEB, 0xFFF4BAD8, 0xFFFFD5A7),
    LIMINAL("Лиминал", 0xFF243F56, 0xFF526F76, 0xFFA4AFA0, 0xFFDBD5AB),
    PSYCHEDELIC("Психодел", 0xFF7215DA, 0xFFFE1990, 0xFFFF5A21, 0xFFACFC42, 0xFF30EDFD),
    RAINBOW("Радуга", 0xFFA94EF1, 0xFF4D64F8, 0xFF38CFFF, 0xFF4DE489, 0xFFF5EF5A, 0xFFFFA744, 0xFFFF566F),
    ACID("Кислота", 0xFF2413AA, 0xFF3153EE, 0xFF32F1A1, 0xFFC5FF18, 0xFFFFF950),
    AURORA("Сияние", 0xFF21154D, 0xFF5541AD, 0xFF26C2CA, 0xFF7CF7A8, 0xFFB4EACC),
    VAPORWAVE("Вапорвейв", 0xFF463196, 0xFF8552DC, 0xFFE561C5, 0xFFFF897F, 0xFFFFC284),
    OPAL("Опал", 0xFF506B9E, 0xFF7DD7DD, 0xFFE5D7FF, 0xFFFFB9D1, 0xFFFAE6BB);

    val swatchColors: List<Long> = colors.toList()
    val darkHex: Long get() = swatchColors.first()
    val brightHex: Long get() = swatchColors.last()
    val isHeightGradient: Boolean get() = swatchColors.size > 2

    internal val heightRampRgb = FloatArray(if (isHeightGradient) colors.size * 3 else 0) { channel ->
        val shift = (2 - channel % 3) * 8
        ((colors[channel / 3] shr shift) and 0xFF).toFloat() / 255f
    }
}

@Immutable
data class SkyRecolorParams(
    val intensity: Float = 0f,
    val source: SkySource = SkySource.AUTO,
    val palette: SkyPalette = SkyPalette.SCARLET,
    val lowerEdge: Float = 0.68f,
    val edgeProtection: Float = 0.65f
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
