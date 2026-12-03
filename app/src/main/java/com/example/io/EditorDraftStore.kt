package com.example.io

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.AtomicFile
import com.example.ExportQualityPreset
import com.example.FortnoxParams
import com.example.gl.Lut3dData
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class EditorDraft(
    val source: String,
    val name: String,
    val params: FortnoxParams,
    val presetId: String,
    val filterId: String,
    val exportFormat: ExportQualityPreset,
    val overriddenParams: Set<String> = emptySet(),
    val raw: Boolean = false,
    val cachedSource: String? = null,
    val cachedLut: String? = null
)

internal class EditorDraftStore(private val context: Context) {
    private val directory = File(context.filesDir, "editor-draft")
    private val manifest = AtomicFile(File(directory, "draft.json"))
    private val json = Json { ignoreUnknownKeys = true }

    fun read(): EditorDraft? = if (manifest.baseFile.exists()) {
        json.decodeFromString<EditorDraft>(manifest.readFully().decodeToString())
    } else null

    fun source(draft: EditorDraft): Uri =
        draft.cachedSource?.let { Uri.fromFile(File(directory, it)) } ?: Uri.parse(draft.source)

    fun readLut(draft: EditorDraft): Lut3dData? =
        draft.cachedLut?.let { json.decodeFromString<Lut3dData>(File(directory, it).readText()) }

    fun write(draft: EditorDraft, lut: Lut3dData?) {
        check(directory.isDirectory || directory.mkdirs())
        val previous = runCatching { read() }.getOrNull()
        val uri = Uri.parse(draft.source)
        val localSource = if (uri.scheme == "file" && uri.path?.let { File(it).parentFile == directory } == true) {
            uri.lastPathSegment
        } else if (previous?.source == draft.source) {
            previous.cachedSource
        } else {
            retainSource(uri, draft.raw)
        }
        val lutName = lut?.let { "lut-${UUID.nameUUIDFromBytes(it.id.encodeToByteArray())}.json" }
        if (lut != null && lutName != null && !File(directory, lutName).exists()) {
            atomicWrite(AtomicFile(File(directory, lutName))) {
                it.write(json.encodeToString(lut).encodeToByteArray())
            }
        }
        val stored = draft.copy(cachedSource = localSource, cachedLut = lutName)
        if (stored != previous) {
            atomicWrite(manifest) { it.write(json.encodeToString(stored).encodeToByteArray()) }
        }
        directory.listFiles()?.filter { file ->
            (file.name.startsWith("photo-") || file.name.startsWith("lut-")) &&
                file.name != localSource && file.name != lutName
        }?.forEach { it.delete() }
    }

    private fun retainSource(uri: Uri, raw: Boolean): String? {
        val resolver = context.contentResolver
        if (uri.scheme == "content") {
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                return null
            } catch (_: SecurityException) {
                // Some gallery providers grant access only for the current process.
            } catch (_: IllegalArgumentException) {
                // Preserve the original bytes for providers without persistable grants.
            }
        }
        val name = "photo-${UUID.randomUUID()}" + if (raw) ".dng" else ".image"
        atomicWrite(AtomicFile(File(directory, name))) { output ->
            val input = resolver.openInputStream(uri) ?: throw IOException("Source unavailable")
            input.use { it.copyTo(output) }
        }
        return name
    }

    private inline fun atomicWrite(file: AtomicFile, write: (java.io.FileOutputStream) -> Unit) {
        val stream = file.startWrite()
        try {
            write(stream)
            file.finishWrite(stream)
        } catch (failure: Throwable) {
            file.failWrite(stream)
            throw failure
        }
    }
}
