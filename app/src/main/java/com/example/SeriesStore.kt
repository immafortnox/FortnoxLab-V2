package com.example

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.io.ImageIoManager
import com.example.io.RecentPlateItem
import java.io.File
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object SeriesStore {
    private fun prefs(app: Context) = app.getSharedPreferences("series_session", Context.MODE_PRIVATE)
    fun active(app: Context): String? = prefs(app).getString("active", null)
    fun remember(app: Context, id: String?) = prefs(app).edit().putString("active", id).apply()

    suspend fun prepare(app: Context, uri: Uri, series: String): RecentPlateItem {
        val id = "plate_${UUID.randomUUID()}"
        val name = runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Кадр"
        val dir = File(app.filesDir, "fortnox_recent_plates").apply { mkdirs() }
        val raw = ImageIoManager.isRawMimeOrExtension(app, uri) || name.endsWith(".dng", true)
        val source = File(dir, id + if (raw) ".dng" else ".image")
        val thumb = File(dir, "${id}_thumb.jpg")
        try {
            val job = currentCoroutineContext()
            checkNotNull(app.contentResolver.openInputStream(uri)).use { input ->
                source.outputStream().use { out ->
                    val buf = ByteArray(65536)
                    while (true) {
                        job.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                }
            }
            val plate = checkNotNull(ImageIoManager.decodeFromUri(app, Uri.fromFile(source), 280))
            try {
                thumb.outputStream().use { check(plate.bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 86, it)) }
            } finally {
                plate.bitmap.recycle()
            }
            return RecentPlateItem(id, name, null, source.path, thumb.path, plate.originalWidth,
                plate.originalHeight, System.currentTimeMillis(), seriesId = series)
        } catch (e: Throwable) {
            source.delete()
            thumb.delete()
            throw e
        }
    }
}

internal data class SeriesProgress(val label: String, val done: Int, val total: Int)
internal data class BatchResult(
    val saved: Int,
    val failed: List<String>,
    val remaining: List<String>,
    val quality: ExportQualityPreset
)

// Stop between files, never half way through publishing a MediaStore item.
internal suspend fun runBatch(
    ids: List<String>, quality: ExportQualityPreset, stop: () -> Boolean,
    progress: (Int) -> Unit, export: suspend (String) -> Boolean
): BatchResult {
    val failed = mutableListOf<String>()
    var done = 0
    for (id in ids) {
        currentCoroutineContext().ensureActive()
        if (stop()) break
        val saved = try {
            export(id)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        } catch (_: OutOfMemoryError) {
            false
        }
        if (!saved && stop()) break
        if (!saved) failed.add(id)
        progress(++done)
    }
    return BatchResult(done - failed.size, failed, ids.drop(done), quality)
}

internal data class SeriesSession(
    val frames: List<RecentPlateItem> = emptyList(),
    val active: String? = null,
    val selected: Set<String> = emptySet(),
    val folded: Boolean = false,
    val canUndo: Boolean = false,
    val progress: SeriesProgress? = null,
    val result: BatchResult? = null,
    val message: String? = null,
    val openedAt: Long = System.nanoTime(),
    val revisions: Map<String, Long> = emptyMap(),
    val stopping: Boolean = false
) {
    val series get() = frames.firstOrNull()?.seriesId
    val busy get() = progress != null
}
