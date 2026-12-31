package com.example

internal enum class TransferGroup(val title: String, val standard: Boolean = true) {
    LOOK("Пресет и LUT"),
    TONE("Тон и детали"),
    CURVES("Кривые"),
    COLOR("Цвет"),
    EFFECTS("Эффекты"),
    OPTICS("Оптика"),
    GRAIN("Зерно"),
    FRAME("Рамка"),
    EXPOSURE("Экспозиция", false),
    WB("Баланс белого", false),
    CROP("Кадрирование", false),
    GEOMETRY("Геометрия", false),
    MASK("Локальный свет", false),
    MATCH("Согласовать свет и ББ с активным кадром", false);

    companion object {
        val defaults = entries.filterTo(mutableSetOf()) { it.standard }
    }
}

internal fun blankProject() = EditProject(listOf(UndoHistoryEntry(
    FortnoxParams(), FilterApplyMode.WITH_EFFECTS, null, "bypass_raw", "bypass_raw"
)), 0)

private fun LabTool.group() = when (this) {
    LabTool.GLOW -> TransferGroup.EFFECTS
    LabTool.INTERFERENCE, LabTool.TRAIL, LabTool.ASTIGMATISM -> TransferGroup.OPTICS
    else -> TransferGroup.COLOR
}

private fun EffectToolItem.group() = lab?.group() ?: when (this) {
    EffectToolItem.GRAIN -> TransferGroup.GRAIN
    EffectToolItem.GLASS, EffectToolItem.PORCELAIN_GLOSS, EffectToolItem.VINTAGE_OPTICS -> TransferGroup.OPTICS
    else -> TransferGroup.EFFECTS
}

// A look is flattened into uniforms. Keep unchecked groups independent of subsequent strength changes.
private val controlGroups = buildMap<String, TransferGroup> {
    listOf(
        "spectralProfile", "pushProcess", "filmRollOff", "filmChemistry",
        "channelShiftIntensity", "devContrastBoost", "devGamma", "devColorSeparation",
        "compWhitePoint", "compTonalRange", "compImpact", "expandBlackPoint",
        "expandWhitePoint", "printPaperProfile", "printTonalContrast", "colorHeadYellowBlue",
        "colorHeadMagentaGreen", "colorHeadCyanRed", "colorHeadShadowsTone", "colorHeadMidtonesTone",
        "colorHeadHighlightsTone", "colorHeadPreserveExposure", "bypassFilmProfile", "bypassDeveloper",
        "bypassCompression", "bypassExpand", "bypassPrint", "bypassColorHead",
        "filterIntensity", "customLutIntensity",
    ).forEach { put(it, TransferGroup.LOOK) }
    listOf(
        "sharpness", "brightness", "contrast", "clarity",
        "dehaze", "denoise", "highlights", "shadows",
        "fade",
    ).forEach { put(it, TransferGroup.TONE) }
    listOf(
        "curveMasterBlack", "curveMasterShadows", "curveMasterMidtones", "curveMasterHighlights",
        "curveMasterWhite", "curveRedBlack", "curveRedShadows", "curveRedMidtones",
        "curveRedHighlights", "curveRedWhite", "curveGreenBlack", "curveGreenShadows",
        "curveGreenMidtones", "curveGreenHighlights", "curveGreenWhite", "curveBlueBlack",
        "curveBlueShadows", "curveBlueMidtones", "curveBlueHighlights", "curveBlueWhite",
    ).forEach { put(it, TransferGroup.CURVES) }
    listOf(
        "spectralCrossIntensity", "spectralCrossHiHue", "spectralCrossShHue", "saturation",
        "colorDensity", "subtractiveDepth", "shadowTintR", "shadowTintG",
        "shadowTintB", "highlightTintR", "highlightTintG", "highlightTintB",
        "toneRotations", "hslRedHue", "hslRedSat", "hslRedLum",
        "hslOrangeHue", "hslOrangeSat", "hslOrangeLum", "hslYellowHue",
        "hslYellowSat", "hslYellowLum", "hslGreenHue", "hslGreenSat",
        "hslGreenLum", "hslCyanHue", "hslCyanSat", "hslCyanLum",
        "hslBlueHue", "hslBlueSat", "hslBlueLum",
    ).forEach { put(it, TransferGroup.COLOR) }
    listOf(
        "halationThreshold", "halationRadius", "halationIntensity", "halationWarmth",
        "halationBackgroundGain", "halationSmoothness", "halationBlueCompensation", "halationColorMode",
        "bloomThreshold", "bloomRadius", "bloomIntensity", "bloomDetails",
        "bloomSaveLights", "dreamMist", "bloomGlowMode", "gelFloodIntensity",
        "gelFloodAngle", "gelFloodPalette", "telecineTexture", "bleachBypass",
        "autochromeStarch", "collodionPlate", "dyeTransfer", "vhsChromaSmear",
        "vhsLumaSharpen", "vhsChromaNoise", "vhsLineJitter", "vhsTapeFloor",
        "vhsFloorTint", "offsetPrintScreen", "starDiffIntensity", "starDiffRays",
        "starDiffLength", "starDiffAngle", "starDiffThreshold", "ccdFlashIntensity",
        "ccdVerticalSmear", "ccdFlashTone", "filmLeakIntensity", "filmLeakPalette",
        "filmLeakAngle", "filmLeakSoftness", "risographPrint", "risographPalette",
        "zineCopyPrint", "zineColorMode", "lithoPrint", "lithoToneMode",
        "printScale", "printShiftContrast", "sabattierSolarize", "platinumPrint",
        "starburst", "starburstRays", "starburstLength", "starburstAngle",
        "starburstThreshold", "starburstColorMode", "vignette", "vignetteSize",
        "vignetteAspectRatio", "vignetteFeather", "bypassHalation", "bypassBloom",
        "bypassVignette", "gelFloodSoftness", "gelFloodBalance", "mistScatter",
        "gelOffset", "auraHaloIntensity", "auraHaloRadius", "auraHaloSoftness",
        "auraHaloPalette", "bandA", "bandB", "fluorescence",
        "chemicalBath", "emulsionTraces", "ortonSpillIntensity", "ortonSpillTone",
        "risoMisregistration", "flashFalloff", "starDiffShape", "starDiffDispersion",
        "starDiffSoftness", "pointIsolation", "starDiffTone", "retroPixelIntensity",
        "retroPixelScale", "retroPixelDither", "retroPixelPalette", "crtIntensity",
        "crtPitch", "crtGlow", "crtStyle", "y2kLcdIntensity",
        "y2kLcdScale", "y2kLcdGlare", "y2kLcdStyle",
    ).forEach { put(it, TransferGroup.EFFECTS) }
    listOf(
        "chromaticAberration", "anamorphicStreak", "edgeGlowIntensity", "edgeGlowStyle",
        "verticalPrismFlare", "softFocusDiffusion", "stepPrintGhost", "verticalGlassStreak",
        "causticGlint", "frostedGlass", "rainyGlassIntensity", "rainyGlassCenter",
        "rainyGlassGlow", "rainyGlassTone", "liquidChromeIntensity", "liquidChromeScale",
        "liquidChromeMetal", "liquidChromeStyle", "prismEdgeSmear", "prismEdgeAngle",
        "prismEdgeWidth", "fractalEcho", "fractalEchoSpread", "icmShutterBlur",
        "icmShutterAngle", "splitPrism", "splitPrismAngle", "haloPrism",
        "haloPrismCenter", "spectralPrism", "spectralPrismAngle", "porcelainGloss",
        "porcelainTint", "hologramIntensity", "hologramSpectrum", "hologramReach",
        "hologramPalette", "silkNetIntensity", "silkNetGrid", "silkNetWarmth",
        "dreamcorePrismIntensity", "dreamcorePrismAngle", "dreamcoreAuraIntensity", "dreamcoreAuraStyle",
        "shutterTrail", "heliosSwirl", "lomoAstigmatism", "fisheyeOptics",
        "spectralFringeIntensity", "spectralFringeAngle", "spectralFringeSpread", "vaselineVeil",
        "frostedGlassPattern", "frostedGlassScale", "frostedGlassAngle",
    ).forEach { put(it, TransferGroup.OPTICS) }
    listOf(
        "grainAmount", "grainSize", "grainResolution", "grainShadows",
        "grainMidtones", "grainHighlights", "grainRoughness", "grainSeed",
        "bypassGrain", "grainChroma",
    ).forEach { put(it, TransferGroup.GRAIN) }
    listOf(
        "galleryFrame",
    ).forEach { put(it, TransferGroup.FRAME) }
    listOf(
        "exposure",
    ).forEach { put(it, TransferGroup.EXPOSURE) }
    listOf(
        "warmthShift", "tintShift",
    ).forEach { put(it, TransferGroup.WB) }
    listOf(
        "cropLeft", "cropTop", "cropRight", "cropBottom",
        "cropAspectPreset", "isCropAspectInverted",
    ).forEach { put(it, TransferGroup.CROP) }
    listOf(
        "straightenDegrees", "verticalPerspective", "horizontalPerspective", "quarterTurns",
        "flipHorizontal", "flipVertical",
    ).forEach { put(it, TransferGroup.GEOMETRY) }
    listOf(
        "spotlightIntensity", "spotlightRadius", "spotlightX", "spotlightY",
    ).forEach { put(it, TransferGroup.MASK) }
    LabTool.entries.forEach { put(it.key, it.group()) }
}

internal fun EditProject.transferred(source: UndoHistoryEntry, groups: Set<TransferGroup>): EditProject {
    if (groups.isEmpty()) return this
    val look = TransferGroup.LOOK in groups
    val old = current
    val from = source.params.normalizedForDirtyCheck()
    var p = old.params.normalizedForDirtyCheck()
    val keys = old.overriddenParams.toMutableSet()
    for ((key, group) in controlGroups) {
        if (group in groups) {
            if (key in source.overriddenParams || (!look && old.activePresetId != "bypass_raw")) keys.add(key)
            else keys.remove(key)
        } else if (look && source.activePresetId != "bypass_raw") keys.add(key)
    }
    val disabled = p.disabledEffects.filterNot { it.group() in groups } +
        from.disabledEffects.filter { it.group() in groups }
    val layers = p.editorial.lab.layers.filterKeys { it.group() !in groups } +
        from.editorial.lab.layers.filterKeys { it.group() in groups }
    p = p.copy(disabledEffects = disabled.toSet(), editorial = p.editorial.copy(lab = LabSettings(layers)))
    if (TransferGroup.LOOK in groups) p = p.copy(
        spectralProfile = from.spectralProfile,
        pushProcess = from.pushProcess,
        filmRollOff = from.filmRollOff,
        filmChemistry = from.filmChemistry,
        channelShiftIntensity = from.channelShiftIntensity,
        devContrastBoost = from.devContrastBoost,
        devGamma = from.devGamma,
        devColorSeparation = from.devColorSeparation,
        compWhitePoint = from.compWhitePoint,
        compTonalRange = from.compTonalRange,
        compImpact = from.compImpact,
        expandBlackPoint = from.expandBlackPoint,
        expandWhitePoint = from.expandWhitePoint,
        printPaperProfile = from.printPaperProfile,
        printTonalContrast = from.printTonalContrast,
        colorHeadYellowBlue = from.colorHeadYellowBlue,
        colorHeadMagentaGreen = from.colorHeadMagentaGreen,
        colorHeadCyanRed = from.colorHeadCyanRed,
        colorHeadShadowsTone = from.colorHeadShadowsTone,
        colorHeadMidtonesTone = from.colorHeadMidtonesTone,
        colorHeadHighlightsTone = from.colorHeadHighlightsTone,
        colorHeadPreserveExposure = from.colorHeadPreserveExposure,
        bypassFilmProfile = from.bypassFilmProfile,
        bypassDeveloper = from.bypassDeveloper,
        bypassCompression = from.bypassCompression,
        bypassExpand = from.bypassExpand,
        bypassPrint = from.bypassPrint,
        bypassColorHead = from.bypassColorHead,
        filterIntensity = from.filterIntensity,
        editorial = p.editorial.copy(
            customLutIntensity = from.editorial.customLutIntensity,
        ),
    )
    if (TransferGroup.TONE in groups) p = p.copy(
        sharpness = from.sharpness,
        brightness = from.brightness,
        contrast = from.contrast,
        clarity = from.clarity,
        dehaze = from.dehaze,
        denoise = from.denoise,
        highlights = from.highlights,
        shadows = from.shadows,
        fade = from.fade,
    )
    if (TransferGroup.CURVES in groups) p = p.copy(
        curveMasterBlack = from.curveMasterBlack,
        curveMasterShadows = from.curveMasterShadows,
        curveMasterMidtones = from.curveMasterMidtones,
        curveMasterHighlights = from.curveMasterHighlights,
        curveMasterWhite = from.curveMasterWhite,
        curveRedBlack = from.curveRedBlack,
        curveRedShadows = from.curveRedShadows,
        curveRedMidtones = from.curveRedMidtones,
        curveRedHighlights = from.curveRedHighlights,
        curveRedWhite = from.curveRedWhite,
        curveGreenBlack = from.curveGreenBlack,
        curveGreenShadows = from.curveGreenShadows,
        curveGreenMidtones = from.curveGreenMidtones,
        curveGreenHighlights = from.curveGreenHighlights,
        curveGreenWhite = from.curveGreenWhite,
        curveBlueBlack = from.curveBlueBlack,
        curveBlueShadows = from.curveBlueShadows,
        curveBlueMidtones = from.curveBlueMidtones,
        curveBlueHighlights = from.curveBlueHighlights,
        curveBlueWhite = from.curveBlueWhite,
    )
    if (TransferGroup.COLOR in groups) p = p.copy(
        spectralCrossIntensity = from.spectralCrossIntensity,
        spectralCrossHiHue = from.spectralCrossHiHue,
        spectralCrossShHue = from.spectralCrossShHue,
        saturation = from.saturation,
        colorDensity = from.colorDensity,
        subtractiveDepth = from.subtractiveDepth,
        shadowTintR = from.shadowTintR,
        shadowTintG = from.shadowTintG,
        shadowTintB = from.shadowTintB,
        highlightTintR = from.highlightTintR,
        highlightTintG = from.highlightTintG,
        highlightTintB = from.highlightTintB,
        toneRotations = from.toneRotations,
        hslRedHue = from.hslRedHue,
        hslRedSat = from.hslRedSat,
        hslRedLum = from.hslRedLum,
        hslOrangeHue = from.hslOrangeHue,
        hslOrangeSat = from.hslOrangeSat,
        hslOrangeLum = from.hslOrangeLum,
        hslYellowHue = from.hslYellowHue,
        hslYellowSat = from.hslYellowSat,
        hslYellowLum = from.hslYellowLum,
        hslGreenHue = from.hslGreenHue,
        hslGreenSat = from.hslGreenSat,
        hslGreenLum = from.hslGreenLum,
        hslCyanHue = from.hslCyanHue,
        hslCyanSat = from.hslCyanSat,
        hslCyanLum = from.hslCyanLum,
        hslBlueHue = from.hslBlueHue,
        hslBlueSat = from.hslBlueSat,
        hslBlueLum = from.hslBlueLum,
    )
    if (TransferGroup.EFFECTS in groups) p = p.copy(
        halationThreshold = from.halationThreshold,
        halationRadius = from.halationRadius,
        halationIntensity = from.halationIntensity,
        halationWarmth = from.halationWarmth,
        halationBackgroundGain = from.halationBackgroundGain,
        halationSmoothness = from.halationSmoothness,
        halationBlueCompensation = from.halationBlueCompensation,
        halationColorMode = from.halationColorMode,
        bloomThreshold = from.bloomThreshold,
        bloomRadius = from.bloomRadius,
        bloomIntensity = from.bloomIntensity,
        bloomDetails = from.bloomDetails,
        bloomSaveLights = from.bloomSaveLights,
        dreamMist = from.dreamMist,
        bloomGlowMode = from.bloomGlowMode,
        gelFloodIntensity = from.gelFloodIntensity,
        gelFloodAngle = from.gelFloodAngle,
        gelFloodPalette = from.gelFloodPalette,
        telecineTexture = from.telecineTexture,
        bleachBypass = from.bleachBypass,
        autochromeStarch = from.autochromeStarch,
        collodionPlate = from.collodionPlate,
        dyeTransfer = from.dyeTransfer,
        vhsChromaSmear = from.vhsChromaSmear,
        vhsLumaSharpen = from.vhsLumaSharpen,
        vhsChromaNoise = from.vhsChromaNoise,
        vhsLineJitter = from.vhsLineJitter,
        vhsTapeFloor = from.vhsTapeFloor,
        vhsFloorTint = from.vhsFloorTint,
        offsetPrintScreen = from.offsetPrintScreen,
        starDiffIntensity = from.starDiffIntensity,
        starDiffRays = from.starDiffRays,
        starDiffLength = from.starDiffLength,
        starDiffAngle = from.starDiffAngle,
        starDiffThreshold = from.starDiffThreshold,
        ccdFlashIntensity = from.ccdFlashIntensity,
        ccdVerticalSmear = from.ccdVerticalSmear,
        ccdFlashTone = from.ccdFlashTone,
        filmLeakIntensity = from.filmLeakIntensity,
        filmLeakPalette = from.filmLeakPalette,
        filmLeakAngle = from.filmLeakAngle,
        filmLeakSoftness = from.filmLeakSoftness,
        risographPrint = from.risographPrint,
        risographPalette = from.risographPalette,
        zineCopyPrint = from.zineCopyPrint,
        zineColorMode = from.zineColorMode,
        lithoPrint = from.lithoPrint,
        lithoToneMode = from.lithoToneMode,
        printScale = from.printScale,
        printShiftContrast = from.printShiftContrast,
        sabattierSolarize = from.sabattierSolarize,
        platinumPrint = from.platinumPrint,
        starburst = from.starburst,
        starburstRays = from.starburstRays,
        starburstLength = from.starburstLength,
        starburstAngle = from.starburstAngle,
        starburstThreshold = from.starburstThreshold,
        starburstColorMode = from.starburstColorMode,
        vignette = from.vignette,
        vignetteSize = from.vignetteSize,
        vignetteAspectRatio = from.vignetteAspectRatio,
        vignetteFeather = from.vignetteFeather,
        bypassHalation = from.bypassHalation,
        bypassBloom = from.bypassBloom,
        bypassVignette = from.bypassVignette,
        editorial = p.editorial.copy(
            gelFloodSoftness = from.editorial.gelFloodSoftness,
            gelFloodBalance = from.editorial.gelFloodBalance,
            mistScatter = from.editorial.mistScatter,
            gelOffset = from.editorial.gelOffset,
            auraHaloIntensity = from.editorial.auraHaloIntensity,
            auraHaloRadius = from.editorial.auraHaloRadius,
            auraHaloSoftness = from.editorial.auraHaloSoftness,
            auraHaloPalette = from.editorial.auraHaloPalette,
            bandA = from.editorial.bandA,
            bandB = from.editorial.bandB,
            fluorescence = from.editorial.fluorescence,
            chemicalBath = from.editorial.chemicalBath,
            emulsionTraces = from.editorial.emulsionTraces,
            ortonSpillIntensity = from.editorial.ortonSpillIntensity,
            ortonSpillTone = from.editorial.ortonSpillTone,
            risoMisregistration = from.editorial.risoMisregistration,
            flashFalloff = from.editorial.flashFalloff,
            starDiffShape = from.editorial.starDiffShape,
            starDiffDispersion = from.editorial.starDiffDispersion,
            starDiffSoftness = from.editorial.starDiffSoftness,
            pointIsolation = from.editorial.pointIsolation,
            starDiffTone = from.editorial.starDiffTone,
            retroPixelIntensity = from.editorial.retroPixelIntensity,
            retroPixelScale = from.editorial.retroPixelScale,
            retroPixelDither = from.editorial.retroPixelDither,
            retroPixelPalette = from.editorial.retroPixelPalette,
            crtIntensity = from.editorial.crtIntensity,
            crtPitch = from.editorial.crtPitch,
            crtGlow = from.editorial.crtGlow,
            crtStyle = from.editorial.crtStyle,
            y2kLcdIntensity = from.editorial.y2kLcdIntensity,
            y2kLcdScale = from.editorial.y2kLcdScale,
            y2kLcdGlare = from.editorial.y2kLcdGlare,
            y2kLcdStyle = from.editorial.y2kLcdStyle,
        ),
    )
    if (TransferGroup.OPTICS in groups) p = p.copy(
        chromaticAberration = from.chromaticAberration,
        anamorphicStreak = from.anamorphicStreak,
        edgeGlowIntensity = from.edgeGlowIntensity,
        edgeGlowStyle = from.edgeGlowStyle,
        verticalPrismFlare = from.verticalPrismFlare,
        softFocusDiffusion = from.softFocusDiffusion,
        stepPrintGhost = from.stepPrintGhost,
        verticalGlassStreak = from.verticalGlassStreak,
        causticGlint = from.causticGlint,
        frostedGlass = from.frostedGlass,
        rainyGlassIntensity = from.rainyGlassIntensity,
        rainyGlassCenter = from.rainyGlassCenter,
        rainyGlassGlow = from.rainyGlassGlow,
        rainyGlassTone = from.rainyGlassTone,
        liquidChromeIntensity = from.liquidChromeIntensity,
        liquidChromeScale = from.liquidChromeScale,
        liquidChromeMetal = from.liquidChromeMetal,
        liquidChromeStyle = from.liquidChromeStyle,
        prismEdgeSmear = from.prismEdgeSmear,
        prismEdgeAngle = from.prismEdgeAngle,
        prismEdgeWidth = from.prismEdgeWidth,
        fractalEcho = from.fractalEcho,
        fractalEchoSpread = from.fractalEchoSpread,
        icmShutterBlur = from.icmShutterBlur,
        icmShutterAngle = from.icmShutterAngle,
        splitPrism = from.splitPrism,
        splitPrismAngle = from.splitPrismAngle,
        haloPrism = from.haloPrism,
        haloPrismCenter = from.haloPrismCenter,
        spectralPrism = from.spectralPrism,
        spectralPrismAngle = from.spectralPrismAngle,
        porcelainGloss = from.porcelainGloss,
        porcelainTint = from.porcelainTint,
        hologramIntensity = from.hologramIntensity,
        hologramSpectrum = from.hologramSpectrum,
        hologramReach = from.hologramReach,
        hologramPalette = from.hologramPalette,
        silkNetIntensity = from.silkNetIntensity,
        silkNetGrid = from.silkNetGrid,
        silkNetWarmth = from.silkNetWarmth,
        dreamcorePrismIntensity = from.dreamcorePrismIntensity,
        dreamcorePrismAngle = from.dreamcorePrismAngle,
        dreamcoreAuraIntensity = from.dreamcoreAuraIntensity,
        dreamcoreAuraStyle = from.dreamcoreAuraStyle,
        shutterTrail = from.shutterTrail,
        heliosSwirl = from.heliosSwirl,
        lomoAstigmatism = from.lomoAstigmatism,
        fisheyeOptics = from.fisheyeOptics,
        editorial = p.editorial.copy(
            spectralFringeIntensity = from.editorial.spectralFringeIntensity,
            spectralFringeAngle = from.editorial.spectralFringeAngle,
            spectralFringeSpread = from.editorial.spectralFringeSpread,
            vaselineVeil = from.editorial.vaselineVeil,
            frostedGlassPattern = from.editorial.frostedGlassPattern,
            frostedGlassScale = from.editorial.frostedGlassScale,
            frostedGlassAngle = from.editorial.frostedGlassAngle,
        ),
    )
    if (TransferGroup.GRAIN in groups) p = p.copy(
        grainAmount = from.grainAmount,
        grainSize = from.grainSize,
        grainResolution = from.grainResolution,
        grainShadows = from.grainShadows,
        grainMidtones = from.grainMidtones,
        grainHighlights = from.grainHighlights,
        grainRoughness = from.grainRoughness,
        grainSeed = from.grainSeed,
        bypassGrain = from.bypassGrain,
        editorial = p.editorial.copy(
            grainChroma = from.editorial.grainChroma,
        ),
    )
    if (TransferGroup.FRAME in groups) p = p.copy(
        galleryFrame = from.galleryFrame,
    )
    if (TransferGroup.EXPOSURE in groups) p = p.copy(
        exposure = from.exposure,
    )
    if (TransferGroup.WB in groups) p = p.copy(
        warmthShift = from.warmthShift,
        tintShift = from.tintShift,
    )
    if (TransferGroup.CROP in groups) p = p.copy(
        cropLeft = from.cropLeft,
        cropTop = from.cropTop,
        cropRight = from.cropRight,
        cropBottom = from.cropBottom,
        cropAspectPreset = from.cropAspectPreset,
        isCropAspectInverted = from.isCropAspectInverted,
    )
    if (TransferGroup.GEOMETRY in groups) p = p.copy(
        straightenDegrees = from.straightenDegrees,
        verticalPerspective = from.verticalPerspective,
        horizontalPerspective = from.horizontalPerspective,
        quarterTurns = from.quarterTurns,
        flipHorizontal = from.flipHorizontal,
        flipVertical = from.flipVertical,
    )
    if (TransferGroup.MASK in groups) p = p.copy(
        spotlightIntensity = from.spotlightIntensity,
        spotlightRadius = from.spotlightRadius,
        spotlightX = from.spotlightX,
        spotlightY = from.spotlightY,
    )
    val next = old.copy(
        params = p,
        activeFilterId = if (look) source.activeFilterId else old.activeFilterId,
        activePresetId = if (look) source.activePresetId else old.activePresetId,
        mode = if (look) source.mode else old.mode,
        customLut = if (look) source.customLut else old.customLut,
        upright = if (TransferGroup.GEOMETRY in groups) source.upright else old.upright,
        overriddenParams = keys
    )
    if (next == old) return this
    val updated = steps.take(index) + old.copy(section = "Синхронизация") + next
    val limited = updated.takeLast(31)
    return EditProject(limited, limited.lastIndex)
}
