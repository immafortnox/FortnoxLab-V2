package com.example

// The palette is entirely in lookingGlassDyes. These finishing passes are optional.
internal fun buildLookingGlassPresets() = listOf(
    lookingGlass("thunder", "Гранатовый гром", "Грозовой кармин и малахит", 0xFFE31A48,
        FortnoxParams(
            spectralProfile = 188, shadows = 0.06f, highlights = -0.10f, filmRollOff = 0.18f,
            halationColorMode = HalationColorMode.CLASSIC_RUBY, halationThreshold = 0.65f,
            halationRadius = 4.7f, halationIntensity = 0.22f, vignette = -0.12f,
            grainAmount = 0.17f, grainSize = 0.28f
        )),
    lookingGlass("peacock", "Павлиний полдень", "Павлинья синева, лайм и огненная листва", 0xFF00C4A8,
        FortnoxParams(
            spectralProfile = 189, contrast = 0.06f, highlights = -0.14f, filmRollOff = 0.22f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED, bloomThreshold = 0.70f,
            bloomRadius = 4.3f, bloomIntensity = 0.16f, bloomDetails = 0.86f,
            bloomSaveLights = 0.92f, grainAmount = 0.21f, grainSize = 0.36f, grainRoughness = 0.61f
        )),
    lookingGlass("gilt", "Золотой зенит", "Золотое небо над ультрамарином", 0xFFFFBC19,
        FortnoxParams(
            spectralProfile = 190, shadows = 0.09f, contrast = 0.04f, filmRollOff = 0.24f,
            bloomGlowMode = BloomGlowMode.GILT_EDGE, bloomIntensity = 0.19f, bloomThreshold = 0.72f,
            bloomRadius = 3.2f, bloomSaveLights = 0.94f, grainAmount = 0.13f, grainSize = 0.22f
        )),
    lookingGlass("umbra", "Чёрная радуга", "Чернильное небо, фуксия и слоновая кость", 0xFFAB28D3,
        FortnoxParams(
            spectralProfile = 191, shadows = 0.055f, highlights = -0.06f, filmRollOff = 0.14f,
            halationColorMode = HalationColorMode.DREAM_VIOLET, halationThreshold = 0.74f,
            halationIntensity = 0.18f, halationRadius = 6.4f, dreamMist = 0.06f,
            grainAmount = 0.16f, grainSize = 0.24f, vignette = -0.15f
        )),
    lookingGlass("fern", "Цветок папоротника", "Морская ночь и светящиеся розовые листья", 0xFFFF609E,
        FortnoxParams(
            spectralProfile = 192, contrast = 0.055f, highlights = -0.08f, filmRollOff = 0.15f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON, bloomIntensity = 0.18f,
            bloomThreshold = 0.59f, bloomRadius = 6.8f, bloomSaveLights = 0.90f,
            halationColorMode = HalationColorMode.NEON_MAGENTA, halationIntensity = 0.12f,
            halationThreshold = 0.64f, grainAmount = 0.10f
        )),
    lookingGlass("plum", "Сливовый шёлк", "Сливовые тени, шалфей и тёплый шёлк", 0xFFA27CA8,
        FortnoxParams(
            spectralProfile = 193, shadows = 0.065f, highlights = -0.11f, filmRollOff = 0.22f,
            bloomGlowMode = BloomGlowMode.ANGELIC_SILK, bloomThreshold = 0.68f,
            bloomRadius = 5.3f, bloomIntensity = 0.16f, bloomSaveLights = 0.94f,
            grainAmount = 0.065f, grainSize = 0.16f
        )),
    lookingGlass("citrus", "Мандариновый лёд", "Ледяная лазурь и мандариновая цедра", 0xFFFF7532,
        FortnoxParams(
            spectralProfile = 194, contrast = 0.045f, highlights = -0.09f, filmRollOff = 0.19f,
            halationColorMode = HalationColorMode.WARM_AMBER, halationThreshold = 0.72f,
            halationRadius = 2.8f, halationIntensity = 0.14f, grainAmount = 0.095f, grainSize = 0.19f
        )),
    lookingGlass("tea", "Чайная роза", "Пудровая роза, тёмный чай и нефрит", 0xFFE5978B,
        FortnoxParams(
            spectralProfile = 195, shadows = 0.045f, highlights = -0.13f, filmRollOff = 0.25f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.14f,
            bloomRadius = 4.6f, bloomThreshold = 0.73f, bloomDetails = 0.91f,
            bloomSaveLights = 0.95f, grainAmount = 0.11f, grainSize = 0.20f, vignette = -0.07f
        ))
)

private fun lookingGlass(id: String, name: String, grade: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "glass_$id", name = name, subtitle = "Зазеркалье", filterSubtitle = grade,
        stockCode = "LG${params.spectralProfile}", category = PresetCategory.EXPERIMENTAL,
        accentHex = accent, params = params,
        previousName = if (id == "gilt") "Золотое дно" else null
    )
