package com.example

internal fun buildLegendPresets() = listOf(
    legend("bat", "Кровь дракона", "Алый небосвод, дымчатая хвоя и золотые искры", 0xFFEC0924,
        206, .15f,
        LabTool.GLOW to listOf(.68f, .07f, .32f, .49f, .14f, .09f, .37f),
        LabTool.ASTIGMATISM to listOf(.44f, .38f, .08f, .62f, .73f, .1f, .33f)),
    legend("jelly", "Море над городом", "Коралловые тени и бирюзовый прибой в облаках", 0xFF0073CC,
        207, .09f,
        LabTool.INTERFERENCE to listOf(.47f, .35f, .19f, .72f, .31f, .46f, .83f),
        LabTool.TRAIL to listOf(.29f, .29f, .24f, .83f, .71f, .54f, .92f)),
    legend("silk", "Пряничная луна", "Синяя патока, сливочная луна и апельсиновые кроны", 0xFFFF9145,
        208, .21f,
        LabTool.SOUP to listOf(.28f, .72f, .41f, .12f, .45f, .55f, .17f),
        LabTool.GLOW to listOf(.44f, .09f, .45f, .34f, .18f, .12f, .6f)),
    legend("nymph", "Стеклянная нимфа", "Белый нефрит и сиреневые отражения", 0xFFA986EE,
        209, .06f,
        LabTool.ASTIGMATISM to listOf(.62f, .46f, .31f, .57f, .95f, .73f, .23f),
        LabTool.INTERFERENCE to listOf(.33f, .71f, .1f, .29f, .54f, .31f, .45f)),
    legend("night", "Ночная почта", "Киноварные огни на фоне чернильной лазури", 0xFF123DB1,
        210, .16f,
        LabTool.TRAIL to listOf(.66f, .58f, .98f, .78f, .21f, .42f, .69f),
        LabTool.GLOW to listOf(.81f, .025f, .23f, .71f, .12f, .04f, .43f)),
    legend("wisp", "Блуждающий огонь", "Салатовые искры в фиолетовой чаще", 0xFF53F5C2,
        211, .13f,
        LabTool.GLOW to listOf(.78f, .25f, .34f, .61f, .29f, .21f, .68f),
        LabTool.SOUP to listOf(.23f, .46f, .46f, .65f, .74f, .37f, .64f)),
    legend("sand", "Песочные часы", "Индиго в песках и медное солнце", 0xFFFF6121,
        212, .24f,
        LabTool.INTERFERENCE to listOf(.38f, .16f, .64f, .04f, .72f, .36f, .67f),
        LabTool.SOUP to listOf(.39f, .3f, .38f, .045f, .35f, .72f, .29f)),
    legend("swan", "Пепельная лилия", "Графит, пудровый лёд и цветущая фуксия", 0xFF92ACD4,
        213, .11f,
        LabTool.ASTIGMATISM to listOf(.58f, .59f, .49f, .72f, .21f, .05f, .84f),
        LabTool.GLOW to listOf(.35f, .59f, .47f, .42f, .23f, .89f, .55f)),
    legend("storm", "Гроза в бутылке", "Хвойная глубина, лимонная молния и ультрамарин", 0xFF4725FB,
        214, .08f,
        LabTool.TRAIL to listOf(.49f, .41f, .68f, .96f, .91f, .56f, .78f),
        LabTool.ASTIGMATISM to listOf(.56f, .31f, .71f, .48f, .37f, .42f, .65f)),
    legend("berry", "Ежевичное солнце", "Винные сумерки и мятная листва под розовым солнцем", 0xFFF02C70,
        215, .17f,
        LabTool.SOUP to listOf(.32f, .06f, .45f, .93f, .47f, .17f, .45f),
        LabTool.TRAIL to listOf(.33f, .31f, .51f, .59f, .67f, .35f, .82f)),
)

private fun legend(id: String, title: String, note: String, accent: Long, profile: Int,
                   grain: Float, vararg layers: Pair<LabTool, List<Float>>) =
    FilmPreset(
        id = "legend_$id", name = title, subtitle = "Легенды", filterSubtitle = note,
        stockCode = "LG$profile", category = PresetCategory.EXPERIMENTAL, accentHex = accent,
        params = FortnoxParams(
            spectralProfile = profile, shadows = .035f, highlights = -.075f, filmRollOff = .2f,
            grainAmount = grain, grainSize = .16f + grain * .65f,
            editorial = EditorialEffectsParams(lab = layers.fold(LabSettings()) { lab, (tool, values) ->
                lab.set(tool, values)
            })
        )
    )
