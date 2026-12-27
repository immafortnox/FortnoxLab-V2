package com.example

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.example.gl.FortnoxGlRenderer
import com.example.gl.ShaderBinaryCache
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Only visible cells request a render. Serialize EGL contexts and draft deserialization
// across both the strip and review dialog. Never recycle a bitmap still held by Compose.
internal object SeriesThumbnails {
    private val lock = Mutex()
    private val cache = object : LruCache<String, Bitmap>(3 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun load(app: Context, frame: RecentPlateItem, revision: Long): Bitmap? = lock.withLock {
        val key = frame.thumbPath + "#" + revision
        cache.get(key)?.let { return it }
        try {
            val source = withContext(Dispatchers.IO) { RecentPlatesStore.decodeThumbnail(frame.thumbPath) }
                ?: return null
            val entry = withContext(FortnoxViewModel.recentIo) { DraftStore.read(app, frame.id)?.current }
                ?: return source
            withContext(Dispatchers.Default) {
                ShaderBinaryCache.init(app)
                val p = entry.params.normalizedForDirtyCheck().forRendering()
                val render = if (p.isEffectActive(EffectToolItem.INFRARED))
                    p.withPortraitRegions(PortraitRegions.detect(source)) else p
                ensureActive()
                FortnoxGlRenderer.renderFullResolutionExport(source, render, entry.customLut, 160)
                    ?.also { cache.put(key, it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            cache.evictAll()
            null
        }
    }
}
