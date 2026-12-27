package com.example

// Signed rotations in degrees, packed in HslColorBand order for the shared shader.
data class ToneRotation(val shadows: Float = 0f, val highlights: Float = 0f)

internal fun tonalLooks() = listOf(
    FilmPreset(
        "range_wisteria", "Сиреневый звон", "Спектр", "Чернильная листва и сиреневые блики",
        "TR01", PresetCategory.EXPERIMENTAL, 0xFFAD88EC,
        FortnoxParams(
            toneRotations = mapOf(
                HslColorBand.YELLOW to ToneRotation(136f, 167f),
                HslColorBand.GREEN to ToneRotation(98f, 158f),
                HslColorBand.CYAN to ToneRotation(53f, -26f),
                HslColorBand.BLUE to ToneRotation(37f, -69f)
            ),
            silkNetIntensity = .14f, silkNetWarmth = -.38f, bloomIntensity = .23f, bloomGlowMode = BloomGlowMode.PEARL_OPAL
        )
    ),
    FilmPreset(
        "range_fireglass", "Огненное стекло", "Спектр", "Вишнёвые тени и мандариновые блики",
        "TR02", PresetCategory.EXPERIMENTAL, 0xFFFF743A,
        FortnoxParams(
            toneRotations = mapOf(
                HslColorBand.YELLOW to ToneRotation(-86f, -18f),
                HslColorBand.GREEN to ToneRotation(-141f, -75f),
                HslColorBand.CYAN to ToneRotation(-60f, -135f),
                HslColorBand.BLUE to ToneRotation(-92f, -171f)
            ),
            verticalPrismFlare = .16f, grainAmount = .09f, halationIntensity = .29f, halationColorMode = HalationColorMode.PHOENIX_ORANGE
        )
    )
)
