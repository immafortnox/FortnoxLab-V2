package com.example

// The base grade remains available in Color mode. Bands sample source hues in degrees.
internal fun buildReagentPresets(): List<FilmPreset> = listOf(
    reagent("signal", "Малиновый ток", "Фуксия и ночная бирюза", "RX01", 0xFFFA2872,
        FortnoxParams(
            exposure = -0.12f, contrast = 0.17f, highlights = -0.16f,
            shadowTintG = 0.04f, shadowTintB = 0.09f, hslRedHue = -0.34f, hslBlueHue = -0.28f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON, bloomIntensity = 0.19f,
            bloomThreshold = 0.72f, bloomSaveLights = 0.88f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(213f, 177f, 55f, 0.76f),
                bandB = SpectralBand(354f, 331f, 31f, 0.69f),
                fluorescence = SpectralBand(354f, 337f, 27f, 0.49f)
            )
        )),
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
    reagent("xenon", "Ксеноновый лёд", "Холодная вспышка и голубые искры", "RX04", 0xFF69DAFF,
        FortnoxParams(
            warmthShift = -0.17f, highlights = -0.24f, saturation = 0.74f, contrast = 0.12f,
            hslBlueSat = 0.26f, ccdFlashIntensity = 0.31f, ccdFlashTone = -0.56f,
            starDiffIntensity = 0.28f, starDiffThreshold = 0.11f,
            editorial = EditorialEffectsParams(
                flashFalloff = 0.28f, pointIsolation = 0.88f,
                fluorescence = SpectralBand(212f, 190f, 47f, 0.46f)
            )
        )),
    reagent("amber", "Янтарный негатив", "Табачные тени и следы проявки", "RX05", 0xFFD78738,
        FortnoxParams(
            saturation = 0.49f, warmthShift = 0.14f, fade = 0.11f, contrast = 0.13f,
            shadowTintR = 0.06f, highlightTintB = -0.10f, highlights = -0.15f,
            grainAmount = 0.26f, grainRoughness = 0.53f, vignette = -0.16f,
            halationColorMode = HalationColorMode.WARM_AMBER, halationIntensity = 0.18f,
            editorial = EditorialEffectsParams(
                grainChroma = 0.11f,
                chemicalBath = ChemicalBath(crystals = 0.24f, runs = 0.57f, erosion = 0.32f, scale = 0.72f)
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
