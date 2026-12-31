package com.example.io

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal enum class GalleryAccess { NONE, LIMITED, FULL }

internal fun mediaPermissions() = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

internal fun Context.galleryAccess(): GalleryAccess {
    fun granted(name: String) = checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED
    val permissions = mediaPermissions()
    return when {
        granted(permissions.first()) -> GalleryAccess.FULL
        permissions.size > 1 && granted(permissions.last()) -> GalleryAccess.LIMITED
        else -> GalleryAccess.NONE
    }
}

internal val mediaCollection: Uri get() = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

internal data class GalleryPhoto(
    val id: Long, val album: String, val title: String, val modified: Long
) {
    val uri: Uri get() = ContentUris.withAppendedId(mediaCollection, id)
}

internal data class GalleryIndex(
    val photos: List<GalleryPhoto> = emptyList(),
    val albums: Map<String, List<GalleryPhoto>> = emptyMap(),
    val titles: Map<String, String> = emptyMap(),
    val ids: LongArray = LongArray(0),
    val loading: Boolean = true, val failed: Boolean = false
)

// Stream the first screen before finishing the metadata scan. No paths or pixels in the index.
internal fun galleryIndex(app: Context) = flow {
    val columns = arrayOf(
        MediaStore.Images.Media._ID, MediaStore.Images.Media.BUCKET_ID,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME, MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_MODIFIED
    )
    val photos = ArrayList<GalleryPhoto>()
    val keys = mutableMapOf<String, String>()
    val titles = mutableMapOf<String, String>()
    val albums = linkedMapOf<String, MutableList<GalleryPhoto>>()
    val where = if (Build.VERSION.SDK_INT >= 29) "is_pending=0" else null
    checkNotNull(app.contentResolver.query(mediaCollection, columns, where, null,
        "date_added DESC, _id DESC")).use { cursor ->
        while (cursor.moveToNext()) {
            currentCoroutineContext().ensureActive()
            val bucket = cursor.getString(1).orEmpty()
            val key = keys.getOrPut(bucket) {
                titles[bucket] = cursor.getString(2) ?: "Без названия"
                bucket
            }
            val item = GalleryPhoto(cursor.getLong(0), key, cursor.getString(3) ?: "Фото", cursor.getLong(4))
            photos.add(item)
            albums.getOrPut(key) { ArrayList() }.add(item)
            if (photos.size == 72) emit(GalleryIndex(photos.toList(),
                albums.mapValues { it.value.toList() }, titles.toMap()))
        }
    }
    val ids = LongArray(photos.size) { photos[it].id }.apply { sort() }
    emit(GalleryIndex(photos, albums, titles, ids, loading = false))
}.flowOn(Dispatchers.IO)

internal class GalleryThumbs {
    private val slots = Semaphore(2)
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 16).coerceIn(4L shl 20, 12L shl 20).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun clear() = cache.evictAll()

    fun peek(key: String): Bitmap? = cache.get(key)

    suspend fun load(app: Context, key: String, photo: GalleryPhoto?, project: RecentPlateItem?): Bitmap? =
        cache.get(key) ?: slots.withPermit {
            cache.get(key) ?: withContext(Dispatchers.IO) {
                val bitmap = try {
                    when {
                        project != null -> RecentPlatesStore.decodeThumbnail(project.thumbPath)
                        photo == null -> null
                        Build.VERSION.SDK_INT >= 29 -> suspendCancellableCoroutine<Bitmap> { task ->
                            val signal = CancellationSignal()
                            task.invokeOnCancellation { signal.cancel() }
                            task.resumeWith(runCatching {
                                app.contentResolver.loadThumbnail(photo.uri, Size(320, 320), signal)
                            })
                        }
                        else -> ImageIoManager.decodeFromUri(app, photo.uri, 320)?.bitmap
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) { null }
                ensureActive()
                bitmap?.also {
                    it.prepareToDraw()
                    cache.put(key, it)
                }
            }
        }
}
