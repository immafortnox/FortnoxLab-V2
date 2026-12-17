package com.example

internal fun buildMiragePresets() = listOf(
    FilmPreset(
        id = "mirage_bell", name = "Стеклянный звон", subtitle = "Иномирье",
        filterSubtitle = "Коралловое небо, бирюзовые колокольчики и чернильные тени", stockCode = "IM226", accentHex = 0xFFFF6958,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 226, highlights = -.09f, shadows = .04f, grainAmount = .11f,
            starburst = .26f, starburstRays = 4, starburstAngle = 45f, starburstLength = .28f, bloomIntensity = .12f
        )
    ),
    FilmPreset(
        id = "mirage_silk", name = "Золотое руно", subtitle = "Иномирье",
        filterSubtitle = "Шафрановая листва в густом сливовом свете", stockCode = "IM227", accentHex = 0xFFFFBF31,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 227, shadows = .08f, highlights = -.05f, grainAmount = .17f,
            silkNetIntensity = .22f, halationIntensity = .19f, halationRadius = 3.2f
        )
    ),
    FilmPreset(
        id = "mirage_moth", name = "Ночной мотылёк", subtitle = "Иномирье",
        filterSubtitle = "Серебряный сумрак и ультрафиолетовые огни", stockCode = "IM228", accentHex = 0xFF9754FF,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 228, shadows = -.035f, highlights = -.12f, grainAmount = .08f,
            haloPrism = .16f, haloPrismCenter = .58f, anamorphicStreak = .25f
        )
    ),
    FilmPreset(
        id = "mirage_dawn", name = "Молочная заря", subtitle = "Иномирье",
        filterSubtitle = "Цветная пастель на светлом фарфоре", stockCode = "IM229", accentHex = 0xFFF59BBA,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 229, shadows = .12f, highlights = -.14f, grainAmount = .12f,
            dreamMist = .14f, bloomGlowMode = BloomGlowMode.ANGELIC_SILK, bloomIntensity = .18f
        )
    ),
    FilmPreset(
        id = "mirage_lake", name = "Подводное солнце", subtitle = "Иномирье",
        filterSubtitle = "Малахитовые глубины, медь и лимонные блики", stockCode = "IM230", accentHex = 0xFF06C6A0,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 230, shadows = .055f, highlights = -.075f, grainAmount = .07f,
            causticGlint = .29f, starburst = .13f, starburstRays = 8
        )
    ),
    FilmPreset(
        id = "mirage_veil", name = "Пурпурная гроза", subtitle = "Иномирье",
        filterSubtitle = "Винные облака и электрическая лазурь на границе света", stockCode = "IM231", accentHex = 0xFFCB155A,
        category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 231, highlights = -.11f, shadows = .025f, grainAmount = .20f,
            prismEdgeSmear = .17f, prismEdgeAngle = 112f, prismEdgeWidth = .32f, halationIntensity = .24f
        )
    ),
)
