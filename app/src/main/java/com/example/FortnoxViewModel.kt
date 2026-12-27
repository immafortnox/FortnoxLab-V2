package com.example

import android.content.Context
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gl.CropAspectPreset
import com.example.gl.FortnoxGlRenderer
import com.example.gl.FramedCanvasLayout
import com.example.gl.GalleryFrameColor
import com.example.gl.GalleryFrameParams
import com.example.gl.GalleryFrameRatio
import com.example.gl.GeometryMath
import com.example.gl.Lut3dData
import com.example.gl.Lut3dEngine
import com.example.gl.ShaderBinaryCache
import com.example.io.ImageIoManager
import com.example.io.PerspectiveAnalyzer
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import com.example.io.UprightMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Multi-color palette options for Cinematic Halation (emulsion scatter).
 */
enum class HalationColorMode(
    val label: String,
    val swatchHex: Long,
    val r: Float,
    val g: Float,
    val b: Float
) {
    CLASSIC_RUBY("Рубин 800Т", 0xFFFF3B30, 1.00f, 0.16f, 0.06f),
    WARM_AMBER("Янтарь", 0xFFFF9F0A, 1.00f, 0.54f, 0.08f),
    PHOENIX_ORANGE("Феникс", 0xFFFF5722, 1.00f, 0.30f, 0.05f),
    NEON_MAGENTA("Пурпур", 0xFFFF2D78, 1.00f, 0.15f, 0.56f),
    ELECTRIC_CYAN("Циан", 0xFF00D4FF, 0.12f, 0.78f, 1.00f),
    PHOSPHOR_GREEN("Изумруд", 0xFF00E676, 0.16f, 0.94f, 0.48f),
    DREAM_VIOLET("Лаванда", 0xFFBF5AF2, 0.74f, 0.34f, 1.00f)
}

/**
 * 8 Unique Optical Bloom & Diffusion Modes for the "Свечение" section.
 */
enum class BloomGlowMode(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int
) {
    NATIVE_LIGHT("Свет кадра", 0xFFF4F6FA, 7),
    SPECTRAL_BLEED("Цветной туман", 0xFF00B0FF, 8),
    PRO_MIST("Тёплый диффузор", 0xFFFFB74D, 0),
    ORTON_DREAM("Витраж Ортона", 0xFFBF5AF2, 1),
    CYBER_NEON("Холодный неон", 0xFF00E5FF, 2),
    ANGELIC_SILK("Мягкий шёлк", 0xFFF48FB1, 3),
    PEARL_OPAL("Перламутр", 0xFF80DEEA, 4),
    GOLD_HOUR("Золотой час", 0xFFFFD54F, 5),
    CRYSTAL_MIST("Хрусталь", 0xFFB388FF, 6),
    EMBER_SPILL("Свет вывесок", 0xFFFF5225, 9),
    GILT_EDGE("Золотая кромка", 0xFFFFCA42, 10)
}

/**
 * Студийные пары световых гелей для блока «Световой гель» в разделе «Свечение».
 */
enum class DualGelPalette(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int,
    val swatchHexB: Long = swatchHex,
    val swatchHexC: Long? = null
) {
    COBALT_RUBY("Кобальт / Рубин", 0xFF0F7AFF, 0, 0xFFFF1A57),
    CRIMSON_CYAN("Алый / Циан", 0xFFFF1E38, 1, 0xFF0FE0FF),
    PETROL_COPPER("Лазурь / Медь", 0xFF0FC2F5, 2, 0xFFFF8F29),
    ULTRAVIOLET_LIME("УФ / Лайм", 0xFF8F29FF, 3, 0xFFADFF1F),
    CYAN_AMBER("Бирюза / Янтарь", 0xFF0FDBFF, 4, 0xFFFFA31A),
    MAGENTA_GOLD("Маджента / Золото", 0xFFFF1FAD, 5, 0xFFFFE029),
    EMERALD_TERRACOTTA("Изумруд / Медь", 0xFF14F57A, 6, 0xFFFF702E),
    INDIGO_PEARL("Сапфир / Жемчуг", 0xFF2461FF, 7, 0xFFEBF5FF),
    COBALT_RUBY_LIME("Кобальт / Рубин / Лайм", 0xFF1457FF, 8, 0xFFFF143D, 0xFFC2FF2E),
    ICE_CRIMSON("Лёд / Алый", 0xFFB3F0FF, 9, 0xFFFF1429, 0xFFEBBDF5),
    CYAN_OCHRE("Циан / Охра", 0xFF14EBFF, 10, 0xFFFFB838, 0xFFDBFF66),
    PASTEL_CLOUD("Пастельное облако", 0xFF8FFAFF, 11, 0xFFFF9EDE, 0xFFFFBD8A),
    ULTRA_PEACH("Ультра / Персик", 0xFF2442FF, 12, 0xFFFFAD70),
    EMERALD_MAGENTA("Изумруд / Маджента", 0xFF14FFA3, 13, 0xFFFF29D1),
    FUCHSIA_AQUA("Фуксия / Аква", 0xFFF21878, 14, 0xFF32E7EF),
    CORAL_UV("Коралл / Ультрафиолет", 0xFFFF5269, 15, 0xFF6842FF)
}

/**
 * 6 двуцветных палитр инструмента «Эффекты → Ореол → Аура» (ядро света + внешний разлив).
 */
enum class AuraHaloPalette(
    val label: String,
    val tagSuffix: String,
    val shaderCode: Int,
    val swatchHexA: Long,
    val swatchHexB: Long
) {
    ICE_RUBY("Лёд / Рубин", "ice_ruby", 0, 0xFFC4F2FF, 0xFFFF2442),
    COBALT_CARMINE("Кобальт / Кармин", "cobalt_carmine", 1, 0xFF2874FF, 0xFFFF1F5A),
    CYAN_LIME("Циан / Лайм", "cyan_lime", 2, 0xFF00E5FF, 0xFFA6FF2E),
    SAKURA_LAVENDER("Сакура / Лаванда", "sakura_lavender", 3, 0xFFFF90CC, 0xFFA87CFF),
    AMBER_VIOLET("Янтарь / Фиолет", "amber_violet", 4, 0xFFFFAE42, 0xFF8B4DFF),
    PASTEL_RAINBOW("Пастельная радуга", "pastel_rainbow", 5, 0xFF9EEBFF, 0xFFFF96C5);

    companion object {
        fun fromCode(code: Int): AuraHaloPalette =
            entries.firstOrNull { it.shaderCode == code } ?: ICE_RUBY
    }
}

/**
 * 6-Vector Selective Color Calibration bands for the "Свет -> HSL" tool.
 */
enum class HslColorBand(
    val label: String,
    val swatchHex: Long
) {
    RED("Красный", 0xFFFF3B30),
    ORANGE("Оранжевый", 0xFFFF9500),
    YELLOW("Жёлтый", 0xFFFFD60A),
    GREEN("Зелёный", 0xFF32D74B),
    CYAN("Голубой", 0xFF00E5FF),
    BLUE("Синий", 0xFF5E5CE6)
}

/**
 * Curated studio color swatches for Shadow & Highlight Split-Toning in the "Свет -> Тонирование" tool.
 */
enum class SplitTonePalette(
    val label: String,
    val swatchHex: Long,
    val r: Float,
    val g: Float,
    val b: Float
) {
    NEUTRAL("Чистый", 0xFF8E8E93, 0.00f, 0.00f, 0.00f),
    TEAL_CYAN("Циан", 0xFF00C7BE, -0.12f, 0.07f, 0.16f),
    COBALT_BLUE("Кобальт", 0xFF0A84FF, -0.10f, -0.02f, 0.18f),
    EMERALD("Изумруд", 0xFF30D158, -0.10f, 0.14f, 0.04f),
    VIOLET("Индиго", 0xFFBF5AF2, 0.09f, -0.05f, 0.16f),
    WARM_GOLD("Золото", 0xFFFF9F0A, 0.16f, 0.09f, -0.12f),
    PEACH_AMBER("Персик", 0xFFFF6B35, 0.17f, 0.06f, -0.09f),
    ROSE_CARMINE("Кармин", 0xFFFF375F, 0.16f, -0.05f, 0.07f),
    CREAM_SILK("Сливки", 0xFFFFD60A, 0.12f, 0.10f, -0.07f)
}

/**
 * Export format & resolution presets.
 */
enum class ExportQualityPreset(
    val label: String,
    val asPng: Boolean,
    val jpegQuality: Int,
    val maxDimension: Int
) {
    JPG_MAX("JPG 98%", asPng = false, jpegQuality = 98, maxDimension = 0),
    PNG_LOSSLESS("PNG 100%", asPng = true, jpegQuality = 100, maxDimension = 0),
    WEB_2K("JPG 2K", asPng = false, jpegQuality = 95, maxDimension = 2048);

    // The output limit applies after cropping. Decode just enough of the original
    // to fill that output, subject to the same memory cap as full-size export.
    internal fun decodeLimit(width: Int, height: Int, params: FortnoxParams): Int {
        val cap = ImageIoManager.MAX_EXPORT_DIMENSION
        if (maxDimension == 0 || width <= 0 || height <= 0) return cap
        val swapped = params.quarterTurns % 2 != 0
        val w = if (swapped) height else width
        val h = if (swapped) width else height
        val cropW = w * (params.cropRight - params.cropLeft).coerceIn(0.1f, 1f)
        val cropH = h * (params.cropBottom - params.cropTop).coerceIn(0.1f, 1f)
        val required = maxDimension.toDouble() * max(w, h) / max(cropW, cropH)
        return kotlin.math.ceil(required).toInt().coerceIn(maxDimension, cap)
    }
}

/**
 * 11 оптических, стеклянных и лабораторных эффектов в разделе «Эффекты»,
 * выстроенных в 3 смысловых кластера:
 * 0 — Свет и стекло | 1 — Плёнка и оптика | 2 — Ретро-лаб
 */
enum class EffectToolItem(
    val label: String,
    val shortHint: String,
    val clusterIndex: Int,
    val lab: LabTool? = null
) {
    GLASS("Стекло", "Матовое, мокрое и жидкое стекло", 0),
    PORCELAIN_GLOSS("Жемчуг", "Перламутр и голография", 0),
    BLOOM("Мягкое свечение", "Мягкое свечение и дымка", 0),
    HALATION("Световой ореол", "Контурное свечение бликов", 0),
    STARBURST("Звёзды", "Звёздные блики", 0),
    VINTAGE_OPTICS("Оптика", "Оптика, призмы и движение", 1),
    LIGHT_LEAK("Засветки", "Засветка плёнки", 1),
    GRAIN("Зерно", "Серебряные гранулы 35 мм", 1),
    VIGNETTE("Виньетка", "Оптическое затемнение краёв", 1),
    VHS_TAPE("Видеолента", "Видеокассета и телеэфир", 2),
    LAB_PRINT("Печать", "Растр, ксерокс и фотолаборатория", 2),
    SPECTRAL_MASKS("Спектральные маски", "Два независимых цветовых диапазона", 0),
    FLUORESCENCE("Флуоресценция", "Свечение выбранного оттенка", 0),
    CHEMICAL_BATH("Химическая эмульсия", "Кристаллы и вымывание красителя", 1),
    CURVE("Спектральные кривые", "Оттенок меняется от теней к светам", 1, LabTool.CURVE),
    INFRARED("ИК-микшер", "Имитация инфракрасной плёнки", 1, LabTool.INFRARED),
    PALETTE("Замена цвета", "Выборочная замена трёх оттенков", 1, LabTool.PALETTE),
    INTERFERENCE("Радужная плёнка", "Радужные переливы тонкой плёнки", 1, LabTool.INTERFERENCE),
    TRAIL("Цветной шлейф", "Длинная выдержка с разделением цветов", 1, LabTool.TRAIL),
    ASTIGMATISM("Вытянутые блики", "Вытянутые блики с поворотом по краям", 1, LabTool.ASTIGMATISM),
    GRADIENT("Карта яркости", "Три оттенка от теней к светам", 1, LabTool.GRADIENT),
    GLOW("Выборочное свечение", "Свечение по оттенку и яркости", 0, LabTool.GLOW),
}

/**
 * 3 тональных настроения «Мокрого стекла / Дымки окна» (мягкое запотевание и свечение огней без капель).
 */
enum class RainyGlassTone(
    val label: String,
    val tagSuffix: String,
    val shaderCode: Int,
    val swatchHex: Long
) {
    CLEAN_STEAM("Чистый пар", "clean", 0, 0xFFE2ECF8),
    NIGHT_RAIN("Ночной дождь", "night", 1, 0xFF7CB6F5),
    WARM_WINDOW("Тёплое окно", "warm", 2, 0xFFFFC58A);

    companion object {
        fun fromShaderCode(code: Int): RainyGlassTone =
            entries.firstOrNull { it.shaderCode == code } ?: CLEAN_STEAM
    }
}

/**
 * 4 авторских стиля «Жидкого стекла / Хром-капель» на бесшумном C∞-поле нормалей.
 */
enum class LiquidChromeStyle(
    val label: String,
    val tagSuffix: String,
    val shaderCode: Int,
    val defaultMetalness: Float,
    val accentHex: Long,
    val swatchHexA: Long,
    val swatchHexB: Long
) {
    LIQUID_GLASS("Жидкое стекло", "glass", 0, 0.28f, 0xFFA4DBFF, 0xFFD9F3FF, 0xFFA2C4FF),
    MERCURY("Ртуть", "mercury", 1, 0.86f, 0xFFD8E4F8, 0xFFF2F6FC, 0xFF8CA8C8),
    DROPLETS("Капли", "droplets", 2, 0.56f, 0xFFB8E2FF, 0xFFE6F7FF, 0xFFC5B4FF),
    WAVE("Волна", "wave", 3, 0.42f, 0xFF9AD8F2, 0xFFBAEFFF, 0xFF96B8FF);

    companion object {
        fun fromShaderCode(code: Int): LiquidChromeStyle =
            entries.firstOrNull { it.shaderCode == code } ?: LIQUID_GLASS
    }
}

/**
 * 12 готовых стилей аналоговых плёночных засветок (разные формы и спектральные палитры).
 */
enum class FilmLeakPalette(
    val label: String,
    val swatchHex: Long,
    val secondarySwatchHex: Long,
    val shaderCode: Int
) {
    AMBER("Янтарь", 0xFFFF9F1C, 0xFFFFE59E, 0),
    RUBY("Рубин", 0xFFFF2E4C, 0xFFFF944D, 1),
    SUNSET("Закат", 0xFFFF5FA2, 0xFFFFC178, 2),
    CYAN("Циан", 0xFF00D8FF, 0xFF7B8BFF, 3),
    RAINBOW("Радуга", 0xFFFF5CC8, 0xFF47E5FF, 4),
    NEON_MAGENTA("Маджента", 0xFFFF24D4, 0xFF8338EC, 5),
    EMERALD("Изумруд", 0xFF1CE896, 0xFF3CD6FF, 6),
    SOLAR_BURN("Солнце", 0xFFFF5500, 0xFFFFF4C2, 7),
    PRISM_BEAM("Призма", 0xFFFF70C8, 0xFF38E8FF, 8),
    SPROCKET_35("Перфорация", 0xFFFF4B2B, 0xFFFFC95C, 9),
    DOUBLE_STREAK("Двойной луч", 0xFFFF3D3D, 0xFFFFBE3D, 10),
    CORNER_HALO("Угловой свет", 0xFFFF7D3B, 0xFFFF5DA8, 11)
}

/**
 * 3 стиля оптического ореола Dreamcore («Объектив → Призмы → Призма сна»).
 */
enum class DreamcoreAuraStyle(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int,
    val swatchHexB: Long = swatchHex,
    val swatchHexC: Long? = null
) {
    CRIMSON_VEIL("Алая вуаль", 0xFFFF171C, 0, 0xFFC2FFF7),
    SCARLET_RADAR("Алый радар", 0xFF38B8FF, 1, 0xFFFF3D1A, 0xFFC261DB),
    ETHER_PRISM("Эфир", 0xFF3D8FFF, 2, 0xFFFA75DB, 0xFFFFCC57);

    companion object {
        fun fromCode(code: Int): DreamcoreAuraStyle =
            entries.firstOrNull { it.shaderCode == code } ?: CRIMSON_VEIL
    }
}

/**
 * 4 быстрых пресета деки для ручной панели «Эффекты → VHS».
 */
enum class VhsDeckPreset(
    val label: String,
    val swatchHex: Long,
    val chromaSmear: Float,
    val lumaSharpen: Float,
    val lineJitter: Float,
    val chromaNoise: Float,
    val tapeFloor: Float,
    val floorTint: Float
) {
    VHS_94("Кассета 94", 0xFFFF9F43, 0.56f, 0.38f, 0.34f, 0.40f, 0.36f, 0.28f),
    NIGHT_TV("Ночной эфир", 0xFF4CC9F0, 0.62f, 0.72f, 0.42f, 0.48f, 0.44f, -0.68f),
    BETACAM_SP("Телехроника", 0xFF72EFDD, 0.28f, 0.66f, 0.10f, 0.18f, 0.22f, -0.16f),
    WORN_TAPE("Износ ленты", 0xFFFF5E7E, 0.84f, 0.46f, 0.78f, 0.80f, 0.74f, 0.14f)
}

/**
 * Color modes for the reworked Starburst diffraction filter («Эффекты» -> «Лучи»).
 */
enum class StarburstColorMode(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int
) {
    AUTO("Авто", 0xFFF4F6FA, 0),
    WARM("Тёплый", 0xFFFFB74D, 1),
    CRIMSON("Малиновый", 0xFFFF2D78, 2),
    CYAN("Бирюзовый", 0xFF00E5FF, 3),
    RAINBOW("Радужный", 0xFFBF5AF2, 4)
}

/**
 * Selectable spectral rim palettes for «Эффекты → Печать → Корона».
 */
enum class EdgeCoronaStyle(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int,
    val swatchHexB: Long = swatchHex
) {
    PHOSPHOR("Фосфор", 0xFFA8FAB8, 1, 0xFFADBDF5),
    HARBOR("Причал", 0xFFFF29D6, 2, 0xFF1AF5FF),
    RUBY_RIM("Рубин", 0xFFFF3824, 3, 0xFFFF9E33),
    PRISM_OPAL("Призма", 0xFFC28AFF, 4, 0xFF3DF0FF);

    companion object {
        fun fromCode(code: Int): EdgeCoronaStyle =
            entries.firstOrNull { it.shaderCode == code } ?: PHOSPHOR
    }
}

/**
 * 12 уникальных дизайнерских палитр для инструмента «Эффекты → Глянец → Голография».
 * Первые 4 используют классический непрерывный спектр (shaderCode = 0) с обратной совместимостью,
 * а 8 авторских палитр (shaderCode = 1..8) задают индивидуальные 3-цветные гармонические переливы.
 */
enum class HologramPalette(
    val label: String,
    val tagSuffix: String,
    val shaderCode: Int,
    val defaultSpectrum: Float,
    val accentHex: Long,
    val swatchHexA: Long,
    val swatchHexB: Long,
    val swatchHexC: Long
) {
    OPAL("Опал", "opal", 0, 0.08f, 0xFFEBDDF8, 0xFFD6F2FF, 0xFFFCE4F4, 0xFFEBDDF8),
    LAVENDER("Лаванда", "lavender", 0, 0.38f, 0xFFD5A6FF, 0xFFC594FF, 0xFFFFB2DC, 0xFFD8B8FF),
    CYAN("Циан", "cyan", 0, 0.64f, 0xFF7CE8FF, 0xFF56ECFF, 0xFF8AA8FF, 0xFFC084FF),
    CHROME("Хром", "chrome", 0, 0.94f, 0xFFFF96E6, 0xFFFF6EC7, 0xFF6EF3D6, 0xFF64B5FF),
    AURORA("Аврора", "aurora", 1, 0.50f, 0xFF66F2C2, 0xFF5BF5C8, 0xFF39D99B, 0xFF9C72FF),
    PEACH("Персик", "peach", 2, 0.50f, 0xFFFFB396, 0xFFFFAE8A, 0xFFFF96B8, 0xFFFFE4B5),
    OIL_SLICK("Нефть", "oil", 3, 0.50f, 0xFF42D6CC, 0xFF1EB8C2, 0xFFD446B0, 0xFFF29A4B),
    SUNSET("Закат", "sunset", 4, 0.50f, 0xFFFF78B4, 0xFFFF824D, 0xFFFF4DA6, 0xFFB078FF),
    MERCURY("Ртуть", "mercury", 5, 0.50f, 0xFFC8DCFF, 0xFFE8EEF8, 0xFF8EC2FF, 0xFFFFFFFF),
    CARAMEL("Карамель", "caramel", 6, 0.50f, 0xFFFFB8D8, 0xFFFF9EC8, 0xFFFFF09E, 0xFF96F2D7),
    ULTRA("Ультра", "ultra", 7, 0.50f, 0xFF8C92FF, 0xFF4B7BFF, 0xFF8A54FF, 0xFFFF5CD6),
    RUBY("Рубин", "ruby", 8, 0.50f, 0xFFFF6E8A, 0xFFFF4064, 0xFFFF806E, 0xFFFFC0D0);

    companion object {
        fun resolveActive(shaderCode: Int, spectrum: Float): HologramPalette {
            if (shaderCode in 1..8) {
                return entries.firstOrNull { it.shaderCode == shaderCode } ?: OPAL
            }
            val s = spectrum.coerceIn(0.0f, 1.0f)
            return when {
                s < 0.23f -> OPAL
                s < 0.51f -> LAVENDER
                s < 0.79f -> CYAN
                else -> CHROME
            }
        }
    }
}

/**
 * 2 базовых стиля тиражной печати в единой ленте «Эффекты → Печать» (Растр и Ксерокс).
 */
enum class AnalogPrintStyle(
    val label: String,
    val shortHint: String
) {
    HALFTONE("Растр", "Журнальный офсет"),
    ZINE_COPY("Ксерокс", "Зернистый тонер и контраст")
}

/**
 * Цветовые режимы тонера и бумаги для режима «Ксерокс» (Zine Copy).
 */
enum class ZineColorMode(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int,
    val paperSwatchHex: Long = 0xFFEAE6DC
) {
    CLASSIC_BLACK("Чёрный", 0xFF1E1E24, 0, 0xFFE8E4DA),
    TEXTURE_ONLY("Текстура", 0xFFE6DFD0, 1, 0xFF9C968A),
    COBALT_CREAM("Кобальт", 0xFF1A47A6, 2, 0xFFF2E2C4),
    FLUO_MAGENTA("Маджента", 0xFFE81D76, 3, 0xFFFCE2EE),
    ACID_GREEN("Кислотный", 0xFF1F9E4A, 4, 0xFFD9F7BE),
    WARM_OCHRE("Охра", 0xFFA66122, 5, 0xFFF2D6AE)
}

/**
 * Выразительные двухцветные пары соевых чернил для режима «Ризограф».
 */
enum class RisographPalette(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int,
    val swatchHexB: Long = swatchHex
) {
    PINK_TEAL("Розовый / Бирюза", 0xFFFF2E88, 0, 0xFF00C9B8),
    ORANGE_INDIGO("Оранжевый / Индиго", 0xFFFF641A, 1, 0xFF3F51B5),
    RED_GREEN("Красный / Зелёный", 0xFFE62B2B, 2, 0xFF2EBD59)
}

/**
 * Тональные процессы контактной печати для режима «Литография».
 */
enum class LithoToneMode(
    val label: String,
    val swatchHex: Long,
    val shaderCode: Int
) {
    CYANOTYPE("Цианотипия", 0xFF154E8F, 0),
    WARM_LITHO("Литография", 0xFF6E5B3A, 1)
}

/**
 * Логическая группировка 12 режимов раздела «Эффекты → Объектив»:
 * 1) Оптика — характер линзы (Анаморфот, Гелиос, Хроматика, Матовое стекло)
 * 2) Призмы — все 5 стеклянных призменных эффектов в одном месте
 * 3) Движение — эффекты выдержки и динамики (Плавный смаз, Шлейф света, Радиал)
 */
enum class LensOpticsGroup(val label: String) {
    LENS("Оптика"),
    PRISMS("Призмы"),
    MOTION("Движение")
}

/**
 * 3 physical optical Fisheye lens projections for «Эффекты → Объектив → Оптика → Фишай».
 */
enum class FisheyeLensType(
    val label: String,
    val shortHint: String,
    val shaderCode: Int
) {
    DIAGONAL_16MM("16 мм, диагональ", "Диагональный 180° без чёрных углов", 0),
    CIRCULAR_8MM("8 мм, круг", "Круговой 180° с мягкой оправой", 1),
    STEREOGRAPHIC("Сфера", "Стереографическая проекция", 2)
}

/**
 * Immutable optical Fisheye lens parameters (pre-emulsion Pass 0A).
 */
@Immutable
data class FisheyeOpticsParams(
    val strength: Float = 0.0f,             // [0.00 .. 1.00] Optical curvature intensity (0 = Off)
    val lensType: FisheyeLensType = FisheyeLensType.DIAGONAL_16MM,
    val zoom: Float = 1.0f,                 // [0.70 .. 1.40] Optical barrel zoom / circle diameter
    val chroma: Float = 0.35f,              // [0.00 .. 1.00] Radial R/G/B glass dispersion
    val vignette: Float = 0.40f             // [0.00 .. 1.00] Physical cos^4(theta) illumination falloff
) {
    val isActive: Boolean
        get() = strength > 0.005f
}

/**
 * Подрежимы оптики («Объектив») и лабораторной печати («Печать»).
 */
enum class VintageOpticMode(
    val label: String,
    val shortHint: String,
    val isLabPrint: Boolean = false,
    val lensGroup: LensOpticsGroup? = null
) {
    ANAMORPHIC("Анаморфот", "Горизонтальный блик", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    FISHEYE("Фишай", "Сверхширокоугольная проекция", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    HELIOS_SWIRL("Гелиос", "Вихревое портретное боке", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    CHROMATIC("Хроматика", "Спектральная дисперсия краёв", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    RADIAL_ZOOM("Радиал", "Динамика от центра к краям", isLabPrint = false, lensGroup = LensOpticsGroup.MOTION),
    SHUTTER_TRAIL("Шлейф света", "Ночной шлейф огней", isLabPrint = false, lensGroup = LensOpticsGroup.MOTION),
    FROSTED_GLASS("Стекло", "Матовое стекло", isLabPrint = false, lensGroup = null),
    SILK_NET("Шёлк", "Портретная шёлковая сетка", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    CCD_FLASH("Вспышка 2000-х", "Вспышка компактной камеры", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    SPECTRAL_FRINGE("Кайма спектра", "Радужная дисперсия граней", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    VASELINE_GLOW("Софт-вуаль", "Мягкий фокус и дымка", isLabPrint = false, lensGroup = LensOpticsGroup.LENS),
    PRISM_EDGE("Боковая", "Светящийся шлейф с края", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    FRACTAL_ECHO("Эхо", "Отражения в гранях призмы", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    SPLIT_PRISM("Сплит", "Двойное преломление", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    HALO_PRISM("Ореол", "Кольцо отражений", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    SPECTRAL_PRISM("Спектр", "Спектральный луч и блик", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    DREAMCORE_PRISM("Призма сна", "Радужное преломление и ореол", isLabPrint = false, lensGroup = LensOpticsGroup.PRISMS),
    ICM_SHUTTER("Плавный смаз", "Живописная длинная выдержка", isLabPrint = false, lensGroup = LensOpticsGroup.MOTION),
    TELECINE_PRINT("Телекино", "Фактура оцифрованной киноплёнки", isLabPrint = true),
    OFFSET_SCREEN("Офсетная печать", "Журнальный растр", isLabPrint = true),
    ZINE_COPY("Ксерокс", "Зернистый тонер и контраст", isLabPrint = true),
    EDGE_CORONA("Корона", "Спектральный контурный ореол", isLabPrint = true),
    RETRO_PIXEL("Ретро-пиксель", "Однобитный растр", isLabPrint = true),
    CRT_MONITOR("ЭЛТ-экран", "Люминофор и строки развёртки", isLabPrint = true),
    Y2K_LCD("ЖК-матрица", "Субпиксельная матрица 2000-х", isLabPrint = true),
    RISOGRAPH("Ризограф", "Трафарет со сдвигом красок", isLabPrint = true),
    BLEACH_BYPASS("Серебро", "Удержание серебра в эмульсии", isLabPrint = true),
    SABATTIER("Соляризация", "Частичная инверсия тонов", isLabPrint = true),
    PLATINUM("Платина", "Платинотипия и барит", isLabPrint = true),
    AUTOCHROME("Автохром", "Цветной растр Люмьера", isLabPrint = true),
    COLLODION("Коллодий", "Мокрая серебряная пластина", isLabPrint = true),
    DYE_TRANSFER("Гидротип", "Матричная кинопечать", isLabPrint = true),
    STEP_GHOST("Ступенчатый шлейф", "Повтор контуров при движении", lensGroup = LensOpticsGroup.MOTION),
    GLASS_STREAK("Стеклянный блик", "Тонкий вертикальный след отражения", lensGroup = LensOpticsGroup.LENS),
    CAUSTIC("Каустика", "Водяные переливы и хрустальные искры", lensGroup = LensOpticsGroup.LENS),
    PLUME("Спектральный луч", "Вертикальная дифракция на бликах", isLabPrint = true),
    CONTACT_PRINT("Контактная печать", "Цианотипия и тёплая литография", isLabPrint = true);

    companion object {
        val lensModes: List<VintageOpticMode> = entries.filter { !it.isLabPrint && it.lensGroup != null }
        val labPrintModes: List<VintageOpticMode> = entries.filter { it.isLabPrint }

        /**
         * Единая плоская лента раздела «Печать» с растром, ксероксом, телекино, короной
         * и новыми текстурами: Ретро-пиксель (1-bit дизеринг), ЭЛТ / CRT и ЖК-матрица Y2K.
         */
        val unifiedPrintModes: List<VintageOpticMode> = listOf(
            OFFSET_SCREEN,
            ZINE_COPY,
            TELECINE_PRINT,
            EDGE_CORONA,
            RETRO_PIXEL,
            CRT_MONITOR,
            Y2K_LCD
        )

        fun modesForLensGroup(group: LensOpticsGroup): List<VintageOpticMode> = when (group) {
            LensOpticsGroup.LENS -> listOf(ANAMORPHIC, FISHEYE, HELIOS_SWIRL, CHROMATIC, SPECTRAL_FRINGE, VASELINE_GLOW, SILK_NET, CCD_FLASH, GLASS_STREAK, CAUSTIC)
            LensOpticsGroup.PRISMS -> listOf(PRISM_EDGE, FRACTAL_ECHO, SPLIT_PRISM, HALO_PRISM, SPECTRAL_PRISM, DREAMCORE_PRISM)
            LensOpticsGroup.MOTION -> listOf(ICM_SHUTTER, SHUTTER_TRAIL, RADIAL_ZOOM, STEP_GHOST)
        }
    }
}

/**
 * Categories for organizing chemical processes in «Цвет → Кросс-процесс».
 */
enum class CrossChemCategory(val label: String) {
    ALL("Все"),
    CINE_CROSS("Кросс"),
    IR_SPECTRUM("ИК"),
    LAB_TONING("Лаб")
}

/**
 * Selectable Cross-Processing & Spectral Channel Shift modes in the «Эффекты» section.
 */
enum class ChannelShiftMode(
    val label: String,
    val chemistryCode: Float,
    val swatchHex: Long,
    val category: CrossChemCategory = CrossChemCategory.CINE_CROSS,
    val shortHint: String = "",
    val secondarySwatchHex: Long? = null
) {
    OFF("Выкл", 0.00f, 0xFF8E8E93, CrossChemCategory.ALL, "Чистая проявка"),
    CROSS_E6("Кросс Е-6", 0.96f, 0xFFFF9F0A, CrossChemCategory.CINE_CROSS, "Слайд в негативной химии", 0xFF1F7A8C),
    AEROCHROME_IR("ИК Аэрохром", 0.12f, 0xFFFF2D78, CrossChemCategory.IR_SPECTRUM, "Пунцовая ИК-листва", 0xFF3A1C32),
    TURQUOISE_XR("Бирюза ИК", 0.42f, 0xFF00E5FF, CrossChemCategory.IR_SPECTRUM, "Бирюзовый сдвиг спектра", 0xFFFF7A59),
    PURPLE_XR("Пурпур ИК", 0.32f, 0xFFBF5AF2, CrossChemCategory.IR_SPECTRUM, "Пурпурный сдвиг спектра", 0xFF284B63),
    CRIMSON_GARDEN("Алый Сад", 0.56f, 0xFFFF1744, CrossChemCategory.IR_SPECTRUM, "Багряный хлорофилл", 0xFF00BCD4),
    STAGE_AURA("Сценический свет", 0.48f, 0xFF80DEEA, CrossChemCategory.CINE_CROSS, "Холодный софит и янтарь", 0xFFFF9F1C),
    NEON_STAR("Розовый спектр", 0.78f, 0xFFFF4081, CrossChemCategory.IR_SPECTRUM, "Фуксия в зелени", 0xFF2EC4B6),
    PRISM_WHEEL("Призма спектра", 0.84f, 0xFF7C4DFF, CrossChemCategory.IR_SPECTRUM, "Круговой сдвиг фаз", 0xFFFFD166),
    AURORA_IR("Аврора Спектр", 0.90f, 0xFF00E5FF, CrossChemCategory.IR_SPECTRUM, "Бирюзовое сияние", 0xFF7B2CBF),
    COBALT_LIME("Кобальт-Лайм", 0.72f, 0xFF00E676, CrossChemCategory.CINE_CROSS, "Лаймовый кросс и индиго", 0xFF3D5AFE),
    NORDIC_PINE("Северный Кедр", 1.06f, 0xFF388E9C, CrossChemCategory.CINE_CROSS, "Хвойный циан и охра", 0xFFD49B4B),
    THERMAL_FLAME("Медный спектр", 1.12f, 0xFF00E5FF, CrossChemCategory.IR_SPECTRUM, "Медная листва и лазурь", 0xFFE06D3B),
    CRIMSON_DUSK("Малиновый Закат", 1.18f, 0xFFD81B60, CrossChemCategory.IR_SPECTRUM, "Кармин и изумруд", 0xFF1B8A5A),
    LAVENDER_FJORD("Лавандовый Фьорд", 1.24f, 0xFF9575CD, CrossChemCategory.LAB_TONING, "Аметистовая дымка", 0xFF455A64),
    CHARTREUSE_LILAC("Шартрез-Сирень", 1.30f, 0xFFD4E157, CrossChemCategory.IR_SPECTRUM, "Шартрез и фиалка", 0xFF8E24AA),
    CYAN_VERANDA("Циан-Кармин", 1.36f, 0xFF00BCD4, CrossChemCategory.CINE_CROSS, "Бирюзовое небо и рубин", 0xFFD81B60),
    ACID_CROSS("Циан-кросс", 1.42f, 0xFFD4E157, CrossChemCategory.CINE_CROSS, "Жёлто-зелёный сдвиг", 0xFF00798C),
    NIGHT_NEON("Вечерний 800Т", 1.48f, 0xFF00B0FF, CrossChemCategory.CINE_CROSS, "Вольфрам и неон", 0xFFFF2E63),
    MAGENTA_AURA("Маджента ИК", 1.54f, 0xFFFF1770, CrossChemCategory.IR_SPECTRUM, "ИК-аура и ореол", 0xFF512DA8),
    SOLAR_BLOOM("Тёплая диффузия", 1.60f, 0xFFFF9100, CrossChemCategory.LAB_TONING, "Янтарная соляризация", 0xFFFFD180),
    TECHNICOLOR_2STRIP("Двухцветное кино", 1.66f, 0xFFFF5252, CrossChemCategory.CINE_CROSS, "Двухцветный кинопроцесс", 0xFF26A69A),
    METROPOLIS_CHROME("Метрополис", 1.72f, 0xFF78909C, CrossChemCategory.CINE_CROSS, "Холодный стальной хром", 0xFFC5A367),
    CYANOTYPE_GOLD("Цианотипия + Золото", 1.78f, 0xFF1E88E5, CrossChemCategory.LAB_TONING, "Берлинская лазурь и золото", 0xFFFFCA28),
    SELENIUM_URANIUM("Селен и Уран", 1.84f, 0xFFAB47BC, CrossChemCategory.LAB_TONING, "Баклажанно-медный вираж", 0xFFD87A4A),
    DAY_FOR_NIGHT("Американская ночь", 1.90f, 0xFF3949AB, CrossChemCategory.CINE_CROSS, "Ночная съёмка днём", 0xFF0F1B3D),
    MARQUEE_CYAN("Аквамарин", 1.96f, 0xFF00E5FF, CrossChemCategory.CINE_CROSS, "Циан теней и терракота", 0xFFE07A5F),
    ORTHOCHROME_1920("Ортохром 1920", 2.02f, 0xFF4FC3F7, CrossChemCategory.LAB_TONING, "Сине-зелёная эмульсия", 0xFF263238),
    NIGHT_PUSH_3200("Ночной пуш 3200", 2.08f, 0xFF00E676, CrossChemCategory.CINE_CROSS, "Малахит и натриевый свет", 0xFFFFB74D),
    CHROME_VELVET_50("Слайд Вельвет", 2.14f, 0xFFFF6E40, CrossChemCategory.LAB_TONING, "Плотный обращаемый слайд", 0xFF5E35B1);

    companion object {
        // Keep STAGE_AURA in the decoder for existing recipes, outside both pickers.
        private val choices = CrossChemCategory.entries.associateWith { category ->
            entries.filter { it != OFF && it != STAGE_AURA &&
                (category == CrossChemCategory.ALL || it.category == category) }
        }

        fun selectable(category: CrossChemCategory) = choices.getValue(category)

        fun fromChemistry(code: Float, intensity: Float): ChannelShiftMode {
            if (code < 0.05f || intensity < 0.02f) return OFF
            return entries.drop(1).minByOrNull { abs(it.chemistryCode - code) } ?: OFF
        }
    }
}

enum class OrtonSpillTone(val label: String, val toneValue: Float, val swatchHex: Long) {
    GOLD("Золото", 0.0f, 0xFFFFB74D),
    ACID_LIME("Лайм", 0.5f, 0xFFC6FF00),
    NEON_ROSE("Неон", 1.0f, 0xFFFF4081);

    companion object {
        fun fromTone(value: Float): OrtonSpillTone = when {
            value < 0.25f -> GOLD
            value < 0.75f -> ACID_LIME
            else -> NEON_ROSE
        }
    }
}

enum class StarDiffShape(val label: String, val shaderShape: Int, val badge: String, val tagSuffix: String) {
    TWO_RAYS("2 луча", 1, "2X", "2"),
    FOUR_RAYS("4 луча", 0, "4X", "4"),
    SIX_RAYS("6 лучей", 0, "6X", "6"),
    EIGHT_RAYS("8 лучей", 2, "8X", "8"),
    AIRY_RING("Кольцо Эйри", 3, "Эйри", "airy");

    companion object {
        fun fromParams(shapeCode: Int, legacyRays: Float): StarDiffShape = when (shapeCode) {
            1 -> TWO_RAYS
            2 -> EIGHT_RAYS
            3 -> AIRY_RING
            else -> if (legacyRays >= 0.5f) SIX_RAYS else FOUR_RAYS
        }
    }
}

enum class StarDiffTone(val label: String, val shaderCode: Int, val swatchHexA: Long, val swatchHexB: Long, val tagSuffix: String) {
    SPECTRUM("Спектр", 0, 0xFFFF4D8D, 0xFF4DD0E1, "spectrum"),
    SILVER("Серебро", 1, 0xFFF2F5FA, 0xFFB8C4D4, "silver"),
    BLUE_STREAK("Синий стрик", 2, 0xFF56CCF2, 0xFF2F80ED, "blue_streak"),
    AMBER_SILK("Янтарь", 3, 0xFFFFD54F, 0xFFFF9800, "amber_silk");

    companion object {
        fun fromShaderCode(code: Int): StarDiffTone =
            entries.firstOrNull { it.shaderCode == code } ?: SPECTRUM
    }
}

enum class FrostedGlassPattern(val label: String, val shaderCode: Int, val tagSuffix: String) {
    SANDBLAST("Пескоструй", 0, "sandblast"),
    FLUTED("Рифлёное", 1, "fluted"),
    GLASS_BLOCK("Стеклоблок", 2, "glass_block"),
    FROST_CRYSTAL("Иней", 3, "frost_crystal");

    companion object {
        fun fromShaderCode(code: Int): FrostedGlassPattern =
            entries.firstOrNull { it.shaderCode == code } ?: SANDBLAST
    }
}

enum class RetroPixelPalette(
    val label: String,
    val shaderCode: Int,
    val swatchHexA: Long,
    val swatchHexB: Long,
    val tagSuffix: String
) {
    ORIGINAL("Оригинал", 0, 0xFFFF9F0A, 0xFF64D2FF, "original"),
    GAME_BOY("Консоль 89", 1, 0xFF9BBC0F, 0xFF306230, "game_boy"),
    ONE_BIT_BW("1-бит Ч/Б", 2, 0xFFF2F2F7, 0xFF2C2C2E, "one_bit"),
    CYBER_Y2K("Кибер 2000", 3, 0xFFFF2D78, 0xFF00E5FF, "cyber_y2k"),
    TERMINAL("Терминал", 4, 0xFFFFB300, 0xFF3E2200, "terminal");

    val swatchHex: Long
        get() = swatchHexA

    companion object {
        fun fromShaderCode(code: Int): RetroPixelPalette =
            entries.firstOrNull { it.shaderCode == code } ?: ORIGINAL

        fun fromCode(code: Int): RetroPixelPalette = fromShaderCode(code)
    }
}

enum class CrtMonitorStyle(
    val label: String,
    val shaderCode: Int,
    val swatchHexA: Long,
    val swatchHexB: Long,
    val tagSuffix: String
) {
    TRINITRON("Тринитрон", 0, 0xFFFF375F, 0xFF00E5FF, "trinitron"),
    SHADOW_MASK("Теневая маска", 1, 0xFF32D74B, 0xFF5E5CE6, "shadow_mask"),
    TV_90S("ТВ 90-х", 2, 0xFFFF9F0A, 0xFF64D2FF, "tv_90s");

    val swatchHex: Long
        get() = swatchHexA

    companion object {
        fun fromShaderCode(code: Int): CrtMonitorStyle =
            entries.firstOrNull { it.shaderCode == code } ?: TRINITRON

        fun fromCode(code: Int): CrtMonitorStyle = fromShaderCode(code)
    }
}

enum class Y2kLcdStyle(
    val label: String,
    val shaderCode: Int,
    val swatchHexA: Long,
    val swatchHexB: Long,
    val tagSuffix: String
) {
    DIGICAM_2003("Цифровик 2003", 0, 0xFF70D7FF, 0xFFB8E2F8, "digicam_2003"),
    PDA_TFT("Экран КПК", 1, 0xFF8CE0B8, 0xFF2E5C4A, "pda_tft"),
    INDIGO_LCD("Индиго ЖК", 2, 0xFF8A9EFF, 0xFF1F2A60, "indigo_lcd");

    val swatchHex: Long
        get() = swatchHexA

    companion object {
        fun fromShaderCode(code: Int): Y2kLcdStyle =
            entries.firstOrNull { it.shaderCode == code } ?: DIGICAM_2003

        fun fromCode(code: Int): Y2kLcdStyle = fromShaderCode(code)
    }
}

/**
 * Grouped editorial avant-garde effect parameters (Gel 2.0, Aura Halo, Spectral Fringe, Vaseline Veil,
 * High-ISO Chroma Grain, Chromatic Orton Spill, Riso Misregistration, Macro Flash Falloff,
 * Diffraction 2.0, Architectural Textured Glass 2.0, Retro-Pixel 1-Bit, CRT Monitor & Y2K LCD Matrix).
 * Nested inside [FortnoxParams] to keep the primary constructor well under the JVM 255-argument limit.
 */
@Immutable
data class EditorialEffectsParams(
    val gelFloodSoftness: Float = 0.50f,       // [0.00 .. 1.00] Gel edge feathering / watercolor blend softness (0.50 = classic)
    val gelFloodBalance: Float = 0.0f,         // [-1.00 .. +1.00] Shadow-to-highlight gel wrap balance (0.0 = balanced)
    val mistScatter: Float = 0.0f,
    val gelOffset: Float = 0.0f,
    val auraHaloIntensity: Float = 0.0f,       // [0.00 .. 1.00] Bi-color ethereal silhouette Aura Halo intensity (0.0 = Off)
    val auraHaloRadius: Float = 0.50f,         // [0.00 .. 1.00] Aura halo outward bloom radius
    val auraHaloSoftness: Float = 0.55f,       // [0.00 .. 1.00] Aura halo edge diffusion softness
    val auraHaloPalette: Int = 0,              // 0..5 AuraHaloPalette shaderCode
    val spectralFringeIntensity: Float = 0.0f, // [0.00 .. 1.00] 5-band painterly rainbow edge dispersion (0.0 = Off)
    val spectralFringeAngle: Float = 35.0f,    // [0.00 .. 360.0] Spectral fringe dispersion axis angle
    val spectralFringeSpread: Float = 0.45f,   // [0.00 .. 1.00] Spectral fringe band width & softness
    val vaselineVeil: Float = 0.0f,            // [0.00 .. 1.00] Editorial Vaseline highlight glow wrap veil (0.0 = Off)
    val grainChroma: Float = 0.0f,             // [0.00 .. 1.00] High-ISO 3200/6400 independent RGB film chroma grain (0.0 = Off)
    val bandA: SpectralBand = SpectralBand.Sky,
    val bandB: SpectralBand = SpectralBand.Leaves,
    val fluorescence: SpectralBand = SpectralBand.UV,
    val lab: LabSettings = LabSettings(),
    val portraitRegions: List<Float> = emptyList(),
    val chemicalBath: ChemicalBath = ChemicalBath(),
    val emulsionTraces: Float = 0.0f,
    val ortonSpillIntensity: Float = 0.0f,     // [0.00 .. 1.00] Silhouette-preserving Chromatic Orton Spill bloom (0.0 = Off)
    val ortonSpillTone: Float = 0.0f,          // [0.00 .. 1.00] 0.0 = Gold Orton, 0.5 = Acid Lime, 1.0 = Neon Rose
    val risoMisregistration: Float = 0.0f,     // [0.00 .. 1.00] Risograph ink-plate offset & fibrous paper tooth (0.0 = Off)
    val flashFalloff: Float = 0.0f,            // [0.00 .. 1.00] Direct macro strobe falloff & violet edge fringe (0.0 = Off)
    val starDiffShape: Int = 0,                // 0 = legacy 4/6 via starDiffRays, 1 = 2-ray streak, 2 = 8-ray f/16, 3 = Airy Ring
    val starDiffDispersion: Float = 0.0f,      // [-0.72 .. +0.28] Offset around 0.72 default chromatic dispersion
    val starDiffSoftness: Float = 0.0f,        // [0.00 .. 1.00] Ray width / silky beam softness (0.0 = crisp legacy needle)
    val pointIsolation: Float = 0.0f,
    val starDiffTone: Int = 0,                 // 0 = Spectrum, 1 = Silver, 2 = Blue Streak, 3 = Amber Silk
    val frostedGlassPattern: Int = 0,          // 0 = Sandblast (legacy), 1 = Fluted, 2 = Glass Block, 3 = Frost Crystal
    val frostedGlassScale: Float = 0.0f,       // [-0.45 .. +0.55] Scale offset around 0.50 default for textured glass
    val frostedGlassAngle: Float = 0.0f,       // [0.00 .. 180.0] Orientation angle in degrees for textured glass
    val retroPixelIntensity: Float = 0.0f,     // [0.00 .. 1.00] Retro-pixel & 1-bit Bayer dithering intensity (0.0 = Off)
    val retroPixelScale: Float = 0.45f,        // [0.00 .. 1.00] Pixel block size (0.0 = fine 2px, 1.0 = chunky 14px)
    val retroPixelDither: Float = 0.55f,       // [0.00 .. 1.00] Ordered 4x4 Bayer dithering & quantization depth
    val retroPixelPalette: Int = 0,            // 0 = Original, 1 = Game Boy, 2 = 1-Bit B&W, 3 = Cyber Y2K, 4 = Terminal
    val crtIntensity: Float = 0.0f,            // [0.00 .. 1.00] CRT RGB phosphor aperture grille & scanlines (0.0 = Off)
    val crtPitch: Float = 0.50f,               // [0.00 .. 1.00] Grille / scanline pitch density
    val crtGlow: Float = 0.50f,                // [0.00 .. 1.00] Phosphor halation bloom & glass contrast
    val crtStyle: Int = 0,                     // 0 = Trinitron, 1 = Shadow Mask, 2 = 90s TV
    val y2kLcdIntensity: Float = 0.0f,         // [0.00 .. 1.00] Y2K Digicam TFT LCD subpixel matrix (0.0 = Off)
    val y2kLcdScale: Float = 0.48f,            // [0.00 .. 1.00] Subpixel matrix cell pitch
    val y2kLcdGlare: Float = 0.45f,            // [0.00 .. 1.00] Cold CCFL backlight lift & 6-bit LCD step
    val y2kLcdStyle: Int = 0,                  // 0 = Digicam 2003, 1 = PDA TFT, 2 = Indigo LCD
    val customLutIntensity: Float = 0.0f       // [0.00 .. 1.00] External 3D .cube LUT blend intensity (0.0 = Off)
)

/**
 * Immutable shader uniform & optical geometry state for the rendering pipeline.
 *
 * Defaults represent a 100% clean, unedited original photograph (zero automatic effects).
 */
private fun FortnoxParams.withoutOptic(mode: VintageOpticMode): FortnoxParams =
    when (mode) {
        VintageOpticMode.FISHEYE -> copy(fisheyeOptics = FisheyeOpticsParams())
        VintageOpticMode.ANAMORPHIC -> copy(anamorphicStreak = 0.0f)
        VintageOpticMode.CHROMATIC -> copy(chromaticAberration = 0.0f)
        VintageOpticMode.SHUTTER_TRAIL -> copy(shutterTrail = 0.0f)
        VintageOpticMode.FROSTED_GLASS -> copy(
            frostedGlass = 0.0f,
            editorial = editorial.copy(
                frostedGlassPattern = 0,
                frostedGlassScale = 0.0f,
                frostedGlassAngle = 0.0f
            )
        )
        VintageOpticMode.SILK_NET -> copy(silkNetIntensity = 0.0f, silkNetGrid = 0.0f, silkNetWarmth = 0.0f)
        VintageOpticMode.CCD_FLASH -> copy(
            ccdFlashIntensity = 0.0f,
            ccdVerticalSmear = 0.0f,
            ccdFlashTone = 0.0f,
            editorial = editorial.copy(flashFalloff = 0.0f)
        )
        VintageOpticMode.SPECTRAL_FRINGE -> copy(
            editorial = editorial.copy(
                spectralFringeIntensity = 0.0f,
                spectralFringeAngle = 35.0f,
                spectralFringeSpread = 0.45f
            )
        )
        VintageOpticMode.VASELINE_GLOW -> copy(
            softFocusDiffusion = 0.0f,
            editorial = editorial.copy(vaselineVeil = 0.0f)
        )
        VintageOpticMode.PRISM_EDGE -> copy(prismEdgeSmear = 0.0f, prismEdgeAngle = 0.0f, prismEdgeWidth = 0.42f)
        VintageOpticMode.FRACTAL_ECHO -> copy(fractalEcho = 0.0f, fractalEchoSpread = 0.50f)
        VintageOpticMode.SPLIT_PRISM -> copy(splitPrism = 0.0f, splitPrismAngle = 22.0f)
        VintageOpticMode.HALO_PRISM -> copy(haloPrism = 0.0f, haloPrismCenter = 0.46f)
        VintageOpticMode.SPECTRAL_PRISM -> copy(spectralPrism = 0.0f, spectralPrismAngle = 35.0f)
        VintageOpticMode.DREAMCORE_PRISM -> copy(
            dreamcorePrismIntensity = 0.0f,
            dreamcorePrismAngle = 0.0f,
            dreamcoreAuraIntensity = 0.0f,
            dreamcoreAuraStyle = 0
        )
        VintageOpticMode.ICM_SHUTTER -> copy(icmShutterBlur = 0.0f, icmShutterAngle = 22.0f)
        VintageOpticMode.RADIAL_ZOOM -> copy(lomoAstigmatism = 0.0f)
        VintageOpticMode.HELIOS_SWIRL -> copy(heliosSwirl = 0.0f)
        VintageOpticMode.TELECINE_PRINT -> copy(telecineTexture = 0.0f)
        VintageOpticMode.OFFSET_SCREEN -> copy(
            offsetPrintScreen = 0.0f,
            editorial = editorial.copy(risoMisregistration = 0.0f)
        )
        VintageOpticMode.ZINE_COPY -> copy(
            zineCopyPrint = 0.0f,
            zineColorMode = ZineColorMode.CLASSIC_BLACK
        )
        VintageOpticMode.EDGE_CORONA -> copy(edgeGlowIntensity = 0.0f, edgeGlowStyle = 0)
        VintageOpticMode.RETRO_PIXEL -> copy(
            editorial = editorial.copy(
                retroPixelIntensity = 0.0f,
                retroPixelScale = 0.45f,
                retroPixelDither = 0.55f,
                retroPixelPalette = 0
            )
        )
        VintageOpticMode.CRT_MONITOR -> copy(
            editorial = editorial.copy(
                crtIntensity = 0.0f,
                crtPitch = 0.50f,
                crtGlow = 0.50f,
                crtStyle = 0
            )
        )
        VintageOpticMode.Y2K_LCD -> copy(
            editorial = editorial.copy(
                y2kLcdIntensity = 0.0f,
                y2kLcdScale = 0.48f,
                y2kLcdGlare = 0.45f,
                y2kLcdStyle = 0
            )
        )
        VintageOpticMode.RISOGRAPH -> copy(
            risographPrint = 0.0f,
            risographPalette = RisographPalette.PINK_TEAL
        )
        VintageOpticMode.BLEACH_BYPASS -> copy(bleachBypass = 0.0f)
        VintageOpticMode.SABATTIER -> copy(sabattierSolarize = 0.0f)
        VintageOpticMode.PLATINUM -> copy(platinumPrint = 0.0f)
        VintageOpticMode.AUTOCHROME -> copy(autochromeStarch = 0.0f)
        VintageOpticMode.COLLODION -> copy(collodionPlate = 0.0f)
        VintageOpticMode.DYE_TRANSFER -> copy(dyeTransfer = 0.0f)
        VintageOpticMode.STEP_GHOST -> copy(stepPrintGhost = 0f)
        VintageOpticMode.GLASS_STREAK -> copy(verticalGlassStreak = 0f)
        VintageOpticMode.CAUSTIC -> copy(causticGlint = 0f)
        VintageOpticMode.PLUME -> copy(verticalPrismFlare = 0f)
        VintageOpticMode.CONTACT_PRINT -> copy(lithoPrint = 0f, lithoToneMode = LithoToneMode.CYANOTYPE)
    }

private fun FortnoxParams.withoutEffect(tool: EffectToolItem): FortnoxParams =
    when (tool) {
        EffectToolItem.GLASS -> copy(
            frostedGlass = 0.0f,
            editorial = editorial.copy(
                frostedGlassPattern = 0,
                frostedGlassScale = 0.0f,
                frostedGlassAngle = 0.0f
            ),
            rainyGlassIntensity = 0.0f,
            rainyGlassCenter = 0.48f,
            rainyGlassGlow = 0.55f,
            rainyGlassTone = 0,
            liquidChromeIntensity = 0.0f,
            liquidChromeScale = 0.50f,
            liquidChromeMetal = 0.45f,
            liquidChromeStyle = 0
        )
        EffectToolItem.HALATION -> copy(
            halationThreshold = 0.56f,
            halationRadius = 5.0f,
            halationIntensity = 0.0f,
            halationWarmth = 0.35f,
            halationBackgroundGain = 0.50f,
            halationSmoothness = 0.50f,
            halationBlueCompensation = 0.35f,
            halationColorMode = HalationColorMode.CLASSIC_RUBY,
            editorial = editorial.copy(
                auraHaloIntensity = 0.0f,
                auraHaloRadius = 0.50f,
                auraHaloSoftness = 0.55f,
                auraHaloPalette = 0
            ),
            diagnosticMode = if (diagnosticMode == 1) 0 else diagnosticMode
        )
        EffectToolItem.BLOOM -> copy(
            bloomThreshold = 0.54f,
            bloomRadius = 5.6f,
            bloomIntensity = 0.0f,
            bloomDetails = 0.60f,
            bloomSaveLights = 0.70f,
            dreamMist = 0.0f,
            bloomGlowMode = BloomGlowMode.PRO_MIST,
            gelFloodIntensity = 0.0f,
            gelFloodAngle = 0.0f,
            gelFloodPalette = DualGelPalette.COBALT_RUBY,
            editorial = editorial.copy(
                gelFloodSoftness = 0.50f,
                gelFloodBalance = 0.0f,
                mistScatter = 0.0f,
                gelOffset = 0.0f,
                ortonSpillIntensity = 0.0f,
                ortonSpillTone = 0.0f
            ),
            diagnosticMode = if (diagnosticMode == 2) 0 else diagnosticMode
        )
        EffectToolItem.PORCELAIN_GLOSS -> copy(
            porcelainGloss = 0.0f,
            porcelainTint = 0.0f,
            hologramIntensity = 0.0f,
            hologramSpectrum = 0.0f,
            hologramReach = 0.0f,
            hologramPalette = 0
        )
        EffectToolItem.STARBURST -> copy(
            starburst = 0.0f,
            starburstRays = 6,
            starburstLength = 0.55f,
            starburstAngle = 0.0f,
            starburstThreshold = 0.74f,
            starburstColorMode = StarburstColorMode.AUTO,
            starDiffIntensity = 0.0f,
            starDiffRays = 0.0f,
            starDiffLength = 0.0f,
            starDiffAngle = 0.0f,
            starDiffThreshold = 0.0f,
            editorial = editorial.copy(
                starDiffShape = 0,
                starDiffDispersion = 0.0f,
                starDiffSoftness = 0.0f,
                pointIsolation = 0.0f,
                starDiffTone = 0
            )
        )
        EffectToolItem.SPECTRAL_MASKS -> copy(editorial = editorial.copy(bandA = SpectralBand.Sky, bandB = SpectralBand.Leaves))
        EffectToolItem.FLUORESCENCE -> copy(editorial = editorial.copy(fluorescence = SpectralBand.UV))
        EffectToolItem.CURVE,
        EffectToolItem.INFRARED,
        EffectToolItem.PALETTE,
        EffectToolItem.INTERFERENCE,
        EffectToolItem.TRAIL,
        EffectToolItem.ASTIGMATISM,
        EffectToolItem.GRADIENT, EffectToolItem.GLOW -> copy(editorial = editorial.copy(lab = editorial.lab.set(tool.lab!!, tool.lab.defaults)))
        EffectToolItem.CHEMICAL_BATH -> copy(editorial = editorial.copy(chemicalBath = ChemicalBath()))
        EffectToolItem.LIGHT_LEAK -> copy(
            filmLeakIntensity = 0.0f,
            filmLeakPalette = FilmLeakPalette.AMBER,
            filmLeakAngle = 0.0f,
            filmLeakSoftness = 0.0f
        )
        EffectToolItem.GRAIN -> copy(
            grainAmount = 0.0f,
            grainSize = 0.32f,
            grainResolution = 0.65f,
            grainShadows = 0.70f,
            grainMidtones = 0.65f,
            grainHighlights = 0.25f,
            grainRoughness = 0.35f,
            editorial = editorial.copy(grainChroma = 0.0f, emulsionTraces = 0.0f)
        )
        EffectToolItem.VINTAGE_OPTICS -> copy(
            anamorphicStreak = 0.0f,
            chromaticAberration = 0.0f,
            shutterTrail = 0.0f,
            lomoAstigmatism = 0.0f,
            heliosSwirl = 0.0f,
            stepPrintGhost = 0.0f,
            verticalGlassStreak = 0.0f,
            causticGlint = 0.0f,
            silkNetIntensity = 0.0f,
            silkNetGrid = 0.0f,
            silkNetWarmth = 0.0f,
            ccdFlashIntensity = 0.0f,
            ccdVerticalSmear = 0.0f,
            ccdFlashTone = 0.0f,
            softFocusDiffusion = 0.0f,
            editorial = editorial.copy(
                spectralFringeIntensity = 0.0f,
                spectralFringeAngle = 35.0f,
                spectralFringeSpread = 0.45f,
                vaselineVeil = 0.0f,
                flashFalloff = 0.0f
            ),
            prismEdgeSmear = 0.0f,
            prismEdgeAngle = 0.0f,
            prismEdgeWidth = 0.42f,
            fractalEcho = 0.0f,
            fractalEchoSpread = 0.50f,
            icmShutterBlur = 0.0f,
            icmShutterAngle = 22.0f,
            splitPrism = 0.0f,
            splitPrismAngle = 22.0f,
            haloPrism = 0.0f,
            haloPrismCenter = 0.46f,
            spectralPrism = 0.0f,
            spectralPrismAngle = 35.0f,
            dreamcorePrismIntensity = 0.0f,
            dreamcorePrismAngle = 0.0f,
            dreamcoreAuraIntensity = 0.0f,
            dreamcoreAuraStyle = 0,
            fisheyeOptics = FisheyeOpticsParams()
        )
        EffectToolItem.VHS_TAPE -> copy(
            vhsChromaSmear = 0.0f,
            vhsLumaSharpen = 0.0f,
            vhsChromaNoise = 0.0f,
            vhsLineJitter = 0.0f,
            vhsTapeFloor = 0.0f,
            vhsFloorTint = 0.0f
        )
        EffectToolItem.LAB_PRINT -> copy(
            telecineTexture = 0.0f,
            offsetPrintScreen = 0.0f,
            edgeGlowIntensity = 0.0f,
            edgeGlowStyle = 0,
            verticalPrismFlare = 0.0f,
            risographPrint = 0.0f,
            risographPalette = RisographPalette.PINK_TEAL,
            editorial = editorial.copy(
                risoMisregistration = 0.0f,
                retroPixelIntensity = 0.0f,
                retroPixelScale = 0.45f,
                retroPixelDither = 0.55f,
                retroPixelPalette = 0,
                crtIntensity = 0.0f,
                crtPitch = 0.50f,
                crtGlow = 0.50f,
                crtStyle = 0,
                y2kLcdIntensity = 0.0f,
                y2kLcdScale = 0.48f,
                y2kLcdGlare = 0.45f,
                y2kLcdStyle = 0
            ),
            zineCopyPrint = 0.0f,
            zineColorMode = ZineColorMode.CLASSIC_BLACK,
            lithoPrint = 0.0f,
            lithoToneMode = LithoToneMode.CYANOTYPE,
            printScale = 0.50f,
            printShiftContrast = 0.50f,
            bleachBypass = 0.0f,
            sabattierSolarize = 0.0f,
            platinumPrint = 0.0f,
            autochromeStarch = 0.0f,
            collodionPlate = 0.0f,
            dyeTransfer = 0.0f
        )
        EffectToolItem.VIGNETTE -> copy(
            vignette = 0.0f,
            vignetteSize = 0.55f,
            vignetteAspectRatio = 0.0f,
            vignetteFeather = 0.60f
        )
    }

@Immutable
data class FortnoxParams(
    // Primary Effect 1: Multi-Color Cinematic Halation (Film backing-plate scatter)
    val halationThreshold: Float = 0.56f,   // [0.20 .. 0.95]
    val halationRadius: Float = 5.0f,       // [0.50 .. 10.0]
    val halationIntensity: Float = 0.0f,    // [0.00 .. 1.50] 0.0 = Off by default
    val halationWarmth: Float = 0.35f,      // [0.00 .. 1.00]
    val halationBackgroundGain: Float = 0.50f, // [0.00 .. 1.00] Dehancer Background Gain
    val halationSmoothness: Float = 0.50f,  // [0.00 .. 1.00] Dehancer Smoothness (halo softness)
    val halationBlueCompensation: Float = 0.35f, // [0.00 .. 1.00] Dehancer Blue Compensation
    val halationColorMode: HalationColorMode = HalationColorMode.CLASSIC_RUBY,

    // Primary Effect 2: 8-Mode Radially Isotropic Optical Bloom & Atmospheric Mist
    val bloomThreshold: Float = 0.54f,      // [0.20 .. 0.95] Dehancer Limiter
    val bloomRadius: Float = 5.6f,          // [0.50 .. 10.0] Dehancer Diffusion
    val bloomIntensity: Float = 0.0f,       // [0.00 .. 1.50] 0.0 = Off by default (Dehancer Amplify)
    val bloomDetails: Float = 0.60f,        // [0.00 .. 1.00] Dehancer Details (high-frequency structure retention)
    val bloomSaveLights: Float = 0.70f,     // [0.00 .. 1.00] Dehancer Save Lights (highlight overexposure protection)
    val dreamMist: Float = 0.0f,            // [0.00 .. 1.00] Atmospheric haze
    val bloomGlowMode: BloomGlowMode = BloomGlowMode.PRO_MIST,
    val gelFloodIntensity: Float = 0.0f,    // [0.00 .. 1.00] Dual/editorial studio gel flood intensity (0.0 = Off)
    val gelFloodAngle: Float = 0.0f,        // [0.00 .. 360.0] Directional gel axis angle
    val gelFloodPalette: DualGelPalette = DualGelPalette.COBALT_RUBY,
    val editorial: EditorialEffectsParams = EditorialEffectsParams(),

    // Creative Photographer, 3-Zone Silver Grain & Unique Optical Lens Tools
    val grainAmount: Float = 0.0f,          // [0.00 .. 1.00] 0.0 = Off by default
    val grainSize: Float = 0.32f,           // [0.00 .. 1.00]
    val grainResolution: Float = 0.65f,     // [0.00 .. 1.00] Dehancer Resolution (silver halide micro-contrast)
    val grainShadows: Float = 0.70f,        // [0.00 .. 1.00] Zone I-III emulsion grain weight
    val grainMidtones: Float = 0.65f,       // [0.00 .. 1.00] Zone IV-VI midtone silver density weight
    val grainHighlights: Float = 0.25f,     // [0.00 .. 1.00] Zone VII-IX paper/slide grain weight
    val grainRoughness: Float = 0.35f,      // [0.00 .. 1.00] T-Grain (0) vs Cubic Tri-X/HP5 crystal clumping (1)
    val grainSeed: Float = 19.73f,
    val sharpness: Float = 0.0f,            // [0.00 .. 1.00] Halo-free optical lens acutance / micro-contrast
    val chromaticAberration: Float = 0.0f,  // [0.00 .. 1.00] Contrast-edge lateral R/C & B/Y dispersion
    val anamorphicStreak: Float = 0.0f,     // [0.00 .. 1.00] 2.39:1 horizontal cinema flare streak
    val telecineTexture: Float = 0.0f,      // [0.00 .. 1.00] Telecine print scan screen & phosphor micro-etch
    val bleachBypass: Float = 0.0f,         // [0.00 .. 1.00] Silver retention (Bleach Bypass) shadow density
    val autochromeStarch: Float = 0.0f,     // [0.00 .. 1.00] Autochrome Lumiere 1907 dyed potato-starch mosaic
    val collodionPlate: Float = 0.0f,       // [0.00 .. 1.00] Wet-plate collodion orthochromatic silver & pour rim
    val dyeTransfer: Float = 0.0f,          // [0.00 .. 1.00] Technicolor IB dye-transfer matrix separation
    val vhsChromaSmear: Float = 0.0f,       // [0.00 .. 1.00] YUV/YIQ luma-chroma split + 2–6px right chroma smear
    val vhsLumaSharpen: Float = 0.0f,       // [0.00 .. 1.00] Analog VCR/Betacam horizontal luminance sharpening
    val vhsChromaNoise: Float = 0.0f,       // [0.00 .. 1.00] Horizontal purple-green magnetic chroma phase noise
    val vhsLineJitter: Float = 0.0f,        // [0.00 .. 1.00] 0.5–2px scanline sync wobble + interlaced softness
    val vhsTapeFloor: Float = 0.0f,         // [0.00 .. 1.00] Tape black floor pedestal lift + CCD highlight knee
    val vhsFloorTint: Float = 0.0f,         // [-1.00 .. +1.00] Tape floor tint (-1 cool blue-green, 0 grey, +1 warm)
    val spectralProfile: Int = 0,           // 0 = Off; positive values select a calibrated spectral profile
    val offsetPrintScreen: Float = 0.0f,    // [0.00 .. 1.00] Editorial diagonal CMYK offset halftone print screen
    val edgeGlowIntensity: Float = 0.0f,    // [0.00 .. 1.00] Spectral contour edge corona / dual-neon rim glow
    val edgeGlowStyle: Int = 0,             // 0 = Off; 1 = Phosphor; 2 = Harbor; 3 = Ruby Rim; 4 = Prism Opal
    val verticalPrismFlare: Float = 0.0f,   // [0.00 .. 1.00] Vertical spectral diffraction grating plume on specular peaks
    val softFocusDiffusion: Float = 0.0f,   // [0.00 .. 1.00] Heavy Soft-Focus / Vaseline Lens optical diffusion
    val stepPrintGhost: Float = 0.0f,       // [0.00 .. 1.00] Step-printing contour ghosting / subtle motion smear
    val verticalGlassStreak: Float = 0.0f,  // [0.00 .. 1.00] Crisp vertical micro-streak on pinpoint glass reflections
    val causticGlint: Float = 0.0f,         // [0.00 .. 1.00] Sunlight water-glass caustics & 4-point crystal specular glint
    val frostedGlass: Float = 0.0f,         // [0.00 .. 1.00] Frosted / fluted glass UV refraction & optical haze
    val rainyGlassIntensity: Float = 0.0f,  // [0.00 .. 1.00] Rainy Mist Glass condensation haze & warm light scatter (no drops)
    val rainyGlassCenter: Float = 0.48f,    // [0.00 .. 1.00] Clear center wipe radius (0 = full-frame fog, 1 = wide clear window)
    val rainyGlassGlow: Float = 0.55f,      // [0.00 .. 1.00] Atmospheric night/window light bloom through condensation
    val rainyGlassTone: Int = 0,            // 0 = Clean Steam; 1 = Night Rain; 2 = Warm Window
    val liquidChromeIntensity: Float = 0.0f,// [0.00 .. 1.00] Liquid Glass / Chrome Lens smooth C∞ refraction & specular reflection
    val liquidChromeScale: Float = 0.50f,   // [0.00 .. 1.00] Optical relief / metaball droplet scale
    val liquidChromeMetal: Float = 0.45f,   // [0.00 .. 1.00] Balance from clear crystal glass (0) to mirror liquid mercury (1)
    val liquidChromeStyle: Int = 0,         // 0 = Liquid Glass; 1 = Mercury; 2 = Droplets; 3 = Wave
    val prismEdgeSmear: Float = 0.0f,       // [0.00 .. 1.00] Single-edge directional luminous prism smear
    val prismEdgeAngle: Float = 0.0f,       // [0.00 .. 360.0] Prism smear side angle in degrees (0 = right edge)
    val prismEdgeWidth: Float = 0.42f,      // [0.15 .. 0.75] Prism smear edge zone width
    val fractalEcho: Float = 0.0f,          // [0.00 .. 1.00] Multi-facet translucent Screen fractal prism echoes
    val fractalEchoSpread: Float = 0.50f,   // [0.15 .. 1.00] Fractal echo spatial offset & angular spread
    val icmShutterBlur: Float = 0.0f,       // [0.00 .. 1.00] Painterly slow-shutter ICM curved motion blur
    val icmShutterAngle: Float = 22.0f,     // [0.00 .. 180.0] ICM brushstroke motion axis in degrees
    val splitPrism: Float = 0.0f,           // [0.00 .. 1.00] Cinema split-diopter glass prism facet & bevel refraction
    val splitPrismAngle: Float = 22.0f,     // [0.00 .. 360.0] Split prism glass facet angle in degrees
    val haloPrism: Float = 0.0f,            // [0.00 .. 1.00] Circular Halo FX peripheral prism ring around crisp center
    val haloPrismCenter: Float = 0.46f,     // [0.20 .. 0.85] Clear portrait window diameter for Halo Prism
    val spectralPrism: Float = 0.0f,        // [0.00 .. 1.00] Triangular glass wedge 6-band optical spectral dispersion
    val spectralPrismAngle: Float = 35.0f,  // [0.00 .. 360.0] Spectral prism corner/edge angle in degrees
    val porcelainGloss: Float = 0.0f,       // [0.00 .. 1.00] Y2K Porcelain / Glossy Specular pearl highlight polish
    val porcelainTint: Float = 0.0f,        // [0.00 .. 1.00] Pearl highlight tint (0 = Neutral Silver, 0.5 = Rose Pink, 1.0 = Ice Blue)
    val starDiffIntensity: Float = 0.0f,    // [0.00 .. 1.00] Cross-Screen Star Diffraction pinpoint needle strength
    val starDiffRays: Float = 0.0f,         // 0.0 = 4 rays, 1.0 = 6 rays
    val starDiffLength: Float = 0.0f,       // [-0.42 .. +0.50] Ray length offset (0.0 -> 50% effective length)
    val starDiffAngle: Float = 0.0f,        // [0.00 .. 180.0] Diffraction cross-screen rotation angle in degrees
    val starDiffThreshold: Float = 0.0f,    // [-0.38 .. +0.20] Pinpoint threshold offset (0.0 -> 78% effective threshold)
    val spectralCrossIntensity: Float = 0.0f, // [0.00 .. 1.00] Y2K Studio Gel Split Duotone intensity
    val spectralCrossHiHue: Float = 0.0f,   // [0.00 .. 360.0] Highlight gel hue offset (0.0 -> 336° Sakura Pink)
    val spectralCrossShHue: Float = 0.0f,   // [0.00 .. 360.0] Shadow gel hue offset (0.0 -> 208° Electric Cobalt)
    val hologramIntensity: Float = 0.0f,    // [0.00 .. 1.00] Y2K Holographic Foil / Iridescent highlight sheen
    val hologramSpectrum: Float = 0.0f,     // [0.00 .. 1.00] Spectrum / phase shift within selected holographic palette
    val hologramReach: Float = 0.0f,        // [-0.35 .. +0.45] Highlight reach offset (0.0 -> 0.50 default balanced reach)
    val hologramPalette: Int = 0,           // 0 = Classic Opal..Chrome continuous spectrum; 1..8 = 8 designer palettes
    val silkNetIntensity: Float = 0.0f,     // [0.00 .. 1.00] Classic 80s-90s Silk Net Diffusion portrait veil
    val silkNetGrid: Float = 0.0f,          // [0.00 .. 1.00] Silk stocking cross-weave diffraction halo
    val silkNetWarmth: Float = 0.0f,        // [-1.00 .. +1.00] Silk tint (-1 moonlight cool, 0 neutral, +1 warm champagne)
    val ccdFlashIntensity: Float = 0.0f,    // [0.00 .. 1.00] Digicam 2003 on-axis direct strobe falloff & micro-punch
    val ccdVerticalSmear: Float = 0.0f,     // [0.00 .. 1.00] Authentic 2003 interline-transfer CCD vertical smear streaks
    val ccdFlashTone: Float = 0.0f,         // [-1.00 .. +1.00] Flash color tone (-1 cool xenon, 0 neutral, +1 warm strobe)
    val filmLeakIntensity: Float = 0.0f,    // [0.00 .. 1.00] Organic 35mm film camera-door light leak intensity
    val filmLeakPalette: FilmLeakPalette = FilmLeakPalette.AMBER,
    val filmLeakAngle: Float = 0.0f,        // [0.0 .. 360.0] Light leak perimeter position angle in degrees
    val filmLeakSoftness: Float = 0.0f,     // [-0.45 .. +0.55] Leak softness offset (0.0 -> 0.50 balanced width)
    val dreamcorePrismIntensity: Float = 0.0f, // [0.00 .. 1.00] Dreamcore rainbow window prism caustic & edge dispersion
    val dreamcorePrismAngle: Float = 0.0f,     // [0.0 .. 360.0] Dreamcore prism dispersion sweep angle in degrees
    val dreamcoreAuraIntensity: Float = 0.0f,  // [0.00 .. 1.00] Dreamcore ethereal rim bleed / matte offset radar / chromatic aura
    val dreamcoreAuraStyle: Int = 0,           // 0 = Crimson Veil; 1 = Scarlet Radar; 2 = Ether Prism
    val risographPrint: Float = 0.0f,       // [0.00 .. 1.00] 2-ink soy Risograph stencil print with plate shift & crisp grain
    val risographPalette: RisographPalette = RisographPalette.PINK_TEAL,
    val zineCopyPrint: Float = 0.0f,        // [0.00 .. 1.00] High-contrast analog Zine / Xerox photocopy with Bayer/stipple dithering
    val zineColorMode: ZineColorMode = ZineColorMode.CLASSIC_BLACK,
    val lithoPrint: Float = 0.0f,           // [0.00 .. 1.00] Prussian-blue Cyanotype / warm olive-sepia Litho contact print
    val lithoToneMode: LithoToneMode = LithoToneMode.CYANOTYPE,
    val printScale: Float = 0.50f,          // [0.00 .. 1.00] Adaptive print scale / ink grain / paper texture (0.50 = 1.0x identity)
    val printShiftContrast: Float = 0.50f,  // [0.00 .. 1.00] Adaptive plate misregistration / contrast / shadow depth (0.50 = 1.0x identity)
    val sabattierSolarize: Float = 0.0f,    // [0.00 .. 1.00] Darkroom Sabattier partial tone reversal & silver Mackie lines
    val platinumPrint: Float = 0.0f,        // [0.00 .. 1.00] Platinum-Palladium / Baryta fine-art cotton paper print
    val shutterTrail: Float = 0.0f,         // [0.00 .. 1.00] 1/4s Wong Kar-Wai slow-shutter light trail
    val starburst: Float = 0.0f,            // [0.00 .. 1.00] Needle Starburst diffraction intensity
    val starburstRays: Int = 6,             // 2 (Anamorphic), 4, 6, or 8 diffraction blades
    val starburstLength: Float = 0.55f,     // [0.10 .. 1.00] Diffraction spike length
    val starburstAngle: Float = 0.0f,       // [0.00 .. 180.0] Diffraction spike rotation angle (deg)
    val starburstThreshold: Float = 0.74f,  // [0.30 .. 0.98] Specular point-light threshold
    val starburstColorMode: StarburstColorMode = StarburstColorMode.AUTO,
    val heliosSwirl: Float = 0.0f,          // [0.00 .. 1.00] Vintage Helios 44-2 swirl bokeh & sagittal coma
    val lomoAstigmatism: Float = 0.0f,      // [0.00 .. 1.00] Radial zoom-burst & Lomo edge smear
    val pushProcess: Float = 0.0f,          // [-1.00 .. +2.00] Chemical Push (+1/+2 EV) or Pull (-1 EV) development
    val filmRollOff: Float = 0.0f,          // [0.00 .. 1.00] Logarithmic analog highlight shoulder compression
    val filmChemistry: Float = 0.0f,        // [0.00 .. 1.00] Experimental & Cross-Processing chemistry transfer code
    val channelShiftIntensity: Float = 1.0f,// [0.00 .. 1.00] Smooth blend intensity for Cross-Process / Channel Shift
    val vignette: Float = 0.0f,             // [-1.00 .. +1.00] Dehancer Vignette Exposure: Negative = darkroom, Positive = halo
    val vignetteSize: Float = 0.55f,        // [0.10 .. 1.00] Dehancer Vignette Size
    val vignetteAspectRatio: Float = 0.0f,  // [-1.00 .. +1.00] Dehancer Vignette Aspect Ratio (Anamorphic oval <-> Wide)
    val vignetteFeather: Float = 0.60f,     // [0.05 .. 1.00] Dehancer Vignette Feather (edge softness)

    // Dehancer Modular Analog Pipeline Stages
    // 1. Film Developer (Проявитель)
    val devContrastBoost: Float = 0.0f,     // [-0.50 .. +1.00] Contrast Boost (усиление проявки)
    val devGamma: Float = 0.0f,             // [-0.50 .. +0.50] Gamma (сдвиг средних тонов)
    val devColorSeparation: Float = 0.0f,   // [-0.50 .. +1.00] Color Separation (глубина разделения каналов)

    // 2. Film Compression (Аналоговая компрессия светов)
    val compWhitePoint: Float = 0.85f,      // [0.50 .. 1.00] White Point
    val compTonalRange: Float = 0.50f,      // [0.00 .. 1.00] Tonal Range
    val compImpact: Float = 0.0f,           // [0.00 .. 1.00] Impact (0.0 = Off by default)

    // 3. Expand (Точки черного и белого)
    val expandBlackPoint: Float = 0.0f,     // [-0.35 .. +0.35] Black Point
    val expandWhitePoint: Float = 0.0f,     // [-0.35 .. +0.35] White Point

    // 4. Print (Фотобумага)
    val printPaperProfile: PrintPaperProfile = PrintPaperProfile.CLEAN,
    val printTonalContrast: Float = 0.0f,   // [-0.50 .. +0.50] Tonal contrast on print paper

    // 5. Color Head (Субтрактивная цветоголовка YMC-RGB)
    val colorHeadYellowBlue: Float = 0.0f,      // [-1.00 .. +1.00] Yellow (-1) <-> Blue (+1)
    val colorHeadMagentaGreen: Float = 0.0f,    // [-1.00 .. +1.00] Magenta (-1) <-> Green (+1)
    val colorHeadCyanRed: Float = 0.0f,         // [-1.00 .. +1.00] Cyan (-1) <-> Red (+1)
    val colorHeadShadowsTone: Float = 0.50f,    // [0.00 .. 1.00] Shadows Matrix Weight
    val colorHeadMidtonesTone: Float = 0.75f,   // [0.00 .. 1.00] Midtones Matrix Weight
    val colorHeadHighlightsTone: Float = 0.50f, // [0.00 .. 1.00] Highlights Matrix Weight
    val colorHeadPreserveExposure: Float = 1.0f,// [0.00 .. 1.00] Preserve Exposure (1.0 = 100% luminance compensation)

    // Non-Destructive Per-Module Bypass Flags (true = module temporarily bypassed)
    val bypassFilmProfile: Boolean = false,
    val bypassDeveloper: Boolean = false,
    val bypassCompression: Boolean = false,
    val bypassExpand: Boolean = false,
    val bypassPrint: Boolean = false,
    val bypassColorHead: Boolean = false,
    val bypassGrain: Boolean = false,
    val bypassHalation: Boolean = false,
    val bypassBloom: Boolean = false,
    val bypassVignette: Boolean = false,
    val disabledEffects: Set<EffectToolItem> = emptySet(),

    // Filter Intensity & Basic Light, Tone, Atmosphere, Denoise & Color Grading
    val filterIntensity: Float = 1.0f,      // [0.00 .. 1.25] 1.0 = 100% calibrated filter strength
    val exposure: Float = 0.0f,             // [-1.00 .. +1.00] EV
    val brightness: Float = 0.0f,           // [-0.50 .. +0.50] Midtone lift
    val contrast: Float = 0.0f,             // [-0.50 .. +0.50] S-curve
    val clarity: Float = 0.0f,              // [-0.50 .. +0.50] Local midtone micro-contrast / structure
    val dehaze: Float = 0.0f,               // [-0.60 .. +0.80] Atmospheric Dehaze (+) / Aerial Mist (-)
    val denoise: Float = 0.0f,              // [0.00 .. 1.00] Edge-preserving bilateral chroma + luma denoiser
    val highlights: Float = 0.0f,           // [-0.50 .. +0.50] Highlight recovery / boost
    val shadows: Float = 0.0f,              // [-0.50 .. +0.50] Shadow fill / deepen
    val warmthShift: Float = 0.0f,          // [-1.00 .. +1.00] Color temperature (Blue <-> Amber)
    val tintShift: Float = 0.0f,            // [-1.00 .. +1.00] Color tint (Green <-> Magenta)
    val saturation: Float = 1.0f,           // [0.00 .. 1.80]
    val colorDensity: Float = 0.0f,         // [-0.50 .. +0.80] Subtractive slide-film dye density
    val subtractiveDepth: Float = 0.0f,     // [0.00 .. 1.00] Beer-Lambert subtractive dye absorption depth
    val fade: Float = 0.0f,                 // [0.00 .. 0.50] Matte black lift

    // Radial Spotlight Mask («Световой акцент»)
    val spotlightIntensity: Float = 0.0f,   // [0.00 .. 1.00] Radial spotlight intensity
    val spotlightRadius: Float = 0.45f,     // [0.15 .. 0.90] Radial mask radius
    val spotlightX: Float = 0.50f,          // [0.05 .. 0.95] Normalized X center
    val spotlightY: Float = 0.45f,          // [0.05 .. 0.95] Normalized Y center

    val shadowTintR: Float = 0.0f,
    val shadowTintG: Float = 0.0f,
    val shadowTintB: Float = 0.0f,
    val highlightTintR: Float = 0.0f,
    val highlightTintG: Float = 0.0f,
    val highlightTintB: Float = 0.0f,

    // 6-Vector Selective Color Calibration (HSL Matrix: [-1.0 .. +1.0])
    val toneRotations: Map<HslColorBand, ToneRotation> = emptyMap(),
    val hslRedHue: Float = 0.0f,
    val hslRedSat: Float = 0.0f,
    val hslRedLum: Float = 0.0f,
    val hslOrangeHue: Float = 0.0f,
    val hslOrangeSat: Float = 0.0f,
    val hslOrangeLum: Float = 0.0f,
    val hslYellowHue: Float = 0.0f,
    val hslYellowSat: Float = 0.0f,
    val hslYellowLum: Float = 0.0f,
    val hslGreenHue: Float = 0.0f,
    val hslGreenSat: Float = 0.0f,
    val hslGreenLum: Float = 0.0f,
    val hslCyanHue: Float = 0.0f,
    val hslCyanSat: Float = 0.0f,
    val hslCyanLum: Float = 0.0f,
    val hslBlueHue: Float = 0.0f,
    val hslBlueSat: Float = 0.0f,
    val hslBlueLum: Float = 0.0f,

    // 5-Point Spline Tone & RGB Curves (X = 0.00, 0.25, 0.50, 0.75, 1.00)
    val curveMasterBlack: Float = 0.0f,
    val curveMasterShadows: Float = 0.25f,
    val curveMasterMidtones: Float = 0.50f,
    val curveMasterHighlights: Float = 0.75f,
    val curveMasterWhite: Float = 1.0f,

    val curveRedBlack: Float = 0.0f,
    val curveRedShadows: Float = 0.25f,
    val curveRedMidtones: Float = 0.50f,
    val curveRedHighlights: Float = 0.75f,
    val curveRedWhite: Float = 1.0f,

    val curveGreenBlack: Float = 0.0f,
    val curveGreenShadows: Float = 0.25f,
    val curveGreenMidtones: Float = 0.50f,
    val curveGreenHighlights: Float = 0.75f,
    val curveGreenWhite: Float = 1.0f,

    val curveBlueBlack: Float = 0.0f,
    val curveBlueShadows: Float = 0.25f,
    val curveBlueMidtones: Float = 0.50f,
    val curveBlueHighlights: Float = 0.75f,
    val curveBlueWhite: Float = 1.0f,

    // Optical Geometry, Perspective & Crop
    val straightenDegrees: Float = 0.0f,    // [-20.0 .. +20.0]
    val verticalPerspective: Float = 0.0f,  // [-0.75 .. +0.75]
    val horizontalPerspective: Float = 0.0f,// [-0.75 .. +0.75]
    val quarterTurns: Int = 0,              // 0, 1, 2, 3 (90° steps)
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropLeft: Float = 0.0f,             // [0.00 .. 1.00]
    val cropTop: Float = 0.0f,              // [0.00 .. 1.00]
    val cropRight: Float = 1.0f,            // [0.00 .. 1.00]
    val cropBottom: Float = 1.0f,           // [0.00 .. 1.00]
    val cropAspectPreset: CropAspectPreset = CropAspectPreset.FREE,
    val isCropAspectInverted: Boolean = false,
    val isGeometryEditActive: Boolean = false,

    // Comparison & Diagnostic Viewport State
    val isSplitEnabled: Boolean = false,
    val splitPosition: Float = 0.50f,       // [0.05 .. 1.00]
    val diagnosticMode: Int = 0,            // 0 = Composite, 1 = Halation Map, 2 = Bloom Map

    // Outer Gallery Matte Frame (0% distortion, 0% crop) & Pre-Emulsion Optical Fisheye Lens
    val galleryFrame: GalleryFrameParams = GalleryFrameParams(),
    val fisheyeOptics: FisheyeOpticsParams = FisheyeOpticsParams(),

    // Interactive Canvas Transform
    val zoom: Float = 1.0f,                 // [1.00 .. 6.00]
    val panX: Float = 0.0f,                 // [-1.50 .. 1.50]
    val panY: Float = 0.0f                  // [-1.50 .. 1.50]
) {
    val frameColorMode: GalleryFrameColor get() = galleryFrame.colorMode
    val frameCanvasRatio: GalleryFrameRatio get() = galleryFrame.canvasRatio
    val frameThickness: Float get() = galleryFrame.thickness
    val frameGalleryBottom: Boolean get() = galleryFrame.galleryBottom
    val hasGalleryFrame: Boolean get() = galleryFrame.isActive

    val fisheyeStrength: Float get() = fisheyeOptics.strength
    val fisheyeLensType: FisheyeLensType get() = fisheyeOptics.lensType
    val fisheyeZoom: Float get() = fisheyeOptics.zoom
    val fisheyeChroma: Float get() = fisheyeOptics.chroma
    val fisheyeVignette: Float get() = fisheyeOptics.vignette
    val hasFisheyeActive: Boolean get() = fisheyeOptics.isActive

    val hasHslAdjustments: Boolean
        get() = HslColorBand.entries.any { isHslBandActive(it) }

    val canResetSpotlight: Boolean
        get() = spotlightIntensity != 0f || spotlightRadius != .45f || spotlightX != .5f || spotlightY != .45f

    val hasSpotlightAdjustments: Boolean
        get() = abs(spotlightIntensity) > 0.005f

    val hasCurveAdjustments: Boolean
        get() = CurveChannel.entries.any { isCurveChannelActive(it) }

    val hasSplitToneAdjustments: Boolean
        get() = abs(shadowTintR) > 0.001f ||
            abs(shadowTintG) > 0.001f ||
            abs(shadowTintB) > 0.001f ||
            abs(highlightTintR) > 0.001f ||
            abs(highlightTintG) > 0.001f ||
            abs(highlightTintB) > 0.001f

    val hasGeometryAdjustments: Boolean
        get() = hasCropAdjustments || galleryFrame.isActive

    val hasCropAdjustments: Boolean
        get() = straightenDegrees != 0f || verticalPerspective != 0f || horizontalPerspective != 0f ||
            quarterTurns != 0 || flipHorizontal || flipVertical ||
            cropLeft != 0f || cropTop != 0f || cropRight != 1f || cropBottom != 1f

    val hasDeveloperAdjustments: Boolean
        get() = abs(devContrastBoost) > 0.01f ||
            abs(devGamma) > 0.01f ||
            abs(devColorSeparation) > 0.01f

    val hasCompressionAdjustments: Boolean
        get() = compImpact > 0.01f || filmRollOff > 0.01f

    val hasExpandAdjustments: Boolean
        get() = abs(expandBlackPoint) > 0.005f || abs(expandWhitePoint) > 0.005f

    val hasPrintAdjustments: Boolean
        get() = printPaperProfile != PrintPaperProfile.CLEAN || abs(printTonalContrast) > 0.01f

    val hasColorHeadAdjustments: Boolean
        get() = abs(colorHeadYellowBlue) > 0.01f ||
            abs(colorHeadMagentaGreen) > 0.01f ||
            abs(colorHeadCyanRed) > 0.01f

    val hasLightAdjustments: Boolean
        get() = hasPureLightTabAdjustments || hasPureColorTabAdjustments ||
            abs(pushProcess) > 0.01f || hasDeveloperAdjustments || hasCompressionAdjustments ||
            hasExpandAdjustments || hasPrintAdjustments || hasColorHeadAdjustments ||
            filmChemistry > 0.01f || spectralProfile > 0

    val hasColorAdjustments: Boolean
        get() = ColorSubGroup.entries.any { isColorSubGroupActive(it) }

    val customLutIntensity: Float get() = editorial.customLutIntensity
    val gelFloodSoftness: Float get() = editorial.gelFloodSoftness
    val gelFloodBalance: Float get() = editorial.gelFloodBalance
    val mistScatter: Float get() = editorial.mistScatter
    val gelOffset: Float get() = editorial.gelOffset
    val auraHaloIntensity: Float get() = editorial.auraHaloIntensity
    val auraHaloRadius: Float get() = editorial.auraHaloRadius
    val auraHaloSoftness: Float get() = editorial.auraHaloSoftness
    val auraHaloPalette: Int get() = editorial.auraHaloPalette
    val spectralFringeIntensity: Float get() = editorial.spectralFringeIntensity
    val spectralFringeAngle: Float get() = editorial.spectralFringeAngle
    val spectralFringeSpread: Float get() = editorial.spectralFringeSpread
    val vaselineVeil: Float get() = editorial.vaselineVeil
    val grainChroma: Float get() = editorial.grainChroma
    val emulsionTraces: Float get() = editorial.emulsionTraces
    val ortonSpillIntensity: Float get() = editorial.ortonSpillIntensity
    val ortonSpillTone: Float get() = editorial.ortonSpillTone
    val risoMisregistration: Float get() = editorial.risoMisregistration
    val flashFalloff: Float get() = editorial.flashFalloff
    val starDiffShape: Int get() = editorial.starDiffShape
    val starDiffDispersion: Float get() = editorial.starDiffDispersion
    val starDiffSoftness: Float get() = editorial.starDiffSoftness
    val pointIsolation: Float get() = editorial.pointIsolation
    val starDiffTone: Int get() = editorial.starDiffTone
    val frostedGlassPattern: Int get() = editorial.frostedGlassPattern
    val frostedGlassScale: Float get() = editorial.frostedGlassScale
    val frostedGlassAngle: Float get() = editorial.frostedGlassAngle
    val retroPixelIntensity: Float get() = editorial.retroPixelIntensity
    val retroPixelScale: Float get() = editorial.retroPixelScale
    val retroPixelDither: Float get() = editorial.retroPixelDither
    val retroPixelPalette: Int get() = editorial.retroPixelPalette
    val crtIntensity: Float get() = editorial.crtIntensity
    val crtPitch: Float get() = editorial.crtPitch
    val crtGlow: Float get() = editorial.crtGlow
    val crtStyle: Int get() = editorial.crtStyle
    val y2kLcdIntensity: Float get() = editorial.y2kLcdIntensity
    val y2kLcdScale: Float get() = editorial.y2kLcdScale
    val y2kLcdGlare: Float get() = editorial.y2kLcdGlare
    val y2kLcdStyle: Int get() = editorial.y2kLcdStyle

    val hasHalationActive: Boolean
        get() = (halationIntensity > 0.01f || auraHaloIntensity > 0.01f) && !bypassHalation

    val hasBloomActive: Boolean
        get() = (bloomIntensity > 0.01f || dreamMist > 0.01f || gelFloodIntensity > 0.01f || ortonSpillIntensity > 0.01f) && !bypassBloom

    private val hasSpectralLayers get() = editorial.lab.active || editorial.bandA.amount > 0f || editorial.bandB.amount > 0f ||
        editorial.fluorescence.amount > 0f || editorial.chemicalBath.strength > 0f

    val hasLensFxActive: Boolean
        get() = hasSpectralLayers || ((grainAmount > 0.01f || emulsionTraces > 0.001f) && !bypassGrain) ||
            sharpness > 0.01f ||
            chromaticAberration > 0.01f ||
            spectralFringeIntensity > 0.01f ||
            vaselineVeil > 0.01f ||
            risoMisregistration > 0.01f ||
            flashFalloff > 0.01f ||
            retroPixelIntensity > 0.01f ||
            crtIntensity > 0.01f ||
            y2kLcdIntensity > 0.01f ||
            anamorphicStreak > 0.01f ||
            telecineTexture > 0.01f ||
            offsetPrintScreen > 0.01f ||
            edgeGlowIntensity > 0.01f ||
            verticalPrismFlare > 0.01f ||
            softFocusDiffusion > 0.01f ||
            stepPrintGhost > 0.01f ||
            verticalGlassStreak > 0.01f ||
            causticGlint > 0.01f ||
            frostedGlass > 0.01f ||
            rainyGlassIntensity > 0.01f ||
            liquidChromeIntensity > 0.01f ||
            prismEdgeSmear > 0.01f ||
            fractalEcho > 0.01f ||
            icmShutterBlur > 0.01f ||
            splitPrism > 0.01f ||
            haloPrism > 0.01f ||
            spectralPrism > 0.01f ||
            porcelainGloss > 0.01f ||
            hologramIntensity > 0.01f ||
            silkNetIntensity > 0.01f ||
            silkNetGrid > 0.01f ||
            ccdFlashIntensity > 0.01f ||
            ccdVerticalSmear > 0.01f ||
            filmLeakIntensity > 0.01f ||
            dreamcorePrismIntensity > 0.01f ||
            dreamcoreAuraIntensity > 0.01f ||
            starDiffIntensity > 0.01f ||
            spectralCrossIntensity > 0.01f ||
            risographPrint > 0.01f ||
            zineCopyPrint > 0.01f ||
            lithoPrint > 0.01f ||
            sabattierSolarize > 0.01f ||
            platinumPrint > 0.01f ||
            bleachBypass > 0.01f ||
            autochromeStarch > 0.01f ||
            collodionPlate > 0.01f ||
            dyeTransfer > 0.01f ||
            vhsChromaSmear > 0.01f ||
            vhsLumaSharpen > 0.01f ||
            vhsChromaNoise > 0.01f ||
            vhsLineJitter > 0.01f ||
            vhsTapeFloor > 0.01f ||
            shutterTrail > 0.01f ||
            starburst > 0.01f ||
            heliosSwirl > 0.01f ||
            lomoAstigmatism > 0.01f ||
            fisheyeOptics.isActive ||
            (abs(pushProcess) > 0.01f && !bypassFilmProfile) ||
            (filmRollOff > 0.01f && !bypassCompression) ||
            (compImpact > 0.01f && !bypassCompression) ||
            (filmChemistry > 0.01f && channelShiftIntensity > 0.01f && !bypassFilmProfile) ||
            ((abs(devContrastBoost) > 0.01f || abs(devColorSeparation) > 0.01f) && !bypassDeveloper) ||
            (abs(vignette) > 0.01f && !bypassVignette)

    val hasOpticalEffects: Boolean
        get() = hasHalationActive || hasBloomActive || hasLensFxActive

    val hasAnyEffectOrEdit: Boolean
        get() = hasOpticalEffects ||
            (hasLightAdjustments && filterIntensity > 0.01f) ||
            hasGeometryAdjustments

    fun normalizedForDirtyCheck(): FortnoxParams = if (
        !isGeometryEditActive && !isSplitEnabled && splitPosition == 0.5f &&
        diagnosticMode == 0 && zoom == 1f && panX == 0f && panY == 0f
    ) this else copy(
        isGeometryEditActive = false,
        isSplitEnabled = false,
        splitPosition = 0.5f,
        diagnosticMode = 0,
        zoom = 1.0f,
        panX = 0.0f,
        panY = 0.0f
    )

    val isCleanOriginalRender: Boolean
        get() = !requiresCompositePipeline()

    val isIdentity: Boolean
        get() = !requiresCompositePipeline() && !hasGeometryAdjustments

    /**
     * Returns true only when at least one non-bypassed color grading, Dehancer stage,
     * optical effect, grain, vignette, or diagnostic visualization pass is active.
     * Geometry/crop/zoom/pan alone return false and render cleanly via the 1:1 passthrough shader.
     */
    fun requiresCompositePipeline(): Boolean {
        if (diagnosticMode != 0) return true
        if (isSplitEnabled && splitPosition >= 0.995f) return false

        if (hasSpectralLayers) return true
        if (denoise > 0.004f ||
            chromaticAberration > 0.001f ||
            heliosSwirl > 0.002f ||
            lomoAstigmatism > 0.002f ||
            shutterTrail > 0.002f ||
            telecineTexture > 0.002f ||
            bleachBypass > 0.002f ||
            autochromeStarch > 0.002f ||
            collodionPlate > 0.002f ||
            dyeTransfer > 0.002f ||
            vhsChromaSmear > 0.001f ||
            vhsLumaSharpen > 0.001f ||
            vhsChromaNoise > 0.001f ||
            vhsLineJitter > 0.001f ||
            vhsTapeFloor > 0.001f ||
            offsetPrintScreen > 0.002f ||
            risographPrint > 0.002f ||
            zineCopyPrint > 0.002f ||
            lithoPrint > 0.002f ||
            sabattierSolarize > 0.002f ||
            platinumPrint > 0.002f ||
            edgeGlowIntensity > 0.002f ||
            verticalPrismFlare > 0.002f ||
            softFocusDiffusion > 0.002f ||
            stepPrintGhost > 0.002f ||
            verticalGlassStreak > 0.002f ||
            causticGlint > 0.002f ||
            frostedGlass > 0.002f ||
            rainyGlassIntensity > 0.002f ||
            liquidChromeIntensity > 0.002f ||
            prismEdgeSmear > 0.002f ||
            fractalEcho > 0.002f ||
            icmShutterBlur > 0.002f ||
            splitPrism > 0.002f ||
            haloPrism > 0.002f ||
            spectralPrism > 0.002f ||
            porcelainGloss > 0.002f ||
            hologramIntensity > 0.002f ||
            silkNetIntensity > 0.002f ||
            silkNetGrid > 0.002f ||
            ccdFlashIntensity > 0.002f ||
            ccdVerticalSmear > 0.002f ||
            filmLeakIntensity > 0.002f ||
            dreamcorePrismIntensity > 0.002f ||
            dreamcoreAuraIntensity > 0.002f ||
            spectralFringeIntensity > 0.002f ||
            vaselineVeil > 0.002f ||
            risoMisregistration > 0.002f ||
            flashFalloff > 0.002f ||
            retroPixelIntensity > 0.002f ||
            crtIntensity > 0.002f ||
            y2kLcdIntensity > 0.002f ||
            starDiffIntensity > 0.002f ||
            spectralCrossIntensity > 0.002f ||
            customLutIntensity > 0.001f
        ) {
            return true
        }

        if (hasPureLightTabAdjustments || isColorSubGroupActive(ColorSubGroup.BALANCE) ||
            hasSplitToneAdjustments || hasHslAdjustments
        ) return true

        if (!bypassFilmProfile && (abs(pushProcess) > 0.005f || spectralProfile > 0 || (filmChemistry > 0.005f && channelShiftIntensity > 0.005f))) {
            return true
        }
        if (!bypassDeveloper && (abs(devContrastBoost) > 0.005f || abs(devGamma) > 0.005f || abs(devColorSeparation) > 0.005f)) {
            return true
        }
        if (!bypassCompression && (compImpact > 0.005f || filmRollOff > 0.005f)) {
            return true
        }
        if (!bypassExpand && (abs(expandBlackPoint) > 0.003f || abs(expandWhitePoint) > 0.003f)) {
            return true
        }
        if (!bypassPrint && (printPaperProfile != PrintPaperProfile.CLEAN || abs(printTonalContrast) > 0.005f)) {
            return true
        }
        if (!bypassColorHead && (abs(colorHeadYellowBlue) > 0.005f || abs(colorHeadMagentaGreen) > 0.005f || abs(colorHeadCyanRed) > 0.005f)) {
            return true
        }
        if (!bypassHalation && (halationIntensity > 0.002f || auraHaloIntensity > 0.002f)) {
            return true
        }
        if (!bypassBloom && (bloomIntensity > 0.002f || dreamMist > 0.002f || gelFloodIntensity > 0.002f || ortonSpillIntensity > 0.002f)) {
            return true
        }
        if (anamorphicStreak > 0.002f || starburst > 0.002f) {
            return true
        }
        if (!bypassGrain && (grainAmount > 0.001f || emulsionTraces > 0.001f)) {
            return true
        }
        if (!bypassVignette && abs(vignette) > 0.002f) {
            return true
        }
        return false
    }

    fun isVintageOpticActive(mode: VintageOpticMode): Boolean = when (mode) {
        VintageOpticMode.ANAMORPHIC -> anamorphicStreak > 0.002f
        VintageOpticMode.FISHEYE -> fisheyeOptics.isActive
        VintageOpticMode.CHROMATIC -> chromaticAberration > 0.002f
        VintageOpticMode.SHUTTER_TRAIL -> shutterTrail > 0.002f
        VintageOpticMode.FROSTED_GLASS -> frostedGlass > 0.002f
        VintageOpticMode.SILK_NET -> silkNetIntensity > 0.002f || silkNetGrid > 0.002f
        VintageOpticMode.CCD_FLASH -> ccdFlashIntensity > 0.002f || ccdVerticalSmear > 0.002f || flashFalloff > 0.002f
        VintageOpticMode.SPECTRAL_FRINGE -> spectralFringeIntensity > 0.002f
        VintageOpticMode.VASELINE_GLOW -> softFocusDiffusion > 0.002f || vaselineVeil > 0.002f
        VintageOpticMode.PRISM_EDGE -> prismEdgeSmear > 0.002f
        VintageOpticMode.FRACTAL_ECHO -> fractalEcho > 0.002f
        VintageOpticMode.SPLIT_PRISM -> splitPrism > 0.002f
        VintageOpticMode.HALO_PRISM -> haloPrism > 0.002f
        VintageOpticMode.SPECTRAL_PRISM -> spectralPrism > 0.002f
        VintageOpticMode.DREAMCORE_PRISM -> dreamcorePrismIntensity > 0.002f || dreamcoreAuraIntensity > 0.002f
        VintageOpticMode.ICM_SHUTTER -> icmShutterBlur > 0.002f
        VintageOpticMode.RADIAL_ZOOM -> lomoAstigmatism > 0.002f
        VintageOpticMode.HELIOS_SWIRL -> heliosSwirl > 0.002f
        VintageOpticMode.TELECINE_PRINT -> telecineTexture > 0.002f
        VintageOpticMode.OFFSET_SCREEN -> offsetPrintScreen > 0.002f || risoMisregistration > 0.002f
        VintageOpticMode.ZINE_COPY -> zineCopyPrint > 0.002f
        VintageOpticMode.EDGE_CORONA -> edgeGlowIntensity > 0.002f
        VintageOpticMode.RETRO_PIXEL -> retroPixelIntensity > 0.002f
        VintageOpticMode.CRT_MONITOR -> crtIntensity > 0.002f
        VintageOpticMode.Y2K_LCD -> y2kLcdIntensity > 0.002f
        VintageOpticMode.RISOGRAPH -> risographPrint > 0.002f
        VintageOpticMode.BLEACH_BYPASS -> bleachBypass > 0.002f
        VintageOpticMode.SABATTIER -> sabattierSolarize > 0.002f
        VintageOpticMode.PLATINUM -> platinumPrint > 0.002f
        VintageOpticMode.AUTOCHROME -> autochromeStarch > 0.002f
        VintageOpticMode.COLLODION -> collodionPlate > 0.002f
        VintageOpticMode.DYE_TRANSFER -> dyeTransfer > 0.002f
        VintageOpticMode.STEP_GHOST -> stepPrintGhost > 0.002f
        VintageOpticMode.GLASS_STREAK -> verticalGlassStreak > 0.002f
        VintageOpticMode.CAUSTIC -> causticGlint > 0.002f
        VintageOpticMode.PLUME -> verticalPrismFlare > 0.002f
        VintageOpticMode.CONTACT_PRINT -> lithoPrint > 0.002f
    }

    internal fun vintageOpticBadgeText(mode: VintageOpticMode): String {
        if (!isVintageOpticActive(mode)) return "0%"
        return when (mode) {
            VintageOpticMode.ANAMORPHIC -> "${(anamorphicStreak * 100).roundToInt()}%"
            VintageOpticMode.FISHEYE -> "${(fisheyeStrength * 100).roundToInt()}%"
            VintageOpticMode.CHROMATIC -> "${(chromaticAberration * 100).roundToInt()}%"
            VintageOpticMode.SHUTTER_TRAIL -> "${(shutterTrail * 100).roundToInt()}%"
            VintageOpticMode.FROSTED_GLASS -> "${(frostedGlass * 100).roundToInt()}%"
            VintageOpticMode.SILK_NET -> "${(max(silkNetIntensity, silkNetGrid) * 100).roundToInt()}%"
            VintageOpticMode.CCD_FLASH -> "${(max(max(ccdFlashIntensity, ccdVerticalSmear), flashFalloff) * 100).roundToInt()}%"
            VintageOpticMode.SPECTRAL_FRINGE -> "${(spectralFringeIntensity * 100).roundToInt()}%"
            VintageOpticMode.VASELINE_GLOW -> "${(max(softFocusDiffusion, vaselineVeil) * 100).roundToInt()}%"
            VintageOpticMode.PRISM_EDGE -> "${(prismEdgeSmear * 100).roundToInt()}%"
            VintageOpticMode.FRACTAL_ECHO -> "${(fractalEcho * 100).roundToInt()}%"
            VintageOpticMode.SPLIT_PRISM -> "${(splitPrism * 100).roundToInt()}%"
            VintageOpticMode.HALO_PRISM -> "${(haloPrism * 100).roundToInt()}%"
            VintageOpticMode.SPECTRAL_PRISM -> "${(spectralPrism * 100).roundToInt()}%"
            VintageOpticMode.DREAMCORE_PRISM -> "${(max(dreamcorePrismIntensity, dreamcoreAuraIntensity) * 100).roundToInt()}%"
            VintageOpticMode.ICM_SHUTTER -> "${(icmShutterBlur * 100).roundToInt()}%"
            VintageOpticMode.RADIAL_ZOOM -> "${(lomoAstigmatism * 100).roundToInt()}%"
            VintageOpticMode.HELIOS_SWIRL -> "${(heliosSwirl * 100).roundToInt()}%"
            VintageOpticMode.TELECINE_PRINT -> "${(telecineTexture * 100).roundToInt()}%"
            VintageOpticMode.OFFSET_SCREEN -> "${(max(offsetPrintScreen, risoMisregistration) * 100).roundToInt()}%"
            VintageOpticMode.ZINE_COPY -> "${(zineCopyPrint * 100).roundToInt()}%"
            VintageOpticMode.EDGE_CORONA -> "${(edgeGlowIntensity * 100).roundToInt()}%"
            VintageOpticMode.RETRO_PIXEL -> "${(retroPixelIntensity * 100).roundToInt()}%"
            VintageOpticMode.CRT_MONITOR -> "${(crtIntensity * 100).roundToInt()}%"
            VintageOpticMode.Y2K_LCD -> "${(y2kLcdIntensity * 100).roundToInt()}%"
            VintageOpticMode.RISOGRAPH -> "${(risographPrint * 100).roundToInt()}%"
            VintageOpticMode.BLEACH_BYPASS -> "${(bleachBypass * 100).roundToInt()}%"
            VintageOpticMode.SABATTIER -> "${(sabattierSolarize * 100).roundToInt()}%"
            VintageOpticMode.PLATINUM -> "${(platinumPrint * 100).roundToInt()}%"
            VintageOpticMode.AUTOCHROME -> "${(autochromeStarch * 100).roundToInt()}%"
            VintageOpticMode.COLLODION -> "${(collodionPlate * 100).roundToInt()}%"
            VintageOpticMode.DYE_TRANSFER -> "${(dyeTransfer * 100).roundToInt()}%"
            VintageOpticMode.STEP_GHOST -> "${(stepPrintGhost * 100).roundToInt()}%"
            VintageOpticMode.GLASS_STREAK -> "${(verticalGlassStreak * 100).roundToInt()}%"
            VintageOpticMode.CAUSTIC -> "${(causticGlint * 100).roundToInt()}%"
            VintageOpticMode.PLUME -> "${(verticalPrismFlare * 100).roundToInt()}%"
            VintageOpticMode.CONTACT_PRINT -> "${(lithoPrint * 100).roundToInt()}%"
        }
    }

    val isChemistryActive: Boolean
        get() = ((filmChemistry > 0.005f && channelShiftIntensity > 0.005f && !bypassFilmProfile) ||
            ((abs(devContrastBoost) > 0.005f || abs(devColorSeparation) > 0.005f) && !bypassDeveloper))

    val activeAnalogPrintStyle: AnalogPrintStyle?
        get() = when {
            zineCopyPrint > 0.01f -> AnalogPrintStyle.ZINE_COPY
            offsetPrintScreen > 0.01f -> AnalogPrintStyle.HALFTONE
            else -> null
        }

    fun analogPrintIntensityFor(style: AnalogPrintStyle): Float = when (style) {
        AnalogPrintStyle.HALFTONE -> offsetPrintScreen
        AnalogPrintStyle.ZINE_COPY -> zineCopyPrint
    }

    val activeAnalogPrintIntensity: Float
        get() = activeAnalogPrintStyle?.let { analogPrintIntensityFor(it) } ?: 0.0f

    fun isEffectEnabled(tool: EffectToolItem): Boolean = tool !in disabledEffects && when (tool) {
        EffectToolItem.HALATION -> !bypassHalation
        EffectToolItem.BLOOM -> !bypassBloom
        EffectToolItem.GRAIN -> !bypassGrain
        EffectToolItem.VIGNETTE -> !bypassVignette
        else -> true
    }

    // Shared by the format readout and the GPU target. Round at the same
    // stages as decoding so that odd dimensions survive quarter turns.
    internal fun exportLayout(width: Int, height: Int, limit: Int): FramedCanvasLayout {
        val swapped = quarterTurns % 2 != 0
        val w = if (swapped) height else width
        val h = if (swapped) width else height
        return GeometryMath.computeFramedLayout(
            max(16, (w * (cropRight - cropLeft).coerceIn(.1f, 1f)).roundToInt()),
            max(16, (h * (cropBottom - cropTop).coerceIn(.1f, 1f)).roundToInt()),
            galleryFrame, limit
        )
    }

    fun forRendering(): FortnoxParams = if (disabledEffects.isEmpty()) this else
        disabledEffects.fold(this) { params, tool -> params.withoutEffect(tool) }
            .copy(disabledEffects = emptySet())

    fun isEffectActive(tool: EffectToolItem): Boolean = when (tool) {
        EffectToolItem.GLASS -> frostedGlass > 0.002f || rainyGlassIntensity > 0.002f || liquidChromeIntensity > 0.002f
        EffectToolItem.HALATION -> (halationIntensity > 0.002f || auraHaloIntensity > 0.002f) && !bypassHalation
        EffectToolItem.BLOOM -> (bloomIntensity > 0.002f || dreamMist > 0.002f || gelFloodIntensity > 0.002f || ortonSpillIntensity > 0.002f) && !bypassBloom
        EffectToolItem.PORCELAIN_GLOSS -> porcelainGloss > 0.002f || hologramIntensity > 0.002f
        EffectToolItem.STARBURST -> starburst > 0.002f || starDiffIntensity > 0.002f
        EffectToolItem.SPECTRAL_MASKS -> maxOf(editorial.bandA.amount, editorial.bandB.amount) > 0f
        EffectToolItem.FLUORESCENCE -> editorial.fluorescence.amount > 0f
        EffectToolItem.CURVE,
        EffectToolItem.INFRARED,
        EffectToolItem.PALETTE,
        EffectToolItem.INTERFERENCE,
        EffectToolItem.TRAIL,
        EffectToolItem.ASTIGMATISM,
        EffectToolItem.GRADIENT, EffectToolItem.GLOW -> editorial.lab[tool.lab!!].first() > 0f
        EffectToolItem.CHEMICAL_BATH -> editorial.chemicalBath.strength > 0f
        EffectToolItem.LIGHT_LEAK -> filmLeakIntensity > 0.002f
        EffectToolItem.GRAIN -> (grainAmount > 0.002f || emulsionTraces > 0.001f) && !bypassGrain
        EffectToolItem.VINTAGE_OPTICS -> VintageOpticMode.lensModes.any { isVintageOpticActive(it) }
        EffectToolItem.VHS_TAPE -> vhsChromaSmear > 0.002f || vhsLumaSharpen > 0.002f ||
            vhsChromaNoise > 0.002f || vhsLineJitter > 0.002f || vhsTapeFloor > 0.002f
        EffectToolItem.LAB_PRINT -> VintageOpticMode.labPrintModes.any { isVintageOpticActive(it) }
        EffectToolItem.VIGNETTE -> abs(vignette) > 0.002f && !bypassVignette
    }

    fun effectBadgeText(tool: EffectToolItem): String {
        if (!isEffectActive(tool)) return ""
        return when (tool) {
            EffectToolItem.GLASS -> {
                val main = max(frostedGlass, max(rainyGlassIntensity, liquidChromeIntensity))
                "${(main * 100).roundToInt()}%"
            }
            EffectToolItem.HALATION -> "${(max(halationIntensity, auraHaloIntensity) * 100).roundToInt()}%"
            EffectToolItem.BLOOM -> {
                val main = max(max(bloomIntensity, dreamMist), max(gelFloodIntensity, ortonSpillIntensity))
                "${(main * 100).roundToInt()}%"
            }
            EffectToolItem.PORCELAIN_GLOSS -> "${(max(porcelainGloss, hologramIntensity) * 100).roundToInt()}%"
            EffectToolItem.STARBURST -> when {
                starDiffIntensity > 0.01f && starburst <= 0.01f -> StarDiffShape.fromParams(starDiffShape, starDiffRays).badge
                else -> "${starburstRays}X"
            }
            EffectToolItem.SPECTRAL_MASKS -> "${(maxOf(editorial.bandA.amount, editorial.bandB.amount) * 100).roundToInt()}%"
            EffectToolItem.FLUORESCENCE -> "${(editorial.fluorescence.amount * 100).roundToInt()}%"
            EffectToolItem.CURVE,
        EffectToolItem.INFRARED,
        EffectToolItem.PALETTE,
        EffectToolItem.INTERFERENCE,
        EffectToolItem.TRAIL,
        EffectToolItem.ASTIGMATISM,
        EffectToolItem.GRADIENT, EffectToolItem.GLOW -> "${(editorial.lab[tool.lab!!].first() * 100).roundToInt()}%"
            EffectToolItem.CHEMICAL_BATH -> "${(editorial.chemicalBath.strength * 100).roundToInt()}%"
            EffectToolItem.LIGHT_LEAK -> "${(filmLeakIntensity * 100).roundToInt()}%"
            EffectToolItem.GRAIN -> "${(maxOf(grainAmount, emulsionTraces) * 100).roundToInt()}%"
            EffectToolItem.VINTAGE_OPTICS -> {
                val count = VintageOpticMode.lensModes.count { isVintageOpticActive(it) }
                if (count > 1) "$count" else VintageOpticMode.lensModes.firstOrNull { isVintageOpticActive(it) }?.let { vintageOpticBadgeText(it) } ?: ""
            }
            EffectToolItem.VHS_TAPE -> {
                val mainVhs = max(max(vhsChromaSmear, vhsLumaSharpen), max(vhsChromaNoise, max(vhsLineJitter, vhsTapeFloor)))
                "${(mainVhs * 100).roundToInt()}%"
            }
            EffectToolItem.LAB_PRINT -> {
                val modes = VintageOpticMode.labPrintModes.filter { isVintageOpticActive(it) }
                modes.singleOrNull()?.let { vintageOpticBadgeText(it) } ?: modes.size.toString()
            }
            EffectToolItem.VIGNETTE -> String.format(Locale.US, "%+d%%", (vignette * 100).roundToInt())
        }
    }

    fun isLightSubGroupActive(group: LightSubGroup): Boolean = when (group) {
        LightSubGroup.TONE -> abs(exposure) > 0.001f || abs(brightness) > 0.001f ||
            abs(contrast) > 0.003f || abs(highlights) > 0.001f || abs(shadows) > 0.001f ||
            fade > 0.002f
        LightSubGroup.DETAILS -> sharpness > 0.005f || abs(clarity) > 0.005f ||
            abs(dehaze) > 0.005f || denoise > 0.004f
        LightSubGroup.CURVES -> hasCurveAdjustments
        LightSubGroup.SPOTLIGHT -> hasSpotlightAdjustments
    }

    fun isColorSubGroupActive(group: ColorSubGroup): Boolean = when (group) {
        ColorSubGroup.CHEMISTRY -> isChemistryActive
        ColorSubGroup.BALANCE -> abs(warmthShift) > 0.001f || abs(tintShift) > 0.001f ||
            abs(saturation - 1f) > 0.001f || abs(colorDensity) > 0.005f || subtractiveDepth > 0.005f
        ColorSubGroup.HSL -> hasHslAdjustments
        ColorSubGroup.SPLIT_TONE -> hasSplitToneAdjustments
        ColorSubGroup.GEL_SPLIT -> spectralCrossIntensity > 0.002f
        ColorSubGroup.LUT_3D -> customLutIntensity > 0.001f
    }

    val hasPureLightTabAdjustments: Boolean
        get() = LightSubGroup.entries.any { isLightSubGroupActive(it) }

    val hasPureColorTabAdjustments: Boolean
        get() = ColorSubGroup.entries.any { isColorSubGroupActive(it) }

    fun isHslBandActive(band: HslColorBand): Boolean = band in toneRotations || when (band) {
        HslColorBand.RED -> abs(hslRedHue) > 0.001f || abs(hslRedSat) > 0.001f || abs(hslRedLum) > 0.001f
        HslColorBand.ORANGE -> abs(hslOrangeHue) > 0.001f || abs(hslOrangeSat) > 0.001f || abs(hslOrangeLum) > 0.001f
        HslColorBand.YELLOW -> abs(hslYellowHue) > 0.001f || abs(hslYellowSat) > 0.001f || abs(hslYellowLum) > 0.001f
        HslColorBand.GREEN -> abs(hslGreenHue) > 0.001f || abs(hslGreenSat) > 0.001f || abs(hslGreenLum) > 0.001f
        HslColorBand.CYAN -> abs(hslCyanHue) > 0.001f || abs(hslCyanSat) > 0.001f || abs(hslCyanLum) > 0.001f
        HslColorBand.BLUE -> abs(hslBlueHue) > 0.001f || abs(hslBlueSat) > 0.001f || abs(hslBlueLum) > 0.001f
    }

    fun isCurveChannelActive(channel: CurveChannel): Boolean = when (channel) {
        CurveChannel.MASTER -> abs(curveMasterBlack - 0.0f) > 0.005f ||
            abs(curveMasterShadows - 0.25f) > 0.005f ||
            abs(curveMasterMidtones - 0.50f) > 0.005f ||
            abs(curveMasterHighlights - 0.75f) > 0.005f ||
            abs(curveMasterWhite - 1.0f) > 0.005f
        CurveChannel.RED -> abs(curveRedBlack - 0.0f) > 0.005f ||
            abs(curveRedShadows - 0.25f) > 0.005f ||
            abs(curveRedMidtones - 0.50f) > 0.005f ||
            abs(curveRedHighlights - 0.75f) > 0.005f ||
            abs(curveRedWhite - 1.0f) > 0.005f
        CurveChannel.GREEN -> abs(curveGreenBlack - 0.0f) > 0.005f ||
            abs(curveGreenShadows - 0.25f) > 0.005f ||
            abs(curveGreenMidtones - 0.50f) > 0.005f ||
            abs(curveGreenHighlights - 0.75f) > 0.005f ||
            abs(curveGreenWhite - 1.0f) > 0.005f
        CurveChannel.BLUE -> abs(curveBlueBlack - 0.0f) > 0.005f ||
            abs(curveBlueShadows - 0.25f) > 0.005f ||
            abs(curveBlueMidtones - 0.50f) > 0.005f ||
            abs(curveBlueHighlights - 0.75f) > 0.005f ||
            abs(curveBlueWhite - 1.0f) > 0.005f
    }

    fun canResetOptic(mode: VintageOpticMode): Boolean =
        isVintageOpticActive(mode) || withoutOptic(mode) != this

    fun canResetEffect(tool: EffectToolItem): Boolean =
        !isEffectEnabled(tool) || isEffectActive(tool) || withoutEffect(tool) != this

    val canResetEffects: Boolean
        get() = hasActiveEffects || editorial.lab.layers.isNotEmpty() ||
            EffectToolItem.entries.any { withoutEffect(it) != this }

    val hasActiveEffects: Boolean
        get() = disabledEffects.isNotEmpty() || EffectToolItem.entries.any { isEffectActive(it) }

    val activeEffectsCount: Int
        get() = EffectToolItem.entries.count { isEffectActive(it) }
}

enum class LabControlTab(val title: String) {
    FILTERS("Фильтры"),
    LIGHT("Свет"),
    COLOR("Цвет"),
    EFFECTS("Эффекты"),
    GEOMETRY("Кадр")
}

enum class FilterApplyMode(val label: String) {
    WITH_EFFECTS("Пресет"),
    COLOR_ONLY("Цвет")
}

enum class LightSubGroup(val label: String) {
    TONE("Тон"),
    DETAILS("Детали"),
    CURVES("Кривые"),
    SPOTLIGHT("Акцент")
}

enum class ColorSubGroup(val label: String) {
    CHEMISTRY("Кросс-процесс"),
    BALANCE("Баланс"),
    HSL("Оттенки"),
    SPLIT_TONE("Тонирование"),
    GEL_SPLIT("Дуотон"),
    LUT_3D("3D LUT")
}

enum class CurveChannel(val label: String, val colorHex: Long) {
    MASTER("Общий", 0xFFF2F2F7),
    RED("Красный", 0xFFFF453A),
    GREEN("Зелёный", 0xFF32D74B),
    BLUE("Синий", 0xFF0A84FF)
}

enum class PresetCategory(val label: String) {
    ALL("Все"),
    FAVORITES("Избранное"),
    RECIPES("Мои пресеты"),
    SLIDE_COLOR("Плёнка"),
    CINE_FILM("Киноплёнка"),
    EXPERIMENTAL("Спектр")
}

@Immutable
data class FilmPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val filterSubtitle: String,
    val stockCode: String,
    val category: PresetCategory,
    val accentHex: Long,
    val params: FortnoxParams,
    val isUserRecipe: Boolean = false,
    val previousName: String? = null
)

@Immutable
data class FortnoxUiState(
    val bitmap: Bitmap? = null,
    val sourceUri: Uri? = null,
    val recentPlates: List<RecentPlateItem> = emptyList(),
    val plateName: String = "НЕТ СНИМКА",
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val isRawDng: Boolean = false,
    val plateLoadSequence: Int = 0,
    val isSpotlightPlacementActive: Boolean = false,
    val activeTab: LabControlTab = LabControlTab.FILTERS,
    val filterApplyMode: FilterApplyMode = FilterApplyMode.WITH_EFFECTS,
    val selectedPresetCategory: PresetCategory = PresetCategory.ALL,
    val selectedLightSubGroup: LightSubGroup = LightSubGroup.TONE,
    val selectedColorSubGroup: ColorSubGroup = ColorSubGroup.BALANCE,
    val selectedEffectTool: EffectToolItem = EffectToolItem.HALATION,
    val selectedLensOpticsGroup: LensOpticsGroup = LensOpticsGroup.LENS,
    val selectedVintageOpticMode: VintageOpticMode = VintageOpticMode.ANAMORPHIC,
    val selectedLabPrintMode: VintageOpticMode = VintageOpticMode.OFFSET_SCREEN,
    val selectedAnalogPrintStyle: AnalogPrintStyle = AnalogPrintStyle.HALFTONE,
    val selectedCrossChemCategory: CrossChemCategory = CrossChemCategory.ALL,
    val selectedCurveChannel: CurveChannel = CurveChannel.MASTER,
    val selectedHslBand: HslColorBand = HslColorBand.RED,
    val activeFilterId: String = "bypass_raw",
    val activePresetId: String = "bypass_raw",
    val favoritePresetIds: Set<String> = emptySet(),
    val archivedPresetIds: Set<String> = emptySet(),
    val lastArchivedPresetId: String? = null,
    val userRecipes: List<FilmPreset> = emptyList(),
    val presetSearchQuery: String = "",
    val isPresetSearchVisible: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val overriddenParams: Set<String> = emptySet(),
    val params: FortnoxParams = FortnoxParams(),
    val customLut: Lut3dData? = null,
    val isExportingLut: Boolean = false,
    val isLoadingImage: Boolean = false,
    val isAnalyzingPerspective: Boolean = false,
    val activeUprightMode: UprightMode? = null,
    val isExporting: Boolean = false,
    val exportQualityPreset: ExportQualityPreset = ExportQualityPreset.JPG_MAX,
    val statusBannerMessage: String? = null,
    val lastSavedParams: FortnoxParams = FortnoxParams(),
    val lastSavedFilterId: String = "bypass_raw",
    val lastSavedPresetId: String = "bypass_raw",
    val lastSavedCustomLutId: String? = null
) {
    internal val focusedLensOpticMode: VintageOpticMode
        get() {
            val modes = VintageOpticMode.modesForLensGroup(selectedLensOpticsGroup)
            return selectedVintageOpticMode.takeIf { it in modes } ?: modes.first()
        }

    internal val focusedLabPrintMode: VintageOpticMode
        get() = selectedLabPrintMode.takeIf { it in VintageOpticMode.unifiedPrintModes }
            ?: VintageOpticMode.OFFSET_SCREEN

    internal fun focusedOpticMode(tool: EffectToolItem): VintageOpticMode? = when (tool) {
        EffectToolItem.VINTAGE_OPTICS -> focusedLensOpticMode
        EffectToolItem.LAB_PRINT -> focusedLabPrintMode
        else -> null
    }

    internal fun isFocusedEffectActive(tool: EffectToolItem): Boolean {
        val mode = focusedOpticMode(tool)
        return if (mode == null) params.isEffectActive(tool) else params.isVintageOpticActive(mode)
    }

    internal val exportBusy: Boolean get() = isExporting || isExportingLut || isLoadingImage

    internal fun withSavedLook(snapshot: FortnoxUiState): FortnoxUiState {
        if (snapshot.plateLoadSequence != plateLoadSequence || snapshot.bitmap !== bitmap) return this
        return copy(
            lastSavedParams = snapshot.params.normalizedForDirtyCheck(),
            lastSavedFilterId = snapshot.activeFilterId,
            lastSavedPresetId = snapshot.activePresetId,
            lastSavedCustomLutId = snapshot.customLut?.id?.takeIf { snapshot.params.customLutIntensity > 0.005f }
        )
    }

    val hasUnsavedChanges: Boolean
        get() {
            if (bitmap == null) return false
            val hasActiveLut = customLut != null && params.customLutIntensity > 0.005f
            val hasEdits = params.disabledEffects.isNotEmpty() || params.hasAnyEffectOrEdit ||
                hasActiveLut ||
                activeFilterId != "bypass_raw" ||
                activePresetId != "bypass_raw"
            if (!hasEdits) return false
            return params.normalizedForDirtyCheck() != lastSavedParams.normalizedForDirtyCheck() ||
                activeFilterId != lastSavedFilterId ||
                activePresetId != lastSavedPresetId ||
                (if (hasActiveLut) customLut?.id else null) != lastSavedCustomLutId
        }

    val effectiveCroppedWidth: Int
        get() {
            val swapped = (params.quarterTurns % 2) != 0
            val baseW = if (swapped) imageHeight else imageWidth
            val cropW = (params.cropRight - params.cropLeft).coerceIn(0.1f, 1.0f)
            return max(0, (baseW * cropW).roundToInt())
        }

    val effectiveCroppedHeight: Int
        get() {
            val swapped = (params.quarterTurns % 2) != 0
            val baseH = if (swapped) imageWidth else imageHeight
            val cropH = (params.cropBottom - params.cropTop).coerceIn(0.1f, 1.0f)
            return max(0, (baseH * cropH).roundToInt())
        }

    val effectiveFramedLayout: FramedCanvasLayout?
        get() {
            if (imageWidth <= 0 || imageHeight <= 0) return null
            val limit = exportQualityPreset.decodeLimit(imageWidth, imageHeight, params)
            val scale = minOf(1f, limit.toFloat() / max(imageWidth, imageHeight))
            return params.exportLayout(
                max(1, (imageWidth * scale).roundToInt()),
                max(1, (imageHeight * scale).roundToInt()),
                exportQualityPreset.maxDimension.takeIf { it > 0 } ?: limit
            )
        }

    val effectiveOutputWidth: Int
        get() = effectiveFramedLayout?.canvasWidth ?: effectiveCroppedWidth

    val effectiveOutputHeight: Int
        get() = effectiveFramedLayout?.canvasHeight ?: effectiveCroppedHeight
}

class FortnoxViewModel : ViewModel() {

    companion object {
        private const val PREFS_NAME = "fortnox_lab_prefs"
        private const val KEY_FAVORITE_PRESETS = "favorite_preset_ids"
        private const val KEY_ARCHIVED_PRESETS = "archived_preset_ids"
        private const val KEY_USER_RECIPES_JSON = "user_recipes_json_v1"
        private const val MAX_UNDO_STEPS = 30
        private val recentIo = Dispatchers.IO.limitedParallelism(1)
        private val draftScope = kotlinx.coroutines.CoroutineScope(recentIo + kotlinx.coroutines.SupervisorJob())
    }

    private val _uiState = MutableStateFlow(FortnoxUiState())
    val uiState: StateFlow<FortnoxUiState> = _uiState.asStateFlow()

    private var bannerDismissJob: Job? = null
    private var loadImageJob: Job? = null
    private var importLutJob: Job? = null
    private var recentRevision = 0L
    private var favoritesInitialized = false

    private val undoStack = ArrayDeque<UndoHistoryEntry>()
    private val redoStack = ArrayDeque<UndoHistoryEntry>()
    private var lastContinuousEditKey: String? = null
    private var lastContinuousEditTimestampMs: Long = 0L
    private data class GeometryEditSession(
        val plateLoadSequence: Int,
        val params: FortnoxParams,
        val uprightMode: UprightMode?,
        val undo: List<UndoHistoryEntry>,
        val redo: List<UndoHistoryEntry>,
        val continuousEditKey: String?,
        val continuousEditTimestampMs: Long
    )

    private var geometryEditSession: GeometryEditSession? = null
    private var perspectiveAnalysisJob: Job? = null


    /**
     * Individually calibrated Film, Cinema & Experimental color stocks (from FortnoxPresetCatalog).
     */
    val presets: List<FilmPreset> = FortnoxPresetCatalog.presets

    private val catalogById = presets.associateBy { it.id }

    private fun findLook(id: String, state: FortnoxUiState): FilmPreset? =
        catalogById[id] ?: state.userRecipes.firstOrNull { it.id == id } ?: DraftLooks.resolve(id)

    private fun restoredPresetId(id: String, recipes: List<FilmPreset>): String =
        if (id == "bypass_raw" || id in catalogById || recipes.any { it.id == id } || DraftLooks.resolve(id) != null) {
            id
        } else {
            "bypass_raw"
        }


    fun notifyUserMessage(message: String, durationMs: Long = 1800L) {
        postTransientBanner(message, durationMs)
    }

    private fun postTransientBanner(
        message: String?,
        durationMs: Long = 1800L,
        preserveUndoArchive: Boolean = false
    ) {
        bannerDismissJob?.cancel()
        _uiState.update { state ->
            state.copy(
                statusBannerMessage = message,
                lastArchivedPresetId = if (preserveUndoArchive) state.lastArchivedPresetId else null
            )
        }
        if (message != null) {
            bannerDismissJob = viewModelScope.launch {
                delay(durationMs)
                _uiState.update { state ->
                    if (state.statusBannerMessage == message) {
                        state.copy(
                            statusBannerMessage = null,
                            lastArchivedPresetId = null
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun FortnoxUiState.snapshot(upright: UprightMode? = activeUprightMode) = UndoHistoryEntry(
        params, filterApplyMode, upright, activeFilterId, activePresetId, overriddenParams, customLut,
        if (activeTab == LabControlTab.EFFECTS) selectedEffectTool.label else activeTab.title
    )

    private fun recordUndoSnapshot(
        continuousKey: String? = null,
        upright: UprightMode? = _uiState.value.activeUprightMode
    ) {
        val now = SystemClock.elapsedRealtime()
        if (continuousKey != null &&
            continuousKey == lastContinuousEditKey &&
            (now - lastContinuousEditTimestampMs) < 550L
        ) {
            lastContinuousEditTimestampMs = now
            return
        }
        lastContinuousEditKey = continuousKey
        lastContinuousEditTimestampMs = now

        val snapshot = _uiState.value.snapshot(upright)
        redoStack.clear()
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
    }

    internal fun history(): EditProject = EditProject(
        undoStack.toList() + _uiState.value.snapshot() + redoStack.reversed(), undoStack.size
    )

    internal fun historyLabels(project: EditProject) = project.steps.indices.map { i ->
        project.label(i) { findLook(it, _uiState.value)?.name }
    }

    internal fun restore(project: EditProject) {
        val entry = project.current
        lastContinuousEditKey = null
        bannerDismissJob?.cancel()
        stopPerspectiveAnalysis()
        undoStack.clear()
        undoStack.addAll(project.steps.take(project.index))
        redoStack.clear()
        redoStack.addAll(project.steps.drop(project.index + 1).asReversed())
        _uiState.update { state ->
            state.copy(
                filterApplyMode = entry.mode,
                activeUprightMode = entry.upright,
                params = entry.params.normalizedForDirtyCheck().copy(
                    isGeometryEditActive = state.params.isGeometryEditActive,
                    zoom = state.params.zoom, panX = state.params.panX, panY = state.params.panY
                ),
                activeFilterId = restoredPresetId(entry.activeFilterId, state.userRecipes),
                activePresetId = restoredPresetId(entry.activePresetId, state.userRecipes),
                overriddenParams = entry.overriddenParams,
                customLut = entry.customLut,
                canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null
            )
        }
    }

    fun jumpToEdit(index: Int) {
        val project = history()
        if (index !in project.steps.indices || index == project.index) return
        restore(project.copy(index = index))
    }

    fun undoLastAction() {
        if (undoStack.isEmpty()) return
        jumpToEdit(undoStack.size - 1)
        postTransientBanner("Действие отменено", 1300L)
    }

    fun redoLastAction() {
        if (redoStack.isEmpty()) return
        jumpToEdit(undoStack.size + 1)
        postTransientBanner("Действие повторено", 1300L)
    }

    private var draftDelay: Job? = null
    private var projectId: String? = null
    private var draftContext: Context? = null
    private var lastQueued: Pair<String, EditProject>? = null

    // Capture on Main and serialize on the same queue as recent-photo changes.
    internal fun flushDraft(context: Context) {
        draftDelay?.cancel()
        val id = projectId ?: return
        val state = _uiState.value
        val session = geometryEditSession
        val project = if (session == null) history() else EditProject(
            session.undo + state.snapshot(session.uprightMode).copy(params = session.params) +
                session.redo.reversed(), session.undo.size
        )
        if (project.steps.size == 1 && !state.hasUnsavedChanges && lastQueued?.first != id) return
        val key = id to project.copy(steps = project.steps.map {
            it.copy(params = it.params.normalizedForDirtyCheck())
        })
        val previous = lastQueued
        if (previous?.first == id && previous.second.sameEdits(key.second)) return
        lastQueued = key
        val app = context.applicationContext
        // Complete a queued write even if finishing the activity clears the ViewModel.
        draftScope.launch {
            try {
                if (_uiState.value.recentPlates.none { it.id == id } && RecentPlatesStore.loadRecent(app).none { it.id == id }) return@launch
                DraftStore.write(app, id, project)
                withContext(Dispatchers.Main) {
                    _uiState.update { s ->
                        if (s.recentPlates.any { it.id == id && it.hasDraft }) s
                        else s.copy(recentPlates = s.recentPlates.map {
                            if (it.id == id) it.copy(hasDraft = true) else it
                        })
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (lastQueued == key) {
                        lastQueued = null
                        postTransientBanner("Не удалось сохранить черновик", 2600L)
                    }
                }
            }
        }
    }

    /**
     * Initializes persisted Favorites & Custom User Recipes on startup.
     */
    fun ensureInitialPlateLoaded(context: Context) {
        if (!favoritesInitialized) {
            favoritesInitialized = true
            try {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val savedFavs = prefs.getStringSet(KEY_FAVORITE_PRESETS, emptySet())?.toSet() ?: emptySet()
                val savedArchived = prefs.getStringSet(KEY_ARCHIVED_PRESETS, emptySet())?.toSet() ?: emptySet()
                val savedRecipesJson = prefs.getString(KEY_USER_RECIPES_JSON, null)
                val loadedRecipes = parseUserRecipesJson(savedRecipesJson)
                val availableIds = (presets + loadedRecipes).mapTo(mutableSetOf()) { it.id } - "bypass_raw"
                _uiState.update {
                    it.copy(
                        favoritePresetIds = savedFavs.intersect(availableIds),
                        archivedPresetIds = savedArchived.intersect(availableIds),
                        userRecipes = loadedRecipes,
                        activeFilterId = restoredPresetId(it.activeFilterId, loadedRecipes),
                        activePresetId = restoredPresetId(it.activePresetId, loadedRecipes),
                        lastSavedFilterId = restoredPresetId(it.lastSavedFilterId, loadedRecipes),
                        lastSavedPresetId = restoredPresetId(it.lastSavedPresetId, loadedRecipes)
                    )
                }
            } catch (_: Exception) {
                // Ignore preference read issues in restricted test environments
            }
            val appCtx = context.applicationContext
            draftContext = appCtx
            val startup = ++recentRevision
            viewModelScope.launch {
                try {
                    val items = withContext(recentIo) {
                        SeriesUndo.recover(appCtx)
                        RecentPlatesStore.loadRecent(appCtx)
                    }
                    if (startup != recentRevision) return@launch
                    _uiState.update { it.copy(recentPlates = items) }
                    if (allowRestore && uiState.value.bitmap == null) {
                        val last = SeriesStore.active(appCtx)
                        items.firstOrNull { it.id == last && it.seriesId != null }?.let { openRecentPlate(appCtx, it) }
                    }
                } catch (_: Exception) {
                    notifyUserMessage("Не удалось восстановить серию")
                }
            }
            viewModelScope.launch {
                var previous: UndoHistoryEntry? = null
                var editingCrop = false
                uiState.collect { state ->
                    val current = state.snapshot().copy(params = state.params.normalizedForDirtyCheck(), section = "")
                    if (current != previous || editingCrop != state.params.isGeometryEditActive) {
                        previous = current
                        editingCrop = state.params.isGeometryEditActive
                        draftDelay?.cancel()
                        if (projectId != null) draftDelay = viewModelScope.launch {
                            delay(700)
                            flushDraft(appCtx)
                        }
                    }
                }
            }
        }
    }

    private fun updateRecent(operation: () -> List<RecentPlateItem>) {
        val revision = ++recentRevision
        viewModelScope.launch {
            val items = withContext(recentIo) { operation() }
            if (revision == recentRevision) _uiState.update { it.copy(recentPlates = items) }
        }
    }

    fun toggleFavoritePreset(presetId: String, context: Context? = null) {
        if (presetId == "bypass_raw") return
        val currentFavs = _uiState.value.favoritePresetIds
        val updated = if (currentFavs.contains(presetId)) {
            currentFavs - presetId
        } else {
            currentFavs + presetId
        }
        val added = updated.contains(presetId)
        _uiState.update { state ->
            val nextCategory = if (!added &&
                state.selectedPresetCategory == PresetCategory.FAVORITES &&
                updated.isEmpty()
            ) {
                PresetCategory.ALL
            } else {
                state.selectedPresetCategory
            }
            state.copy(
                favoritePresetIds = updated,
                selectedPresetCategory = nextCategory
            )
        }
        if (context != null) {
            try {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_FAVORITE_PRESETS, updated)
                    .apply()
            } catch (_: Exception) {
                // Ignore
            }
        }
        val allItems = presets + _uiState.value.userRecipes
        val presetName = allItems.find { it.id == presetId }?.name ?: "Пресет"
        postTransientBanner(
            if (added) "«$presetName» в избранном" else "«$presetName» убран из избранного",
            1400L
        )
    }

    // =========================================================================
    // PRESET ARCHIVE (СКРЫТИЕ И ВОЗВРАТ ПРЕСЕТОВ)
    // =========================================================================

    private fun persistArchivedPresets(archivedIds: Set<String>, context: Context?) {
        if (context == null) return
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_ARCHIVED_PRESETS, archivedIds)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write issues in restricted test environments
        }
    }

    fun archivePreset(presetId: String, context: Context? = null, showUndoBanner: Boolean = true) {
        if (presetId == "bypass_raw") return
        val currentState = _uiState.value
        if (currentState.archivedPresetIds.contains(presetId)) return
        val updatedArchived = currentState.archivedPresetIds + presetId
        _uiState.update { state ->
            val remainingVisibleFavs = (state.userRecipes + presets).count {
                it.id != "bypass_raw" &&
                    state.favoritePresetIds.contains(it.id) &&
                    !updatedArchived.contains(it.id)
            }
            val nextCategory = if (state.selectedPresetCategory == PresetCategory.FAVORITES &&
                remainingVisibleFavs == 0
            ) {
                PresetCategory.ALL
            } else {
                state.selectedPresetCategory
            }
            state.copy(
                archivedPresetIds = updatedArchived,
                lastArchivedPresetId = if (showUndoBanner) presetId else null,
                selectedPresetCategory = nextCategory
            )
        }
        persistArchivedPresets(updatedArchived, context)
        val allItems = presets + _uiState.value.userRecipes
        val presetName = allItems.find { it.id == presetId }?.name ?: "Пресет"
        if (showUndoBanner) {
            postTransientBanner(
                message = "«$presetName» скрыт в архив",
                durationMs = 3400L,
                preserveUndoArchive = true
            )
        }
    }

    fun restorePreset(presetId: String, context: Context? = null, showBanner: Boolean = true) {
        val currentState = _uiState.value
        if (!currentState.archivedPresetIds.contains(presetId)) return
        val updatedArchived = currentState.archivedPresetIds - presetId
        _uiState.update { state ->
            state.copy(
                archivedPresetIds = updatedArchived,
                lastArchivedPresetId = if (state.lastArchivedPresetId == presetId) null else state.lastArchivedPresetId
            )
        }
        persistArchivedPresets(updatedArchived, context)
        if (showBanner) {
            val allItems = presets + _uiState.value.userRecipes
            val presetName = allItems.find { it.id == presetId }?.name ?: "Пресет"
            postTransientBanner("«$presetName» возвращён из архива", 1500L)
        }
    }

    fun toggleArchivePreset(presetId: String, context: Context? = null) {
        if (presetId == "bypass_raw") return
        if (_uiState.value.archivedPresetIds.contains(presetId)) {
            restorePreset(presetId, context, showBanner = false)
        } else {
            archivePreset(presetId, context, showUndoBanner = false)
        }
    }

    fun undoLastArchive(context: Context? = null) {
        val presetId = _uiState.value.lastArchivedPresetId ?: return
        restorePreset(presetId, context, showBanner = true)
    }

    fun restoreAllArchivedPresets(context: Context? = null) {
        val count = _uiState.value.archivedPresetIds.size
        if (count == 0) return
        _uiState.update { state ->
            state.copy(
                archivedPresetIds = emptySet(),
                lastArchivedPresetId = null
            )
        }
        persistArchivedPresets(emptySet(), context)
        postTransientBanner("Возвращено пресетов: $count", 1700L)
    }

    fun archivedPresetsFor(state: FortnoxUiState = _uiState.value): List<FilmPreset> {
        if (state.archivedPresetIds.isEmpty()) return emptyList()
        return (state.userRecipes + presets).filter {
            it.id != "bypass_raw" && state.archivedPresetIds.contains(it.id)
        }
    }

    fun visibleFavoritesCount(state: FortnoxUiState = _uiState.value): Int {
        if (state.favoritePresetIds.isEmpty()) return 0
        return (state.userRecipes + presets).count {
            it.id != "bypass_raw" &&
                state.favoritePresetIds.contains(it.id) &&
                !state.archivedPresetIds.contains(it.id)
        }
    }

    fun visibleUserRecipesCount(state: FortnoxUiState = _uiState.value): Int {
        if (state.userRecipes.isEmpty()) return 0
        return state.userRecipes.count { !state.archivedPresetIds.contains(it.id) }
    }

    // =========================================================================
    // USER RECIPES ("МОИ РЕЦЕПТЫ") & BATCH COPY/PASTE GRADE
    // =========================================================================

    private fun computeUserRecipeSubtitles(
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

    fun saveCurrentAsUserRecipe(customName: String, context: Context? = null) {
        val currentState = _uiState.value
        val existingCount = currentState.userRecipes.size
        val trimmedName = customName.trim().ifEmpty { "Пресет #${existingCount + 1}" }
        val recipeId = "user_recipe_${java.util.UUID.randomUUID()}"
        val stockCode = "R${(existingCount + 1).coerceAtMost(99)}"
        val accentPalette = listOf(0xFFFF9F0A, 0xFF00E5FF, 0xFFFF375F, 0xFF32D74B, 0xFFBF5AF2)
        val accentHex = accentPalette[existingCount % accentPalette.size]

        val savedParams = currentState.params.forRendering().copy(
            isGeometryEditActive = false,
            isSplitEnabled = false,
            diagnosticMode = 0,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            straightenDegrees = 0f,
            verticalPerspective = 0f,
            horizontalPerspective = 0f,
            quarterTurns = 0,
            flipHorizontal = false,
            flipVertical = false,
            cropLeft = 0f,
            cropTop = 0f,
            cropRight = 1f,
            cropBottom = 1f,
            cropAspectPreset = CropAspectPreset.FREE,
            isCropAspectInverted = false
        )

        val (sub, filterSub) = computeUserRecipeSubtitles(
            params = savedParams,
            activeFilterId = currentState.activeFilterId,
            activePresetId = currentState.activePresetId
        )

        val newRecipe = FilmPreset(
            id = recipeId,
            name = trimmedName,
            subtitle = sub,
            filterSubtitle = filterSub,
            stockCode = stockCode,
            category = PresetCategory.RECIPES,
            accentHex = accentHex,
            params = savedParams,
            isUserRecipe = true
        )

        val updatedList = listOf(newRecipe) + currentState.userRecipes
        _uiState.update {
            it.copy(
                userRecipes = updatedList,
                activePresetId = recipeId,
                activeFilterId = recipeId,
                selectedPresetCategory = PresetCategory.RECIPES,
                overriddenParams = emptySet()
            )
        }
        persistUserRecipes(updatedList, context)
        postTransientBanner("Пресет «$trimmedName» сохранён", 1600L)
    }

    fun renameUserRecipe(recipeId: String, newName: String, context: Context? = null) {
        val currentRecipes = _uiState.value.userRecipes
        val target = currentRecipes.find { it.id == recipeId } ?: return
        val trimmed = newName.trim().ifEmpty { target.name }
        val updatedList = currentRecipes.map { recipe ->
            if (recipe.id == recipeId) recipe.copy(name = trimmed) else recipe
        }
        _uiState.update { it.copy(userRecipes = updatedList) }
        persistUserRecipes(updatedList, context)
        postTransientBanner("Пресет переименован в «$trimmed»", 1500L)
    }

    fun updateUserRecipe(recipeId: String, context: Context? = null) {
        val currentState = _uiState.value
        val target = currentState.userRecipes.find { it.id == recipeId } ?: return
        val updatedParams = currentState.params.forRendering().copy(
            isGeometryEditActive = false,
            isSplitEnabled = false,
            diagnosticMode = 0,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            straightenDegrees = 0f,
            verticalPerspective = 0f,
            horizontalPerspective = 0f,
            quarterTurns = 0,
            flipHorizontal = false,
            flipVertical = false,
            cropLeft = 0f,
            cropTop = 0f,
            cropRight = 1f,
            cropBottom = 1f,
            cropAspectPreset = CropAspectPreset.FREE,
            isCropAspectInverted = false
        )
        val (sub, filterSub) = computeUserRecipeSubtitles(
            params = updatedParams,
            activeFilterId = currentState.activeFilterId,
            activePresetId = currentState.activePresetId
        )
        val updatedList = currentState.userRecipes.map { recipe ->
            if (recipe.id == recipeId) {
                recipe.copy(
                    params = updatedParams,
                    subtitle = sub,
                    filterSubtitle = filterSub
                )
            } else {
                recipe
            }
        }
        _uiState.update { state ->
            state.copy(
                userRecipes = updatedList,
                activePresetId = recipeId,
                activeFilterId = recipeId,
                overriddenParams = emptySet()
            )
        }
        persistUserRecipes(updatedList, context)
        postTransientBanner("Пресет «${target.name}» обновлён", 1500L)
    }

    fun deleteUserRecipe(recipeId: String, context: Context? = null) {
        val currentState = _uiState.value
        val updatedList = currentState.userRecipes.filterNot { it.id == recipeId }
        val updatedFavs = currentState.favoritePresetIds - recipeId
        val updatedArchived = currentState.archivedPresetIds - recipeId
        val favsChanged = updatedFavs.size != currentState.favoritePresetIds.size
        val archivedChanged = updatedArchived.size != currentState.archivedPresetIds.size
        _uiState.update { state ->
            val nextCategory = if (favsChanged &&
                state.selectedPresetCategory == PresetCategory.FAVORITES &&
                updatedFavs.none { !updatedArchived.contains(it) }
            ) {
                PresetCategory.ALL
            } else {
                state.selectedPresetCategory
            }
            state.copy(
                userRecipes = updatedList,
                favoritePresetIds = updatedFavs,
                archivedPresetIds = updatedArchived,
                lastArchivedPresetId = if (state.lastArchivedPresetId == recipeId) null else state.lastArchivedPresetId,
                selectedPresetCategory = nextCategory,
                activeFilterId = if (state.activeFilterId == recipeId) "bypass_raw" else state.activeFilterId,
                activePresetId = if (state.activePresetId == recipeId) "bypass_raw" else state.activePresetId
            )
        }
        persistUserRecipes(updatedList, context)
        if (favsChanged && context != null) {
            try {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_FAVORITE_PRESETS, updatedFavs)
                    .apply()
            } catch (_: Exception) {
                // Ignore
            }
        }
        if (archivedChanged) {
            persistArchivedPresets(updatedArchived, context)
        }
        postTransientBanner("Пресет удалён", 1300L)
    }

    private fun persistUserRecipes(recipes: List<FilmPreset>, context: Context?) {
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
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_USER_RECIPES_JSON, arr.toString())
                .apply()
        } catch (_: Exception) {
            // Ignore serialization issues
        }
    }

    private fun parseUserRecipesJson(rawJson: String?): List<FilmPreset> {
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

    private val _series = MutableStateFlow(SeriesSession())
    internal val series = _series.asStateFlow()
    private val decodeLock = kotlinx.coroutines.sync.Mutex()
    private var allowRestore = true

    internal fun selectFrames(ids: Set<String>) {
        _series.update { it.copy(selected = ids) }
    }

    internal fun foldStrip() = _series.update { it.copy(folded = !it.folded) }
    internal fun dismissResult() = _series.update { it.copy(result = null, message = null) }
    internal fun stopBatch() = _series.update { it.copy(stopping = true) }

    private fun seriesOperation(label: String, total: Int, work: suspend () -> Unit) {
        if (series.value.busy || uiState.value.exportBusy || total == 0) return
        _series.update { it.copy(progress = SeriesProgress(label, 0, total), stopping = false, message = null) }
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _series.update { it.copy(message = "Не удалось завершить операцию. Проверьте доступ к файлам и свободное место.") }
            } catch (_: OutOfMemoryError) {
                _series.update { it.copy(message = "Недостаточно памяти. Повторите с меньшим числом кадров.") }
            } finally {
                _series.update { it.copy(progress = null, stopping = false) }
            }
        }
    }

    private fun report(done: Int) {
        _series.update { it.copy(progress = it.progress?.copy(done = done)) }
    }

    internal fun importPhotos(context: Context, input: List<Uri>) {
        val app = context.applicationContext
        val uris = input.distinct()
        if (uris.isEmpty() || series.value.busy) return
        if (uris.size == 1) return loadFromUri(app, uris.first())
        allowRestore = false
        flushDraft(app)
        seriesOperation("Импорт", uris.size) {
            val id = java.util.UUID.randomUUID().toString()
            val frames = mutableListOf<RecentPlateItem>()
            val failed = mutableListOf<String>()
            val revision = ++recentRevision
            val items = withContext(Dispatchers.IO) {
                var committed = false
                try {
                    for ((i, uri) in uris.withIndex()) {
                        if (series.value.stopping) break
                        try {
                            frames.add(SeriesStore.prepare(app, uri, id))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            failed.add(uri.lastPathSegment ?: "#${i + 1}")
                        }
                        report(i + 1)
                    }
                    if (frames.isEmpty() || series.value.stopping) null else withContext(recentIo) {
                        RecentPlatesStore.addSeries(app, frames).also { committed = true }
                    }
                } finally {
                    if (!committed) frames.forEach {
                        java.io.File(it.thumbPath).delete()
                        it.cachedPlatePath?.let { path -> java.io.File(path).delete() }
                    }
                }
            }
            if (items != null && revision == recentRevision) {
                _uiState.update { it.copy(recentPlates = items) }
                _series.update { it.copy(progress = null) }
                openRecentPlate(app, frames.first())
            }
            if (failed.isNotEmpty() && !series.value.stopping) _series.update {
                it.copy(message = "Не открыто файлов · ${failed.size}\n" + failed.take(5).joinToString("\n"))
            }
        }
    }

    internal fun syncFrames(context: Context, ids: Set<String>, groups: Set<TransferGroup>) {
        val session = series.value
        val key = session.series ?: return
        val targets = session.frames.map { it.id }.filter { it != projectId && it in ids }
        if (groups.isEmpty() || session.active != projectId || geometryEditSession != null) return
        val app = context.applicationContext
        val reference = uiState.value.snapshot()
        flushDraft(app)
        seriesOperation("Синхронизация", targets.size) {
            val count = withContext(recentIo) {
                SeriesUndo.sync(app, key, targets, reference, groups, ::report)
            }
            _series.update { it.copy(canUndo = count > 0 || it.canUndo) }
            updateRecent { RecentPlatesStore.loadRecent(app) }
            postTransientBanner(if (count > 0) "Обновлено кадров · $count" else "Правки уже совпадают", 2200)
        }
    }

    internal fun undoSync(context: Context) {
        val key = series.value.series ?: return
        if (geometryEditSession != null) return
        val app = context.applicationContext
        flushDraft(app)
        seriesOperation("Отмена синхронизации", 1) {
            val changed = withContext(recentIo) { SeriesUndo.undo(app, key) }
            val id = projectId
            if (id != null && id in changed) {
                val project = withContext(recentIo) { DraftStore.read(app, id) ?: blankProject() }
                restore(project)
                lastQueued = id to project
            }
            _series.update { it.copy(canUndo = false, message =
                "Восстановлено кадров · ${changed.size}. Кадры с последующими правками сохранены.") }
            updateRecent { RecentPlatesStore.loadRecent(app) }
        }
    }

    internal fun exportSeries(context: Context, ids: Set<String>, quality: ExportQualityPreset) {
        if (geometryEditSession != null) return
        val app = context.applicationContext
        val frames = series.value.frames.filter { it.id in ids }.associateBy { it.id }
        val retry = series.value.result
        val active = projectId
        val current = uiState.value.snapshot()
        flushDraft(app)
        seriesOperation("Экспорт", frames.size) {
            val result = runBatch(frames.keys.toList(), quality, { series.value.stopping }, ::report) { id ->
                val item = frames.getValue(id)
                val entry = if (id == active) current else withContext(recentIo) {
                    DraftStore.read(app, id)?.current ?: blankProject().current
                }
                val uri = withContext(Dispatchers.IO) { RecentPlatesStore.cachedUri(app, item) } ?: return@runBatch false
                val plate = ImageIoManager.decodeFromUri(app, uri) ?: return@runBatch false
                try {
                    val snapshot = FortnoxUiState(
                        sourceUri = uri, imageWidth = plate.originalWidth, imageHeight = plate.originalHeight,
                        params = entry.params.normalizedForDirtyCheck(), customLut = entry.customLut,
                        exportQualityPreset = quality
                    )
                    withContext(Dispatchers.Default) { renderAndSave(app, snapshot, plate.bitmap) != null }
                } finally {
                    plate.bitmap.recycle()
                }
            }
            val combined = if (retry == null) result else result.copy(
                saved = retry.saved + result.saved,
                failed = retry.failed.filterNot { it in ids } + result.failed,
                remaining = retry.remaining.filterNot { it in ids } + result.remaining
            )
            _series.update { it.copy(result = combined) }
        }
    }

    fun loadFromUri(context: Context, uri: Uri) = loadPhoto(context.applicationContext, uri)

    fun openRecentPlate(context: Context, item: RecentPlateItem) =
        loadPhoto(context.applicationContext, item.sourceUriString?.let { Uri.parse(it) }, item)

    private fun loadPhoto(context: Context, original: Uri?, recent: RecentPlateItem? = null) {
        if (series.value.busy) return
        if (recent?.seriesId != null && recent.id == projectId) {
            loadImageJob?.cancel()
            _uiState.update { it.copy(isLoadingImage = false) }
            return
        }
        allowRestore = false
        flushDraft(context)
        loadImageJob?.cancel()
        loadImageJob = viewModelScope.launch {
            bannerDismissJob?.cancel()
            _uiState.update {
                it.copy(
                    isLoadingImage = true,
                    statusBannerMessage = null
                )
            }
            try {
                // Probe by decoding once. A newer selection cancels both the original and cache lookup.
                val source = decodeLock.withLock {
                    original?.let { uri ->
                        ImageIoManager.decodeFromUri(context, uri)?.let { uri to it }
                    } ?: recent?.let { item ->
                        val cached = withContext(Dispatchers.IO) { RecentPlatesStore.cachedUri(context, item) }
                        cached?.let { uri -> ImageIoManager.decodeFromUri(context, uri)?.let { uri to it } }
                    }
                }
                if (source != null) {
                    val (uri, decoded) = source
                    val label = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?.uppercase(Locale.US)
                        ?: "КАДР ГАЛЕРЕИ"
                    val known = recent ?: withContext(recentIo) {
                        RecentPlatesStore.loadRecent(context).firstOrNull { it.sourceUriString == uri.toString() }
                    }
                    val id = known?.id ?: "plate_${java.util.UUID.randomUUID()}"
                    val draft = withContext(recentIo) { DraftStore.read(context, id) }
                    val seriesId = known?.seriesId
                    val undoAvailable = seriesId != null && withContext(recentIo) { SeriesUndo.available(context, seriesId) }
                    // Commit edits made while the asynchronous decode was pending.
                    flushDraft(context)
                    applyDecodedPlate(decoded, known?.displayName ?: label, uri)
                    projectId = id
                    if (draft != null) {
                        restore(draft)
                        lastQueued = id to draft
                        if (seriesId == null) postTransientBanner("Черновик восстановлен", 1600L)
                    }
                    SeriesStore.remember(context, id.takeIf { seriesId != null })
                    if (seriesId != null) {
                        val frames = if (series.value.series == seriesId) series.value.frames
                            else uiState.value.recentPlates.filter { it.seriesId == seriesId }
                        _series.update {
                            val session = if (it.series == seriesId) it else SeriesSession(message = it.message)
                            session.copy(frames = frames, active = id, canUndo = undoAvailable)
                        }
                        return@launch
                    }
                    _series.value = SeriesSession()
                    val revision = ++recentRevision
                    val app = context.applicationContext
                    draftScope.launch {
                        val items = RecentPlatesStore.recordRecent(
                            app, uri, decoded.bitmap, label, decoded.originalWidth, decoded.originalHeight,
                            reopenedId = id
                        )
                        withContext(Dispatchers.Main) {
                            if (revision == recentRevision) {
                                _uiState.update { it.copy(recentPlates = items) }
                                if (items.none { it.id == id } && projectId == id) {
                                    projectId = null
                                    postTransientBanner("Не удалось сохранить рабочую копию", 2600L)
                                }
                            }
                        }
                    }
                } else {
                    _uiState.update { it.copy(isLoadingImage = false) }
                    if (recent == null) {
                        postTransientBanner("Не удалось открыть выбранный файл", 2200L)
                    } else {
                        postTransientBanner("Файл больше недоступен", 2000L)
                        updateRecent { RecentPlatesStore.loadRecent(context) }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingImage = false) }
                postTransientBanner("Не удалось открыть выбранный файл", 2200L)
            }
        }
    }

    fun clearRecentPlates(context: Context) {
        if (series.value.busy || uiState.value.exportBusy) return
        allowRestore = false
        _series.value = SeriesSession()
        val appCtx = context.applicationContext
        projectId = null
        lastQueued = null
        draftDelay?.cancel()
        _uiState.update { it.copy(recentPlates = emptyList()) }
        recentRevision++
        draftScope.launch { RecentPlatesStore.clearAll(appCtx) }
        postTransientBanner("История открытых фото очищена", 1400L)
    }

    /**
     * Loads a photograph into the darkroom with 100% clean neutral parameters (ZERO automatic effects).
     */
    fun setDecodedPlate(bitmap: Bitmap, plateName: String, isRawDng: Boolean = false) {
        allowRestore = false
        _series.value = SeriesSession()
        loadImageJob?.cancel()
        applyDecodedPlate(ImageIoManager.DecodedPlate(bitmap, bitmap.width, bitmap.height, isRawDng), plateName)
    }

    private fun applyDecodedPlate(
        decoded: ImageIoManager.DecodedPlate,
        label: String,
        sourceUri: Uri? = null
    ) {
        projectId = null
        lastQueued = null
        draftDelay?.cancel()
        bannerDismissJob?.cancel()
        importLutJob?.cancel()
        geometryEditSession = null
        val analysisJob = perspectiveAnalysisJob
        perspectiveAnalysisJob = null
        analysisJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        lastContinuousEditKey = null
        _uiState.update { state ->
            state.copy(
                bitmap = decoded.bitmap,
                sourceUri = sourceUri,
                plateName = label,
                imageWidth = decoded.originalWidth,
                imageHeight = decoded.originalHeight,
                isRawDng = decoded.isRawDng,
                plateLoadSequence = state.plateLoadSequence + 1,
                lastArchivedPresetId = null,
                isSpotlightPlacementActive = false,
                activeUprightMode = null,
                isAnalyzingPerspective = false,
                isLoadingImage = false,
                statusBannerMessage = null,
                activeFilterId = "bypass_raw",
                activePresetId = "bypass_raw",
                canUndo = false,
                canRedo = false,
                overriddenParams = emptySet(),
                lastSavedParams = FortnoxParams(),
                lastSavedFilterId = "bypass_raw",
                lastSavedPresetId = "bypass_raw",
                lastSavedCustomLutId = null,
                customLut = null,
                params = FortnoxParams(
                    isGeometryEditActive = false
                )
            )
        }
        if (decoded.isRawDng) {
            postTransientBanner("Цифровой негатив открыт", 1800L)
        }
    }

    // Tab & Sub-navigation
    fun selectTab(tab: LabControlTab) {
        bannerDismissJob?.cancel()
        _uiState.update { state ->
            val leavingGeometry = state.activeTab == LabControlTab.GEOMETRY && tab != LabControlTab.GEOMETRY
            val leavingFiltersWithEmptySearch = state.activeTab == LabControlTab.FILTERS &&
                tab != LabControlTab.FILTERS &&
                state.presetSearchQuery.isBlank()
            state.copy(
                activeTab = tab,
                isSpotlightPlacementActive = false,
                isPresetSearchVisible = if (leavingFiltersWithEmptySearch) false else state.isPresetSearchVisible,
                statusBannerMessage = null,
                params = state.params.copy(
                    diagnosticMode = if (tab != LabControlTab.EFFECTS) 0 else state.params.diagnosticMode,
                    isGeometryEditActive = !leavingGeometry && state.params.isGeometryEditActive
                )
            )
        }
    }

    fun selectPresetCategory(category: PresetCategory) {
        _uiState.update { it.copy(selectedPresetCategory = category) }
    }

    fun togglePresetSearch() {
        _uiState.update { state ->
            val nextVisible = !state.isPresetSearchVisible
            state.copy(
                isPresetSearchVisible = nextVisible,
                presetSearchQuery = if (!nextVisible) "" else state.presetSearchQuery
            )
        }
    }

    fun updatePresetSearchQuery(query: String) {
        _uiState.update { it.copy(presetSearchQuery = query) }
    }

    fun selectLightSubGroup(group: LightSubGroup) {
        _uiState.update { state ->
            state.copy(
                selectedLightSubGroup = group,
                isSpotlightPlacementActive = if (group != LightSubGroup.SPOTLIGHT) false else state.isSpotlightPlacementActive
            )
        }
    }

    fun selectColorSubGroup(group: ColorSubGroup) {
        _uiState.update { it.copy(selectedColorSubGroup = group) }
    }

    /**
     * Выбор эффекта на плоской панели «Эффекты».
     * Повторное нажатие отключает выбранный эффект или текущий режим оптики/печати.
     */
    fun selectEffectTool(tool: EffectToolItem) {
        val state = _uiState.value
        if (state.selectedEffectTool == tool && state.isFocusedEffectActive(tool)) {
            resetFocusedEffect()
            return
        }
        _uiState.update { cur ->
            cur.copy(
                selectedEffectTool = tool,
                params = cur.params.copy(
                    diagnosticMode = when (tool) {
                        EffectToolItem.HALATION -> cur.params.diagnosticMode.takeIf { it == 1 } ?: 0
                        EffectToolItem.BLOOM -> cur.params.diagnosticMode.takeIf { it == 2 } ?: 0
                        else -> 0
                    }
                )
            )
        }
    }

    fun selectLensOpticsGroup(group: LensOpticsGroup) {
        val state = _uiState.value
        val modesInGroup = VintageOpticMode.modesForLensGroup(group)
        val nextMode = if (state.selectedVintageOpticMode in modesInGroup) {
            state.selectedVintageOpticMode
        } else {
            modesInGroup.firstOrNull { state.params.isVintageOpticActive(it) } ?: modesInGroup.first()
        }
        _uiState.update {
            it.copy(
                selectedLensOpticsGroup = group,
                selectedVintageOpticMode = nextMode
            )
        }
    }

    fun selectVintageOpticMode(mode: VintageOpticMode) {
        val state = _uiState.value
        val currentSelected = if (mode.isLabPrint) state.selectedLabPrintMode else state.selectedVintageOpticMode
        if (currentSelected == mode && state.params.isVintageOpticActive(mode)) {
            resetVintageOpticMode(mode)
            return
        }
        _uiState.update {
            if (mode.isLabPrint) {
                val syncedAnalogStyle = when (mode) {
                    VintageOpticMode.OFFSET_SCREEN -> AnalogPrintStyle.HALFTONE
                    VintageOpticMode.ZINE_COPY -> AnalogPrintStyle.ZINE_COPY
                    else -> it.selectedAnalogPrintStyle
                }
                it.copy(
                    selectedLabPrintMode = mode,
                    selectedAnalogPrintStyle = syncedAnalogStyle
                )
            } else {
                it.copy(
                    selectedLensOpticsGroup = mode.lensGroup ?: it.selectedLensOpticsGroup,
                    selectedVintageOpticMode = mode
                )
            }
        }
    }

    fun selectCrossChemCategory(category: CrossChemCategory) {
        _uiState.update { it.copy(selectedCrossChemCategory = category) }
    }

    fun resetChemistry() {
        updateOpticalParams(
            continuousKey = null,
            "filmChemistry", "channelShiftIntensity", "devContrastBoost", "devColorSeparation"
        ) {
            copy(
                filmChemistry = 0.0f,
                channelShiftIntensity = 0.0f,
                devContrastBoost = 0.0f,
                devColorSeparation = 0.0f
            )
        }
        postTransientBanner("Кросс-процесс выключен", 1200L)
    }

    fun resetVintageOpticMode(mode: VintageOpticMode) {
        val overrideKeys = when (mode) {
            VintageOpticMode.FISHEYE -> arrayOf("fisheyeOptics")
            VintageOpticMode.ANAMORPHIC -> arrayOf("anamorphicStreak")
            VintageOpticMode.CHROMATIC -> arrayOf("chromaticAberration")
            VintageOpticMode.SHUTTER_TRAIL -> arrayOf("shutterTrail")
            VintageOpticMode.FROSTED_GLASS -> arrayOf("frostedGlass", "frostedGlassPattern", "frostedGlassScale", "frostedGlassAngle")
            VintageOpticMode.SILK_NET -> arrayOf("silkNetIntensity", "silkNetGrid", "silkNetWarmth")
            VintageOpticMode.CCD_FLASH -> arrayOf("ccdFlashIntensity", "ccdVerticalSmear", "ccdFlashTone", "flashFalloff")
            VintageOpticMode.SPECTRAL_FRINGE -> arrayOf("spectralFringeIntensity", "spectralFringeAngle", "spectralFringeSpread")
            VintageOpticMode.VASELINE_GLOW -> arrayOf("softFocusDiffusion", "vaselineVeil")
            VintageOpticMode.PRISM_EDGE -> arrayOf("prismEdgeSmear", "prismEdgeAngle", "prismEdgeWidth")
            VintageOpticMode.FRACTAL_ECHO -> arrayOf("fractalEcho", "fractalEchoSpread")
            VintageOpticMode.SPLIT_PRISM -> arrayOf("splitPrism", "splitPrismAngle")
            VintageOpticMode.HALO_PRISM -> arrayOf("haloPrism", "haloPrismCenter")
            VintageOpticMode.SPECTRAL_PRISM -> arrayOf("spectralPrism", "spectralPrismAngle")
            VintageOpticMode.DREAMCORE_PRISM -> arrayOf("dreamcorePrismIntensity", "dreamcorePrismAngle", "dreamcoreAuraIntensity", "dreamcoreAuraStyle")
            VintageOpticMode.ICM_SHUTTER -> arrayOf("icmShutterBlur", "icmShutterAngle")
            VintageOpticMode.RADIAL_ZOOM -> arrayOf("lomoAstigmatism")
            VintageOpticMode.HELIOS_SWIRL -> arrayOf("heliosSwirl")
            VintageOpticMode.TELECINE_PRINT -> arrayOf("telecineTexture")
            VintageOpticMode.OFFSET_SCREEN -> arrayOf("offsetPrintScreen", "risoMisregistration")
            VintageOpticMode.ZINE_COPY -> arrayOf("zineCopyPrint", "zineColorMode")
            VintageOpticMode.EDGE_CORONA -> arrayOf("edgeGlowIntensity", "edgeGlowStyle")
            VintageOpticMode.RETRO_PIXEL -> arrayOf("retroPixelIntensity", "retroPixelScale", "retroPixelDither", "retroPixelPalette")
            VintageOpticMode.CRT_MONITOR -> arrayOf("crtIntensity", "crtPitch", "crtGlow", "crtStyle")
            VintageOpticMode.Y2K_LCD -> arrayOf("y2kLcdIntensity", "y2kLcdScale", "y2kLcdGlare", "y2kLcdStyle")
            VintageOpticMode.RISOGRAPH -> arrayOf("risographPrint", "risographPalette")
            VintageOpticMode.BLEACH_BYPASS -> arrayOf("bleachBypass")
            VintageOpticMode.SABATTIER -> arrayOf("sabattierSolarize")
            VintageOpticMode.PLATINUM -> arrayOf("platinumPrint")
            VintageOpticMode.AUTOCHROME -> arrayOf("autochromeStarch")
            VintageOpticMode.COLLODION -> arrayOf("collodionPlate")
            VintageOpticMode.DYE_TRANSFER -> arrayOf("dyeTransfer")
            VintageOpticMode.STEP_GHOST -> arrayOf("stepPrintGhost")
            VintageOpticMode.GLASS_STREAK -> arrayOf("verticalGlassStreak")
            VintageOpticMode.CAUSTIC -> arrayOf("causticGlint")
            VintageOpticMode.PLUME -> arrayOf("verticalPrismFlare")
            VintageOpticMode.CONTACT_PRINT -> arrayOf("lithoPrint", "lithoToneMode")
        }
        updateOpticalParams(continuousKey = null, *overrideKeys) {
            withoutOptic(mode)
        }
        postTransientBanner("Сброшено · ${mode.label}", 1100L)
    }

    internal fun resetFocusedEffect() {
        val state = _uiState.value
        val tool = state.selectedEffectTool
        if (!state.isFocusedEffectActive(tool)) return
        val mode = state.focusedOpticMode(tool)
        if (mode == null) resetSingleEffect(tool) else resetVintageOpticMode(mode)
    }

    /**
     * Resets a single effect in the Effect Stack without touching any other active effects.
     */
    fun toggleAppliedEffect(tool: EffectToolItem) {
        updateOpticalParams {
            val enable = !isEffectEnabled(tool)
            copy(
                disabledEffects = if (enable) disabledEffects - tool else disabledEffects + tool,
                bypassHalation = bypassHalation && !(enable && tool == EffectToolItem.HALATION),
                bypassBloom = bypassBloom && !(enable && tool == EffectToolItem.BLOOM),
                bypassGrain = bypassGrain && !(enable && tool == EffectToolItem.GRAIN),
                bypassVignette = bypassVignette && !(enable && tool == EffectToolItem.VIGNETTE)
            )
        }
    }

    fun resetSingleEffect(tool: EffectToolItem) {
        val keys = when (tool) {
            EffectToolItem.GLASS -> arrayOf(
                "frostedGlass", "frostedGlassPattern", "frostedGlassScale", "frostedGlassAngle",
                "rainyGlassIntensity", "rainyGlassCenter", "rainyGlassGlow", "rainyGlassTone",
                "liquidChromeIntensity", "liquidChromeScale", "liquidChromeMetal", "liquidChromeStyle"
            )
            EffectToolItem.HALATION -> arrayOf(
                "halationThreshold", "halationRadius", "halationIntensity", "halationWarmth",
                "halationBackgroundGain", "halationSmoothness", "halationBlueCompensation", "halationColorMode",
                "auraHaloIntensity", "auraHaloRadius", "auraHaloSoftness", "auraHaloPalette"
            )
            EffectToolItem.BLOOM -> arrayOf(
                "bloomThreshold", "bloomRadius", "bloomIntensity", "bloomDetails", "bloomSaveLights",
                "dreamMist", "bloomGlowMode", "gelFloodIntensity", "gelFloodAngle", "gelFloodPalette",
                "gelFloodSoftness", "gelFloodBalance", "mistScatter", "gelOffset", "ortonSpillIntensity", "ortonSpillTone"
            )
            EffectToolItem.PORCELAIN_GLOSS -> arrayOf(
                "porcelainGloss", "porcelainTint",
                "hologramIntensity", "hologramSpectrum", "hologramReach", "hologramPalette"
            )
            EffectToolItem.STARBURST -> arrayOf(
                "starburst", "starburstRays", "starburstLength",
                "starburstAngle", "starburstThreshold", "starburstColorMode",
                "starDiffIntensity", "starDiffRays", "starDiffLength", "starDiffAngle", "starDiffThreshold",
                "starDiffShape", "starDiffDispersion", "starDiffSoftness", "pointIsolation", "starDiffTone"
            )
            EffectToolItem.SPECTRAL_MASKS -> arrayOf("bandA", "bandB")
            EffectToolItem.FLUORESCENCE -> arrayOf("fluorescence")
            EffectToolItem.CURVE,
        EffectToolItem.INFRARED,
        EffectToolItem.PALETTE,
        EffectToolItem.INTERFERENCE,
        EffectToolItem.TRAIL,
        EffectToolItem.ASTIGMATISM,
        EffectToolItem.GRADIENT, EffectToolItem.GLOW -> arrayOf(tool.lab!!.key)
            EffectToolItem.CHEMICAL_BATH -> arrayOf("chemicalBath")
            EffectToolItem.LIGHT_LEAK -> arrayOf(
                "filmLeakIntensity", "filmLeakPalette", "filmLeakAngle", "filmLeakSoftness"
            )
            EffectToolItem.GRAIN -> arrayOf(
                "grainAmount", "grainSize", "grainResolution",
                "grainShadows", "grainMidtones", "grainHighlights", "grainRoughness", "grainChroma", "emulsionTraces"
            )
            EffectToolItem.VINTAGE_OPTICS -> arrayOf(
                "anamorphicStreak", "chromaticAberration", "shutterTrail", "lomoAstigmatism", "heliosSwirl",
                "stepPrintGhost", "verticalGlassStreak", "causticGlint",
                "silkNetIntensity", "silkNetGrid", "silkNetWarmth",
                "ccdFlashIntensity", "ccdVerticalSmear", "ccdFlashTone", "flashFalloff",
                "spectralFringeIntensity", "spectralFringeAngle", "spectralFringeSpread",
                "softFocusDiffusion", "vaselineVeil",
                "prismEdgeSmear", "prismEdgeAngle", "prismEdgeWidth",
                "fractalEcho", "fractalEchoSpread", "icmShutterBlur", "icmShutterAngle",
                "splitPrism", "splitPrismAngle", "haloPrism", "haloPrismCenter", "spectralPrism", "spectralPrismAngle",
                "dreamcorePrismIntensity", "dreamcorePrismAngle", "dreamcoreAuraIntensity", "dreamcoreAuraStyle",
                "fisheyeOptics"
            )
            EffectToolItem.VHS_TAPE -> arrayOf(
                "vhsChromaSmear", "vhsLumaSharpen", "vhsChromaNoise", "vhsLineJitter", "vhsTapeFloor", "vhsFloorTint"
            )
            EffectToolItem.LAB_PRINT -> arrayOf(
                "telecineTexture", "offsetPrintScreen", "edgeGlowIntensity", "edgeGlowStyle",
                "verticalPrismFlare",
                "risographPrint", "risographPalette", "risoMisregistration", "zineCopyPrint", "zineColorMode",
                "lithoPrint", "lithoToneMode", "printScale", "printShiftContrast",
                "retroPixelIntensity", "retroPixelScale", "retroPixelDither", "retroPixelPalette",
                "crtIntensity", "crtPitch", "crtGlow", "crtStyle",
                "y2kLcdIntensity", "y2kLcdScale", "y2kLcdGlare", "y2kLcdStyle",
                "bleachBypass", "sabattierSolarize", "platinumPrint",
                "autochromeStarch", "collodionPlate", "dyeTransfer"
            )
            EffectToolItem.VIGNETTE -> arrayOf(
                "vignette", "vignetteSize", "vignetteAspectRatio", "vignetteFeather"
            )
        }
        updateOpticalParams(continuousKey = null, *keys) {
            withoutEffect(tool).copy(
                disabledEffects = disabledEffects - tool,
                bypassHalation = bypassHalation && tool != EffectToolItem.HALATION,
                bypassBloom = bypassBloom && tool != EffectToolItem.BLOOM,
                bypassGrain = bypassGrain && tool != EffectToolItem.GRAIN,
                bypassVignette = bypassVignette && tool != EffectToolItem.VIGNETTE,
                diagnosticMode = if ((tool == EffectToolItem.HALATION && diagnosticMode == 1) ||
                    (tool == EffectToolItem.BLOOM && diagnosticMode == 2)) 0 else diagnosticMode
            )
        }
        postTransientBanner("Сброшено · ${tool.label}", 1100L)
    }

    fun selectCurveChannel(channel: CurveChannel) {
        _uiState.update { it.copy(selectedCurveChannel = channel) }
    }

    fun selectHslBand(band: HslColorBand) {
        _uiState.update { it.copy(selectedHslBand = band) }
    }

    /**
     * Updates one of the 5 control points (index 0..4) on the active Tone / RGB Curve channel.
     */
    fun updateCurvePoint(channel: CurveChannel, pointIndex: Int, yValue: Float) {
        val clamped = yValue.coerceIn(0.0f, 1.0f)
        val idx = pointIndex.coerceIn(0, 4)
        updateOpticalParams("curve_${channel.name}_$idx") {
            when (channel) {
                CurveChannel.MASTER -> when (idx) {
                    0 -> copy(curveMasterBlack = clamped)
                    1 -> copy(curveMasterShadows = clamped)
                    2 -> copy(curveMasterMidtones = clamped)
                    3 -> copy(curveMasterHighlights = clamped)
                    else -> copy(curveMasterWhite = clamped)
                }
                CurveChannel.RED -> when (idx) {
                    0 -> copy(curveRedBlack = clamped)
                    1 -> copy(curveRedShadows = clamped)
                    2 -> copy(curveRedMidtones = clamped)
                    3 -> copy(curveRedHighlights = clamped)
                    else -> copy(curveRedWhite = clamped)
                }
                CurveChannel.GREEN -> when (idx) {
                    0 -> copy(curveGreenBlack = clamped)
                    1 -> copy(curveGreenShadows = clamped)
                    2 -> copy(curveGreenMidtones = clamped)
                    3 -> copy(curveGreenHighlights = clamped)
                    else -> copy(curveGreenWhite = clamped)
                }
                CurveChannel.BLUE -> when (idx) {
                    0 -> copy(curveBlueBlack = clamped)
                    1 -> copy(curveBlueShadows = clamped)
                    2 -> copy(curveBlueMidtones = clamped)
                    3 -> copy(curveBlueHighlights = clamped)
                    else -> copy(curveBlueWhite = clamped)
                }
            }
        }
    }

    /**
     * Applies a quick studio curve profile (1 = Film S-Curve, 2 = Matte Fade Curve, 3 = Cinema Cross RGB).
     */
    fun applyCurvePreset(presetType: Int) {
        updateOpticalParams(continuousKey = null) {
            when (presetType) {
                1 -> copy(
                    curveMasterBlack = 0.02f,
                    curveMasterShadows = 0.19f,
                    curveMasterMidtones = 0.51f,
                    curveMasterHighlights = 0.81f,
                    curveMasterWhite = 0.98f
                )
                2 -> copy(
                    curveMasterBlack = 0.09f,
                    curveMasterShadows = 0.28f,
                    curveMasterMidtones = 0.52f,
                    curveMasterHighlights = 0.76f,
                    curveMasterWhite = 0.94f
                )
                3 -> copy(
                    curveMasterBlack = 0.04f,
                    curveMasterShadows = 0.22f,
                    curveMasterMidtones = 0.51f,
                    curveMasterHighlights = 0.79f,
                    curveMasterWhite = 0.96f,
                    curveRedShadows = 0.21f,
                    curveRedHighlights = 0.80f,
                    curveGreenMidtones = 0.52f,
                    curveBlueShadows = 0.30f,
                    curveBlueHighlights = 0.70f
                )
                else -> this
            }
        }
    }

    fun resetCurveChannel(channel: CurveChannel) {
        if (!_uiState.value.params.isCurveChannelActive(channel)) return
        updateOpticalParams {
            when (channel) {
                CurveChannel.MASTER -> copy(
                    curveMasterBlack = 0f, curveMasterShadows = 0.25f, curveMasterMidtones = 0.5f,
                    curveMasterHighlights = 0.75f, curveMasterWhite = 1f
                )
                CurveChannel.RED -> copy(
                    curveRedBlack = 0f, curveRedShadows = 0.25f, curveRedMidtones = 0.5f,
                    curveRedHighlights = 0.75f, curveRedWhite = 1f
                )
                CurveChannel.GREEN -> copy(
                    curveGreenBlack = 0f, curveGreenShadows = 0.25f, curveGreenMidtones = 0.5f,
                    curveGreenHighlights = 0.75f, curveGreenWhite = 1f
                )
                CurveChannel.BLUE -> copy(
                    curveBlueBlack = 0f, curveBlueShadows = 0.25f, curveBlueMidtones = 0.5f,
                    curveBlueHighlights = 0.75f, curveBlueWhite = 1f
                )
            }
        }
    }

    fun resetCurves() {
        updateOpticalParams(continuousKey = null) {
            copy(
                curveMasterBlack = 0.0f,
                curveMasterShadows = 0.25f,
                curveMasterMidtones = 0.50f,
                curveMasterHighlights = 0.75f,
                curveMasterWhite = 1.0f,
                curveRedBlack = 0.0f,
                curveRedShadows = 0.25f,
                curveRedMidtones = 0.50f,
                curveRedHighlights = 0.75f,
                curveRedWhite = 1.0f,
                curveGreenBlack = 0.0f,
                curveGreenShadows = 0.25f,
                curveGreenMidtones = 0.50f,
                curveGreenHighlights = 0.75f,
                curveGreenWhite = 1.0f,
                curveBlueBlack = 0.0f,
                curveBlueShadows = 0.25f,
                curveBlueMidtones = 0.50f,
                curveBlueHighlights = 0.75f,
                curveBlueWhite = 1.0f
            )
        }
        postTransientBanner("Кривые сброшены", 1400L)
    }

    // =========================================================================
    // 6-VECTOR SELECTIVE COLOR (HSL MATRIX) UPDATES
    // =========================================================================

    fun updateToneRotation(band: HslColorBand, highlights: Boolean, degrees: Float) {
        if (!degrees.isFinite()) return
        updateOpticalParams("tone_${band.name}_$highlights") {
            val old = toneRotations[band] ?: ToneRotation()
            val angle = degrees.coerceIn(-180f, 180f)
            val next = if (highlights) old.copy(highlights = angle) else old.copy(shadows = angle)
            copy(toneRotations = if (next == ToneRotation()) toneRotations - band else toneRotations + (band to next))
        }
    }

    fun updateHslBandHue(band: HslColorBand, value: Float) {
        val v = value.coerceIn(-1.0f, 1.0f)
        updateOpticalParams("hsl_${band.name}_hue") {
            when (band) {
                HslColorBand.RED -> copy(hslRedHue = v)
                HslColorBand.ORANGE -> copy(hslOrangeHue = v)
                HslColorBand.YELLOW -> copy(hslYellowHue = v)
                HslColorBand.GREEN -> copy(hslGreenHue = v)
                HslColorBand.CYAN -> copy(hslCyanHue = v)
                HslColorBand.BLUE -> copy(hslBlueHue = v)
            }
        }
    }

    fun updateHslBandSat(band: HslColorBand, value: Float) {
        val v = value.coerceIn(-1.0f, 1.0f)
        updateOpticalParams("hsl_${band.name}_sat") {
            when (band) {
                HslColorBand.RED -> copy(hslRedSat = v)
                HslColorBand.ORANGE -> copy(hslOrangeSat = v)
                HslColorBand.YELLOW -> copy(hslYellowSat = v)
                HslColorBand.GREEN -> copy(hslGreenSat = v)
                HslColorBand.CYAN -> copy(hslCyanSat = v)
                HslColorBand.BLUE -> copy(hslBlueSat = v)
            }
        }
    }

    fun updateHslBandLum(band: HslColorBand, value: Float) {
        val v = value.coerceIn(-1.0f, 1.0f)
        updateOpticalParams("hsl_${band.name}_lum") {
            when (band) {
                HslColorBand.RED -> copy(hslRedLum = v)
                HslColorBand.ORANGE -> copy(hslOrangeLum = v)
                HslColorBand.YELLOW -> copy(hslYellowLum = v)
                HslColorBand.GREEN -> copy(hslGreenLum = v)
                HslColorBand.CYAN -> copy(hslCyanLum = v)
                HslColorBand.BLUE -> copy(hslBlueLum = v)
            }
        }
    }

    fun resetHslBand(band: HslColorBand) {
        if (!_uiState.value.params.isHslBandActive(band)) return
        updateOpticalParams {
            when (band) {
                HslColorBand.RED -> copy(hslRedHue = 0f, hslRedSat = 0f, hslRedLum = 0f)
                HslColorBand.ORANGE -> copy(hslOrangeHue = 0f, hslOrangeSat = 0f, hslOrangeLum = 0f)
                HslColorBand.YELLOW -> copy(hslYellowHue = 0f, hslYellowSat = 0f, hslYellowLum = 0f)
                HslColorBand.GREEN -> copy(hslGreenHue = 0f, hslGreenSat = 0f, hslGreenLum = 0f)
                HslColorBand.CYAN -> copy(hslCyanHue = 0f, hslCyanSat = 0f, hslCyanLum = 0f)
                HslColorBand.BLUE -> copy(hslBlueHue = 0f, hslBlueSat = 0f, hslBlueLum = 0f)
            }.copy(toneRotations = toneRotations - band)
        }
    }

    fun resetHslMatrix() {
        updateOpticalParams(continuousKey = null) {
            copy(
                toneRotations = emptyMap(),
                hslRedHue = 0.0f, hslRedSat = 0.0f, hslRedLum = 0.0f,
                hslOrangeHue = 0.0f, hslOrangeSat = 0.0f, hslOrangeLum = 0.0f,
                hslYellowHue = 0.0f, hslYellowSat = 0.0f, hslYellowLum = 0.0f,
                hslGreenHue = 0.0f, hslGreenSat = 0.0f, hslGreenLum = 0.0f,
                hslCyanHue = 0.0f, hslCyanSat = 0.0f, hslCyanLum = 0.0f,
                hslBlueHue = 0.0f, hslBlueSat = 0.0f, hslBlueLum = 0.0f
            )
        }
        postTransientBanner("Оттенки сброшены", 1400L)
    }

    fun setFilterApplyMode(mode: FilterApplyMode) {
        val currentState = _uiState.value
        if (currentState.filterApplyMode == mode) return

        if (mode == FilterApplyMode.COLOR_ONLY) {
            val activeLookId = if (currentState.activePresetId != "bypass_raw") {
                currentState.activePresetId
            } else {
                currentState.activeFilterId
            }
            val activeLook = findLook(activeLookId, currentState)

            if (currentState.activePresetId != "bypass_raw" && activeLook != null && !activeLook.isUserRecipe) {
                recordUndoSnapshot()
                val p = activeLook.params
                val cur = currentState.params
                val k = cur.filterIntensity.coerceIn(0f, 1.25f)
                fun stripPresetOptic(key: String, currentVal: Float, presetVal: Float): Float {
                    if (key in currentState.overriddenParams) return currentVal
                    val expected = presetVal * k
                    return if (abs(presetVal) > 0.005f && abs(currentVal - expected) < 0.025f) {
                        0.0f
                    } else {
                        currentVal
                    }
                }
                val nextGrain = stripPresetOptic("grainAmount", cur.grainAmount, p.grainAmount)
                val nextHalo = stripPresetOptic("halationIntensity", cur.halationIntensity, p.halationIntensity)
                val nextBloom = stripPresetOptic("bloomIntensity", cur.bloomIntensity, p.bloomIntensity)
                val nextMist = stripPresetOptic("dreamMist", cur.dreamMist, p.dreamMist)
                val nextVignette = stripPresetOptic("vignette", cur.vignette, p.vignette)
                val nextSharp = stripPresetOptic("sharpness", cur.sharpness, p.sharpness)
                val nextCa = stripPresetOptic("chromaticAberration", cur.chromaticAberration, p.chromaticAberration)
                val nextAnam = stripPresetOptic("anamorphicStreak", cur.anamorphicStreak, p.anamorphicStreak)
                val nextTrail = stripPresetOptic("shutterTrail", cur.shutterTrail, p.shutterTrail)
                val nextStar = stripPresetOptic("starburst", cur.starburst, p.starburst)
                val nextHelios = stripPresetOptic("heliosSwirl", cur.heliosSwirl, p.heliosSwirl)
                val nextLomo = stripPresetOptic("lomoAstigmatism", cur.lomoAstigmatism, p.lomoAstigmatism)
                val nextGelFlood = stripPresetOptic("gelFloodIntensity", cur.gelFloodIntensity, p.gelFloodIntensity)
                val nextAuraHalo = stripPresetOptic("auraHaloIntensity", cur.auraHaloIntensity, p.auraHaloIntensity)
                val nextSpectralFringe = stripPresetOptic("spectralFringeIntensity", cur.spectralFringeIntensity, p.spectralFringeIntensity)
                val nextVaselineVeil = stripPresetOptic("vaselineVeil", cur.vaselineVeil, p.vaselineVeil)
                val nextGrainChroma = stripPresetOptic("grainChroma", cur.grainChroma, p.grainChroma)
                val nextEmulsionTraces = if ("emulsionTraces" in currentState.overriddenParams) {
                    cur.emulsionTraces
                } else if (p.emulsionTraces > 0f) 0f else cur.emulsionTraces
                val nextOrtonSpill = stripPresetOptic("ortonSpillIntensity", cur.ortonSpillIntensity, p.ortonSpillIntensity)
                val nextRisoMisregistration = stripPresetOptic("risoMisregistration", cur.risoMisregistration, p.risoMisregistration)
                val nextFlashFalloff = stripPresetOptic("flashFalloff", cur.flashFalloff, p.flashFalloff)
                val nextRetroPixel = stripPresetOptic("retroPixelIntensity", cur.retroPixelIntensity, p.retroPixelIntensity)
                val nextCrtMonitor = stripPresetOptic("crtIntensity", cur.crtIntensity, p.crtIntensity)
                val nextY2kLcd = stripPresetOptic("y2kLcdIntensity", cur.y2kLcdIntensity, p.y2kLcdIntensity)
                val nextTelecine = stripPresetOptic("telecineTexture", cur.telecineTexture, p.telecineTexture)
                val nextBleach = stripPresetOptic("bleachBypass", cur.bleachBypass, p.bleachBypass)
                val nextAutochrome = stripPresetOptic("autochromeStarch", cur.autochromeStarch, p.autochromeStarch)
                val nextCollodion = stripPresetOptic("collodionPlate", cur.collodionPlate, p.collodionPlate)
                val nextDyeTransfer = stripPresetOptic("dyeTransfer", cur.dyeTransfer, p.dyeTransfer)
                val nextVhsChromaSmear = stripPresetOptic("vhsChromaSmear", cur.vhsChromaSmear, p.vhsChromaSmear)
                val nextVhsLumaSharpen = stripPresetOptic("vhsLumaSharpen", cur.vhsLumaSharpen, p.vhsLumaSharpen)
                val nextVhsChromaNoise = stripPresetOptic("vhsChromaNoise", cur.vhsChromaNoise, p.vhsChromaNoise)
                val nextVhsLineJitter = stripPresetOptic("vhsLineJitter", cur.vhsLineJitter, p.vhsLineJitter)
                val nextVhsTapeFloor = stripPresetOptic("vhsTapeFloor", cur.vhsTapeFloor, p.vhsTapeFloor)
                val nextVhsFloorTint = if (nextVhsTapeFloor <= 0.001f) 0.0f else cur.vhsFloorTint
                val nextOffsetPrintScreen = stripPresetOptic("offsetPrintScreen", cur.offsetPrintScreen, p.offsetPrintScreen)
                val nextEdgeGlowIntensity = stripPresetOptic("edgeGlowIntensity", cur.edgeGlowIntensity, p.edgeGlowIntensity)
                val nextEdgeGlowStyle = if (nextEdgeGlowIntensity <= 0.001f) 0 else cur.edgeGlowStyle
                val nextVerticalPrismFlare = stripPresetOptic("verticalPrismFlare", cur.verticalPrismFlare, p.verticalPrismFlare)
                val nextSoftFocusDiffusion = stripPresetOptic("softFocusDiffusion", cur.softFocusDiffusion, p.softFocusDiffusion)
                val nextStepPrintGhost = stripPresetOptic("stepPrintGhost", cur.stepPrintGhost, p.stepPrintGhost)
                val nextVerticalGlassStreak = stripPresetOptic("verticalGlassStreak", cur.verticalGlassStreak, p.verticalGlassStreak)
                val nextCausticGlint = stripPresetOptic("causticGlint", cur.causticGlint, p.causticGlint)
                val nextFrostedGlass = stripPresetOptic("frostedGlass", cur.frostedGlass, p.frostedGlass)
                val nextRainyGlassIntensity = stripPresetOptic("rainyGlassIntensity", cur.rainyGlassIntensity, p.rainyGlassIntensity)
                val nextLiquidChromeIntensity = stripPresetOptic("liquidChromeIntensity", cur.liquidChromeIntensity, p.liquidChromeIntensity)
                val nextPrismEdgeSmear = stripPresetOptic("prismEdgeSmear", cur.prismEdgeSmear, p.prismEdgeSmear)
                val nextFractalEcho = stripPresetOptic("fractalEcho", cur.fractalEcho, p.fractalEcho)
                val nextIcmShutterBlur = stripPresetOptic("icmShutterBlur", cur.icmShutterBlur, p.icmShutterBlur)
                val nextSplitPrism = stripPresetOptic("splitPrism", cur.splitPrism, p.splitPrism)
                val nextHaloPrism = stripPresetOptic("haloPrism", cur.haloPrism, p.haloPrism)
                val nextSpectralPrism = stripPresetOptic("spectralPrism", cur.spectralPrism, p.spectralPrism)
                val nextPorcelainGloss = stripPresetOptic("porcelainGloss", cur.porcelainGloss, p.porcelainGloss)
                val nextHologramIntensity = stripPresetOptic("hologramIntensity", cur.hologramIntensity, p.hologramIntensity)
                val nextSilkNetIntensity = stripPresetOptic("silkNetIntensity", cur.silkNetIntensity, p.silkNetIntensity)
                val nextSilkNetGrid = stripPresetOptic("silkNetGrid", cur.silkNetGrid, p.silkNetGrid)
                val nextCcdFlashIntensity = stripPresetOptic("ccdFlashIntensity", cur.ccdFlashIntensity, p.ccdFlashIntensity)
                val nextCcdVerticalSmear = stripPresetOptic("ccdVerticalSmear", cur.ccdVerticalSmear, p.ccdVerticalSmear)
                val nextFilmLeakIntensity = stripPresetOptic("filmLeakIntensity", cur.filmLeakIntensity, p.filmLeakIntensity)
                val nextDreamcorePrismIntensity = stripPresetOptic("dreamcorePrismIntensity", cur.dreamcorePrismIntensity, p.dreamcorePrismIntensity)
                val nextDreamcoreAuraIntensity = stripPresetOptic("dreamcoreAuraIntensity", cur.dreamcoreAuraIntensity, p.dreamcoreAuraIntensity)
                val nextStarDiffIntensity = stripPresetOptic("starDiffIntensity", cur.starDiffIntensity, p.starDiffIntensity)
                val nextRisographPrint = stripPresetOptic("risographPrint", cur.risographPrint, p.risographPrint)
                val nextZineCopyPrint = stripPresetOptic("zineCopyPrint", cur.zineCopyPrint, p.zineCopyPrint)
                val nextLithoPrint = stripPresetOptic("lithoPrint", cur.lithoPrint, p.lithoPrint)
                val nextSabattierSolarize = stripPresetOptic("sabattierSolarize", cur.sabattierSolarize, p.sabattierSolarize)
                val nextPlatinumPrint = stripPresetOptic("platinumPrint", cur.platinumPrint, p.platinumPrint)
                val nextFisheyeStrength = stripPresetOptic("fisheyeOptics", cur.fisheyeOptics.strength, p.fisheyeOptics.strength)
                val nextFisheyeOptics = if (nextFisheyeStrength <= 0.001f && p.fisheyeOptics.isActive && "fisheyeOptics" !in currentState.overriddenParams) {
                    FisheyeOpticsParams()
                } else {
                    cur.fisheyeOptics
                }

                _uiState.update { state ->
                    state.copy(
                        filterApplyMode = mode,
                        activePresetId = "bypass_raw",
                        activeFilterId = activeLook.id,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        statusBannerMessage = null,
                        params = state.params.copy(
                            grainAmount = nextGrain,
                            halationIntensity = nextHalo,
                            bloomIntensity = nextBloom,
                            dreamMist = nextMist,
                            gelFloodIntensity = nextGelFlood,
                            editorial = state.params.editorial.copy(
                                lab = LabSettings(cur.editorial.lab.layers.filterKeys {
                                    !it.spatial || it.key in currentState.overriddenParams || it !in p.editorial.lab.layers
                                }),
                                auraHaloIntensity = nextAuraHalo,
                                spectralFringeIntensity = nextSpectralFringe,
                                vaselineVeil = nextVaselineVeil,
                                grainChroma = nextGrainChroma,
                                bandA = if ("bandA" !in currentState.overriddenParams && p.editorial.bandA.amount > 0f) SpectralBand.Sky else cur.editorial.bandA,
                                bandB = if ("bandB" !in currentState.overriddenParams && p.editorial.bandB.amount > 0f) SpectralBand.Leaves else cur.editorial.bandB,
                                fluorescence = if ("fluorescence" !in currentState.overriddenParams && p.editorial.fluorescence.amount > 0f) SpectralBand.UV else cur.editorial.fluorescence,
                                chemicalBath = if ("chemicalBath" !in currentState.overriddenParams && p.editorial.chemicalBath.strength > 0f) ChemicalBath() else cur.editorial.chemicalBath,
                                emulsionTraces = nextEmulsionTraces,
                                mistScatter = if (nextMist <= 0.001f && "mistScatter" !in currentState.overriddenParams) 0f else cur.mistScatter,
                                gelOffset = if (nextGelFlood <= 0.001f && "gelOffset" !in currentState.overriddenParams) 0f else cur.gelOffset,
                                ortonSpillIntensity = nextOrtonSpill,
                                risoMisregistration = nextRisoMisregistration,
                                flashFalloff = nextFlashFalloff,
                                retroPixelIntensity = nextRetroPixel,
                                crtIntensity = nextCrtMonitor,
                                y2kLcdIntensity = nextY2kLcd,
                                starDiffShape = if (nextStarDiffIntensity <= 0.001f && "starDiffShape" !in currentState.overriddenParams) 0 else cur.starDiffShape,
                                starDiffTone = if (nextStarDiffIntensity <= 0.001f && "starDiffTone" !in currentState.overriddenParams) 0 else cur.starDiffTone,
                                starDiffDispersion = if (nextStarDiffIntensity <= 0.001f && "starDiffDispersion" !in currentState.overriddenParams) 0.0f else cur.starDiffDispersion,
                                starDiffSoftness = if (nextStarDiffIntensity <= 0.001f && "starDiffSoftness" !in currentState.overriddenParams) 0.0f else cur.starDiffSoftness,
                                pointIsolation = if (nextStarDiffIntensity <= 0.001f && "pointIsolation" !in currentState.overriddenParams) 0.0f else cur.pointIsolation,
                                frostedGlassPattern = if (nextFrostedGlass <= 0.001f && "frostedGlassPattern" !in currentState.overriddenParams) 0 else cur.frostedGlassPattern,
                                frostedGlassScale = if (nextFrostedGlass <= 0.001f && "frostedGlassScale" !in currentState.overriddenParams) 0.0f else cur.frostedGlassScale,
                                frostedGlassAngle = if (nextFrostedGlass <= 0.001f && "frostedGlassAngle" !in currentState.overriddenParams) 0.0f else cur.frostedGlassAngle
                            ),
                            vignette = nextVignette,
                            sharpness = nextSharp,
                            chromaticAberration = nextCa,
                            anamorphicStreak = nextAnam,
                            shutterTrail = nextTrail,
                            starburst = nextStar,
                            heliosSwirl = nextHelios,
                            lomoAstigmatism = nextLomo,
                            telecineTexture = nextTelecine,
                            bleachBypass = nextBleach,
                            autochromeStarch = nextAutochrome,
                            collodionPlate = nextCollodion,
                            dyeTransfer = nextDyeTransfer,
                            vhsChromaSmear = nextVhsChromaSmear,
                            vhsLumaSharpen = nextVhsLumaSharpen,
                            vhsChromaNoise = nextVhsChromaNoise,
                            vhsLineJitter = nextVhsLineJitter,
                            vhsTapeFloor = nextVhsTapeFloor,
                            vhsFloorTint = nextVhsFloorTint,
                            offsetPrintScreen = nextOffsetPrintScreen,
                            edgeGlowIntensity = nextEdgeGlowIntensity,
                            edgeGlowStyle = nextEdgeGlowStyle,
                            verticalPrismFlare = nextVerticalPrismFlare,
                            softFocusDiffusion = nextSoftFocusDiffusion,
                            stepPrintGhost = nextStepPrintGhost,
                            verticalGlassStreak = nextVerticalGlassStreak,
                            causticGlint = nextCausticGlint,
                            frostedGlass = nextFrostedGlass,
                            rainyGlassIntensity = nextRainyGlassIntensity,
                            liquidChromeIntensity = nextLiquidChromeIntensity,
                            prismEdgeSmear = nextPrismEdgeSmear,
                            fractalEcho = nextFractalEcho,
                            icmShutterBlur = nextIcmShutterBlur,
                            splitPrism = nextSplitPrism,
                            haloPrism = nextHaloPrism,
                            spectralPrism = nextSpectralPrism,
                            porcelainGloss = nextPorcelainGloss,
                            hologramIntensity = nextHologramIntensity,
                            silkNetIntensity = nextSilkNetIntensity,
                            silkNetGrid = nextSilkNetGrid,
                            ccdFlashIntensity = nextCcdFlashIntensity,
                            ccdVerticalSmear = nextCcdVerticalSmear,
                            filmLeakIntensity = nextFilmLeakIntensity,
                            dreamcorePrismIntensity = nextDreamcorePrismIntensity,
                            dreamcoreAuraIntensity = nextDreamcoreAuraIntensity,
                            starDiffIntensity = nextStarDiffIntensity,
                            risographPrint = nextRisographPrint,
                            zineCopyPrint = nextZineCopyPrint,
                            lithoPrint = nextLithoPrint,
                            sabattierSolarize = nextSabattierSolarize,
                            platinumPrint = nextPlatinumPrint,
                            fisheyeOptics = nextFisheyeOptics
                        )
                    )
                }
            } else {
                _uiState.update { it.copy(filterApplyMode = mode) }
            }
        } else {
            val activeLook = if (currentState.activeFilterId != "bypass_raw") {
                findLook(currentState.activeFilterId, currentState)
            } else {
                null
            }
            if (activeLook != null && !activeLook.isUserRecipe) {
                applyPreset(activeLook, preserveManualOverrides = true)
            } else {
                _uiState.update { it.copy(filterApplyMode = mode) }
            }
        }
    }

    fun applyFilterOrPreset(preset: FilmPreset) {
        if (!preset.isUserRecipe && _uiState.value.filterApplyMode == FilterApplyMode.COLOR_ONLY) {
            applyColorFilter(preset)
        } else {
            applyPreset(preset)
        }
    }

    // Use the slider path so a repeated tap cannot reload the preset over manual edits.
    private fun cycleLookStrength(preset: FilmPreset) {
        val current = _uiState.value.params.filterIntensity
        val strength = when {
            current > .85f -> .7f
            current > .55f -> .4f
            else -> 1f
        }
        setFilterIntensity(strength, continuous = false)
        postTransientBanner("${preset.name} · ${(strength * 100).roundToInt()}%", 1200L)
    }

    fun applyColorFilter(preset: FilmPreset) {
        val current = _uiState.value
        if (preset.id != "bypass_raw" && current.activePresetId == "bypass_raw" &&
            current.activeFilterId == preset.id) return cycleLookStrength(preset)
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val p = preset.params
            val previousLookId = if (state.activePresetId != "bypass_raw") state.activePresetId else state.activeFilterId
            val previousLook = findLook(previousLookId, state)
            val nextIntensity = when {
                preset.id == "bypass_raw" -> 1.0f
                cur.filterIntensity < 0.05f -> 1.0f
                else -> cur.filterIntensity.coerceIn(0.15f, 1.25f)
            }
            val (nextChemistry, nextShiftIntensity) = when {
                p.filmChemistry > 0.01f -> p.filmChemistry to p.channelShiftIntensity
                previousLook != null && previousLook.params.filmChemistry > 0.01f -> 0.0f to 0.0f
                else -> cur.filmChemistry to cur.channelShiftIntensity
            }
            state.copy(
                activeFilterId = preset.id,
                activePresetId = "bypass_raw",
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                overriddenParams = emptySet(),
                statusBannerMessage = null,
                params = cur.copy(
                    bypassFilmProfile = false,
                    bypassDeveloper = false,
                    bypassCompression = false,
                    bypassExpand = false,
                    bypassPrint = false,
                    bypassColorHead = false,
                    filterIntensity = nextIntensity,
                    filmChemistry = nextChemistry,
                    channelShiftIntensity = nextShiftIntensity,
                    spectralProfile = p.spectralProfile,
                    filmRollOff = p.filmRollOff,
                    pushProcess = p.pushProcess,
                    devContrastBoost = p.devContrastBoost,
                    devGamma = p.devGamma,
                    devColorSeparation = p.devColorSeparation,
                    compWhitePoint = p.compWhitePoint,
                    compTonalRange = p.compTonalRange,
                    compImpact = p.compImpact,
                    expandBlackPoint = p.expandBlackPoint,
                    expandWhitePoint = p.expandWhitePoint,
                    printPaperProfile = p.printPaperProfile,
                    printTonalContrast = p.printTonalContrast,
                    colorHeadYellowBlue = p.colorHeadYellowBlue,
                    colorHeadMagentaGreen = p.colorHeadMagentaGreen,
                    colorHeadCyanRed = p.colorHeadCyanRed,
                    colorHeadShadowsTone = p.colorHeadShadowsTone,
                    colorHeadMidtonesTone = p.colorHeadMidtonesTone,
                    colorHeadHighlightsTone = p.colorHeadHighlightsTone,
                    colorHeadPreserveExposure = p.colorHeadPreserveExposure,
                    exposure = p.exposure,
                    brightness = p.brightness,
                    contrast = p.contrast,
                    clarity = p.clarity,
                    dehaze = p.dehaze,
                    highlights = p.highlights,
                    shadows = p.shadows,
                    warmthShift = p.warmthShift,
                    tintShift = p.tintShift,
                    saturation = p.saturation,
                    colorDensity = p.colorDensity,
                    subtractiveDepth = p.subtractiveDepth,
                    fade = p.fade,
                    shadowTintR = p.shadowTintR,
                    shadowTintG = p.shadowTintG,
                    shadowTintB = p.shadowTintB,
                    highlightTintR = p.highlightTintR,
                    highlightTintG = p.highlightTintG,
                    highlightTintB = p.highlightTintB,
                    spectralCrossIntensity = p.spectralCrossIntensity,
                    spectralCrossHiHue = p.spectralCrossHiHue,
                    spectralCrossShHue = p.spectralCrossShHue,
                    toneRotations = p.toneRotations,
                    hslRedHue = p.hslRedHue,
                    hslRedSat = p.hslRedSat,
                    hslRedLum = p.hslRedLum,
                    hslOrangeHue = p.hslOrangeHue,
                    hslOrangeSat = p.hslOrangeSat,
                    hslOrangeLum = p.hslOrangeLum,
                    hslYellowHue = p.hslYellowHue,
                    hslYellowSat = p.hslYellowSat,
                    hslYellowLum = p.hslYellowLum,
                    hslGreenHue = p.hslGreenHue,
                    hslGreenSat = p.hslGreenSat,
                    hslGreenLum = p.hslGreenLum,
                    hslCyanHue = p.hslCyanHue,
                    hslCyanSat = p.hslCyanSat,
                    hslCyanLum = p.hslCyanLum,
                    hslBlueHue = p.hslBlueHue,
                    hslBlueSat = p.hslBlueSat,
                    hslBlueLum = p.hslBlueLum,
                    curveMasterBlack = p.curveMasterBlack,
                    curveMasterShadows = p.curveMasterShadows,
                    curveMasterMidtones = p.curveMasterMidtones,
                    curveMasterHighlights = p.curveMasterHighlights,
                    curveMasterWhite = p.curveMasterWhite,
                    curveRedBlack = p.curveRedBlack,
                    curveRedShadows = p.curveRedShadows,
                    curveRedMidtones = p.curveRedMidtones,
                    curveRedHighlights = p.curveRedHighlights,
                    curveRedWhite = p.curveRedWhite,
                    curveGreenBlack = p.curveGreenBlack,
                    curveGreenShadows = p.curveGreenShadows,
                    curveGreenMidtones = p.curveGreenMidtones,
                    curveGreenHighlights = p.curveGreenHighlights,
                    curveGreenWhite = p.curveGreenWhite,
                    curveBlueBlack = p.curveBlueBlack,
                    curveBlueShadows = p.curveBlueShadows,
                    curveBlueMidtones = p.curveBlueMidtones,
                    curveBlueHighlights = p.curveBlueHighlights,
                    curveBlueWhite = p.curveBlueWhite
                )
            )
        }
    }

    /**
     * Applies the complete analog preset (Color Grade + Curves + Halation + Bloom + Mist + Grain + Optical FX).
     * Tapping the already-active preset card cycles intensity through 100% -> 70% -> 40% -> 100%.
     */
    fun applyPreset(preset: FilmPreset, preserveManualOverrides: Boolean = false) {
        if (!preserveManualOverrides && preset.id != "bypass_raw" &&
            _uiState.value.activePresetId == preset.id) return cycleLookStrength(preset)
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val p = preset.params
            val nextIntensity = when {
                preset.id == "bypass_raw" -> 1.0f
                preserveManualOverrides -> cur.filterIntensity.coerceIn(0f, 1.25f)
                preset.isUserRecipe -> p.filterIntensity.coerceIn(0.15f, 1.25f)
                cur.filterIntensity < 0.05f -> 1.0f
                else -> cur.filterIntensity.coerceIn(0.15f, 1.25f)
            }
            val effectScale = when {
                preset.id == "bypass_raw" -> 1.0f
                preset.isUserRecipe -> 1.0f
                else -> nextIntensity
            }
            val retainOverrides = preserveManualOverrides
            val nextOverrides = if (retainOverrides) state.overriddenParams else emptySet()
            fun <T> keepOrPreset(key: String, currentVal: T, presetVal: T): T =
                if (retainOverrides && key in nextOverrides) currentVal else presetVal

            state.copy(
                filterApplyMode = if (preserveManualOverrides) FilterApplyMode.WITH_EFFECTS else state.filterApplyMode,
                activePresetId = preset.id,
                activeFilterId = preset.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                overriddenParams = nextOverrides,
                statusBannerMessage = null,
                params = cur.copy(
                    bypassFilmProfile = preserveManualOverrides && cur.bypassFilmProfile,
                    bypassDeveloper = preserveManualOverrides && cur.bypassDeveloper,
                    bypassCompression = preserveManualOverrides && cur.bypassCompression,
                    bypassExpand = preserveManualOverrides && cur.bypassExpand,
                    bypassPrint = preserveManualOverrides && cur.bypassPrint,
                    bypassColorHead = preserveManualOverrides && cur.bypassColorHead,
                    bypassGrain = preserveManualOverrides && cur.bypassGrain,
                    bypassHalation = preserveManualOverrides && cur.bypassHalation,
                    bypassBloom = preserveManualOverrides && cur.bypassBloom,
                    bypassVignette = preserveManualOverrides && cur.bypassVignette,
                    disabledEffects = if (retainOverrides) cur.disabledEffects else emptySet(),
                    filterIntensity = nextIntensity,
                    halationThreshold = keepOrPreset("halationThreshold", cur.halationThreshold, p.halationThreshold),
                    halationRadius = keepOrPreset("halationRadius", cur.halationRadius, p.halationRadius),
                    halationIntensity = keepOrPreset("halationIntensity", cur.halationIntensity, (p.halationIntensity * effectScale).coerceIn(0.0f, 1.50f)),
                    halationWarmth = keepOrPreset("halationWarmth", cur.halationWarmth, p.halationWarmth),
                    halationBackgroundGain = keepOrPreset("halationBackgroundGain", cur.halationBackgroundGain, p.halationBackgroundGain),
                    halationSmoothness = keepOrPreset("halationSmoothness", cur.halationSmoothness, p.halationSmoothness),
                    halationBlueCompensation = keepOrPreset("halationBlueCompensation", cur.halationBlueCompensation, p.halationBlueCompensation),
                    halationColorMode = keepOrPreset("halationColorMode", cur.halationColorMode, p.halationColorMode),
                    bloomThreshold = keepOrPreset("bloomThreshold", cur.bloomThreshold, p.bloomThreshold),
                    bloomRadius = keepOrPreset("bloomRadius", cur.bloomRadius, p.bloomRadius),
                    bloomIntensity = keepOrPreset("bloomIntensity", cur.bloomIntensity, (p.bloomIntensity * effectScale).coerceIn(0.0f, 1.50f)),
                    bloomDetails = keepOrPreset("bloomDetails", cur.bloomDetails, p.bloomDetails),
                    bloomSaveLights = keepOrPreset("bloomSaveLights", cur.bloomSaveLights, p.bloomSaveLights),
                    dreamMist = keepOrPreset("dreamMist", cur.dreamMist, (p.dreamMist * effectScale).coerceIn(0.0f, 1.00f)),
                    bloomGlowMode = keepOrPreset("bloomGlowMode", cur.bloomGlowMode, p.bloomGlowMode),
                    gelFloodIntensity = keepOrPreset("gelFloodIntensity", cur.gelFloodIntensity, (p.gelFloodIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    gelFloodAngle = keepOrPreset("gelFloodAngle", cur.gelFloodAngle, p.gelFloodAngle),
                    gelFloodPalette = keepOrPreset("gelFloodPalette", cur.gelFloodPalette, p.gelFloodPalette),
                    editorial = EditorialEffectsParams(
                        gelFloodSoftness = keepOrPreset("gelFloodSoftness", cur.gelFloodSoftness, p.gelFloodSoftness),
                        gelFloodBalance = keepOrPreset("gelFloodBalance", cur.gelFloodBalance, p.gelFloodBalance),
                        mistScatter = keepOrPreset("mistScatter", cur.mistScatter, p.mistScatter),
                        gelOffset = keepOrPreset("gelOffset", cur.gelOffset, p.gelOffset),
                        auraHaloIntensity = keepOrPreset("auraHaloIntensity", cur.auraHaloIntensity, (p.auraHaloIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        auraHaloRadius = keepOrPreset("auraHaloRadius", cur.auraHaloRadius, p.auraHaloRadius),
                        auraHaloSoftness = keepOrPreset("auraHaloSoftness", cur.auraHaloSoftness, p.auraHaloSoftness),
                        auraHaloPalette = keepOrPreset("auraHaloPalette", cur.auraHaloPalette, p.auraHaloPalette),
                        spectralFringeIntensity = keepOrPreset("spectralFringeIntensity", cur.spectralFringeIntensity, (p.spectralFringeIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        spectralFringeAngle = keepOrPreset("spectralFringeAngle", cur.spectralFringeAngle, p.spectralFringeAngle),
                        spectralFringeSpread = keepOrPreset("spectralFringeSpread", cur.spectralFringeSpread, p.spectralFringeSpread),
                        vaselineVeil = keepOrPreset("vaselineVeil", cur.vaselineVeil, (p.vaselineVeil * effectScale).coerceIn(0.0f, 1.00f)),
                        grainChroma = keepOrPreset("grainChroma", cur.grainChroma, (p.grainChroma * effectScale).coerceIn(0.0f, 1.00f)),
                        bandA = keepOrPreset("bandA", cur.editorial.bandA, p.editorial.bandA.scaled(effectScale)),
                        bandB = keepOrPreset("bandB", cur.editorial.bandB, p.editorial.bandB.scaled(effectScale)),
                        fluorescence = keepOrPreset("fluorescence", cur.editorial.fluorescence, p.editorial.fluorescence.scaled(effectScale)),
                        lab = p.editorial.lab.applied(cur.editorial.lab, nextOverrides, effectScale),
                        chemicalBath = keepOrPreset("chemicalBath", cur.editorial.chemicalBath, p.editorial.chemicalBath.scaled(effectScale)),
                        emulsionTraces = keepOrPreset("emulsionTraces", cur.emulsionTraces, (p.emulsionTraces * effectScale).coerceIn(0.0f, 1.00f)),
                        ortonSpillIntensity = keepOrPreset("ortonSpillIntensity", cur.ortonSpillIntensity, (p.ortonSpillIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        ortonSpillTone = keepOrPreset("ortonSpillTone", cur.ortonSpillTone, p.ortonSpillTone),
                        risoMisregistration = keepOrPreset("risoMisregistration", cur.risoMisregistration, (p.risoMisregistration * effectScale).coerceIn(0.0f, 1.00f)),
                        flashFalloff = keepOrPreset("flashFalloff", cur.flashFalloff, (p.flashFalloff * effectScale).coerceIn(0.0f, 1.00f)),
                        starDiffShape = keepOrPreset("starDiffShape", cur.starDiffShape, p.starDiffShape),
                        starDiffDispersion = keepOrPreset("starDiffDispersion", cur.starDiffDispersion, p.starDiffDispersion),
                        starDiffSoftness = keepOrPreset("starDiffSoftness", cur.starDiffSoftness, p.starDiffSoftness),
                        pointIsolation = keepOrPreset("pointIsolation", cur.pointIsolation, p.pointIsolation),
                        starDiffTone = keepOrPreset("starDiffTone", cur.starDiffTone, p.starDiffTone),
                        frostedGlassPattern = keepOrPreset("frostedGlassPattern", cur.frostedGlassPattern, p.frostedGlassPattern),
                        frostedGlassScale = keepOrPreset("frostedGlassScale", cur.frostedGlassScale, p.frostedGlassScale),
                        frostedGlassAngle = keepOrPreset("frostedGlassAngle", cur.frostedGlassAngle, p.frostedGlassAngle),
                        retroPixelIntensity = keepOrPreset("retroPixelIntensity", cur.retroPixelIntensity, (p.retroPixelIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        retroPixelScale = keepOrPreset("retroPixelScale", cur.retroPixelScale, p.retroPixelScale),
                        retroPixelDither = keepOrPreset("retroPixelDither", cur.retroPixelDither, p.retroPixelDither),
                        retroPixelPalette = keepOrPreset("retroPixelPalette", cur.retroPixelPalette, p.retroPixelPalette),
                        crtIntensity = keepOrPreset("crtIntensity", cur.crtIntensity, (p.crtIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        crtPitch = keepOrPreset("crtPitch", cur.crtPitch, p.crtPitch),
                        crtGlow = keepOrPreset("crtGlow", cur.crtGlow, p.crtGlow),
                        crtStyle = keepOrPreset("crtStyle", cur.crtStyle, p.crtStyle),
                        y2kLcdIntensity = keepOrPreset("y2kLcdIntensity", cur.y2kLcdIntensity, (p.y2kLcdIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                        y2kLcdScale = keepOrPreset("y2kLcdScale", cur.y2kLcdScale, p.y2kLcdScale),
                        y2kLcdGlare = keepOrPreset("y2kLcdGlare", cur.y2kLcdGlare, p.y2kLcdGlare),
                        y2kLcdStyle = keepOrPreset("y2kLcdStyle", cur.y2kLcdStyle, p.y2kLcdStyle),
                        customLutIntensity = cur.customLutIntensity
                    ),
                    grainAmount = keepOrPreset("grainAmount", cur.grainAmount, (p.grainAmount * effectScale).coerceIn(0.0f, 1.00f)),
                    grainSize = keepOrPreset("grainSize", cur.grainSize, p.grainSize),
                    grainResolution = keepOrPreset("grainResolution", cur.grainResolution, p.grainResolution),
                    grainShadows = keepOrPreset("grainShadows", cur.grainShadows, p.grainShadows),
                    grainMidtones = keepOrPreset("grainMidtones", cur.grainMidtones, p.grainMidtones),
                    grainHighlights = keepOrPreset("grainHighlights", cur.grainHighlights, p.grainHighlights),
                    grainRoughness = keepOrPreset("grainRoughness", cur.grainRoughness, p.grainRoughness),
                    sharpness = keepOrPreset("sharpness", cur.sharpness, (p.sharpness * effectScale).coerceIn(0.0f, 1.00f)),
                    chromaticAberration = keepOrPreset("chromaticAberration", cur.chromaticAberration, (p.chromaticAberration * effectScale).coerceIn(0.0f, 1.00f)),
                    anamorphicStreak = keepOrPreset("anamorphicStreak", cur.anamorphicStreak, (p.anamorphicStreak * effectScale).coerceIn(0.0f, 1.00f)),
                    telecineTexture = keepOrPreset("telecineTexture", cur.telecineTexture, (p.telecineTexture * effectScale).coerceIn(0.0f, 1.00f)),
                    bleachBypass = keepOrPreset("bleachBypass", cur.bleachBypass, (p.bleachBypass * effectScale).coerceIn(0.0f, 1.00f)),
                    autochromeStarch = keepOrPreset("autochromeStarch", cur.autochromeStarch, (p.autochromeStarch * effectScale).coerceIn(0.0f, 1.00f)),
                    collodionPlate = keepOrPreset("collodionPlate", cur.collodionPlate, (p.collodionPlate * effectScale).coerceIn(0.0f, 1.00f)),
                    dyeTransfer = keepOrPreset("dyeTransfer", cur.dyeTransfer, (p.dyeTransfer * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsChromaSmear = keepOrPreset("vhsChromaSmear", cur.vhsChromaSmear, (p.vhsChromaSmear * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsLumaSharpen = keepOrPreset("vhsLumaSharpen", cur.vhsLumaSharpen, (p.vhsLumaSharpen * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsChromaNoise = keepOrPreset("vhsChromaNoise", cur.vhsChromaNoise, (p.vhsChromaNoise * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsLineJitter = keepOrPreset("vhsLineJitter", cur.vhsLineJitter, (p.vhsLineJitter * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsTapeFloor = keepOrPreset("vhsTapeFloor", cur.vhsTapeFloor, (p.vhsTapeFloor * effectScale).coerceIn(0.0f, 1.00f)),
                    vhsFloorTint = keepOrPreset("vhsFloorTint", cur.vhsFloorTint, p.vhsFloorTint),
                    spectralProfile = if (preserveManualOverrides) cur.spectralProfile else p.spectralProfile,
                    offsetPrintScreen = keepOrPreset("offsetPrintScreen", cur.offsetPrintScreen, (p.offsetPrintScreen * effectScale).coerceIn(0.0f, 1.00f)),
                    edgeGlowIntensity = keepOrPreset("edgeGlowIntensity", cur.edgeGlowIntensity, (p.edgeGlowIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    edgeGlowStyle = keepOrPreset("edgeGlowStyle", cur.edgeGlowStyle, p.edgeGlowStyle),
                    verticalPrismFlare = keepOrPreset("verticalPrismFlare", cur.verticalPrismFlare, (p.verticalPrismFlare * effectScale).coerceIn(0.0f, 1.00f)),
                    softFocusDiffusion = keepOrPreset("softFocusDiffusion", cur.softFocusDiffusion, (p.softFocusDiffusion * effectScale).coerceIn(0.0f, 1.00f)),
                    stepPrintGhost = keepOrPreset("stepPrintGhost", cur.stepPrintGhost, (p.stepPrintGhost * effectScale).coerceIn(0.0f, 1.00f)),
                    verticalGlassStreak = keepOrPreset("verticalGlassStreak", cur.verticalGlassStreak, (p.verticalGlassStreak * effectScale).coerceIn(0.0f, 1.00f)),
                    causticGlint = keepOrPreset("causticGlint", cur.causticGlint, (p.causticGlint * effectScale).coerceIn(0.0f, 1.00f)),
                    frostedGlass = keepOrPreset("frostedGlass", cur.frostedGlass, (p.frostedGlass * effectScale).coerceIn(0.0f, 1.00f)),
                    rainyGlassIntensity = keepOrPreset("rainyGlassIntensity", cur.rainyGlassIntensity, (p.rainyGlassIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    rainyGlassCenter = keepOrPreset("rainyGlassCenter", cur.rainyGlassCenter, p.rainyGlassCenter),
                    rainyGlassGlow = keepOrPreset("rainyGlassGlow", cur.rainyGlassGlow, p.rainyGlassGlow),
                    rainyGlassTone = keepOrPreset("rainyGlassTone", cur.rainyGlassTone, p.rainyGlassTone),
                    liquidChromeIntensity = keepOrPreset("liquidChromeIntensity", cur.liquidChromeIntensity, (p.liquidChromeIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    liquidChromeScale = keepOrPreset("liquidChromeScale", cur.liquidChromeScale, p.liquidChromeScale),
                    liquidChromeMetal = keepOrPreset("liquidChromeMetal", cur.liquidChromeMetal, p.liquidChromeMetal),
                    liquidChromeStyle = keepOrPreset("liquidChromeStyle", cur.liquidChromeStyle, p.liquidChromeStyle),
                    prismEdgeSmear = keepOrPreset("prismEdgeSmear", cur.prismEdgeSmear, (p.prismEdgeSmear * effectScale).coerceIn(0.0f, 1.00f)),
                    prismEdgeAngle = keepOrPreset("prismEdgeAngle", cur.prismEdgeAngle, p.prismEdgeAngle),
                    prismEdgeWidth = keepOrPreset("prismEdgeWidth", cur.prismEdgeWidth, p.prismEdgeWidth),
                    fractalEcho = keepOrPreset("fractalEcho", cur.fractalEcho, (p.fractalEcho * effectScale).coerceIn(0.0f, 1.00f)),
                    fractalEchoSpread = keepOrPreset("fractalEchoSpread", cur.fractalEchoSpread, p.fractalEchoSpread),
                    icmShutterBlur = keepOrPreset("icmShutterBlur", cur.icmShutterBlur, (p.icmShutterBlur * effectScale).coerceIn(0.0f, 1.00f)),
                    icmShutterAngle = keepOrPreset("icmShutterAngle", cur.icmShutterAngle, p.icmShutterAngle),
                    splitPrism = keepOrPreset("splitPrism", cur.splitPrism, (p.splitPrism * effectScale).coerceIn(0.0f, 1.00f)),
                    splitPrismAngle = keepOrPreset("splitPrismAngle", cur.splitPrismAngle, p.splitPrismAngle),
                    haloPrism = keepOrPreset("haloPrism", cur.haloPrism, (p.haloPrism * effectScale).coerceIn(0.0f, 1.00f)),
                    haloPrismCenter = keepOrPreset("haloPrismCenter", cur.haloPrismCenter, p.haloPrismCenter),
                    spectralPrism = keepOrPreset("spectralPrism", cur.spectralPrism, (p.spectralPrism * effectScale).coerceIn(0.0f, 1.00f)),
                    spectralPrismAngle = keepOrPreset("spectralPrismAngle", cur.spectralPrismAngle, p.spectralPrismAngle),
                    porcelainGloss = keepOrPreset("porcelainGloss", cur.porcelainGloss, (p.porcelainGloss * effectScale).coerceIn(0.0f, 1.00f)),
                    porcelainTint = keepOrPreset("porcelainTint", cur.porcelainTint, p.porcelainTint),
                    starDiffIntensity = keepOrPreset("starDiffIntensity", cur.starDiffIntensity, (p.starDiffIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    starDiffRays = keepOrPreset("starDiffRays", cur.starDiffRays, p.starDiffRays),
                    starDiffLength = keepOrPreset("starDiffLength", cur.starDiffLength, p.starDiffLength),
                    starDiffAngle = keepOrPreset("starDiffAngle", cur.starDiffAngle, p.starDiffAngle),
                    starDiffThreshold = keepOrPreset("starDiffThreshold", cur.starDiffThreshold, p.starDiffThreshold),
                    spectralCrossIntensity = keepOrPreset("spectralCrossIntensity", cur.spectralCrossIntensity, (p.spectralCrossIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    spectralCrossHiHue = keepOrPreset("spectralCrossHiHue", cur.spectralCrossHiHue, p.spectralCrossHiHue),
                    spectralCrossShHue = keepOrPreset("spectralCrossShHue", cur.spectralCrossShHue, p.spectralCrossShHue),
                    hologramIntensity = keepOrPreset("hologramIntensity", cur.hologramIntensity, (p.hologramIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    hologramSpectrum = keepOrPreset("hologramSpectrum", cur.hologramSpectrum, p.hologramSpectrum),
                    hologramReach = keepOrPreset("hologramReach", cur.hologramReach, p.hologramReach),
                    hologramPalette = keepOrPreset("hologramPalette", cur.hologramPalette, p.hologramPalette),
                    silkNetIntensity = keepOrPreset("silkNetIntensity", cur.silkNetIntensity, (p.silkNetIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    silkNetGrid = keepOrPreset("silkNetGrid", cur.silkNetGrid, (p.silkNetGrid * effectScale).coerceIn(0.0f, 1.00f)),
                    silkNetWarmth = keepOrPreset("silkNetWarmth", cur.silkNetWarmth, p.silkNetWarmth),
                    ccdFlashIntensity = keepOrPreset("ccdFlashIntensity", cur.ccdFlashIntensity, (p.ccdFlashIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    ccdVerticalSmear = keepOrPreset("ccdVerticalSmear", cur.ccdVerticalSmear, (p.ccdVerticalSmear * effectScale).coerceIn(0.0f, 1.00f)),
                    ccdFlashTone = keepOrPreset("ccdFlashTone", cur.ccdFlashTone, p.ccdFlashTone),
                    filmLeakIntensity = keepOrPreset("filmLeakIntensity", cur.filmLeakIntensity, (p.filmLeakIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    filmLeakPalette = keepOrPreset("filmLeakPalette", cur.filmLeakPalette, p.filmLeakPalette),
                    filmLeakAngle = keepOrPreset("filmLeakAngle", cur.filmLeakAngle, p.filmLeakAngle),
                    filmLeakSoftness = keepOrPreset("filmLeakSoftness", cur.filmLeakSoftness, p.filmLeakSoftness),
                    dreamcorePrismIntensity = keepOrPreset("dreamcorePrismIntensity", cur.dreamcorePrismIntensity, (p.dreamcorePrismIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    dreamcorePrismAngle = keepOrPreset("dreamcorePrismAngle", cur.dreamcorePrismAngle, p.dreamcorePrismAngle),
                    dreamcoreAuraIntensity = keepOrPreset("dreamcoreAuraIntensity", cur.dreamcoreAuraIntensity, (p.dreamcoreAuraIntensity * effectScale).coerceIn(0.0f, 1.00f)),
                    dreamcoreAuraStyle = keepOrPreset("dreamcoreAuraStyle", cur.dreamcoreAuraStyle, p.dreamcoreAuraStyle),
                    risographPrint = keepOrPreset("risographPrint", cur.risographPrint, (p.risographPrint * effectScale).coerceIn(0.0f, 1.00f)),
                    risographPalette = keepOrPreset("risographPalette", cur.risographPalette, p.risographPalette),
                    zineCopyPrint = keepOrPreset("zineCopyPrint", cur.zineCopyPrint, (p.zineCopyPrint * effectScale).coerceIn(0.0f, 1.00f)),
                    zineColorMode = keepOrPreset("zineColorMode", cur.zineColorMode, p.zineColorMode),
                    lithoPrint = keepOrPreset("lithoPrint", cur.lithoPrint, (p.lithoPrint * effectScale).coerceIn(0.0f, 1.00f)),
                    lithoToneMode = keepOrPreset("lithoToneMode", cur.lithoToneMode, p.lithoToneMode),
                    printScale = keepOrPreset("printScale", cur.printScale, p.printScale),
                    printShiftContrast = keepOrPreset("printShiftContrast", cur.printShiftContrast, p.printShiftContrast),
                    sabattierSolarize = keepOrPreset("sabattierSolarize", cur.sabattierSolarize, (p.sabattierSolarize * effectScale).coerceIn(0.0f, 1.00f)),
                    platinumPrint = keepOrPreset("platinumPrint", cur.platinumPrint, (p.platinumPrint * effectScale).coerceIn(0.0f, 1.00f)),
                    shutterTrail = keepOrPreset("shutterTrail", cur.shutterTrail, (p.shutterTrail * effectScale).coerceIn(0.0f, 1.00f)),
                    starburst = keepOrPreset("starburst", cur.starburst, (p.starburst * effectScale).coerceIn(0.0f, 1.00f)),
                    starburstRays = keepOrPreset("starburstRays", cur.starburstRays, p.starburstRays),
                    starburstLength = keepOrPreset("starburstLength", cur.starburstLength, p.starburstLength),
                    starburstAngle = keepOrPreset("starburstAngle", cur.starburstAngle, p.starburstAngle),
                    starburstThreshold = keepOrPreset("starburstThreshold", cur.starburstThreshold, p.starburstThreshold),
                    starburstColorMode = keepOrPreset("starburstColorMode", cur.starburstColorMode, p.starburstColorMode),
                    heliosSwirl = keepOrPreset("heliosSwirl", cur.heliosSwirl, (p.heliosSwirl * effectScale).coerceIn(0.0f, 1.00f)),
                    lomoAstigmatism = keepOrPreset("lomoAstigmatism", cur.lomoAstigmatism, (p.lomoAstigmatism * effectScale).coerceIn(0.0f, 1.00f)),
                    fisheyeOptics = keepOrPreset(
                        "fisheyeOptics",
                        cur.fisheyeOptics,
                        p.fisheyeOptics.copy(
                            strength = (p.fisheyeOptics.strength * effectScale).coerceIn(0.0f, 1.0f)
                        )
                    ),
                    galleryFrame = if (preserveManualOverrides || !preset.isUserRecipe) cur.galleryFrame else p.galleryFrame,
                    pushProcess = keepOrPreset("pushProcess", cur.pushProcess, (p.pushProcess * effectScale).coerceIn(-1.0f, 2.0f)),
                    filmRollOff = if (preserveManualOverrides) cur.filmRollOff else p.filmRollOff,
                    filmChemistry = keepOrPreset("filmChemistry", cur.filmChemistry, p.filmChemistry),
                    channelShiftIntensity = keepOrPreset("channelShiftIntensity", cur.channelShiftIntensity, (p.channelShiftIntensity * effectScale).coerceIn(0.0f, 1.25f)),
                    vignette = keepOrPreset("vignette", cur.vignette, (p.vignette * effectScale).coerceIn(-1.0f, 1.0f)),
                    vignetteSize = keepOrPreset("vignetteSize", cur.vignetteSize, p.vignetteSize),
                    vignetteAspectRatio = keepOrPreset("vignetteAspectRatio", cur.vignetteAspectRatio, p.vignetteAspectRatio),
                    vignetteFeather = keepOrPreset("vignetteFeather", cur.vignetteFeather, p.vignetteFeather),
                    devContrastBoost = keepOrPreset("devContrastBoost", cur.devContrastBoost, p.devContrastBoost),
                    devGamma = if (preserveManualOverrides) cur.devGamma else p.devGamma,
                    devColorSeparation = keepOrPreset("devColorSeparation", cur.devColorSeparation, p.devColorSeparation),
                    compWhitePoint = if (preserveManualOverrides) cur.compWhitePoint else p.compWhitePoint,
                    compTonalRange = if (preserveManualOverrides) cur.compTonalRange else p.compTonalRange,
                    compImpact = if (preserveManualOverrides) cur.compImpact else p.compImpact,
                    expandBlackPoint = if (preserveManualOverrides) cur.expandBlackPoint else p.expandBlackPoint,
                    expandWhitePoint = if (preserveManualOverrides) cur.expandWhitePoint else p.expandWhitePoint,
                    printPaperProfile = if (preserveManualOverrides) cur.printPaperProfile else p.printPaperProfile,
                    printTonalContrast = if (preserveManualOverrides) cur.printTonalContrast else p.printTonalContrast,
                    colorHeadYellowBlue = if (preserveManualOverrides) cur.colorHeadYellowBlue else p.colorHeadYellowBlue,
                    colorHeadMagentaGreen = if (preserveManualOverrides) cur.colorHeadMagentaGreen else p.colorHeadMagentaGreen,
                    colorHeadCyanRed = if (preserveManualOverrides) cur.colorHeadCyanRed else p.colorHeadCyanRed,
                    colorHeadShadowsTone = if (preserveManualOverrides) cur.colorHeadShadowsTone else p.colorHeadShadowsTone,
                    colorHeadMidtonesTone = if (preserveManualOverrides) cur.colorHeadMidtonesTone else p.colorHeadMidtonesTone,
                    colorHeadHighlightsTone = if (preserveManualOverrides) cur.colorHeadHighlightsTone else p.colorHeadHighlightsTone,
                    colorHeadPreserveExposure = if (preserveManualOverrides) cur.colorHeadPreserveExposure else p.colorHeadPreserveExposure,
                    exposure = if (preserveManualOverrides) cur.exposure else p.exposure,
                    brightness = if (preserveManualOverrides) cur.brightness else p.brightness,
                    contrast = if (preserveManualOverrides) cur.contrast else p.contrast,
                    clarity = if (preserveManualOverrides) cur.clarity else p.clarity,
                    dehaze = if (preserveManualOverrides) cur.dehaze else p.dehaze,
                    denoise = if (preserveManualOverrides) cur.denoise else p.denoise,
                    highlights = if (preserveManualOverrides) cur.highlights else p.highlights,
                    shadows = if (preserveManualOverrides) cur.shadows else p.shadows,
                    warmthShift = if (preserveManualOverrides) cur.warmthShift else p.warmthShift,
                    tintShift = if (preserveManualOverrides) cur.tintShift else p.tintShift,
                    saturation = if (preserveManualOverrides) cur.saturation else p.saturation,
                    colorDensity = if (preserveManualOverrides) cur.colorDensity else p.colorDensity,
                    subtractiveDepth = if (preserveManualOverrides) cur.subtractiveDepth else p.subtractiveDepth,
                    spotlightIntensity = if (preserveManualOverrides) cur.spotlightIntensity else p.spotlightIntensity,
                    spotlightRadius = if (preserveManualOverrides) cur.spotlightRadius else p.spotlightRadius,
                    spotlightX = if (preserveManualOverrides) cur.spotlightX else p.spotlightX,
                    spotlightY = if (preserveManualOverrides) cur.spotlightY else p.spotlightY,
                    fade = if (preserveManualOverrides) cur.fade else p.fade,
                    shadowTintR = if (preserveManualOverrides) cur.shadowTintR else p.shadowTintR,
                    shadowTintG = if (preserveManualOverrides) cur.shadowTintG else p.shadowTintG,
                    shadowTintB = if (preserveManualOverrides) cur.shadowTintB else p.shadowTintB,
                    highlightTintR = if (preserveManualOverrides) cur.highlightTintR else p.highlightTintR,
                    highlightTintG = if (preserveManualOverrides) cur.highlightTintG else p.highlightTintG,
                    highlightTintB = if (preserveManualOverrides) cur.highlightTintB else p.highlightTintB,
                    toneRotations = if (preserveManualOverrides) cur.toneRotations else p.toneRotations,
                    hslRedHue = if (preserveManualOverrides) cur.hslRedHue else p.hslRedHue,
                    hslRedSat = if (preserveManualOverrides) cur.hslRedSat else p.hslRedSat,
                    hslRedLum = if (preserveManualOverrides) cur.hslRedLum else p.hslRedLum,
                    hslOrangeHue = if (preserveManualOverrides) cur.hslOrangeHue else p.hslOrangeHue,
                    hslOrangeSat = if (preserveManualOverrides) cur.hslOrangeSat else p.hslOrangeSat,
                    hslOrangeLum = if (preserveManualOverrides) cur.hslOrangeLum else p.hslOrangeLum,
                    hslYellowHue = if (preserveManualOverrides) cur.hslYellowHue else p.hslYellowHue,
                    hslYellowSat = if (preserveManualOverrides) cur.hslYellowSat else p.hslYellowSat,
                    hslYellowLum = if (preserveManualOverrides) cur.hslYellowLum else p.hslYellowLum,
                    hslGreenHue = if (preserveManualOverrides) cur.hslGreenHue else p.hslGreenHue,
                    hslGreenSat = if (preserveManualOverrides) cur.hslGreenSat else p.hslGreenSat,
                    hslGreenLum = if (preserveManualOverrides) cur.hslGreenLum else p.hslGreenLum,
                    hslCyanHue = if (preserveManualOverrides) cur.hslCyanHue else p.hslCyanHue,
                    hslCyanSat = if (preserveManualOverrides) cur.hslCyanSat else p.hslCyanSat,
                    hslCyanLum = if (preserveManualOverrides) cur.hslCyanLum else p.hslCyanLum,
                    hslBlueHue = if (preserveManualOverrides) cur.hslBlueHue else p.hslBlueHue,
                    hslBlueSat = if (preserveManualOverrides) cur.hslBlueSat else p.hslBlueSat,
                    hslBlueLum = if (preserveManualOverrides) cur.hslBlueLum else p.hslBlueLum,
                    curveMasterBlack = if (preserveManualOverrides) cur.curveMasterBlack else p.curveMasterBlack,
                    curveMasterShadows = if (preserveManualOverrides) cur.curveMasterShadows else p.curveMasterShadows,
                    curveMasterMidtones = if (preserveManualOverrides) cur.curveMasterMidtones else p.curveMasterMidtones,
                    curveMasterHighlights = if (preserveManualOverrides) cur.curveMasterHighlights else p.curveMasterHighlights,
                    curveMasterWhite = if (preserveManualOverrides) cur.curveMasterWhite else p.curveMasterWhite,
                    curveRedBlack = if (preserveManualOverrides) cur.curveRedBlack else p.curveRedBlack,
                    curveRedShadows = if (preserveManualOverrides) cur.curveRedShadows else p.curveRedShadows,
                    curveRedMidtones = if (preserveManualOverrides) cur.curveRedMidtones else p.curveRedMidtones,
                    curveRedHighlights = if (preserveManualOverrides) cur.curveRedHighlights else p.curveRedHighlights,
                    curveRedWhite = if (preserveManualOverrides) cur.curveRedWhite else p.curveRedWhite,
                    curveGreenBlack = if (preserveManualOverrides) cur.curveGreenBlack else p.curveGreenBlack,
                    curveGreenShadows = if (preserveManualOverrides) cur.curveGreenShadows else p.curveGreenShadows,
                    curveGreenMidtones = if (preserveManualOverrides) cur.curveGreenMidtones else p.curveGreenMidtones,
                    curveGreenHighlights = if (preserveManualOverrides) cur.curveGreenHighlights else p.curveGreenHighlights,
                    curveGreenWhite = if (preserveManualOverrides) cur.curveGreenWhite else p.curveGreenWhite,
                    curveBlueBlack = if (preserveManualOverrides) cur.curveBlueBlack else p.curveBlueBlack,
                    curveBlueShadows = if (preserveManualOverrides) cur.curveBlueShadows else p.curveBlueShadows,
                    curveBlueMidtones = if (preserveManualOverrides) cur.curveBlueMidtones else p.curveBlueMidtones,
                    curveBlueHighlights = if (preserveManualOverrides) cur.curveBlueHighlights else p.curveBlueHighlights,
                    curveBlueWhite = if (preserveManualOverrides) cur.curveBlueWhite else p.curveBlueWhite
                )
            ).let { nextState ->
                val np = nextState.params
                val nextLensMode = if (np.isVintageOpticActive(nextState.selectedVintageOpticMode)) {
                    nextState.selectedVintageOpticMode
                } else {
                    VintageOpticMode.lensModes.firstOrNull { np.isVintageOpticActive(it) }
                        ?: nextState.selectedVintageOpticMode
                }
                val nextLensGroup = nextLensMode.lensGroup ?: nextState.selectedLensOpticsGroup
                val nextPrintMode = if (np.isVintageOpticActive(nextState.selectedLabPrintMode)) {
                    nextState.selectedLabPrintMode
                } else {
                    VintageOpticMode.unifiedPrintModes.firstOrNull { np.isVintageOpticActive(it) }
                        ?: nextState.selectedLabPrintMode
                }
                nextState.copy(
                    selectedLensOpticsGroup = nextLensGroup,
                    selectedVintageOpticMode = nextLensMode,
                    selectedLabPrintMode = nextPrintMode
                )
            }
        }
    }

    fun updateFilterIntensity(value: Float) = setFilterIntensity(value, continuous = true)

    private fun setFilterIntensity(value: Float, continuous: Boolean) {
        val clamped = value.coerceIn(0.0f, 1.25f)
        if (_uiState.value.params.filterIntensity == clamped) return
        bannerDismissJob?.cancel()
        recordUndoSnapshot(if (continuous) "filterIntensity" else null)
        _uiState.update { state ->
            val activePreset = if (state.activePresetId != "bypass_raw") {
                findLook(state.activePresetId, state)
            } else {
                null
            }
            val cur = state.params
            val overridden = state.overriddenParams
            val updatedParams = if (activePreset != null) {
                val p = activePreset.params
                val effectScale = if (activePreset.isUserRecipe) {
                    clamped / max(0.15f, p.filterIntensity)
                } else {
                    clamped
                }
                cur.copy(
                    filterIntensity = clamped,
                    halationIntensity = if ("halationIntensity" in overridden) cur.halationIntensity else (p.halationIntensity * effectScale).coerceIn(0.0f, 1.50f),
                    bloomIntensity = if ("bloomIntensity" in overridden) cur.bloomIntensity else (p.bloomIntensity * effectScale).coerceIn(0.0f, 1.50f),
                    dreamMist = if ("dreamMist" in overridden) cur.dreamMist else (p.dreamMist * effectScale).coerceIn(0.0f, 1.00f),
                    gelFloodIntensity = if ("gelFloodIntensity" in overridden) cur.gelFloodIntensity else (p.gelFloodIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    editorial = EditorialEffectsParams(
                        gelFloodSoftness = if ("gelFloodSoftness" in overridden) cur.gelFloodSoftness else p.gelFloodSoftness,
                        gelFloodBalance = if ("gelFloodBalance" in overridden) cur.gelFloodBalance else p.gelFloodBalance,
                        mistScatter = if ("mistScatter" in overridden) cur.mistScatter else p.mistScatter,
                        gelOffset = if ("gelOffset" in overridden) cur.gelOffset else p.gelOffset,
                        auraHaloIntensity = if ("auraHaloIntensity" in overridden) cur.auraHaloIntensity else (p.auraHaloIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        auraHaloRadius = if ("auraHaloRadius" in overridden) cur.auraHaloRadius else p.auraHaloRadius,
                        auraHaloSoftness = if ("auraHaloSoftness" in overridden) cur.auraHaloSoftness else p.auraHaloSoftness,
                        auraHaloPalette = if ("auraHaloPalette" in overridden) cur.auraHaloPalette else p.auraHaloPalette,
                        spectralFringeIntensity = if ("spectralFringeIntensity" in overridden) cur.spectralFringeIntensity else (p.spectralFringeIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        spectralFringeAngle = if ("spectralFringeAngle" in overridden) cur.spectralFringeAngle else p.spectralFringeAngle,
                        spectralFringeSpread = if ("spectralFringeSpread" in overridden) cur.spectralFringeSpread else p.spectralFringeSpread,
                        vaselineVeil = if ("vaselineVeil" in overridden) cur.vaselineVeil else (p.vaselineVeil * effectScale).coerceIn(0.0f, 1.00f),
                        grainChroma = if ("grainChroma" in overridden) cur.grainChroma else (p.grainChroma * effectScale).coerceIn(0.0f, 1.00f),
                        bandA = if ("bandA" in overridden) cur.editorial.bandA else p.editorial.bandA.scaled(effectScale),
                        bandB = if ("bandB" in overridden) cur.editorial.bandB else p.editorial.bandB.scaled(effectScale),
                        fluorescence = if ("fluorescence" in overridden) cur.editorial.fluorescence else p.editorial.fluorescence.scaled(effectScale),
                        lab = p.editorial.lab.applied(cur.editorial.lab, overridden, effectScale),
                        chemicalBath = if ("chemicalBath" in overridden) cur.editorial.chemicalBath else p.editorial.chemicalBath.scaled(effectScale),
                        emulsionTraces = if ("emulsionTraces" in overridden) cur.emulsionTraces else (p.emulsionTraces * effectScale).coerceIn(0.0f, 1.00f),
                        ortonSpillIntensity = if ("ortonSpillIntensity" in overridden) cur.ortonSpillIntensity else (p.ortonSpillIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        ortonSpillTone = if ("ortonSpillTone" in overridden) cur.ortonSpillTone else p.ortonSpillTone,
                        risoMisregistration = if ("risoMisregistration" in overridden) cur.risoMisregistration else (p.risoMisregistration * effectScale).coerceIn(0.0f, 1.00f),
                        flashFalloff = if ("flashFalloff" in overridden) cur.flashFalloff else (p.flashFalloff * effectScale).coerceIn(0.0f, 1.00f),
                        starDiffShape = if ("starDiffShape" in overridden) cur.starDiffShape else p.starDiffShape,
                        starDiffDispersion = if ("starDiffDispersion" in overridden) cur.starDiffDispersion else p.starDiffDispersion,
                        starDiffSoftness = if ("starDiffSoftness" in overridden) cur.starDiffSoftness else p.starDiffSoftness,
                        pointIsolation = if ("pointIsolation" in overridden) cur.pointIsolation else p.pointIsolation,
                        starDiffTone = if ("starDiffTone" in overridden) cur.starDiffTone else p.starDiffTone,
                        frostedGlassPattern = if ("frostedGlassPattern" in overridden) cur.frostedGlassPattern else p.frostedGlassPattern,
                        frostedGlassScale = if ("frostedGlassScale" in overridden) cur.frostedGlassScale else p.frostedGlassScale,
                        frostedGlassAngle = if ("frostedGlassAngle" in overridden) cur.frostedGlassAngle else p.frostedGlassAngle,
                        retroPixelIntensity = if ("retroPixelIntensity" in overridden) cur.retroPixelIntensity else (p.retroPixelIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        retroPixelScale = if ("retroPixelScale" in overridden) cur.retroPixelScale else p.retroPixelScale,
                        retroPixelDither = if ("retroPixelDither" in overridden) cur.retroPixelDither else p.retroPixelDither,
                        retroPixelPalette = if ("retroPixelPalette" in overridden) cur.retroPixelPalette else p.retroPixelPalette,
                        crtIntensity = if ("crtIntensity" in overridden) cur.crtIntensity else (p.crtIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        crtPitch = if ("crtPitch" in overridden) cur.crtPitch else p.crtPitch,
                        crtGlow = if ("crtGlow" in overridden) cur.crtGlow else p.crtGlow,
                        crtStyle = if ("crtStyle" in overridden) cur.crtStyle else p.crtStyle,
                        y2kLcdIntensity = if ("y2kLcdIntensity" in overridden) cur.y2kLcdIntensity else (p.y2kLcdIntensity * effectScale).coerceIn(0.0f, 1.00f),
                        y2kLcdScale = if ("y2kLcdScale" in overridden) cur.y2kLcdScale else p.y2kLcdScale,
                        y2kLcdGlare = if ("y2kLcdGlare" in overridden) cur.y2kLcdGlare else p.y2kLcdGlare,
                        y2kLcdStyle = if ("y2kLcdStyle" in overridden) cur.y2kLcdStyle else p.y2kLcdStyle,
                        customLutIntensity = cur.customLutIntensity
                    ),
                    grainAmount = if ("grainAmount" in overridden) cur.grainAmount else (p.grainAmount * effectScale).coerceIn(0.0f, 1.00f),
                    sharpness = if ("sharpness" in overridden) cur.sharpness else (p.sharpness * effectScale).coerceIn(0.0f, 1.00f),
                    chromaticAberration = if ("chromaticAberration" in overridden) cur.chromaticAberration else (p.chromaticAberration * effectScale).coerceIn(0.0f, 1.00f),
                    anamorphicStreak = if ("anamorphicStreak" in overridden) cur.anamorphicStreak else (p.anamorphicStreak * effectScale).coerceIn(0.0f, 1.00f),
                    telecineTexture = if ("telecineTexture" in overridden) cur.telecineTexture else (p.telecineTexture * effectScale).coerceIn(0.0f, 1.00f),
                    bleachBypass = if ("bleachBypass" in overridden) cur.bleachBypass else (p.bleachBypass * effectScale).coerceIn(0.0f, 1.00f),
                    autochromeStarch = if ("autochromeStarch" in overridden) cur.autochromeStarch else (p.autochromeStarch * effectScale).coerceIn(0.0f, 1.00f),
                    collodionPlate = if ("collodionPlate" in overridden) cur.collodionPlate else (p.collodionPlate * effectScale).coerceIn(0.0f, 1.00f),
                    dyeTransfer = if ("dyeTransfer" in overridden) cur.dyeTransfer else (p.dyeTransfer * effectScale).coerceIn(0.0f, 1.00f),
                    vhsChromaSmear = if ("vhsChromaSmear" in overridden) cur.vhsChromaSmear else (p.vhsChromaSmear * effectScale).coerceIn(0.0f, 1.00f),
                    vhsLumaSharpen = if ("vhsLumaSharpen" in overridden) cur.vhsLumaSharpen else (p.vhsLumaSharpen * effectScale).coerceIn(0.0f, 1.00f),
                    vhsChromaNoise = if ("vhsChromaNoise" in overridden) cur.vhsChromaNoise else (p.vhsChromaNoise * effectScale).coerceIn(0.0f, 1.00f),
                    vhsLineJitter = if ("vhsLineJitter" in overridden) cur.vhsLineJitter else (p.vhsLineJitter * effectScale).coerceIn(0.0f, 1.00f),
                    vhsTapeFloor = if ("vhsTapeFloor" in overridden) cur.vhsTapeFloor else (p.vhsTapeFloor * effectScale).coerceIn(0.0f, 1.00f),
                    vhsFloorTint = if ("vhsFloorTint" in overridden) cur.vhsFloorTint else p.vhsFloorTint,
                    offsetPrintScreen = if ("offsetPrintScreen" in overridden) cur.offsetPrintScreen else (p.offsetPrintScreen * effectScale).coerceIn(0.0f, 1.00f),
                    edgeGlowIntensity = if ("edgeGlowIntensity" in overridden) cur.edgeGlowIntensity else (p.edgeGlowIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    edgeGlowStyle = if ("edgeGlowStyle" in overridden) cur.edgeGlowStyle else p.edgeGlowStyle,
                    verticalPrismFlare = if ("verticalPrismFlare" in overridden) cur.verticalPrismFlare else (p.verticalPrismFlare * effectScale).coerceIn(0.0f, 1.00f),
                    softFocusDiffusion = if ("softFocusDiffusion" in overridden) cur.softFocusDiffusion else (p.softFocusDiffusion * effectScale).coerceIn(0.0f, 1.00f),
                    stepPrintGhost = if ("stepPrintGhost" in overridden) cur.stepPrintGhost else (p.stepPrintGhost * effectScale).coerceIn(0.0f, 1.00f),
                    verticalGlassStreak = if ("verticalGlassStreak" in overridden) cur.verticalGlassStreak else (p.verticalGlassStreak * effectScale).coerceIn(0.0f, 1.00f),
                    causticGlint = if ("causticGlint" in overridden) cur.causticGlint else (p.causticGlint * effectScale).coerceIn(0.0f, 1.00f),
                    frostedGlass = if ("frostedGlass" in overridden) cur.frostedGlass else (p.frostedGlass * effectScale).coerceIn(0.0f, 1.00f),
                    rainyGlassIntensity = if ("rainyGlassIntensity" in overridden) cur.rainyGlassIntensity else (p.rainyGlassIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    rainyGlassCenter = if ("rainyGlassCenter" in overridden) cur.rainyGlassCenter else p.rainyGlassCenter,
                    rainyGlassGlow = if ("rainyGlassGlow" in overridden) cur.rainyGlassGlow else p.rainyGlassGlow,
                    rainyGlassTone = if ("rainyGlassTone" in overridden) cur.rainyGlassTone else p.rainyGlassTone,
                    liquidChromeIntensity = if ("liquidChromeIntensity" in overridden) cur.liquidChromeIntensity else (p.liquidChromeIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    liquidChromeScale = if ("liquidChromeScale" in overridden) cur.liquidChromeScale else p.liquidChromeScale,
                    liquidChromeMetal = if ("liquidChromeMetal" in overridden) cur.liquidChromeMetal else p.liquidChromeMetal,
                    liquidChromeStyle = if ("liquidChromeStyle" in overridden) cur.liquidChromeStyle else p.liquidChromeStyle,
                    prismEdgeSmear = if ("prismEdgeSmear" in overridden) cur.prismEdgeSmear else (p.prismEdgeSmear * effectScale).coerceIn(0.0f, 1.00f),
                    prismEdgeAngle = if ("prismEdgeAngle" in overridden) cur.prismEdgeAngle else p.prismEdgeAngle,
                    prismEdgeWidth = if ("prismEdgeWidth" in overridden) cur.prismEdgeWidth else p.prismEdgeWidth,
                    fractalEcho = if ("fractalEcho" in overridden) cur.fractalEcho else (p.fractalEcho * effectScale).coerceIn(0.0f, 1.00f),
                    fractalEchoSpread = if ("fractalEchoSpread" in overridden) cur.fractalEchoSpread else p.fractalEchoSpread,
                    icmShutterBlur = if ("icmShutterBlur" in overridden) cur.icmShutterBlur else (p.icmShutterBlur * effectScale).coerceIn(0.0f, 1.00f),
                    icmShutterAngle = if ("icmShutterAngle" in overridden) cur.icmShutterAngle else p.icmShutterAngle,
                    splitPrism = if ("splitPrism" in overridden) cur.splitPrism else (p.splitPrism * effectScale).coerceIn(0.0f, 1.00f),
                    splitPrismAngle = if ("splitPrismAngle" in overridden) cur.splitPrismAngle else p.splitPrismAngle,
                    haloPrism = if ("haloPrism" in overridden) cur.haloPrism else (p.haloPrism * effectScale).coerceIn(0.0f, 1.00f),
                    haloPrismCenter = if ("haloPrismCenter" in overridden) cur.haloPrismCenter else p.haloPrismCenter,
                    spectralPrism = if ("spectralPrism" in overridden) cur.spectralPrism else (p.spectralPrism * effectScale).coerceIn(0.0f, 1.00f),
                    spectralPrismAngle = if ("spectralPrismAngle" in overridden) cur.spectralPrismAngle else p.spectralPrismAngle,
                    porcelainGloss = if ("porcelainGloss" in overridden) cur.porcelainGloss else (p.porcelainGloss * effectScale).coerceIn(0.0f, 1.00f),
                    porcelainTint = if ("porcelainTint" in overridden) cur.porcelainTint else p.porcelainTint,
                    starDiffIntensity = if ("starDiffIntensity" in overridden) cur.starDiffIntensity else (p.starDiffIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    starDiffRays = if ("starDiffRays" in overridden) cur.starDiffRays else p.starDiffRays,
                    starDiffLength = if ("starDiffLength" in overridden) cur.starDiffLength else p.starDiffLength,
                    starDiffAngle = if ("starDiffAngle" in overridden) cur.starDiffAngle else p.starDiffAngle,
                    starDiffThreshold = if ("starDiffThreshold" in overridden) cur.starDiffThreshold else p.starDiffThreshold,
                    spectralCrossIntensity = if ("spectralCrossIntensity" in overridden) cur.spectralCrossIntensity else (p.spectralCrossIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    spectralCrossHiHue = if ("spectralCrossHiHue" in overridden) cur.spectralCrossHiHue else p.spectralCrossHiHue,
                    spectralCrossShHue = if ("spectralCrossShHue" in overridden) cur.spectralCrossShHue else p.spectralCrossShHue,
                    hologramIntensity = if ("hologramIntensity" in overridden) cur.hologramIntensity else (p.hologramIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    hologramSpectrum = if ("hologramSpectrum" in overridden) cur.hologramSpectrum else p.hologramSpectrum,
                    hologramReach = if ("hologramReach" in overridden) cur.hologramReach else p.hologramReach,
                    hologramPalette = if ("hologramPalette" in overridden) cur.hologramPalette else p.hologramPalette,
                    silkNetIntensity = if ("silkNetIntensity" in overridden) cur.silkNetIntensity else (p.silkNetIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    silkNetGrid = if ("silkNetGrid" in overridden) cur.silkNetGrid else (p.silkNetGrid * effectScale).coerceIn(0.0f, 1.00f),
                    silkNetWarmth = if ("silkNetWarmth" in overridden) cur.silkNetWarmth else p.silkNetWarmth,
                    ccdFlashIntensity = if ("ccdFlashIntensity" in overridden) cur.ccdFlashIntensity else (p.ccdFlashIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    ccdVerticalSmear = if ("ccdVerticalSmear" in overridden) cur.ccdVerticalSmear else (p.ccdVerticalSmear * effectScale).coerceIn(0.0f, 1.00f),
                    ccdFlashTone = if ("ccdFlashTone" in overridden) cur.ccdFlashTone else p.ccdFlashTone,
                    filmLeakIntensity = if ("filmLeakIntensity" in overridden) cur.filmLeakIntensity else (p.filmLeakIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    filmLeakPalette = if ("filmLeakPalette" in overridden) cur.filmLeakPalette else p.filmLeakPalette,
                    filmLeakAngle = if ("filmLeakAngle" in overridden) cur.filmLeakAngle else p.filmLeakAngle,
                    filmLeakSoftness = if ("filmLeakSoftness" in overridden) cur.filmLeakSoftness else p.filmLeakSoftness,
                    dreamcorePrismIntensity = if ("dreamcorePrismIntensity" in overridden) cur.dreamcorePrismIntensity else (p.dreamcorePrismIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    dreamcorePrismAngle = if ("dreamcorePrismAngle" in overridden) cur.dreamcorePrismAngle else p.dreamcorePrismAngle,
                    dreamcoreAuraIntensity = if ("dreamcoreAuraIntensity" in overridden) cur.dreamcoreAuraIntensity else (p.dreamcoreAuraIntensity * effectScale).coerceIn(0.0f, 1.00f),
                    dreamcoreAuraStyle = if ("dreamcoreAuraStyle" in overridden) cur.dreamcoreAuraStyle else p.dreamcoreAuraStyle,
                    risographPrint = if ("risographPrint" in overridden) cur.risographPrint else (p.risographPrint * effectScale).coerceIn(0.0f, 1.00f),
                    risographPalette = if ("risographPalette" in overridden) cur.risographPalette else p.risographPalette,
                    zineCopyPrint = if ("zineCopyPrint" in overridden) cur.zineCopyPrint else (p.zineCopyPrint * effectScale).coerceIn(0.0f, 1.00f),
                    zineColorMode = if ("zineColorMode" in overridden) cur.zineColorMode else p.zineColorMode,
                    lithoPrint = if ("lithoPrint" in overridden) cur.lithoPrint else (p.lithoPrint * effectScale).coerceIn(0.0f, 1.00f),
                    lithoToneMode = if ("lithoToneMode" in overridden) cur.lithoToneMode else p.lithoToneMode,
                    printScale = if ("printScale" in overridden) cur.printScale else p.printScale,
                    printShiftContrast = if ("printShiftContrast" in overridden) cur.printShiftContrast else p.printShiftContrast,
                    sabattierSolarize = if ("sabattierSolarize" in overridden) cur.sabattierSolarize else (p.sabattierSolarize * effectScale).coerceIn(0.0f, 1.00f),
                    fisheyeOptics = if ("fisheyeOptics" in overridden) cur.fisheyeOptics else p.fisheyeOptics.copy(
                        strength = (p.fisheyeOptics.strength * effectScale).coerceIn(0.0f, 1.00f)
                    ),
                    platinumPrint = if ("platinumPrint" in overridden) cur.platinumPrint else (p.platinumPrint * effectScale).coerceIn(0.0f, 1.00f),
                    shutterTrail = if ("shutterTrail" in overridden) cur.shutterTrail else (p.shutterTrail * effectScale).coerceIn(0.0f, 1.00f),
                    starburst = if ("starburst" in overridden) cur.starburst else (p.starburst * effectScale).coerceIn(0.0f, 1.00f),
                    heliosSwirl = if ("heliosSwirl" in overridden) cur.heliosSwirl else (p.heliosSwirl * effectScale).coerceIn(0.0f, 1.00f),
                    lomoAstigmatism = if ("lomoAstigmatism" in overridden) cur.lomoAstigmatism else (p.lomoAstigmatism * effectScale).coerceIn(0.0f, 1.00f),
                    pushProcess = if ("pushProcess" in overridden) cur.pushProcess else (p.pushProcess * effectScale).coerceIn(-1.0f, 2.0f),
                    channelShiftIntensity = if ("channelShiftIntensity" in overridden) cur.channelShiftIntensity else (p.channelShiftIntensity * effectScale).coerceIn(0.0f, 1.25f),
                    vignette = if ("vignette" in overridden) cur.vignette else (p.vignette * effectScale).coerceIn(-1.0f, 1.0f)
                )
            } else {
                cur.copy(
                    filterIntensity = clamped
                )
            }
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = updatedParams
            )
        }
    }

    /**
     * Canonical list of presets visible in the current category and search query.
     * Shared by the preset grid, auto-scroll synchronization, and prev/next preset stepping.
     */
    fun visiblePresetsFor(state: FortnoxUiState = _uiState.value): List<FilmPreset> {
        val archived = state.archivedPresetIds
        val visibleRecipes = if (archived.isEmpty()) {
            state.userRecipes
        } else {
            state.userRecipes.filterNot { archived.contains(it.id) }
        }
        val visibleCatalog = if (archived.isEmpty()) {
            presets
        } else {
            presets.filter { it.id == "bypass_raw" || !archived.contains(it.id) }
        }
        val byCategory = when (state.selectedPresetCategory) {
            PresetCategory.ALL -> if (visibleRecipes.isEmpty()) visibleCatalog else visibleRecipes + visibleCatalog
            PresetCategory.FAVORITES -> (visibleRecipes + visibleCatalog).filter { state.favoritePresetIds.contains(it.id) }
            PresetCategory.RECIPES -> visibleRecipes
            else -> visibleCatalog.filter { it.category == state.selectedPresetCategory || it.id == "bypass_raw" }
        }
        val query = state.presetSearchQuery.trim()
        return if (query.isEmpty()) {
            byCategory
        } else {
            byCategory.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.previousName?.contains(query, ignoreCase = true) == true ||
                    it.subtitle.contains(query, ignoreCase = true) ||
                    it.stockCode.contains(query, ignoreCase = true)
            }
        }
    }

    /**
     * Steps to the previous or next preset/filter in the currently visible category/search list.
     */
    fun stepActivePreset(delta: Int) {
        val state = _uiState.value
        val filtered = visiblePresetsFor(state)
        if (filtered.isEmpty()) {
            postTransientBanner("В этой категории нет пресетов", 1400L)
            return
        }
        val currentId = if (state.activePresetId != "bypass_raw") state.activePresetId else state.activeFilterId
        val curIdx = filtered.indexOfFirst { it.id == currentId }.let { if (it < 0) 0 else it }
        val nextIdx = (curIdx + delta + filtered.size) % filtered.size
        val targetPreset = filtered[nextIdx]
        applyFilterOrPreset(targetPreset)
        postTransientBanner("${targetPreset.name} (${nextIdx + 1}/${filtered.size})", 1200L)
    }

    // Halation Color Palette & Quick Optical Profiles
    fun selectHalationColorMode(mode: HalationColorMode) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val autoBoost = cur.halationIntensity < 0.05f
            val nextOverrides = state.overriddenParams + if (autoBoost) {
                setOf("halationColorMode", "halationIntensity")
            } else {
                setOf("halationColorMode")
            }
            state.copy(
                overriddenParams = nextOverrides,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = cur.copy(
                    halationColorMode = mode,
                    halationIntensity = if (autoBoost) 0.64f else cur.halationIntensity,
                    bypassHalation = false
                )
            )
        }
    }

    // Selectable 9-Mode Optical Bloom & Glow Profiles
    fun selectBloomGlowMode(mode: BloomGlowMode) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val defaultIntensity = when (mode) {
                BloomGlowMode.NATIVE_LIGHT -> 0.58f
                BloomGlowMode.SPECTRAL_BLEED -> 0.68f
                BloomGlowMode.PRO_MIST -> 0.56f
                BloomGlowMode.ORTON_DREAM -> 0.72f
                BloomGlowMode.CYBER_NEON -> 0.64f
                BloomGlowMode.ANGELIC_SILK -> 0.62f
                BloomGlowMode.PEARL_OPAL -> 0.64f
                BloomGlowMode.GOLD_HOUR -> 0.60f
                BloomGlowMode.CRYSTAL_MIST -> 0.64f
                BloomGlowMode.EMBER_SPILL -> 0.52f
                BloomGlowMode.GILT_EDGE -> 0.68f
            }
            val defaultMist = when (mode) {
                BloomGlowMode.EMBER_SPILL, BloomGlowMode.GILT_EDGE -> 0f
                BloomGlowMode.ORTON_DREAM -> 0.36f
                BloomGlowMode.SPECTRAL_BLEED -> 0.24f
                BloomGlowMode.ANGELIC_SILK -> 0.22f
                BloomGlowMode.PEARL_OPAL -> 0.20f
                BloomGlowMode.GOLD_HOUR -> 0.18f
                else -> 0.14f
            }
            val boostIntensity = cur.bloomIntensity < 0.05f
            val boostMist = defaultMist > 0f && cur.dreamMist < 0.02f
            val extraOverrides = buildSet {
                add("bloomGlowMode")
                if (boostIntensity) add("bloomIntensity")
                if (boostMist) add("dreamMist")
            }
            state.copy(
                overriddenParams = state.overriddenParams + extraOverrides,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = cur.copy(
                    bloomGlowMode = mode,
                    bloomIntensity = if (boostIntensity) defaultIntensity else cur.bloomIntensity,
                    dreamMist = if (boostMist) defaultMist else cur.dreamMist,
                    bypassBloom = false
                )
            )
        }
    }

    // Basic Light, Tone, Clarity, Density, Skin-Tone & Split-Tone Updates
    fun updateExposure(value: Float) = updateOpticalParams("exposure") {
        copy(exposure = value.coerceIn(-1.0f, 1.0f))
    }

    fun updateBrightness(value: Float) = updateOpticalParams("brightness") {
        copy(brightness = value.coerceIn(-0.50f, 0.50f))
    }

    fun updateContrast(value: Float) = updateOpticalParams("contrast") {
        copy(contrast = value.coerceIn(-0.50f, 0.50f))
    }

    fun updateClarity(value: Float) = updateOpticalParams("clarity") {
        copy(clarity = value.coerceIn(-0.50f, 0.50f))
    }

    fun updateDehaze(value: Float) = updateOpticalParams("dehaze") {
        copy(dehaze = value.coerceIn(-0.60f, 0.80f))
    }

    fun updateDenoise(value: Float) = updateOpticalParams("denoise") {
        copy(denoise = value.coerceIn(0.0f, 1.0f))
    }

    fun updateHighlights(value: Float) = updateOpticalParams("highlights") {
        copy(highlights = value.coerceIn(-0.50f, 0.50f))
    }

    fun updateShadows(value: Float) = updateOpticalParams("shadows") {
        copy(shadows = value.coerceIn(-0.50f, 0.50f))
    }

    fun updateSaturation(value: Float) = updateOpticalParams("saturation") {
        copy(saturation = value.coerceIn(0.0f, 1.80f))
    }

    fun updateColorDensity(value: Float) = updateOpticalParams("colorDensity") {
        copy(colorDensity = value.coerceIn(-0.50f, 0.80f))
    }

    fun updateSubtractiveDepth(value: Float) = updateOpticalParams("subtractiveDepth") {
        copy(subtractiveDepth = value.coerceIn(0.0f, 1.0f))
    }

    // =========================================================================
    // INTERACTIVE SPOTLIGHT ("АКЦЕНТ")
    // =========================================================================

    fun updateSpotlightIntensity(value: Float) = updateOpticalParams("spotlightIntensity") {
        copy(spotlightIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSpotlightRadius(value: Float) = updateOpticalParams("spotlightRadius") {
        copy(
            spotlightRadius = value.coerceIn(0.18f, 0.95f),
            spotlightIntensity = if (spotlightIntensity < 0.02f) 0.42f else spotlightIntensity
        )
    }

    fun cancelSpotlightPlacement() {
        _uiState.update { if (it.isSpotlightPlacementActive) it.copy(isSpotlightPlacementActive = false) else it }
    }

    fun toggleSpotlightPlacement() {
        val state = _uiState.value
        if (state.bitmap == null) {
            postTransientBanner("Сначала откройте фото", 1600L)
            return
        }
        val next = !state.isSpotlightPlacementActive
        _uiState.update {
            it.copy(isSpotlightPlacementActive = next)
        }
        if (next) {
            postTransientBanner("Коснитесь фото, чтобы поставить акцент", 2200L)
        }
    }

    fun setSpotlightCenterAtPoint(normX: Float, normY: Float) {
        val x = normX.coerceIn(0.05f, 0.95f)
        val y = normY.coerceIn(0.05f, 0.95f)
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            state.copy(
                isSpotlightPlacementActive = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = cur.copy(
                    spotlightX = x,
                    spotlightY = y,
                    spotlightIntensity = if (cur.spotlightIntensity < 0.05f) 0.45f else cur.spotlightIntensity
                )
            )
        }
        postTransientBanner("Акцент установлен", 1500L)
    }

    fun resetSpotlight() {
        _uiState.update { it.copy(isSpotlightPlacementActive = false) }
        updateOpticalParams(continuousKey = null) {
            copy(
                spotlightIntensity = 0.0f,
                spotlightRadius = 0.45f,
                spotlightX = 0.50f,
                spotlightY = 0.45f
            )
        }
        postTransientBanner("Световой акцент сброшен", 1400L)
    }

    fun updateWarmthShift(value: Float) = updateOpticalParams("warmthShift") {
        copy(warmthShift = value.coerceIn(-1.0f, 1.0f))
    }

    fun updateTintShift(value: Float) = updateOpticalParams("tintShift") {
        copy(tintShift = value.coerceIn(-1.0f, 1.0f))
    }

    fun updateFade(value: Float) = updateOpticalParams("fade") {
        copy(fade = value.coerceIn(0.0f, 0.50f))
    }

    fun applyShadowTonePalette(palette: SplitTonePalette) = updateOpticalParams(continuousKey = null) {
        copy(
            shadowTintR = palette.r,
            shadowTintG = palette.g,
            shadowTintB = palette.b
        )
    }

    fun applyHighlightTonePalette(palette: SplitTonePalette) = updateOpticalParams(continuousKey = null) {
        copy(
            highlightTintR = palette.r,
            highlightTintG = palette.g,
            highlightTintB = palette.b
        )
    }

    fun updateShadowTintR(value: Float) = updateOpticalParams("shadowTintR") {
        copy(shadowTintR = value.coerceIn(-0.25f, 0.25f))
    }

    fun updateShadowTintG(value: Float) = updateOpticalParams("shadowTintG") {
        copy(shadowTintG = value.coerceIn(-0.25f, 0.25f))
    }

    fun updateShadowTintB(value: Float) = updateOpticalParams("shadowTintB") {
        copy(shadowTintB = value.coerceIn(-0.25f, 0.25f))
    }

    fun updateHighlightTintR(value: Float) = updateOpticalParams("highlightTintR") {
        copy(highlightTintR = value.coerceIn(-0.25f, 0.25f))
    }

    fun updateHighlightTintG(value: Float) = updateOpticalParams("highlightTintG") {
        copy(highlightTintG = value.coerceIn(-0.25f, 0.25f))
    }

    fun updateHighlightTintB(value: Float) = updateOpticalParams("highlightTintB") {
        copy(highlightTintB = value.coerceIn(-0.25f, 0.25f))
    }

    fun resetSplitToning() {
        updateOpticalParams(continuousKey = null) {
            copy(
                shadowTintR = 0.0f,
                shadowTintG = 0.0f,
                shadowTintB = 0.0f,
                highlightTintR = 0.0f,
                highlightTintG = 0.0f,
                highlightTintB = 0.0f
            )
        }
        postTransientBanner("Тонирование сброшено", 1400L)
    }

    /**
     * Fast Auto-Light balance using average luminance sampled from a 64x64 downscaled bitmap.
     */
    fun autoBalanceLight() {
        val bmp = _uiState.value.bitmap
        if (bmp == null || bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) {
            postTransientBanner("Сначала откройте фото", 1600L)
            return
        }

        val sampleSize = 64
        val scaled = if (bmp.width == sampleSize && bmp.height == sampleSize) {
            bmp
        } else {
            Bitmap.createScaledBitmap(bmp, sampleSize, sampleSize, true)
        }

        val totalPixels = sampleSize * sampleSize
        val pixels = IntArray(totalPixels)
        scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
        if (scaled !== bmp && !scaled.isRecycled) {
            scaled.recycle()
        }

        var lumaSum = 0.0
        var shadowCount = 0.0
        var highlightCount = 0.0
        var coverage = 0.0
        for (pixel in pixels) {
            val alpha = (pixel ushr 24) / 255.0
            if (alpha == 0.0) continue
            coverage += alpha
            val r = ((pixel shr 16) and 0xFF) / 255f
            val g = ((pixel shr 8) and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f
            val luma = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
            lumaSum += luma * alpha
            if (luma < 0.25f) shadowCount += alpha
            if (luma > 0.75f) highlightCount += alpha
        }

        if (coverage == 0.0) return
        val meanLuma = (lumaSum / coverage).toFloat().coerceIn(0f, 1f)
        val shadowWeight = shadowCount.toFloat() / coverage.toFloat()
        val highlightWeight = highlightCount.toFloat() / coverage.toFloat()

        val targetExposure = ((0.48f - meanLuma) * 0.55f).coerceIn(-0.30f, 0.30f)
        val autoShadows = if (shadowWeight > 0.35f) 0.14f else 0.08f
        val autoHighlights = if (highlightWeight > 0.25f) -0.12f else -0.04f

        val current = _uiState.value.params
        val balanced = current.copy(
            exposure = targetExposure, brightness = 0.02f, contrast = 0.10f, clarity = 0.05f,
            highlights = autoHighlights, shadows = autoShadows
        )
        if (balanced == current) return
        updateOpticalParams { balanced }
        postTransientBanner("Свет настроен", 1600L)
    }

    fun resetLightParameters() {
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                isSpotlightPlacementActive = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                overriddenParams = state.overriddenParams + "sharpness",
                params = state.params.copy(
                    exposure = 0.0f,
                    brightness = 0.0f,
                    contrast = 0.0f,
                    sharpness = 0.0f,
                    clarity = 0.0f,
                    dehaze = 0.0f,
                    denoise = 0.0f,
                    highlights = 0.0f,
                    shadows = 0.0f,
                    spotlightIntensity = 0.0f,
                    spotlightRadius = 0.45f,
                    spotlightX = 0.50f,
                    spotlightY = 0.45f,
                    fade = 0.0f,
                    curveMasterBlack = 0.0f,
                    curveMasterShadows = 0.25f,
                    curveMasterMidtones = 0.50f,
                    curveMasterHighlights = 0.75f,
                    curveMasterWhite = 1.0f,
                    curveRedBlack = 0.0f,
                    curveRedShadows = 0.25f,
                    curveRedMidtones = 0.50f,
                    curveRedHighlights = 0.75f,
                    curveRedWhite = 1.0f,
                    curveGreenBlack = 0.0f,
                    curveGreenShadows = 0.25f,
                    curveGreenMidtones = 0.50f,
                    curveGreenHighlights = 0.75f,
                    curveGreenWhite = 1.0f,
                    curveBlueBlack = 0.0f,
                    curveBlueShadows = 0.25f,
                    curveBlueMidtones = 0.50f,
                    curveBlueHighlights = 0.75f,
                    curveBlueWhite = 1.0f
                )
            )
        }
        postTransientBanner("Настройки света сброшены", 1500L)
    }

    fun resetColorParameters() {
        importLutJob?.cancel()
        updateOpticalParams(
            continuousKey = null,
            "filmChemistry", "channelShiftIntensity", "devContrastBoost", "devColorSeparation",
            "spectralCrossIntensity", "spectralCrossHiHue", "spectralCrossShHue"
        ) {
            copy(
                filmChemistry = 0.0f,
                channelShiftIntensity = 0.0f,
                devContrastBoost = 0.0f,
                devColorSeparation = 0.0f,
                warmthShift = 0.0f,
                tintShift = 0.0f,
                saturation = 1.0f,
                colorDensity = 0.0f,
                subtractiveDepth = 0.0f,
                shadowTintR = 0.0f,
                shadowTintG = 0.0f,
                shadowTintB = 0.0f,
                highlightTintR = 0.0f,
                highlightTintG = 0.0f,
                highlightTintB = 0.0f,
                spectralCrossIntensity = 0.0f,
                spectralCrossHiHue = 0.0f,
                spectralCrossShHue = 0.0f,
                toneRotations = emptyMap(),
                hslRedHue = 0.0f, hslRedSat = 0.0f, hslRedLum = 0.0f,
                hslOrangeHue = 0.0f, hslOrangeSat = 0.0f, hslOrangeLum = 0.0f,
                hslYellowHue = 0.0f, hslYellowSat = 0.0f, hslYellowLum = 0.0f,
                hslGreenHue = 0.0f, hslGreenSat = 0.0f, hslGreenLum = 0.0f,
                hslCyanHue = 0.0f, hslCyanSat = 0.0f, hslCyanLum = 0.0f,
                hslBlueHue = 0.0f, hslBlueSat = 0.0f, hslBlueLum = 0.0f,
                editorial = editorial.copy(customLutIntensity = 0.0f)
            )
        }
        postTransientBanner("Настройки цвета сброшены", 1500L)
    }

    // -------------------------------------------------------------------------
    // 3D LUT (.cube) Import, Strength Control & GPU Bake Export
    // -------------------------------------------------------------------------

    fun importCubeLutFromUri(context: Context, uri: Uri) {
        val app = context.applicationContext
        importLutJob?.cancel()
        importLutJob = viewModelScope.launch {
            val parseResult = withContext(Dispatchers.IO) {
                Lut3dEngine.parseCubeFromUri(app, uri)
            }
            parseResult.onSuccess { lut ->
                recordUndoSnapshot()
                _uiState.update { state ->
                    state.copy(
                        customLut = lut,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        params = state.params.copy(
                            editorial = state.params.editorial.copy(customLutIntensity = 1.0f)
                        )
                    )
                }
                postTransientBanner("LUT загружен: ${lut.title}", 2200L)
            }.onFailure { err ->
                val reason = err.message?.takeIf { it.isNotBlank() } ?: "Формат файла .cube не поддерживается"
                postTransientBanner("Не удалось загрузить LUT. $reason", 2600L)
            }
        }
    }

    fun updateCustomLutIntensity(value: Float) {
        updateOpticalParams("customLutIntensity", "customLutIntensity") {
            copy(editorial = editorial.copy(customLutIntensity = value.coerceIn(0.0f, 1.0f)))
        }
    }

    fun clearCustomLut() {
        importLutJob?.cancel()
        val cur = _uiState.value
        if (cur.customLut == null && cur.params.customLutIntensity <= 0.001f) return
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                customLut = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    editorial = state.params.editorial.copy(customLutIntensity = 0.0f)
                )
            )
        }
        postTransientBanner("LUT удалён", 1500L)
    }

    private fun cubeTitle(state: FortnoxUiState): String {
        val id = state.activePresetId.takeUnless { it == "bypass_raw" } ?: state.activeFilterId
        val name = if (id == "bypass_raw") state.customLut?.title else
            findLook(id, state)?.name
        return name.orEmpty().trim().replace(Regex("(?i)\\.cube$"), "")
            .map { if (it.isISOControl() || it in "/\\:*?\"<>|") '_' else it }
            .joinToString("").take(60).trim(' ', '.', '_').ifBlank { "FortnoxLab" }
    }

    fun suggestedCubeLutFileName() = cubeTitle(_uiState.value) + ".cube"

    fun exportCurrentLookAsCubeLut(context: Context, targetUri: Uri? = null, lutSize: Int = 33) {
        val state = _uiState.value
        if (state.exportBusy) return
        val title = cubeTitle(state)
        val size = lutSize.coerceIn(17, 65)
        val app = context.applicationContext
        bannerDismissJob?.cancel()
        _uiState.update { it.copy(isExportingLut = true, statusBannerMessage = null) }
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.Default) {
                    ShaderBinaryCache.init(app)
                    checkNotNull(FortnoxGlRenderer.bakeCurrentLookToCubeLut(
                        params = state.params.forRendering(), customLut = state.customLut, lutSize = size
                    ))
                }
                withContext(Dispatchers.IO) {
                    val resolver = app.contentResolver
                    fun write(uri: Uri) {
                        checkNotNull(resolver.openOutputStream(uri, "wt")).use {
                            Lut3dEngine.writeCubeFile(it, title, size, data)
                        }
                    }
                    if (targetUri != null) {
                        write(targetUri)
                    } else {
                        check(Build.VERSION.SDK_INT >= 29)
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, "$title.cube")
                            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FortnoxLab")
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
                        try {
                            write(uri)
                            values.clear()
                            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                            check(resolver.update(uri, values, null, null) == 1)
                        } catch (e: Exception) {
                            resolver.delete(uri, null, null)
                            throw e
                        }
                    }
                }
                postTransientBanner(if (targetUri == null) "LUT в Загрузках · FortnoxLab" else "LUT сохранён", 2200L)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                postTransientBanner("Не удалось сохранить LUT", 2200L)
            } finally {
                _uiState.update { it.copy(isExportingLut = false) }
            }
        }
    }

    // Halation Parameter Updates
    fun updateHalationThreshold(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationThreshold", "halationIntensity") else arrayOf("halationThreshold")
        updateOpticalParams("halationThreshold", *keys) {
            copy(
                halationThreshold = value.coerceIn(0.20f, 0.95f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    fun updateHalationRadius(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationRadius", "halationIntensity") else arrayOf("halationRadius")
        updateOpticalParams("halationRadius", *keys) {
            copy(
                halationRadius = value.coerceIn(0.50f, 10.0f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    fun updateHalationIntensity(value: Float) = updateOpticalParams("halationIntensity", "halationIntensity") {
        val v = value.coerceIn(0.0f, 1.50f)
        copy(
            halationIntensity = v,
            bypassHalation = if (v > 0.01f) false else bypassHalation
        )
    }

    fun updateHalationWarmth(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationWarmth", "halationIntensity") else arrayOf("halationWarmth")
        updateOpticalParams("halationWarmth", *keys) {
            copy(
                halationWarmth = value.coerceIn(0.0f, 1.0f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    fun updateHalationBackgroundGain(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationBackgroundGain", "halationIntensity") else arrayOf("halationBackgroundGain")
        updateOpticalParams("halationBackgroundGain", *keys) {
            copy(
                halationBackgroundGain = value.coerceIn(0.0f, 1.0f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    fun updateHalationSmoothness(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationSmoothness", "halationIntensity") else arrayOf("halationSmoothness")
        updateOpticalParams("halationSmoothness", *keys) {
            copy(
                halationSmoothness = value.coerceIn(0.0f, 1.0f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    fun updateHalationBlueCompensation(value: Float) {
        val autoEnable = _uiState.value.params.halationIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("halationBlueCompensation", "halationIntensity") else arrayOf("halationBlueCompensation")
        updateOpticalParams("halationBlueCompensation", *keys) {
            copy(
                halationBlueCompensation = value.coerceIn(0.0f, 1.0f),
                halationIntensity = if (halationIntensity < 0.02f) 0.48f else halationIntensity,
                bypassHalation = false
            )
        }
    }

    // Bloom & Mist Parameter Updates
    fun updateBloomThreshold(value: Float) {
        val autoEnable = _uiState.value.params.bloomIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("bloomThreshold", "bloomIntensity") else arrayOf("bloomThreshold")
        updateOpticalParams("bloomThreshold", *keys) {
            copy(
                bloomThreshold = value.coerceIn(0.20f, 0.95f),
                bloomIntensity = if (bloomIntensity < 0.02f) 0.42f else bloomIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateBloomRadius(value: Float) {
        val autoEnable = _uiState.value.params.bloomIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("bloomRadius", "bloomIntensity") else arrayOf("bloomRadius")
        updateOpticalParams("bloomRadius", *keys) {
            copy(
                bloomRadius = value.coerceIn(0.50f, 10.0f),
                bloomIntensity = if (bloomIntensity < 0.02f) 0.42f else bloomIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateBloomIntensity(value: Float) = updateOpticalParams("bloomIntensity", "bloomIntensity") {
        val v = value.coerceIn(0.0f, 1.50f)
        copy(
            bloomIntensity = v,
            bypassBloom = if (v > 0.01f) false else bypassBloom
        )
    }

    fun updateBloomDetails(value: Float) {
        val autoEnable = _uiState.value.params.bloomIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("bloomDetails", "bloomIntensity") else arrayOf("bloomDetails")
        updateOpticalParams("bloomDetails", *keys) {
            copy(
                bloomDetails = value.coerceIn(0.0f, 1.0f),
                bloomIntensity = if (bloomIntensity < 0.02f) 0.42f else bloomIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateBloomSaveLights(value: Float) {
        val autoEnable = _uiState.value.params.bloomIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("bloomSaveLights", "bloomIntensity") else arrayOf("bloomSaveLights")
        updateOpticalParams("bloomSaveLights", *keys) {
            copy(
                bloomSaveLights = value.coerceIn(0.0f, 1.0f),
                bloomIntensity = if (bloomIntensity < 0.02f) 0.42f else bloomIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateDreamMist(value: Float) = updateOpticalParams("dreamMist", "dreamMist") {
        val v = value.coerceIn(0.0f, 1.0f)
        copy(
            dreamMist = v,
            bypassBloom = if (v > 0.01f) false else bypassBloom
        )
    }

    fun updateGelFloodIntensity(value: Float) = updateOpticalParams("gelFloodIntensity", "gelFloodIntensity") {
        val v = value.coerceIn(0.0f, 1.0f)
        copy(
            gelFloodIntensity = v,
            bypassBloom = if (v > 0.01f) false else bypassBloom
        )
    }

    fun updateGelFloodAngle(value: Float) {
        val autoEnable = _uiState.value.params.gelFloodIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("gelFloodAngle", "gelFloodIntensity") else arrayOf("gelFloodAngle")
        updateOpticalParams("gelFloodAngle", *keys) {
            copy(
                gelFloodAngle = value.coerceIn(0.0f, 360.0f),
                gelFloodIntensity = if (gelFloodIntensity < 0.03f) 0.45f else gelFloodIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateGelFloodSoftness(value: Float) {
        val autoEnable = _uiState.value.params.gelFloodIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("gelFloodSoftness", "gelFloodIntensity") else arrayOf("gelFloodSoftness")
        updateOpticalParams("gelFloodSoftness", *keys) {
            copy(
                editorial = editorial.copy(gelFloodSoftness = value.coerceIn(0.0f, 1.0f)),
                gelFloodIntensity = if (gelFloodIntensity < 0.03f) 0.45f else gelFloodIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateMistScatter(value: Float) {
        val autoEnable = _uiState.value.params.dreamMist < 0.01f && value > 0.01f
        val keys = if (autoEnable) arrayOf("mistScatter", "dreamMist") else arrayOf("mistScatter")
        updateOpticalParams("mistScatter", *keys) {
            copy(
                editorial = editorial.copy(mistScatter = value.coerceIn(0f, 1f)),
                dreamMist = if (autoEnable) 0.42f else dreamMist,
                bypassBloom = false
            )
        }
    }

    fun updateGelFloodBalance(value: Float) {
        val autoEnable = _uiState.value.params.gelFloodIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("gelFloodBalance", "gelFloodIntensity") else arrayOf("gelFloodBalance")
        updateOpticalParams("gelFloodBalance", *keys) {
            copy(
                editorial = editorial.copy(gelFloodBalance = value.coerceIn(-1.0f, 1.0f)),
                gelFloodIntensity = if (gelFloodIntensity < 0.03f) 0.45f else gelFloodIntensity,
                bypassBloom = false
            )
        }
    }

    fun updateGelOffset(value: Float) {
        val autoEnable = _uiState.value.params.gelFloodIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("gelOffset", "gelFloodIntensity") else arrayOf("gelOffset")
        updateOpticalParams("gelOffset", *keys) {
            copy(
                editorial = editorial.copy(gelOffset = value.coerceIn(-1.0f, 1.0f)),
                gelFloodIntensity = if (gelFloodIntensity < 0.03f) 0.45f else gelFloodIntensity,
                bypassBloom = false
            )
        }
    }

    fun selectGelFloodPalette(palette: DualGelPalette) {
        val autoEnable = _uiState.value.params.gelFloodIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("gelFloodPalette", "gelFloodIntensity") else arrayOf("gelFloodPalette")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                gelFloodPalette = palette,
                gelFloodIntensity = if (gelFloodIntensity < 0.03f) 0.48f else gelFloodIntensity,
                bypassBloom = false
            )
        }
    }

    // Editorial Aura Halo («Ореол → Аура-гало»), Spectral Edge Fringe («Объектив → Кайма спектра») & Vaseline Glow («Объектив → Вазелин»)
    fun updateAuraHaloIntensity(value: Float) = updateOpticalParams("auraHaloIntensity", "auraHaloIntensity") {
        val v = value.coerceIn(0.0f, 1.0f)
        copy(
            editorial = editorial.copy(auraHaloIntensity = v),
            bypassHalation = if (v > 0.01f) false else bypassHalation
        )
    }

    fun updateAuraHaloRadius(value: Float) {
        val autoEnable = _uiState.value.params.auraHaloIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("auraHaloRadius", "auraHaloIntensity") else arrayOf("auraHaloRadius")
        updateOpticalParams("auraHaloRadius", *keys) {
            copy(
                editorial = editorial.copy(
                    auraHaloRadius = value.coerceIn(0.0f, 1.0f),
                    auraHaloIntensity = if (auraHaloIntensity < 0.03f) 0.52f else auraHaloIntensity
                ),
                bypassHalation = false
            )
        }
    }

    fun updateAuraHaloSoftness(value: Float) {
        val autoEnable = _uiState.value.params.auraHaloIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("auraHaloSoftness", "auraHaloIntensity") else arrayOf("auraHaloSoftness")
        updateOpticalParams("auraHaloSoftness", *keys) {
            copy(
                editorial = editorial.copy(
                    auraHaloSoftness = value.coerceIn(0.0f, 1.0f),
                    auraHaloIntensity = if (auraHaloIntensity < 0.03f) 0.52f else auraHaloIntensity
                ),
                bypassHalation = false
            )
        }
    }

    fun selectAuraHaloPalette(palette: AuraHaloPalette) {
        val cur = _uiState.value.params
        val toggleOff = cur.auraHaloPalette == palette.shaderCode && cur.auraHaloIntensity > 0.03f
        val keys = arrayOf("auraHaloPalette", "auraHaloIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                editorial = editorial.copy(
                    auraHaloPalette = palette.shaderCode,
                    auraHaloIntensity = when {
                        toggleOff -> 0.0f
                        auraHaloIntensity < 0.03f -> 0.56f
                        else -> auraHaloIntensity
                    }
                ),
                bypassHalation = if (toggleOff) bypassHalation else false
            )
        }
    }

    fun updateSpectralFringeIntensity(value: Float) = updateOpticalParams("spectralFringeIntensity", "spectralFringeIntensity") {
        copy(editorial = editorial.copy(spectralFringeIntensity = value.coerceIn(0.0f, 1.0f)))
    }

    fun updateSpectralFringeAngle(value: Float) {
        val autoEnable = _uiState.value.params.spectralFringeIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("spectralFringeAngle", "spectralFringeIntensity") else arrayOf("spectralFringeAngle")
        updateOpticalParams("spectralFringeAngle", *keys) {
            copy(
                editorial = editorial.copy(
                    spectralFringeAngle = value.coerceIn(0.0f, 360.0f),
                    spectralFringeIntensity = if (spectralFringeIntensity < 0.03f) 0.48f else spectralFringeIntensity
                )
            )
        }
    }

    fun updateSpectralFringeSpread(value: Float) {
        val autoEnable = _uiState.value.params.spectralFringeIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("spectralFringeSpread", "spectralFringeIntensity") else arrayOf("spectralFringeSpread")
        updateOpticalParams("spectralFringeSpread", *keys) {
            copy(
                editorial = editorial.copy(
                    spectralFringeSpread = value.coerceIn(0.0f, 1.0f),
                    spectralFringeIntensity = if (spectralFringeIntensity < 0.03f) 0.48f else spectralFringeIntensity
                )
            )
        }
    }

    fun updateVaselineSoftness(value: Float) = updateOpticalParams("softFocusDiffusion", "softFocusDiffusion") {
        copy(softFocusDiffusion = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVaselineVeil(value: Float) {
        val v = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.softFocusDiffusion < 0.03f && v > 0.03f
        val keys = if (autoEnable) arrayOf("vaselineVeil", "softFocusDiffusion") else arrayOf("vaselineVeil")
        updateOpticalParams("vaselineVeil", *keys) {
            copy(
                editorial = editorial.copy(vaselineVeil = v),
                softFocusDiffusion = if (softFocusDiffusion < 0.03f && v > 0.03f) 0.28f else softFocusDiffusion
            )
        }
    }

    internal fun updateBand(slot: BandSlot, control: String, change: (SpectralBand) -> SpectralBand) {
        updateOpticalParams("${slot.key}.$control", slot.key) {
            val band = change(slot.current(editorial))
            copy(editorial = when (slot) {
                BandSlot.A -> editorial.copy(bandA = band)
                BandSlot.B -> editorial.copy(bandB = band)
                BandSlot.UV -> editorial.copy(fluorescence = band)
            })
        }
    }

    internal fun updateLab(tool: LabTool, index: Int, value: Float) {
        updateOpticalParams("${tool.key}.$index", tool.key) {
            val values = editorial.lab[tool].toMutableList()
            // Give the first edit a visible preview. Respect an explicit zero after that.
            if (index != 0 && values == tool.defaults && value != values[index]) {
                values[0] = .65f
                // Editing green or blue first must not also activate the default red replacement.
                if (tool == LabTool.PALETTE && index !in 1..6 && index != 19) {
                    values[2] = values[1]
                    values[6] = 1f
                }
            }
            values[index] = value
            copy(editorial = editorial.copy(lab = editorial.lab.set(tool, values)))
        }
    }

    internal fun applyLabLook(look: LabLook) {
        updateOpticalParams(null, look.tool.key) {
            val values = look.applyTo(editorial.lab[look.tool])
            copy(editorial = editorial.copy(lab = editorial.lab.set(look.tool, values)))
        }
    }

    internal fun updateBath(control: String, change: (ChemicalBath) -> ChemicalBath) {
        updateOpticalParams("chemicalBath.$control", "chemicalBath") {
            copy(editorial = editorial.copy(chemicalBath = change(editorial.chemicalBath)))
        }
    }

    fun updateEmulsionTraces(value: Float) {
        updateOpticalParams("emulsionTraces", "emulsionTraces") {
            copy(editorial = editorial.copy(emulsionTraces = value.coerceIn(0f, 1f)), bypassGrain = false)
        }
    }

    fun updateGrainChroma(value: Float) {
        val v = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.grainAmount < 0.04f && v > 0.03f
        val keys = if (autoEnable) arrayOf("grainChroma", "grainAmount") else arrayOf("grainChroma")
        updateOpticalParams("grainChroma", *keys) {
            copy(
                editorial = editorial.copy(grainChroma = v),
                grainAmount = if (grainAmount < 0.04f && v > 0.03f) 0.36f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateOrtonSpillIntensity(value: Float) = updateOpticalParams("ortonSpillIntensity", "ortonSpillIntensity") {
        copy(
            editorial = editorial.copy(ortonSpillIntensity = value.coerceIn(0.0f, 1.0f)),
            bypassBloom = false
        )
    }

    fun selectOrtonSpillTone(tone: OrtonSpillTone) {
        val autoEnable = _uiState.value.params.ortonSpillIntensity < 0.03f
        val keys = if (autoEnable) arrayOf("ortonSpillTone", "ortonSpillIntensity") else arrayOf("ortonSpillTone")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                editorial = editorial.copy(
                    ortonSpillTone = tone.toneValue,
                    ortonSpillIntensity = if (ortonSpillIntensity < 0.03f) 0.48f else ortonSpillIntensity
                ),
                bypassBloom = false
            )
        }
    }

    fun updateRisoMisregistration(value: Float) = updateOpticalParams("risoMisregistration", "risoMisregistration") {
        copy(editorial = editorial.copy(risoMisregistration = value.coerceIn(0.0f, 1.0f)))
    }

    fun updateFlashFalloff(value: Float) = updateOpticalParams("flashFalloff", "flashFalloff") {
        copy(editorial = editorial.copy(flashFalloff = value.coerceIn(0.0f, 1.0f)))
    }

    // Telecine Print, Bleach Bypass, Autochrome, Collodion & Dye Transfer Updates
    fun updateTelecineTexture(value: Float) = updateOpticalParams("telecineTexture", "telecineTexture") {
        copy(telecineTexture = value.coerceIn(0.0f, 1.0f))
    }

    fun updateOffsetPrintScreen(value: Float) = updateOpticalParams("offsetPrintScreen", "offsetPrintScreen") {
        copy(offsetPrintScreen = value.coerceIn(0.0f, 1.0f))
    }

    fun updateEdgeGlowIntensity(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        updateOpticalParams("edgeGlowIntensity", "edgeGlowIntensity", "edgeGlowStyle") {
            val resolvedStyle = if (clamped > 0.005f && edgeGlowStyle == 0) {
                EdgeCoronaStyle.PHOSPHOR.shaderCode
            } else {
                edgeGlowStyle
            }
            copy(
                edgeGlowIntensity = clamped,
                edgeGlowStyle = resolvedStyle,
                bypassBloom = false
            )
        }
    }

    fun selectEdgeCoronaStyle(style: EdgeCoronaStyle) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val autoBoost = cur.edgeGlowIntensity < 0.05f
            val nextOverrides = state.overriddenParams + if (autoBoost) {
                setOf("edgeGlowStyle", "edgeGlowIntensity")
            } else {
                setOf("edgeGlowStyle")
            }
            state.copy(
                overriddenParams = nextOverrides,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = cur.copy(
                    bypassBloom = false,
                    edgeGlowStyle = style.shaderCode,
                    edgeGlowIntensity = if (autoBoost) 0.50f else cur.edgeGlowIntensity
                )
            )
        }
    }

    fun updateRisographPrint(value: Float) = updateOpticalParams("risographPrint", "risographPrint") {
        copy(risographPrint = value.coerceIn(0.0f, 1.0f))
    }

    private fun defaultIntensityForPrintStyle(style: AnalogPrintStyle): Float = when (style) {
        AnalogPrintStyle.HALFTONE -> 0.62f
        AnalogPrintStyle.ZINE_COPY -> 0.74f
    }

    /**
     * Переключение базового стиля тиражной печати (Растр / Ксерокс):
     * - Повторный тап по активному чипу выключает эффект (0%).
     * - Тап по неактивному чипу выбирает и включает его.
     */
    fun selectAnalogPrintStyle(style: AnalogPrintStyle) {
        val currentState = _uiState.value
        val cur = currentState.params
        val currentActive = cur.activeAnalogPrintStyle
        val isRepeatedTapOnActive = (currentActive == style && cur.analogPrintIntensityFor(style) > 0.01f)
        val syncedMode = when (style) {
            AnalogPrintStyle.HALFTONE -> VintageOpticMode.OFFSET_SCREEN
            AnalogPrintStyle.ZINE_COPY -> VintageOpticMode.ZINE_COPY
        }

        val overrideKeys = arrayOf("offsetPrintScreen", "risographPrint", "zineCopyPrint", "lithoPrint")
        if (isRepeatedTapOnActive) {
            updateOpticalParams(continuousKey = null, *overrideKeys) {
                copy(
                    offsetPrintScreen = 0.0f,
                    risographPrint = 0.0f,
                    zineCopyPrint = 0.0f,
                    lithoPrint = 0.0f
                )
            }
            _uiState.update {
                it.copy(
                    selectedAnalogPrintStyle = style,
                    selectedLabPrintMode = syncedMode
                )
            }
            postTransientBanner("${style.label} выключен", 1100L)
            return
        }

        val currentIntensity = cur.activeAnalogPrintIntensity
        val targetIntensity = if (currentIntensity > 0.05f) currentIntensity else defaultIntensityForPrintStyle(style)

        updateOpticalParams(continuousKey = null, *overrideKeys) {
            when (style) {
                AnalogPrintStyle.HALFTONE -> copy(
                    offsetPrintScreen = targetIntensity,
                    risographPrint = 0.0f,
                    zineCopyPrint = 0.0f,
                    lithoPrint = 0.0f
                )
                AnalogPrintStyle.ZINE_COPY -> copy(
                    offsetPrintScreen = 0.0f,
                    risographPrint = 0.0f,
                    zineCopyPrint = targetIntensity,
                    lithoPrint = 0.0f
                )
            }
        }
        _uiState.update {
            it.copy(
                selectedAnalogPrintStyle = style,
                selectedLabPrintMode = syncedMode
            )
        }
    }

    fun selectZineColorMode(mode: ZineColorMode) {
        val autoEnable = _uiState.value.params.zineCopyPrint < 0.01f
        val keys = if (autoEnable) {
            arrayOf("zineColorMode", "zineCopyPrint", "offsetPrintScreen", "risographPrint", "lithoPrint")
        } else {
            arrayOf("zineColorMode")
        }
        updateOpticalParams(continuousKey = null, *keys) {
            if (autoEnable) {
                copy(
                    zineColorMode = mode,
                    zineCopyPrint = defaultIntensityForPrintStyle(AnalogPrintStyle.ZINE_COPY),
                    offsetPrintScreen = 0.0f,
                    risographPrint = 0.0f,
                    lithoPrint = 0.0f
                )
            } else {
                copy(zineColorMode = mode)
            }
        }
        _uiState.update {
            it.copy(
                selectedAnalogPrintStyle = AnalogPrintStyle.ZINE_COPY,
                selectedLabPrintMode = VintageOpticMode.ZINE_COPY
            )
        }
    }

    fun updateAnalogPrintIntensity(value: Float, mode: VintageOpticMode = _uiState.value.selectedLabPrintMode) {
        val v = value.coerceIn(0.0f, 1.0f)
        val state = _uiState.value
        val targetStyle = when (mode) {
            VintageOpticMode.ZINE_COPY -> AnalogPrintStyle.ZINE_COPY
            VintageOpticMode.OFFSET_SCREEN -> AnalogPrintStyle.HALFTONE
            else -> state.params.activeAnalogPrintStyle ?: state.selectedAnalogPrintStyle
        }
        when (targetStyle) {
            AnalogPrintStyle.HALFTONE -> updateOpticalParams("offsetPrintScreen", "offsetPrintScreen", "risographPrint", "zineCopyPrint", "lithoPrint") {
                copy(offsetPrintScreen = v, risographPrint = 0.0f, zineCopyPrint = 0.0f, lithoPrint = 0.0f)
            }
            AnalogPrintStyle.ZINE_COPY -> updateOpticalParams("zineCopyPrint", "zineCopyPrint", "offsetPrintScreen", "risographPrint", "lithoPrint") {
                copy(zineCopyPrint = v, offsetPrintScreen = 0.0f, risographPrint = 0.0f, lithoPrint = 0.0f)
            }
        }
    }

    fun updatePrintScale(value: Float, mode: VintageOpticMode = _uiState.value.selectedLabPrintMode) {
        val v = value.coerceIn(0.0f, 1.0f)
        val state = _uiState.value
        val focusedStyle = when (mode) {
            VintageOpticMode.ZINE_COPY -> AnalogPrintStyle.ZINE_COPY
            VintageOpticMode.OFFSET_SCREEN -> AnalogPrintStyle.HALFTONE
            else -> state.selectedAnalogPrintStyle
        }
        val activeStyle = state.params.activeAnalogPrintStyle
        val autoEnable = activeStyle != focusedStyle
        val keys = if (autoEnable) {
            arrayOf("printScale", "offsetPrintScreen", "risographPrint", "zineCopyPrint", "lithoPrint")
        } else {
            arrayOf("printScale")
        }
        updateOpticalParams("printScale", *keys) {
            if (!autoEnable) {
                copy(printScale = v)
            } else {
                val initAmt = defaultIntensityForPrintStyle(focusedStyle)
                when (focusedStyle) {
                    AnalogPrintStyle.HALFTONE -> copy(printScale = v, offsetPrintScreen = initAmt, risographPrint = 0.0f, zineCopyPrint = 0.0f, lithoPrint = 0.0f)
                    AnalogPrintStyle.ZINE_COPY -> copy(printScale = v, zineCopyPrint = initAmt, offsetPrintScreen = 0.0f, risographPrint = 0.0f, lithoPrint = 0.0f)
                }
            }
        }
    }

    fun updatePrintShiftContrast(value: Float, mode: VintageOpticMode = _uiState.value.selectedLabPrintMode) {
        val v = value.coerceIn(0.0f, 1.0f)
        val state = _uiState.value
        val focusedStyle = when (mode) {
            VintageOpticMode.ZINE_COPY -> AnalogPrintStyle.ZINE_COPY
            VintageOpticMode.OFFSET_SCREEN -> AnalogPrintStyle.HALFTONE
            else -> state.selectedAnalogPrintStyle
        }
        val activeStyle = state.params.activeAnalogPrintStyle
        val autoEnable = activeStyle != focusedStyle
        val keys = if (autoEnable) {
            arrayOf("printShiftContrast", "offsetPrintScreen", "risographPrint", "zineCopyPrint", "lithoPrint")
        } else {
            arrayOf("printShiftContrast")
        }
        updateOpticalParams("printShiftContrast", *keys) {
            if (!autoEnable) {
                copy(printShiftContrast = v)
            } else {
                val initAmt = defaultIntensityForPrintStyle(focusedStyle)
                when (focusedStyle) {
                    AnalogPrintStyle.HALFTONE -> copy(printShiftContrast = v, offsetPrintScreen = initAmt, risographPrint = 0.0f, zineCopyPrint = 0.0f, lithoPrint = 0.0f)
                    AnalogPrintStyle.ZINE_COPY -> copy(printShiftContrast = v, zineCopyPrint = initAmt, offsetPrintScreen = 0.0f, risographPrint = 0.0f, lithoPrint = 0.0f)
                }
            }
        }
    }

    fun selectPrintInks(palette: RisographPalette) = updateOpticalParams(null, "risographPalette") {
        copy(risographPalette = palette)
    }

    fun selectContactTone(tone: LithoToneMode) = updateOpticalParams(null, "lithoToneMode") {
        copy(lithoToneMode = tone)
    }

    // These two controls are shared by the physical print passes. Do not activate an offset screen.
    fun updatePaperScale(value: Float) = updateOpticalParams("printScale", "printScale") {
        copy(printScale = value.coerceIn(0f, 1f))
    }

    fun updatePaperContrast(value: Float) = updateOpticalParams("printShiftContrast", "printShiftContrast") {
        copy(printShiftContrast = value.coerceIn(0f, 1f))
    }

    fun updateBleachBypass(value: Float) = updateOpticalParams("bleachBypass", "bleachBypass") {
        copy(bleachBypass = value.coerceIn(0f, 1f))
    }

    fun updateAutochromeStarch(value: Float) = updateOpticalParams("autochromeStarch", "autochromeStarch") {
        copy(autochromeStarch = value.coerceIn(0f, 1f))
    }

    fun updateCollodionPlate(value: Float) = updateOpticalParams("collodionPlate", "collodionPlate") {
        copy(collodionPlate = value.coerceIn(0f, 1f))
    }

    fun updateDyeTransfer(value: Float) = updateOpticalParams("dyeTransfer", "dyeTransfer") {
        copy(dyeTransfer = value.coerceIn(0f, 1f))
    }

    fun updateStepPrintGhost(value: Float) = updateOpticalParams("stepPrintGhost", "stepPrintGhost") {
        copy(stepPrintGhost = value.coerceIn(0f, 1f))
    }

    fun updateVerticalGlassStreak(value: Float) = updateOpticalParams("verticalGlassStreak", "verticalGlassStreak") {
        copy(verticalGlassStreak = value.coerceIn(0f, 1f))
    }

    fun updateCausticGlint(value: Float) = updateOpticalParams("causticGlint", "causticGlint") {
        copy(causticGlint = value.coerceIn(0f, 1f))
    }

    fun updateVerticalPrismFlare(value: Float) = updateOpticalParams("verticalPrismFlare", "verticalPrismFlare") {
        copy(verticalPrismFlare = value.coerceIn(0f, 1f))
    }

    fun updateLithoPrint(value: Float) = updateOpticalParams("lithoPrint", "lithoPrint") {
        copy(lithoPrint = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSabattierSolarize(value: Float) = updateOpticalParams("sabattierSolarize", "sabattierSolarize") {
        copy(sabattierSolarize = value.coerceIn(0.0f, 1.0f))
    }

    fun updatePlatinumPrint(value: Float) = updateOpticalParams("platinumPrint", "platinumPrint") {
        copy(platinumPrint = value.coerceIn(0.0f, 1.0f))
    }

    // Retro-Pixel 1-Bit Dithering, CRT Monitor & Y2K LCD Subpixel Matrix Updates
    fun updateRetroPixelIntensity(value: Float) =
        updateOpticalParams("retroPixelIntensity", "retroPixelIntensity") {
            copy(editorial = editorial.copy(retroPixelIntensity = value.coerceIn(0.0f, 1.0f)))
        }

    fun updateRetroPixelScale(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.retroPixelIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("retroPixelScale", "retroPixelIntensity") else arrayOf("retroPixelScale")
        updateOpticalParams("retroPixelScale", *keys) {
            copy(
                editorial = editorial.copy(
                    retroPixelScale = clamped,
                    retroPixelIntensity = if (autoEnable) 0.68f else retroPixelIntensity
                )
            )
        }
    }

    fun updateRetroPixelDither(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.retroPixelIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("retroPixelDither", "retroPixelIntensity") else arrayOf("retroPixelDither")
        updateOpticalParams("retroPixelDither", *keys) {
            copy(
                editorial = editorial.copy(
                    retroPixelDither = clamped,
                    retroPixelIntensity = if (autoEnable) 0.68f else retroPixelIntensity
                )
            )
        }
    }

    fun selectRetroPixelPalette(palette: RetroPixelPalette) {
        val cur = _uiState.value.params
        val toggleOff = cur.retroPixelPalette == palette.shaderCode && cur.retroPixelIntensity > 0.02f
        val autoEnable = cur.retroPixelIntensity < 0.02f
        val keys = arrayOf("retroPixelPalette", "retroPixelIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                editorial = editorial.copy(
                    retroPixelPalette = palette.shaderCode,
                    retroPixelIntensity = when {
                        toggleOff -> 0.0f
                        autoEnable -> 0.68f
                        else -> retroPixelIntensity
                    }
                )
            )
        }
    }

    fun updateCrtIntensity(value: Float) =
        updateOpticalParams("crtIntensity", "crtIntensity") {
            val v = value.coerceIn(0.0f, 1.0f)
            copy(
                editorial = editorial.copy(crtIntensity = v),
                bypassBloom = if (v > 0.01f) false else bypassBloom
            )
        }

    fun updateCrtPitch(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.crtIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("crtPitch", "crtIntensity") else arrayOf("crtPitch")
        updateOpticalParams("crtPitch", *keys) {
            copy(
                editorial = editorial.copy(
                    crtPitch = clamped,
                    crtIntensity = if (autoEnable) 0.64f else crtIntensity
                ),
                bypassBloom = false
            )
        }
    }

    fun updateCrtGlow(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.crtIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("crtGlow", "crtIntensity") else arrayOf("crtGlow")
        updateOpticalParams("crtGlow", *keys) {
            copy(
                editorial = editorial.copy(
                    crtGlow = clamped,
                    crtIntensity = if (autoEnable) 0.64f else crtIntensity
                ),
                bypassBloom = false
            )
        }
    }

    fun selectCrtMonitorStyle(style: CrtMonitorStyle) {
        val cur = _uiState.value.params
        val toggleOff = cur.crtStyle == style.shaderCode && cur.crtIntensity > 0.02f
        val autoEnable = cur.crtIntensity < 0.02f
        val keys = arrayOf("crtStyle", "crtIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                editorial = editorial.copy(
                    crtStyle = style.shaderCode,
                    crtIntensity = when {
                        toggleOff -> 0.0f
                        autoEnable -> 0.64f
                        else -> crtIntensity
                    }
                ),
                bypassBloom = if (toggleOff) bypassBloom else false
            )
        }
    }

    fun updateY2kLcdIntensity(value: Float) =
        updateOpticalParams("y2kLcdIntensity", "y2kLcdIntensity") {
            copy(editorial = editorial.copy(y2kLcdIntensity = value.coerceIn(0.0f, 1.0f)))
        }

    fun updateY2kLcdScale(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.y2kLcdIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("y2kLcdScale", "y2kLcdIntensity") else arrayOf("y2kLcdScale")
        updateOpticalParams("y2kLcdScale", *keys) {
            copy(
                editorial = editorial.copy(
                    y2kLcdScale = clamped,
                    y2kLcdIntensity = if (autoEnable) 0.66f else y2kLcdIntensity
                )
            )
        }
    }

    fun updateY2kLcdGlare(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.y2kLcdIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("y2kLcdGlare", "y2kLcdIntensity") else arrayOf("y2kLcdGlare")
        updateOpticalParams("y2kLcdGlare", *keys) {
            copy(
                editorial = editorial.copy(
                    y2kLcdGlare = clamped,
                    y2kLcdIntensity = if (autoEnable) 0.66f else y2kLcdIntensity
                )
            )
        }
    }

    fun selectY2kLcdStyle(style: Y2kLcdStyle) {
        val cur = _uiState.value.params
        val toggleOff = cur.y2kLcdStyle == style.shaderCode && cur.y2kLcdIntensity > 0.02f
        val autoEnable = cur.y2kLcdIntensity < 0.02f
        val keys = arrayOf("y2kLcdStyle", "y2kLcdIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                editorial = editorial.copy(
                    y2kLcdStyle = style.shaderCode,
                    y2kLcdIntensity = when {
                        toggleOff -> 0.0f
                        autoEnable -> 0.66f
                        else -> y2kLcdIntensity
                    }
                )
            )
        }
    }

    // Creative FX, 3-Zone Silver Grain & Unique Optical Lens Updates
    fun updateGrainAmount(value: Float) = updateOpticalParams("grainAmount", "grainAmount") {
        val v = value.coerceIn(0.0f, 1.0f)
        copy(
            grainAmount = v,
            bypassGrain = if (v > 0.01f) false else bypassGrain
        )
    }

    fun updateGrainSize(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainSize", "grainAmount") else arrayOf("grainSize")
        updateOpticalParams("grainSize", *keys) {
            copy(
                grainSize = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateGrainResolution(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainResolution", "grainAmount") else arrayOf("grainResolution")
        updateOpticalParams("grainResolution", *keys) {
            copy(
                grainResolution = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateGrainShadows(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainShadows", "grainAmount") else arrayOf("grainShadows")
        updateOpticalParams("grainShadows", *keys) {
            copy(
                grainShadows = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateGrainMidtones(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainMidtones", "grainAmount") else arrayOf("grainMidtones")
        updateOpticalParams("grainMidtones", *keys) {
            copy(
                grainMidtones = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateGrainHighlights(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainHighlights", "grainAmount") else arrayOf("grainHighlights")
        updateOpticalParams("grainHighlights", *keys) {
            copy(
                grainHighlights = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateGrainRoughness(value: Float) {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainRoughness", "grainAmount") else arrayOf("grainRoughness")
        updateOpticalParams("grainRoughness", *keys) {
            copy(
                grainRoughness = value.coerceIn(0.0f, 1.0f),
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
    }

    fun updateSharpness(value: Float) = updateOpticalParams("sharpness", "sharpness") {
        copy(sharpness = value.coerceIn(0.0f, 1.0f))
    }

    fun updateChromaticAberration(value: Float) = updateOpticalParams("chromaticAberration", "chromaticAberration") {
        copy(chromaticAberration = value.coerceIn(0.0f, 1.0f))
    }

    fun updateAnamorphicStreak(value: Float) = updateOpticalParams("anamorphicStreak", "anamorphicStreak") {
        copy(anamorphicStreak = value.coerceIn(0.0f, 1.0f))
    }

    fun updateShutterTrail(value: Float) = updateOpticalParams("shutterTrail", "shutterTrail") {
        copy(shutterTrail = value.coerceIn(0.0f, 1.0f))
    }

    fun updateStarburst(value: Float) = updateOpticalParams("starburst", "starburst") {
        copy(starburst = value.coerceIn(0.0f, 1.0f))
    }

    fun updateStarburstRays(rays: Int) {
        val autoEnable = _uiState.value.params.starburst < 0.05f
        val keys = if (autoEnable) arrayOf("starburstRays", "starburst") else arrayOf("starburstRays")
        updateOpticalParams(continuousKey = null, *keys) {
            val validRays = when (rays) {
                2, 4, 6, 8 -> rays
                else -> 6
            }
            copy(
                starburstRays = validRays,
                starburst = if (starburst < 0.05f) 0.65f else starburst
            )
        }
    }

    fun updateStarburstLength(value: Float) {
        val autoEnable = _uiState.value.params.starburst < 0.05f
        val keys = if (autoEnable) arrayOf("starburstLength", "starburst") else arrayOf("starburstLength")
        updateOpticalParams("starburstLength", *keys) {
            copy(
                starburstLength = value.coerceIn(0.10f, 1.0f),
                starburst = if (starburst < 0.05f) 0.65f else starburst
            )
        }
    }

    fun updateStarburstAngle(value: Float) {
        val autoEnable = _uiState.value.params.starburst < 0.05f
        val keys = if (autoEnable) arrayOf("starburstAngle", "starburst") else arrayOf("starburstAngle")
        updateOpticalParams("starburstAngle", *keys) {
            copy(
                starburstAngle = value.coerceIn(0.0f, 180.0f),
                starburst = if (starburst < 0.05f) 0.65f else starburst
            )
        }
    }

    fun updateStarburstThreshold(value: Float) {
        val autoEnable = _uiState.value.params.starburst < 0.05f
        val keys = if (autoEnable) arrayOf("starburstThreshold", "starburst") else arrayOf("starburstThreshold")
        updateOpticalParams("starburstThreshold", *keys) {
            copy(
                starburstThreshold = value.coerceIn(0.30f, 0.98f),
                starburst = if (starburst < 0.05f) 0.65f else starburst
            )
        }
    }

    fun selectStarburstColorMode(mode: StarburstColorMode) {
        val autoEnable = _uiState.value.params.starburst < 0.05f
        val keys = if (autoEnable) arrayOf("starburstColorMode", "starburst") else arrayOf("starburstColorMode")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                starburstColorMode = mode,
                starburst = if (starburst < 0.05f) 0.65f else starburst
            )
        }
    }

    fun selectChannelShiftMode(mode: ChannelShiftMode) = updateOpticalParams(
        continuousKey = null,
        "filmChemistry", "channelShiftIntensity"
    ) {
        val currentMode = ChannelShiftMode.fromChemistry(filmChemistry, channelShiftIntensity)
        if (mode == ChannelShiftMode.OFF || currentMode == mode) {
            copy(
                filmChemistry = 0.0f,
                channelShiftIntensity = 0.0f
            )
        } else {
            copy(
                filmChemistry = mode.chemistryCode,
                channelShiftIntensity = if (channelShiftIntensity < 0.05f) 0.85f else channelShiftIntensity,
                bypassFilmProfile = false
            )
        }
    }

    fun stepChannelShiftMode(delta: Int) {
        val state = _uiState.value
        val curMode = ChannelShiftMode.fromChemistry(state.params.filmChemistry, state.params.channelShiftIntensity)
        val filtered = ChannelShiftMode.selectable(state.selectedCrossChemCategory)
        if (filtered.isEmpty()) return
        val curIdx = filtered.indexOf(curMode)
        val nextIdx = if (curIdx < 0) {
            if (delta >= 0) 0 else filtered.lastIndex
        } else {
            (curIdx + delta + filtered.size) % filtered.size
        }
        val target = filtered[nextIdx]
        selectChannelShiftMode(target)
        postTransientBanner("${target.label} (${nextIdx + 1}/${filtered.size})", 1200L)
    }

    fun updateChannelShiftIntensity(value: Float) = updateOpticalParams(
        "channelShiftIntensity",
        "channelShiftIntensity", "filmChemistry"
    ) {
        val v = value.coerceIn(0.0f, 1.25f)
        copy(
            channelShiftIntensity = v,
            filmChemistry = if (v > 0.01f && filmChemistry < 0.05f) {
                ChannelShiftMode.CROSS_E6.chemistryCode
            } else if (v <= 0.01f) {
                0.0f
            } else {
                filmChemistry
            },
            bypassFilmProfile = if (v > 0.01f) false else bypassFilmProfile
        )
    }

    fun updateHeliosSwirl(value: Float) = updateOpticalParams("heliosSwirl", "heliosSwirl") {
        copy(heliosSwirl = value.coerceIn(0.0f, 1.0f))
    }

    fun updateLomoAstigmatism(value: Float) = updateOpticalParams("lomoAstigmatism", "lomoAstigmatism") {
        copy(lomoAstigmatism = value.coerceIn(0.0f, 1.0f))
    }

    fun updateFrostedGlass(value: Float) = updateOpticalParams("frostedGlass", "frostedGlass") {
        copy(frostedGlass = value.coerceIn(0.0f, 1.0f))
    }

    fun selectFrostedGlassPattern(pattern: FrostedGlassPattern) {
        val autoEnable = _uiState.value.params.frostedGlass < 0.03f && pattern != FrostedGlassPattern.SANDBLAST
        val keys = if (autoEnable) arrayOf("frostedGlassPattern", "frostedGlass") else arrayOf("frostedGlassPattern")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                frostedGlass = if (autoEnable) 0.58f else frostedGlass,
                editorial = editorial.copy(frostedGlassPattern = pattern.shaderCode)
            )
        }
    }

    fun updateFrostedGlassScale(value: Float) {
        val clamped = value.coerceIn(-0.45f, 0.55f)
        val autoEnable = _uiState.value.params.frostedGlass < 0.02f && abs(clamped) > 0.01f
        val keys = if (autoEnable) arrayOf("frostedGlassScale", "frostedGlass") else arrayOf("frostedGlassScale")
        updateOpticalParams("frostedGlassScale", *keys) {
            copy(
                frostedGlass = if (autoEnable) 0.58f else frostedGlass,
                editorial = editorial.copy(frostedGlassScale = clamped)
            )
        }
    }

    fun updateFrostedGlassAngle(value: Float) {
        val clamped = value.coerceIn(0.0f, 180.0f)
        val autoEnable = _uiState.value.params.frostedGlass < 0.02f && clamped > 0.5f
        val keys = if (autoEnable) arrayOf("frostedGlassAngle", "frostedGlass") else arrayOf("frostedGlassAngle")
        updateOpticalParams("frostedGlassAngle", *keys) {
            copy(
                frostedGlass = if (autoEnable) 0.58f else frostedGlass,
                editorial = editorial.copy(frostedGlassAngle = clamped)
            )
        }
    }

    fun selectRainyGlassTone(tone: RainyGlassTone) {
        val autoEnable = _uiState.value.params.rainyGlassIntensity < 0.05f
        val keys = if (autoEnable) {
            arrayOf("rainyGlassTone", "rainyGlassIntensity")
        } else {
            arrayOf("rainyGlassTone")
        }
        updateOpticalParams(null, *keys) {
            copy(
                rainyGlassTone = tone.shaderCode,
                rainyGlassIntensity = if (rainyGlassIntensity < 0.05f) 0.56f else rainyGlassIntensity
            )
        }
    }

    fun updateRainyGlassIntensity(value: Float) =
        updateOpticalParams("rainyGlassIntensity", "rainyGlassIntensity") {
            copy(rainyGlassIntensity = value.coerceIn(0.0f, 1.0f))
        }

    fun updateRainyGlassCenter(value: Float) {
        val autoEnable = _uiState.value.params.rainyGlassIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("rainyGlassCenter", "rainyGlassIntensity") else arrayOf("rainyGlassCenter")
        updateOpticalParams("rainyGlassCenter", *keys) {
            copy(
                rainyGlassCenter = value.coerceIn(0.0f, 1.0f),
                rainyGlassIntensity = if (rainyGlassIntensity < 0.01f) 0.56f else rainyGlassIntensity
            )
        }
    }

    fun updateRainyGlassGlow(value: Float) {
        val autoEnable = _uiState.value.params.rainyGlassIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("rainyGlassGlow", "rainyGlassIntensity") else arrayOf("rainyGlassGlow")
        updateOpticalParams("rainyGlassGlow", *keys) {
            copy(
                rainyGlassGlow = value.coerceIn(0.0f, 1.0f),
                rainyGlassIntensity = if (rainyGlassIntensity < 0.01f) 0.56f else rainyGlassIntensity
            )
        }
    }

    fun selectLiquidChromeStyle(style: LiquidChromeStyle) {
        val autoEnable = _uiState.value.params.liquidChromeIntensity < 0.05f
        val keys = if (autoEnable) {
            arrayOf("liquidChromeStyle", "liquidChromeMetal", "liquidChromeIntensity")
        } else {
            arrayOf("liquidChromeStyle", "liquidChromeMetal")
        }
        updateOpticalParams(null, *keys) {
            copy(
                liquidChromeStyle = style.shaderCode,
                liquidChromeMetal = style.defaultMetalness,
                liquidChromeIntensity = if (liquidChromeIntensity < 0.05f) 0.58f else liquidChromeIntensity
            )
        }
    }

    fun updateLiquidChromeIntensity(value: Float) =
        updateOpticalParams("liquidChromeIntensity", "liquidChromeIntensity") {
            copy(liquidChromeIntensity = value.coerceIn(0.0f, 1.0f))
        }

    fun updateLiquidChromeScale(value: Float) {
        val autoEnable = _uiState.value.params.liquidChromeIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("liquidChromeScale", "liquidChromeIntensity") else arrayOf("liquidChromeScale")
        updateOpticalParams("liquidChromeScale", *keys) {
            copy(
                liquidChromeScale = value.coerceIn(0.0f, 1.0f),
                liquidChromeIntensity = if (liquidChromeIntensity < 0.01f) 0.58f else liquidChromeIntensity
            )
        }
    }

    fun updateLiquidChromeMetal(value: Float) {
        val autoEnable = _uiState.value.params.liquidChromeIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("liquidChromeMetal", "liquidChromeIntensity") else arrayOf("liquidChromeMetal")
        updateOpticalParams("liquidChromeMetal", *keys) {
            copy(
                liquidChromeMetal = value.coerceIn(0.0f, 1.0f),
                liquidChromeIntensity = if (liquidChromeIntensity < 0.01f) 0.58f else liquidChromeIntensity
            )
        }
    }

    fun updatePrismEdgeSmear(value: Float) = updateOpticalParams("prismEdgeSmear", "prismEdgeSmear") {
        copy(prismEdgeSmear = value.coerceIn(0.0f, 1.0f))
    }

    fun updatePrismEdgeAngle(value: Float) {
        val autoEnable = _uiState.value.params.prismEdgeSmear < 0.01f
        val keys = if (autoEnable) arrayOf("prismEdgeAngle", "prismEdgeSmear") else arrayOf("prismEdgeAngle")
        updateOpticalParams("prismEdgeAngle", *keys) {
            copy(
                prismEdgeAngle = value.coerceIn(0.0f, 360.0f),
                prismEdgeSmear = if (prismEdgeSmear < 0.01f) 0.55f else prismEdgeSmear
            )
        }
    }

    fun updatePrismEdgeWidth(value: Float) {
        val autoEnable = _uiState.value.params.prismEdgeSmear < 0.01f
        val keys = if (autoEnable) arrayOf("prismEdgeWidth", "prismEdgeSmear") else arrayOf("prismEdgeWidth")
        updateOpticalParams("prismEdgeWidth", *keys) {
            copy(
                prismEdgeWidth = value.coerceIn(0.15f, 0.75f),
                prismEdgeSmear = if (prismEdgeSmear < 0.01f) 0.55f else prismEdgeSmear
            )
        }
    }

    fun updateFractalEcho(value: Float) = updateOpticalParams("fractalEcho", "fractalEcho") {
        copy(fractalEcho = value.coerceIn(0.0f, 1.0f))
    }

    fun updateFractalEchoSpread(value: Float) {
        val autoEnable = _uiState.value.params.fractalEcho < 0.01f
        val keys = if (autoEnable) arrayOf("fractalEchoSpread", "fractalEcho") else arrayOf("fractalEchoSpread")
        updateOpticalParams("fractalEchoSpread", *keys) {
            copy(
                fractalEchoSpread = value.coerceIn(0.15f, 1.0f),
                fractalEcho = if (fractalEcho < 0.01f) 0.52f else fractalEcho
            )
        }
    }

    fun updateIcmShutterBlur(value: Float) = updateOpticalParams("icmShutterBlur", "icmShutterBlur") {
        copy(icmShutterBlur = value.coerceIn(0.0f, 1.0f))
    }

    fun updateIcmShutterAngle(value: Float) {
        val autoEnable = _uiState.value.params.icmShutterBlur < 0.01f
        val keys = if (autoEnable) arrayOf("icmShutterAngle", "icmShutterBlur") else arrayOf("icmShutterAngle")
        updateOpticalParams("icmShutterAngle", *keys) {
            copy(
                icmShutterAngle = value.coerceIn(0.0f, 180.0f),
                icmShutterBlur = if (icmShutterBlur < 0.01f) 0.55f else icmShutterBlur
            )
        }
    }

    fun updateSplitPrism(value: Float) = updateOpticalParams("splitPrism", "splitPrism") {
        copy(splitPrism = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSplitPrismAngle(value: Float) {
        val autoEnable = _uiState.value.params.splitPrism < 0.01f
        val keys = if (autoEnable) arrayOf("splitPrismAngle", "splitPrism") else arrayOf("splitPrismAngle")
        updateOpticalParams("splitPrismAngle", *keys) {
            copy(
                splitPrismAngle = value.coerceIn(0.0f, 360.0f),
                splitPrism = if (splitPrism < 0.01f) 0.55f else splitPrism
            )
        }
    }

    fun updateHaloPrism(value: Float) = updateOpticalParams("haloPrism", "haloPrism") {
        copy(haloPrism = value.coerceIn(0.0f, 1.0f))
    }

    fun updateHaloPrismCenter(value: Float) {
        val autoEnable = _uiState.value.params.haloPrism < 0.01f
        val keys = if (autoEnable) arrayOf("haloPrismCenter", "haloPrism") else arrayOf("haloPrismCenter")
        updateOpticalParams("haloPrismCenter", *keys) {
            copy(
                haloPrismCenter = value.coerceIn(0.20f, 0.85f),
                haloPrism = if (haloPrism < 0.01f) 0.58f else haloPrism
            )
        }
    }

    fun updateSpectralPrism(value: Float) = updateOpticalParams("spectralPrism", "spectralPrism") {
        copy(spectralPrism = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSpectralPrismAngle(value: Float) {
        val autoEnable = _uiState.value.params.spectralPrism < 0.01f
        val keys = if (autoEnable) arrayOf("spectralPrismAngle", "spectralPrism") else arrayOf("spectralPrismAngle")
        updateOpticalParams("spectralPrismAngle", *keys) {
            copy(
                spectralPrismAngle = value.coerceIn(0.0f, 360.0f),
                spectralPrism = if (spectralPrism < 0.01f) 0.58f else spectralPrism
            )
        }
    }

    // 1. Y2K Porcelain / Glossy Specular («Перламутровый глянец»)
    fun updatePorcelainGloss(value: Float) = updateOpticalParams("porcelainGloss", "porcelainGloss") {
        copy(porcelainGloss = value.coerceIn(0.0f, 1.0f))
    }

    fun updatePorcelainTint(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.porcelainGloss < 0.01f && clamped > 0.005f
        val keys = if (autoEnable) arrayOf("porcelainTint", "porcelainGloss") else arrayOf("porcelainTint")
        updateOpticalParams("porcelainTint", *keys) {
            copy(
                porcelainTint = clamped,
                porcelainGloss = if (autoEnable) 0.56f else porcelainGloss
            )
        }
    }

    fun applyPorcelainTintPreset(tint: Float) {
        val clamped = tint.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.porcelainGloss < 0.05f
        val keys = if (autoEnable) arrayOf("porcelainTint", "porcelainGloss") else arrayOf("porcelainTint")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                porcelainTint = clamped,
                porcelainGloss = if (autoEnable) 0.58f else porcelainGloss
            )
        }
    }

    // 2. Cross-Screen Star Diffraction («Звёздная дифракция»)
    fun updateStarDiffIntensity(value: Float) = updateOpticalParams("starDiffIntensity", "starDiffIntensity") {
        copy(starDiffIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateStarDiffRays(sixRays: Boolean) {
        selectStarDiffShape(if (sixRays) StarDiffShape.SIX_RAYS else StarDiffShape.FOUR_RAYS)
    }

    fun selectStarDiffShape(shape: StarDiffShape) {
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.02f
        val keys = if (autoEnable) {
            arrayOf("starDiffShape", "starDiffRays", "starDiffIntensity")
        } else {
            arrayOf("starDiffShape", "starDiffRays")
        }
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                starDiffRays = if (shape == StarDiffShape.SIX_RAYS) 1.0f else 0.0f,
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity,
                editorial = editorial.copy(starDiffShape = shape.shaderShape)
            )
        }
    }

    fun selectStarDiffTone(tone: StarDiffTone) {
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.02f
        val keys = if (autoEnable) arrayOf("starDiffTone", "starDiffIntensity") else arrayOf("starDiffTone")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity,
                editorial = editorial.copy(starDiffTone = tone.shaderCode)
            )
        }
    }

    fun updateStarDiffDispersion(value: Float) {
        val clamped = value.coerceIn(-0.72f, 0.28f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && abs(clamped) > 0.01f
        val keys = if (autoEnable) arrayOf("starDiffDispersion", "starDiffIntensity") else arrayOf("starDiffDispersion")
        updateOpticalParams("starDiffDispersion", *keys) {
            copy(
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity,
                editorial = editorial.copy(starDiffDispersion = clamped)
            )
        }
    }

    fun updateStarDiffSoftness(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && clamped > 0.01f
        val keys = if (autoEnable) arrayOf("starDiffSoftness", "starDiffIntensity") else arrayOf("starDiffSoftness")
        updateOpticalParams("starDiffSoftness", *keys) {
            copy(
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity,
                editorial = editorial.copy(starDiffSoftness = clamped)
            )
        }
    }

    fun updatePointIsolation(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && clamped > 0.01f
        val keys = if (autoEnable) arrayOf("pointIsolation", "starDiffIntensity") else arrayOf("pointIsolation")
        updateOpticalParams("pointIsolation", *keys) {
            copy(
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity,
                editorial = editorial.copy(pointIsolation = clamped)
            )
        }
    }

    fun updateStarDiffLength(value: Float) {
        val clamped = value.coerceIn(-0.42f, 0.50f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && abs(clamped) > 0.005f
        val keys = if (autoEnable) arrayOf("starDiffLength", "starDiffIntensity") else arrayOf("starDiffLength")
        updateOpticalParams("starDiffLength", *keys) {
            copy(
                starDiffLength = clamped,
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity
            )
        }
    }

    fun updateStarDiffAngle(value: Float) {
        val clamped = value.coerceIn(0.0f, 180.0f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && clamped > 0.5f
        val keys = if (autoEnable) arrayOf("starDiffAngle", "starDiffIntensity") else arrayOf("starDiffAngle")
        updateOpticalParams("starDiffAngle", *keys) {
            copy(
                starDiffAngle = clamped,
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity
            )
        }
    }

    fun updateStarDiffThreshold(value: Float) {
        val clamped = value.coerceIn(-0.38f, 0.20f)
        val autoEnable = _uiState.value.params.starDiffIntensity < 0.01f && abs(clamped) > 0.005f
        val keys = if (autoEnable) arrayOf("starDiffThreshold", "starDiffIntensity") else arrayOf("starDiffThreshold")
        updateOpticalParams("starDiffThreshold", *keys) {
            copy(
                starDiffThreshold = clamped,
                starDiffIntensity = if (autoEnable) 0.64f else starDiffIntensity
            )
        }
    }

    // 4. Y2K Holographic Foil & Iridescent Sheen («Голография»)
    fun updateHologramIntensity(value: Float) = updateOpticalParams("hologramIntensity", "hologramIntensity") {
        copy(hologramIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateHologramSpectrum(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.hologramIntensity < 0.01f && clamped > 0.01f
        val keys = if (autoEnable) arrayOf("hologramSpectrum", "hologramIntensity") else arrayOf("hologramSpectrum")
        updateOpticalParams("hologramSpectrum", *keys) {
            copy(
                hologramSpectrum = clamped,
                hologramIntensity = if (autoEnable) 0.58f else hologramIntensity
            )
        }
    }

    fun updateHologramReach(value: Float) {
        val clamped = value.coerceIn(-0.35f, 0.45f)
        val autoEnable = _uiState.value.params.hologramIntensity < 0.01f && abs(clamped) > 0.01f
        val keys = if (autoEnable) arrayOf("hologramReach", "hologramIntensity") else arrayOf("hologramReach")
        updateOpticalParams("hologramReach", *keys) {
            copy(
                hologramReach = clamped,
                hologramIntensity = if (autoEnable) 0.58f else hologramIntensity
            )
        }
    }

    fun applyHologramPreset(spectrum: Float) {
        val clamped = spectrum.coerceIn(0.0f, 1.0f)
        val autoEnable = _uiState.value.params.hologramIntensity < 0.05f
        val keys = if (autoEnable) {
            arrayOf("hologramPalette", "hologramSpectrum", "hologramIntensity")
        } else {
            arrayOf("hologramPalette", "hologramSpectrum")
        }
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                hologramPalette = 0,
                hologramSpectrum = clamped,
                hologramIntensity = if (autoEnable) 0.62f else hologramIntensity
            )
        }
    }

    fun applyHologramPalette(palette: HologramPalette) {
        val autoEnable = _uiState.value.params.hologramIntensity < 0.05f
        val keys = if (autoEnable) {
            arrayOf("hologramPalette", "hologramSpectrum", "hologramIntensity")
        } else {
            arrayOf("hologramPalette", "hologramSpectrum")
        }
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                hologramPalette = palette.shaderCode,
                hologramSpectrum = palette.defaultSpectrum,
                hologramIntensity = if (autoEnable) 0.62f else hologramIntensity
            )
        }
    }

    // 5. Classic 80s-90s Silk Net Diffusion («Шёлк»)
    fun updateSilkNetIntensity(value: Float) = updateOpticalParams("silkNetIntensity", "silkNetIntensity") {
        copy(silkNetIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSilkNetGrid(value: Float) = updateOpticalParams("silkNetGrid", "silkNetGrid") {
        copy(silkNetGrid = value.coerceIn(0.0f, 1.0f))
    }

    fun updateSilkNetWarmth(value: Float) {
        val clamped = value.coerceIn(-1.0f, 1.0f)
        val autoEnable = _uiState.value.params.silkNetIntensity < 0.01f && _uiState.value.params.silkNetGrid < 0.01f && abs(clamped) > 0.02f
        val keys = if (autoEnable) arrayOf("silkNetWarmth", "silkNetIntensity") else arrayOf("silkNetWarmth")
        updateOpticalParams("silkNetWarmth", *keys) {
            copy(
                silkNetWarmth = clamped,
                silkNetIntensity = if (autoEnable) 0.52f else silkNetIntensity
            )
        }
    }

    // 6. Digicam 2003 Direct CCD Flash & Vertical Smear («Вспышка CCD»)
    fun updateCcdFlashIntensity(value: Float) = updateOpticalParams("ccdFlashIntensity", "ccdFlashIntensity") {
        copy(ccdFlashIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateCcdVerticalSmear(value: Float) = updateOpticalParams("ccdVerticalSmear", "ccdVerticalSmear") {
        copy(ccdVerticalSmear = value.coerceIn(0.0f, 1.0f))
    }

    fun updateCcdFlashTone(value: Float) {
        val clamped = value.coerceIn(-1.0f, 1.0f)
        val autoEnable = _uiState.value.params.ccdFlashIntensity < 0.01f && abs(clamped) > 0.02f
        val keys = if (autoEnable) arrayOf("ccdFlashTone", "ccdFlashIntensity") else arrayOf("ccdFlashTone")
        updateOpticalParams("ccdFlashTone", *keys) {
            copy(
                ccdFlashTone = clamped,
                ccdFlashIntensity = if (autoEnable) 0.55f else ccdFlashIntensity
            )
        }
    }

    // 6b. Dreamcore Rainbow Window Prism & Ethereal Aura («Призма сна»)
    fun updateDreamcorePrismIntensity(value: Float) = updateOpticalParams("dreamcorePrismIntensity", "dreamcorePrismIntensity") {
        copy(dreamcorePrismIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun updateDreamcorePrismAngle(value: Float) {
        val wrapped = ((value % 360.0f) + 360.0f) % 360.0f
        val autoEnable = _uiState.value.params.dreamcorePrismIntensity < 0.01f
        val keys = if (autoEnable) arrayOf("dreamcorePrismAngle", "dreamcorePrismIntensity") else arrayOf("dreamcorePrismAngle")
        updateOpticalParams("dreamcorePrismAngle", *keys) {
            copy(
                dreamcorePrismAngle = wrapped,
                dreamcorePrismIntensity = if (autoEnable) 0.56f else dreamcorePrismIntensity
            )
        }
    }

    fun updateDreamcoreAuraIntensity(value: Float) = updateOpticalParams("dreamcoreAuraIntensity", "dreamcoreAuraIntensity") {
        copy(dreamcoreAuraIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun selectDreamcoreAuraStyle(style: DreamcoreAuraStyle) {
        val cur = _uiState.value.params
        val toggleOff = cur.dreamcoreAuraStyle == style.shaderCode && cur.dreamcoreAuraIntensity > 0.02f
        val autoEnable = cur.dreamcoreAuraIntensity < 0.02f
        val keys = arrayOf("dreamcoreAuraStyle", "dreamcoreAuraIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                dreamcoreAuraStyle = style.shaderCode,
                dreamcoreAuraIntensity = when {
                    toggleOff -> 0.0f
                    autoEnable -> 0.62f
                    else -> dreamcoreAuraIntensity
                }
            )
        }
    }

    // 7. Organic 35mm Film Light Leaks («Засветка»)
    fun updateFilmLeakIntensity(value: Float) = updateOpticalParams("filmLeakIntensity", "filmLeakIntensity") {
        copy(filmLeakIntensity = value.coerceIn(0.0f, 1.0f))
    }

    fun selectFilmLeakPalette(palette: FilmLeakPalette) {
        val cur = _uiState.value.params
        val toggleOff = cur.filmLeakPalette == palette && cur.filmLeakIntensity > 0.02f
        val autoEnable = cur.filmLeakIntensity < 0.02f
        val keys = arrayOf("filmLeakPalette", "filmLeakIntensity")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                filmLeakPalette = palette,
                filmLeakIntensity = when {
                    toggleOff -> 0.0f
                    autoEnable -> 0.56f
                    else -> filmLeakIntensity
                }
            )
        }
    }

    fun updateFilmLeakAngle(value: Float) {
        val clamped = value.coerceIn(0.0f, 360.0f)
        val autoEnable = _uiState.value.params.filmLeakIntensity < 0.01f && clamped > 0.5f
        val keys = if (autoEnable) arrayOf("filmLeakAngle", "filmLeakIntensity") else arrayOf("filmLeakAngle")
        updateOpticalParams("filmLeakAngle", *keys) {
            copy(
                filmLeakAngle = clamped,
                filmLeakIntensity = if (autoEnable) 0.56f else filmLeakIntensity
            )
        }
    }

    // 8. Manual Analog Video Deck («VHS / Betacam SP»)
    fun applyVhsDeckPreset(deck: VhsDeckPreset) {
        updateOpticalParams(
            continuousKey = null,
            "vhsChromaSmear", "vhsLumaSharpen", "vhsLineJitter",
            "vhsChromaNoise", "vhsTapeFloor", "vhsFloorTint"
        ) {
            copy(
                vhsChromaSmear = deck.chromaSmear,
                vhsLumaSharpen = deck.lumaSharpen,
                vhsLineJitter = deck.lineJitter,
                vhsChromaNoise = deck.chromaNoise,
                vhsTapeFloor = deck.tapeFloor,
                vhsFloorTint = deck.floorTint
            )
        }
    }

    fun updateVhsChromaSmear(value: Float) = updateOpticalParams("vhsChromaSmear", "vhsChromaSmear") {
        copy(vhsChromaSmear = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVhsLumaSharpen(value: Float) = updateOpticalParams("vhsLumaSharpen", "vhsLumaSharpen") {
        copy(vhsLumaSharpen = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVhsLineJitter(value: Float) = updateOpticalParams("vhsLineJitter", "vhsLineJitter") {
        copy(vhsLineJitter = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVhsChromaNoise(value: Float) = updateOpticalParams("vhsChromaNoise", "vhsChromaNoise") {
        copy(vhsChromaNoise = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVhsTapeFloor(value: Float) = updateOpticalParams("vhsTapeFloor", "vhsTapeFloor") {
        copy(vhsTapeFloor = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVhsFloorTint(value: Float) {
        val clamped = value.coerceIn(-1.0f, 1.0f)
        val autoEnable = _uiState.value.params.vhsTapeFloor < 0.01f && abs(clamped) > 0.02f
        val keys = if (autoEnable) arrayOf("vhsFloorTint", "vhsTapeFloor") else arrayOf("vhsFloorTint")
        updateOpticalParams("vhsFloorTint", *keys) {
            copy(
                vhsFloorTint = clamped,
                vhsTapeFloor = if (autoEnable) 0.32f else vhsTapeFloor
            )
        }
    }

    // 3. Y2K Spectral Cross («Спектральный кросс» — Duotone / Gel Split)
    fun updateSpectralCrossIntensity(value: Float) =
        updateOpticalParams("spectralCrossIntensity", "spectralCrossIntensity") {
            copy(spectralCrossIntensity = value.coerceIn(0.0f, 1.0f))
        }

    fun updateSpectralCrossHiHue(value: Float) {
        val clamped = value.coerceIn(0.0f, 360.0f)
        val autoEnable = _uiState.value.params.spectralCrossIntensity < 0.01f && clamped > 0.5f
        val keys = if (autoEnable) arrayOf("spectralCrossHiHue", "spectralCrossIntensity") else arrayOf("spectralCrossHiHue")
        updateOpticalParams("spectralCrossHiHue", *keys) {
            copy(
                spectralCrossHiHue = clamped,
                spectralCrossIntensity = if (autoEnable) 0.64f else spectralCrossIntensity
            )
        }
    }

    fun updateSpectralCrossShHue(value: Float) {
        val clamped = value.coerceIn(0.0f, 360.0f)
        val autoEnable = _uiState.value.params.spectralCrossIntensity < 0.01f && clamped > 0.5f
        val keys = if (autoEnable) arrayOf("spectralCrossShHue", "spectralCrossIntensity") else arrayOf("spectralCrossShHue")
        updateOpticalParams("spectralCrossShHue", *keys) {
            copy(
                spectralCrossShHue = clamped,
                spectralCrossIntensity = if (autoEnable) 0.64f else spectralCrossIntensity
            )
        }
    }

    fun applySpectralCrossPair(hiHue: Float, shHue: Float) {
        val autoEnable = _uiState.value.params.spectralCrossIntensity < 0.05f
        val keys = if (autoEnable) {
            arrayOf("spectralCrossHiHue", "spectralCrossShHue", "spectralCrossIntensity")
        } else {
            arrayOf("spectralCrossHiHue", "spectralCrossShHue")
        }
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                spectralCrossHiHue = hiHue.coerceIn(0.0f, 360.0f),
                spectralCrossShHue = shHue.coerceIn(0.0f, 360.0f),
                spectralCrossIntensity = if (autoEnable) 0.64f else spectralCrossIntensity
            )
        }
    }

    fun updatePushProcess(value: Float) = updateOpticalParams("pushProcess", "pushProcess") {
        copy(
            pushProcess = value.coerceIn(-1.0f, 2.0f),
            bypassFilmProfile = false
        )
    }

    fun updateFilmRollOff(value: Float) = updateOpticalParams("filmRollOff") {
        copy(filmRollOff = value.coerceIn(0.0f, 1.0f))
    }

    fun updateVignette(value: Float) = updateOpticalParams("vignette", "vignette") {
        val v = value.coerceIn(-1.0f, 1.0f)
        copy(
            vignette = v,
            bypassVignette = if (abs(v) > 0.01f) false else bypassVignette
        )
    }

    fun updateVignetteSize(value: Float) {
        val autoEnable = abs(_uiState.value.params.vignette) < 0.01f
        val keys = if (autoEnable) arrayOf("vignetteSize", "vignette") else arrayOf("vignetteSize")
        updateOpticalParams("vignetteSize", *keys) {
            copy(
                vignetteSize = value.coerceIn(0.10f, 1.0f),
                vignette = if (abs(vignette) < 0.01f) -0.24f else vignette,
                bypassVignette = false
            )
        }
    }

    fun updateVignetteAspectRatio(value: Float) {
        val autoEnable = abs(_uiState.value.params.vignette) < 0.01f
        val keys = if (autoEnable) arrayOf("vignetteAspectRatio", "vignette") else arrayOf("vignetteAspectRatio")
        updateOpticalParams("vignetteAspectRatio", *keys) {
            copy(
                vignetteAspectRatio = value.coerceIn(-1.0f, 1.0f),
                vignette = if (abs(vignette) < 0.01f) -0.24f else vignette,
                bypassVignette = false
            )
        }
    }

    fun updateVignetteFeather(value: Float) {
        val autoEnable = abs(_uiState.value.params.vignette) < 0.01f
        val keys = if (autoEnable) arrayOf("vignetteFeather", "vignette") else arrayOf("vignetteFeather")
        updateOpticalParams("vignetteFeather", *keys) {
            copy(
                vignetteFeather = value.coerceIn(0.05f, 1.0f),
                vignette = if (abs(vignette) < 0.01f) -0.24f else vignette,
                bypassVignette = false
            )
        }
    }

    fun randomizeGrainSeed() {
        val autoEnable = _uiState.value.params.grainAmount < 0.01f
        val keys = if (autoEnable) arrayOf("grainSeed", "grainAmount") else arrayOf("grainSeed")
        updateOpticalParams(continuousKey = null, *keys) {
            copy(
                grainSeed = (grainSeed + 7.31f) % 97.0f,
                grainAmount = if (grainAmount < 0.01f) 0.28f else grainAmount,
                bypassGrain = false
            )
        }
        postTransientBanner("Новый рисунок зерна", 1100L)
    }

    // =========================================================================
    // DEHANCER COLOR SCIENCE UPDATES (For Presets & Export Pipeline)
    // =========================================================================

    // Film Developer Updates
    fun updateDevContrastBoost(value: Float) = updateOpticalParams("devContrastBoost", "devContrastBoost") {
        copy(devContrastBoost = value.coerceIn(-0.50f, 1.0f), bypassDeveloper = false)
    }

    fun updateDevGamma(value: Float) = updateOpticalParams("devGamma", "devGamma") {
        copy(devGamma = value.coerceIn(-0.50f, 0.50f), bypassDeveloper = false)
    }

    fun updateDevColorSeparation(value: Float) = updateOpticalParams("devColorSeparation", "devColorSeparation") {
        copy(devColorSeparation = value.coerceIn(-0.50f, 1.0f), bypassDeveloper = false)
    }

    // Film Compression Updates
    fun updateCompWhitePoint(value: Float) = updateOpticalParams("compWhitePoint") {
        copy(
            compWhitePoint = value.coerceIn(0.50f, 1.0f),
            compImpact = if (compImpact < 0.02f) 0.45f else compImpact,
            bypassCompression = false
        )
    }

    fun updateCompTonalRange(value: Float) = updateOpticalParams("compTonalRange") {
        copy(
            compTonalRange = value.coerceIn(0.0f, 1.0f),
            compImpact = if (compImpact < 0.02f) 0.45f else compImpact,
            bypassCompression = false
        )
    }

    fun updateCompImpact(value: Float) = updateOpticalParams("compImpact") {
        copy(compImpact = value.coerceIn(0.0f, 1.0f), bypassCompression = false)
    }

    // Expand Updates
    fun updateExpandBlackPoint(value: Float) = updateOpticalParams("expandBlackPoint") {
        copy(expandBlackPoint = value.coerceIn(-0.35f, 0.35f), bypassExpand = false)
    }

    fun updateExpandWhitePoint(value: Float) = updateOpticalParams("expandWhitePoint") {
        copy(expandWhitePoint = value.coerceIn(-0.35f, 0.35f), bypassExpand = false)
    }

    // Print Paper Updates
    fun selectPrintPaperProfile(profile: PrintPaperProfile) = updateOpticalParams(continuousKey = null) {
        copy(printPaperProfile = profile, bypassPrint = false)
    }

    fun updatePrintTonalContrast(value: Float) = updateOpticalParams("printTonalContrast") {
        copy(printTonalContrast = value.coerceIn(-0.50f, 0.50f), bypassPrint = false)
    }

    // Color Head Updates
    fun updateColorHeadYellowBlue(value: Float) = updateOpticalParams("colorHeadYellowBlue") {
        copy(colorHeadYellowBlue = value.coerceIn(-1.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadMagentaGreen(value: Float) = updateOpticalParams("colorHeadMagentaGreen") {
        copy(colorHeadMagentaGreen = value.coerceIn(-1.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadCyanRed(value: Float) = updateOpticalParams("colorHeadCyanRed") {
        copy(colorHeadCyanRed = value.coerceIn(-1.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadShadowsTone(value: Float) = updateOpticalParams("colorHeadShadowsTone") {
        copy(colorHeadShadowsTone = value.coerceIn(0.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadMidtonesTone(value: Float) = updateOpticalParams("colorHeadMidtonesTone") {
        copy(colorHeadMidtonesTone = value.coerceIn(0.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadHighlightsTone(value: Float) = updateOpticalParams("colorHeadHighlightsTone") {
        copy(colorHeadHighlightsTone = value.coerceIn(0.0f, 1.0f), bypassColorHead = false)
    }

    fun updateColorHeadPreserveExposure(value: Float) = updateOpticalParams("colorHeadPreserveExposure") {
        copy(colorHeadPreserveExposure = value.coerceIn(0.0f, 1.0f), bypassColorHead = false)
    }

    /**
     * 1-Tap Instant User Preset Save directly from the Dehancer Toolbar or Preset Bar.
     */
    fun quickSaveCurrentAsUserPreset(context: Context? = null) {
        val existingNames = _uiState.value.userRecipes.mapTo(mutableSetOf()) { it.name }
        var nextNum = _uiState.value.userRecipes.size + 1
        while ("Пресет #$nextNum" in existingNames) {
            nextNum++
        }
        saveCurrentAsUserRecipe("Пресет #$nextNum", context)
    }

    // Geometry, Perspective & Crop Confirmation Controls
    fun beginGeometrySession() {
        val state = _uiState.value
        if (geometryEditSession?.plateLoadSequence == state.plateLoadSequence) return
        geometryEditSession = GeometryEditSession(
            state.plateLoadSequence, state.params, state.activeUprightMode,
            undoStack.toList(), redoStack.toList(),
            lastContinuousEditKey, lastContinuousEditTimestampMs
        )
        lastContinuousEditKey = null
        setGeometryEditOverlay(true)
    }

    fun cancelGeometrySession() {
        val session = geometryEditSession ?: return
        geometryEditSession = null
        if (_uiState.value.plateLoadSequence != session.plateLoadSequence) return

        val analysisJob = perspectiveAnalysisJob
        perspectiveAnalysisJob = null
        analysisJob?.cancel()
        bannerDismissJob?.cancel()
        undoStack.clear()
        undoStack.addAll(session.undo)
        redoStack.clear()
        redoStack.addAll(session.redo)
        lastContinuousEditKey = session.continuousEditKey
        lastContinuousEditTimestampMs = session.continuousEditTimestampMs
        val original = session.params
        _uiState.update { state ->
            state.copy(
                activeUprightMode = session.uprightMode,
                isAnalyzingPerspective = false,
                statusBannerMessage = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    straightenDegrees = original.straightenDegrees,
                    verticalPerspective = original.verticalPerspective,
                    horizontalPerspective = original.horizontalPerspective,
                    quarterTurns = original.quarterTurns,
                    flipHorizontal = original.flipHorizontal,
                    flipVertical = original.flipVertical,
                    cropLeft = original.cropLeft,
                    cropTop = original.cropTop,
                    cropRight = original.cropRight,
                    cropBottom = original.cropBottom,
                    cropAspectPreset = original.cropAspectPreset,
                    isCropAspectInverted = original.isCropAspectInverted,
                    galleryFrame = original.galleryFrame,
                    isGeometryEditActive = false,
                    zoom = original.zoom,
                    panX = original.panX,
                    panY = original.panY
                )
            )
        }
    }

    fun confirmGeometryCrop() {
        val stateNow = _uiState.value
        if (stateNow.isAnalyzingPerspective ||
            geometryEditSession?.plateLoadSequence != stateNow.plateLoadSequence
        ) return
        geometryEditSession = null
        lastContinuousEditKey = null
        val w = stateNow.effectiveOutputWidth
        val h = stateNow.effectiveOutputHeight
        _uiState.update { state ->
            state.copy(
                params = state.params.copy(
                    isGeometryEditActive = false
                )
            )
        }
        draftContext?.let(::flushDraft)
        val msg = if (w > 0 && h > 0) "Кадр применён · $w × $h" else "Кадр применён"
        postTransientBanner(msg, 1600L)
    }

    fun setGeometryEditOverlay(visible: Boolean) {
        _uiState.update { state ->
            if (state.params.isGeometryEditActive == visible) {
                state
            } else {
                state.copy(
                    params = state.params.copy(
                        isGeometryEditActive = visible
                    )
                )
            }
        }
    }

    fun updateStraightenDegrees(deg: Float) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot("straightenDegrees")
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                activeUprightMode = null,
                statusBannerMessage = null,
                params = state.params.copy(
                    straightenDegrees = deg.coerceIn(-20.0f, 20.0f),
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun updateVerticalPerspective(value: Float) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot("verticalPerspective")
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                activeUprightMode = null,
                statusBannerMessage = null,
                params = state.params.copy(
                    verticalPerspective = value.coerceIn(-0.75f, 0.75f),
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun updateHorizontalPerspective(value: Float) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot("horizontalPerspective")
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                activeUprightMode = null,
                statusBannerMessage = null,
                params = state.params.copy(
                    horizontalPerspective = value.coerceIn(-0.75f, 0.75f),
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun rotate90Clockwise() {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val nextTurns = (state.params.quarterTurns + 1) % 4
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = state.params.copy(
                    quarterTurns = nextTurns,
                    cropLeft = 0f,
                    cropTop = 0f,
                    cropRight = 1f,
                    cropBottom = 1f,
                    cropAspectPreset = CropAspectPreset.FREE,
                    isCropAspectInverted = false,
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun toggleFlipHorizontal() {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = state.params.copy(flipHorizontal = !state.params.flipHorizontal)
            )
        }
    }

    fun toggleFlipVertical() {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = state.params.copy(flipVertical = !state.params.flipVertical)
            )
        }
    }

    fun selectCropAspectPreset(preset: CropAspectPreset) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val swapped = (cur.quarterTurns % 2) != 0
            val w = (if (swapped) state.imageHeight else state.imageWidth).coerceAtLeast(1).toFloat()
            val h = (if (swapped) state.imageWidth else state.imageHeight).coerceAtLeast(1).toFloat()
            val imgAspect = w / h

            val targetRatio = GeometryMath.resolveTargetAspectRatio(
                preset = preset,
                isInverted = false,
                imageAspect = imgAspect
            )

            if (targetRatio == null) {
                state.copy(
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    statusBannerMessage = null,
                    params = cur.copy(
                        cropAspectPreset = preset,
                        isCropAspectInverted = false,
                        isGeometryEditActive = true
                    )
                )
            } else {
                val bounds = if (preset == CropAspectPreset.ORIGINAL) {
                    floatArrayOf(0f, 0f, 1f, 1f)
                } else {
                    GeometryMath.constrainCropRectToAspect(
                        currentLeft = cur.cropLeft,
                        currentTop = cur.cropTop,
                        currentRight = cur.cropRight,
                        currentBottom = cur.cropBottom,
                        imageAspect = imgAspect,
                        targetAspectWidthToHeight = targetRatio,
                        maximizeInFrame = true
                    )
                }
                state.copy(
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    statusBannerMessage = null,
                    params = cur.copy(
                        cropAspectPreset = preset,
                        isCropAspectInverted = false,
                        cropLeft = bounds[0],
                        cropTop = bounds[1],
                        cropRight = bounds[2],
                        cropBottom = bounds[3],
                        isGeometryEditActive = true
                    )
                )
            }
        }
    }

    /**
     * Inverts the orientation of the active crop frame (`aspectRatio = 1f / aspectRatio`):
     * - Paired presets (`3:2 <-> 2:3`, `16:9 <-> 9:16`) switch directly to their counterpart chip.
     * - Single-orientation locked presets (`4:5 <-> 5:4`, `Оригинал`) toggle [FortnoxParams.isCropAspectInverted].
     * - `1:1` (or square `Оригинал`) smoothly transitions into portrait/landscape (`4:5` / `5:4`) around the crop center.
     * - `Свободно` swaps the current crop box's physical width and height (or reshapes square free crops to portrait/landscape).
     * Always fits strictly within oriented photo bounds and records an Undo/Redo snapshot.
     */
    fun toggleCropAspectOrientation() {
        bannerDismissJob?.cancel()
        recordUndoSnapshot()
        _uiState.update { state ->
            val cur = state.params
            val swapped = (cur.quarterTurns % 2) != 0
            val w = (if (swapped) state.imageHeight else state.imageWidth).coerceAtLeast(1).toFloat()
            val h = (if (swapped) state.imageWidth else state.imageHeight).coerceAtLeast(1).toFloat()
            val imgAspect = w / h

            val nextPreset: CropAspectPreset
            val nextInverted: Boolean
            val targetAspect: Float?

            when (cur.cropAspectPreset) {
                CropAspectPreset.CLASSIC_3_2 -> {
                    nextPreset = CropAspectPreset.CLASSIC_2_3
                    nextInverted = false
                    targetAspect = nextPreset.ratioWidthToHeight
                }
                CropAspectPreset.CLASSIC_2_3 -> {
                    nextPreset = CropAspectPreset.CLASSIC_3_2
                    nextInverted = false
                    targetAspect = nextPreset.ratioWidthToHeight
                }
                CropAspectPreset.CINEMA_16_9 -> {
                    nextPreset = CropAspectPreset.STORIES_9_16
                    nextInverted = false
                    targetAspect = nextPreset.ratioWidthToHeight
                }
                CropAspectPreset.STORIES_9_16 -> {
                    nextPreset = CropAspectPreset.CINEMA_16_9
                    nextInverted = false
                    targetAspect = nextPreset.ratioWidthToHeight
                }
                CropAspectPreset.PORTRAIT_4_5 -> {
                    nextPreset = CropAspectPreset.PORTRAIT_4_5
                    nextInverted = !cur.isCropAspectInverted
                    targetAspect = GeometryMath.resolveTargetAspectRatio(nextPreset, nextInverted, imgAspect)
                }
                CropAspectPreset.ORIGINAL -> {
                    if (abs(imgAspect - 1.0f) <= 0.02f) {
                        nextPreset = CropAspectPreset.PORTRAIT_4_5
                        nextInverted = false
                        targetAspect = nextPreset.ratioWidthToHeight
                    } else {
                        nextPreset = CropAspectPreset.ORIGINAL
                        nextInverted = !cur.isCropAspectInverted
                        targetAspect = GeometryMath.resolveTargetAspectRatio(nextPreset, nextInverted, imgAspect)
                    }
                }
                CropAspectPreset.SQUARE -> {
                    nextPreset = CropAspectPreset.PORTRAIT_4_5
                    nextInverted = imgAspect < 1.0f
                    targetAspect = GeometryMath.resolveTargetAspectRatio(nextPreset, nextInverted, imgAspect)
                }
                CropAspectPreset.FREE -> {
                    nextPreset = CropAspectPreset.FREE
                    nextInverted = !cur.isCropAspectInverted
                    targetAspect = null
                }
            }

            val bounds = if (nextPreset == CropAspectPreset.ORIGINAL && !nextInverted) {
                floatArrayOf(0f, 0f, 1f, 1f)
            } else {
                GeometryMath.invertCropRect(
                    currentLeft = cur.cropLeft,
                    currentTop = cur.cropTop,
                    currentRight = cur.cropRight,
                    currentBottom = cur.cropBottom,
                    imageAspect = imgAspect,
                    targetInvertedAspect = targetAspect
                )
            }

            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = cur.copy(
                    cropAspectPreset = nextPreset,
                    isCropAspectInverted = nextInverted,
                    cropLeft = bounds[0],
                    cropTop = bounds[1],
                    cropRight = bounds[2],
                    cropBottom = bounds[3],
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun updateCropRect(left: Float, top: Float, right: Float, bottom: Float) {
        bannerDismissJob?.cancel()
        recordUndoSnapshot("cropRect")
        _uiState.update { state ->
            val minSpan = 0.12f
            val cur = state.params
            var l = left.coerceIn(0f, 1f - minSpan)
            var t = top.coerceIn(0f, 1f - minSpan)
            var r = right.coerceIn(l + minSpan, 1f)
            var b = bottom.coerceIn(t + minSpan, 1f)

            val swapped = (cur.quarterTurns % 2) != 0
            val w = (if (swapped) state.imageHeight else state.imageWidth).coerceAtLeast(1).toFloat()
            val h = (if (swapped) state.imageWidth else state.imageHeight).coerceAtLeast(1).toFloat()
            val imgAspect = w / h

            val targetRatio = GeometryMath.resolveTargetAspectRatio(
                preset = cur.cropAspectPreset,
                isInverted = cur.isCropAspectInverted,
                imageAspect = imgAspect
            )

            if (targetRatio != null) {
                val constrained = GeometryMath.constrainCropRectToAspect(
                    currentLeft = l,
                    currentTop = t,
                    currentRight = r,
                    currentBottom = b,
                    imageAspect = imgAspect,
                    targetAspectWidthToHeight = targetRatio,
                    maximizeInFrame = false
                )
                l = constrained[0]
                t = constrained[1]
                r = constrained[2]
                b = constrained[3]
            }

            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = cur.copy(
                    cropLeft = l,
                    cropTop = t,
                    cropRight = r,
                    cropBottom = b,
                    isGeometryEditActive = true
                )
            )
        }
    }

    fun autoAlignPerspective(mode: UprightMode = UprightMode.AUTO) {
        val bmp = _uiState.value.bitmap
        if (bmp == null) {
            postTransientBanner("Сначала откройте фото", 1600L)
            return
        }
        if (_uiState.value.isAnalyzingPerspective) return

        val previousMode = _uiState.value.activeUprightMode
        val currentParams = _uiState.value.params
        val currentRoll = currentParams.straightenDegrees
        val quarterTurns = currentParams.quarterTurns
        val flipH = currentParams.flipHorizontal
        val flipV = currentParams.flipVertical
        bannerDismissJob?.cancel()
        _uiState.update {
            it.copy(
                isAnalyzingPerspective = true,
                activeUprightMode = mode,
                statusBannerMessage = null
            )
        }

        perspectiveAnalysisJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    PerspectiveAnalyzer.analyze(
                        bitmap = bmp,
                        mode = mode,
                        currentStraightenDegrees = currentRoll,
                        quarterTurns = quarterTurns,
                        flipHorizontal = flipH,
                        flipVertical = flipV,
                        currentVerticalPerspective = currentParams.verticalPerspective,
                        currentHorizontalPerspective = currentParams.horizontalPerspective
                    )
                }
                val latest = _uiState.value
                if (latest.bitmap !== bmp || latest.params != currentParams) return@launch

                val totalLines = result.detectedHorizontalLines + result.detectedVerticalLines
                if (totalLines == 0 || result.confidence <= 0f) {
                    postTransientBanner("Линии не найдены", 1800L)
                    return@launch
                }

                val correctedParams = currentParams.copy(
                    straightenDegrees = result.straightenDegrees,
                    verticalPerspective = result.verticalPerspective,
                    horizontalPerspective = result.horizontalPerspective
                )
                if (correctedParams == currentParams) {
                    postTransientBanner("Уже ровно", 1800L)
                    return@launch
                }
                recordUndoSnapshot(upright = previousMode)

                _uiState.update { state ->
                    state.copy(
                        isAnalyzingPerspective = false,
                        activeUprightMode = mode,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        params = correctedParams
                    )
                }
                postTransientBanner("Выровнено", 1400L)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                postTransientBanner("Не удалось выровнять", 1800L)
            } finally {
                if (perspectiveAnalysisJob === coroutineContext[Job]) {
                    perspectiveAnalysisJob = null
                    _uiState.update { state ->
                        // A failed or superseded analysis must not mark a correction as applied.
                        if (state.isAnalyzingPerspective && state.activeUprightMode == mode) {
                            state.copy(isAnalyzingPerspective = false, activeUprightMode = previousMode)
                        } else {
                            state.copy(isAnalyzingPerspective = false)
                        }
                    }
                }
            }
        }
    }

    fun setGeometryEditActive(active: Boolean) {
        _uiState.update { state ->
            if (state.params.isGeometryEditActive == active) {
                state
            } else {
                state.copy(
                    params = state.params.copy(
                        isGeometryEditActive = active,
                        zoom = if (active) 1f else state.params.zoom,
                        panX = if (active) 0f else state.params.panX,
                        panY = if (active) 0f else state.params.panY
                    )
                )
            }
        }
    }

    fun selectGalleryFrameColor(color: GalleryFrameColor) {
        if (_uiState.value.params.frameColorMode == color) return
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    isGeometryEditActive = false,
                    galleryFrame = state.params.galleryFrame.copy(colorMode = color)
                )
            )
        }
    }

    fun selectGalleryFrameRatio(ratio: GalleryFrameRatio) {
        val frame = _uiState.value.params.galleryFrame
        if (frame.isActive && frame.canvasRatio == ratio) return
        recordUndoSnapshot()
        _uiState.update { state ->
            val currentFrame = state.params.galleryFrame
            val nextColor = if (currentFrame.colorMode == GalleryFrameColor.NONE) {
                GalleryFrameColor.WHITE
            } else {
                currentFrame.colorMode
            }
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    isGeometryEditActive = false,
                    galleryFrame = currentFrame.copy(
                        colorMode = nextColor,
                        canvasRatio = ratio
                    )
                )
            )
        }
    }

    fun updateGalleryFrameThickness(value: Float) {
        val clamped = value.coerceIn(0.02f, 0.22f)
        recordUndoSnapshot(continuousKey = "frame_thickness")
        _uiState.update { state ->
            val currentFrame = state.params.galleryFrame
            val nextColor = if (currentFrame.colorMode == GalleryFrameColor.NONE) {
                GalleryFrameColor.WHITE
            } else {
                currentFrame.colorMode
            }
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    isGeometryEditActive = false,
                    galleryFrame = currentFrame.copy(
                        colorMode = nextColor,
                        thickness = clamped
                    )
                )
            )
        }
    }

    fun toggleGalleryFrameBottom() {
        recordUndoSnapshot()
        _uiState.update { state ->
            val currentFrame = state.params.galleryFrame
            val nextColor = if (currentFrame.colorMode == GalleryFrameColor.NONE) {
                GalleryFrameColor.WHITE
            } else {
                currentFrame.colorMode
            }
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(
                    isGeometryEditActive = false,
                    galleryFrame = currentFrame.copy(
                        colorMode = nextColor,
                        galleryBottom = !currentFrame.galleryBottom
                    )
                )
            )
        }
    }

    fun resetGalleryFrame() {
        if (!_uiState.value.params.hasGalleryFrame) return
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                params = state.params.copy(galleryFrame = GalleryFrameParams())
            )
        }
        postTransientBanner("Рамка сброшена", 1300L)
    }

    fun selectFisheyeLensType(lensType: FisheyeLensType) {
        updateOpticalParams(continuousKey = null, "fisheyeOptics") {
            val nextStrength = if (fisheyeOptics.strength <= 0.01f) 0.65f else fisheyeOptics.strength
            copy(
                fisheyeOptics = fisheyeOptics.copy(
                    lensType = lensType,
                    strength = nextStrength
                )
            )
        }
        postTransientBanner("Фишай: ${lensType.label}", 1300L)
    }

    fun updateFisheyeStrength(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        updateOpticalParams(continuousKey = "fisheye_strength", "fisheyeOptics") {
            copy(fisheyeOptics = fisheyeOptics.copy(strength = clamped))
        }
    }

    fun updateFisheyeZoom(value: Float) {
        val clamped = value.coerceIn(0.70f, 1.40f)
        updateOpticalParams(continuousKey = "fisheye_zoom", "fisheyeOptics") {
            copy(fisheyeOptics = fisheyeOptics.copy(zoom = clamped))
        }
    }

    fun updateFisheyeChroma(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        updateOpticalParams(continuousKey = "fisheye_chroma", "fisheyeOptics") {
            copy(fisheyeOptics = fisheyeOptics.copy(chroma = clamped))
        }
    }

    fun updateFisheyeVignette(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        updateOpticalParams(continuousKey = "fisheye_vignette", "fisheyeOptics") {
            copy(fisheyeOptics = fisheyeOptics.copy(vignette = clamped))
        }
    }

    private fun stopPerspectiveAnalysis() {
        val pending = perspectiveAnalysisJob ?: return
        perspectiveAnalysisJob = null
        pending.cancel()
        _uiState.update { it.copy(isAnalyzingPerspective = false, activeUprightMode = null) }
    }

    fun resetGeometry(keepFrame: Boolean = false) {
        stopPerspectiveAnalysis()
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                activeUprightMode = null,
                params = state.params.copy(
                    straightenDegrees = 0f,
                    verticalPerspective = 0f,
                    horizontalPerspective = 0f,
                    quarterTurns = 0,
                    flipHorizontal = false,
                    flipVertical = false,
                    cropLeft = 0f,
                    cropTop = 0f,
                    cropRight = 1f,
                    cropBottom = 1f,
                    cropAspectPreset = CropAspectPreset.FREE,
                    isCropAspectInverted = false,
                    galleryFrame = if (keepFrame) state.params.galleryFrame else GalleryFrameParams(),
                    isGeometryEditActive = state.params.isGeometryEditActive
                )
            )
        }
        postTransientBanner(if (keepFrame) "Кадрирование сброшено" else "Кадр сброшен", 1500L)
    }

    /**
     * Resets ONLY the currently active section («Фильтры», «Свет», «Эффекты», или «Кадр»)
     * without losing edits in other sections.
     */
    fun resetActiveTab() {
        when (_uiState.value.activeTab) {
            LabControlTab.FILTERS -> applyFilterOrPreset(presets.first())
            LabControlTab.LIGHT -> resetLightParameters()
            LabControlTab.COLOR -> resetColorParameters()
            LabControlTab.EFFECTS -> {
                updateOpticalParams(
                    continuousKey = null,
                    "halationThreshold", "halationRadius", "halationIntensity", "halationWarmth",
                    "halationBackgroundGain", "halationSmoothness", "halationBlueCompensation", "halationColorMode",
                    "auraHaloIntensity", "auraHaloRadius", "auraHaloSoftness", "auraHaloPalette",
                    "bloomThreshold", "bloomRadius", "bloomIntensity", "bloomDetails", "bloomSaveLights",
                    "dreamMist", "bloomGlowMode", "gelFloodIntensity", "gelFloodAngle", "gelFloodPalette",
                    "gelFloodSoftness", "gelFloodBalance", "mistScatter", "gelOffset", "ortonSpillIntensity", "ortonSpillTone",
                    "grainAmount", "grainSize", "grainResolution",
                    *LabTool.entries.map { it.key }.toTypedArray(),
                    "bandA", "bandB", "fluorescence", "chemicalBath",
                    "grainShadows", "grainMidtones", "grainHighlights", "grainRoughness", "grainChroma", "emulsionTraces",
                    "chromaticAberration", "spectralFringeIntensity", "spectralFringeAngle", "spectralFringeSpread",
                    "anamorphicStreak",
                    "telecineTexture", "offsetPrintScreen", "edgeGlowIntensity", "edgeGlowStyle",
                    "verticalPrismFlare", "softFocusDiffusion", "vaselineVeil", "risoMisregistration", "flashFalloff",
                    "stepPrintGhost", "verticalGlassStreak", "causticGlint",
                    "frostedGlass", "frostedGlassPattern", "frostedGlassScale", "frostedGlassAngle",
                    "rainyGlassIntensity", "rainyGlassCenter", "rainyGlassGlow", "rainyGlassTone",
                    "liquidChromeIntensity", "liquidChromeScale", "liquidChromeMetal", "liquidChromeStyle",
                    "prismEdgeSmear", "prismEdgeAngle", "prismEdgeWidth",
                    "fractalEcho", "fractalEchoSpread", "icmShutterBlur", "icmShutterAngle",
                    "splitPrism", "splitPrismAngle", "haloPrism", "haloPrismCenter", "spectralPrism", "spectralPrismAngle",
                    "porcelainGloss", "porcelainTint",
                    "hologramIntensity", "hologramSpectrum", "hologramReach", "hologramPalette",
                    "silkNetIntensity", "silkNetGrid", "silkNetWarmth",
                    "ccdFlashIntensity", "ccdVerticalSmear", "ccdFlashTone",
                    "filmLeakIntensity", "filmLeakPalette", "filmLeakAngle", "filmLeakSoftness",
                    "dreamcorePrismIntensity", "dreamcorePrismAngle", "dreamcoreAuraIntensity", "dreamcoreAuraStyle",
                    "starDiffIntensity", "starDiffRays", "starDiffLength", "starDiffAngle", "starDiffThreshold",
                    "starDiffShape", "starDiffDispersion", "starDiffSoftness", "pointIsolation", "starDiffTone",
                    "risographPrint", "risographPalette", "zineCopyPrint", "zineColorMode",
                    "lithoPrint", "lithoToneMode", "printScale", "printShiftContrast",
                    "retroPixelIntensity", "retroPixelScale", "retroPixelDither", "retroPixelPalette",
                    "crtIntensity", "crtPitch", "crtGlow", "crtStyle",
                    "y2kLcdIntensity", "y2kLcdScale", "y2kLcdGlare", "y2kLcdStyle",
                    "bleachBypass", "sabattierSolarize", "platinumPrint",
                    "autochromeStarch", "collodionPlate", "dyeTransfer",
                    "vhsChromaSmear", "vhsLumaSharpen", "vhsChromaNoise", "vhsLineJitter", "vhsTapeFloor", "vhsFloorTint",
                    "shutterTrail",
                    "starburst", "starburstRays", "starburstLength",
                    "starburstAngle", "starburstThreshold", "starburstColorMode",
                    "heliosSwirl", "lomoAstigmatism", "fisheyeOptics",
                    "vignette", "vignetteSize", "vignetteAspectRatio", "vignetteFeather"
                ) {
                    copy(
                        disabledEffects = emptySet(),
                        bypassBloom = false, bypassGrain = false, bypassVignette = false, bypassHalation = false,
                        halationThreshold = 0.56f,
                        halationRadius = 5.0f,
                        halationIntensity = 0.0f,
                        halationWarmth = 0.35f,
                        halationBackgroundGain = 0.50f,
                        halationSmoothness = 0.50f,
                        halationBlueCompensation = 0.35f,
                        halationColorMode = HalationColorMode.CLASSIC_RUBY,
                        editorial = EditorialEffectsParams(customLutIntensity = customLutIntensity),
                        bloomThreshold = 0.54f,
                        bloomRadius = 5.6f,
                        bloomIntensity = 0.0f,
                        bloomDetails = 0.60f,
                        bloomSaveLights = 0.70f,
                        dreamMist = 0.0f,
                        bloomGlowMode = BloomGlowMode.PRO_MIST,
                        gelFloodIntensity = 0.0f,
                        gelFloodAngle = 0.0f,
                        gelFloodPalette = DualGelPalette.COBALT_RUBY,
                        grainAmount = 0.0f,
                        grainSize = 0.32f,
                        grainResolution = 0.65f,
                        grainShadows = 0.70f,
                        grainMidtones = 0.65f,
                        grainHighlights = 0.25f,
                        grainRoughness = 0.35f,
                        chromaticAberration = 0.0f,
                        anamorphicStreak = 0.0f,
                        telecineTexture = 0.0f,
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
                        rainyGlassCenter = 0.48f,
                        rainyGlassGlow = 0.55f,
                        rainyGlassTone = 0,
                        liquidChromeIntensity = 0.0f,
                        liquidChromeScale = 0.50f,
                        liquidChromeMetal = 0.45f,
                        liquidChromeStyle = 0,
                        prismEdgeSmear = 0.0f,
                        prismEdgeAngle = 0.0f,
                        prismEdgeWidth = 0.42f,
                        fractalEcho = 0.0f,
                        fractalEchoSpread = 0.50f,
                        icmShutterBlur = 0.0f,
                        icmShutterAngle = 22.0f,
                        splitPrism = 0.0f,
                        splitPrismAngle = 22.0f,
                        haloPrism = 0.0f,
                        haloPrismCenter = 0.46f,
                        spectralPrism = 0.0f,
                        spectralPrismAngle = 35.0f,
                        porcelainGloss = 0.0f,
                        porcelainTint = 0.0f,
                        hologramIntensity = 0.0f,
                        hologramSpectrum = 0.0f,
                        hologramReach = 0.0f,
                        hologramPalette = 0,
                        silkNetIntensity = 0.0f,
                        silkNetGrid = 0.0f,
                        silkNetWarmth = 0.0f,
                        ccdFlashIntensity = 0.0f,
                        ccdVerticalSmear = 0.0f,
                        ccdFlashTone = 0.0f,
                        filmLeakIntensity = 0.0f,
                        filmLeakPalette = FilmLeakPalette.AMBER,
                        filmLeakAngle = 0.0f,
                        filmLeakSoftness = 0.0f,
                        dreamcorePrismIntensity = 0.0f,
                        dreamcorePrismAngle = 0.0f,
                        dreamcoreAuraIntensity = 0.0f,
                        dreamcoreAuraStyle = 0,
                        starDiffIntensity = 0.0f,
                        starDiffRays = 0.0f,
                        starDiffLength = 0.0f,
                        starDiffAngle = 0.0f,
                        starDiffThreshold = 0.0f,
                        risographPrint = 0.0f,
                        risographPalette = RisographPalette.PINK_TEAL,
                        zineCopyPrint = 0.0f,
                        zineColorMode = ZineColorMode.CLASSIC_BLACK,
                        lithoPrint = 0.0f,
                        lithoToneMode = LithoToneMode.CYANOTYPE,
                        printScale = 0.50f,
                        printShiftContrast = 0.50f,
                        bleachBypass = 0.0f,
                        sabattierSolarize = 0.0f,
                        platinumPrint = 0.0f,
                        autochromeStarch = 0.0f,
                        collodionPlate = 0.0f,
                        dyeTransfer = 0.0f,
                        vhsChromaSmear = 0.0f,
                        vhsLumaSharpen = 0.0f,
                        vhsChromaNoise = 0.0f,
                        vhsLineJitter = 0.0f,
                        vhsTapeFloor = 0.0f,
                        vhsFloorTint = 0.0f,
                        shutterTrail = 0.0f,
                        starburst = 0.0f,
                        starburstRays = 6,
                        starburstLength = 0.55f,
                        starburstAngle = 0.0f,
                        starburstThreshold = 0.74f,
                        starburstColorMode = StarburstColorMode.AUTO,
                        heliosSwirl = 0.0f,
                        lomoAstigmatism = 0.0f,
                        fisheyeOptics = FisheyeOpticsParams(),
                        vignette = 0.0f,
                        vignetteSize = 0.55f,
                        vignetteAspectRatio = 0.0f,
                        vignetteFeather = 0.60f,
                        diagnosticMode = 0
                    )
                }
                postTransientBanner("Все эффекты сброшены", 1400L)
            }
            LabControlTab.GEOMETRY -> resetGeometry()
        }
    }

    // Hold-to-Compare Original ("До / После" by holding finger on canvas)
    fun setHoldingOriginal(holding: Boolean) {
        _uiState.update { state ->
            if (state.params.isSplitEnabled == holding) {
                state
            } else {
                state.copy(
                    params = state.params.copy(
                        isSplitEnabled = holding,
                        splitPosition = if (holding) 1.0f else 0.5f
                    )
                )
            }
        }
    }

    fun toggleDiagnosticMap(targetMode: Int) {
        bannerDismissJob?.cancel()
        _uiState.update { state ->
            val next = if (state.params.diagnosticMode == targetMode) 0 else targetMode
            state.copy(
                statusBannerMessage = null,
                params = state.params.copy(diagnosticMode = next, isSplitEnabled = false)
            )
        }
    }

    fun cycleDiagnosticMode() {
        bannerDismissJob?.cancel()
        _uiState.update { state ->
            if (state.params.diagnosticMode == 0) {
                state
            } else {
                state.copy(
                    statusBannerMessage = null,
                    params = state.params.copy(diagnosticMode = 0)
                )
            }
        }
    }

    fun toggleExportFormat() {
        val entries = ExportQualityPreset.entries
        _uiState.update { state ->
            val nextIdx = (entries.indexOf(state.exportQualityPreset) + 1) % entries.size
            val nextPreset = entries[nextIdx]
            state.copy(exportQualityPreset = nextPreset)
        }
    }

    // Gesture Zoom & Pan
    fun onTransformGesture(zoomChange: Float, panDeltaNormX: Float, panDeltaNormY: Float) {
        if (_uiState.value.params.isGeometryEditActive) return
        bannerDismissJob?.cancel()
        _uiState.update { state ->
            val cur = state.params
            val newZoom = (cur.zoom * zoomChange).coerceIn(1.0f, 6.0f)
            val updated = if (newZoom <= 1.01f) {
                cur.copy(zoom = 1.0f, panX = 0.0f, panY = 0.0f)
            } else {
                val maxOffset = (newZoom - 1.0f) * 0.95f
                val nx = (cur.panX + panDeltaNormX).coerceIn(-maxOffset, maxOffset)
                val ny = (cur.panY - panDeltaNormY).coerceIn(-maxOffset, maxOffset)
                cur.copy(zoom = newZoom, panX = nx, panY = ny)
            }
            state.copy(statusBannerMessage = null, params = updated)
        }
    }

    fun resetViewportTransform() {
        _uiState.update { state ->
            state.copy(params = state.params.copy(zoom = 1.0f, panX = 0.0f, panY = 0.0f))
        }
    }

    /**
     * Resets all filters, presets, optical effects, light adjustments, and geometry back to 100% clean original.
     */
    fun resetAllParameters() {
        stopPerspectiveAnalysis()
        importLutJob?.cancel()
        val cur = _uiState.value
        val alreadyClean = cur.params.disabledEffects.isEmpty() && !cur.params.hasAnyEffectOrEdit &&
            !cur.params.hasLightAdjustments &&
            cur.customLut == null &&
            abs(cur.params.filterIntensity - 1.0f) <= 0.01f &&
            cur.activeFilterId == "bypass_raw" &&
            cur.activePresetId == "bypass_raw" &&
            cur.params.diagnosticMode == 0 &&
            !cur.isSpotlightPlacementActive &&
            cur.activeUprightMode == null && !cur.params.canResetSpotlight &&
            cur.params.cropAspectPreset == CropAspectPreset.FREE && !cur.params.isCropAspectInverted &&
            cur.params.editorial.lab.layers.isEmpty()
        if (alreadyClean) return
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                activeFilterId = "bypass_raw",
                activePresetId = "bypass_raw",
                customLut = null,
                isSpotlightPlacementActive = false,
                activeUprightMode = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                overriddenParams = emptySet(),
                params = FortnoxParams(
                    isGeometryEditActive = state.params.isGeometryEditActive
                )
            )
        }
        postTransientBanner("Все настройки сброшены", 1500L)
    }

    fun clearStatusBanner() {
        bannerDismissJob?.cancel()
        _uiState.update {
            it.copy(
                statusBannerMessage = null,
                lastArchivedPresetId = null
            )
        }
    }

    fun exportFullResolution(context: Context) {
        val currentState = _uiState.value
        val previewBitmap = currentState.bitmap ?: return
        if (currentState.exportBusy || series.value.busy) return
        val app = context.applicationContext

        bannerDismissJob?.cancel()
        _uiState.update {
            it.copy(
                isExporting = true,
                statusBannerMessage = null
            )
        }

        viewModelScope.launch {
            val fileName = try {
                withContext(Dispatchers.Default) { renderAndSave(app, currentState, previewBitmap) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
            _uiState.update { state ->
                val saved = if (fileName != null) state.withSavedLook(currentState) else state
                saved.copy(isExporting = false)
            }
            if (fileName != null) {
                postTransientBanner("${app.getString(R.string.export_success_prefix)}$fileName", 2200L)
            } else {
                postTransientBanner("Ошибка сохранения снимка", 2200L)
            }
        }
    }

    private suspend fun renderAndSave(app: Context, snapshot: FortnoxUiState, preview: Bitmap): String? {
        ShaderBinaryCache.init(app)
        val quality = snapshot.exportQualityPreset
        val source = snapshot.sourceUri
        val params = snapshot.params.forRendering()
        val limit = quality.decodeLimit(snapshot.imageWidth, snapshot.imageHeight, params)
        val needsOriginal = minOf(limit, max(snapshot.imageWidth, snapshot.imageHeight)) > max(preview.width, preview.height)
        val input = if (source != null && needsOriginal) {
            ImageIoManager.decodeHighResBitmapForExport(app, source, limit) ?: return null
        } else preview
        var output: Bitmap? = null
        try {
            val renderParams = if (params.isEffectActive(EffectToolItem.INFRARED)) {
                params.withPortraitRegions(PortraitRegions.detect(preview))
            } else params
            output = FortnoxGlRenderer.renderFullResolutionExport(
                input, renderParams, snapshot.customLut, quality.maxDimension
            ) ?: return null
            return ImageIoManager.saveBitmapToMediaStore(
                app, output, quality.asPng, quality.jpegQuality, quality.maxDimension
            )
        } finally {
            if (output !== preview && output !== input) output?.recycle()
            if (input !== preview) input.recycle()
        }
    }

    internal fun markCurrentStateAsSaved() {
        _uiState.update { it.withSavedLook(it) }
    }

    private inline fun updateOpticalParams(
        continuousKey: String? = null,
        vararg overrideKeys: String,
        crossinline block: FortnoxParams.() -> FortnoxParams
    ) {
        val current = _uiState.value.params
        val updated = current.block()
        if (updated == current) return
        bannerDismissJob?.cancel()
        recordUndoSnapshot(continuousKey)
        _uiState.update { state ->
            val nextOverrides = if (overrideKeys.all { it in state.overriddenParams }) {
                state.overriddenParams
            } else {
                state.overriddenParams + overrideKeys
            }
            state.copy(
                overriddenParams = nextOverrides,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBannerMessage = null,
                params = if (state.params === current) updated else state.params.block()
            )
        }
    }
}
