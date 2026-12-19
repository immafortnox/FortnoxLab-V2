package com.example

internal fun buildAfterglowPresets(): List<FilmPreset> = listOf(
    // False colour landscapes. Bind the two inks to source hues, independent of framing.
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
    // Three print processes: offset inks, iron blue and partial silver reversal.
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
)

private fun afterglow(id: String, name: String, grade: String, code: String, accent: Long, params: FortnoxParams) =
    FilmPreset(
        id = "afterglow_$id", name = name, subtitle = "Послесвечение", filterSubtitle = grade,
        stockCode = code, category = PresetCategory.EXPERIMENTAL, accentHex = accent, params = params
    )
