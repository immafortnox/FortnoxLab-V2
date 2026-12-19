package com.example

internal fun buildLanternPresets() = listOf(
    FilmPreset(
        id = "lantern_pollen", name = "Синяя пыльца", subtitle = "Сады света",
        filterSubtitle = "Индиго в глубине листвы, абрикосовый свет и лазурный воздух",
        stockCode = "LS232", accentHex = 0xFF7988ED, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 232, shadows = .075f, highlights = -.08f, grainAmount = .095f,
            silkNetIntensity = .16f, bloomIntensity = .12f
        )
    ),
    FilmPreset(
        id = "lantern_honey", name = "Небесный мёд", subtitle = "Сады света",
        filterSubtitle = "Медовое небо, хвойные тени и синие эмалевые блики",
        stockCode = "LS233", accentHex = 0xFFFFBF55, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 233, contrast = .055f, highlights = -.12f, grainAmount = .14f,
            halationIntensity = .21f, halationRadius = 2.6f
        )
    ),
    FilmPreset(
        id = "lantern_ribbon", name = "Алая лента", subtitle = "Сады света",
        filterSubtitle = "Дымчатый нефрит и алые огни с розовой сердцевиной",
        stockCode = "LS234", accentHex = 0xFFFF355A, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 234, shadows = .04f, contrast = .09f, grainAmount = .055f,
            anamorphicStreak = .14f, starburst = .16f, starburstRays = 4, starburstLength = .22f,
            starburstThreshold = .84f
        )
    ),
    FilmPreset(
        id = "lantern_salt", name = "Лунный цитрин", previousName = "Лимонный снег", subtitle = "Сады света",
        filterSubtitle = "Сиреневое серебро, лимонные света и ледяная мята",
        stockCode = "LS235", accentHex = 0xFFE6EF89, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 235, shadows = .105f, highlights = -.11f, grainAmount = .08f,
            dreamMist = .11f, bloomIntensity = .14f, bloomGlowMode = BloomGlowMode.ANGELIC_SILK
        )
    ),
    FilmPreset(
        id = "lantern_mulberry", name = "Ягодный бархат", subtitle = "Сады света",
        filterSubtitle = "Ягодный бархат, янтарные полутона и голубой перламутр",
        stockCode = "LS236", accentHex = 0xFFAF386F, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 236, highlights = -.07f, shadows = .035f, grainAmount = .12f,
            silkNetIntensity = .21f, halationIntensity = .12f, halationRadius = 1.9f
        )
    ),
    FilmPreset(
        id = "lantern_firefly", name = "Час светлячков", subtitle = "Сады света",
        filterSubtitle = "Сине-зелёная ночь, светящаяся груша и орхидеи",
        stockCode = "LS237", accentHex = 0xFFACF853, category = PresetCategory.EXPERIMENTAL,
        params = FortnoxParams(
            spectralProfile = 237, contrast = .075f, highlights = -.09f, grainAmount = .07f,
            causticGlint = .18f, bloomIntensity = .17f, starburst = .11f,
            starburstRays = 6, starburstLength = .18f, starburstThreshold = .81f
        )
    )
)
