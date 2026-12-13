package com.example

internal fun buildAfterglowPresets(): List<FilmPreset> = listOf(
    // False colour landscapes. Bind the two inks to source hues, independent of framing.
    afterglow("dahlia", "Чёрный георгин", "Вишнёвая листва под ледяным небом", "AG01", 0xFFB51649,
        FortnoxParams(
            spectralProfile = 161,
            exposure = -0.16f, contrast = 0.21f, highlights = -0.14f, filmRollOff = 0.20f,
            hslGreenLum = -0.27f, hslBlueLum = 0.18f, hslBlueHue = -0.31f,
            shadowTintR = 0.06f, shadowTintB = 0.04f, grainAmount = 0.19f, grainSize = 0.28f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(104f, 347f, 73f, 0.33f),
                bandB = SpectralBand(211f, 183f, 52f, 0.26f),
                chemicalBath = ChemicalBath(crystals = 0.26f, runs = 0.09f, scale = 0.31f)
            )
        )),
    afterglow("salt", "Соляное солнце", "Абрикосовое небо и ультрамариновые тени", "AG02", 0xFFFFAA64,
        FortnoxParams(
            spectralProfile = 162,
            brightness = 0.05f, highlights = -0.14f, contrast = 0.12f, hslGreenLum = -0.15f,
            hslYellowSat = -0.25f, shadowTintB = 0.17f, highlightTintR = 0.12f,
            halationIntensity = 0.23f, halationColorMode = HalationColorMode.WARM_AMBER,
            grainAmount = 0.31f, grainRoughness = 0.61f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(207f, 26f, 63f, 0.33f),
                bandB = SpectralBand(99f, 235f, 65f, 0.31f)
            )
        )),
    afterglow("lagoon", "Лунная лагуна", "Сливовое небо и светящаяся мята", "AG03", 0xFF74FFD0,
        FortnoxParams(
            spectralProfile = 163,
            exposure = -0.24f, shadows = -0.08f, hslBlueLum = -0.36f, hslGreenLum = 0.26f,
            shadowTintR = 0.07f, shadowTintB = 0.15f, highlightTintG = 0.09f,
            bloomIntensity = 0.26f, bloomThreshold = 0.64f, bloomSaveLights = 0.88f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(217f, 296f, 64f, 0.29f),
                bandB = SpectralBand(108f, 159f, 72f, 0.28f),
                fluorescence = SpectralBand(98f, 163f, 47f, 0.39f)
            )
        )),
    // Night lights and compact-camera optics.
    afterglow("laser", "Лазерный шёлк", "Алый луч в сине-чёрном стекле", "AG04", 0xFFFD2544,
        FortnoxParams(
            spectralProfile = 164,
            contrast = 0.24f, shadows = -0.12f, highlights = -0.19f, colorDensity = 0.12f,
            hslOrangeHue = -0.39f, hslBlueLum = -0.22f, shadowTintB = 0.11f,
            starDiffIntensity = 0.40f, starDiffThreshold = 0.11f, starDiffAngle = 9f,
            editorial = EditorialEffectsParams(
                starDiffShape = 1, starDiffTone = 2, starDiffSoftness = 0.22f,
                bandA = SpectralBand(18f, 355f, 43f, 0.27f),
                bandB = SpectralBand(182f, 229f, 60f, 0.25f),
                fluorescence = SpectralBand(7f, 352f, 28f, 0.43f)
            )
        )),
    afterglow("disc", "Жидкий диск", "Серебро, сирень и бензиновые блики", "AG05", 0xFFC09BFF,
        FortnoxParams(
            spectralProfile = 165,
            saturation = 0.66f, contrast = 0.14f, highlights = -0.23f, clarity = 0.12f,
            shadowTintG = 0.06f, shadowTintB = 0.10f, highlightTintB = 0.10f,
            hologramIntensity = 0.44f, hologramSpectrum = 0.63f, hologramReach = -0.08f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(233f, 273f, 51f, 0.21f),
                bandB = SpectralBand(62f, 169f, 49f, 0.15f)
            )
        )),
    afterglow("flash", "Манговая вспышка", "Мандариновый свет и фиолетовый контур", "AG06", 0xFFFF771A,
        FortnoxParams(
            spectralProfile = 166,
            contrast = 0.13f, highlights = -0.24f, filmRollOff = 0.25f, hslOrangeSat = 0.14f,
            spectralCrossIntensity = 0.42f, spectralCrossHiHue = 55f, spectralCrossShHue = 55f,
            ccdFlashIntensity = 0.33f, grainAmount = 0.15f, grainSize = 0.21f,
            editorial = EditorialEffectsParams(
                flashFalloff = 0.38f, bandA = SpectralBand(54f, 26f, 32f, 0.27f),
                bandB = SpectralBand(201f, 265f, 62f, 0.22f)
            )
        )),
    // Three print processes: offset inks, iron blue and partial silver reversal.
    afterglow("gum", "Вишнёвая жвачка", "Фуксия и морская краска в два прохода", "AG07", 0xFFFF3185,
        FortnoxParams(
            spectralProfile = 167,
            contrast = 0.18f, fade = 0.06f, hslRedHue = -0.32f, hslBlueHue = -0.41f,
            risographPrint = 0.58f, risographPalette = RisographPalette.PINK_TEAL,
            printScale = 0.42f, grainAmount = 0.17f, grainRoughness = 0.56f,
            editorial = EditorialEffectsParams(
                risoMisregistration = 0.41f, bandA = SpectralBand(22f, 334f, 56f, 0.22f),
                bandB = SpectralBand(121f, 178f, 68f, 0.19f)
            )
        )),
    afterglow("atlas", "Медный атлас", "Берлинская лазурь и медные островки", "AG08", 0xFF196794,
        FortnoxParams(
            spectralProfile = 168,
            saturation = 0.62f, contrast = 0.19f, shadows = 0.07f, highlightTintR = 0.12f,
            shadowTintB = 0.12f, lithoPrint = 0.62f, grainAmount = 0.22f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(28f, 19f, 37f, 0.30f),
                bandB = SpectralBand(184f, 206f, 73f, 0.15f),
                chemicalBath = ChemicalBath(erosion = 0.24f, scale = 0.62f)
            )
        )),
    afterglow("corona", "Коралловая корона", "Коралловые контуры на серебряном фоне", "AG09", 0xFFFF655A,
        FortnoxParams(
            spectralProfile = 169,
            saturation = 0.48f, contrast = 0.16f, highlights = -0.16f, shadowTintG = 0.07f,
            sabattierSolarize = 0.32f, edgeGlowIntensity = 0.24f, edgeGlowStyle = 3,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(212f, 12f, 52f, 0.27f),
                bandB = SpectralBand(90f, 166f, 58f, 0.11f)
            )
        )),
    // Diffusion, coloured spill and water glints.
    afterglow("porcelain", "Маковый фарфор", "Молочный свет и красные акценты", "AG10", 0xFFFFB0AF,
        FortnoxParams(
            spectralProfile = 170,
            brightness = 0.07f, shadows = 0.12f, highlights = -0.22f, filmRollOff = 0.24f,
            saturation = 0.73f, shadowTintB = 0.08f, highlightTintR = 0.08f,
            silkNetIntensity = 0.31f, silkNetGrid = 0.14f, grainAmount = 0.09f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(359f, 3f, 27f, 0.30f),
                bandB = SpectralBand(206f, 218f, 54f, 0.12f)
            )
        )),
    afterglow("iris", "Бархатный ирис", "Фиолетовые лепестки и золотой ореол", "AG11", 0xFF993AFA,
        FortnoxParams(
            spectralProfile = 171,
            exposure = -0.20f, contrast = 0.16f, shadows = -0.11f, vignette = -0.22f,
            hslGreenLum = -0.18f, hslYellowLum = 0.14f, highlightTintR = 0.10f,
            grainAmount = 0.24f, grainSize = 0.34f,
            editorial = EditorialEffectsParams(
                ortonSpillIntensity = 0.38f, ortonSpillTone = 0.06f,
                bandA = SpectralBand(348f, 275f, 41f, 0.31f),
                bandB = SpectralBand(90f, 42f, 59f, 0.24f)
            )
        )),
    afterglow("pool", "Розовый бассейн", "Бирюзовые искры и розовая дымка", "AG12", 0xFF25E5EB,
        FortnoxParams(
            spectralProfile = 172,
            fade = 0.07f, highlights = -0.17f, hslBlueHue = -0.39f, hslCyanLum = 0.12f,
            spectralCrossIntensity = 0.34f, spectralCrossHiHue = 10f, spectralCrossShHue = 338f,
            causticGlint = 0.32f, bloomGlowMode = BloomGlowMode.PEARL_OPAL,
            bloomIntensity = 0.19f, bloomThreshold = 0.73f, bloomSaveLights = 0.93f,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand(213f, 183f, 57f, 0.28f),
                bandB = SpectralBand(49f, 342f, 46f, 0.23f)
            )
        ))
)

private fun afterglow(id: String, name: String, grade: String, code: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "afterglow_$id", name = name, subtitle = "Послесвечение", filterSubtitle = grade,
        stockCode = code, category = PresetCategory.EXPERIMENTAL, accentHex = accent, params = params
    )
