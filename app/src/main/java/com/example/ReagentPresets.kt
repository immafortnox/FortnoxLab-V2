package com.example

// The base grade remains available in Color mode. Bands sample source hues in degrees.
internal fun buildReagentPresets(): List<FilmPreset> = listOf(
    reagent("salt", "Соляной сад", "Сиреневая листва и кремовый свет", "RX02", 0xFFBEA4EF,
        FortnoxParams(
            brightness = 0.06f, highlights = -0.19f, shadows = 0.15f, fade = 0.08f,
            saturation = 0.78f, warmthShift = 0.08f, shadowTintB = 0.07f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.21f, bloomRadius = 6.2f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(98f, 269f, 64f, 0.86f),
                bandB = SpectralBand(210f, 42f, 51f, 0.62f),
                chemicalBath = ChemicalBath(crystals = 0.31f, scale = 0.24f)
            )
        )),
    reagent("press", "Жар тиража", "Киноварная печать и индиго", "RX03", 0xFFFF5924,
        FortnoxParams(
            contrast = 0.21f, colorDensity = 0.15f, hslOrangeHue = -0.21f,
            shadowTintB = 0.10f, highlightTintR = 0.06f, highlights = -0.12f,
            risographPrint = 0.49f, risographPalette = RisographPalette.ORANGE_INDIGO,
            printScale = 0.36f, grainAmount = 0.19f, grainSize = 0.32f,
            editorial = EditorialEffectsParams(
                risoMisregistration = 0.26f, bandA = SpectralBand(85f, 13f, 60f, 0.68f),
                chemicalBath = ChemicalBath(crystals = 0.15f, erosion = 0.36f, scale = 0.58f)
            )
        )),
    reagent("lichen", "Светящийся мох", "Фосфорная зелень и сливовые тени", "RX06", 0xFFBCEB45,
        FortnoxParams(
            exposure = -0.16f, colorDensity = 0.12f, shadows = -0.07f, highlights = -0.11f,
            shadowTintR = 0.08f, shadowTintB = 0.12f, hslGreenHue = -0.32f,
            hslYellowLum = 0.12f, grainAmount = 0.13f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(215f, 284f, 62f, 0.80f),
                bandB = SpectralBand(116f, 81f, 55f, 0.64f),
                fluorescence = SpectralBand(97f, 78f, 48f, 0.37f),
                chemicalBath = ChemicalBath(crystals = 0.18f, scale = 0.34f)
            )
        ))
)

private fun reagent(id: String, name: String, grade: String, code: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "reagent_$id", name = name, subtitle = "Реактив", filterSubtitle = grade,
        stockCode = code, category = PresetCategory.EXPERIMENTAL, accentHex = accent, params = params
    )
