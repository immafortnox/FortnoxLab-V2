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
    fable("cinder", "Пепельный полдень", "Огненная дымка и тёмная олива", 0xFFFF810C,
        FortnoxParams(
            spectralProfile = 181, exposure = -0.10f, highlights = -0.09f, filmRollOff = 0.16f,
            halationColorMode = HalationColorMode.PHOENIX_ORANGE, halationIntensity = 0.29f,
            halationThreshold = 0.48f, halationRadius = 7.2f, dreamMist = 0.085f,
            grainAmount = 0.24f, grainSize = 0.39f, grainRoughness = 0.53f, vignette = -0.17f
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
