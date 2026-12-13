package com.example

internal fun buildFacadePresets(): List<FilmPreset> = listOf(
    facade("arcade", "Лиловая арка", "Бирюзовая листва и лиловые блики", "FC01", 0xFFAF85EF,
        FortnoxParams(
            spectralProfile = 156,
            contrast = 0.18f, shadows = -0.08f, highlights = -0.13f, clarity = 0.09f,
            shadowTintB = 0.10f, highlightTintR = 0.09f, highlightTintB = 0.14f,
            hslGreenHue = 0.43f, hslBlueHue = 0.19f, hslBlueSat = 0.21f,
            starburst = 0.21f, starburstRays = 4, starburstLength = 0.23f,
            starburstThreshold = 0.86f, grainAmount = 0.08f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(108f, 173f, 64f, 0.24f),
                bandB = SpectralBand(36f, 280f, 38f, 0.18f)
            )
        )),
    facade("atrium", "Плазменный атриум", "Малиновый неон и мятное стекло", "FC02", 0xFFFF316F,
        FortnoxParams(
            spectralProfile = 157,
            brightness = 0.04f, fade = 0.09f, highlights = -0.22f, shadows = 0.08f,
            shadowTintR = 0.10f, shadowTintB = 0.19f, highlightTintG = 0.11f,
            highlightTintB = 0.07f, hslBlueHue = 0.36f, hslOrangeHue = -0.36f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, bloomIntensity = 0.42f,
            bloomThreshold = 0.52f, bloomRadius = 7.6f, bloomSaveLights = 0.91f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(222f, 265f, 51f, 0.24f),
                bandB = SpectralBand(23f, 349f, 55f, 0.29f),
                fluorescence = SpectralBand(170f, 158f, 47f, 0.46f)
            )
        )),
    facade("eclipse", "Алое затмение", "Багровое небо и оливковые тени", "FC03", 0xFFCD0815,
        FortnoxParams(
            spectralProfile = 158,
            exposure = -0.13f, contrast = 0.14f, highlights = -0.09f,
            shadowTintG = 0.09f, shadowTintR = 0.05f, highlightTintR = 0.09f,
            highlightTintB = 0.05f, hslBlueLum = -0.48f, hslCyanLum = -0.32f,
            hslGreenLum = -0.21f, hslGreenSat = -0.38f, hslYellowSat = -0.32f,
            bloomIntensity = 0.16f, bloomRadius = 4.6f, bloomThreshold = 0.67f,
            grainAmount = 0.14f, grainSize = 0.23f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(210f, 358f, 72f, 0.34f),
                bandB = SpectralBand(98f, 76f, 67f, 0.14f)
            )
        )),
    facade("oxide", "Оксид меди", "Красный металл и стальная зелень", "FC04", 0xFF007DA8,
        FortnoxParams(
            spectralProfile = 159,
            exposure = -0.18f, contrast = 0.22f, clarity = 0.23f, colorDensity = 0.14f,
            hslOrangeHue = -0.44f, hslRedSat = 0.24f, hslGreenSat = -0.72f,
            hslYellowSat = -0.46f, hslGreenLum = 0.12f, hslBlueLum = -0.26f,
            hslBlueHue = -0.19f, chromaticAberration = 0.13f,
            grainAmount = 0.18f, grainSize = 0.28f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(23f, 5f, 41f, 0.29f),
                bandB = SpectralBand(218f, 201f, 53f, 0.25f),
                fluorescence = SpectralBand(138f, 94f, 24f, 0.35f)
            )
        )),
    facade("marigold", "Ночная календула", "Янтарное свечение и сиреневые облака", "FC05", 0xFFFF9D24,
        FortnoxParams(
            spectralProfile = 160,
            exposure = -0.20f, contrast = 0.15f, highlights = -0.17f, shadows = -0.09f,
            hslGreenLum = -0.22f, hslGreenSat = -0.37f, hslOrangeSat = 0.21f,
            hslRedLum = -0.14f, highlightTintB = 0.10f, highlightTintR = 0.05f,
            halationColorMode = HalationColorMode.PHOENIX_ORANGE, halationIntensity = 0.31f,
            halationThreshold = 0.59f, halationRadius = 5.8f, vignette = -0.27f,
            grainAmount = 0.26f, grainSize = 0.36f, grainRoughness = 0.52f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(219f, 251f, 42f, 0.18f),
                bandB = SpectralBand(13f, 3f, 32f, 0.26f),
                fluorescence = SpectralBand(46f, 38f, 28f, 0.67f)
            )
        ))
)

private fun facade(id: String, name: String, grade: String, code: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "facade_$id", name = name, subtitle = "Фасады", filterSubtitle = grade,
        stockCode = code, category = PresetCategory.EXPERIMENTAL, accentHex = accent, params = params
    )
