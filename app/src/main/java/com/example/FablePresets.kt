package com.example

// Keep the colour transforms independent of the optional optics and print textures.
internal fun buildFablePresets(): List<FilmPreset> = listOf(
    fable("attic", "Свет на чердаке", "Персиковое небо и угольные силуэты", 0xFFEEAA88,
        FortnoxParams(
            spectralProfile = 178, contrast = 0.07f, highlights = -0.08f, filmRollOff = 0.21f,
            bloomGlowMode = BloomGlowMode.PRO_MIST, bloomThreshold = 0.69f,
            bloomIntensity = 0.18f, bloomRadius = 7.1f, bloomSaveLights = 0.91f,
            halationColorMode = HalationColorMode.WARM_AMBER, halationIntensity = 0.13f,
            halationThreshold = 0.73f, grainAmount = 0.15f, grainSize = 0.23f, vignette = -0.13f
        )),
    fable("birch", "Фарфоровый лес", "Кобальтовая тень и абрикосовые кроны", 0xFFF3B4CD,
        FortnoxParams(
            spectralProfile = 179, shadows = 0.10f, highlights = -0.14f, filmRollOff = 0.18f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.24f,
            bloomRadius = 5.8f, bloomThreshold = 0.64f, bloomDetails = 0.84f, bloomSaveLights = 0.93f,
            silkNetIntensity = 0.14f, silkNetWarmth = -0.25f, grainAmount = 0.075f
        )),
    fable("hothouse", "Полуночная оранжерея", "Бирюзовые листья, розовое стекло и золото", 0xFF00BFCA,
        FortnoxParams(
            spectralProfile = 180, contrast = 0.10f, highlights = -0.10f, colorDensity = 0.07f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED, bloomIntensity = 0.19f,
            bloomThreshold = 0.62f, bloomRadius = 3.8f, bloomSaveLights = 0.91f,
            grainAmount = 0.12f, grainSize = 0.26f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(44f, 32f, 25f, 0.37f))
        )),
    fable("cinder", "Пепельный полдень", "Огненная дымка и тёмная олива", 0xFFFF810C,
        FortnoxParams(
            spectralProfile = 181, exposure = -0.10f, highlights = -0.09f, filmRollOff = 0.16f,
            halationColorMode = HalationColorMode.PHOENIX_ORANGE, halationIntensity = 0.29f,
            halationThreshold = 0.48f, halationRadius = 7.2f, dreamMist = 0.085f,
            grainAmount = 0.24f, grainSize = 0.39f, grainRoughness = 0.53f, vignette = -0.17f
        )),
    fable("curtain", "Вишнёвые шторы", "Винные облака, графит и розовый неон", 0xFFC43865,
        FortnoxParams(
            spectralProfile = 182, contrast = 0.08f, highlights = -0.11f, shadows = 0.035f,
            halationColorMode = HalationColorMode.NEON_MAGENTA, halationIntensity = 0.21f,
            halationRadius = 3.1f, halationThreshold = 0.67f, grainAmount = 0.16f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(348f, 320f, 26f, 0.33f))
        )),
    fable("tide", "Серебряный прилив", "Морская глубина и лунное серебро", 0xFF76E8CD,
        FortnoxParams(
            spectralProfile = 183, highlights = -0.16f, filmRollOff = 0.23f,
            bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, bloomIntensity = 0.20f,
            bloomThreshold = 0.71f, bloomSaveLights = 0.94f, causticGlint = 0.22f,
            grainAmount = 0.09f, grainSize = 0.19f
        )),
    fable("rowan", "Снежная рябина", "Белая листва, стальные тени и алые ягоды", 0xFFE52B37,
        FortnoxParams(
            spectralProfile = 184, contrast = 0.08f, highlights = -0.18f, filmRollOff = 0.22f,
            halationColorMode = HalationColorMode.ELECTRIC_CYAN, halationIntensity = 0.15f,
            halationThreshold = 0.69f, grainAmount = 0.21f, grainSize = 0.24f,
            editorial = EditorialEffectsParams(chemicalBath = ChemicalBath(crystals = 0.16f, scale = 0.21f))
        )),
    fable("aurora", "Северное зарево", "Мятное сияние над фиолетовой землёй", 0xFF48F0A2,
        FortnoxParams(
            spectralProfile = 185, shadows = -0.04f, highlights = -0.08f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON, bloomIntensity = 0.22f,
            bloomRadius = 8.2f, bloomThreshold = 0.54f, bloomSaveLights = 0.88f,
            grainAmount = 0.14f, editorial = EditorialEffectsParams(grainChroma = 0.11f)
        )),
    fable("lantern", "Лес фонарей", "Золотые искры в черничной ночи", 0xFFFFBD39,
        FortnoxParams(
            spectralProfile = 186, contrast = 0.09f, highlights = -0.12f, filmRollOff = 0.17f,
            starburst = 0.29f, starburstColorMode = StarburstColorMode.WARM,
            starburstThreshold = 0.86f, starburstRays = 4, starburstLength = 0.19f, starburstAngle = 17f,
            bloomGlowMode = BloomGlowMode.GILT_EDGE, bloomIntensity = 0.21f,
            bloomThreshold = 0.72f, bloomSaveLights = 0.93f, vignette = -0.20f
        )),
    fable("kite", "Бумажный змей", "Коралловая тушь и синяя печать на сливочной бумаге", 0xFFFF6652,
        FortnoxParams(
            spectralProfile = 187, contrast = 0.12f, highlights = -0.07f, fade = 0.045f,
            risographPrint = 0.32f, risographPalette = RisographPalette.ORANGE_INDIGO,
            grainAmount = 0.25f, grainSize = 0.35f, grainRoughness = 0.63f,
            editorial = EditorialEffectsParams(risoMisregistration = 0.25f)
        ))
)

private fun fable(id: String, name: String, grade: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "fable_$id", name = name, subtitle = "Сказки", filterSubtitle = grade,
        stockCode = "FB${params.spectralProfile}", category = PresetCategory.EXPERIMENTAL,
        accentHex = accent, params = params
    )
