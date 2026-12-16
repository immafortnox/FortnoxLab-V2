package com.example

internal fun buildMythPresets() = listOf(
    myth("absinthe", "Зелёная комета", "Изумрудное небо, лимонный свет и черничная листва", 0xFF00EE83,
        FortnoxParams(
            spectralProfile = 196, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON, bloomIntensity = 0.19f,
            bloomRadius = 6.2f, bloomThreshold = 0.61f, bloomSaveLights = 0.93f,
            grainAmount = 0.13f, grainSize = 0.25f
        )),
    myth("moth", "Мотыльковая ночь", "Светлая бирюза в тенях, тёмный бархат в светах", 0xFF49FDE5,
        FortnoxParams(
            spectralProfile = 197, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, bloomIntensity = 0.21f,
            bloomRadius = 4.8f, bloomThreshold = 0.72f, bloomSaveLights = 0.93f,
            grainAmount = 0.09f, grainSize = 0.21f
        )),
    myth("bells", "Медовые колокола", "Вересковое небо и золотая пыльца на сапфировых листьях", 0xFFFFBA14,
        FortnoxParams(
            spectralProfile = 198, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.GILT_EDGE, bloomIntensity = 0.18f,
            bloomRadius = 3.9f, bloomThreshold = 0.65f, bloomSaveLights = 0.93f,
            grainAmount = 0.18f, grainSize = 0.3f
        )),
    myth("porcelain", "Китайский дракон", "Киноварные тени, белый шёлк и зелёная тушь", 0xFFE52D0B,
        FortnoxParams(
            spectralProfile = 199, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.PRO_MIST, bloomIntensity = 0.13f,
            bloomRadius = 4.1f, bloomThreshold = 0.76f, bloomSaveLights = 0.93f,
            grainAmount = 0.22f, grainSize = 0.34f
        )),
    myth("jelly", "Морской виноград", "Виноградные блики и лайм в глубине синего стекла", 0xFFB3FC15,
        FortnoxParams(
            spectralProfile = 200, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED, bloomIntensity = 0.17f,
            bloomRadius = 5.4f, bloomThreshold = 0.63f, bloomSaveLights = 0.93f,
            grainAmount = 0.12f, grainSize = 0.24f
        )),
    myth("poppy", "Маковое молоко", "Белые кроны над маковым полем под бирюзовым небом", 0xFFFF3124,
        FortnoxParams(
            spectralProfile = 201, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.ANGELIC_SILK, bloomIntensity = 0.20f,
            bloomRadius = 7.3f, bloomThreshold = 0.68f, bloomSaveLights = 0.93f,
            grainAmount = 0.08f, grainSize = 0.2f
        )),
    myth("beetle", "Жук скарабей", "Медные облака, синева и переливы от нефрита к фиолетовому", 0xFF06DEA3,
        FortnoxParams(
            spectralProfile = 202, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.NATIVE_LIGHT, bloomIntensity = 0.12f,
            bloomRadius = 3.3f, bloomThreshold = 0.74f, bloomSaveLights = 0.93f,
            grainAmount = 0.16f, grainSize = 0.28f
        )),
    myth("candle", "Свеча под водой", "Янтарные тени и голубой огонь на светлых гранях", 0xFF28DEFF,
        FortnoxParams(
            spectralProfile = 203, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.EMBER_SPILL, bloomIntensity = 0.22f,
            bloomRadius = 6.9f, bloomThreshold = 0.58f, bloomSaveLights = 0.93f,
            grainAmount = 0.19f, grainSize = 0.31f
        )),
    myth("eider", "Лебединый пух", "Светлая сирень, абрикосовые блики и тёмные розы", 0xFFE4C5FF,
        FortnoxParams(
            spectralProfile = 204, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.23f,
            bloomRadius = 6.1f, bloomThreshold = 0.70f, bloomSaveLights = 0.93f,
            grainAmount = 0.07f, grainSize = 0.19f
        )),
    myth("eclipse", "Синяя спичка", "Уголь и платина с электрическими синими вспышками", 0xFF1745FF,
        FortnoxParams(
            spectralProfile = 205, shadows = 0.04f, highlights = -0.08f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, bloomIntensity = 0.11f,
            bloomRadius = 2.7f, bloomThreshold = 0.79f, bloomSaveLights = 0.93f,
            grainAmount = 0.24f, grainSize = 0.36f
        )),
)

private fun myth(id: String, name: String, note: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "myth_$id", name = name, subtitle = "Небылицы", filterSubtitle = note,
        stockCode = "MY${params.spectralProfile}", category = PresetCategory.EXPERIMENTAL,
        accentHex = accent, params = params
    )
