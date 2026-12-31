package com.example

import android.content.Context
import android.graphics.Bitmap
import com.example.gl.FortnoxGlRenderer
import com.example.gl.ShaderBinaryCache
import com.example.io.ImageIoManager
import com.example.io.ScanlineJpeg
import com.example.io.SourceRegions
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext

internal object PhotoExport {
    suspend fun save(app: Context, stopping: () -> Boolean, snapshot: FortnoxUiState, preview: Bitmap): String? {
        val job = currentCoroutineContext()[Job]
        val cancelled = { job?.isActive == false || stopping() }
        val w = snapshot.imageWidth
        val h = snapshot.imageHeight
        if (cancelled() || w < 1 || h < 1) return null
        val params = snapshot.params.forRendering()
        val layout = params.exportLayout(w, h, 0)
        val full = preview.width == w && preview.height == h
        val uri = snapshot.sourceUri
        val regions = if (!full && uri != null && w.toLong() * h >= 1_000_000)
            SourceRegions.open(app, uri, w, h) else null
        regions.use {
            val input = when {
                full || regions != null -> preview
                uri == null -> return null
                else -> ImageIoManager.decodeHighResBitmapForExport(app, uri) ?: return null
            }
            try {
                if (regions == null && (input.width != w || input.height != h)) return null
                val render = if (params.isEffectActive(EffectToolItem.INFRARED))
                    params.withPortraitRegions(PortraitRegions.detect(preview)) else params
                return ImageIoManager.publishJpeg(app, layout.canvasWidth, layout.canvasHeight, cancelled) { output ->
                    if (render.isIdentity && !render.hasFisheyeActive && regions == null) {
                        check(input.compress(Bitmap.CompressFormat.JPEG, 100, output))
                    } else {
                        val jpeg = ScanlineJpeg(output, layout.canvasWidth, layout.canvasHeight)
                        if (render.isIdentity && !render.hasFisheyeActive && regions != null) {
                            val pixels = IntArray(w * minOf(128, h))
                            regions.forEachBand(cancelled) { _, band ->
                                band.getPixels(pixels, 0, w, 0, 0, w, band.height)
                                jpeg.writeRows(pixels, band.height)
                            }
                            jpeg.finish()
                        } else {
                            ShaderBinaryCache.init(app)
                            FortnoxGlRenderer.streamExport(input, regions, render, snapshot.customLut, jpeg, cancelled)
                        }
                    }
                }
            } finally {
                if (input !== preview) input.recycle()
            }
        }
    }
}
