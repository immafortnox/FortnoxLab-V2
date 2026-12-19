package com.example

// The palette lives in the spectral profile. Texture and light scatter are optional.
internal fun buildDistrictPresets(): List<FilmPreset> = listOf(
    district("pool", "Лавандовая эмаль", "Лавандовая дымка и изумрудная эмаль", "DS02", 0xFFAD9DD9,
        FortnoxParams(
            spectralProfile = 174, shadows = 0.07f, highlights = -0.10f, fade = 0.025f,
            grainAmount = 0.32f, grainSize = 0.25f, grainRoughness = 0.57f, grainHighlights = 0.42f,
            grainMidtones = 0.81f, grainShadows = 0.47f,
            editorial = EditorialEffectsParams(grainChroma = 0.23f)
        )),
    district("courtyard", "Сиреневый двор", "Фиолетовый сумрак и мятный свет", "DS03", 0xFF6840A3,
        FortnoxParams(
            spectralProfile = 175, exposure = -0.10f, shadows = 0.055f, highlights = -0.08f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED, bloomIntensity = 0.28f,
            bloomThreshold = 0.55f, bloomRadius = 6.5f, bloomDetails = 0.82f, bloomSaveLights = 0.87f,
            grainAmount = 0.11f, grainSize = 0.23f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(169f, 161f, 32f, 0.24f))
        )),
    district("towers", "Башни из льда", "Барвинковая лазурь и лимонная листва", "DS05", 0xFF7193FF,
        FortnoxParams(
            spectralProfile = 177, brightness = 0.035f, highlights = -0.13f, filmRollOff = 0.16f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.30f,
            bloomThreshold = 0.65f, bloomRadius = 7.4f, bloomSaveLights = 0.92f,
            grainAmount = 0.20f, grainSize = 0.27f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(188f, 181f, 23f, 0.33f))
        ))
)

private fun district(id: String, name: String, grade: String, code: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "district_$id", name = name, subtitle = "Кварталы", filterSubtitle = grade,
        stockCode = code, category = PresetCategory.EXPERIMENTAL, accentHex = accent, params = params,
        previousName = if (id == "pool") "Аквапарк" else null
    )
