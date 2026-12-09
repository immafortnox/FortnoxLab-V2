package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.AuraHaloPalette
import com.example.ChannelShiftMode
import com.example.DreamcoreAuraStyle
import com.example.EdgeCoronaStyle
import com.example.FilmPreset
import com.example.FortnoxParams
import com.example.HologramPalette
import com.example.ZineColorMode
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.StudioAccent

/**
 * Calibrated multi-stop color representation of a [FilmPreset] derived directly
 * from its underlying [FortnoxParams] shader parameters and calibrated accent.
 */
internal data class PresetPaletteSwatch(
    val shadowStop: Color,
    val midStop: Color,
    val highlightStop: Color,
    val opticalGlowStop: Color? = null,
    val isNeutralBypass: Boolean = false
)

internal fun buildPresetPaletteSwatch(preset: FilmPreset): PresetPaletteSwatch {
    if (preset.id == "bypass_raw") {
        return PresetPaletteSwatch(
            shadowStop = Color(0xFF23252C),
            midStop = Color(0xFF6B707B),
            highlightStop = Color(0xFFE4E7EE),
            opticalGlowStop = null,
            isNeutralBypass = true
        )
    }

    val p: FortnoxParams = preset.params
    val ed = p.editorial
    val accent = Color(preset.accentHex)

    // 1. Monochrome / Platinum / Collodion / Black Xerox handling
    val isMonochrome = p.saturation <= 0.14f ||
        p.collodionPlate > 0.35f ||
        (p.bleachBypass > 0.72f && p.saturation <= 0.35f) ||
        (p.zineCopyPrint > 0.35f && p.zineColorMode == ZineColorMode.CLASSIC_BLACK)

    if (isMonochrome) {
        val blackLift = (0.07f + p.fade * 0.28f + p.curveMasterBlack * 0.22f).coerceIn(0.04f, 0.26f)
        val whitePeak = (0.90f - (1f - p.curveMasterWhite) * 0.14f).coerceIn(0.74f, 0.96f)
        val midLuma = (0.46f + p.exposure * 0.12f + p.brightness * 0.15f).coerceIn(0.32f, 0.62f)

        val platinumWarmR = p.platinumPrint * 0.08f
        val platinumWarmB = -p.platinumPrint * 0.06f
        val collodionCoolB = p.collodionPlate * 0.06f

        val shColor = rgbClamped(
            blackLift + p.shadowTintR * 0.35f + p.warmthShift * 0.04f + platinumWarmR * 0.5f,
            blackLift + p.shadowTintG * 0.35f - p.tintShift * 0.03f + platinumWarmR * 0.25f,
            blackLift + p.shadowTintB * 0.35f - p.warmthShift * 0.04f + collodionCoolB
        )
        val midColor = rgbClamped(
            midLuma + (p.shadowTintR + p.highlightTintR) * 0.22f + p.warmthShift * 0.06f + platinumWarmR,
            midLuma + (p.shadowTintG + p.highlightTintG) * 0.22f - p.tintShift * 0.04f + platinumWarmR * 0.5f,
            midLuma + (p.shadowTintB + p.highlightTintB) * 0.22f - p.warmthShift * 0.06f + platinumWarmB + collodionCoolB
        )
        val hiColor = rgbClamped(
            whitePeak + p.highlightTintR * 0.30f + p.warmthShift * 0.06f + platinumWarmR,
            whitePeak + p.highlightTintG * 0.30f - p.tintShift * 0.03f + platinumWarmR * 0.4f,
            whitePeak + p.highlightTintB * 0.30f - p.warmthShift * 0.06f + platinumWarmB
        )
        val glow = resolveOpticalAccentColor(p)
        return PresetPaletteSwatch(
            shadowStop = shColor,
            midStop = midColor,
            highlightStop = hiColor,
            opticalGlowStop = glow
        )
    }

    // 2. Chromatic & Spectral Presets
    val sat = p.saturation.coerceIn(0.15f, 1.70f)
    val contrastLift = (1f + p.contrast * 0.35f + p.devContrastBoost * 0.22f).coerceIn(0.75f, 1.35f)
    val blackFloor = (0.10f + p.fade * 0.24f + p.vhsTapeFloor * 0.14f + p.curveMasterBlack * 0.18f)
        .coerceIn(0.06f, 0.28f)

    // Shadow anchor tinted by shadow split-tone + warmth/tint + chemistry
    var shColor = rgbClamped(
        blackFloor + p.shadowTintR * 0.55f + p.warmthShift * 0.05f - (contrastLift - 1f) * 0.04f,
        blackFloor + p.shadowTintG * 0.55f - p.tintShift * 0.04f - (contrastLift - 1f) * 0.04f,
        blackFloor + p.shadowTintB * 0.55f - p.warmthShift * 0.05f - (contrastLift - 1f) * 0.04f
    )
    shColor = lerp(shColor, accent.copy(alpha = 1f), (0.24f * sat.coerceAtMost(1.2f)).coerceIn(0.08f, 0.30f))

    // Midtone anchor driven by preset's calibrated stock accent & color balance
    val neutralMid = Color(0.46f, 0.46f, 0.48f)
    val accentMix = (0.64f * (sat / 1.05f).coerceIn(0.25f, 1.30f) + p.colorDensity * 0.18f).coerceIn(0.32f, 0.92f)
    var midColor = lerp(neutralMid, accent, accentMix)
    midColor = shiftColor(
        base = midColor,
        dr = p.warmthShift * 0.10f + p.colorHeadCyanRed * 0.08f + p.hslRedSat * 0.04f + p.exposure * 0.06f,
        dg = -p.tintShift * 0.08f + p.colorHeadMagentaGreen * 0.08f + p.hslGreenSat * 0.03f + p.exposure * 0.06f,
        db = -p.warmthShift * 0.10f + p.colorHeadYellowBlue * 0.08f + p.hslBlueSat * 0.04f + p.exposure * 0.06f
    )

    // Highlight anchor driven by highlight split-tone + highlight curves + paper cream
    val hiBase = rgbClamped(
        0.86f + p.highlightTintR * 0.42f + p.warmthShift * 0.09f + p.highlights * 0.04f,
        0.85f + p.highlightTintG * 0.42f - p.tintShift * 0.06f + p.highlights * 0.04f,
        0.84f + p.highlightTintB * 0.42f - p.warmthShift * 0.09f + p.highlights * 0.04f
    )
    var hiColor = lerp(hiBase, accent, (0.34f * sat.coerceAtMost(1.25f)).coerceIn(0.14f, 0.44f))

    // 3. Apply Active Shader Color Engines (matching FortnoxShaders.kt)
    if (p.filmChemistry > 0.05f && p.channelShiftIntensity > 0.02f) {
        val chemMode = ChannelShiftMode.fromChemistry(p.filmChemistry, p.channelShiftIntensity)
        if (chemMode != ChannelShiftMode.OFF) {
            val w = (p.channelShiftIntensity * 0.72f).coerceIn(0.25f, 0.85f)
            val primary = Color(chemMode.swatchHex)
            val secondary = Color(chemMode.secondarySwatchHex ?: chemMode.swatchHex)
            shColor = lerp(shColor, secondary.copy(
                red = secondary.red * 0.42f,
                green = secondary.green * 0.42f,
                blue = secondary.blue * 0.42f
            ), w * 0.75f)
            midColor = lerp(midColor, primary, w * 0.65f)
            hiColor = lerp(hiColor, lerp(primary, Color.White, 0.28f), w * 0.60f)
        }
    }

    if (p.gelFloodIntensity > 0.04f) {
        val gw = (p.gelFloodIntensity * 0.75f).coerceIn(0.20f, 0.80f)
        val gelA = Color(p.gelFloodPalette.swatchHex)
        val gelB = Color(p.gelFloodPalette.swatchHexB)
        shColor = lerp(shColor, lerp(gelA, Color.Black, 0.35f), gw * 0.8f)
        hiColor = lerp(hiColor, lerp(gelB, Color.White, 0.22f), gw * 0.8f)
        p.gelFloodPalette.swatchHexC?.let { hexC ->
            midColor = lerp(midColor, Color(hexC), gw * 0.55f)
        }
    }

    if (p.spectralCrossIntensity > 0.04f) {
        val sw = (p.spectralCrossIntensity * 0.82f).coerceIn(0.25f, 0.85f)
        val hiDeg = (((336f + p.spectralCrossHiHue) % 360f + 360f) % 360f)
        val shDeg = (((208f + p.spectralCrossShHue) % 360f + 360f) % 360f)
        val specHi = Color.hsv(hiDeg, 0.82f, 0.96f)
        val specSh = Color.hsv(shDeg, 0.88f, 0.62f)
        shColor = lerp(shColor, specSh, sw)
        hiColor = lerp(hiColor, specHi, sw)
        midColor = lerp(midColor, lerp(specSh, specHi, 0.55f), sw * 0.65f)
    }

    if (ed.auraHaloIntensity > 0.05f) {
        val aw = (ed.auraHaloIntensity * 0.70f).coerceIn(0.22f, 0.72f)
        val auraPal = AuraHaloPalette.fromCode(ed.auraHaloPalette)
        shColor = lerp(shColor, lerp(Color(auraPal.swatchHexB), Color.Black, 0.30f), aw)
        hiColor = lerp(hiColor, Color(auraPal.swatchHexA), aw)
    }

    if (p.dreamcoreAuraIntensity > 0.05f) {
        val dw = (p.dreamcoreAuraIntensity * 0.68f).coerceIn(0.20f, 0.72f)
        val dcStyle = DreamcoreAuraStyle.fromCode(p.dreamcoreAuraStyle)
        shColor = lerp(shColor, lerp(Color(dcStyle.swatchHex), Color.Black, 0.25f), dw * 0.7f)
        hiColor = lerp(hiColor, Color(dcStyle.swatchHexB), dw * 0.8f)
    }

    if (p.hologramIntensity > 0.05f) {
        val hw = (p.hologramIntensity * 0.65f).coerceIn(0.20f, 0.70f)
        val holoPal = HologramPalette.resolveActive(p.hologramPalette, p.hologramSpectrum)
        shColor = lerp(shColor, Color(holoPal.swatchHexA), hw * 0.55f)
        midColor = lerp(midColor, Color(holoPal.swatchHexB), hw * 0.65f)
        hiColor = lerp(hiColor, Color(holoPal.swatchHexC), hw * 0.70f)
    }

    if (p.zineCopyPrint > 0.08f) {
        val zm = p.zineColorMode
        val zw = (p.zineCopyPrint * 0.80f).coerceIn(0.25f, 0.85f)
        shColor = lerp(shColor, Color(zm.swatchHex), zw)
        hiColor = lerp(hiColor, Color(zm.paperSwatchHex), zw)
    }

    return PresetPaletteSwatch(
        shadowStop = shColor,
        midStop = midColor,
        highlightStop = hiColor,
        opticalGlowStop = resolveOpticalAccentColor(p)
    )
}

private fun resolveOpticalAccentColor(p: FortnoxParams): Color? = when {
    p.halationIntensity > 0.14f -> Color(p.halationColorMode.swatchHex)
    p.filmLeakIntensity > 0.14f -> Color(p.filmLeakPalette.swatchHex)
    p.edgeGlowIntensity > 0.12f -> Color(EdgeCoronaStyle.fromCode(p.edgeGlowStyle).swatchHex)
    p.bloomIntensity > 0.28f && p.bloomGlowMode.shaderCode != 7 -> Color(p.bloomGlowMode.swatchHex)
    else -> null
}

private fun rgbClamped(r: Float, g: Float, b: Float): Color = Color(
    red = r.coerceIn(0.03f, 0.98f),
    green = g.coerceIn(0.03f, 0.98f),
    blue = b.coerceIn(0.03f, 0.98f),
    alpha = 1.0f
)

private fun shiftColor(base: Color, dr: Float, dg: Float, db: Float): Color = Color(
    red = (base.red + dr).coerceIn(0.04f, 0.98f),
    green = (base.green + dg).coerceIn(0.04f, 0.98f),
    blue = (base.blue + db).coerceIn(0.04f, 0.98f),
    alpha = 1.0f
)

/**
 * Compact circular chromatic mood indicator representing the authentic tonal palette
 * and optical accent of a [FilmPreset] without bulky thumbnail boxes.
 */
@Composable
internal fun PresetMoodIndicator(
    preset: FilmPreset,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    showSelectedHalo: Boolean = true
) {
    val swatch = remember(preset.id, preset.accentHex, preset.params) {
        buildPresetPaletteSwatch(preset)
    }
    val rimColor by animateColorAsState(
        targetValue = when {
            isSelected && showSelectedHalo -> StudioAccent
            else -> HairlineMedium.copy(alpha = 0.72f)
        },
        animationSpec = tween(140),
        label = "mood_indicator_rim"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    ) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        if (swatch.isNeutralBypass) {
            val circleClip = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        center = center,
                        radius = radius
                    )
                )
            }
            clipPath(circleClip) {
                drawRect(color = swatch.shadowStop)
                val upperTriangle = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(this@Canvas.size.width, 0f)
                    lineTo(0f, this@Canvas.size.height)
                    close()
                }
                drawPath(path = upperTriangle, color = swatch.highlightStop)
            }
        } else {
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(swatch.highlightStop, swatch.midStop, swatch.shadowStop),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = radius,
                center = center
            )

            swatch.opticalGlowStop?.let { glow ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.72f),
                            glow.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width * 0.76f, this.size.height * 0.24f),
                        radius = radius * 0.95f
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        // Crisp inner dark separation stroke so light/cream palettes keep sharp silhouettes
        drawCircle(
            color = CarbonVoid.copy(alpha = 0.45f),
            radius = (radius - 0.7.dp.toPx()).coerceAtLeast(1f),
            center = center,
            style = Stroke(width = 0.9.dp.toPx())
        )

        if (isSelected && showSelectedHalo) {
            drawCircle(
                color = rimColor,
                radius = (radius - 0.75.dp.toPx()).coerceAtLeast(1f),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

/**
 * Compact calibrated tonal color swatch preserved for callers needing a surface-based tile.
 */
@Composable
internal fun PresetPalettePreviewTile(
    preset: FilmPreset,
    isSelected: Boolean,
    shape: Shape = FortnoxShapes.Card,
    modifier: Modifier = Modifier,
    overlayContent: @Composable BoxScope.() -> Unit = {}
) {
    val swatch = remember(preset.id, preset.accentHex, preset.params) {
        buildPresetPaletteSwatch(preset)
    }
    val rimColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFF3F4F6) else Color(0xFF2D323D),
        animationSpec = tween(140),
        label = "preset_swatch_rim"
    )
    val gradientBrush = remember(swatch) {
        Brush.linearGradient(
            colors = listOf(swatch.highlightStop, swatch.midStop, swatch.shadowStop),
            start = Offset(0f, 0f),
            end = Offset(140f, 140f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(gradientBrush)
            .border(
                width = if (isSelected) 1.5.dp else 0.85.dp,
                color = rimColor,
                shape = shape
            )
    ) {
        swatch.opticalGlowStop?.let { glow ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                glow.copy(alpha = 0.56f),
                                glow.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(115f, 18f),
                            radius = 92f
                        )
                    )
            )
        }

        if (preset.params.vignette < -0.15f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
        }

        overlayContent()
    }
}
