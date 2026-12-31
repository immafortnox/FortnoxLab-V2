package com.example

import android.content.Context
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameParams
import com.example.gl.GalleryFrameRatio
import org.json.JSONArray
import org.json.JSONObject

internal object RecipeStore {
    const val KEY_USER_RECIPES_JSON = "user_recipes_json_v1"
    fun computeUserRecipeSubtitles(
        params: FortnoxParams,
        activeFilterId: String,
        activePresetId: String
    ): Pair<String, String> {
        val hasBaseFilmOrGrade = (activeFilterId != "bypass_raw" && !activeFilterId.startsWith("user_recipe_")) ||
            (activePresetId != "bypass_raw" && !activePresetId.startsWith("user_recipe_")) ||
            params.hasLightAdjustments ||
            params.spectralCrossIntensity > 0.01f
        val hasEffects = params.hasOpticalEffects || params.hasGalleryFrame
        return when {
            hasEffects && !hasBaseFilmOrGrade -> "Эффекты и оптика" to "Свой набор эффектов"
            hasEffects && hasBaseFilmOrGrade -> "Цвет и эффекты" to "Фильтр и оптика"
            hasBaseFilmOrGrade -> "Свет и цвет" to "Цветокоррекция"
            else -> "Свой пресет" to "Мои настройки"
        }
    }

    fun persistUserRecipes(recipes: List<FilmPreset>, context: Context?) {
        if (context == null) return
        try {
            val arr = JSONArray()
            recipes.forEach { r ->
                val p = r.params
                val obj = JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("subtitle", r.subtitle)
                    put("filterSubtitle", r.filterSubtitle)
                    put("stockCode", r.stockCode)
                    put("accentHex", r.accentHex)
                    put("halationThreshold", p.halationThreshold.toDouble())
                    put("halationRadius", p.halationRadius.toDouble())
                    put("halationIntensity", p.halationIntensity.toDouble())
                    put("halationWarmth", p.halationWarmth.toDouble())
                    put("halationBackgroundGain", p.halationBackgroundGain.toDouble())
                    put("halationSmoothness", p.halationSmoothness.toDouble())
                    put("halationBlueCompensation", p.halationBlueCompensation.toDouble())
                    put("halationColorMode", p.halationColorMode.name)
                    put("bloomThreshold", p.bloomThreshold.toDouble())
                    put("bloomRadius", p.bloomRadius.toDouble())
                    put("bloomIntensity", p.bloomIntensity.toDouble())
                    put("bloomDetails", p.bloomDetails.toDouble())
                    put("bloomSaveLights", p.bloomSaveLights.toDouble())
                    put("dreamMist", p.dreamMist.toDouble())
                    put("bloomGlowMode", p.bloomGlowMode.name)
                    put("gelFloodIntensity", p.gelFloodIntensity.toDouble())
                    put("gelFloodAngle", p.gelFloodAngle.toDouble())
                    put("gelFloodPalette", p.gelFloodPalette.name)
                    put("gelFloodSoftness", p.gelFloodSoftness.toDouble())
                    put("gelFloodBalance", p.gelFloodBalance.toDouble())
                    put("mistScatter", p.mistScatter.toDouble())
                    put("gelOffset", p.gelOffset.toDouble())
                    put("auraHaloIntensity", p.auraHaloIntensity.toDouble())
                    put("auraHaloRadius", p.auraHaloRadius.toDouble())
                    put("auraHaloSoftness", p.auraHaloSoftness.toDouble())
                    put("auraHaloPalette", p.auraHaloPalette)
                    put("spectralFringeIntensity", p.spectralFringeIntensity.toDouble())
                    put("spectralFringeAngle", p.spectralFringeAngle.toDouble())
                    put("spectralFringeSpread", p.spectralFringeSpread.toDouble())
                    put("vaselineVeil", p.vaselineVeil.toDouble())
                    put("grainChroma", p.grainChroma.toDouble())
                    put("bandA", p.editorial.bandA.json())
                    put("bandB", p.editorial.bandB.json())
                    put("fluorescence", p.editorial.fluorescence.json())
                    put("lab", p.editorial.lab.json())
                    put("chemicalBath", p.editorial.chemicalBath.json())
                    put("emulsionTraces", p.emulsionTraces.toDouble())
                    put("ortonSpillIntensity", p.ortonSpillIntensity.toDouble())
                    put("ortonSpillTone", p.ortonSpillTone.toDouble())
                    put("risoMisregistration", p.risoMisregistration.toDouble())
                    put("flashFalloff", p.flashFalloff.toDouble())
                    put("starDiffShape", p.starDiffShape)
                    put("starDiffDispersion", p.starDiffDispersion.toDouble())
                    put("starDiffSoftness", p.starDiffSoftness.toDouble())
                    put("pointIsolation", p.pointIsolation.toDouble())
                    put("starDiffTone", p.starDiffTone)
                    put("frostedGlassPattern", p.frostedGlassPattern)
                    put("frostedGlassScale", p.frostedGlassScale.toDouble())
                    put("frostedGlassAngle", p.frostedGlassAngle.toDouble())
                    put("retroPixelIntensity", p.retroPixelIntensity.toDouble())
                    put("retroPixelScale", p.retroPixelScale.toDouble())
                    put("retroPixelDither", p.retroPixelDither.toDouble())
                    put("retroPixelPalette", p.retroPixelPalette)
                    put("crtIntensity", p.crtIntensity.toDouble())
                    put("crtPitch", p.crtPitch.toDouble())
                    put("crtGlow", p.crtGlow.toDouble())
                    put("crtStyle", p.crtStyle)
                    put("y2kLcdIntensity", p.y2kLcdIntensity.toDouble())
                    put("y2kLcdScale", p.y2kLcdScale.toDouble())
                    put("y2kLcdGlare", p.y2kLcdGlare.toDouble())
                    put("y2kLcdStyle", p.y2kLcdStyle)
                    put("grainAmount", p.grainAmount.toDouble())
                    put("grainSize", p.grainSize.toDouble())
                    put("grainResolution", p.grainResolution.toDouble())
                    put("grainShadows", p.grainShadows.toDouble())
                    put("grainMidtones", p.grainMidtones.toDouble())
                    put("grainHighlights", p.grainHighlights.toDouble())
                    put("grainRoughness", p.grainRoughness.toDouble())
                    put("sharpness", p.sharpness.toDouble())
                    put("chromaticAberration", p.chromaticAberration.toDouble())
                    put("anamorphicStreak", p.anamorphicStreak.toDouble())
                    put("telecineTexture", p.telecineTexture.toDouble())
                    put("bleachBypass", p.bleachBypass.toDouble())
                    put("autochromeStarch", p.autochromeStarch.toDouble())
                    put("collodionPlate", p.collodionPlate.toDouble())
                    put("dyeTransfer", p.dyeTransfer.toDouble())
                    put("vhsChromaSmear", p.vhsChromaSmear.toDouble())
                    put("vhsLumaSharpen", p.vhsLumaSharpen.toDouble())
                    put("vhsChromaNoise", p.vhsChromaNoise.toDouble())
                    put("vhsLineJitter", p.vhsLineJitter.toDouble())
                    put("vhsTapeFloor", p.vhsTapeFloor.toDouble())
                    put("vhsFloorTint", p.vhsFloorTint.toDouble())
                    put("spectralProfile", p.spectralProfile)
                    put("offsetPrintScreen", p.offsetPrintScreen.toDouble())
                    put("edgeGlowIntensity", p.edgeGlowIntensity.toDouble())
                    put("edgeGlowStyle", p.edgeGlowStyle)
                    put("verticalPrismFlare", p.verticalPrismFlare.toDouble())
                    put("softFocusDiffusion", p.softFocusDiffusion.toDouble())
                    put("stepPrintGhost", p.stepPrintGhost.toDouble())
                    put("verticalGlassStreak", p.verticalGlassStreak.toDouble())
                    put("causticGlint", p.causticGlint.toDouble())
                    put("frostedGlass", p.frostedGlass.toDouble())
                    put("rainyGlassIntensity", p.rainyGlassIntensity.toDouble())
                    put("rainyGlassCenter", p.rainyGlassCenter.toDouble())
                    put("rainyGlassGlow", p.rainyGlassGlow.toDouble())
                    put("rainyGlassTone", p.rainyGlassTone)
                    put("liquidChromeIntensity", p.liquidChromeIntensity.toDouble())
                    put("liquidChromeScale", p.liquidChromeScale.toDouble())
                    put("liquidChromeMetal", p.liquidChromeMetal.toDouble())
                    put("liquidChromeStyle", p.liquidChromeStyle)
                    put("prismEdgeSmear", p.prismEdgeSmear.toDouble())
                    put("prismEdgeAngle", p.prismEdgeAngle.toDouble())
                    put("prismEdgeWidth", p.prismEdgeWidth.toDouble())
                    put("fractalEcho", p.fractalEcho.toDouble())
                    put("fractalEchoSpread", p.fractalEchoSpread.toDouble())
                    put("icmShutterBlur", p.icmShutterBlur.toDouble())
                    put("icmShutterAngle", p.icmShutterAngle.toDouble())
                    put("splitPrism", p.splitPrism.toDouble())
                    put("splitPrismAngle", p.splitPrismAngle.toDouble())
                    put("haloPrism", p.haloPrism.toDouble())
                    put("haloPrismCenter", p.haloPrismCenter.toDouble())
                    put("spectralPrism", p.spectralPrism.toDouble())
                    put("spectralPrismAngle", p.spectralPrismAngle.toDouble())
                    put("porcelainGloss", p.porcelainGloss.toDouble())
                    put("porcelainTint", p.porcelainTint.toDouble())
                    put("starDiffIntensity", p.starDiffIntensity.toDouble())
                    put("starDiffRays", p.starDiffRays.toDouble())
                    put("starDiffLength", p.starDiffLength.toDouble())
                    put("starDiffAngle", p.starDiffAngle.toDouble())
                    put("starDiffThreshold", p.starDiffThreshold.toDouble())
                    put("spectralCrossIntensity", p.spectralCrossIntensity.toDouble())
                    put("spectralCrossHiHue", p.spectralCrossHiHue.toDouble())
                    put("spectralCrossShHue", p.spectralCrossShHue.toDouble())
                    put("hologramIntensity", p.hologramIntensity.toDouble())
                    put("hologramSpectrum", p.hologramSpectrum.toDouble())
                    put("hologramReach", p.hologramReach.toDouble())
                    put("hologramPalette", p.hologramPalette)
                    put("silkNetIntensity", p.silkNetIntensity.toDouble())
                    put("silkNetGrid", p.silkNetGrid.toDouble())
                    put("silkNetWarmth", p.silkNetWarmth.toDouble())
                    put("ccdFlashIntensity", p.ccdFlashIntensity.toDouble())
                    put("ccdVerticalSmear", p.ccdVerticalSmear.toDouble())
                    put("ccdFlashTone", p.ccdFlashTone.toDouble())
                    put("filmLeakIntensity", p.filmLeakIntensity.toDouble())
                    put("filmLeakPalette", p.filmLeakPalette.name)
                    put("filmLeakAngle", p.filmLeakAngle.toDouble())
                    put("filmLeakSoftness", p.filmLeakSoftness.toDouble())
                    put("dreamcorePrismIntensity", p.dreamcorePrismIntensity.toDouble())
                    put("dreamcorePrismAngle", p.dreamcorePrismAngle.toDouble())
                    put("dreamcoreAuraIntensity", p.dreamcoreAuraIntensity.toDouble())
                    put("dreamcoreAuraStyle", p.dreamcoreAuraStyle)
                    put("risographPrint", p.risographPrint.toDouble())
                    put("risographPalette", p.risographPalette.name)
                    put("zineCopyPrint", p.zineCopyPrint.toDouble())
                    put("zineColorMode", p.zineColorMode.name)
                    put("lithoPrint", p.lithoPrint.toDouble())
                    put("lithoToneMode", p.lithoToneMode.name)
                    put("printScale", p.printScale.toDouble())
                    put("printShiftContrast", p.printShiftContrast.toDouble())
                    put("sabattierSolarize", p.sabattierSolarize.toDouble())
                    put("platinumPrint", p.platinumPrint.toDouble())
                    put("shutterTrail", p.shutterTrail.toDouble())
                    put("starburst", p.starburst.toDouble())
                    put("starburstRays", p.starburstRays)
                    put("starburstLength", p.starburstLength.toDouble())
                    put("starburstAngle", p.starburstAngle.toDouble())
                    put("starburstThreshold", p.starburstThreshold.toDouble())
                    put("starburstColorMode", p.starburstColorMode.name)
                    put("heliosSwirl", p.heliosSwirl.toDouble())
                    put("lomoAstigmatism", p.lomoAstigmatism.toDouble())
                    put("pushProcess", p.pushProcess.toDouble())
                    put("filmRollOff", p.filmRollOff.toDouble())
                    put("filmChemistry", p.filmChemistry.toDouble())
                    put("channelShiftIntensity", p.channelShiftIntensity.toDouble())
                    put("vignette", p.vignette.toDouble())
                    put("vignetteSize", p.vignetteSize.toDouble())
                    put("vignetteAspectRatio", p.vignetteAspectRatio.toDouble())
                    put("vignetteFeather", p.vignetteFeather.toDouble())
                    put("devContrastBoost", p.devContrastBoost.toDouble())
                    put("devGamma", p.devGamma.toDouble())
                    put("devColorSeparation", p.devColorSeparation.toDouble())
                    put("compWhitePoint", p.compWhitePoint.toDouble())
                    put("compTonalRange", p.compTonalRange.toDouble())
                    put("compImpact", p.compImpact.toDouble())
                    put("expandBlackPoint", p.expandBlackPoint.toDouble())
                    put("expandWhitePoint", p.expandWhitePoint.toDouble())
                    put("printPaperProfile", p.printPaperProfile.name)
                    put("printTonalContrast", p.printTonalContrast.toDouble())
                    put("colorHeadYellowBlue", p.colorHeadYellowBlue.toDouble())
                    put("colorHeadMagentaGreen", p.colorHeadMagentaGreen.toDouble())
                    put("colorHeadCyanRed", p.colorHeadCyanRed.toDouble())
                    put("colorHeadShadowsTone", p.colorHeadShadowsTone.toDouble())
                    put("colorHeadMidtonesTone", p.colorHeadMidtonesTone.toDouble())
                    put("colorHeadHighlightsTone", p.colorHeadHighlightsTone.toDouble())
                    put("colorHeadPreserveExposure", p.colorHeadPreserveExposure.toDouble())
                    put("filterIntensity", p.filterIntensity.toDouble())
                    put("exposure", p.exposure.toDouble())
                    put("brightness", p.brightness.toDouble())
                    put("contrast", p.contrast.toDouble())
                    put("clarity", p.clarity.toDouble())
                    put("dehaze", p.dehaze.toDouble())
                    put("denoise", p.denoise.toDouble())
                    put("highlights", p.highlights.toDouble())
                    put("shadows", p.shadows.toDouble())
                    put("warmthShift", p.warmthShift.toDouble())
                    put("tintShift", p.tintShift.toDouble())
                    put("saturation", p.saturation.toDouble())
                    put("colorDensity", p.colorDensity.toDouble())
                    put("subtractiveDepth", p.subtractiveDepth.toDouble())
                    put("spotlightIntensity", p.spotlightIntensity.toDouble())
                    put("spotlightRadius", p.spotlightRadius.toDouble())
                    put("spotlightX", p.spotlightX.toDouble())
                    put("spotlightY", p.spotlightY.toDouble())
                    put("fade", p.fade.toDouble())
                    put("shadowTintR", p.shadowTintR.toDouble())
                    put("shadowTintG", p.shadowTintG.toDouble())
                    put("shadowTintB", p.shadowTintB.toDouble())
                    put("highlightTintR", p.highlightTintR.toDouble())
                    put("highlightTintG", p.highlightTintG.toDouble())
                    put("highlightTintB", p.highlightTintB.toDouble())
                    p.toneRotations.forEach { (band, angles) ->
                        put("shadowHue_$band", angles.shadows.toDouble())
                        put("lightHue_$band", angles.highlights.toDouble())
                    }
                    put("hslRedHue", p.hslRedHue.toDouble())
                    put("hslRedSat", p.hslRedSat.toDouble())
                    put("hslRedLum", p.hslRedLum.toDouble())
                    put("hslOrangeHue", p.hslOrangeHue.toDouble())
                    put("hslOrangeSat", p.hslOrangeSat.toDouble())
                    put("hslOrangeLum", p.hslOrangeLum.toDouble())
                    put("hslYellowHue", p.hslYellowHue.toDouble())
                    put("hslYellowSat", p.hslYellowSat.toDouble())
                    put("hslYellowLum", p.hslYellowLum.toDouble())
                    put("hslGreenHue", p.hslGreenHue.toDouble())
                    put("hslGreenSat", p.hslGreenSat.toDouble())
                    put("hslGreenLum", p.hslGreenLum.toDouble())
                    put("hslCyanHue", p.hslCyanHue.toDouble())
                    put("hslCyanSat", p.hslCyanSat.toDouble())
                    put("hslCyanLum", p.hslCyanLum.toDouble())
                    put("hslBlueHue", p.hslBlueHue.toDouble())
                    put("hslBlueSat", p.hslBlueSat.toDouble())
                    put("hslBlueLum", p.hslBlueLum.toDouble())
                    put("curveMasterBlack", p.curveMasterBlack.toDouble())
                    put("curveMasterShadows", p.curveMasterShadows.toDouble())
                    put("curveMasterMidtones", p.curveMasterMidtones.toDouble())
                    put("curveMasterHighlights", p.curveMasterHighlights.toDouble())
                    put("curveMasterWhite", p.curveMasterWhite.toDouble())
                    put("curveRedBlack", p.curveRedBlack.toDouble())
                    put("curveRedShadows", p.curveRedShadows.toDouble())
                    put("curveRedMidtones", p.curveRedMidtones.toDouble())
                    put("curveRedHighlights", p.curveRedHighlights.toDouble())
                    put("curveRedWhite", p.curveRedWhite.toDouble())
                    put("curveGreenBlack", p.curveGreenBlack.toDouble())
                    put("curveGreenShadows", p.curveGreenShadows.toDouble())
                    put("curveGreenMidtones", p.curveGreenMidtones.toDouble())
                    put("curveGreenHighlights", p.curveGreenHighlights.toDouble())
                    put("curveGreenWhite", p.curveGreenWhite.toDouble())
                    put("curveBlueBlack", p.curveBlueBlack.toDouble())
                    put("curveBlueShadows", p.curveBlueShadows.toDouble())
                    put("curveBlueMidtones", p.curveBlueMidtones.toDouble())
                    put("curveBlueHighlights", p.curveBlueHighlights.toDouble())
                    put("curveBlueWhite", p.curveBlueWhite.toDouble())
                    put("fisheyeStrength", p.fisheyeStrength.toDouble())
                    put("fisheyeLensType", p.fisheyeLensType.name)
                    put("fisheyeZoom", p.fisheyeZoom.toDouble())
                    put("fisheyeChroma", p.fisheyeChroma.toDouble())
                    put("fisheyeVignette", p.fisheyeVignette.toDouble())
                    put("frameColorMode", p.frameColorMode.name)
                    put("frameCanvasRatio", p.frameCanvasRatio.name)
                    put("frameThickness", p.frameThickness.toDouble())
                    put("frameGalleryBottom", p.frameGalleryBottom)
                }
                arr.put(obj)
            }
            context.getSharedPreferences(FortnoxViewModel.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_USER_RECIPES_JSON, arr.toString())
                .apply()
        } catch (_: Exception) {
            // Ignore serialization issues
        }
    }

    fun parseUserRecipesJson(rawJson: String?): List<FilmPreset> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<FilmPreset>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val halMode = runCatching {
                    HalationColorMode.valueOf(o.optString("halationColorMode", HalationColorMode.CLASSIC_RUBY.name))
                }.getOrDefault(HalationColorMode.CLASSIC_RUBY)
                val blmMode = runCatching {
                    BloomGlowMode.valueOf(o.optString("bloomGlowMode", BloomGlowMode.PRO_MIST.name))
                }.getOrDefault(BloomGlowMode.PRO_MIST)
                val paperProfile = runCatching {
                    PrintPaperProfile.valueOf(o.optString("printPaperProfile", PrintPaperProfile.CLEAN.name))
                }.getOrDefault(PrintPaperProfile.CLEAN)

                val p = FortnoxParams(
                    halationThreshold = o.optDouble("halationThreshold", 0.56).toFloat(),
                    halationRadius = o.optDouble("halationRadius", 5.0).toFloat(),
                    halationIntensity = o.optDouble("halationIntensity", 0.0).toFloat(),
                    halationWarmth = o.optDouble("halationWarmth", 0.35).toFloat(),
                    halationBackgroundGain = o.optDouble("halationBackgroundGain", 0.50).toFloat(),
                    halationSmoothness = o.optDouble("halationSmoothness", 0.50).toFloat(),
                    halationBlueCompensation = o.optDouble("halationBlueCompensation", 0.35).toFloat(),
                    halationColorMode = halMode,
                    bloomThreshold = o.optDouble("bloomThreshold", 0.54).toFloat(),
                    bloomRadius = o.optDouble("bloomRadius", 5.6).toFloat(),
                    bloomIntensity = o.optDouble("bloomIntensity", 0.0).toFloat(),
                    bloomDetails = o.optDouble("bloomDetails", 0.60).toFloat(),
                    bloomSaveLights = o.optDouble("bloomSaveLights", 0.70).toFloat(),
                    dreamMist = o.optDouble("dreamMist", 0.0).toFloat(),
                    bloomGlowMode = blmMode,
                    gelFloodIntensity = o.optDouble("gelFloodIntensity", 0.0).toFloat(),
                    gelFloodAngle = o.optDouble("gelFloodAngle", 0.0).toFloat(),
                    gelFloodPalette = runCatching {
                        DualGelPalette.valueOf(o.optString("gelFloodPalette", DualGelPalette.COBALT_RUBY.name))
                    }.getOrDefault(DualGelPalette.COBALT_RUBY),
                    editorial = EditorialEffectsParams(
                        gelFloodSoftness = o.optDouble("gelFloodSoftness", 0.50).toFloat(),
                        gelFloodBalance = o.optDouble("gelFloodBalance", 0.0).toFloat(),
                        mistScatter = o.optDouble("mistScatter", 0.0).toFloat(),
                        gelOffset = o.optDouble("gelOffset", 0.0).toFloat(),
                        auraHaloIntensity = o.optDouble("auraHaloIntensity", 0.0).toFloat(),
                        auraHaloRadius = o.optDouble("auraHaloRadius", 0.50).toFloat(),
                        auraHaloSoftness = o.optDouble("auraHaloSoftness", 0.55).toFloat(),
                        auraHaloPalette = o.optInt("auraHaloPalette", 0).coerceIn(0, 5),
                        spectralFringeIntensity = o.optDouble("spectralFringeIntensity", 0.0).toFloat(),
                        spectralFringeAngle = o.optDouble("spectralFringeAngle", 35.0).toFloat(),
                        spectralFringeSpread = o.optDouble("spectralFringeSpread", 0.45).toFloat(),
                        vaselineVeil = o.optDouble("vaselineVeil", 0.0).toFloat(),
                        grainChroma = o.optDouble("grainChroma", 0.0).toFloat(),
                        bandA = SpectralBand.Sky.read(o.optJSONObject("bandA")),
                        bandB = SpectralBand.Leaves.read(o.optJSONObject("bandB")),
                        fluorescence = SpectralBand.UV.read(o.optJSONObject("fluorescence")),
                        lab = LabSettings.read(o.optJSONObject("lab")),
                        chemicalBath = ChemicalBath.read(o.optJSONObject("chemicalBath")),
                        emulsionTraces = o.optDouble("emulsionTraces", 0.0).toFloat(),
                        ortonSpillIntensity = o.optDouble("ortonSpillIntensity", 0.0).toFloat(),
                        ortonSpillTone = o.optDouble("ortonSpillTone", 0.0).toFloat(),
                        risoMisregistration = o.optDouble("risoMisregistration", 0.0).toFloat(),
                        flashFalloff = o.optDouble("flashFalloff", 0.0).toFloat(),
                        starDiffShape = o.optInt("starDiffShape", 0).coerceIn(0, 3),
                        starDiffDispersion = o.optDouble("starDiffDispersion", 0.0).toFloat(),
                        starDiffSoftness = o.optDouble("starDiffSoftness", 0.0).toFloat(),
                        pointIsolation = o.optDouble("pointIsolation", 0.0).toFloat(),
                        starDiffTone = o.optInt("starDiffTone", 0).coerceIn(0, 3),
                        frostedGlassPattern = o.optInt("frostedGlassPattern", 0).coerceIn(0, 3),
                        frostedGlassScale = o.optDouble("frostedGlassScale", 0.0).toFloat(),
                        frostedGlassAngle = o.optDouble("frostedGlassAngle", 0.0).toFloat(),
                        retroPixelIntensity = o.optDouble("retroPixelIntensity", 0.0).toFloat(),
                        retroPixelScale = o.optDouble("retroPixelScale", 0.45).toFloat(),
                        retroPixelDither = o.optDouble("retroPixelDither", 0.55).toFloat(),
                        retroPixelPalette = o.optInt("retroPixelPalette", 0).coerceIn(0, 4),
                        crtIntensity = o.optDouble("crtIntensity", 0.0).toFloat(),
                        crtPitch = o.optDouble("crtPitch", 0.50).toFloat(),
                        crtGlow = o.optDouble("crtGlow", 0.50).toFloat(),
                        crtStyle = o.optInt("crtStyle", 0).coerceIn(0, 2),
                        y2kLcdIntensity = o.optDouble("y2kLcdIntensity", 0.0).toFloat(),
                        y2kLcdScale = o.optDouble("y2kLcdScale", 0.48).toFloat(),
                        y2kLcdGlare = o.optDouble("y2kLcdGlare", 0.45).toFloat(),
                        y2kLcdStyle = o.optInt("y2kLcdStyle", 0).coerceIn(0, 2)
                    ),
                    grainAmount = o.optDouble("grainAmount", 0.0).toFloat(),
                    grainSize = o.optDouble("grainSize", 0.32).toFloat(),
                    grainResolution = o.optDouble("grainResolution", 0.65).toFloat(),
                    grainShadows = o.optDouble("grainShadows", 0.70).toFloat(),
                    grainMidtones = o.optDouble("grainMidtones", 0.65).toFloat(),
                    grainHighlights = o.optDouble("grainHighlights", 0.25).toFloat(),
                    grainRoughness = o.optDouble("grainRoughness", 0.35).toFloat(),
                    sharpness = o.optDouble("sharpness", 0.0).toFloat(),
                    chromaticAberration = o.optDouble("chromaticAberration", 0.0).toFloat(),
                    anamorphicStreak = o.optDouble("anamorphicStreak", 0.0).toFloat(),
                    telecineTexture = o.optDouble("telecineTexture", 0.0).toFloat(),
                    bleachBypass = o.optDouble("bleachBypass", 0.0).toFloat(),
                    autochromeStarch = o.optDouble("autochromeStarch", 0.0).toFloat(),
                    collodionPlate = o.optDouble("collodionPlate", 0.0).toFloat(),
                    dyeTransfer = o.optDouble("dyeTransfer", 0.0).toFloat(),
                    vhsChromaSmear = o.optDouble("vhsChromaSmear", 0.0).toFloat(),
                    vhsLumaSharpen = o.optDouble("vhsLumaSharpen", 0.0).toFloat(),
                    vhsChromaNoise = o.optDouble("vhsChromaNoise", 0.0).toFloat(),
                    vhsLineJitter = o.optDouble("vhsLineJitter", 0.0).toFloat(),
                    vhsTapeFloor = o.optDouble("vhsTapeFloor", 0.0).toFloat(),
                    vhsFloorTint = o.optDouble("vhsFloorTint", 0.0).toFloat(),
                    spectralProfile = o.optInt("spectralProfile", 0),
                    offsetPrintScreen = o.optDouble("offsetPrintScreen", 0.0).toFloat(),
                    edgeGlowIntensity = o.optDouble("edgeGlowIntensity", 0.0).toFloat(),
                    edgeGlowStyle = o.optInt("edgeGlowStyle", 0),
                    verticalPrismFlare = o.optDouble("verticalPrismFlare", 0.0).toFloat(),
                    softFocusDiffusion = o.optDouble("softFocusDiffusion", 0.0).toFloat(),
                    stepPrintGhost = o.optDouble("stepPrintGhost", 0.0).toFloat(),
                    verticalGlassStreak = o.optDouble("verticalGlassStreak", 0.0).toFloat(),
                    causticGlint = o.optDouble("causticGlint", 0.0).toFloat(),
                    frostedGlass = o.optDouble("frostedGlass", 0.0).toFloat(),
                    rainyGlassIntensity = o.optDouble("rainyGlassIntensity", 0.0).toFloat(),
                    rainyGlassCenter = o.optDouble("rainyGlassCenter", 0.48).toFloat(),
                    rainyGlassGlow = o.optDouble("rainyGlassGlow", 0.55).toFloat(),
                    rainyGlassTone = o.optInt("rainyGlassTone", 0).coerceIn(0, 2),
                    liquidChromeIntensity = o.optDouble("liquidChromeIntensity", 0.0).toFloat(),
                    liquidChromeScale = o.optDouble("liquidChromeScale", 0.50).toFloat(),
                    liquidChromeMetal = o.optDouble("liquidChromeMetal", 0.45).toFloat(),
                    liquidChromeStyle = o.optInt("liquidChromeStyle", 0).coerceIn(0, 3),
                    prismEdgeSmear = o.optDouble("prismEdgeSmear", 0.0).toFloat(),
                    prismEdgeAngle = o.optDouble("prismEdgeAngle", 0.0).toFloat(),
                    prismEdgeWidth = o.optDouble("prismEdgeWidth", 0.42).toFloat(),
                    fractalEcho = o.optDouble("fractalEcho", 0.0).toFloat(),
                    fractalEchoSpread = o.optDouble("fractalEchoSpread", 0.50).toFloat(),
                    icmShutterBlur = o.optDouble("icmShutterBlur", 0.0).toFloat(),
                    icmShutterAngle = o.optDouble("icmShutterAngle", 22.0).toFloat(),
                    splitPrism = o.optDouble("splitPrism", 0.0).toFloat(),
                    splitPrismAngle = o.optDouble("splitPrismAngle", 22.0).toFloat(),
                    haloPrism = o.optDouble("haloPrism", 0.0).toFloat(),
                    haloPrismCenter = o.optDouble("haloPrismCenter", 0.46).toFloat(),
                    spectralPrism = o.optDouble("spectralPrism", 0.0).toFloat(),
                    spectralPrismAngle = o.optDouble("spectralPrismAngle", 35.0).toFloat(),
                    porcelainGloss = o.optDouble("porcelainGloss", 0.0).toFloat(),
                    porcelainTint = o.optDouble("porcelainTint", 0.0).toFloat(),
                    starDiffIntensity = o.optDouble("starDiffIntensity", 0.0).toFloat(),
                    starDiffRays = o.optDouble("starDiffRays", 0.0).toFloat(),
                    starDiffLength = o.optDouble("starDiffLength", 0.0).toFloat(),
                    starDiffAngle = o.optDouble("starDiffAngle", 0.0).toFloat(),
                    starDiffThreshold = o.optDouble("starDiffThreshold", 0.0).toFloat(),
                    spectralCrossIntensity = o.optDouble("spectralCrossIntensity", 0.0).toFloat(),
                    spectralCrossHiHue = o.optDouble("spectralCrossHiHue", 0.0).toFloat(),
                    spectralCrossShHue = o.optDouble("spectralCrossShHue", 0.0).toFloat(),
                    hologramIntensity = o.optDouble("hologramIntensity", 0.0).toFloat(),
                    hologramSpectrum = o.optDouble("hologramSpectrum", 0.0).toFloat(),
                    hologramReach = o.optDouble("hologramReach", 0.0).toFloat(),
                    hologramPalette = o.optInt("hologramPalette", 0).coerceIn(0, 8),
                    silkNetIntensity = o.optDouble("silkNetIntensity", 0.0).toFloat(),
                    silkNetGrid = o.optDouble("silkNetGrid", 0.0).toFloat(),
                    silkNetWarmth = o.optDouble("silkNetWarmth", 0.0).toFloat(),
                    ccdFlashIntensity = o.optDouble("ccdFlashIntensity", 0.0).toFloat(),
                    ccdVerticalSmear = o.optDouble("ccdVerticalSmear", 0.0).toFloat(),
                    ccdFlashTone = o.optDouble("ccdFlashTone", 0.0).toFloat(),
                    filmLeakIntensity = o.optDouble("filmLeakIntensity", 0.0).toFloat(),
                    filmLeakPalette = runCatching {
                        FilmLeakPalette.valueOf(o.optString("filmLeakPalette", FilmLeakPalette.AMBER.name))
                    }.getOrDefault(FilmLeakPalette.AMBER),
                    filmLeakAngle = o.optDouble("filmLeakAngle", 0.0).toFloat(),
                    filmLeakSoftness = o.optDouble("filmLeakSoftness", 0.0).toFloat(),
                    dreamcorePrismIntensity = o.optDouble("dreamcorePrismIntensity", 0.0).toFloat(),
                    dreamcorePrismAngle = o.optDouble("dreamcorePrismAngle", 0.0).toFloat(),
                    dreamcoreAuraIntensity = o.optDouble("dreamcoreAuraIntensity", 0.0).toFloat(),
                    dreamcoreAuraStyle = o.optInt("dreamcoreAuraStyle", 0),
                    risographPrint = o.optDouble("risographPrint", 0.0).toFloat(),
                    risographPalette = runCatching {
                        RisographPalette.valueOf(o.optString("risographPalette", RisographPalette.PINK_TEAL.name))
                    }.getOrDefault(RisographPalette.PINK_TEAL),
                    zineCopyPrint = o.optDouble("zineCopyPrint", 0.0).toFloat(),
                    zineColorMode = runCatching {
                        ZineColorMode.valueOf(o.optString("zineColorMode", ZineColorMode.CLASSIC_BLACK.name))
                    }.getOrDefault(ZineColorMode.CLASSIC_BLACK),
                    lithoPrint = o.optDouble("lithoPrint", o.optDouble("cottonPaperPrint", 0.0)).toFloat(),
                    lithoToneMode = runCatching {
                        LithoToneMode.valueOf(o.optString("lithoToneMode", LithoToneMode.CYANOTYPE.name))
                    }.getOrDefault(LithoToneMode.CYANOTYPE),
                    printScale = o.optDouble("printScale", 0.50).toFloat(),
                    printShiftContrast = o.optDouble("printShiftContrast", 0.50).toFloat(),
                    sabattierSolarize = o.optDouble("sabattierSolarize", 0.0).toFloat(),
                    platinumPrint = o.optDouble("platinumPrint", 0.0).toFloat(),
                    shutterTrail = o.optDouble("shutterTrail", 0.0).toFloat(),
                    starburst = o.optDouble("starburst", 0.0).toFloat(),
                    starburstRays = o.optInt("starburstRays", 6),
                    starburstLength = o.optDouble("starburstLength", 0.55).toFloat(),
                    starburstAngle = o.optDouble("starburstAngle", 0.0).toFloat(),
                    starburstThreshold = o.optDouble("starburstThreshold", 0.74).toFloat(),
                    starburstColorMode = runCatching {
                        StarburstColorMode.valueOf(o.optString("starburstColorMode", StarburstColorMode.AUTO.name))
                    }.getOrDefault(StarburstColorMode.AUTO),
                    heliosSwirl = o.optDouble("heliosSwirl", 0.0).toFloat(),
                    lomoAstigmatism = o.optDouble("lomoAstigmatism", 0.0).toFloat(),
                    pushProcess = o.optDouble("pushProcess", 0.0).toFloat(),
                    filmRollOff = o.optDouble("filmRollOff", 0.0).toFloat(),
                    filmChemistry = o.optDouble("filmChemistry", 0.0).toFloat(),
                    channelShiftIntensity = o.optDouble("channelShiftIntensity", 1.0).toFloat(),
                    vignette = o.optDouble("vignette", 0.0).toFloat(),
                    vignetteSize = o.optDouble("vignetteSize", 0.55).toFloat(),
                    vignetteAspectRatio = o.optDouble("vignetteAspectRatio", 0.0).toFloat(),
                    vignetteFeather = o.optDouble("vignetteFeather", 0.60).toFloat(),
                    devContrastBoost = o.optDouble("devContrastBoost", 0.0).toFloat(),
                    devGamma = o.optDouble("devGamma", 0.0).toFloat(),
                    devColorSeparation = o.optDouble("devColorSeparation", 0.0).toFloat(),
                    compWhitePoint = o.optDouble("compWhitePoint", 0.85).toFloat(),
                    compTonalRange = o.optDouble("compTonalRange", 0.50).toFloat(),
                    compImpact = o.optDouble("compImpact", 0.0).toFloat(),
                    expandBlackPoint = o.optDouble("expandBlackPoint", 0.0).toFloat(),
                    expandWhitePoint = o.optDouble("expandWhitePoint", 0.0).toFloat(),
                    printPaperProfile = paperProfile,
                    printTonalContrast = o.optDouble("printTonalContrast", 0.0).toFloat(),
                    colorHeadYellowBlue = o.optDouble("colorHeadYellowBlue", 0.0).toFloat(),
                    colorHeadMagentaGreen = o.optDouble("colorHeadMagentaGreen", 0.0).toFloat(),
                    colorHeadCyanRed = o.optDouble("colorHeadCyanRed", 0.0).toFloat(),
                    colorHeadShadowsTone = o.optDouble("colorHeadShadowsTone", 0.50).toFloat(),
                    colorHeadMidtonesTone = o.optDouble("colorHeadMidtonesTone", 0.75).toFloat(),
                    colorHeadHighlightsTone = o.optDouble("colorHeadHighlightsTone", 0.50).toFloat(),
                    colorHeadPreserveExposure = o.optDouble("colorHeadPreserveExposure", 1.0).toFloat(),
                    filterIntensity = o.optDouble("filterIntensity", 1.0).toFloat(),
                    exposure = o.optDouble("exposure", 0.0).toFloat(),
                    brightness = o.optDouble("brightness", 0.0).toFloat(),
                    contrast = o.optDouble("contrast", 0.0).toFloat(),
                    clarity = o.optDouble("clarity", 0.0).toFloat(),
                    dehaze = o.optDouble("dehaze", 0.0).toFloat(),
                    denoise = o.optDouble("denoise", 0.0).toFloat(),
                    highlights = o.optDouble("highlights", 0.0).toFloat(),
                    shadows = o.optDouble("shadows", 0.0).toFloat(),
                    warmthShift = o.optDouble("warmthShift", 0.0).toFloat(),
                    tintShift = o.optDouble("tintShift", 0.0).toFloat(),
                    saturation = o.optDouble("saturation", 1.0).toFloat(),
                    colorDensity = o.optDouble("colorDensity", 0.0).toFloat(),
                    subtractiveDepth = o.optDouble("subtractiveDepth", 0.0).toFloat(),
                    spotlightIntensity = o.optDouble("spotlightIntensity", 0.0).toFloat(),
                    spotlightRadius = o.optDouble("spotlightRadius", 0.45).toFloat(),
                    spotlightX = o.optDouble("spotlightX", 0.50).toFloat(),
                    spotlightY = o.optDouble("spotlightY", 0.45).toFloat(),
                    fade = o.optDouble("fade", 0.0).toFloat(),
                    shadowTintR = o.optDouble("shadowTintR", 0.0).toFloat(),
                    shadowTintG = o.optDouble("shadowTintG", 0.0).toFloat(),
                    shadowTintB = o.optDouble("shadowTintB", 0.0).toFloat(),
                    highlightTintR = o.optDouble("highlightTintR", 0.0).toFloat(),
                    highlightTintG = o.optDouble("highlightTintG", 0.0).toFloat(),
                    highlightTintB = o.optDouble("highlightTintB", 0.0).toFloat(),
                    toneRotations = HslColorBand.entries.mapNotNull { band ->
                        val angles = ToneRotation(
                            o.optDouble("shadowHue_$band", 0.0).toFloat().coerceIn(-180f, 180f),
                            o.optDouble("lightHue_$band", 0.0).toFloat().coerceIn(-180f, 180f)
                        )
                        if (angles == ToneRotation()) null else band to angles
                    }.toMap(),
                    hslRedHue = o.optDouble("hslRedHue", 0.0).toFloat(),
                    hslRedSat = o.optDouble("hslRedSat", 0.0).toFloat(),
                    hslRedLum = o.optDouble("hslRedLum", 0.0).toFloat(),
                    hslOrangeHue = o.optDouble("hslOrangeHue", 0.0).toFloat(),
                    hslOrangeSat = o.optDouble("hslOrangeSat", 0.0).toFloat(),
                    hslOrangeLum = o.optDouble("hslOrangeLum", 0.0).toFloat(),
                    hslYellowHue = o.optDouble("hslYellowHue", 0.0).toFloat(),
                    hslYellowSat = o.optDouble("hslYellowSat", 0.0).toFloat(),
                    hslYellowLum = o.optDouble("hslYellowLum", 0.0).toFloat(),
                    hslGreenHue = o.optDouble("hslGreenHue", 0.0).toFloat(),
                    hslGreenSat = o.optDouble("hslGreenSat", 0.0).toFloat(),
                    hslGreenLum = o.optDouble("hslGreenLum", 0.0).toFloat(),
                    hslCyanHue = o.optDouble("hslCyanHue", 0.0).toFloat(),
                    hslCyanSat = o.optDouble("hslCyanSat", 0.0).toFloat(),
                    hslCyanLum = o.optDouble("hslCyanLum", 0.0).toFloat(),
                    hslBlueHue = o.optDouble("hslBlueHue", 0.0).toFloat(),
                    hslBlueSat = o.optDouble("hslBlueSat", 0.0).toFloat(),
                    hslBlueLum = o.optDouble("hslBlueLum", 0.0).toFloat(),
                    curveMasterBlack = o.optDouble("curveMasterBlack", 0.0).toFloat(),
                    curveMasterShadows = o.optDouble("curveMasterShadows", 0.25).toFloat(),
                    curveMasterMidtones = o.optDouble("curveMasterMidtones", 0.50).toFloat(),
                    curveMasterHighlights = o.optDouble("curveMasterHighlights", 0.75).toFloat(),
                    curveMasterWhite = o.optDouble("curveMasterWhite", 1.0).toFloat(),
                    curveRedBlack = o.optDouble("curveRedBlack", 0.0).toFloat(),
                    curveRedShadows = o.optDouble("curveRedShadows", 0.25).toFloat(),
                    curveRedMidtones = o.optDouble("curveRedMidtones", 0.50).toFloat(),
                    curveRedHighlights = o.optDouble("curveRedHighlights", 0.75).toFloat(),
                    curveRedWhite = o.optDouble("curveRedWhite", 1.0).toFloat(),
                    curveGreenBlack = o.optDouble("curveGreenBlack", 0.0).toFloat(),
                    curveGreenShadows = o.optDouble("curveGreenShadows", 0.25).toFloat(),
                    curveGreenMidtones = o.optDouble("curveGreenMidtones", 0.50).toFloat(),
                    curveGreenHighlights = o.optDouble("curveGreenHighlights", 0.75).toFloat(),
                    curveGreenWhite = o.optDouble("curveGreenWhite", 1.0).toFloat(),
                    curveBlueBlack = o.optDouble("curveBlueBlack", 0.0).toFloat(),
                    curveBlueShadows = o.optDouble("curveBlueShadows", 0.25).toFloat(),
                    curveBlueMidtones = o.optDouble("curveBlueMidtones", 0.50).toFloat(),
                    curveBlueHighlights = o.optDouble("curveBlueHighlights", 0.75).toFloat(),
                    curveBlueWhite = o.optDouble("curveBlueWhite", 1.0).toFloat(),
                    fisheyeOptics = FisheyeOpticsParams(
                        strength = o.optDouble("fisheyeStrength", 0.0).toFloat().coerceIn(0f, 1f),
                        lensType = runCatching {
                            FisheyeLensType.valueOf(o.optString("fisheyeLensType", FisheyeLensType.DIAGONAL_16MM.name))
                        }.getOrDefault(FisheyeLensType.DIAGONAL_16MM),
                        zoom = o.optDouble("fisheyeZoom", 1.0).toFloat().coerceIn(0.70f, 1.40f),
                        chroma = o.optDouble("fisheyeChroma", 0.35).toFloat().coerceIn(0f, 1f),
                        vignette = o.optDouble("fisheyeVignette", 0.40).toFloat().coerceIn(0f, 1f)
                    ),
                    galleryFrame = GalleryFrameParams(
                        colorMode = runCatching {
                            GalleryFrameColor.valueOf(o.optString("frameColorMode", GalleryFrameColor.NONE.name))
                        }.getOrDefault(GalleryFrameColor.NONE),
                        canvasRatio = runCatching {
                            GalleryFrameRatio.valueOf(o.optString("frameCanvasRatio", GalleryFrameRatio.MATCH_PHOTO.name))
                        }.getOrDefault(GalleryFrameRatio.MATCH_PHOTO),
                        thickness = o.optDouble("frameThickness", 0.07).toFloat().coerceIn(0.02f, 0.22f),
                        galleryBottom = o.optBoolean("frameGalleryBottom", false)
                    )
                )
                val (autoSub, autoFilterSub) = computeUserRecipeSubtitles(p, "bypass_raw", "bypass_raw")
                result.add(
                    FilmPreset(
                        id = o.optString("id", "user_recipe_$i"),
                        name = o.optString("name", "Пресет #${i + 1}"),
                        subtitle = o.optString("subtitle", autoSub).ifBlank { autoSub },
                        filterSubtitle = o.optString("filterSubtitle", autoFilterSub).ifBlank { autoFilterSub },
                        stockCode = o.optString("stockCode", "R${i + 1}"),
                        category = PresetCategory.RECIPES,
                        accentHex = o.optLong("accentHex", 0xFFFF9F0A),
                        params = p,
                        isUserRecipe = true
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
