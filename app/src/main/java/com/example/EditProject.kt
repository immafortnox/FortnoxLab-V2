package com.example

import android.content.Context
import android.util.AtomicFile
import com.example.gl.Lut3dData
import com.example.io.UprightMode
import com.google.gson.Gson
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal data class UndoHistoryEntry(
    val params: FortnoxParams,
    val mode: FilterApplyMode,
    val upright: UprightMode?,
    val activeFilterId: String,
    val activePresetId: String,
    val overriddenParams: Set<String> = emptySet(),
    val customLut: Lut3dData? = null,
    val section: String = ""
)

internal data class EditProject(val steps: List<UndoHistoryEntry>, val index: Int) {
    val current get() = steps[index]

    fun label(i: Int, name: (String) -> String?): String {
        val step = steps[i]
        val p = step.params
        val prev = steps.getOrNull(i - 1)
        val id = step.activePresetId.takeUnless { it == "bypass_raw" } ?: step.activeFilterId
        if (prev == null) return if (!p.hasAnyEffectOrEdit && id == "bypass_raw") "Оригинал" else "Начало истории"
        val a = prev.params
        return when {
            step.activeFilterId != prev.activeFilterId || step.activePresetId != prev.activePresetId ->
                if (id == "bypass_raw") "Без пресета" else name(id) ?: "Пресет"
            step.mode != prev.mode -> step.mode.label
            step.customLut != prev.customLut -> step.customLut?.title ?: "Без LUT"
            p.filterIntensity != a.filterIntensity -> "Сила · ${(p.filterIntensity * 100).toInt()}%"
            p.galleryFrame != a.galleryFrame -> "Рамка"
            p.cropLeft != a.cropLeft || p.cropTop != a.cropTop || p.cropBottom != a.cropBottom ||
                p.cropRight != a.cropRight -> "Обрезка"
            p.quarterTurns != a.quarterTurns -> "Поворот"
            p.exposure != a.exposure -> "Экспозиция"
            p.brightness != a.brightness -> "Яркость"
            p.contrast != a.contrast -> "Контраст"
            p.shadows != a.shadows -> "Тени"
            p.highlights != a.highlights -> "Света"
            p.warmthShift != a.warmthShift -> "Температура"
            p.tintShift != a.tintShift -> "Оттенок"
            p.saturation != a.saturation -> "Насыщенность"
            p.grainAmount != a.grainAmount -> "Зерно"
            p.bloomIntensity != a.bloomIntensity -> "Свечение"
            else -> prev.section.ifBlank { "Правка" }
        }
    }
}

// One atomic file per recent image. LUTs are shared by all steps using the same table.
internal object DraftStore {
    private val gson = Gson()
    private data class Stored(
        val version: Int, val index: Int, val steps: List<UndoHistoryEntry>,
        val tables: List<Lut3dData>, val refs: List<Int>
    )
    private fun file(context: Context, id: String): AtomicFile {
        require(id.matches(Regex("[a-zA-Z0-9_-]+")))
        return AtomicFile(File(context.noBackupFilesDir, "edits/$id.gz"))
    }

    fun exists(context: Context, id: String) = file(context, id).baseFile.isFile
    fun remove(context: Context, id: String) = file(context, id).delete()
    fun clear(context: Context) = File(context.noBackupFilesDir, "edits").deleteRecursively()

    fun write(context: Context, id: String, project: EditProject) {
        val tables = project.steps.mapNotNull { it.customLut }.distinct()
        val stored = Stored(1, project.index, project.steps.map {
            it.copy(params = it.params.normalizedForDirtyCheck(), customLut = null)
        }, tables, project.steps.map { step -> step.customLut?.let { tables.indexOf(it) } ?: -1 })
        val target = file(context, id)
        val output = target.startWrite()
        try {
            val zip = GZIPOutputStream(output)
            val writer = zip.bufferedWriter()
            gson.toJson(stored, writer)
            writer.flush()
            zip.finish()
            target.finishWrite(output)
            zip.close()
        } catch (error: Throwable) {
            target.failWrite(output)
            throw error
        }
    }

    fun read(context: Context, id: String): EditProject? {
        if (!exists(context, id)) return null
        val saved = GZIPInputStream(file(context,id).openRead()).bufferedReader().use {
            gson.fromJson(it, Stored::class.java)
        }
        require(saved.version == 1 && saved.index in saved.steps.indices && saved.steps.size <= 31)
        return EditProject(saved.steps.mapIndexed { i, entry ->
            val ref = saved.refs[i]
            entry.copy(customLut = if (ref == -1) null else saved.tables[ref])
        }, saved.index)
    }
}
