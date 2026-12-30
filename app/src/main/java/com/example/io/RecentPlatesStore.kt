package com.example.io

import com.example.DraftStore
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lightweight persisted metadata for a recently opened darkroom photograph.
 * Zero storage permissions required: thumbnails and working copies live strictly in app-private storage.
 */
@Immutable
data class RecentPlateItem(
    val id: String,
    val displayName: String,
    val sourceUriString: String?,
    val cachedPlatePath: String?,
    val thumbPath: String,
    val width: Int,
    val height: Int,
    val timestampMs: Long,
    val hasDraft: Boolean = false,
    val seriesId: String? = null
)

/**
 * Manages the app-private Recent Frames strip and native visual Gallery intent helpers.
 */
object RecentPlatesStore {

    private const val PREFS_NAME = "fortnox_recent_plates_v1"
    private const val KEY_ITEMS_JSON = "items_json"
    private const val DIR_RECENT = "fortnox_recent_plates"
    private const val MAX_RECENT_ITEMS = 10
    private const val THUMB_MAX_DIM = 280

    fun loadRecent(context: Context): List<RecentPlateItem> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_ITEMS_JSON, null) ?: return emptyList()
            val arr = JSONArray(raw)
            val result = ArrayList<RecentPlateItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val thumbPath = o.optString("thumbPath", "")
                val series = o.optString("seriesId", "").ifBlank { null }
                if (series == null && (thumbPath.isBlank() || !File(thumbPath).exists())) continue
                val cachedPath = o.optString("cachedPlatePath", "").takeIf { it.isNotBlank() && File(it).exists() }
                val uriStr = o.optString("sourceUriString", "").takeIf { it.isNotBlank() }
                if (series == null && cachedPath == null && uriStr == null) continue
                result.add(
                    RecentPlateItem(
                        id = o.optString("id", "recent_$i"),
                        displayName = o.optString("displayName", "КАДР"),
                        sourceUriString = uriStr,
                        cachedPlatePath = cachedPath,
                        thumbPath = thumbPath,
                        width = o.optInt("width", 0),
                        height = o.optInt("height", 0),
                        timestampMs = o.optLong("timestampMs", 0L),
                        seriesId = series,
                        hasDraft = DraftStore.exists(context, o.optString("id", "recent_$i"))
                    )
                )
            }
            result
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun recordRecent(
        context: Context,
        sourceUri: Uri?,
        bitmap: Bitmap,
        displayName: String,
        originalWidth: Int,
        originalHeight: Int,
        reopenedId: String? = null
    ): List<RecentPlateItem> {
        if (bitmap.isRecycled) return loadRecent(context)
        var partialThumb: File? = null
        var partialPlate: File? = null
        return try {
            val dir = File(context.filesDir, DIR_RECENT).apply { mkdirs() }
            val now = System.currentTimeMillis()
            val existing = loadRecent(context).toMutableList()
            val uriString = sourceUri?.toString()

            // Deduplicate if the same URI or same cached plate was re-opened
            val duplicateIdx = existing.indexOfFirst { item ->
                item.id == reopenedId || (uriString != null && item.sourceUriString == uriString) ||
                    (uriString != null && item.cachedPlatePath != null && Uri.fromFile(File(item.cachedPlatePath)).toString() == uriString)
            }
            if (duplicateIdx >= 0) {
                val moved = existing.removeAt(duplicateIdx).copy(timestampMs = now)
                existing.add(0, moved)
                persistList(context, existing)
                return existing
            }

            // Best-effort persistable URI read grant (works for SAF documents, harmlessly ignored for transient pickers)
            if (sourceUri != null && sourceUri.scheme == "content") {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        sourceUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {
                    // Picker returned transient grant; cached plate copy below guarantees reliable reopen
                }
            }

            val id = reopenedId?.takeIf { it.matches(Regex("plate_[a-zA-Z0-9_-]+")) } ?: "plate_${UUID.randomUUID()}"
            val thumbFile = File(dir, "${id}_thumb.jpg")
            val raw = sourceUri != null && ImageIoManager.isRawMimeOrExtension(context, sourceUri)
            val plateFile = File(dir, id + if (raw) "_plate.dng" else "_plate.image")

            partialThumb = thumbFile
            partialPlate = plateFile

            // Save crisp small thumbnail for instant visual gallery carousel
            val maxSide = max(bitmap.width, bitmap.height).coerceAtLeast(1)
            val thumbScale = (THUMB_MAX_DIM.toFloat() / maxSide.toFloat()).coerceAtMost(1.0f)
            val thumbW = max(1, (bitmap.width * thumbScale).roundToInt())
            val thumbH = max(1, (bitmap.height * thumbScale).roundToInt())
            val thumbBmp = if (thumbScale < 0.99f) {
                Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
            } else {
                bitmap
            }
            try {
                FileOutputStream(thumbFile).use { out ->
                    check(thumbBmp.compress(Bitmap.CompressFormat.JPEG, 86, out))
                }
            } finally {
                if (thumbBmp !== bitmap && !thumbBmp.isRecycled) {
                    thumbBmp.recycle()
                }
            }

            // Picker grants can expire. A preview is never an export source.
            val copied = try {
                sourceUri?.let { context.contentResolver.openInputStream(it) }?.use { input ->
                    FileOutputStream(plateFile).use { input.copyTo(it, 65536) > 0 }
                } == true
            } catch (_: java.io.IOException) {
                false
            } catch (_: RuntimeException) {
                false
            }
            if (!copied) {
                check(!raw && bitmap.width == originalWidth && bitmap.height == originalHeight)
                FileOutputStream(plateFile).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            }

            val newItem = RecentPlateItem(
                id = id,
                displayName = displayName.take(32),
                sourceUriString = uriString,
                cachedPlatePath = plateFile.absolutePath,
                thumbPath = thumbFile.absolutePath,
                width = originalWidth.coerceAtLeast(bitmap.width),
                height = originalHeight.coerceAtLeast(bitmap.height),
                timestampMs = now
            )

            existing.add(0, newItem)
            // Only disposable previews count towards the recent-photo limit.
            while (existing.count { it.seriesId == null && !it.hasDraft } > MAX_RECENT_ITEMS) {
                val removed = existing.removeAt(existing.indexOfLast { it.seriesId == null && !it.hasDraft })
                runCatching { File(removed.thumbPath).delete() }
                removed.cachedPlatePath?.let { p -> runCatching { File(p).delete() } }
            }
            persistList(context, existing)
            existing
        } catch (_: Throwable) {
            partialThumb?.delete()
            partialPlate?.delete()
            loadRecent(context)
        }
    }

    internal fun addSeries(context: Context, frames: List<RecentPlateItem>): List<RecentPlateItem> {
        val items = frames + loadRecent(context)
        persistList(context, items)
        return items
    }

    // Resolve only names created by SeriesStore. Never unlink a path from persisted metadata.
    private fun privateFiles(context: Context, frame: RecentPlateItem): List<File> {
        require(frame.id.matches(Regex("plate_[a-zA-Z0-9_-]+")))
        val dir = File(context.filesDir, DIR_RECENT)
        return listOf(".image", ".dng", "_thumb.jpg").map { File(dir, frame.id + it) }
    }

    private fun undoDirectory(context: Context, series: String): File {
        require(series.matches(Regex("[a-zA-Z0-9_-]+")) && series != "pending")
        return File(context.noBackupFilesDir, "sync-$series")
    }

    internal fun seriesBytes(context: Context, series: String, frames: List<RecentPlateItem>): Long {
        val undo = undoDirectory(context, series).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return undo + frames.filter { it.seriesId == series }.sumOf { frame ->
            privateFiles(context, frame).sumOf { it.length() } +
                File(context.noBackupFilesDir, "edits/${frame.id}.gz").length()
        }
    }

    internal fun removeSeries(context: Context, series: String): List<RecentPlateItem> {
        val (removed, kept) = loadRecent(context).partition { it.seriesId == series }
        val undo = undoDirectory(context, series)
        check(removed.isNotEmpty() && removed.none { it.id == com.example.SeriesStore.active(context) })
        val retained = kept.mapTo(hashSetOf()) { it.id }
        check(removed.none { it.id in retained })
        val files = removed.flatMap { privateFiles(context, it) }
        persistList(context, kept)
        removed.forEach {
            thumbs.remove(it.thumbPath)
            DraftStore.remove(context, it.id)
        }
        val deleted = files.map { !it.exists() || it.delete() }
        check(undo.deleteRecursively() && deleted.all { it })
        return kept
    }

    fun clearAll(context: Context) {
        try {
            thumbs.evictAll()
            DraftStore.clear(context)
            com.example.SeriesUndo.clear(context)
            com.example.SeriesStore.remember(context, null)
            File(context.filesDir, DIR_RECENT).deleteRecursively()
            // Also remove orphaned copies if Android evicted only the thumbnail.
            File(context.cacheDir, DIR_RECENT).listFiles()?.forEach { file ->
                if (file.isFile) runCatching { file.delete() }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ITEMS_JSON)
                .apply()
        } catch (_: Throwable) {
            // Ignore cleanup issues
        }
    }

    private val thumbs = object : android.util.LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun decodeThumbnail(thumbPath: String): Bitmap? {
        thumbs.get(thumbPath)?.let { return it }
        return try {
            val file = File(thumbPath)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)?.also { thumbs.put(thumbPath, it) }
        } catch (_: Throwable) {
            null
        }
    }

    fun cachedUri(context: Context, item: RecentPlateItem): Uri? {
        val cached = item.cachedPlatePath?.let { File(it) }?.takeIf { it.exists() } ?: return null
        if (item.seriesId != null) return Uri.fromFile(cached)
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cached)
        } catch (_: Throwable) {
            Uri.fromFile(cached)
        }
    }

    /**
     * Builds an Intent that opens the native visual Gallery / Photos app (albums + photo grid)
     * rather than the generic DocumentsUI file explorer.
     */
    fun createVisualGalleryIntent(): Intent {
        return Intent(Intent.ACTION_PICK).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
        }
    }

    private fun persistList(context: Context, list: List<RecentPlateItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("seriesId", item.seriesId ?: "")
                    put("displayName", item.displayName)
                    put("sourceUriString", item.sourceUriString ?: "")
                    put("cachedPlatePath", item.cachedPlatePath ?: "")
                    put("thumbPath", item.thumbPath)
                    put("width", item.width)
                    put("height", item.height)
                    put("timestampMs", item.timestampMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS_JSON, arr.toString())
            .commit().also { check(it) }
    }
}
