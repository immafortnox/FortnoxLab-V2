package com.example

internal fun buildPhosphorPresets() = listOf(
    FilmPreset(
        id = "phosphor_orchid", name = "Орхидея Теслы", subtitle = "Люминофоры",
        filterSubtitle = "Ультрамариновые листья с розовым током", stockCode = "UV216", accentHex = 0xFFFF198B,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 216, shadows = .03f, highlights = -.06f, grainAmount = 0.14f,
            starburst = .32f, starburstRays = 4, starburstAngle = 24f, starburstLength = .33f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(105f, 321f, 49f, 0.77f))
        )
    ),
    FilmPreset(
        id = "phosphor_honey", name = "Светлячковый мёд", subtitle = "Люминофоры",
        filterSubtitle = "Болотное стекло и лимонные фонарики", stockCode = "UV217", accentHex = 0xFFDAFF12,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 217, shadows = .03f, highlights = -.06f, grainAmount = 0.22f,
            causticGlint = .26f, bloomIntensity = .18f, bloomGlowMode = BloomGlowMode.GILT_EDGE,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(53f, 68f, 39f, 0.88f))
        )
    ),
    FilmPreset(
        id = "phosphor_moon", name = "Лунный фарфор", subtitle = "Люминофоры",
        filterSubtitle = "Белая лазурь в тенях и красные прожилки", stockCode = "UV218", accentHex = 0xFF58EAFF,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 218, shadows = .03f, highlights = -.06f, grainAmount = 0.08f,
            silkNetIntensity = .29f, dreamMist = .12f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(206f, 183f, 45f, 0.62f))
        )
    ),
    FilmPreset(
        id = "phosphor_fox", name = "Лисий огонь", subtitle = "Люминофоры",
        filterSubtitle = "Коралловый жар на бензиновом небе", stockCode = "UV219", accentHex = 0xFFFF4512,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 219, shadows = .03f, highlights = -.06f, grainAmount = 0.17f,
            halationIntensity = .46f, anamorphicStreak = .23f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(19f, 7f, 37f, 0.93f))
        )
    ),
    FilmPreset(
        id = "phosphor_wings", name = "Крылья морфо", subtitle = "Люминофоры",
        filterSubtitle = "Синий электрик в переливах павлиньего пера", stockCode = "UV220", accentHex = 0xFF1851FF,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 220, shadows = .03f, highlights = -.06f, grainAmount = 0.09f,
            hologramIntensity = .32f, hologramSpectrum = .56f, haloPrism = .22f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(224f, 202f, 58f, 0.82f))
        )
    ),
    FilmPreset(
        id = "phosphor_snow", name = "Арбузный снег", subtitle = "Люминофоры",
        filterSubtitle = "Мятные силуэты в светящейся розовой пудре", stockCode = "UV221", accentHex = 0xFFFF75AD,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 221, shadows = .03f, highlights = -.06f, grainAmount = 0.18f,
            dreamMist = .16f, bloomGlowMode = BloomGlowMode.ANGELIC_SILK, bloomIntensity = .23f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(351f, 335f, 51f, 0.49f))
        )
    ),
    FilmPreset(
        id = "phosphor_violet", name = "Колдовская сирень", subtitle = "Люминофоры",
        filterSubtitle = "Угольная зелень и сиреневый контражур", stockCode = "UV222", accentHex = 0xFFBA53FF,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 222, shadows = .03f, highlights = -.06f, grainAmount = 0.12f,
            prismEdgeSmear = .37f, prismEdgeAngle = 129f, prismEdgeWidth = .37f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(80f, 274f, 47f, 0.52f))
        )
    ),
    FilmPreset(
        id = "phosphor_jelly", name = "Морской ангел", subtitle = "Люминофоры",
        filterSubtitle = "Полупрозрачные бирюзовые огни в бездне", stockCode = "UV223", accentHex = 0xFF10FFDC,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 223, shadows = .03f, highlights = -.06f, grainAmount = 0.07f,
            causticGlint = .37f, haloPrism = .21f, haloPrismCenter = .57f,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(183f, 165f, 55f, 0.94f))
        )
    ),
    FilmPreset(
        id = "phosphor_sun", name = "Два солнца", subtitle = "Люминофоры",
        filterSubtitle = "Лазурный полдень с малиновым вторым светом", stockCode = "UV224", accentHex = 0xFFFF1360,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 224, shadows = .03f, highlights = -.06f, grainAmount = 0.16f,
            spectralPrism = .27f, starburst = .21f, starburstRays = 8,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(30f, 345f, 32f, 0.65f))
        )
    ),
    FilmPreset(
        id = "phosphor_ember", name = "Цветок вулкана", subtitle = "Люминофоры",
        filterSubtitle = "Белое пламя над чёрным виноградом", stockCode = "UV225", accentHex = 0xFFFF8522,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 225, shadows = .03f, highlights = -.06f, grainAmount = 0.23f,
            halationIntensity = .33f, bloomIntensity = .19f, bloomGlowMode = BloomGlowMode.EMBER_SPILL,
            editorial = EditorialEffectsParams(fluorescence = SpectralBand(54f, 33f, 53f, 0.84f))
        )
    ),
)
