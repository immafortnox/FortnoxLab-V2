package com.example.io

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
import java.util.Locale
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
    val timestampMs: Long
)

/**
 * Manages the app-private Recent Frames strip and zero-permission FileProvider camera capture URIs.
 */
object RecentPlatesStore {

    private const val PREFS_NAME = "fortnox_recent_plates_v1"
    private const val KEY_ITEMS_JSON = "items_json"
    private const val DIR_RECENT = "fortnox_recent_plates"
    private const val DIR_CAMERA = "camera_captures"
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
                if (thumbPath.isBlank() || !File(thumbPath).exists()) continue
                val cachedPath = o.optString("cachedPlatePath", "").takeIf { it.isNotBlank() && File(it).exists() }
                val uriStr = o.optString("sourceUriString", "").takeIf { it.isNotBlank() }
                if (cachedPath == null && uriStr == null) continue
                result.add(
                    RecentPlateItem(
                        id = o.optString("id", "recent_$i"),
                        displayName = o.optString("displayName", "КАДР"),
                        sourceUriString = uriStr,
                        cachedPlatePath = cachedPath,
                        thumbPath = thumbPath,
                        width = o.optInt("width", 0),
                        height = o.optInt("height", 0),
                        timestampMs = o.optLong("timestampMs", 0L)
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
        originalHeight: Int
    ): List<RecentPlateItem> {
        if (bitmap.isRecycled) return loadRecent(context)
        return try {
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

            val dir = File(context.cacheDir, DIR_RECENT).apply { mkdirs() }
            val now = System.currentTimeMillis()
            val existing = loadRecent(context).toMutableList()
            val uriString = sourceUri?.toString()

            // Deduplicate if the same URI or same cached plate was re-opened
            val duplicateIdx = existing.indexOfFirst { item ->
                (uriString != null && item.sourceUriString == uriString) ||
                    (uriString != null && item.cachedPlatePath != null && Uri.fromFile(File(item.cachedPlatePath)).toString() == uriString)
            }
            if (duplicateIdx >= 0) {
                val moved = existing.removeAt(duplicateIdx).copy(timestampMs = now)
                existing.add(0, moved)
                persistList(context, existing)
                return existing
            }

            val id = "plate_$now"
            val thumbFile = File(dir, "${id}_thumb.jpg")
            val plateFile = File(dir, "${id}_plate.jpg")

            // Save crisp small thumbnail for instant visual gallery carousel
            val maxSide = max(bitmap.width, bitmap.height).coerceAtLeast(1)
            val thumbScale = (THUMB_MAX_DIM.toFloat() / maxSide.toFloat()).coerceAtMost(1.0f)
            val thumbW = max(32, (bitmap.width * thumbScale).roundToInt())
            val thumbH = max(32, (bitmap.height * thumbScale).roundToInt())
            val thumbBmp = if (thumbScale < 0.99f) {
                Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
            } else {
                bitmap
            }
            try {
                FileOutputStream(thumbFile).use { out ->
                    thumbBmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
            } finally {
                if (thumbBmp !== bitmap && !thumbBmp.isRecycled) {
                    thumbBmp.recycle()
                }
            }

            // Save working JPEG snapshot so reopening always works even after transient URI expiry
            FileOutputStream(plateFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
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
            while (existing.size > MAX_RECENT_ITEMS) {
                val removed = existing.removeAt(existing.lastIndex)
                runCatching { File(removed.thumbPath).delete() }
                removed.cachedPlatePath?.let { p -> runCatching { File(p).delete() } }
            }
            persistList(context, existing)
            existing
        } catch (_: Throwable) {
            loadRecent(context)
        }
    }

    fun clearAll(context: Context) {
        try {
            val items = loadRecent(context)
            items.forEach { item ->
                runCatching { File(item.thumbPath).delete() }
                item.cachedPlatePath?.let { p -> runCatching { File(p).delete() } }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ITEMS_JSON)
                .apply()
        } catch (_: Throwable) {
            // Ignore cleanup issues
        }
    }

    fun decodeThumbnail(thumbPath: String): Bitmap? {
        return try {
            val file = File(thumbPath)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Resolves the best readable Uri for a recent plate: tries original content Uri first
     * (preserving full 4K/DNG resolution if still readable), otherwise falls back to cached snapshot.
     */
    fun resolveReadableUri(context: Context, item: RecentPlateItem): Uri? {
        val original = item.sourceUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (original != null) {
            val readable = try {
                context.contentResolver.openInputStream(original)?.use { true } ?: false
            } catch (_: Throwable) {
                false
            }
            if (readable) return original
        }
        val cached = item.cachedPlatePath?.let { File(it) }?.takeIf { it.exists() } ?: return null
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cached)
        } catch (_: Throwable) {
            Uri.fromFile(cached)
        }
    }

    /**
     * Creates a zero-permission FileProvider Uri for capturing a new frame via the system camera.
     */
    fun createTempCameraUri(context: Context): Uri? {
        return try {
            val dir = File(context.cacheDir, DIR_CAMERA).apply { mkdirs() }
            // Keep camera temp directory clean (max 3 recent captures)
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach {
                runCatching { it.delete() }
            }
            val file = File(dir, "FortnoxCam_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Throwable) {
            null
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

    fun hasVisualGalleryApp(context: Context): Boolean {
        return try {
            val intent = createVisualGalleryIntent()
            intent.resolveActivity(context.packageManager) != null
        } catch (_: Throwable) {
            false
        }
    }

    private fun persistList(context: Context, list: List<RecentPlateItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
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
            .apply()
    }
}
