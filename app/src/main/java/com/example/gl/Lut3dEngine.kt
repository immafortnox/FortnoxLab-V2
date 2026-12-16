package com.example.gl

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import com.example.EditorialEffectsParams
import com.example.FisheyeOpticsParams
import com.example.FortnoxParams
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Parsed Adobe / Iridas 3D LUT (`.cube`) data ready for hardware `GL_TEXTURE_3D` upload.
 *
 * Uses identity-based equality on [id] so Jetpack Compose state comparisons and GPU dirty checks
 * run in O(1) without scanning 100k+ floats.
 */
@Immutable
data class Lut3dData(
    val id: String,
    val title: String,
    val size: Int,
    val domainMinR: Float = 0.0f,
    val domainMinG: Float = 0.0f,
    val domainMinB: Float = 0.0f,
    val domainMaxR: Float = 1.0f,
    val domainMaxG: Float = 1.0f,
    val domainMaxB: Float = 1.0f,
    val rgbData: FloatArray
) {
    val pointCount: Int get() = size * size * size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Lut3dData) return false
        return id == other.id &&
            size == other.size &&
            title == other.title &&
            domainMinR == other.domainMinR &&
            domainMinG == other.domainMinG &&
            domainMinB == other.domainMinB &&
            domainMaxR == other.domainMaxR &&
            domainMaxG == other.domainMaxG &&
            domainMaxB == other.domainMaxB
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + size
        return result
    }
}

/**
 * Full-featured Adobe/Iridas `.cube` 3D LUT parser, half-float/RGBA8 GPU buffer packer,
 * and standard 33×33×33 `.cube` exporter.
 */
object Lut3dEngine {

    const val DEFAULT_EXPORT_LUT_SIZE = 33
    private const val MIN_LUT_SIZE = 2
    private const val MAX_LUT_SIZE = 65

    fun resolveDisplayTitle(context: Context, uri: Uri): String {
        var displayName: String? = null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx)
                }
            }
        }
        val raw = displayName
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "Пользовательский LUT"
        return raw.removeSuffix(".cube").removeSuffix(".CUBE").trim().ifEmpty { "Пользовательский LUT" }
    }

    fun parseCubeFromUri(context: Context, uri: Uri): Result<Lut3dData> {
        val fallbackTitle = resolveDisplayTitle(context, uri)
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalArgumentException("Файл недоступен."))
            stream.use { parseCubeLut(it, fallbackTitle) }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Parses a standard Adobe / Iridas `.cube` 3D LUT file.
     * Supports `TITLE`, `LUT_3D_SIZE`, `DOMAIN_MIN`, `DOMAIN_MAX`, comments (`#`), and tabs/spaces.
     */
    fun parseCubeLut(inputStream: InputStream, fallbackTitle: String = "Пользовательский LUT"): Result<Lut3dData> {
        return try {
            var title: String? = null
            var lutSize = -1
            val minimum = FloatArray(3)
            val maximum = FloatArray(3) { 1f }
            var rgbData: FloatArray? = null
            var cursor = 0

            inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    val raw = reader.readLine()?.removePrefix("\uFEFF") ?: break
                    // A '#' inside a quoted preset title is part of its name.
                    val comment = raw.indexOf('#', raw.lastIndexOf('"') + 1)
                    val line = (if (comment >= 0) raw.substring(0, comment) else raw).trim()
                    if (line.isEmpty()) continue

                    if (line[0] in '0'..'9' || line[0] == '-' || line[0] == '+' || line[0] == '.') {
                        val data = requireNotNull(rgbData) { "Укажите LUT_3D_SIZE перед данными." }
                        require(cursor + 3 <= data.size) { "В таблице слишком много цветов." }
                        parseRgbTriplet(line, data, cursor)
                        cursor += 3
                        continue
                    }

                    val key = line.takeWhile { it > ' ' }.uppercase(Locale.US)
                    val value = line.substring(key.length).trim()
                    when (key) {
                        "TITLE" -> title = value.trim('"', '\'').takeIf { it.isNotBlank() }
                        "LUT_3D_SIZE" -> {
                            require(rgbData == null) { "Размер таблицы указан повторно." }
                            val n = value.toIntOrNull() ?: error("Неверно указан размер таблицы.")
                            require(n in MIN_LUT_SIZE..MAX_LUT_SIZE) {
                                "Поддерживаемые размеры: от $MIN_LUT_SIZE до $MAX_LUT_SIZE. В файле: $n."
                            }
                            lutSize = n
                            rgbData = FloatArray(n * n * n * 3)
                        }
                        "LUT_1D_SIZE" -> error("Выберите трёхмерную таблицу без одномерной коррекции.")
                        "DOMAIN_MIN" -> parseRgbTriplet(value, minimum, 0)
                        "DOMAIN_MAX" -> parseRgbTriplet(value, maximum, 0)
                    }
                }
            }

            require(minimum.indices.all { minimum[it] < maximum[it] }) { "Неверный диапазон цветов LUT." }
            val finalData = requireNotNull(rgbData) { "В файле не указан размер трёхмерной таблицы." }
            require(cursor == finalData.size) {
                "Таблица неполная: ${cursor / 3} из ${finalData.size / 3} цветов."
            }

            Result.success(
                Lut3dData(
                    id = UUID.randomUUID().toString(),
                    title = (title ?: fallbackTitle).take(48),
                    size = lutSize,
                    domainMinR = minimum[0],
                    domainMinG = minimum[1],
                    domainMinB = minimum[2],
                    domainMaxR = maximum[0],
                    domainMaxG = maximum[1],
                    domainMaxB = maximum[2],
                    rgbData = finalData
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Packs [Lut3dData] into a `GL_RGBA16F` (`GL_HALF_FLOAT`) direct buffer for high-precision
     * hardware trilinear filtering on OpenGL ES 3.0.
     */
    fun packToRgba16fBuffer(lut: Lut3dData): ByteBuffer {
        val count = lut.pointCount
        val buf = ByteBuffer.allocateDirect(count * 4 * 2).order(ByteOrder.nativeOrder())
        val shortBuf = buf.asShortBuffer()
        val src = lut.rgbData
        val oneHalf = floatToHalf(1.0f)
        var idx = 0
        for (i in 0 until count) {
            shortBuf.put(floatToHalf(src[idx++]))
            shortBuf.put(floatToHalf(src[idx++]))
            shortBuf.put(floatToHalf(src[idx++]))
            shortBuf.put(oneHalf)
        }
        buf.position(0)
        return buf
    }

    /**
     * Packs [Lut3dData] into a universally-supported `GL_RGBA8` direct buffer (fallback).
     */
    fun packToRgba8Buffer(lut: Lut3dData): ByteBuffer {
        val count = lut.pointCount
        val buf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
        val src = lut.rgbData
        var idx = 0
        for (i in 0 until count) {
            val r = (src[idx++].coerceIn(0.0f, 1.0f) * 255.0f).roundToInt().toByte()
            val g = (src[idx++].coerceIn(0.0f, 1.0f) * 255.0f).roundToInt().toByte()
            val b = (src[idx++].coerceIn(0.0f, 1.0f) * 255.0f).roundToInt().toByte()
            buf.put(r)
            buf.put(g)
            buf.put(b)
            buf.put(0xFF.toByte())
        }
        buf.position(0)
        return buf
    }

    /**
     * Creates a pure color-only copy of [FortnoxParams] for baking an exact `.cube` 3D LUT.
     * Strips all spatial, geometric, framing, optical-blur, lens-refraction, print-screen, and grain stages
     * while preserving 100% of film profiles, curves, HSL, Dehancer color/tone stages, split toning,
     * color balance, cross-chemistry, gel-split, and any active custom 3D LUT.
     */
    fun stripSpatialParamsForLutBake(params: FortnoxParams): FortnoxParams = params.copy(
        // Zero spatial/optical effects
        halationIntensity = 0.0f,
        bloomIntensity = 0.0f,
        dreamMist = 0.0f,
        gelFloodIntensity = 0.0f,
        editorial = EditorialEffectsParams(
            customLutIntensity = params.customLutIntensity,
            lab = params.editorial.lab.colorOnly(),
            bandA = params.editorial.bandA, bandB = params.editorial.bandB
        ),
        grainAmount = 0.0f,
        sharpness = 0.0f,
        clarity = 0.0f,
        denoise = 0.0f,
        chromaticAberration = 0.0f,
        anamorphicStreak = 0.0f,
        telecineTexture = 0.0f,
        autochromeStarch = 0.0f,
        collodionPlate = 0.0f,
        vhsChromaSmear = 0.0f,
        vhsLumaSharpen = 0.0f,
        vhsChromaNoise = 0.0f,
        vhsLineJitter = 0.0f,
        vhsTapeFloor = 0.0f,
        offsetPrintScreen = 0.0f,
        edgeGlowIntensity = 0.0f,
        edgeGlowStyle = 0,
        verticalPrismFlare = 0.0f,
        softFocusDiffusion = 0.0f,
        stepPrintGhost = 0.0f,
        verticalGlassStreak = 0.0f,
        causticGlint = 0.0f,
        frostedGlass = 0.0f,
        rainyGlassIntensity = 0.0f,
        liquidChromeIntensity = 0.0f,
        prismEdgeSmear = 0.0f,
        fractalEcho = 0.0f,
        icmShutterBlur = 0.0f,
        splitPrism = 0.0f,
        haloPrism = 0.0f,
        spectralPrism = 0.0f,
        porcelainGloss = 0.0f,
        starDiffIntensity = 0.0f,
        hologramIntensity = 0.0f,
        silkNetIntensity = 0.0f,
        silkNetGrid = 0.0f,
        ccdFlashIntensity = 0.0f,
        ccdVerticalSmear = 0.0f,
        filmLeakIntensity = 0.0f,
        dreamcorePrismIntensity = 0.0f,
        dreamcoreAuraIntensity = 0.0f,
        risographPrint = 0.0f,
        zineCopyPrint = 0.0f,
        lithoPrint = 0.0f,
        shutterTrail = 0.0f,
        starburst = 0.0f,
        heliosSwirl = 0.0f,
        lomoAstigmatism = 0.0f,
        vignette = 0.0f,
        spotlightIntensity = 0.0f,
        // Reset geometry & framing to exact 1:1 identity
        straightenDegrees = 0.0f,
        verticalPerspective = 0.0f,
        horizontalPerspective = 0.0f,
        quarterTurns = 0,
        flipHorizontal = false,
        flipVertical = false,
        cropLeft = 0.0f,
        cropTop = 0.0f,
        cropRight = 1.0f,
        cropBottom = 1.0f,
        isGeometryEditActive = false,
        isSplitEnabled = false,
        splitPosition = 0.5f,
        diagnosticMode = 0,
        galleryFrame = GalleryFrameParams(),
        fisheyeOptics = FisheyeOpticsParams(),
        zoom = 1.0f,
        panX = 0.0f,
        panY = 0.0f
    )

    /**
     * Serializes evaluated 3D LUT RGB triplets (in R-fastest, G-middle, B-slowest order)
     * into a standard Adobe / Iridas `.cube` file compatible with DaVinci Resolve, Lightroom,
     * Premiere Pro, Final Cut Pro, and camera Real-Time LUT slots.
     */
    fun writeCubeFile(
        outputStream: OutputStream,
        title: String,
        lutSize: Int,
        rgbTriplets: FloatArray
    ) {
        require(lutSize in MIN_LUT_SIZE..MAX_LUT_SIZE)
        require(rgbTriplets.size == lutSize * lutSize * lutSize * 3)
        val safeTitle = title.replace("\"", "").replace('\n', ' ').replace('\r', ' ').trim().ifEmpty { "FortnoxLab Look" }
        // One recycled row instead of holding the entire cube twice as UTF-16 text.
        val row = CharArray(27)
        val writer = outputStream.bufferedWriter(Charsets.UTF_8)
        writer.write("# Created by FortnoxLab\nTITLE \"$safeTitle\"\nLUT_3D_SIZE $lutSize\n")
        writer.write("DOMAIN_MIN 0.000000 0.000000 0.000000\nDOMAIN_MAX 1.000000 1.000000 1.000000\n")
        for (i in rgbTriplets.indices) {
            val channel = i % 3
            val start = channel * 9
            var scaled = (rgbTriplets[i].coerceIn(0f, 1f).toDouble() * 1_000_000).roundToInt()
            for (d in 7 downTo 2) {
                row[start + d] = '0' + (scaled % 10)
                scaled /= 10
            }
            row[start] = '0' + scaled
            row[start + 1] = '.'
            row[start + 8] = if (channel == 2) '\n' else ' '
            if (channel == 2) writer.write(row)
        }
        writer.flush()
    }

    /**
     * Converts a 32-bit IEEE-754 float to a 16-bit IEEE-754 half-float (works on minSdk 24+).
     */
    fun floatToHalf(value: Float): Short {
        val bits = java.lang.Float.floatToRawIntBits(value)
        val sign = (bits ushr 16) and 0x8000
        val exp = ((bits ushr 23) and 0xFF) - 127 + 15
        var mant = bits and 0x007FFFFF

        return when {
            exp <= 0 -> {
                if (exp < -10) {
                    sign.toShort()
                } else {
                    mant = (mant or 0x00800000) ushr (1 - exp)
                    if ((mant and 0x00001000) != 0) mant += 0x00002000
                    (sign or (mant ushr 13)).toShort()
                }
            }
            exp >= 31 -> {
                (sign or 0x7C00).toShort()
            }
            else -> {
                if ((mant and 0x00001000) != 0) {
                    mant += 0x00002000
                    if ((mant and 0x00800000) != 0) {
                        mant = 0
                        return (sign or ((exp + 1) shl 10)).toShort()
                    }
                }
                (sign or (exp shl 10) or (mant ushr 13)).toShort()
            }
        }
    }

    private fun parseRgbTriplet(line: String, out: FloatArray, offset: Int) {
        var i = 0
        for (channel in 0..2) {
            while (i < line.length && line[i] <= ' ') i++
            val start = i
            while (i < line.length && line[i] > ' ') i++
            val value = line.substring(start, i).toFloatOrNull()
            require(value != null && value.isFinite() && value in -65504f..65504f) {
                "В файле .cube есть неверные значения цвета."
            }
            out[offset + channel] = value
        }
        require(i == line.length) { "Ожидались три значения RGB." }
    }
}
