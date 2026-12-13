package com.example

import androidx.compose.runtime.Immutable
import org.json.JSONObject

// Hue and half-width are in degrees. Zero amount leaves even a configured band inert.
@Immutable
data class SpectralBand(val source: Float, val target: Float, val width: Float, val amount: Float = 0f) {
    fun scaled(scale: Float) = copy(amount = (amount * scale).coerceIn(0f, 1f))

    internal fun json() = JSONObject().put("source", source.toDouble()).put("target", target.toDouble())
        .put("width", width.toDouble()).put("amount", amount.toDouble())

    internal fun read(o: JSONObject?) = if (o == null) this else SpectralBand(
        o.number("source", source, 360f), o.number("target", target, 360f),
        o.number("width", width, 120f).coerceAtLeast(5f), o.number("amount", 0f)
    )

    companion object {
        val Sky = SpectralBand(210f, 12f, 58f)
        val Leaves = SpectralBand(100f, 260f, 70f)
        val UV = SpectralBand(310f, 332f, 55f)
    }
}

@Immutable
data class ChemicalBath(
    val crystals: Float = 0f, val runs: Float = 0f, val erosion: Float = 0f, val scale: Float = 0.45f
) {
    val strength get() = maxOf(crystals, runs, erosion)
    fun scaled(k: Float) = copy(crystals = (crystals*k).coerceIn(0f, 1f),
        runs = (runs*k).coerceIn(0f, 1f), erosion = (erosion*k).coerceIn(0f, 1f))
    internal fun json() = JSONObject().put("crystals", crystals.toDouble()).put("runs", runs.toDouble())
        .put("erosion", erosion.toDouble()).put("scale", scale.toDouble())

    companion object {
        internal fun read(o: JSONObject?) = if (o == null) ChemicalBath() else ChemicalBath(
            o.number("crystals", 0f), o.number("runs", 0f), o.number("erosion", 0f), o.number("scale", 0.45f)
        )
    }
}

private fun JSONObject.number(key: String, fallback: Float, max: Float = 1f) =
    optDouble(key, fallback.toDouble()).toFloat().takeIf { it.isFinite() }?.coerceIn(0f, max) ?: fallback

internal enum class BandSlot(val key: String, val initial: SpectralBand) {
    A("bandA", SpectralBand.Sky), B("bandB", SpectralBand.Leaves), UV("fluorescence", SpectralBand.UV);

    fun current(params: EditorialEffectsParams) = when (this) {
        A -> params.bandA
        B -> params.bandB
        UV -> params.fluorescence
    }
}
