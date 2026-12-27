package com.example

// Keep the spectral grade identical across modes. Only the lens and emulsion change.
internal fun buildPrismPresets(): List<FilmPreset> {
    fun grade(id: String, name: String, description: String, profile: Int, accent: Long,
              category: PresetCategory, previous: String? = null) = FilmPreset(
        id = "prism_$id", name = name, previousName = previous, subtitle = category.label, filterSubtitle = description,
        stockCode = "PX$profile", category = category, accentHex = accent,
        params = when (id) {
            "orchard" -> FortnoxParams(spectralPrism = .16f, spectralPrismAngle = 62f,
                bloomIntensity = .17f, bloomThreshold = .67f)
            "fossil" -> FortnoxParams(offsetPrintScreen = .17f, printScale = .32f,
                grainAmount = .12f, grainHighlights = .46f)
            "linen" -> FortnoxParams(softFocusDiffusion = .15f, grainAmount = .13f, grainSize = .19f)
            "fern" -> FortnoxParams(starDiffIntensity = .18f, starDiffAngle = 21f,
                starDiffLength = -.17f, bloomIntensity = .12f, bloomRadius = 3.2f)
            "walnut" -> FortnoxParams(autochromeStarch = .14f, vignette = -.16f,
                grainAmount = .22f, grainRoughness = .56f)
            "theatre" -> FortnoxParams(halationIntensity = .36f, halationWarmth = .62f,
                halationThreshold = .63f, anamorphicStreak = .16f)
            "corridor" -> FortnoxParams(verticalGlassStreak = .13f, bloomIntensity = .22f,
                bloomThreshold = .64f, bloomDetails = .82f, bloomRadius = 4f)
            "platform" -> FortnoxParams(silkNetIntensity = .21f, silkNetWarmth = .24f,
                halationIntensity = .18f, halationRadius = 3.4f)
            else -> error("Missing finish for $id")
        }.copy(spectralProfile = profile)
    )
    return listOf(
        grade("orchard", "Яблочное небо", "Зелёный воздух и синяя листва", 238, 0xFF88E36B, PresetCategory.EXPERIMENTAL),
        grade("fossil", "Меловой берег", "Белая листва и красная глина", 239, 0xFFE58060, PresetCategory.EXPERIMENTAL),
        grade("linen", "Льняное лето", "Персиковая кожа и сухие травы", 242, 0xFFECC0A4, PresetCategory.SLIDE_COLOR),
        grade("fern", "Хвойная роса", "Розовый румянец и хвойная зелень", 243, 0xFF42815C, PresetCategory.SLIDE_COLOR, "Пихта 100"),
        grade("walnut", "Ореховая бронза", "Бронзовая кожа и табачная зелень", 244, 0xFFAB7044, PresetCategory.SLIDE_COLOR, "Орех 400"),
        grade("theatre", "Последний сеанс", "Графит и красный свет вывесок", 245, 0xFFCF343C, PresetCategory.CINE_FILM),
        grade("corridor", "Бледный нефрит", "Бледная зелень и белые лампы", 246, 0xFFADB992, PresetCategory.CINE_FILM, "Больничный коридор"),
        grade("platform", "Лиловый час", "Лиловые сумерки и лимонные окна", 247, 0xFFA290C7, PresetCategory.CINE_FILM, "Пятый перрон")
    )
}
