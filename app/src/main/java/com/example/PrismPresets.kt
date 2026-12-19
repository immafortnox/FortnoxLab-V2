package com.example

// The complete look is a pointwise colour transform shared by both apply modes.
internal fun buildPrismPresets(): List<FilmPreset> {
    fun grade(id: String, name: String, description: String, profile: Int, accent: Long,
              category: PresetCategory) = FilmPreset(
        id = "prism_$id", name = name, subtitle = category.label, filterSubtitle = description,
        stockCode = "PX$profile", category = category, accentHex = accent,
        params = FortnoxParams(spectralProfile = profile)
    )
    return listOf(
        grade("orchard", "Яблочное небо", "Зелёный воздух и синяя листва", 238, 0xFF88E36B, PresetCategory.EXPERIMENTAL),
        grade("fossil", "Меловой берег", "Белая листва и красная глина", 239, 0xFFE58060, PresetCategory.EXPERIMENTAL),
        grade("sulfur", "Лунный крокус", "Ультрафиолет и лимонная пыльца", 240, 0xFF9854EC, PresetCategory.EXPERIMENTAL),
        grade("tide", "Прилив чернил", "Синие тени и светящийся лёд", 241, 0xFF419AFF, PresetCategory.EXPERIMENTAL),
        grade("linen", "Льняное лето", "Персиковая кожа и сухие травы", 242, 0xFFECC0A4, PresetCategory.SLIDE_COLOR),
        grade("fern", "Пихта 100", "Розовый румянец и хвойная зелень", 243, 0xFF42815C, PresetCategory.SLIDE_COLOR),
        grade("walnut", "Орех 400", "Бронзовая кожа и табачная зелень", 244, 0xFFAB7044, PresetCategory.SLIDE_COLOR),
        grade("theatre", "Последний сеанс", "Графит и красный свет вывесок", 245, 0xFFCF343C, PresetCategory.CINE_FILM),
        grade("corridor", "Больничный коридор", "Бледная зелень и белые лампы", 246, 0xFFADB992, PresetCategory.CINE_FILM),
        grade("platform", "Пятый перрон", "Лиловые сумерки и лимонные окна", 247, 0xFFA290C7, PresetCategory.CINE_FILM)
    )
}
