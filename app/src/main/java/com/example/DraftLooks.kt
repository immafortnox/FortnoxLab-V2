package com.example

// Drafts store the rendered settings, not the strength-100 effect baseline.
// Resolve only the requested ID. Never enumerate these in the picker or search.
// Calibrations from 934d788 (formerly hidden) and cedad3e (last visible).
internal object DraftLooks {
    private fun look(id: String, name: String, accent: Long, params: FortnoxParams) =
        FilmPreset(id, name, "", "", "", PresetCategory.ALL, accent, params)

    fun resolve(id: String): FilmPreset? = when (id) {
        "nordic_pine_cabin" -> look(id, "Кедровый бор", 0xff388e9cL, FortnoxParams(
            halationRadius = 4.8f, halationIntensity = 0.24f, halationWarmth = 0.48f,
            halationBackgroundGain = 0.58f, halationSmoothness = 0.7f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.WARM_AMBER, bloomRadius = 5.2f, bloomIntensity = 0.24f,
            bloomDetails = 0.72f, bloomSaveLights = 0.84f, dreamMist = 0.08f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL, grainAmount = 0.16f, grainSize = 0.22f,
            grainResolution = 0.68f, grainShadows = 0.46f, grainMidtones = 0.6f, grainHighlights = 0.24f,
            grainRoughness = 0.36f, sharpness = 0.12f, filmRollOff = 0.44f, filmChemistry = 1.06f,
            channelShiftIntensity = 0.88f, vignette = -0.1f, devContrastBoost = 0.15f, devGamma = -0.02f,
            devColorSeparation = 0.28f, compWhitePoint = 0.98f, compTonalRange = 0.54f, compImpact = 0.36f,
            printPaperProfile = PrintPaperProfile.KODAK_ENDURA, printTonalContrast = 0.16f,
            colorHeadYellowBlue = 0.0108f, colorHeadMagentaGreen = 0.0064f, colorHeadCyanRed = -0.012f,
            colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f, colorHeadHighlightsTone = 0.48f,
            colorHeadPreserveExposure = 0.9f, exposure = 0.01f, brightness = 0.01f, contrast = 0.13f,
            highlights = -0.2f, shadows = 0.16f, warmthShift = -0.06f, tintShift = -0.04f, saturation = 1.15f,
            colorDensity = 0.26f, subtractiveDepth = 0.26f, fade = 0.03f, shadowTintR = -0.1f,
            shadowTintG = 0.06f, shadowTintB = 0.14f, highlightTintR = 0.1f, highlightTintG = 0.08f,
            highlightTintB = 0.06f, hslRedSat = 0.22f, hslOrangeSat = 0.22f, hslOrangeLum = 0.04f,
            hslYellowHue = -0.12f, hslGreenHue = 0.16f, hslCyanHue = -0.06f, hslCyanSat = 0.26f,
            hslBlueHue = -0.1f, hslBlueSat = 0.2f, hslBlueLum = -0.08f, curveMasterBlack = 0.02f,
            curveMasterHighlights = 0.74f, curveRedHighlights = 0.76f, curveBlueShadows = 0.28f
        ))
        "solaris_copper_teal" -> look(id, "Солярис", 0xffff6b35L, FortnoxParams(
            halationThreshold = 0.54f, halationRadius = 5.2f, halationIntensity = 0.3f, halationWarmth = 0.54f,
            halationBackgroundGain = 0.58f, halationSmoothness = 0.7f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.WARM_AMBER, bloomThreshold = 0.52f, bloomRadius = 5.2f,
            bloomIntensity = 0.26f, bloomDetails = 0.66f, bloomSaveLights = 0.8f, dreamMist = 0.08f,
            bloomGlowMode = BloomGlowMode.GOLD_HOUR, grainAmount = 0.15f, grainSize = 0.22f,
            grainResolution = 0.68f, grainShadows = 0.46f, grainMidtones = 0.6f, grainHighlights = 0.24f,
            anamorphicStreak = 0.18f, filmRollOff = 0.42f, vignette = -0.12f, devContrastBoost = 0.16f,
            devGamma = -0.02f, devColorSeparation = 0.24f, compWhitePoint = 0.98f, compTonalRange = 0.54f,
            compImpact = 0.22f, printPaperProfile = PrintPaperProfile.KODAK_ENDURA, printTonalContrast = 0.16f,
            colorHeadYellowBlue = -0.028800001f, colorHeadCyanRed = 0.032f, colorHeadShadowsTone = 0.58f,
            colorHeadMidtonesTone = 0.54f, colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f,
            exposure = 0.01f, contrast = 0.15f, highlights = -0.2f, shadows = 0.14f, warmthShift = 0.16f,
            saturation = 1.16f, colorDensity = 0.26f, subtractiveDepth = 0.26f, shadowTintR = -0.12f,
            shadowTintG = 0.07f, shadowTintB = 0.15f, highlightTintR = 0.18f, highlightTintG = 0.1f,
            highlightTintB = -0.08f, hslRedSat = 0.2f, hslOrangeSat = 0.22f, hslYellowHue = -0.12f,
            hslYellowSat = 0.2f, hslCyanHue = -0.05f, hslCyanSat = 0.24f, hslBlueHue = -0.08f,
            hslBlueSat = 0.22f, curveRedHighlights = 0.77f, curveBlueShadows = 0.28f
        ))
        "shibuya_cyber_rain" -> look(id, "Токио после дождя", 0xffff24d4L, FortnoxParams(
            halationThreshold = 0.48f, halationRadius = 7.0f, halationIntensity = 0.36f, halationWarmth = 0.36f,
            halationBackgroundGain = 0.76f, halationSmoothness = 0.82f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.NEON_MAGENTA, bloomThreshold = 0.44f, bloomRadius = 7.4f,
            bloomIntensity = 0.34f, bloomDetails = 0.54f, bloomSaveLights = 0.84f, dreamMist = 0.2f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON, grainAmount = 0.2f, grainSize = 0.22f,
            grainResolution = 0.72f, grainShadows = 0.64f, grainMidtones = 0.56f, grainHighlights = 0.24f,
            grainRoughness = 0.36f, spectralProfile = 35, rainyGlassIntensity = 0.28f, rainyGlassCenter = 0.58f,
            rainyGlassGlow = 0.64f, rainyGlassTone = 1, starburst = 0.26f, starburstRays = 4,
            starburstLength = 0.48f, starburstThreshold = 0.78f, starburstColorMode = StarburstColorMode.CYAN,
            filmRollOff = 0.48f, vignette = -0.18f, devContrastBoost = 0.15f, devGamma = -0.01f,
            devColorSeparation = 0.3f, compWhitePoint = 0.98f, compTonalRange = 0.54f, compImpact = 0.22f,
            printTonalContrast = 0.12f, colorHeadYellowBlue = 0.014400001f, colorHeadMagentaGreen = -0.0224f,
            colorHeadCyanRed = -0.016f, colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f,
            colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f, exposure = 0.01f,
            contrast = 0.17f, highlights = -0.18f, shadows = 0.1f, warmthShift = -0.08f, tintShift = 0.14f,
            saturation = 1.24f, colorDensity = 0.26f, subtractiveDepth = 0.26f, fade = 0.014f,
            shadowTintR = -0.06f, shadowTintG = 0.04f, shadowTintB = 0.16f, highlightTintR = 0.14f,
            highlightTintG = 0.06f, highlightTintB = 0.14f, hslRedSat = 0.24f, hslCyanSat = 0.28f,
            hslBlueSat = 0.22f, curveMasterBlack = 0.01f, curveMasterShadows = 0.24f,
            curveMasterHighlights = 0.78f
        ))
        "fluted_gallery_glass" -> look(id, "Жалюзи", 0xff8fd3e8L, FortnoxParams(
            halationThreshold = 0.62f, halationIntensity = 0.14f, halationWarmth = 0.36f,
            halationBackgroundGain = 0.78f, halationSmoothness = 0.84f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.WARM_AMBER, bloomRadius = 5.8f, bloomIntensity = 0.22f,
            bloomDetails = 0.76f, bloomSaveLights = 0.88f, dreamMist = 0.08f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL,
            editorial = EditorialEffectsParams(
                frostedGlassPattern = 1, frostedGlassScale = -0.04f
            ), grainAmount = 0.16f, grainSize = 0.28f, grainResolution = 0.78f, grainShadows = 0.54f,
            grainMidtones = 0.42f, grainHighlights = 0.24f, grainRoughness = 0.36f, sharpness = 0.08f,
            spectralProfile = 60, frostedGlass = 0.68f, filmRollOff = 0.44f, vignette = -0.1f,
            devContrastBoost = 0.1f, devGamma = 0.01f, devColorSeparation = 0.26f, compWhitePoint = 0.98f,
            compTonalRange = 0.54f, compImpact = 0.22f, printTonalContrast = 0.08f,
            colorHeadYellowBlue = 0.0036000002f, colorHeadMagentaGreen = 0.0032f, colorHeadCyanRed = -0.004f,
            colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f, colorHeadHighlightsTone = 0.48f,
            colorHeadPreserveExposure = 0.9f, exposure = 0.04f, contrast = 0.12f, clarity = 0.06f,
            highlights = -0.2f, shadows = 0.14f, warmthShift = -0.02f, tintShift = -0.02f, saturation = 1.04f,
            colorDensity = 0.22f, subtractiveDepth = 0.22f, fade = 0.024f, shadowTintR = -0.03f,
            shadowTintG = 0.03f, shadowTintB = 0.06f, highlightTintR = 0.06f, highlightTintG = 0.04f,
            curveMasterBlack = 0.012f, curveMasterShadows = 0.23f, curveMasterHighlights = 0.77f
        ))
        "apricot_negative" -> look(id, "Абрикосовый свет", 0xffe38d69L, FortnoxParams(
            grainAmount = 0.2f, grainSize = 0.21f, grainShadows = 0.2f, grainRoughness = 0.25f,
            spectralProfile = 117, softFocusDiffusion = 0.06f, filmRollOff = 0.42f, contrast = 0.09f,
            highlights = -0.17f, curveMasterBlack = 0.01f, curveMasterShadows = 0.215f,
            curveMasterMidtones = 0.507f, curveMasterHighlights = 0.771f, curveMasterWhite = 0.988f
        ))
        "silver_yucca" -> look(id, "Серебряная юкка", 0xff588887L, FortnoxParams(
            grainAmount = 0.36f, grainSize = 0.39f, grainShadows = 0.36f, grainMidtones = 0.8f,
            grainRoughness = 0.51f, spectralProfile = 125, filmRollOff = 0.12f, vignette = -0.16f,
            contrast = 0.11f, clarity = 0.12f
        ))
        "rose_chrome" -> look(id, "Розовый хром", 0xffe74496L, FortnoxParams(
            bloomThreshold = 0.55f, bloomIntensity = 0.36f, bloomGlowMode = BloomGlowMode.GILT_EDGE,
            grainAmount = 0.19f, spectralProfile = 142, filmRollOff = 0.22f, highlights = -0.1f
        ))
        "jellyfish" -> look(id, "Медуза", 0xff46d2ffL, FortnoxParams(
            bloomThreshold = 0.48f, bloomIntensity = 0.32f, dreamMist = 0.28f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED,
            editorial = EditorialEffectsParams(
                mistScatter = 0.75f
            ), grainAmount = 0.15f, spectralProfile = 149, filmRollOff = 0.18f, highlights = -0.09f
        ))
        "reagent_press" -> look(id, "Жар тиража", 0xffff5924L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 85.0f, target = 13.0f, width = 60.0f, amount = 0.68f
                ),
                chemicalBath = ChemicalBath(
                    crystals = 0.15f, erosion = 0.36f, scale = 0.58f
                ), risoMisregistration = 0.26f
            ), grainAmount = 0.19f, risographPrint = 0.49f, risographPalette = RisographPalette.ORANGE_INDIGO,
            printScale = 0.36f, contrast = 0.21f, highlights = -0.12f, colorDensity = 0.15f, shadowTintB = 0.1f,
            highlightTintR = 0.06f, hslOrangeHue = -0.21f
        ))
        "facade_arcade" -> look(id, "Лиловая арка", 0xffaf85efL, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 108.0f, target = 173.0f, width = 64.0f, amount = 0.24f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 36.0f, target = 280.0f, width = 38.0f, amount = 0.18f
                )
            ), grainAmount = 0.08f, spectralProfile = 156, starburst = 0.21f, starburstRays = 4,
            starburstLength = 0.23f, starburstThreshold = 0.86f, contrast = 0.18f, clarity = 0.09f,
            highlights = -0.13f, shadows = -0.08f, shadowTintB = 0.1f, highlightTintR = 0.09f,
            highlightTintB = 0.14f, hslGreenHue = 0.43f, hslBlueHue = 0.19f, hslBlueSat = 0.21f
        ))
        "facade_oxide" -> look(id, "Оксид меди", 0xff007da8L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 23.0f, target = 5.0f, width = 41.0f, amount = 0.29f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 218.0f, target = 201.0f, width = 53.0f, amount = 0.25f
                ),
                fluorescence = SpectralBand.UV.copy(
                    source = 138.0f, target = 94.0f, width = 24.0f, amount = 0.35f
                )
            ), grainAmount = 0.18f, grainSize = 0.28f, chromaticAberration = 0.13f, spectralProfile = 159,
            exposure = -0.18f, contrast = 0.22f, clarity = 0.23f, colorDensity = 0.14f, hslRedSat = 0.24f,
            hslOrangeHue = -0.44f, hslYellowSat = -0.46f, hslGreenSat = -0.72f, hslGreenLum = 0.12f,
            hslBlueHue = -0.19f, hslBlueLum = -0.26f
        ))
        "afterglow_flash" -> look(id, "Манговая вспышка", 0xffff771aL, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 54.0f, target = 26.0f, width = 32.0f, amount = 0.27f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 201.0f, target = 265.0f, width = 62.0f, amount = 0.22f
                ), flashFalloff = 0.38f
            ), grainAmount = 0.15f, grainSize = 0.21f, spectralProfile = 166, spectralCrossIntensity = 0.42f,
            spectralCrossHiHue = 55.0f, spectralCrossShHue = 55.0f, ccdFlashIntensity = 0.33f,
            filmRollOff = 0.25f, contrast = 0.13f, highlights = -0.24f, hslOrangeSat = 0.14f
        ))
        "afterglow_gum" -> look(id, "Вишнёвая жвачка", 0xffff3185L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 22.0f, target = 334.0f, width = 56.0f, amount = 0.22f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 121.0f, target = 178.0f, width = 68.0f, amount = 0.19f
                ), risoMisregistration = 0.41f
            ), grainAmount = 0.17f, grainRoughness = 0.56f, spectralProfile = 167, risographPrint = 0.58f,
            printScale = 0.42f, contrast = 0.18f, fade = 0.06f, hslRedHue = -0.32f, hslBlueHue = -0.41f
        ))
        "afterglow_atlas" -> look(id, "Медный атлас", 0xff196794L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 28.0f, target = 19.0f, width = 37.0f, amount = 0.3f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 184.0f, target = 206.0f, width = 73.0f, amount = 0.15f
                ),
                chemicalBath = ChemicalBath(
                    erosion = 0.24f, scale = 0.62f
                )
            ), grainAmount = 0.22f, spectralProfile = 168, lithoPrint = 0.62f, contrast = 0.19f,
            shadows = 0.07f, saturation = 0.62f, shadowTintB = 0.12f, highlightTintR = 0.12f
        ))
        "afterglow_iris" -> look(id, "Бархатный ирис", 0xff993afaL, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 348.0f, target = 275.0f, width = 41.0f, amount = 0.31f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 90.0f, target = 42.0f, width = 59.0f, amount = 0.24f
                ), ortonSpillIntensity = 0.38f, ortonSpillTone = 0.06f
            ), grainAmount = 0.24f, grainSize = 0.34f, spectralProfile = 171, vignette = -0.22f,
            exposure = -0.2f, contrast = 0.16f, shadows = -0.11f, highlightTintR = 0.1f, hslYellowLum = 0.14f,
            hslGreenLum = -0.18f
        ))
        "afterglow_pool" -> look(id, "Розовый бассейн", 0xff25e5ebL, FortnoxParams(
            bloomThreshold = 0.73f, bloomIntensity = 0.19f, bloomSaveLights = 0.93f,
            bloomGlowMode = BloomGlowMode.PEARL_OPAL,
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 213.0f, target = 183.0f, width = 57.0f, amount = 0.28f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 49.0f, target = 342.0f, width = 46.0f, amount = 0.23f
                )
            ), spectralProfile = 172, causticGlint = 0.32f, spectralCrossIntensity = 0.34f,
            spectralCrossHiHue = 10.0f, spectralCrossShHue = 338.0f, highlights = -0.17f, fade = 0.07f,
            hslCyanLum = 0.12f, hslBlueHue = -0.39f
        ))
        "district_snow" -> look(id, "Рубиновый снег", 0xffd62345L, FortnoxParams(
            halationThreshold = 0.57f, halationRadius = 3.4f, halationIntensity = 0.22f, bloomThreshold = 0.63f,
            bloomRadius = 4.1f, bloomIntensity = 0.2f, bloomSaveLights = 0.9f,
            bloomGlowMode = BloomGlowMode.NATIVE_LIGHT,
            editorial = EditorialEffectsParams(
                fluorescence = SpectralBand.UV.copy(
                    source = 353.0f, target = 351.0f, width = 27.0f, amount = 0.32f
                )
            ), spectralProfile = 173, filmRollOff = 0.23f, contrast = 0.09f, highlights = -0.11f
        ))
        "district_octane" -> look(id, "Высокий октан", 0xffff4719L, FortnoxParams(
            halationThreshold = 0.52f, halationRadius = 5.4f, halationIntensity = 0.38f,
            halationBackgroundGain = 0.28f, halationColorMode = HalationColorMode.PHOENIX_ORANGE,
            editorial = EditorialEffectsParams(
                fluorescence = SpectralBand.UV.copy(
                    source = 9.0f, target = 7.0f, width = 22.0f, amount = 0.37f
                )
            ), grainAmount = 0.23f, grainSize = 0.29f, grainRoughness = 0.48f, spectralProfile = 176,
            filmRollOff = 0.28f, contrast = 0.1f, highlights = -0.15f
        ))
        "fable_birch" -> look(id, "Фарфоровый лес", 0xfff3b4cdL, FortnoxParams(
            bloomThreshold = 0.64f, bloomRadius = 5.8f, bloomIntensity = 0.24f, bloomDetails = 0.84f,
            bloomSaveLights = 0.93f, bloomGlowMode = BloomGlowMode.PEARL_OPAL, grainAmount = 0.075f,
            spectralProfile = 179, silkNetIntensity = 0.14f, silkNetWarmth = -0.25f, filmRollOff = 0.18f,
            highlights = -0.14f, shadows = 0.1f
        ))
        "fable_hothouse" -> look(id, "Полуночная оранжерея", 0xff00bfcaL, FortnoxParams(
            bloomThreshold = 0.62f, bloomRadius = 3.8f, bloomIntensity = 0.19f, bloomSaveLights = 0.91f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED,
            editorial = EditorialEffectsParams(
                fluorescence = SpectralBand.UV.copy(
                    source = 44.0f, target = 32.0f, width = 25.0f, amount = 0.37f
                )
            ), grainAmount = 0.12f, grainSize = 0.26f, spectralProfile = 180, contrast = 0.1f,
            highlights = -0.1f, colorDensity = 0.07f
        ))
        "fable_curtain" -> look(id, "Вишнёвые шторы", 0xffc43865L, FortnoxParams(
            halationThreshold = 0.67f, halationRadius = 3.1f, halationIntensity = 0.21f,
            halationColorMode = HalationColorMode.NEON_MAGENTA,
            editorial = EditorialEffectsParams(
                fluorescence = SpectralBand.UV.copy(
                    source = 348.0f, target = 320.0f, width = 26.0f, amount = 0.33f
                )
            ), grainAmount = 0.16f, spectralProfile = 182, contrast = 0.08f, highlights = -0.11f,
            shadows = 0.035f
        ))
        "fable_tide" -> look(id, "Серебряный прилив", 0xff76e8cdL, FortnoxParams(
            bloomThreshold = 0.71f, bloomIntensity = 0.2f, bloomSaveLights = 0.94f,
            bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, grainAmount = 0.09f, grainSize = 0.19f,
            spectralProfile = 183, causticGlint = 0.22f, filmRollOff = 0.23f, highlights = -0.16f
        ))
        "fable_rowan" -> look(id, "Снежная рябина", 0xffe52b37L, FortnoxParams(
            halationThreshold = 0.69f, halationIntensity = 0.15f,
            halationColorMode = HalationColorMode.ELECTRIC_CYAN,
            editorial = EditorialEffectsParams(
                chemicalBath = ChemicalBath(
                    crystals = 0.16f, scale = 0.21f
                )
            ), grainAmount = 0.21f, grainSize = 0.24f, spectralProfile = 184, filmRollOff = 0.22f,
            contrast = 0.08f, highlights = -0.18f
        ))
        "fable_aurora" -> look(id, "Северное зарево", 0xff48f0a2L, FortnoxParams(
            bloomRadius = 8.2f, bloomIntensity = 0.22f, bloomSaveLights = 0.88f,
            bloomGlowMode = BloomGlowMode.CYBER_NEON,
            editorial = EditorialEffectsParams(
                grainChroma = 0.11f
            ), grainAmount = 0.14f, spectralProfile = 185, highlights = -0.08f, shadows = -0.04f
        ))
        "fable_lantern" -> look(id, "Лес фонарей", 0xffffbd39L, FortnoxParams(
            bloomThreshold = 0.72f, bloomIntensity = 0.21f, bloomSaveLights = 0.93f,
            bloomGlowMode = BloomGlowMode.GILT_EDGE, spectralProfile = 186, starburst = 0.29f,
            starburstRays = 4, starburstLength = 0.19f, starburstAngle = 17.0f, starburstThreshold = 0.86f,
            starburstColorMode = StarburstColorMode.WARM, filmRollOff = 0.17f, vignette = -0.2f,
            contrast = 0.09f, highlights = -0.12f
        ))
        "fjord_prismatic_chrome" -> look(id, "Фьорд", 0xff00f5d4L, FortnoxParams(
            halationThreshold = 0.5f, halationRadius = 5.4f, halationIntensity = 0.36f, halationWarmth = 0.44f,
            halationBackgroundGain = 0.58f, halationSmoothness = 0.74f, halationBlueCompensation = 0.44f,
            bloomThreshold = 0.5f, bloomIntensity = 0.34f, bloomDetails = 0.66f, bloomSaveLights = 0.82f,
            dreamMist = 0.1f, bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, grainAmount = 0.16f,
            grainSize = 0.24f, grainResolution = 0.68f, grainShadows = 0.46f, grainMidtones = 0.6f,
            grainHighlights = 0.24f, starburst = 0.28f, lomoAstigmatism = 0.22f, filmRollOff = 0.42f,
            filmChemistry = 0.84f, channelShiftIntensity = 0.86f, vignette = -0.12f, devContrastBoost = 0.16f,
            devGamma = -0.02f, devColorSeparation = 0.28f, compWhitePoint = 0.98f, compTonalRange = 0.54f,
            compImpact = 0.22f, printPaperProfile = PrintPaperProfile.KODAK_ENDURA, printTonalContrast = 0.16f,
            colorHeadYellowBlue = -0.014400001f, colorHeadMagentaGreen = -0.019199999f,
            colorHeadCyanRed = 0.016f, colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f,
            colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f, exposure = 0.01f,
            contrast = 0.15f, highlights = -0.2f, shadows = 0.14f, warmthShift = 0.08f, tintShift = 0.12f,
            saturation = 1.18f, colorDensity = 0.24f, subtractiveDepth = 0.24f, shadowTintR = 0.07f,
            shadowTintG = 0.02f, shadowTintB = 0.12f, highlightTintR = 0.16f, highlightTintG = 0.12f,
            highlightTintB = 0.08f
        ))
        "terracotta_night_1600" -> look(id, "Терракота", 0xffb84a30L, FortnoxParams(
            halationThreshold = 0.48f, halationRadius = 6.0f, halationIntensity = 0.32f, halationWarmth = 0.56f,
            halationBackgroundGain = 0.58f, halationSmoothness = 0.7f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.WARM_AMBER, bloomThreshold = 0.52f, bloomRadius = 6.2f,
            bloomIntensity = 0.2f, bloomDetails = 0.66f, bloomSaveLights = 0.8f, dreamMist = 0.07f,
            bloomGlowMode = BloomGlowMode.GOLD_HOUR, grainAmount = 0.36f, grainSize = 0.34f,
            grainResolution = 0.64f, grainShadows = 0.82f, grainMidtones = 0.72f, grainHighlights = 0.24f,
            grainRoughness = 0.54f, spectralProfile = 5, filmRollOff = 0.54f, vignette = -0.14f,
            devContrastBoost = 0.12f, devGamma = 0.01f, devColorSeparation = 0.22f, compWhitePoint = 0.98f,
            compTonalRange = 0.54f, compImpact = 0.22f, printTonalContrast = 0.06f,
            colorHeadYellowBlue = -0.014400001f, colorHeadMagentaGreen = -0.0064f, colorHeadCyanRed = 0.016f,
            colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f, colorHeadHighlightsTone = 0.48f,
            colorHeadPreserveExposure = 0.9f, brightness = 0.01f, contrast = 0.12f, highlights = -0.22f,
            shadows = 0.14f, warmthShift = 0.08f, tintShift = 0.04f, saturation = 1.1f, colorDensity = 0.24f,
            subtractiveDepth = 0.24f, fade = 0.06f, shadowTintR = 0.08f, shadowTintG = -0.01f,
            shadowTintB = -0.04f, highlightTintR = 0.14f, highlightTintG = 0.06f, highlightTintB = -0.05f,
            hslRedHue = 0.04f, hslRedSat = 0.26f, hslOrangeHue = -0.04f, hslOrangeSat = 0.24f,
            hslGreenHue = -0.22f, hslGreenSat = -0.12f, hslBlueHue = 0.06f, hslBlueSat = 0.22f,
            curveMasterBlack = 0.03f, curveMasterHighlights = 0.74f, curveRedShadows = 0.27f
        ))
        "amber_prism_editorial" -> look(id, "Янтарная грань", 0xffe69d38L, FortnoxParams(
            halationIntensity = 0.22f, halationWarmth = 0.64f, halationBackgroundGain = 0.58f,
            halationSmoothness = 0.7f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.WARM_AMBER, bloomRadius = 5.8f, bloomIntensity = 0.26f,
            bloomDetails = 0.72f, bloomSaveLights = 0.86f, dreamMist = 0.08f,
            bloomGlowMode = BloomGlowMode.CRYSTAL_MIST, grainAmount = 0.14f, grainSize = 0.2f,
            grainResolution = 0.74f, grainShadows = 0.56f, grainMidtones = 0.5f, grainHighlights = 0.24f,
            grainRoughness = 0.28f, sharpness = 0.14f, spectralProfile = 19, causticGlint = 0.62f,
            filmRollOff = 0.46f, vignette = -0.08f, vignetteSize = 0.64f, vignetteFeather = 0.74f,
            devContrastBoost = 0.16f, devColorSeparation = 0.28f, compWhitePoint = 0.98f,
            compTonalRange = 0.54f, compImpact = 0.22f, printPaperProfile = PrintPaperProfile.KODAK_ENDURA,
            printTonalContrast = 0.12f, colorHeadYellowBlue = -0.025200002f, colorHeadMagentaGreen = 0.0032f,
            colorHeadCyanRed = 0.028f, colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f,
            colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f, exposure = 0.02f,
            brightness = 0.01f, contrast = 0.15f, clarity = 0.08f, highlights = -0.18f, shadows = 0.16f,
            warmthShift = 0.14f, tintShift = -0.02f, saturation = 1.16f, colorDensity = 0.24f,
            subtractiveDepth = 0.24f, fade = 0.03f, shadowTintR = -0.08f, shadowTintG = 0.06f,
            shadowTintB = 0.1f, highlightTintR = 0.14f, highlightTintG = 0.1f, highlightTintB = -0.04f,
            hslRedHue = 0.04f, hslRedSat = 0.2f, hslOrangeHue = 0.02f, hslOrangeSat = 0.24f,
            hslOrangeLum = 0.06f, hslYellowHue = -0.08f, hslYellowSat = 0.2f, hslYellowLum = 0.04f,
            hslGreenHue = 0.1f, hslGreenSat = 0.14f, hslCyanHue = -0.04f, hslCyanSat = 0.22f,
            hslBlueHue = -0.08f, hslBlueSat = 0.16f, hslBlueLum = -0.06f, curveMasterBlack = 0.015f,
            curveMasterHighlights = 0.77f, curveRedHighlights = 0.79f, curveBlueShadows = 0.27f
        ))
        "scarlet_garden_bicycle" -> look(id, "Багряный сад", 0xffff3d00L, FortnoxParams(
            halationThreshold = 0.42f, halationRadius = 6.8f, halationIntensity = 0.42f, halationWarmth = 0.64f,
            halationBackgroundGain = 0.78f, halationSmoothness = 0.84f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.PHOENIX_ORANGE, bloomThreshold = 0.44f, bloomRadius = 6.8f,
            bloomIntensity = 0.4f, bloomDetails = 0.72f, bloomSaveLights = 0.84f, dreamMist = 0.16f,
            bloomGlowMode = BloomGlowMode.ORTON_DREAM,
            editorial = EditorialEffectsParams(
                grainChroma = 0.68f, ortonSpillIntensity = 0.48f
            ), grainAmount = 0.44f, grainSize = 0.4f, grainResolution = 0.66f, grainShadows = 0.82f,
            grainMidtones = 0.68f, grainHighlights = 0.24f, grainRoughness = 0.6f, sharpness = 0.08f,
            spectralProfile = 64, spectralCrossIntensity = 0.54f, spectralCrossHiHue = 30.0f,
            spectralCrossShHue = 24.0f, filmRollOff = 0.46f, vignette = -0.22f, devContrastBoost = 0.16f,
            devColorSeparation = 0.36f, compWhitePoint = 0.98f, compTonalRange = 0.54f, compImpact = 0.22f,
            printPaperProfile = PrintPaperProfile.KODAK_ENDURA, printTonalContrast = 0.14f,
            colorHeadYellowBlue = -0.009000001f, colorHeadMagentaGreen = -0.0128f,
            colorHeadCyanRed = 0.010000001f, colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f,
            colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f, contrast = 0.2f, clarity = 0.14f,
            highlights = -0.24f, shadows = 0.08f, warmthShift = 0.05f, tintShift = 0.08f, saturation = 1.38f,
            colorDensity = 0.48f, subtractiveDepth = 0.44f, fade = 0.012f, shadowTintR = -0.1f,
            shadowTintG = 0.06f, shadowTintB = 0.22f, highlightTintR = 0.22f, highlightTintG = 0.08f,
            highlightTintB = 0.04f, hslRedHue = 0.02f, hslRedSat = 0.48f, hslOrangeSat = 0.44f,
            hslYellowSat = 0.42f, hslGreenHue = -0.14f, hslGreenSat = 0.28f, hslCyanSat = 0.42f,
            hslBlueHue = 0.06f, hslBlueSat = 0.44f, curveMasterBlack = 0.008f, curveMasterShadows = 0.2f,
            curveMasterHighlights = 0.8f, curveRedHighlights = 0.84f, curveBlueShadows = 0.31f
        ))
        "pearl_lace_sky_portrait" -> look(id, "Опаловое небо", 0xff2962ffL, FortnoxParams(
            halationThreshold = 0.5f, halationRadius = 5.8f, halationIntensity = 0.28f, halationWarmth = 0.28f,
            halationBackgroundGain = 0.78f, halationSmoothness = 0.84f, halationBlueCompensation = 0.44f,
            halationColorMode = HalationColorMode.DREAM_VIOLET, bloomThreshold = 0.42f, bloomRadius = 7.2f,
            bloomIntensity = 0.4f, bloomDetails = 0.74f, bloomSaveLights = 0.88f, dreamMist = 0.26f,
            bloomGlowMode = BloomGlowMode.ANGELIC_SILK,
            editorial = EditorialEffectsParams(
                vaselineVeil = 0.58f
            ), grainAmount = 0.16f, grainSize = 0.22f, grainResolution = 0.84f, grainShadows = 0.54f,
            grainMidtones = 0.4f, grainHighlights = 0.24f, grainRoughness = 0.32f, sharpness = 0.04f,
            chromaticAberration = 0.24f, spectralProfile = 66, softFocusDiffusion = 0.48f,
            porcelainGloss = 0.52f, porcelainTint = 0.48f, silkNetIntensity = 0.44f, silkNetWarmth = 0.22f,
            dreamcoreAuraIntensity = 0.34f, dreamcoreAuraStyle = 1, filmRollOff = 0.56f, vignette = -0.16f,
            devContrastBoost = 0.12f, devColorSeparation = 0.36f, compWhitePoint = 0.98f,
            compTonalRange = 0.54f, compImpact = 0.22f, printPaperProfile = PrintPaperProfile.FUJIFILM,
            printTonalContrast = 0.1f, colorHeadYellowBlue = 0.0108f, colorHeadMagentaGreen = -0.0128f,
            colorHeadCyanRed = -0.012f, colorHeadShadowsTone = 0.58f, colorHeadMidtonesTone = 0.54f,
            colorHeadHighlightsTone = 0.48f, colorHeadPreserveExposure = 0.9f, exposure = 0.03f,
            contrast = 0.16f, clarity = -0.08f, highlights = -0.24f, shadows = 0.2f, warmthShift = -0.06f,
            tintShift = 0.08f, saturation = 1.24f, colorDensity = 0.36f, subtractiveDepth = 0.34f,
            fade = 0.022f, shadowTintR = -0.08f, shadowTintG = 0.02f, shadowTintB = 0.22f,
            highlightTintR = 0.14f, highlightTintG = 0.08f, highlightTintB = 0.12f, hslRedSat = 0.26f,
            hslOrangeLum = 0.07f, hslYellowSat = 0.28f, hslCyanSat = 0.28f, hslBlueHue = 0.03f,
            hslBlueSat = 0.46f, curveMasterBlack = 0.014f, curveMasterHighlights = 0.78f,
            curveBlueShadows = 0.3f
        ))
        "reference_neon_snow" -> look(id, "Снежный неон", 0xff9765f4L, FortnoxParams(
            bloomThreshold = 0.48f, bloomIntensity = 0.22f, bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED,
            gelFloodIntensity = 0.52f, gelFloodAngle = 270.0f,
            gelFloodPalette = DualGelPalette.COBALT_RUBY_LIME, grainAmount = 0.29f, grainSize = 0.27f,
            grainShadows = 0.76f, spectralProfile = 71, verticalGlassStreak = 0.32f, ccdVerticalSmear = 0.68f,
            filmRollOff = 0.31f, contrast = -0.06f, fade = 0.11f
        ))
        "reference_vermilion_canopy" -> look(id, "Алый полдень", 0xffff4230L, FortnoxParams(
            bloomThreshold = 0.73f, bloomIntensity = 0.07f, bloomGlowMode = BloomGlowMode.NATIVE_LIGHT,
            grainAmount = 0.19f, grainSize = 0.2f, grainMidtones = 0.67f, spectralProfile = 72,
            contrast = 0.04f, highlights = -0.04f, shadows = 0.06f
        ))
        "acid_lacquer_portrait" -> look(id, "Лакмус", 0xff7dcd36L, FortnoxParams(
            bloomThreshold = 0.62f, bloomRadius = 4.8f, bloomIntensity = 0.23f,
            bloomGlowMode = BloomGlowMode.SPECTRAL_BLEED, gelFloodIntensity = 0.35f, gelFloodAngle = 24.0f,
            gelFloodPalette = DualGelPalette.COBALT_RUBY_LIME,
            editorial = EditorialEffectsParams(
                spectralFringeIntensity = 0.4f, spectralFringeAngle = 23.0f, spectralFringeSpread = 0.48f
            ), grainAmount = 0.2f, grainSize = 0.24f, chromaticAberration = 0.09f, spectralProfile = 99,
            softFocusDiffusion = 0.24f, filmRollOff = 0.36f, contrast = 0.07f, highlights = -0.07f
        ))
        "lacquer_room" -> look(id, "Лакированный зал", 0xff485acaL, FortnoxParams(
            editorial = EditorialEffectsParams(
                flashFalloff = 0.21f
            ), grainAmount = 0.22f, grainSize = 0.27f, grainShadows = 0.24f, grainHighlights = 0.2f,
            spectralProfile = 112, verticalGlassStreak = 0.26f, filmRollOff = 0.34f, contrast = 0.16f,
            highlights = -0.17f, shadows = 0.035f, curveMasterShadows = 0.207f, curveMasterHighlights = 0.789f,
            curveMasterWhite = 0.99f
        ))
        "dry_gold_chrome" -> look(id, "Сусальное золото", 0xffd8a43dL, FortnoxParams(
            grainAmount = 0.33f, grainSize = 0.26f, grainShadows = 0.23f, grainMidtones = 0.82f,
            grainHighlights = 0.4f, grainRoughness = 0.58f, sharpness = 0.16f, spectralProfile = 115,
            filmRollOff = 0.3f, exposure = 0.04f, contrast = 0.13f, highlights = -0.13f,
            curveMasterBlack = 0.01f, curveMasterShadows = 0.22f, curveMasterMidtones = 0.525f,
            curveMasterHighlights = 0.774f, curveMasterWhite = 0.984f
        ))
        "porcelain_azure" -> look(id, "Лазурный фарфор", 0xff2285cdL, FortnoxParams(
            grainAmount = 0.24f, grainSize = 0.24f, grainHighlights = 0.35f, grainRoughness = 0.34f,
            spectralProfile = 116, causticGlint = 0.16f, filmRollOff = 0.32f, contrast = 0.09f,
            highlights = -0.14f, curveMasterShadows = 0.228f, curveMasterMidtones = 0.514f,
            curveMasterHighlights = 0.774f, curveMasterWhite = 0.986f
        ))
        "signal_enamel" -> look(id, "Красная эмаль", 0xffd8332bL, FortnoxParams(
            editorial = EditorialEffectsParams(
                flashFalloff = 0.17f
            ), grainAmount = 0.29f, grainSize = 0.22f, grainShadows = 0.2f, grainMidtones = 0.82f,
            grainRoughness = 0.5f, sharpness = 0.14f, spectralProfile = 119, filmRollOff = 0.3f,
            contrast = 0.14f, highlights = -0.16f, curveMasterBlack = 0.012f, curveMasterShadows = 0.217f,
            curveMasterMidtones = 0.533f, curveMasterHighlights = 0.774f, curveMasterWhite = 0.984f
        ))
        "afterglow_dahlia" -> look(id, "Чёрный георгин", 0xffb51649L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 104.0f, target = 347.0f, width = 73.0f, amount = 0.33f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 211.0f, target = 183.0f, width = 52.0f, amount = 0.26f
                ),
                chemicalBath = ChemicalBath(
                    crystals = 0.26f, scale = 0.31f
                )
            ), grainAmount = 0.19f, grainSize = 0.28f, spectralProfile = 161, filmRollOff = 0.2f,
            exposure = -0.16f, contrast = 0.21f, highlights = -0.14f, shadowTintR = 0.06f, shadowTintB = 0.04f,
            hslGreenLum = -0.27f, hslBlueHue = -0.31f, hslBlueLum = 0.18f
        ))
        "afterglow_laser" -> look(id, "Лазерный шёлк", 0xfffd2544L, FortnoxParams(
            editorial = EditorialEffectsParams(
                bandA = SpectralBand.Sky.copy(
                    source = 18.0f, target = 355.0f, width = 43.0f, amount = 0.27f
                ),
                bandB = SpectralBand.Leaves.copy(
                    source = 182.0f, target = 229.0f, width = 60.0f, amount = 0.25f
                ),
                fluorescence = SpectralBand.UV.copy(
                    source = 7.0f, target = 352.0f, width = 28.0f, amount = 0.43f
                ), starDiffShape = 1, starDiffSoftness = 0.22f, starDiffTone = 2
            ), spectralProfile = 164, starDiffIntensity = 0.4f, starDiffAngle = 9.0f, starDiffThreshold = 0.11f,
            contrast = 0.24f, highlights = -0.19f, shadows = -0.12f, colorDensity = 0.12f, shadowTintB = 0.11f,
            hslOrangeHue = -0.39f, hslBlueLum = -0.22f
        ))
        "glass_umbra" -> look(id, "Чёрная радуга", 0xffab28d3L, FortnoxParams(
            halationThreshold = 0.74f, halationRadius = 6.4f, halationIntensity = 0.18f,
            halationColorMode = HalationColorMode.DREAM_VIOLET, dreamMist = 0.06f, grainAmount = 0.16f,
            grainSize = 0.24f, spectralProfile = 191, filmRollOff = 0.14f, vignette = -0.15f,
            highlights = -0.06f, shadows = 0.055f
        ))
        "lantern_mulberry" -> look(id, "Ягодный бархат", 0xffaf386fL, FortnoxParams(
            halationRadius = 1.9f, halationIntensity = 0.12f, grainAmount = 0.12f, spectralProfile = 236,
            silkNetIntensity = 0.21f, highlights = -0.07f, shadows = 0.035f
        ))
        "prism_sulfur" -> look(id, "Лунный крокус", 0xff9854ecL, FortnoxParams(
            spectralProfile = 240
        ))
        "prism_tide" -> look(id, "Прилив чернил", 0xff419affL, FortnoxParams(
            spectralProfile = 241
        ))
        else -> null
    }
}
