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

    // The current section is a UI cursor, not a new edit.
    fun sameEdits(other: EditProject): Boolean = index == other.index && steps.size == other.steps.size &&
        steps.indices.all { i ->
            if (i == index) current.copy(section = other.current.section) == other.current
            else steps[i] == other.steps[i]
        }

    fun label(i: Int, name: (String) -> String?): String {
        val step = steps[i]
        val p = step.params
        val prev = steps.getOrNull(i - 1)
        val id = step.activePresetId.takeUnless { it == "bypass_raw" } ?: step.activeFilterId
        if (prev == null) return if (!p.hasAnyEffectOrEdit && id == "bypass_raw") "Оригинал" else "Начало истории"
        if (prev.section == "Синхронизация") return prev.section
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

    fun exists(context: Context, id: String): Boolean {
        val base = file(context, id).baseFile
        return base.isFile || File(base.path + ".bak").isFile
    }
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

// All operations run on the same serial dispatcher as autosave. Disk-backed snapshots keep
// large LUTs and redo branches out of memory. A pending transaction rolls back on next launch.
internal object SeriesUndo {
    private fun folder(app: Context, name: String) = File(app.noBackupFilesDir, name)
    private fun draft(app: Context, id: String) = File(app.noBackupFilesDir, "edits/$id.gz")

    fun recover(app: Context) {
        val pending = folder(app, "sync-pending")
        if (!pending.exists()) return
        pending.listFiles()?.filter { it.extension == "before" }?.forEach { restore(app, it) }
        check(pending.deleteRecursively())
    }

    private fun restore(app: Context, backup: File) {
        val id = backup.nameWithoutExtension
        if (backup.length() == 0L) {
            DraftStore.remove(app, id)
        } else {
            val target = AtomicFile(draft(app, id))
            val stream = target.startWrite()
            try {
                backup.inputStream().use { it.copyTo(stream) }
                target.finishWrite(stream)
            } catch (error: Throwable) {
                target.failWrite(stream)
                throw error
            }
        }
    }

    fun sync(app: Context, series: String, ids: List<String>, source: UndoHistoryEntry,
             groups: Set<TransferGroup>, adapted: Map<String, UndoHistoryEntry> = emptyMap(), progress: (Int) -> Unit): Int {
        recover(app)
        val pending = folder(app, "sync-pending")
        check(pending.mkdirs())
        var count = 0
        try {
            ids.forEachIndexed { i, id ->
                val project = DraftStore.read(app, id) ?: blankProject()
                val updated = project.transferred(adapted[id] ?: source, groups)
                if (updated != project) {
                    val old = draft(app, id)
                    val temp = File(pending, "temp")
                    if (old.exists()) old.copyTo(temp) else check(temp.createNewFile())
                    check(temp.renameTo(File(pending, "$id.before")))
                    DraftStore.write(app, id, updated)
                    File(pending, "$id.after").writeText(signature(old))
                    count++
                }
                progress(i + 1)
            }
            if (count > 0) {
                val previous = folder(app, "sync-$series")
                check(previous.deleteRecursively())
                check(pending.renameTo(previous))
            } else pending.deleteRecursively()
            return count
        } catch (error: Throwable) {
            recover(app)
            throw error
        }
    }

    private fun signature(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use {
            val buffer = ByteArray(65536)
            while (true) {
                val read = it.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return android.util.Base64.encodeToString(digest.digest(), android.util.Base64.NO_WRAP)
    }

    fun available(app: Context, series: String) = folder(app, "sync-$series").isDirectory

    fun undo(app: Context, series: String): Set<String> {
        val dir = folder(app, "sync-$series")
        val changed = mutableSetOf<String>()
        for (backup in checkNotNull(dir.listFiles()).filter { it.extension == "before" }) {
            val id = backup.nameWithoutExtension
            val current = draft(app, id)
            // Never overwrite later individual edits.
            if (current.isFile && signature(current) == File(dir, "$id.after").readText()) {
                restore(app, backup)
                changed.add(id)
            }
        }
        check(dir.deleteRecursively())
        return changed
    }

    fun clear(app: Context) {
        app.noBackupFilesDir.listFiles()?.filter { it.name.startsWith("sync-") }?.forEach { it.deleteRecursively() }
    }
}
