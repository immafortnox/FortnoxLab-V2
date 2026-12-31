package com.example.gl

import android.graphics.Bitmap
import com.example.io.ScanlineJpeg
import com.example.io.SourceRegions
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.util.Log
import com.example.LabTool
import com.example.FortnoxParams
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig as KhronosEGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Hardware-accelerated multi-pass renderer and standalone offscreen FBO exporter.
 *
 * Uses 8-axis isotropic convolution (0°/90° cardinal passes + 45°/135° rotated diagonal passes)
 * so that Halation and Bloom glows are 100% circular and never exhibit square/boxy artifacts.
 *
 * Memory & GPU-optimized:
 * - Reuses FBO allocations across frames unless source dimensions change
 * - Normalizes spatial extraction steps (`srcNormTexelW`, `srcNormTexelH`) so compressed
 *   interactive preview and high-resolution 4K export produce identical visual results.
 */
class FortnoxGlRenderer : GLSurfaceView.Renderer {

    companion object {
        // A blur step is measured in the reference pyramid, not in device pixels.
        internal fun blurStep(longSide: Int, axis: Int, reference: Int): Float =
            longSide.toFloat() / (reference * axis.toFloat())

        internal fun supportsFloatGlow(extensions: Collection<String>, heap: Long): Boolean =
            heap >= 256L * 1024 * 1024 && ("GL_EXT_color_buffer_half_float" in extensions ||
                "GL_EXT_color_buffer_float" in extensions)

        private const val TAG = "FortnoxGlRenderer"
        private const val INV_SQRT2 = 0.70710677f

        private val FULLSCREEN_QUAD_DATA = floatArrayOf(
            // X,    Y,     U,   V
            -1.0f, -1.0f,  0.0f, 0.0f,
             1.0f, -1.0f,  1.0f, 0.0f,
            -1.0f,  1.0f,  0.0f, 1.0f,
             1.0f,  1.0f,  1.0f, 1.0f
        )

        fun renderFullResolutionExport(
            sourceBitmap: Bitmap,
            params: FortnoxParams,
            customLut: Lut3dData? = null,
            maxDimension: Int = 0,
            tileLimit: Int = if (Runtime.getRuntime().maxMemory() <= 192L * 1024 * 1024) 1024 else 2048,
            cancelled: () -> Boolean = { false }
        ): Bitmap? {
            return render(sourceBitmap, params, customLut, maxDimension, tileLimit, cancelled, null, null)
        }

        internal fun streamExport(
            source: Bitmap, regions: SourceRegions?, params: FortnoxParams, lut: Lut3dData?,
            jpeg: ScanlineJpeg, cancelled: () -> Boolean, tileLimit: Int = 1024
        ) {
            render(source, params, lut, 0, tileLimit, cancelled, jpeg, regions)
            // The encoder rejects incomplete output, including any GL failure or cancellation.
            jpeg.finish()
        }

        private fun render(
            sourceBitmap: Bitmap, params: FortnoxParams, customLut: Lut3dData?,
            maxDimension: Int, tileLimit: Int, cancelled: () -> Boolean,
            jpeg: ScanlineJpeg?, regions: SourceRegions?
        ): Bitmap? {
            val sourceWidth = regions?.width ?: sourceBitmap.width
            val sourceHeight = regions?.height ?: sourceBitmap.height
            fun fallback() = if (jpeg == null) renderCpuExportFallback(sourceBitmap, params, maxDimension) else null
            if (cancelled() || tileLimit <= 0) return null
            val outputLimit = maxDimension
            if (sourceBitmap.isRecycled || sourceWidth <= 0 || sourceHeight <= 0) {
                return null
            }
            var eglDisplay: EGLDisplay? = EGL14.EGL_NO_DISPLAY
            var eglContext: EGLContext? = EGL14.EGL_NO_CONTEXT
            var eglSurface: EGLSurface? = EGL14.EGL_NO_SURFACE
            var offlineRenderer: FortnoxGlRenderer? = null
            var exportFbo: FboTarget? = null
            var unfinished: Bitmap? = null

            try {
                eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (eglDisplay == null || eglDisplay == EGL14.EGL_NO_DISPLAY) {
                    return fallback()
                }

                val version = IntArray(2)
                if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                    return fallback()
                }

                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfigs = IntArray(1)
                val configAttribsEs3 = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT or 0x0040,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_NONE
                )
                val configAttribsEs2Fallback = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_NONE
                )
                val choseConfig =
                    (EGL14.eglChooseConfig(eglDisplay, configAttribsEs3, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) ||
                        (EGL14.eglChooseConfig(eglDisplay, configAttribsEs2Fallback, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0)
                if (!choseConfig) {
                    return fallback()
                }
                val eglConfig = configs[0] ?: return fallback()

                val contextAttribs = intArrayOf(
                    EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
                    EGL14.EGL_NONE
                )
                eglContext = EGL14.eglCreateContext(
                    eglDisplay,
                    eglConfig,
                    EGL14.EGL_NO_CONTEXT,
                    contextAttribs,
                    0
                )
                if (eglContext == EGL14.EGL_NO_CONTEXT) {
                    return fallback()
                }

                val pbufferAttribs = intArrayOf(
                    EGL14.EGL_WIDTH, 16,
                    EGL14.EGL_HEIGHT, 16,
                    EGL14.EGL_NONE
                )
                eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, eglConfig, pbufferAttribs, 0)
                if (eglSurface == EGL14.EGL_NO_SURFACE) {
                    return fallback()
                }

                if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                    return fallback()
                }

                val maxTexSizeBuf = IntArray(1)
                GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, maxTexSizeBuf, 0)
                val maxTexSize = maxTexSizeBuf[0]
                val viewport = IntArray(2)
                GLES30.glGetIntegerv(GLES30.GL_MAX_VIEWPORT_DIMS, viewport, 0)

                val exportParams = params.copy(
                    isSplitEnabled = false,
                    diagnosticMode = 0,
                    isGeometryEditActive = false,
                    zoom = 1f,
                    panX = 0f,
                    panY = 0f
                )

                val framedLayout = exportParams.exportLayout(
                    sourceWidth, sourceHeight, outputLimit
                )
                val targetW = framedLayout.canvasWidth
                val targetH = framedLayout.canvasHeight
                val limit = minOf(tileLimit, maxTexSize, viewport[0], viewport[1])
                if (limit < 16 || (outputLimit <= 0 && max(sourceWidth, sourceHeight) > maxTexSize)) {
                    return fallback()
                }
                if (cancelled()) return null

                offlineRenderer = FortnoxGlRenderer()
                offlineRenderer.let { renderer ->
                    renderer.initGlResources()
                    if (customLut != null && params.customLutIntensity > 0.001f &&
                        !renderer.uploadCustomLutTexture(customLut)
                    ) return null
                    if (!(if (regions == null) renderer.uploadSourceTexture(sourceBitmap) else renderer.uploadRegions(regions, cancelled))) {
                        return fallback()
                    }
                    // Halation/Bloom/Starburst FBO chains are allocated lazily inside executePipeline
                    // ONLY if those modules are active, saving VRAM on clean color/LUT exports.
                }

                val stripHeight = if (jpeg == null) limit else min(limit, 128) / 8 * 8
                exportFbo = FboTarget().also { fbo ->
                    fbo.allocate(min(targetW, limit), min(targetH, stripHeight))
                }
                if (!exportFbo.isComplete) {
                    return fallback()
                }

                val outputBitmap = if (jpeg != null) null else Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                unfinished = outputBitmap
                val bandHeight = minOf(128, targetH, stripHeight)
                val band = if (jpeg != null) IntArray(targetW * bandHeight) else null
                val capacity = min(targetW, limit) * bandHeight
                val stripBytes = ByteBuffer.allocateDirect(capacity * 4).order(ByteOrder.LITTLE_ENDIAN)
                val stripRgba = stripBytes.asIntBuffer()
                val stripArgb = IntArray(capacity)
                forEachExportTile(targetW, targetH, limit, stripHeight) { tile ->
                    if (cancelled()) return null
                    offlineRenderer.tileX = tile.left.toFloat()
                    offlineRenderer.tileY = tile.top.toFloat()
                    val outScaleX: Float
                    val outScaleY: Float
                    val outTransX: Float
                    val outTransY: Float
                    val clearTarget: Boolean
                    if (framedLayout.isFramed) {
                        offlineRenderer.drawSolidMatteQuad(
                            outputFboId = exportFbo.fboId,
                            outputWidth = tile.width,
                            outputHeight = tile.height,
                            quadScaleX = tile.scaleX,
                            quadScaleY = tile.scaleY,
                            quadTransX = tile.offsetX,
                            quadTransY = tile.offsetY,
                            color = exportParams.frameColorMode,
                            framedLayout = framedLayout,
                            flipY = false,
                            clearFirst = true
                        )
                        if (offlineRenderer.progSolidMatte == 0 || offlineRenderer.drainGlErrors() != GLES30.GL_NO_ERROR) return null
                        outScaleX = framedLayout.innerRight - framedLayout.innerLeft
                        outScaleY = framedLayout.innerBottom - framedLayout.innerTop
                        val innerCx = (framedLayout.innerLeft + framedLayout.innerRight) * 0.5f
                        val innerCy = (framedLayout.innerTop + framedLayout.innerBottom) * 0.5f
                        // Offscreen FBO export uses flipFinalY = false, where NDC -1 is visual TOP (row 0 in glReadPixels)
                        outTransX = innerCx * 2.0f - 1.0f
                        outTransY = innerCy * 2.0f - 1.0f
                        clearTarget = false
                    } else {
                        outScaleX = 1f
                        outScaleY = 1f
                        outTransX = 0f
                        outTransY = 0f
                        clearTarget = true
                    }

                    val drawn = offlineRenderer.executePipeline(
                        outputFboId = exportFbo.fboId,
                        outputWidth = tile.width,
                        outputHeight = tile.height,
                        quadScaleX = outScaleX * tile.scaleX,
                        quadScaleY = outScaleY * tile.scaleY,
                        quadTransX = outTransX * tile.scaleX + tile.offsetX,
                        quadTransY = outTransY * tile.scaleY + tile.offsetY,
                        flipFinalY = false,
                        params = exportParams,
                        clearOutput = clearTarget,
                        cancelled = cancelled
                    )
                    if (!drawn) {
                        return null
                    }

                    if (framedLayout.isFramed && exportParams.frameColorMode.hasGateOverlay) {
                        offlineRenderer.drawGalleryFrameOverlay(
                            outputFboId = exportFbo.fboId,
                            outputWidth = tile.width,
                            outputHeight = tile.height,
                            quadScaleX = tile.scaleX,
                            quadScaleY = tile.scaleY,
                            quadTransX = tile.offsetX,
                            quadTransY = tile.offsetY,
                            color = exportParams.frameColorMode,
                            framedLayout = framedLayout,
                            flipY = false
                        )
                        if (offlineRenderer.progFrameOverlay == 0 || offlineRenderer.drainGlErrors() != GLES30.GL_NO_ERROR) return null
                    }

                    GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, exportFbo.fboId)
                    GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 4)

                    var rowY = 0
                    while (rowY < tile.height) {
                        if (cancelled()) return null
                        val rows = min(bandHeight, tile.height - rowY)
                        stripBytes.position(0)
                        GLES30.glReadPixels(
                            0,
                            rowY,
                            tile.width,
                            rows,
                            GLES30.GL_RGBA,
                            GLES30.GL_UNSIGNED_BYTE,
                            stripBytes
                        )
                        if (offlineRenderer.drainGlErrors() != GLES30.GL_NO_ERROR) {

                            return null
                        }
                        val pixelCount = tile.width * rows
                        stripRgba.position(0)
                        stripRgba.get(stripArgb, 0, pixelCount)
                        for (p in 0 until pixelCount) {
                            val rgba = stripArgb[p]
                            stripArgb[p] = (rgba and 0xff00ff00.toInt()) or
                                ((rgba and 0xff) shl 16) or ((rgba ushr 16) and 0xff)
                        }
                        if (band != null) {
                            for (row in 0 until rows) {
                                stripArgb.copyInto(band, row * targetW + tile.left, row * tile.width, (row + 1) * tile.width)
                            }
                            if (tile.left + tile.width == targetW) checkNotNull(jpeg).writeRows(band, rows)
                        } else {
                            checkNotNull(outputBitmap).setPixels(stripArgb, 0, tile.width, tile.left, tile.top + rowY, tile.width, rows)
                        }
                        rowY += rows
                    }

                }
                unfinished = null
                return outputBitmap
            } catch (e: OutOfMemoryError) {
                Log.e(TAG, "Insufficient memory for full resolution")
                return null
            } catch (e: Exception) {
                Log.e(TAG, "Full-resolution export failed", e)
                return null
            } finally {
                unfinished?.recycle()
                try {
                    exportFbo?.release()
                    offlineRenderer?.releaseGlResources()
                } catch (_: Throwable) {
                }
                if (eglDisplay != null && eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(
                        eglDisplay,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT
                    )
                    if (eglSurface != null && eglSurface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    }
                    if (eglContext != null && eglContext != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(eglDisplay, eglContext)
                    }
                    EGL14.eglTerminate(eglDisplay)
                }
            }
        }

        /**
         * Evaluates the pure color grading branch of the FortnoxLab GPU pipeline on an exact
         * N×N×N RGB identity lattice (`N = 33` by default -> 1089×33 lattice) and returns RGB triplets
         * in Adobe `.cube` order (R fastest, G middle, B slowest).
         */
        fun bakeCurrentLookToCubeLut(
            params: FortnoxParams,
            customLut: Lut3dData? = null,
            lutSize: Int = Lut3dEngine.DEFAULT_EXPORT_LUT_SIZE
        ): FloatArray? {
            val n = lutSize.coerceIn(17, 65)
            val texW = n * n
            val texH = n
            val colorOnlyParams = Lut3dEngine.stripSpatialParamsForLutBake(params)

            var eglDisplay: EGLDisplay? = EGL14.EGL_NO_DISPLAY
            var eglContext: EGLContext? = EGL14.EGL_NO_CONTEXT
            var eglSurface: EGLSurface? = EGL14.EGL_NO_SURFACE
            var offlineRenderer: FortnoxGlRenderer? = null
            var bakeFbo: FboTarget? = null

            try {
                eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (eglDisplay == null || eglDisplay == EGL14.EGL_NO_DISPLAY) return null
                val version = IntArray(2)
                if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return null

                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfigs = IntArray(1)
                val configAttribsEs3 = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT or 0x0040,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_NONE
                )
                val configAttribsEs2Fallback = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_NONE
                )
                val choseConfig =
                    (EGL14.eglChooseConfig(eglDisplay, configAttribsEs3, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) ||
                        (EGL14.eglChooseConfig(eglDisplay, configAttribsEs2Fallback, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0)
                if (!choseConfig) {
                    return null
                }
                val eglConfig = configs[0] ?: return null

                val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
                eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
                if (eglContext == EGL14.EGL_NO_CONTEXT) return null

                val pbufferAttribs = intArrayOf(EGL14.EGL_WIDTH, 16, EGL14.EGL_HEIGHT, 16, EGL14.EGL_NONE)
                eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, eglConfig, pbufferAttribs, 0)
                if (eglSurface == EGL14.EGL_NO_SURFACE) return null
                if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return null

                offlineRenderer = FortnoxGlRenderer().also { renderer ->
                    renderer.initGlResources()
                    if (customLut != null && params.customLutIntensity > 0.001f &&
                        !renderer.uploadCustomLutTexture(customLut)
                    ) return null
                    if (!renderer.uploadIdentityLutLatticeTexture(n)) {
                        return null
                    }
                }

                // Prefer RGBA16F output FBO for smooth >8-bit LUT precision; fall back cleanly to RGBA8.
                bakeFbo = FboTarget().also { it.allocate(texW, texH, preferFloat = true) }
                if (!bakeFbo.isComplete) return null

                val drawn = offlineRenderer.executePipeline(
                    outputFboId = bakeFbo.fboId,
                    outputWidth = texW,
                    outputHeight = texH,
                    quadScaleX = 1f,
                    quadScaleY = 1f,
                    quadTransX = 0f,
                    quadTransY = 0f,
                    flipFinalY = false,
                    params = colorOnlyParams,
                    clearOutput = true
                )
                if (!drawn) return null

                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bakeFbo.fboId)
                GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 4)
                offlineRenderer.drainGlErrors()

                val totalPixels = texW * texH
                val outTriplets = FloatArray(totalPixels * 3)

                // Try high-precision float readback first (when RGBA16F + float readback is supported)
                var readAsFloat = false
                if (bakeFbo.isFloat) {
                    val floatBuf = ByteBuffer.allocateDirect(totalPixels * 4 * 4)
                        .order(ByteOrder.nativeOrder())
                        .asFloatBuffer()
                    GLES30.glReadPixels(0, 0, texW, texH, GLES30.GL_RGBA, GLES30.GL_FLOAT, floatBuf)
                    if (offlineRenderer.drainGlErrors() == GLES30.GL_NO_ERROR) {
                        val rgba = FloatArray(totalPixels * 4)
                        floatBuf.position(0)
                        floatBuf.get(rgba)
                        var outIdx = 0
                        for (b in 0 until n) {
                            for (g in 0 until n) {
                                val rowBase = g * texW
                                val xBase = b * n
                                for (r in 0 until n) {
                                    val pIdx = (rowBase + xBase + r) * 4
                                    outTriplets[outIdx++] = rgba[pIdx].coerceIn(0f, 1f)
                                    outTriplets[outIdx++] = rgba[pIdx + 1].coerceIn(0f, 1f)
                                    outTriplets[outIdx++] = rgba[pIdx + 2].coerceIn(0f, 1f)
                                }
                            }
                        }
                        readAsFloat = true
                    }
                }

                if (!readAsFloat) {
                    // Universal 8-bit fallback on drivers that don't support GL_FLOAT glReadPixels
                    if (bakeFbo.isFloat) {
                        bakeFbo.allocate(texW, texH, preferFloat = false)
                        if (!bakeFbo.isComplete) return null
                        if (!offlineRenderer.executePipeline(
                                outputFboId = bakeFbo.fboId,
                                outputWidth = texW,
                                outputHeight = texH,
                                quadScaleX = 1f,
                                quadScaleY = 1f,
                                quadTransX = 0f,
                                quadTransY = 0f,
                                flipFinalY = false,
                                params = colorOnlyParams,
                                clearOutput = true
                            )
                        ) return null
                        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bakeFbo.fboId)
                    }
                    val byteBuf = ByteBuffer.allocateDirect(totalPixels * 4).order(ByteOrder.nativeOrder())
                    GLES30.glReadPixels(0, 0, texW, texH, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, byteBuf)
                    if (offlineRenderer.drainGlErrors() != GLES30.GL_NO_ERROR) return null
                    val rgba = ByteArray(totalPixels * 4)
                    byteBuf.position(0)
                    byteBuf.get(rgba)
                    var outIdx = 0
                    val inv255 = 1.0f / 255.0f
                    for (b in 0 until n) {
                        for (g in 0 until n) {
                            val rowBase = g * texW
                            val xBase = b * n
                            for (r in 0 until n) {
                                val pIdx = (rowBase + xBase + r) * 4
                                outTriplets[outIdx++] = (rgba[pIdx].toInt() and 0xFF) * inv255
                                outTriplets[outIdx++] = (rgba[pIdx + 1].toInt() and 0xFF) * inv255
                                outTriplets[outIdx++] = (rgba[pIdx + 2].toInt() and 0xFF) * inv255
                            }
                        }
                    }
                }
                return outTriplets
            } catch (e: Throwable) {
                Log.e(TAG, "3D LUT GPU bake failed", e)
                return null
            } finally {
                try {
                    bakeFbo?.release()
                    offlineRenderer?.releaseGlResources()
                } catch (_: Throwable) {
                }
                if (eglDisplay != null && eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (eglSurface != null && eglSurface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    }
                    if (eglContext != null && eglContext != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(eglDisplay, eglContext)
                    }
                    EGL14.eglTerminate(eglDisplay)
                }
            }
        }

        private fun renderCpuExportFallback(sourceBitmap: Bitmap, params: FortnoxParams, outputLimit: Int): Bitmap? {
            // The CPU path supports rectangular crops, right-angle rotations and plain mattes only.
            val look = params.normalizedForDirtyCheck()
            if (look.requiresCompositePipeline() || look.hasFisheyeActive ||
                look.straightenDegrees != 0f || look.horizontalPerspective != 0f ||
                look.verticalPerspective != 0f || (look.hasGalleryFrame && look.frameColorMode.hasGateOverlay)
            ) return null
            return try {
                if (sourceBitmap.isRecycled) return null
                val matrix = android.graphics.Matrix()
                val sx = if (params.flipHorizontal) -1f else 1f
                val sy = if (params.flipVertical) -1f else 1f
                if (sx != 1f || sy != 1f) {
                    matrix.postScale(sx, sy)
                }
                val turns = ((params.quarterTurns % 4) + 4) % 4
                if (turns != 0) {
                    matrix.postRotate(turns * 90f)
                }
                val transformed = if (!matrix.isIdentity) {
                    Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true)
                } else {
                    sourceBitmap
                }
                try {
                    // Round the crop span once, as the GPU does. Rounding both
                    // endpoints separately can lose a pixel on odd-sized photos.
                    val w = transformed.width
                    val h = transformed.height
                    val cropW = max(1, (w * (params.cropRight - params.cropLeft).coerceIn(.1f, 1f)).roundToInt())
                    val cropH = max(1, (h * (params.cropBottom - params.cropTop).coerceIn(.1f, 1f)).roundToInt())
                    val x = (params.cropLeft * w).roundToInt().coerceIn(0, w - cropW)
                    val y = (params.cropTop * h).roundToInt().coerceIn(0, h - cropH)
                    val src = android.graphics.Rect(x, y, x + cropW, y + cropH)
                    val layout = params.exportLayout(sourceBitmap.width, sourceBitmap.height, outputLimit)
                    val outW = layout.canvasWidth
                    val outH = layout.canvasHeight
                    val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    if (layout.isFramed) result.eraseColor(params.frameColorMode.argbInt)
                    val dst = RectF(
                        layout.innerLeft * outW, layout.innerTop * outH,
                        layout.innerRight * outW, layout.innerBottom * outH
                    )
                    Canvas(result).drawBitmap(transformed, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    result
                } finally {
                    if (transformed !== sourceBitmap) transformed.recycle()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "CPU export fallback failed", e)
                null
            }
        }
    }

    private class FboTarget {
        var fboId: Int = 0
        var textureId: Int = 0
        var width: Int = 0
        var height: Int = 0
        var isComplete: Boolean = false
        var isFloat: Boolean = false

        fun allocate(w: Int, h: Int, preferFloat: Boolean = false): Boolean {
            val safeW = max(16, w)
            val safeH = max(16, h)
            if (isComplete && fboId != 0 && textureId != 0 && width == safeW && height == safeH && isFloat == preferFloat) {
                return true
            }
            if (preferFloat && allocateInternal(safeW, safeH, useFloat = true)) {
                return true
            }
            return allocateInternal(safeW, safeH, useFloat = false)
        }

        private fun allocateInternal(safeW: Int, safeH: Int, useFloat: Boolean): Boolean {
            release()
            width = safeW
            height = safeH
            isFloat = useFloat

            val fbos = IntArray(1)
            val texs = IntArray(1)
            GLES30.glGenFramebuffers(1, fbos, 0)
            GLES30.glGenTextures(1, texs, 0)
            fboId = fbos[0]
            textureId = texs[0]
            if (fboId == 0 || textureId == 0) {
                release()
                return false
            }

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
            val internalFmt = if (useFloat) GLES30.GL_RGBA16F else GLES30.GL_RGBA8
            val pixelType = if (useFloat) GLES30.GL_HALF_FLOAT else GLES30.GL_UNSIGNED_BYTE
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D,
                0,
                internalFmt,
                width,
                height,
                0,
                GLES30.GL_RGBA,
                pixelType,
                null
            )
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboId)
            GLES30.glFramebufferTexture2D(
                GLES30.GL_FRAMEBUFFER,
                GLES30.GL_COLOR_ATTACHMENT0,
                GLES30.GL_TEXTURE_2D,
                textureId,
                0
            )
            val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

            var failed = false
            for (i in 0 until 16) {
                if (GLES30.glGetError() == GLES30.GL_NO_ERROR) break
                failed = true
            }
            isComplete = !failed && status == GLES30.GL_FRAMEBUFFER_COMPLETE
            if (!isComplete) {
                if (!useFloat) {
                    Log.w(TAG, "FBO incomplete (${safeW}x${safeH}), status=$status")
                }
                release()
            }
            return isComplete
        }

        fun release() {
            isComplete = false
            isFloat = false
            if (textureId != 0) {
                GLES30.glDeleteTextures(1, intArrayOf(textureId), 0)
                textureId = 0
            }
            if (fboId != 0) {
                GLES30.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
                fboId = 0
            }
            width = 0
            height = 0
        }
    }

    private class PassthroughUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uBaseTexture = GLES30.glGetUniformLocation(prog, "uBaseTexture")
        val uHomographyMatrix = GLES30.glGetUniformLocation(prog, "uHomographyMatrix")
        val uCropRect = GLES30.glGetUniformLocation(prog, "uCropRect")
        val uApplyCropViewport = GLES30.glGetUniformLocation(prog, "uApplyCropViewport")
    }

    private class HalationExtractUniforms(prog: Int) {
        val linearScatter = GLES30.glGetUniformLocation(prog, "uLinearScatter")
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uSourceTex = GLES30.glGetUniformLocation(prog, "uSourceTex")
        val uTexelSize = GLES30.glGetUniformLocation(prog, "uTexelSize")
        val uThreshold = GLES30.glGetUniformLocation(prog, "uThreshold")
        val uWarmth = GLES30.glGetUniformLocation(prog, "uWarmth")
        val uBackgroundGain = GLES30.glGetUniformLocation(prog, "uBackgroundGain")
        val uSmoothness = GLES30.glGetUniformLocation(prog, "uSmoothness")
        val uBlueCompensation = GLES30.glGetUniformLocation(prog, "uBlueCompensation")
        val uHalationColor = GLES30.glGetUniformLocation(prog, "uHalationColor")
    }

    private class BloomExtractUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uSourceTex = GLES30.glGetUniformLocation(prog, "uSourceTex")
        val uTexelSize = GLES30.glGetUniformLocation(prog, "uTexelSize")
        val uBloomThreshold = GLES30.glGetUniformLocation(prog, "uBloomThreshold")
    }

    private class SeparableBlurUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uInputTex = GLES30.glGetUniformLocation(prog, "uInputTex")
        val uDirection = GLES30.glGetUniformLocation(prog, "uDirection")
        val uTexelSize = GLES30.glGetUniformLocation(prog, "uTexelSize")
        val uRadius = GLES30.glGetUniformLocation(prog, "uRadius")
        val uIsHalationPass = GLES30.glGetUniformLocation(prog, "uIsHalationPass")
        val uWarmth = GLES30.glGetUniformLocation(prog, "uWarmth")
    }

    private class StarburstExtractUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uSourceTex = GLES30.glGetUniformLocation(prog, "uSourceTex")
        val uTexelSize = GLES30.glGetUniformLocation(prog, "uTexelSize")
        val uThreshold = GLES30.glGetUniformLocation(prog, "uThreshold")
        val uColorMode = GLES30.glGetUniformLocation(prog, "uColorMode")
    }

    private class StarburstStreakUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uInputTex = GLES30.glGetUniformLocation(prog, "uInputTex")
        val uStepUv = GLES30.glGetUniformLocation(prog, "uStepUv")
        val uPassPow = GLES30.glGetUniformLocation(prog, "uPassPow")
        val uDecayBase = GLES30.glGetUniformLocation(prog, "uDecayBase")
        val uColorMode = GLES30.glGetUniformLocation(prog, "uColorMode")
        val uAxisPhase = GLES30.glGetUniformLocation(prog, "uAxisPhase")
    }

    private class CompositeUniforms(prog: Int) {
        val linearScatter = GLES30.glGetUniformLocation(prog, "uLinearScatter")
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uBaseTexture = GLES30.glGetUniformLocation(prog, "uBaseTexture")
        val uHalationTexture = GLES30.glGetUniformLocation(prog, "uHalationTexture")
        val uBloomHalfTexture = GLES30.glGetUniformLocation(prog, "uBloomHalfTexture")
        val uBloomQuarterTexture = GLES30.glGetUniformLocation(prog, "uBloomQuarterTexture")
        val uBloomEighthTexture = GLES30.glGetUniformLocation(prog, "uBloomEighthTexture")
        val uStarburstTexture = GLES30.glGetUniformLocation(prog, "uStarburstTexture")
        val uCustomLut3D = GLES30.glGetUniformLocation(prog, "uCustomLut3D")
        val uCustomLutIntensity = GLES30.glGetUniformLocation(prog, "uCustomLutIntensity")
        val uCustomLutSize = GLES30.glGetUniformLocation(prog, "uCustomLutSize")
        val uCustomLutDomainMin = GLES30.glGetUniformLocation(prog, "uCustomLutDomainMin")
        val uCustomLutDomainMax = GLES30.glGetUniformLocation(prog, "uCustomLutDomainMax")
        val uHomographyMatrix = GLES30.glGetUniformLocation(prog, "uHomographyMatrix")
        val uCropRect = GLES30.glGetUniformLocation(prog, "uCropRect")
        val uApplyCropViewport = GLES30.glGetUniformLocation(prog, "uApplyCropViewport")
        val uHalationIntensity = GLES30.glGetUniformLocation(prog, "uHalationIntensity")
        val uHalationSmoothness = GLES30.glGetUniformLocation(prog, "uHalationSmoothness")
        val uHalationColor = GLES30.glGetUniformLocation(prog, "uHalationColor")
        val uBloomIntensity = GLES30.glGetUniformLocation(prog, "uBloomIntensity")
        val uBloomSoftness = GLES30.glGetUniformLocation(prog, "uBloomSoftness")
        val uBloomDetails = GLES30.glGetUniformLocation(prog, "uBloomDetails")
        val uBloomSaveLights = GLES30.glGetUniformLocation(prog, "uBloomSaveLights")
        val uBloomMode = GLES30.glGetUniformLocation(prog, "uBloomMode")
        val uDreamMist = GLES30.glGetUniformLocation(prog, "uDreamMist")
        val uGelFloodIntensity = GLES30.glGetUniformLocation(prog, "uGelFloodIntensity")
        val uGelFloodAngle = GLES30.glGetUniformLocation(prog, "uGelFloodAngle")
        val uGelFloodPalette = GLES30.glGetUniformLocation(prog, "uGelFloodPalette")
        val uChromaticAberration = GLES30.glGetUniformLocation(prog, "uChromaticAberration")
        val uAnamorphicStreak = GLES30.glGetUniformLocation(prog, "uAnamorphicStreak")
        val uShutterTrail = GLES30.glGetUniformLocation(prog, "uShutterTrail")
        val uStarburst = GLES30.glGetUniformLocation(prog, "uStarburst")
        val uStarburstRays = GLES30.glGetUniformLocation(prog, "uStarburstRays")
        val uStarburstColorMode = GLES30.glGetUniformLocation(prog, "uStarburstColorMode")
        val uHeliosSwirl = GLES30.glGetUniformLocation(prog, "uHeliosSwirl")
        val uLomoAstigmatism = GLES30.glGetUniformLocation(prog, "uLomoAstigmatism")
        val uTelecineTexture = GLES30.glGetUniformLocation(prog, "uTelecineTexture")
        val uBleachBypass = GLES30.glGetUniformLocation(prog, "uBleachBypass")
        val uAutochromeStarch = GLES30.glGetUniformLocation(prog, "uAutochromeStarch")
        val uCollodionPlate = GLES30.glGetUniformLocation(prog, "uCollodionPlate")
        val uDyeTransfer = GLES30.glGetUniformLocation(prog, "uDyeTransfer")
        val uVhsSignal = GLES30.glGetUniformLocation(prog, "uVhsSignal")
        val uVhsTape = GLES30.glGetUniformLocation(prog, "uVhsTape")
        val uSpectralProfile = GLES30.glGetUniformLocation(prog, "uSpectralProfile")
        val uEditorialOptics = GLES30.glGetUniformLocation(prog, "uEditorialOptics")
        val uLabPrintExtra = GLES30.glGetUniformLocation(prog, "uLabPrintExtra")
        val uAnalogPrint = GLES30.glGetUniformLocation(prog, "uAnalogPrint")
        val uAnalogPrintModes = GLES30.glGetUniformLocation(prog, "uAnalogPrintModes")
        val uDreamOptics = GLES30.glGetUniformLocation(prog, "uDreamOptics")
        val uDreamLensA = GLES30.glGetUniformLocation(prog, "uDreamLensA")
        val uDreamLensB = GLES30.glGetUniformLocation(prog, "uDreamLensB")
        val uDreamLensC = GLES30.glGetUniformLocation(prog, "uDreamLensC")
        val uDreamLensD = GLES30.glGetUniformLocation(prog, "uDreamLensD")
        val uPorcelainGloss = GLES30.glGetUniformLocation(prog, "uPorcelainGloss")
        val uStarDiffraction = GLES30.glGetUniformLocation(prog, "uStarDiffraction")
        val uStarDiffRays = GLES30.glGetUniformLocation(prog, "uStarDiffRays")
        val uSpectralCross = GLES30.glGetUniformLocation(prog, "uSpectralCross")
        val uHologram = GLES30.glGetUniformLocation(prog, "uHologram")
        val uSilkNet = GLES30.glGetUniformLocation(prog, "uSilkNet")
        val uCcdFlash = GLES30.glGetUniformLocation(prog, "uCcdFlash")
        val uFilmLeak = GLES30.glGetUniformLocation(prog, "uFilmLeak")
        val uDreamcoreOptics = GLES30.glGetUniformLocation(prog, "uDreamcoreOptics")
        val uRainyGlass = GLES30.glGetUniformLocation(prog, "uRainyGlass")
        val uLiquidChrome = GLES30.glGetUniformLocation(prog, "uLiquidChrome")
        val uAuraHalo = GLES30.glGetUniformLocation(prog, "uAuraHalo")
        val uGelFloodExtra = GLES30.glGetUniformLocation(prog, "uGelFloodExtra")
        val uEditorialFringe = GLES30.glGetUniformLocation(prog, "uEditorialFringe")
        val uBatch11Optics = GLES30.glGetUniformLocation(prog, "uBatch11Optics")
        val uFlashFalloff = GLES30.glGetUniformLocation(prog, "uFlashFalloff")
        val uStarDiffExt = GLES30.glGetUniformLocation(prog, "uStarDiffExt")
        val uFrostedGlassExt = GLES30.glGetUniformLocation(prog, "uFrostedGlassExt")
        val uRetroPixel = GLES30.glGetUniformLocation(prog, "uRetroPixel")
        val uCrtMonitor = GLES30.glGetUniformLocation(prog, "uCrtMonitor")
        val uY2kLcd = GLES30.glGetUniformLocation(prog, "uY2kLcd")
        val uPushProcess = GLES30.glGetUniformLocation(prog, "uPushProcess")
        val uFilmRollOff = GLES30.glGetUniformLocation(prog, "uFilmRollOff")
        val uFilmChemistry = GLES30.glGetUniformLocation(prog, "uFilmChemistry")
        val uChannelShiftIntensity = GLES30.glGetUniformLocation(prog, "uChannelShiftIntensity")
        val uVignette = GLES30.glGetUniformLocation(prog, "uVignette")
        val uVignetteSize = GLES30.glGetUniformLocation(prog, "uVignetteSize")
        val uVignetteAspectRatio = GLES30.glGetUniformLocation(prog, "uVignetteAspectRatio")
        val uVignetteFeather = GLES30.glGetUniformLocation(prog, "uVignetteFeather")
        val uDeveloperParams = GLES30.glGetUniformLocation(prog, "uDeveloperParams")
        val uCompressionParams = GLES30.glGetUniformLocation(prog, "uCompressionParams")
        val uExpandParams = GLES30.glGetUniformLocation(prog, "uExpandParams")
        val uPrintPaperProfile = GLES30.glGetUniformLocation(prog, "uPrintPaperProfile")
        val uPrintTonalContrast = GLES30.glGetUniformLocation(prog, "uPrintTonalContrast")
        val uColorHeadYMC = GLES30.glGetUniformLocation(prog, "uColorHeadYMC")
        val uColorHeadTones = GLES30.glGetUniformLocation(prog, "uColorHeadTones")
        val uColorHeadPreserveExp = GLES30.glGetUniformLocation(prog, "uColorHeadPreserveExp")
        val uFilterIntensity = GLES30.glGetUniformLocation(prog, "uFilterIntensity")
        val uExposure = GLES30.glGetUniformLocation(prog, "uExposure")
        val uBrightness = GLES30.glGetUniformLocation(prog, "uBrightness")
        val uContrast = GLES30.glGetUniformLocation(prog, "uContrast")
        val uClarity = GLES30.glGetUniformLocation(prog, "uClarity")
        val uDehaze = GLES30.glGetUniformLocation(prog, "uDehaze")
        val uDenoise = GLES30.glGetUniformLocation(prog, "uDenoise")
        val uSharpness = GLES30.glGetUniformLocation(prog, "uSharpness")
        val uHighlights = GLES30.glGetUniformLocation(prog, "uHighlights")
        val uShadows = GLES30.glGetUniformLocation(prog, "uShadows")
        val uWarmthShift = GLES30.glGetUniformLocation(prog, "uWarmthShift")
        val uTintShift = GLES30.glGetUniformLocation(prog, "uTintShift")
        val uSaturation = GLES30.glGetUniformLocation(prog, "uSaturation")
        val uColorDensity = GLES30.glGetUniformLocation(prog, "uColorDensity")
        val uSubtractiveDepth = GLES30.glGetUniformLocation(prog, "uSubtractiveDepth")
        val uFade = GLES30.glGetUniformLocation(prog, "uFade")
        val uShadowTint = GLES30.glGetUniformLocation(prog, "uShadowTint")
        val uHighlightTint = GLES30.glGetUniformLocation(prog, "uHighlightTint")
        val uSpotlightIntensity = GLES30.glGetUniformLocation(prog, "uSpotlightIntensity")
        val uSpotlightRadius = GLES30.glGetUniformLocation(prog, "uSpotlightRadius")
        val uSpotlightCenter = GLES30.glGetUniformLocation(prog, "uSpotlightCenter")
        val toneLocation = GLES30.glGetUniformLocation(prog, "uToneAngles[0]")
        val toneAngles = FloatArray(12)
        val uHasHslAdjustments = GLES30.glGetUniformLocation(prog, "uHasHslAdjustments")
        val uHslRed = GLES30.glGetUniformLocation(prog, "uHslRed")
        val uHslOrange = GLES30.glGetUniformLocation(prog, "uHslOrange")
        val uHslYellow = GLES30.glGetUniformLocation(prog, "uHslYellow")
        val uHslGreen = GLES30.glGetUniformLocation(prog, "uHslGreen")
        val uHslCyan = GLES30.glGetUniformLocation(prog, "uHslCyan")
        val uHslBlue = GLES30.glGetUniformLocation(prog, "uHslBlue")
        val uHasCustomCurve = GLES30.glGetUniformLocation(prog, "uHasCustomCurve")
        val uCurveBlack = GLES30.glGetUniformLocation(prog, "uCurveBlack")
        val uCurveShadows = GLES30.glGetUniformLocation(prog, "uCurveShadows")
        val uCurveMidtones = GLES30.glGetUniformLocation(prog, "uCurveMidtones")
        val uCurveHighlights = GLES30.glGetUniformLocation(prog, "uCurveHighlights")
        val uCurveWhite = GLES30.glGetUniformLocation(prog, "uCurveWhite")
        val uGrainAmount = GLES30.glGetUniformLocation(prog, "uGrainAmount")
        val uGrainSize = GLES30.glGetUniformLocation(prog, "uGrainSize")
        val uGrainResolution = GLES30.glGetUniformLocation(prog, "uGrainResolution")
        val uGrainShadows = GLES30.glGetUniformLocation(prog, "uGrainShadows")
        val uGrainMidtones = GLES30.glGetUniformLocation(prog, "uGrainMidtones")
        val uGrainHighlights = GLES30.glGetUniformLocation(prog, "uGrainHighlights")
        val uBandA = GLES30.glGetUniformLocation(prog, "uBandA")
        val uBandB = GLES30.glGetUniformLocation(prog, "uBandB")
        val uFluor = GLES30.glGetUniformLocation(prog, "uFluor")
        val labLocation = GLES30.glGetUniformLocation(prog, "uLab[0]")
        val labValues = FloatArray(24 * 4)
        val uPortraits = GLES30.glGetUniformLocation(prog, "uPortraits[0]")
        val portraitData = FloatArray(16)
        val uBath = GLES30.glGetUniformLocation(prog, "uBath")
        val uPrintOptics = GLES30.glGetUniformLocation(prog, "uPrintOptics")
        val uGrainRoughness = GLES30.glGetUniformLocation(prog, "uGrainRoughness")
        val uSeed = GLES30.glGetUniformLocation(prog, "uSeed")
        val uTileOrigin = GLES30.glGetUniformLocation(prog, "uTileOrigin")
        val uResolution = GLES30.glGetUniformLocation(prog, "uResolution")
        val uFrameResolution = GLES30.glGetUniformLocation(prog, "uFrameResolution")
        val uSplitEnabled = GLES30.glGetUniformLocation(prog, "uSplitEnabled")
        val uSplitPosition = GLES30.glGetUniformLocation(prog, "uSplitPosition")
        val uDiagnosticMode = GLES30.glGetUniformLocation(prog, "uDiagnosticMode")
    }

    private class SolidMatteUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uMatteColor = GLES30.glGetUniformLocation(prog, "uMatteColor")
        val uFrameStyle = GLES30.glGetUniformLocation(prog, "uFrameStyle")
        val uInnerRect = GLES30.glGetUniformLocation(prog, "uInnerRect")
        val uCanvasSize = GLES30.glGetUniformLocation(prog, "uCanvasSize")
    }

    private class FrameOverlayUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uFrameStyle = GLES30.glGetUniformLocation(prog, "uFrameStyle")
        val uInnerRect = GLES30.glGetUniformLocation(prog, "uInnerRect")
        val uCanvasSize = GLES30.glGetUniformLocation(prog, "uCanvasSize")
    }

    private class FisheyeOpticsUniforms(prog: Int) {
        val uScale = GLES30.glGetUniformLocation(prog, "uScale")
        val uTranslation = GLES30.glGetUniformLocation(prog, "uTranslation")
        val uFlipY = GLES30.glGetUniformLocation(prog, "uFlipY")
        val uSourceTex = GLES30.glGetUniformLocation(prog, "uSourceTex")
        val uTexSize = GLES30.glGetUniformLocation(prog, "uTexSize")
        val uCenterUv = GLES30.glGetUniformLocation(prog, "uCenterUv")
        val uHalfSpanPx = GLES30.glGetUniformLocation(prog, "uHalfSpanPx")
        val uStrength = GLES30.glGetUniformLocation(prog, "uStrength")
        val uLensType = GLES30.glGetUniformLocation(prog, "uLensType")
        val uZoom = GLES30.glGetUniformLocation(prog, "uZoom")
        val uChroma = GLES30.glGetUniformLocation(prog, "uChroma")
        val uVignette = GLES30.glGetUniformLocation(prog, "uVignette")
    }

    private var vaoId: Int = 0
    private var vboId: Int = 0

    private var progPassthrough: Int = 0
    private var progSolidMatte: Int = 0
    private var progFrameOverlay: Int = 0
    private var progFisheyeOptics: Int = 0
    private var progHalationExtract: Int = 0
    private var progBloomExtract: Int = 0
    private var progSeparableBlur: Int = 0
    private var progStarburstExtract: Int = 0
    private var progStarburstStreak: Int = 0
    private data class GradeProgram(val id: Int, val uniforms: CompositeUniforms)
    private var standardProgram: GradeProgram? = null
    private var legacyProgram: GradeProgram? = null
    private var progComposite: Int = 0

    private var uPassthrough: PassthroughUniforms? = null
    private var uSolidMatte: SolidMatteUniforms? = null
    private var uFrameOverlay: FrameOverlayUniforms? = null
    private var uFisheyeOptics: FisheyeOpticsUniforms? = null
    private var uHalationExtract: HalationExtractUniforms? = null
    private var uBloomExtract: BloomExtractUniforms? = null
    private var uSeparableBlur: SeparableBlurUniforms? = null
    private var uStarburstExtract: StarburstExtractUniforms? = null
    private var uStarburstStreak: StarburstStreakUniforms? = null
    private var uComposite: CompositeUniforms? = null

    private var sourceTextureId: Int = 0
    private var identityLutTextureId: Int = 0
    private var customLutTextureId: Int = 0
    private var activeCustomLut: Lut3dData? = null
    private var uploadedBitmapGenerationId: Int = -1
    private var uploadedBitmap: Bitmap? = null
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1

    private var viewportWidth: Int = 1
    private var viewportHeight: Int = 1
    private var viewportX: Int = 0
    private var viewportY: Int = 0

    private val fboFisheye = FboTarget()
    private val fboHalationA = FboTarget()
    private val fboHalationB = FboTarget()
    private val fboBloomHalfA = FboTarget()
    private val fboBloomHalfB = FboTarget()
    private val fboBloomQuarterA = FboTarget()
    private val fboBloomQuarterB = FboTarget()
    private val fboBloomEighthA = FboTarget()
    private val fboBloomEighthB = FboTarget()
    private val fboStarSource = FboTarget()
    private val fboStarPing = FboTarget()
    private val fboStarPong = FboTarget()
    private val fboStarAcc = FboTarget()
    private var sourceTextureGeneration: Int = 0
    private var fisheyeOutputGeneration: Int = 0

    private data class FisheyeCacheKey(
        val texGen: Int,
        val fboW: Int,
        val fboH: Int,
        val centerU: Float,
        val centerV: Float,
        val halfSpanX: Float,
        val halfSpanY: Float,
        val strength: Float,
        val lensCode: Int,
        val zoom: Float,
        val chroma: Float,
        val vignette: Float
    )

    private data class HalationCacheKey(
        val texGen: Int,
        val fboW: Int,
        val fboH: Int,
        val threshold: Float,
        val radius: Float,
        val warmth: Float,
        val backgroundGain: Float,
        val smoothness: Float,
        val blueCompensation: Float,
        val colorR: Float,
        val colorG: Float,
        val colorB: Float
    )

    private data class BloomCacheKey(
        val texGen: Int,
        val fboW: Int,
        val fboH: Int,
        val effectiveThreshold: Float,
        val radius: Float
    )

    private data class StarburstCacheKey(
        val texGen: Int,
        val fboW: Int,
        val fboH: Int,
        val threshold: Float,
        val length: Float,
        val angle: Float,
        val rays: Int,
        val colorCode: Int,
        val quarterTurns: Int,
        val flipH: Boolean,
        val flipV: Boolean,
        val straighten: Float,
        val vPersp: Float,
        val hPersp: Float
    )

    private var lastFisheyeKey: FisheyeCacheKey? = null
    private var lastHalationKey: HalationCacheKey? = null
    private var lastBloomKey: BloomCacheKey? = null
    private var lastStarburstKey: StarburstCacheKey? = null
    private var lastCompositeUniformProgram: Int = 0
    private var lastCompositeUniformKey: FortnoxParams? = null
    private var lastCompositeLutUniformId: String? = null

    private val homography = FloatArray(9)
    internal class PreviewFrame(
        val bitmap: Bitmap?,
        val generation: Int,
        val params: FortnoxParams,
        val lut: Lut3dData?
    )

    @Volatile private var preview: PreviewFrame? = null
    internal fun latestPreview() = preview

    // Identity, not value equality: A -> B -> A is still a new request.
    internal fun isCurrent(frame: PreviewFrame?) = preview === frame

    // Single UI producer, GL consumer. Never publish a new photo with the previous look.
    internal fun submitPreview(bitmap: Bitmap?, params: FortnoxParams, lut: Lut3dData?): Boolean {
        val generation = bitmap?.generationId ?: -1
        val old = preview
        if (old != null && old.bitmap === bitmap && old.generation == generation &&
            old.lut === lut && old.params == params
        ) return false
        preview = PreviewFrame(bitmap, generation, params, lut)
        return true
    }

    override fun onSurfaceCreated(gl: GL10?, config: KhronosEGLConfig?) {
        GLES30.glClearColor(0.035f, 0.035f, 0.045f, 1.0f)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_BLEND)
        initGlResources()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        setPreviewViewport(width, height, 0, 0)
    }

    internal fun setPreviewViewport(width: Int, height: Int, x: Int, y: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
        viewportX = x
        viewportY = y
    }

    private fun setOutputViewport(outputFboId: Int, width: Int, height: Int) {
        if (outputFboId == 0) {
            GLES30.glViewport(viewportX, viewportY, width, height)
        } else {
            GLES30.glViewport(0, 0, width, height)
        }
    }

    private fun clearOutputBuffer(outputFboId: Int) {
        // TextureView composites the empty preview pixels over the editor field.
        if (outputFboId == 0) GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        if (outputFboId == 0) GLES30.glClearColor(0.035f, 0.035f, 0.045f, 1f)
    }

    override fun onDrawFrame(gl: GL10?) {
        drawPreview(latestPreview())
    }

    internal fun drawPreview(frame: PreviewFrame?): Boolean {
        val source = frame?.bitmap
        val paramsSnapshot = frame?.params
        if (source == null || paramsSnapshot == null || source.isRecycled) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            clearOutputBuffer(0)
            return source == null
        }
        if (!isCurrent(frame) || source.generationId != frame.generation) return false
        val changed = sourceTextureId == 0 || uploadedBitmap !== source ||
            uploadedBitmapGenerationId != frame.generation
        if ((changed && !uploadSourceTexture(source)) ||
            !isCurrent(frame) ||
            (frame.lut !== activeCustomLut && !uploadCustomLutTexture(frame.lut))
        ) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            clearOutputBuffer(0)
            return false
        }

        val showGalleryFrame = paramsSnapshot.hasGalleryFrame && !paramsSnapshot.isGeometryEditActive
        val rendered = if (showGalleryFrame) {
            val swappedAxes = ((paramsSnapshot.quarterTurns % 2) + 2) % 2 != 0
            val baseW = if (swappedAxes) imageHeight else imageWidth
            val baseH = if (swappedAxes) imageWidth else imageHeight
            val croppedW = max(1, (baseW * (paramsSnapshot.cropRight - paramsSnapshot.cropLeft).coerceIn(0.1f, 1f)).roundToInt())
            val croppedH = max(1, (baseH * (paramsSnapshot.cropBottom - paramsSnapshot.cropTop).coerceIn(0.1f, 1f)).roundToInt())
            val framedLayout = GeometryMath.computeFramedLayout(
                photoWidth = croppedW,
                photoHeight = croppedH,
                frame = paramsSnapshot.galleryFrame
            )
            val (outerFitX, outerFitY) = GeometryMath.computeViewportQuadScaleForCanvas(
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                canvasWidth = framedLayout.canvasWidth,
                canvasHeight = framedLayout.canvasHeight
            )
            val outerScaleX = outerFitX * paramsSnapshot.zoom
            val outerScaleY = outerFitY * paramsSnapshot.zoom

            val innerScaleX = outerScaleX * (framedLayout.innerRight - framedLayout.innerLeft)
            val innerScaleY = outerScaleY * (framedLayout.innerBottom - framedLayout.innerTop)
            val innerCx = (framedLayout.innerLeft + framedLayout.innerRight) * 0.5f
            val innerCy = (framedLayout.innerTop + framedLayout.innerBottom) * 0.5f
            // Screen viewport uses flipFinalY = true, where NDC +1 is visual TOP
            val innerTransX = paramsSnapshot.panX + (innerCx * 2.0f - 1.0f) * outerScaleX
            val innerTransY = paramsSnapshot.panY + (1.0f - innerCy * 2.0f) * outerScaleY

            drawSolidMatteQuad(
                outputFboId = 0,
                outputWidth = viewportWidth,
                outputHeight = viewportHeight,
                quadScaleX = outerScaleX,
                quadScaleY = outerScaleY,
                quadTransX = paramsSnapshot.panX,
                quadTransY = paramsSnapshot.panY,
                color = paramsSnapshot.frameColorMode,
                framedLayout = framedLayout,
                flipY = true,
                clearFirst = true
            )
            val drawnOk = executePipeline(
                outputFboId = 0,
                outputWidth = viewportWidth,
                outputHeight = viewportHeight,
                quadScaleX = innerScaleX,
                quadScaleY = innerScaleY,
                quadTransX = innerTransX,
                quadTransY = innerTransY,
                flipFinalY = true,
                params = paramsSnapshot,
                previewRequest = frame,
                clearOutput = false
            )
            if (drawnOk && isCurrent(frame) && paramsSnapshot.frameColorMode.hasGateOverlay) {
                drawGalleryFrameOverlay(
                    outputFboId = 0,
                    outputWidth = viewportWidth,
                    outputHeight = viewportHeight,
                    quadScaleX = outerScaleX,
                    quadScaleY = outerScaleY,
                    quadTransX = paramsSnapshot.panX,
                    quadTransY = paramsSnapshot.panY,
                    color = paramsSnapshot.frameColorMode,
                    framedLayout = framedLayout,
                    flipY = true
                )
            }
            drawnOk
        } else {
            val (fitScaleX, fitScaleY) = GeometryMath.computeViewportQuadScale(
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                quarterTurns = paramsSnapshot.quarterTurns,
                isGeometryEditActive = paramsSnapshot.isGeometryEditActive,
                cropLeft = paramsSnapshot.cropLeft,
                cropTop = paramsSnapshot.cropTop,
                cropRight = paramsSnapshot.cropRight,
                cropBottom = paramsSnapshot.cropBottom
            )

            val finalScaleX = fitScaleX * paramsSnapshot.zoom
            val finalScaleY = fitScaleY * paramsSnapshot.zoom

            executePipeline(
                outputFboId = 0,
                outputWidth = viewportWidth,
                outputHeight = viewportHeight,
                quadScaleX = finalScaleX,
                quadScaleY = finalScaleY,
                quadTransX = paramsSnapshot.panX,
                quadTransY = paramsSnapshot.panY,
                flipFinalY = true,
                params = paramsSnapshot,
                previewRequest = frame,
                clearOutput = true
            )
        }
        // A successful buffer swap says nothing about the preceding GL draw.
        val error = drainGlErrors()
        if (error != GLES30.GL_NO_ERROR) {
            lastFisheyeKey = null
            lastBloomKey = null
            lastStarburstKey = null
            lastHalationKey = null
            lastCompositeUniformKey = null
            Log.w(TAG, "Preview draw GL error: $error")
        }
        return rendered && error == GLES30.GL_NO_ERROR
    }

    private var tileX = 0f
    private var tileY = 0f
    private var floatGlow = false

    private fun initGlResources() {
        releaseGlResources()
        drainGlErrors()

        val extensions = GLES30.glGetString(GLES30.GL_EXTENSIONS).orEmpty().split(' ')
        floatGlow = supportsFloatGlow(extensions, Runtime.getRuntime().maxMemory())

        // Compile lazily in executePipeline. An empty surface or passthrough
        // must not wait for a driver to link either grading program.
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]

        val vertexBuffer: FloatBuffer = ByteBuffer
            .allocateDirect(FULLSCREEN_QUAD_DATA.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(FULLSCREEN_QUAD_DATA)
                position(0)
            }

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(
            GLES30.GL_ARRAY_BUFFER,
            FULLSCREEN_QUAD_DATA.size * 4,
            vertexBuffer,
            GLES30.GL_STATIC_DRAW
        )

        val stride = 4 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 2 * 4)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindVertexArray(0)
    }

    private var warmedGeneration = -1

    // Called on the GL thread after the first successful swap for a plate.
    // Never allocate speculative optical buffers on a small heap.
    internal fun warmPreview(frame: PreviewFrame) {
        if (warmedGeneration == sourceTextureGeneration || !isCurrent(frame)) return
        try {
            if (standardProgram == null && legacyProgram == null) ensureCompositeProgram()
            if (!isCurrent(frame)) return
            val vm = Runtime.getRuntime()
            val available = vm.maxMemory() - (vm.totalMemory() - vm.freeMemory())
            if (vm.maxMemory() <= 192L * 1024 * 1024 || available < 64L * 1024 * 1024) {
                warmedGeneration = sourceTextureGeneration
                return
            }
            ensureOpticalPrograms(halation = true, bloom = true, stars = false)
            if (isCurrent(frame)) ensureBloomFbo(imageWidth, imageHeight)
            if (isCurrent(frame)) ensureHalationFbo(imageWidth, imageHeight)
            if (isCurrent(frame)) warmedGeneration = sourceTextureGeneration
        } catch (failure: OutOfMemoryError) {
            Log.w(TAG, "Preview preallocation failed", failure)
        } finally {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            drainGlErrors()
        }
    }

    private fun ensureCompositeProgram(legacy: Boolean = false) {
        val cached = if (legacy) legacyProgram else standardProgram ?: legacyProgram
        val chosen = cached ?: run {
            val source = if (legacy) FortnoxShaders.COMPOSITE_GRAIN_FRAG else FortnoxShaders.STANDARD_FRAG
            val program = createProgram(FortnoxShaders.VERTEX_SHADER, source)
            if (program == 0) {
                // The full shader also implements every standard profile.
                if (!legacy) return ensureCompositeProgram(legacy = true)
                progComposite = 0
                uComposite = null
                return
            }
            ensureIdentityLut3dTexture()
            GradeProgram(program, CompositeUniforms(program)).also {
                if (legacy) legacyProgram = it else standardProgram = it
            }
        }
        progComposite = chosen.id
        uComposite = chosen.uniforms
    }

    private fun ensureOpticalPrograms(halation: Boolean, bloom: Boolean, stars: Boolean) {
        if ((halation || bloom) && progSeparableBlur == 0) {
            progSeparableBlur = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.SEPARABLE_BLUR_FRAG)
            if (progSeparableBlur != 0) uSeparableBlur = SeparableBlurUniforms(progSeparableBlur)
        }
        if (halation && progHalationExtract == 0) {
            progHalationExtract = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.HALATION_EXTRACT_FRAG)
            if (progHalationExtract != 0) uHalationExtract = HalationExtractUniforms(progHalationExtract)
        }
        if (bloom && progBloomExtract == 0) {
            progBloomExtract = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.BLOOM_EXTRACT_FRAG)
            if (progBloomExtract != 0) uBloomExtract = BloomExtractUniforms(progBloomExtract)
        }
        if (stars && progStarburstExtract == 0) {
            progStarburstExtract = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.STARBURST_EXTRACT_FRAG)
            if (progStarburstExtract != 0) uStarburstExtract = StarburstExtractUniforms(progStarburstExtract)
        }
        if (stars && progStarburstStreak == 0) {
            progStarburstStreak = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.STARBURST_STREAK_FRAG)
            if (progStarburstStreak != 0) uStarburstStreak = StarburstStreakUniforms(progStarburstStreak)
        }
    }

    private fun ensureIdentityLut3dTexture() {
        if (identityLutTextureId != 0) return
        val texs = IntArray(1)
        GLES30.glGenTextures(1, texs, 0)
        val texId = texs[0]
        if (texId == 0) return
        // Minimal 2x2x2 RGB identity cube so sampler3D is always valid & complete on unit 6
        val buf = ByteBuffer.allocateDirect(2 * 2 * 2 * 4).order(ByteOrder.nativeOrder())
        for (b in 0..1) {
            for (g in 0..1) {
                for (r in 0..1) {
                    buf.put((r * 255).toByte())
                    buf.put((g * 255).toByte())
                    buf.put((b * 255).toByte())
                    buf.put(0xFF.toByte())
                }
            }
        }
        buf.position(0)
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_R, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexImage3D(
            GLES30.GL_TEXTURE_3D,
            0,
            GLES30.GL_RGBA8,
            2,
            2,
            2,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE,
            buf
        )
        GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, 0)
        drainGlErrors()
        identityLutTextureId = texId
    }

    internal fun uploadCustomLutTexture(lut: Lut3dData?): Boolean {
        lastCompositeUniformKey = null
        lastCompositeLutUniformId = null
        if (lut == null) {
            if (customLutTextureId != 0) {
                GLES30.glDeleteTextures(1, intArrayOf(customLutTextureId), 0)
                customLutTextureId = 0
            }
            activeCustomLut = null
            return true
        }
        if (lut === activeCustomLut && customLutTextureId != 0) {
            return true
        }
        drainGlErrors()
        activeCustomLut = null
        if (customLutTextureId == 0) {
            val texs = IntArray(1)
            GLES30.glGenTextures(1, texs, 0)
            customLutTextureId = texs[0]
        }
        if (customLutTextureId == 0) return false

        val n = lut.size
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, customLutTextureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_R, GLES30.GL_CLAMP_TO_EDGE)

        // Core OpenGL ES 3.0 guarantees linear filtering on GL_RGBA16F (cinema-grade >10-bit precision).
        val halfBuf = Lut3dEngine.packToRgba16fBuffer(lut)
        GLES30.glTexImage3D(
            GLES30.GL_TEXTURE_3D,
            0,
            GLES30.GL_RGBA16F,
            n,
            n,
            n,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_HALF_FLOAT,
            halfBuf
        )
        if (drainGlErrors() != GLES30.GL_NO_ERROR) {
            // Safe fallback to GL_RGBA8 on quirky drivers
            val byteBuf = Lut3dEngine.packToRgba8Buffer(lut)
            GLES30.glTexImage3D(
                GLES30.GL_TEXTURE_3D,
                0,
                GLES30.GL_RGBA8,
                n,
                n,
                n,
                0,
                GLES30.GL_RGBA,
                GLES30.GL_UNSIGNED_BYTE,
                byteBuf
            )
            if (drainGlErrors() != GLES30.GL_NO_ERROR) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, 0)
                return false
            }
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, 0)
        activeCustomLut = lut
        return true
    }

    internal fun uploadIdentityLutLatticeTexture(lutSize: Int): Boolean {
        val n = lutSize.coerceIn(17, 65)
        val texW = n * n
        val texH = n
        drainGlErrors()
        if (sourceTextureId == 0) {
            val texs = IntArray(1)
            GLES30.glGenTextures(1, texs, 0)
            sourceTextureId = texs[0]
        }
        if (sourceTextureId == 0) return false

        val inv = 1.0f / (n - 1).toFloat()
        val halfBuf = ByteBuffer.allocateDirect(texW * texH * 4 * 2).order(ByteOrder.nativeOrder())
        val shortView = halfBuf.asShortBuffer()
        val oneHalf = Lut3dEngine.floatToHalf(1.0f)

        for (g in 0 until n) {
            val gf = Lut3dEngine.floatToHalf(g * inv)
            for (b in 0 until n) {
                val bf = Lut3dEngine.floatToHalf(b * inv)
                for (r in 0 until n) {
                    shortView.put(Lut3dEngine.floatToHalf(r * inv))
                    shortView.put(gf)
                    shortView.put(bf)
                    shortView.put(oneHalf)
                }
            }
        }
        halfBuf.position(0)

        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sourceTextureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA16F,
            texW,
            texH,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_HALF_FLOAT,
            halfBuf
        )
        if (drainGlErrors() != GLES30.GL_NO_ERROR) {
            val byteBuf = ByteBuffer.allocateDirect(texW * texH * 4).order(ByteOrder.nativeOrder())
            for (g in 0 until n) {
                val gb = (g * inv * 255.0f).roundToInt().toByte()
                for (b in 0 until n) {
                    val bb = (b * inv * 255.0f).roundToInt().toByte()
                    for (r in 0 until n) {
                        byteBuf.put((r * inv * 255.0f).roundToInt().toByte())
                        byteBuf.put(gb)
                        byteBuf.put(bb)
                        byteBuf.put(0xFF.toByte())
                    }
                }
            }
            byteBuf.position(0)
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D,
                0,
                GLES30.GL_RGBA8,
                texW,
                texH,
                0,
                GLES30.GL_RGBA,
                GLES30.GL_UNSIGNED_BYTE,
                byteBuf
            )
            if (drainGlErrors() != GLES30.GL_NO_ERROR) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
                return false
            }
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        imageWidth = texW
        imageHeight = texH
        sourceTextureGeneration++
        lastFisheyeKey = null
        lastHalationKey = null
        lastBloomKey = null
        lastStarburstKey = null
        return true
    }

    // Export owns a fresh context. Decode directly into a shared full-coordinate
    // texture so blur, transforms and LUTs never see a tile boundary.
    private fun uploadRegions(source: SourceRegions, cancelled: () -> Boolean): Boolean {
        drainGlErrors()
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        sourceTextureId = ids[0]
        if (sourceTextureId == 0) return false
        val target = GLES30.GL_TEXTURE_2D
        GLES30.glBindTexture(target, sourceTextureId)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexStorage2D(target, 1, GLES30.GL_RGBA8, source.width, source.height)
        if (drainGlErrors() != GLES30.GL_NO_ERROR) return false
        source.forEachBand(cancelled) { y, bitmap ->
            GLUtils.texSubImage2D(target, 0, 0, y, bitmap)
            check(drainGlErrors() == GLES30.GL_NO_ERROR)
        }
        GLES30.glBindTexture(target, 0)
        imageWidth = source.width
        imageHeight = source.height
        sourceTextureGeneration++
        return true
    }

    internal fun uploadSourceTexture(bitmap: Bitmap): Boolean {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return false
        }
        drainGlErrors()

        val maxTexSizeBuf = IntArray(1)
        GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, maxTexSizeBuf, 0)
        val maxGpuDim = max(1024, maxTexSizeBuf[0].takeIf { it > 0 } ?: 4096)

        var uploadBitmap = bitmap
        var temporaryCopy: Bitmap? = null
        try {
            if (bitmap.width > maxGpuDim || bitmap.height > maxGpuDim) {
                val scale = maxGpuDim.toFloat() / max(bitmap.width, bitmap.height).toFloat()
                val scaledW = max(1, (bitmap.width * scale).roundToInt())
                val scaledH = max(1, (bitmap.height * scale).roundToInt())
                val scaled = Bitmap.createScaledBitmap(bitmap, scaledW, scaledH, true)
                if (scaled !== bitmap) {
                    temporaryCopy = scaled
                    uploadBitmap = scaled
                }
            }
            if (uploadBitmap.config != Bitmap.Config.ARGB_8888) {
                val converted = uploadBitmap.copy(Bitmap.Config.ARGB_8888, false)
                if (converted != null) {
                    if (temporaryCopy != null && temporaryCopy !== bitmap && !temporaryCopy.isRecycled) {
                        temporaryCopy.recycle()
                    }
                    temporaryCopy = converted
                    uploadBitmap = converted
                }
            }

            if (sourceTextureId == 0) {
                val texs = IntArray(1)
                GLES30.glGenTextures(1, texs, 0)
                sourceTextureId = texs[0]
            }
            if (sourceTextureId == 0) {
                return false
            }

            uploadedBitmap = null
            GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 4)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sourceTextureId)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, uploadBitmap, 0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

            val uploadError = drainGlErrors()
            if (uploadError != GLES30.GL_NO_ERROR) {
                Log.e(TAG, "GL error uploading source texture: $uploadError")
                return false
            }
            imageWidth = bitmap.width
            imageHeight = bitmap.height
            uploadedBitmap = bitmap
            uploadedBitmapGenerationId = bitmap.generationId
            sourceTextureGeneration++
            lastFisheyeKey = null
            lastHalationKey = null
            lastBloomKey = null
            lastStarburstKey = null
            return true
        } catch (t: Throwable) {
            Log.e(TAG, "Exception uploading source texture", t)
            return false
        } finally {
            if (temporaryCopy != null && temporaryCopy !== bitmap && !temporaryCopy.isRecycled) {
                temporaryCopy.recycle()
            }
        }
    }

    private fun ensureHalationFbo(srcW: Int, srcH: Int): Boolean {
        val maxFboDim = 1600
        val scale = if (max(srcW, srcH) > maxFboDim) {
            maxFboDim.toFloat() / max(srcW, srcH).toFloat()
        } else {
            1.0f
        }
        val halfW = max(64, (srcW * scale * 0.50f).toInt())
        val halfH = max(64, (srcH * scale * 0.50f).toInt())
        if (fboHalationA.isComplete && fboHalationB.isComplete &&
            fboHalationA.width == halfW && fboHalationA.height == halfH
        ) {
            return true
        }
        lastHalationKey = null
        val ok = fboHalationA.allocate(halfW, halfH, preferFloat = floatGlow) && fboHalationB.allocate(halfW, halfH, preferFloat = floatGlow)
        drainGlErrors()
        return ok
    }

    private fun ensureBloomFbo(srcW: Int, srcH: Int): Boolean {
        val maxFboDim = 1600
        val scale = if (max(srcW, srcH) > maxFboDim) {
            maxFboDim.toFloat() / max(srcW, srcH).toFloat()
        } else {
            1.0f
        }
        val halfW = max(64, (srcW * scale * 0.50f).toInt())
        val halfH = max(64, (srcH * scale * 0.50f).toInt())
        val quarterW = max(48, (halfW * 0.50f).toInt())
        val quarterH = max(48, (halfH * 0.50f).toInt())
        val eighthW = max(32, (quarterW * 0.46f).toInt())
        val eighthH = max(32, (quarterH * 0.46f).toInt())
        if (fboBloomHalfA.isComplete && fboBloomHalfB.isComplete &&
            fboBloomQuarterA.isComplete && fboBloomQuarterB.isComplete &&
            fboBloomEighthA.isComplete && fboBloomEighthB.isComplete &&
            fboBloomHalfA.width == halfW && fboBloomHalfA.height == halfH
        ) {
            return true
        }
        lastBloomKey = null
        val ok = fboBloomHalfA.allocate(halfW, halfH, preferFloat = floatGlow) &&
            fboBloomHalfB.allocate(halfW, halfH, preferFloat = floatGlow) &&
            fboBloomQuarterA.allocate(quarterW, quarterH, preferFloat = floatGlow) &&
            fboBloomQuarterB.allocate(quarterW, quarterH, preferFloat = floatGlow) &&
            fboBloomEighthA.allocate(eighthW, eighthH, preferFloat = floatGlow) &&
            fboBloomEighthB.allocate(eighthW, eighthH, preferFloat = floatGlow)
        drainGlErrors()
        return ok
    }

    private fun ensureStarburstFboChains(srcW: Int, srcH: Int): Boolean {
        val maxFboDim = 1600
        val scale = if (max(srcW, srcH) > maxFboDim) {
            maxFboDim.toFloat() / max(srcW, srcH).toFloat()
        } else {
            1.0f
        }
        val halfW = max(64, (srcW * scale * 0.5f).toInt())
        val halfH = max(64, (srcH * scale * 0.5f).toInt())
        if (fboStarSource.isComplete && fboStarPing.isComplete &&
            fboStarPong.isComplete && fboStarAcc.isComplete &&
            fboStarSource.width == halfW && fboStarSource.height == halfH
        ) {
            return true
        }
        val ok = fboStarSource.allocate(halfW, halfH, preferFloat = true) &&
            fboStarPing.allocate(halfW, halfH, preferFloat = true) &&
            fboStarPong.allocate(halfW, halfH, preferFloat = true) &&
            fboStarAcc.allocate(halfW, halfH, preferFloat = true)
        drainGlErrors()
        return ok
    }

    /**
     * Runs an 8-axis isotropic Gaussian blur (0°/90° cardinal pass followed by 45°/135° diagonal pass)
     * ping-ponging between targetA and targetB so that the output in targetA is 100% circular.
     */
    private inline fun runIsotropicBlurStages(
        superseded: () -> Boolean,
        blurU: SeparableBlurUniforms,
        targetA: FboTarget,
        targetB: FboTarget,
        initialSourceTexId: Int,
        referenceSide: Int,
        cardinalRadius: Float,
        diagonalRadius: Float
    ): Boolean {
        GLES30.glViewport(0, 0, targetA.width, targetA.height)
        GLES30.glUniform2f(
            blurU.uTexelSize,
            blurStep(max(targetA.width, targetA.height), targetA.width, referenceSide),
            blurStep(max(targetA.width, targetA.height), targetA.height, referenceSide)
        )

        // Stage 1: Cardinal 0° (Horizontal) and 90° (Vertical)
        GLES30.glUniform1f(blurU.uRadius, cardinalRadius)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetB.fboId)
        bindTextureUnit(blurU.uInputTex, 0, initialSourceTexId)
        GLES30.glUniform2f(blurU.uDirection, 1.0f, 0.0f)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        if (superseded()) return false

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetA.fboId)
        bindTextureUnit(blurU.uInputTex, 0, targetB.textureId)
        GLES30.glUniform2f(blurU.uDirection, 0.0f, 1.0f)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        if (superseded()) return false

        // Stage 2: Rotated 45° (+1/+1) and 135° (-1/+1) Diagonals — eliminates Cartesian square anisotropy
        GLES30.glUniform1f(blurU.uRadius, diagonalRadius)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetB.fboId)
        bindTextureUnit(blurU.uInputTex, 0, targetA.textureId)
        GLES30.glUniform2f(blurU.uDirection, INV_SQRT2, INV_SQRT2)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        if (superseded()) return false

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetA.fboId)
        bindTextureUnit(blurU.uInputTex, 0, targetB.textureId)
        GLES30.glUniform2f(blurU.uDirection, -INV_SQRT2, INV_SQRT2)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        if (superseded()) return false
        return true
    }

    private fun drawSolidMatteQuad(
        outputFboId: Int,
        outputWidth: Int,
        outputHeight: Int,
        quadScaleX: Float,
        quadScaleY: Float,
        quadTransX: Float,
        quadTransY: Float,
        color: GalleryFrameColor,
        framedLayout: FramedCanvasLayout,
        flipY: Boolean,
        clearFirst: Boolean = true
    ) {
        if (progSolidMatte == 0 || uSolidMatte == null) {
            progSolidMatte = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.SOLID_MATTE_FRAG)
            uSolidMatte = if (progSolidMatte != 0) SolidMatteUniforms(progSolidMatte) else null
        }
        val matteU = uSolidMatte ?: return
        if (progSolidMatte == 0 || vaoId == 0) return

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, outputFboId)
        setOutputViewport(outputFboId, outputWidth, outputHeight)
        if (clearFirst) {
            clearOutputBuffer(outputFboId)
        }
        GLES30.glUseProgram(progSolidMatte)
        GLES30.glUniform2f(matteU.uScale, quadScaleX, quadScaleY)
        GLES30.glUniform2f(matteU.uTranslation, quadTransX, quadTransY)
        GLES30.glUniform1f(matteU.uFlipY, if (flipY) 1.0f else 0.0f)
        GLES30.glUniform3f(matteU.uMatteColor, color.glR, color.glG, color.glB)
        GLES30.glUniform1i(matteU.uFrameStyle, color.styleCode)
        GLES30.glUniform4f(
            matteU.uInnerRect,
            framedLayout.innerLeft,
            framedLayout.innerTop,
            framedLayout.innerRight,
            framedLayout.innerBottom
        )
        GLES30.glUniform2f(
            matteU.uCanvasSize,
            framedLayout.canvasWidth.toFloat().coerceAtLeast(1f),
            framedLayout.canvasHeight.toFloat().coerceAtLeast(1f)
        )
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
        GLES30.glUseProgram(0)
    }

    private fun drawGalleryFrameOverlay(
        outputFboId: Int,
        outputWidth: Int,
        outputHeight: Int,
        quadScaleX: Float,
        quadScaleY: Float,
        quadTransX: Float,
        quadTransY: Float,
        color: GalleryFrameColor,
        framedLayout: FramedCanvasLayout,
        flipY: Boolean
    ) {
        if (!color.hasGateOverlay) return
        if (progFrameOverlay == 0 || uFrameOverlay == null) {
            progFrameOverlay = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.GALLERY_FRAME_OVERLAY_FRAG)
            uFrameOverlay = if (progFrameOverlay != 0) FrameOverlayUniforms(progFrameOverlay) else null
        }
        val ovU = uFrameOverlay ?: return
        if (progFrameOverlay == 0 || vaoId == 0) return

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, outputFboId)
        setOutputViewport(outputFboId, outputWidth, outputHeight)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(progFrameOverlay)
        GLES30.glUniform2f(ovU.uScale, quadScaleX, quadScaleY)
        GLES30.glUniform2f(ovU.uTranslation, quadTransX, quadTransY)
        GLES30.glUniform1f(ovU.uFlipY, if (flipY) 1.0f else 0.0f)
        GLES30.glUniform1i(ovU.uFrameStyle, color.styleCode)
        GLES30.glUniform4f(
            ovU.uInnerRect,
            framedLayout.innerLeft,
            framedLayout.innerTop,
            framedLayout.innerRight,
            framedLayout.innerBottom
        )
        GLES30.glUniform2f(
            ovU.uCanvasSize,
            framedLayout.canvasWidth.toFloat().coerceAtLeast(1f),
            framedLayout.canvasHeight.toFloat().coerceAtLeast(1f)
        )
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glBindVertexArray(0)
        GLES30.glUseProgram(0)
    }

    private fun applyHomographyCpu(h: FloatArray, u: Float, v: Float): Pair<Float, Float> {
        val cx = u - 0.5f
        val cy = v - 0.5f
        val px = h[0] * cx + h[3] * cy + h[6]
        val py = h[1] * cx + h[4] * cy + h[7]
        val pw = h[2] * cx + h[5] * cy + h[8]
        val safeW = if (abs(pw) < 1e-4f) 1e-4f else pw
        return ((px / safeW) + 0.5f) to ((py / safeW) + 0.5f)
    }

    private fun runFisheyePass(
        params: FortnoxParams,
        homography: FloatArray,
        checkGlErrors: Boolean
    ): Pair<Int, Int>? {
        if (!params.hasFisheyeActive) return null
        if (progFisheyeOptics == 0 || uFisheyeOptics == null) {
            progFisheyeOptics = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.FISHEYE_OPTICS_FRAG)
            uFisheyeOptics = if (progFisheyeOptics != 0) FisheyeOpticsUniforms(progFisheyeOptics) else null
        }
        val fishU = uFisheyeOptics ?: return null
        if (progFisheyeOptics == 0 || vaoId == 0 || sourceTextureId == 0) return null

        if (!fboFisheye.allocate(imageWidth, imageHeight)) return null

        val useCrop = !params.isGeometryEditActive
        val cLeft = if (useCrop) params.cropLeft else 0f
        val cTop = if (useCrop) params.cropTop else 0f
        val cRight = if (useCrop) params.cropRight else 1f
        val cBottom = if (useCrop) params.cropBottom else 1f
        val cropCx = (cLeft + cRight) * 0.5f
        val cropCy = (cTop + cBottom) * 0.5f

        val (centerU, centerV) = applyHomographyCpu(homography, cropCx, cropCy)
        val (rightU, rightV) = applyHomographyCpu(homography, cRight, cropCy)
        val (bottomU, bottomV) = applyHomographyCpu(homography, cropCx, cBottom)

        val halfSpanX = hypot(
            (rightU - centerU) * imageWidth.toFloat(),
            (rightV - centerV) * imageHeight.toFloat()
        ).coerceAtLeast(8f)
        val halfSpanY = hypot(
            (bottomU - centerU) * imageWidth.toFloat(),
            (bottomV - centerV) * imageHeight.toFloat()
        ).coerceAtLeast(8f)

        val cacheKey = FisheyeCacheKey(
            texGen = sourceTextureGeneration,
            fboW = fboFisheye.width,
            fboH = fboFisheye.height,
            centerU = centerU,
            centerV = centerV,
            halfSpanX = halfSpanX,
            halfSpanY = halfSpanY,
            strength = params.fisheyeStrength,
            lensCode = params.fisheyeLensType.shaderCode,
            zoom = params.fisheyeZoom,
            chroma = params.fisheyeChroma,
            vignette = params.fisheyeVignette
        )

        if (cacheKey != lastFisheyeKey) {
            lastFisheyeKey = null
            GLES30.glBindVertexArray(vaoId)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboFisheye.fboId)
            GLES30.glViewport(0, 0, fboFisheye.width, fboFisheye.height)
            GLES30.glUseProgram(progFisheyeOptics)
            GLES30.glUniform2f(fishU.uScale, 1.0f, 1.0f)
            GLES30.glUniform2f(fishU.uTranslation, 0.0f, 0.0f)
            GLES30.glUniform1f(fishU.uFlipY, 0.0f)
            bindTextureUnit(fishU.uSourceTex, 0, sourceTextureId)
            GLES30.glUniform2f(fishU.uTexSize, imageWidth.toFloat(), imageHeight.toFloat())
            GLES30.glUniform2f(fishU.uCenterUv, centerU, centerV)
            GLES30.glUniform2f(fishU.uHalfSpanPx, halfSpanX, halfSpanY)
            GLES30.glUniform1f(fishU.uStrength, params.fisheyeStrength)
            GLES30.glUniform1i(fishU.uLensType, params.fisheyeLensType.shaderCode)
            GLES30.glUniform1f(fishU.uZoom, params.fisheyeZoom)
            GLES30.glUniform1f(fishU.uChroma, params.fisheyeChroma)
            GLES30.glUniform1f(fishU.uVignette, params.fisheyeVignette)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glBindVertexArray(0)
            GLES30.glUseProgram(0)

            if (checkGlErrors && drainGlErrors() != GLES30.GL_NO_ERROR) {
                lastFisheyeKey = null
                return null
            }
            lastFisheyeKey = cacheKey
            fisheyeOutputGeneration++
        }

        val combinedGen = sourceTextureGeneration * 10007 + fisheyeOutputGeneration
        return fboFisheye.textureId to combinedGen
    }

    private fun drawPassthrough(
        outputFboId: Int,
        outputWidth: Int,
        outputHeight: Int,
        quadScaleX: Float,
        quadScaleY: Float,
        quadTransX: Float,
        quadTransY: Float,
        flipFinalY: Boolean,
        homography: FloatArray,
        params: FortnoxParams,
        inputTextureId: Int = sourceTextureId,
        clearOutput: Boolean = true
    ): Boolean {
        if (progPassthrough == 0 || uPassthrough == null) {
            progPassthrough = createProgram(FortnoxShaders.VERTEX_SHADER, FortnoxShaders.PASSTHROUGH_FRAG)
            uPassthrough = if (progPassthrough != 0) PassthroughUniforms(progPassthrough) else null
        }
        val passU = uPassthrough ?: return false
        if (progPassthrough == 0 || vaoId == 0 || inputTextureId == 0) return false

        val checkGlErrors = outputFboId != 0
        if (checkGlErrors) drainGlErrors()
        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, outputFboId)
        setOutputViewport(outputFboId, outputWidth, outputHeight)
        if (clearOutput) {
            clearOutputBuffer(outputFboId)
        }

        GLES30.glUseProgram(progPassthrough)
        GLES30.glUniform2f(passU.uScale, quadScaleX, quadScaleY)
        GLES30.glUniform2f(passU.uTranslation, quadTransX, quadTransY)
        GLES30.glUniform1f(passU.uFlipY, if (flipFinalY) 1.0f else 0.0f)
        bindTextureUnit(passU.uBaseTexture, 0, inputTextureId)
        GLES30.glUniformMatrix3fv(passU.uHomographyMatrix, 1, false, homography, 0)
        GLES30.glUniform4f(
            passU.uCropRect,
            params.cropLeft,
            params.cropTop,
            params.cropRight,
            params.cropBottom
        )
        GLES30.glUniform1i(passU.uApplyCropViewport, if (params.isGeometryEditActive) 0 else 1)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
        GLES30.glUseProgram(0)

        return if (checkGlErrors) drainGlErrors() == GLES30.GL_NO_ERROR else true
    }

    internal fun executePipeline(
        outputFboId: Int,
        outputWidth: Int,
        outputHeight: Int,
        quadScaleX: Float,
        quadScaleY: Float,
        quadTransX: Float,
        quadTransY: Float,
        flipFinalY: Boolean,
        params: FortnoxParams,
        clearOutput: Boolean = true,
        previewRequest: PreviewFrame? = null,
        cancelled: (() -> Boolean)? = null
    ): Boolean {
        // Superseded previews are discarded before swap. Stop between passes so
        // the GPU does not queue the rest of a frame that can never be presented.
        fun superseded() = cancelled?.invoke() == true || (previewRequest != null && !isCurrent(previewRequest))
        if (superseded()) return false
        if (vaoId == 0 || sourceTextureId == 0) return false
        val checkGlErrors = outputFboId != 0
        if (checkGlErrors) drainGlErrors()

        val imgAspect = imageWidth.toFloat() / imageHeight.toFloat().coerceAtLeast(1f)
        GeometryMath.fillUvHomographyMatrix(
            outMatrix = homography,
            aspectRatio = imgAspect,
            straightenDegrees = params.straightenDegrees,
            verticalPerspective = params.verticalPerspective,
            horizontalPerspective = params.horizontalPerspective,
            quarterTurns = params.quarterTurns,
            flipHorizontal = params.flipHorizontal,
            flipVertical = params.flipVertical,
            autoTrimBlackBorders = true
        )

        val isHoldingPureOriginal = params.isSplitEnabled && params.splitPosition >= 0.995f
        val fisheyeResult = if (!isHoldingPureOriginal && params.hasFisheyeActive) {
            runFisheyePass(params, homography, checkGlErrors)
        } else {
            null
        }
        if (superseded()) return false
        if (checkGlErrors && params.hasFisheyeActive && fisheyeResult == null) return false
        val effectiveSourceTexId = fisheyeResult?.first ?: sourceTextureId
        val effectiveSourceGen = fisheyeResult?.second ?: sourceTextureGeneration

        // Guaranteed clean 1:1 passthrough on "Оригинал" or when no color/effect adjustments are active
        if (!params.requiresCompositePipeline()) {
            return drawPassthrough(
                outputFboId = outputFboId,
                outputWidth = outputWidth,
                outputHeight = outputHeight,
                quadScaleX = quadScaleX,
                quadScaleY = quadScaleY,
                quadTransX = quadTransX,
                quadTransY = quadTransY,
                flipFinalY = flipFinalY,
                homography = homography,
                params = params,
                inputTextureId = effectiveSourceTexId,
                clearOutput = clearOutput
            )
        }

        ensureCompositeProgram(!params.bypassFilmProfile && params.spectralProfile in 1..83)
        if (superseded()) return false
        val compU = uComposite
        if (progComposite == 0 || compU == null) {
            return false
        }

        GLES30.glBindVertexArray(vaoId)

        val halColor = params.halationColorMode
        // Normalize extraction texel step to 1800px reference so edge detection & pre-filtering match 1:1 on 4K export
        val resScale = max(imageWidth, imageHeight).toFloat() / 1800.0f
        val srcTexelW = (1.0f / imageWidth.toFloat().coerceAtLeast(1f)) * resScale
        val srcTexelH = (1.0f / imageHeight.toFloat().coerceAtLeast(1f)) * resScale

        var effHalIntensity = if (params.bypassHalation) 0.0f else params.halationIntensity
        var effBloomIntensity = if (params.bypassBloom) 0.0f else params.bloomIntensity
        var effDreamMist = if (params.bypassBloom) 0.0f else params.dreamMist
        var effGelFloodIntensity = if (params.bypassBloom) 0.0f else params.gelFloodIntensity
        val effFilterIntensity = if (params.bypassFilmProfile) 0.0f else params.filterIntensity
        val effPushProcess = if (params.bypassFilmProfile) 0.0f else params.pushProcess
        val effChannelShift = if (params.bypassFilmProfile) 0.0f else params.channelShiftIntensity
        val effFilmRollOff = if (params.bypassCompression) 0.0f else params.filmRollOff
        val effVignette = if (params.bypassVignette) 0.0f else params.vignette
        val effGrainAmount = if (params.bypassGrain) 0.0f else params.grainAmount
        var effAnamorphicStreak = params.anamorphicStreak
        val effTelecineTexture = params.telecineTexture
        var effBleachBypass = params.bleachBypass
        var effAutochromeStarch = params.autochromeStarch
        var effCollodionPlate = params.collodionPlate
        var effDyeTransfer = params.dyeTransfer
        var effClarity = params.clarity
        var effSpotlightIntensity = params.spotlightIntensity
        var effShutterTrail = params.shutterTrail
        var effEdgeGlowIntensity = params.edgeGlowIntensity
        var effVerticalPrismFlare = params.verticalPrismFlare
        var effSoftFocusDiffusion = params.softFocusDiffusion
        var effAuraHaloIntensity = if (params.bypassHalation) 0.0f else params.auraHaloIntensity
        var effVaselineVeil = params.vaselineVeil
        val effGrainChroma = if (params.bypassGrain) 0.0f else params.grainChroma
        var effOrtonSpillIntensity = if (params.bypassBloom) 0.0f else params.ortonSpillIntensity
        val effRisoMisregistration = params.risoMisregistration
        val effFlashFalloff = params.flashFalloff
        val effStepPrintGhost = params.stepPrintGhost
        val effVerticalGlassStreak = params.verticalGlassStreak
        var effCausticGlint = params.causticGlint
        val effRetroPixelIntensity = params.retroPixelIntensity
        var effCrtIntensity = params.crtIntensity
        val effY2kLcdIntensity = params.y2kLcdIntensity
        var effDiagnosticMode = params.diagnosticMode

        val needOpticalChemFbo = effChannelShift > 0.005f && params.filmChemistry > 1.45f && params.filmChemistry < 1.63f

        val needHalationPass = effHalIntensity > 0.002f ||
            needOpticalChemFbo ||
            effDiagnosticMode == 1

        val needBloomPass = effBloomIntensity > 0.002f ||
            effDreamMist > 0.002f ||
            effGelFloodIntensity > 0.002f ||
            effEdgeGlowIntensity > 0.002f ||
            effVerticalPrismFlare > 0.002f ||
            effSoftFocusDiffusion > 0.002f ||
            effAuraHaloIntensity > 0.002f ||
            params.spectralFringeIntensity > 0.002f ||
            effVaselineVeil > 0.002f ||
            effOrtonSpillIntensity > 0.002f ||
            effCausticGlint > 0.002f ||
            effCrtIntensity > 0.002f ||
            params.frostedGlass > 0.002f ||
            params.rainyGlassIntensity > 0.002f ||
            params.liquidChromeIntensity > 0.002f ||
            params.haloPrism > 0.002f ||
            params.spectralPrism > 0.002f ||
            params.porcelainGloss > 0.002f ||
            params.hologramIntensity > 0.002f ||
            params.silkNetIntensity > 0.002f ||
            params.dreamcorePrismIntensity > 0.002f ||
            params.dreamcoreAuraIntensity > 0.002f ||
            params.starDiffIntensity > 0.002f ||
            effBleachBypass > 0.002f ||
            effAutochromeStarch > 0.002f ||
            effCollodionPlate > 0.002f ||
            effDyeTransfer > 0.002f ||
            kotlin.math.abs(effClarity) > 0.005f ||
            effSpotlightIntensity > 0.005f ||
            effShutterTrail > 0.002f ||
            effAnamorphicStreak > 0.002f ||
            needOpticalChemFbo ||
            effDiagnosticMode == 2

        if (superseded()) return false
        ensureOpticalPrograms(needHalationPass, needBloomPass, params.starburst > 0.002f)
        if (superseded()) return false
        var halationReady = false
        var linearScatter = false
        val halExt = uHalationExtract
        val blurU = uSeparableBlur
        if (needHalationPass &&
            progHalationExtract != 0 && halExt != null &&
            progSeparableBlur != 0 && blurU != null &&
            ensureHalationFbo(imageWidth, imageHeight)
        ) {
            linearScatter = fboHalationA.isFloat && fboHalationB.isFloat
            val halKey = HalationCacheKey(
                texGen = effectiveSourceGen,
                fboW = fboHalationA.width,
                fboH = fboHalationA.height,
                threshold = params.halationThreshold,
                radius = params.halationRadius,
                warmth = params.halationWarmth,
                backgroundGain = params.halationBackgroundGain,
                smoothness = params.halationSmoothness,
                blueCompensation = params.halationBlueCompensation,
                colorR = halColor.r,
                colorG = halColor.g,
                colorB = halColor.b
            )
            if (lastHalationKey == halKey) {
                halationReady = true
            } else {
                lastHalationKey = null
                // =========================================================================
                // 1. HALATION PASS A: Edge-Aware Specular Highlight Extraction
                // =========================================================================
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboHalationA.fboId)
                GLES30.glViewport(0, 0, fboHalationA.width, fboHalationA.height)
                GLES30.glUseProgram(progHalationExtract)
                GLES30.glUniform1i(halExt.linearScatter, if (linearScatter) 1 else 0)
                GLES30.glUniform2f(halExt.uScale, 1f, 1f)
                GLES30.glUniform2f(halExt.uTranslation, 0f, 0f)
                GLES30.glUniform1f(halExt.uFlipY, 0f)
                bindTextureUnit(halExt.uSourceTex, 0, effectiveSourceTexId)
                GLES30.glUniform2f(halExt.uTexelSize, srcTexelW, srcTexelH)
                GLES30.glUniform1f(halExt.uThreshold, params.halationThreshold)
                GLES30.glUniform1f(halExt.uWarmth, params.halationWarmth)
                GLES30.glUniform1f(halExt.uBackgroundGain, params.halationBackgroundGain)
                GLES30.glUniform1f(halExt.uSmoothness, params.halationSmoothness)
                GLES30.glUniform1f(halExt.uBlueCompensation, params.halationBlueCompensation)
                GLES30.glUniform3f(halExt.uHalationColor, halColor.r, halColor.g, halColor.b)
                GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

                // =========================================================================
                // 2. HALATION PASS B & C: 8-Axis Isotropic Emulsion Scatter (0°/90° + 45°/135°)
                // =========================================================================
                GLES30.glUseProgram(progSeparableBlur)
                GLES30.glUniform2f(blurU.uScale, 1f, 1f)
                GLES30.glUniform2f(blurU.uTranslation, 0f, 0f)
                GLES30.glUniform1f(blurU.uFlipY, 0f)
                GLES30.glUniform1i(blurU.uIsHalationPass, 1)
                GLES30.glUniform1f(blurU.uWarmth, params.halationWarmth)

                val halRadiusScale = 0.75f + 0.50f * params.halationSmoothness
                if (superseded()) return false
                if (!runIsotropicBlurStages(
                    superseded = ::superseded,
                    blurU = blurU,
                    targetA = fboHalationA,
                    referenceSide = 800,
                    targetB = fboHalationB,
                    initialSourceTexId = fboHalationA.textureId,
                    cardinalRadius = max(0.4f, params.halationRadius * 0.72f * halRadiusScale),
                    diagonalRadius = max(0.4f, params.halationRadius * 0.96f * halRadiusScale)
                )) return false
                if (!checkGlErrors || drainGlErrors() == GLES30.GL_NO_ERROR) {
                    halationReady = true
                    lastHalationKey = halKey
                } else {
                    Log.w(TAG, "Halation module GL error; isolating module and keeping pipeline active")
                    lastHalationKey = null
                    effHalIntensity = 0.0f
                    if (effDiagnosticMode == 1) effDiagnosticMode = 0
                }
            }
        } else if (needHalationPass) {
            effHalIntensity = 0.0f
            if (effDiagnosticMode == 1) effDiagnosticMode = 0
        }

        if (superseded()) return false
        var bloomReady = false
        val blmExt = uBloomExtract
        if (needBloomPass &&
            progBloomExtract != 0 && blmExt != null &&
            progSeparableBlur != 0 && blurU != null &&
            ensureBloomFbo(imageWidth, imageHeight)
        ) {
            val maxBloomThreshDrop = maxOf(
                params.dreamMist * 0.24f,
                effGelFloodIntensity * 0.16f,
                params.frostedGlass * 0.18f,
                params.rainyGlassIntensity * 0.22f,
                params.liquidChromeIntensity * 0.26f,
                params.porcelainGloss * 0.28f,
                effAuraHaloIntensity * 0.24f,
                effOrtonSpillIntensity * 0.24f,
                effVaselineVeil * 0.22f,
                effSoftFocusDiffusion * 0.18f,
                params.silkNetIntensity * 0.20f,
                effEdgeGlowIntensity * 0.20f,
                params.hologramIntensity * 0.22f,
                params.dreamcoreAuraIntensity * 0.22f,
                params.dreamcorePrismIntensity * 0.16f,
                params.haloPrism * 0.16f,
                params.spectralPrism * 0.16f,
                effCausticGlint * 0.18f,
                effCrtIntensity * 0.18f,
                effVerticalPrismFlare * 0.16f,
                if (params.starDiffShape == 3) params.starDiffIntensity * 0.22f else 0.0f
            )
            val effectiveBloomThresh = (params.bloomThreshold - maxBloomThreshDrop).coerceIn(0.14f, 0.95f)
            val rNorm = params.bloomRadius.coerceIn(0.5f, 10.0f)
            val bloomKey = BloomCacheKey(
                texGen = effectiveSourceGen,
                fboW = fboBloomHalfA.width,
                fboH = fboBloomHalfA.height,
                effectiveThreshold = effectiveBloomThresh,
                radius = rNorm
            )
            if (lastBloomKey == bloomKey) {
                bloomReady = true
            } else {
                lastBloomKey = null
                // =========================================================================
                // 3. BLOOM PASS: Soft-Knee Extraction + 3-Stage Black Pro-Mist Isotropic Pyramid
                // =========================================================================
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboBloomHalfA.fboId)
                GLES30.glViewport(0, 0, fboBloomHalfA.width, fboBloomHalfA.height)
                GLES30.glUseProgram(progBloomExtract)
                GLES30.glUniform2f(blmExt.uScale, 1f, 1f)
                GLES30.glUniform2f(blmExt.uTranslation, 0f, 0f)
                GLES30.glUniform1f(blmExt.uFlipY, 0f)
                bindTextureUnit(blmExt.uSourceTex, 0, effectiveSourceTexId)
                GLES30.glUniform2f(blmExt.uTexelSize, srcTexelW, srcTexelH)
                GLES30.glUniform1f(blmExt.uBloomThreshold, effectiveBloomThresh)
                GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

                GLES30.glUseProgram(progSeparableBlur)
                GLES30.glUniform2f(blurU.uScale, 1f, 1f)
                GLES30.glUniform2f(blurU.uTranslation, 0f, 0f)
                GLES30.glUniform1f(blurU.uFlipY, 0f)
                GLES30.glUniform1i(blurU.uIsHalationPass, 0)

                // Tier 1: Tight specular sheen (Half-Res 8-Axis Isotropic Blur)
                if (superseded()) return false
                if (!runIsotropicBlurStages(
                    superseded = ::superseded,
                    blurU = blurU,
                    targetA = fboBloomHalfA,
                    referenceSide = 800,
                    targetB = fboBloomHalfB,
                    initialSourceTexId = fboBloomHalfA.textureId,
                    cardinalRadius = max(0.55f, 0.45f + rNorm * 0.52f),
                    diagonalRadius = max(0.55f, 0.55f + rNorm * 0.64f)
                )) return false

                // Tier 2: Medium cinema halo (Quarter-Res 8-Axis Isotropic Blur)
                if (superseded()) return false
                if (!runIsotropicBlurStages(
                    superseded = ::superseded,
                    blurU = blurU,
                    targetA = fboBloomQuarterA,
                    referenceSide = 400,
                    targetB = fboBloomQuarterB,
                    initialSourceTexId = fboBloomHalfA.textureId,
                    cardinalRadius = max(0.80f, 0.70f + rNorm * 0.85f),
                    diagonalRadius = max(0.80f, 0.90f + rNorm * 1.05f)
                )) return false

                // Tier 3: Wide Black Pro-Mist atmospheric veil (Eighth-Res 8-Axis Isotropic Blur)
                if (superseded()) return false
                if (!runIsotropicBlurStages(
                    superseded = ::superseded,
                    blurU = blurU,
                    targetA = fboBloomEighthA,
                    referenceSide = 184,
                    targetB = fboBloomEighthB,
                    initialSourceTexId = fboBloomQuarterA.textureId,
                    cardinalRadius = max(1.05f, 0.95f + rNorm * 1.15f),
                    diagonalRadius = max(1.05f, 1.20f + rNorm * 1.40f)
                )) return false
                if (!checkGlErrors || drainGlErrors() == GLES30.GL_NO_ERROR) {
                    bloomReady = true
                    lastBloomKey = bloomKey
                } else {
                    Log.w(TAG, "Bloom module GL error; isolating module and keeping pipeline active")
                    lastBloomKey = null
                    effBloomIntensity = 0.0f
                    effDreamMist = 0.0f
                    effGelFloodIntensity = 0.0f
                    effBleachBypass = 0.0f
                    effAutochromeStarch = 0.0f
                    effCollodionPlate = 0.0f
                    effDyeTransfer = 0.0f
                    effAnamorphicStreak = 0.0f
                    effClarity = 0.0f
                    effSpotlightIntensity = 0.0f
                    effShutterTrail = 0.0f
                    effEdgeGlowIntensity = 0.0f
                    effSoftFocusDiffusion = 0.0f
                    effVerticalPrismFlare = 0.0f
                    effAuraHaloIntensity = 0.0f
                    effVaselineVeil = 0.0f
                    effOrtonSpillIntensity = 0.0f
                    effCausticGlint = 0.0f
                    if (effDiagnosticMode == 2) effDiagnosticMode = 0
                }
            }
        } else if (needBloomPass) {
            effBloomIntensity = 0.0f
            effDreamMist = 0.0f
            effGelFloodIntensity = 0.0f
            effBleachBypass = 0.0f
            effAutochromeStarch = 0.0f
            effCollodionPlate = 0.0f
            effDyeTransfer = 0.0f
            effAnamorphicStreak = 0.0f
            effClarity = 0.0f
            effSpotlightIntensity = 0.0f
            effShutterTrail = 0.0f
            effEdgeGlowIntensity = 0.0f
            effSoftFocusDiffusion = 0.0f
            effVerticalPrismFlare = 0.0f
            effAuraHaloIntensity = 0.0f
            effVaselineVeil = 0.0f
            effOrtonSpillIntensity = 0.0f
            effCausticGlint = 0.0f
            if (effDiagnosticMode == 2) effDiagnosticMode = 0
        }

        // =========================================================================
        // 3b. STARBURST PASS: Point-Source Peak Extraction + Multi-Pass Kawase Directional Streaks
        // =========================================================================
        if (superseded()) return false
        var effStarburst = params.starburst
        var starburstReady = false
        val starExt = uStarburstExtract
        val starStreak = uStarburstStreak
        if (effStarburst > 0.002f &&
            progStarburstExtract != 0 && starExt != null &&
            progStarburstStreak != 0 && starStreak != null &&
            ensureStarburstFboChains(imageWidth, imageHeight)
        ) {
            val starKey = StarburstCacheKey(
                texGen = effectiveSourceGen,
                fboW = fboStarSource.width,
                fboH = fboStarSource.height,
                threshold = params.starburstThreshold,
                length = params.starburstLength,
                angle = params.starburstAngle,
                rays = params.starburstRays,
                colorCode = params.starburstColorMode.shaderCode,
                quarterTurns = params.quarterTurns,
                flipH = params.flipHorizontal,
                flipV = params.flipVertical,
                straighten = params.straightenDegrees,
                vPersp = params.verticalPerspective,
                hPersp = params.horizontalPerspective
            )
            if (lastStarburstKey == starKey) {
                starburstReady = true
            } else {
                lastStarburstKey = null
                // 1) Extract genuine point lights & specular glints (suppressing sky/walls/foliage)
                GLES30.glDisable(GLES30.GL_BLEND)
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboStarSource.fboId)
                GLES30.glViewport(0, 0, fboStarSource.width, fboStarSource.height)
                GLES30.glUseProgram(progStarburstExtract)
                GLES30.glUniform2f(starExt.uScale, 1f, 1f)
                GLES30.glUniform2f(starExt.uTranslation, 0f, 0f)
                GLES30.glUniform1f(starExt.uFlipY, 0f)
                bindTextureUnit(starExt.uSourceTex, 0, effectiveSourceTexId)
                GLES30.glUniform2f(starExt.uTexelSize, srcTexelW, srcTexelH)
                GLES30.glUniform1f(starExt.uThreshold, params.starburstThreshold)
                GLES30.glUniform1i(starExt.uColorMode, params.starburstColorMode.shaderCode)
                GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

                // 2) Clear accumulator FBO
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboStarAcc.fboId)
                GLES30.glViewport(0, 0, fboStarAcc.width, fboStarAcc.height)
                GLES30.glClearColor(0f, 0f, 0f, 0f)
                GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
                GLES30.glClearColor(0.035f, 0.035f, 0.045f, 1.0f)

                // 3) Run 3-pass 5-tap directional Kawase blur (125 continuous sub-texel steps) per half-axis
                val numAxes = when (params.starburstRays) {
                    2 -> 1
                    4 -> 2
                    8 -> 4
                    else -> 3
                }
                val safeLen = params.starburstLength.coerceIn(0.05f, 1.0f)
                val lenStepScale = 0.30f + 0.62f * safeLen
                val decayBase = 0.920f + 0.042f * safeLen
                val baseRad = Math.toRadians(params.starburstAngle.toDouble()).toFloat()
                val axisStepRad = (Math.PI / numAxes.toDouble()).toFloat()

                val safeAspect = imgAspect.coerceIn(0.2f, 5.0f)
                val swappedAxes = ((params.quarterTurns % 4) + 4) % 4 % 2 != 0
                val outScaleX = if (swappedAxes) 1.0f else safeAspect
                val outScaleY = if (swappedAxes) safeAspect else 1.0f
                val starW = fboStarSource.width.toFloat().coerceAtLeast(1f)
                val starH = fboStarSource.height.toFloat().coerceAtLeast(1f)
                val starRefScale = max(starW, starH) / 900.0f

                GLES30.glUseProgram(progStarburstStreak)
                GLES30.glUniform2f(starStreak.uScale, 1f, 1f)
                GLES30.glUniform2f(starStreak.uTranslation, 0f, 0f)
                GLES30.glUniform1f(starStreak.uFlipY, 0f)
                GLES30.glUniform1f(starStreak.uDecayBase, decayBase)
                GLES30.glUniform1i(starStreak.uColorMode, params.starburstColorMode.shaderCode)

                for (a in 0 until numAxes) {
                    if (superseded()) {
                        GLES30.glDisable(GLES30.GL_BLEND)
                        return false
                    }
                    val theta = baseRad + a * axisStepRad
                    val dispCos = kotlin.math.cos(theta.toDouble()).toFloat()
                    val dispSin = kotlin.math.sin(theta.toDouble()).toFloat()

                    val rawPxX = ((homography[0] / outScaleX) * dispCos + (homography[3] / outScaleY) * dispSin) * safeAspect
                    val rawPxY = (homography[1] / outScaleX) * dispCos + (homography[4] / outScaleY) * dispSin
                    val pxLen = kotlin.math.hypot(rawPxX.toDouble(), rawPxY.toDouble()).toFloat().coerceAtLeast(1e-5f)
                    val uvStepX = ((rawPxX / pxLen) * starRefScale) / starW
                    val uvStepY = ((rawPxY / pxLen) * starRefScale) / starH

                    GLES30.glUniform1f(starStreak.uAxisPhase, a.toFloat() * 0.22f)

                    for (dirSign in floatArrayOf(1.0f, -1.0f)) {
                        val sx = dirSign * uvStepX * lenStepScale
                        val sy = dirSign * uvStepY * lenStepScale

                        // Pass 0 (5^0 = 1): Source -> Ping
                        GLES30.glDisable(GLES30.GL_BLEND)
                        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboStarPing.fboId)
                        bindTextureUnit(starStreak.uInputTex, 0, fboStarSource.textureId)
                        GLES30.glUniform1f(starStreak.uPassPow, 1.0f)
                        GLES30.glUniform2f(starStreak.uStepUv, sx, sy)
                        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

                        // Pass 1 (5^1 = 5): Ping -> Pong
                        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboStarPong.fboId)
                        bindTextureUnit(starStreak.uInputTex, 0, fboStarPing.textureId)
                        GLES30.glUniform1f(starStreak.uPassPow, 5.0f)
                        GLES30.glUniform2f(starStreak.uStepUv, sx * 5.0f, sy * 5.0f)
                        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

                        // Pass 2 (5^2 = 25): Pong -> Acc (Additive blend)
                        GLES30.glEnable(GLES30.GL_BLEND)
                        GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE)
                        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboStarAcc.fboId)
                        bindTextureUnit(starStreak.uInputTex, 0, fboStarPong.textureId)
                        GLES30.glUniform1f(starStreak.uPassPow, 25.0f)
                        GLES30.glUniform2f(starStreak.uStepUv, sx * 25.0f, sy * 25.0f)
                        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
                    }
                }
                GLES30.glDisable(GLES30.GL_BLEND)

                if (!checkGlErrors || drainGlErrors() == GLES30.GL_NO_ERROR) {
                    starburstReady = true
                    lastStarburstKey = starKey
                } else {
                    Log.w(TAG, "Starburst module GL error; isolating module and keeping pipeline active")
                    lastStarburstKey = null
                    effStarburst = 0.0f
                }
            }
        } else if (effStarburst > 0.002f) {
            effStarburst = 0.0f
        }

        if (superseded()) return false
        // A preview can degrade gracefully. Never publish an incomplete photo or LUT.
        if (checkGlErrors && ((needHalationPass && !halationReady) ||
            (needBloomPass && !bloomReady) || (params.starburst > 0.002f && !starburstReady))
        ) return false

        // =========================================================================
        // 4. FINAL PASS: Homography + Filter Grading + Halation + Bloom + Optical FX + Grain
        // =========================================================================
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, outputFboId)
        setOutputViewport(outputFboId, outputWidth, outputHeight)
        if (clearOutput) {
            clearOutputBuffer(outputFboId)
        }

        GLES30.glUseProgram(progComposite)
        GLES30.glUniform1i(compU.linearScatter, if (linearScatter) 1 else 0)
        GLES30.glUniform2f(compU.uScale, quadScaleX, quadScaleY)
        GLES30.glUniform2f(compU.uTranslation, quadTransX, quadTransY)
        GLES30.glUniform1f(compU.uFlipY, if (flipFinalY) 1.0f else 0.0f)

        bindTextureUnit(compU.uBaseTexture, 0, effectiveSourceTexId)
        bindTextureUnit(
            compU.uHalationTexture,
            1,
            if (halationReady && fboHalationA.textureId != 0) fboHalationA.textureId else effectiveSourceTexId
        )
        bindTextureUnit(
            compU.uBloomHalfTexture,
            2,
            if (bloomReady && fboBloomHalfA.textureId != 0) fboBloomHalfA.textureId else effectiveSourceTexId
        )
        bindTextureUnit(
            compU.uBloomQuarterTexture,
            3,
            if (bloomReady && fboBloomQuarterA.textureId != 0) fboBloomQuarterA.textureId else effectiveSourceTexId
        )
        bindTextureUnit(
            compU.uStarburstTexture,
            4,
            if (starburstReady && fboStarAcc.textureId != 0) fboStarAcc.textureId else effectiveSourceTexId
        )
        bindTextureUnit(
            compU.uBloomEighthTexture,
            5,
            if (bloomReady && fboBloomEighthA.textureId != 0) fboBloomEighthA.textureId else effectiveSourceTexId
        )

        val lutData = activeCustomLut
        val effCustomLutIntensity = if (lutData != null && customLutTextureId != 0) {
            params.customLutIntensity.coerceIn(0.0f, 1.0f)
        } else {
            0.0f
        }
        bindTexture3dUnit(
            compU.uCustomLut3D,
            6,
            if (lutData != null && customLutTextureId != 0) customLutTextureId else identityLutTextureId
        )

        GLES30.glUniformMatrix3fv(compU.uHomographyMatrix, 1, false, homography, 0)
        GLES30.glUniform4f(
            compU.uCropRect,
            params.cropLeft,
            params.cropTop,
            params.cropRight,
            params.cropBottom
        )
        GLES30.glUniform1i(compU.uApplyCropViewport, if (params.isGeometryEditActive) 0 else 1)

        // Dirty-check all ~125 static grading/FX uniforms: during zoom, pan, crop drag, or
        // hold-to-compare wipe, OpenGL retains program uniform values across draws -> 0 wasted JNI calls.
        val gradingUniformKey = if (!params.hasCropAdjustments && !params.isGeometryEditActive &&
            !params.isSplitEnabled && params.splitPosition == .5f &&
            params.zoom == 1f && params.panX == 0f && params.panY == 0f
        ) params else params.copy(
            zoom = 1.0f,
            panX = 0.0f,
            panY = 0.0f,
            isSplitEnabled = false,
            splitPosition = 0.5f,
            isGeometryEditActive = false,
            cropLeft = 0.0f,
            cropTop = 0.0f,
            cropRight = 1.0f,
            cropBottom = 1.0f,
            straightenDegrees = 0.0f,
            verticalPerspective = 0.0f,
            horizontalPerspective = 0.0f,
            quarterTurns = 0,
            flipHorizontal = false,
            flipVertical = false
        )
        val hasModuleFallbackOverride =
            (needHalationPass && !halationReady) || (needBloomPass && !bloomReady) ||
            (effHalIntensity != (if (params.bypassHalation) 0.0f else params.halationIntensity)) ||
            (effBloomIntensity != (if (params.bypassBloom) 0.0f else params.bloomIntensity)) ||
            (effStarburst != params.starburst) ||
            (effDiagnosticMode != params.diagnosticMode)
        val activeLutKey = lutData?.id
        val skipStaticGradingUniforms = !hasModuleFallbackOverride &&
            lastCompositeUniformProgram == progComposite &&
            lastCompositeUniformKey == gradingUniformKey &&
            lastCompositeLutUniformId == activeLutKey

        if (!skipStaticGradingUniforms) {
            GLES30.glUniform1f(compU.uCustomLutIntensity, effCustomLutIntensity)
            GLES30.glUniform1f(compU.uCustomLutSize, (lutData?.size ?: 0).toFloat())
            GLES30.glUniform3f(
                compU.uCustomLutDomainMin,
                lutData?.domainMinR ?: 0.0f,
                lutData?.domainMinG ?: 0.0f,
                lutData?.domainMinB ?: 0.0f
            )
            GLES30.glUniform3f(
                compU.uCustomLutDomainMax,
                lutData?.domainMaxR ?: 1.0f,
                lutData?.domainMaxG ?: 1.0f,
                lutData?.domainMaxB ?: 1.0f
            )

        GLES30.glUniform1f(compU.uHalationIntensity, effHalIntensity)
        GLES30.glUniform1f(compU.uHalationSmoothness, params.halationSmoothness)
        GLES30.glUniform3f(compU.uHalationColor, halColor.r, halColor.g, halColor.b)
        GLES30.glUniform1f(compU.uBloomIntensity, effBloomIntensity)
        GLES30.glUniform1f(compU.uBloomSoftness, params.bloomRadius)
        GLES30.glUniform1f(compU.uBloomDetails, params.bloomDetails)
        GLES30.glUniform1f(compU.uBloomSaveLights, params.bloomSaveLights)
        GLES30.glUniform1i(compU.uBloomMode, params.bloomGlowMode.shaderCode)

        GLES30.glUniform1f(compU.uDreamMist, effDreamMist)
        GLES30.glUniform1f(compU.uGelFloodIntensity, effGelFloodIntensity)
        GLES30.glUniform1f(compU.uGelFloodAngle, params.gelFloodAngle)
        GLES30.glUniform1i(compU.uGelFloodPalette, params.gelFloodPalette.shaderCode)
        GLES30.glUniform1f(compU.uChromaticAberration, params.chromaticAberration)
        GLES30.glUniform1f(compU.uAnamorphicStreak, effAnamorphicStreak)
        GLES30.glUniform1f(compU.uShutterTrail, effShutterTrail)
        GLES30.glUniform1f(compU.uStarburst, effStarburst)
        GLES30.glUniform1i(compU.uStarburstRays, params.starburstRays)
        GLES30.glUniform1i(compU.uStarburstColorMode, params.starburstColorMode.shaderCode)
        GLES30.glUniform1f(compU.uHeliosSwirl, params.heliosSwirl)
        GLES30.glUniform1f(compU.uLomoAstigmatism, params.lomoAstigmatism)
        GLES30.glUniform1f(compU.uTelecineTexture, effTelecineTexture)
        GLES30.glUniform1f(compU.uBleachBypass, effBleachBypass)
        GLES30.glUniform1f(compU.uAutochromeStarch, effAutochromeStarch)
        GLES30.glUniform1f(compU.uCollodionPlate, effCollodionPlate)
        GLES30.glUniform1f(compU.uDyeTransfer, effDyeTransfer)
        GLES30.glUniform4f(
            compU.uVhsSignal,
            params.vhsChromaSmear,
            params.vhsLumaSharpen,
            params.vhsLineJitter,
            0.0f
        )
        GLES30.glUniform3f(
            compU.uVhsTape,
            params.vhsChromaNoise,
            params.vhsTapeFloor,
            params.vhsFloorTint
        )
        GLES30.glUniform1i(
            compU.uSpectralProfile,
            if (params.bypassFilmProfile) 0 else params.spectralProfile
        )
        val effEdgeGlowStyle = if (effEdgeGlowIntensity > 0.002f && params.edgeGlowStyle == 0) {
            1
        } else {
            params.edgeGlowStyle
        }
        GLES30.glUniform4f(
            compU.uEditorialOptics,
            params.offsetPrintScreen,
            effEdgeGlowIntensity,
            effEdgeGlowStyle.toFloat(),
            effVerticalPrismFlare
        )
        GLES30.glUniform4f(
            compU.uLabPrintExtra,
            params.risographPrint,
            params.sabattierSolarize,
            params.platinumPrint,
            params.risographPalette.shaderCode.toFloat()
        )
        GLES30.glUniform4f(
            compU.uAnalogPrint,
            params.zineCopyPrint,
            params.lithoPrint,
            params.printScale,
            params.printShiftContrast
        )
        GLES30.glUniform2f(
            compU.uAnalogPrintModes,
            params.zineColorMode.shaderCode.toFloat(),
            params.lithoToneMode.shaderCode.toFloat()
        )
        GLES30.glUniform4f(
            compU.uDreamOptics,
            effSoftFocusDiffusion,
            effStepPrintGhost,
            effVerticalGlassStreak,
            effCausticGlint
        )
        GLES30.glUniform4f(
            compU.uDreamLensA,
            params.frostedGlass,
            params.prismEdgeSmear,
            Math.toRadians(params.prismEdgeAngle.toDouble()).toFloat(),
            params.prismEdgeWidth
        )
        GLES30.glUniform4f(
            compU.uDreamLensB,
            params.fractalEcho,
            params.fractalEchoSpread,
            params.icmShutterBlur,
            Math.toRadians(params.icmShutterAngle.toDouble()).toFloat()
        )
        GLES30.glUniform4f(
            compU.uDreamLensC,
            params.splitPrism,
            Math.toRadians(params.splitPrismAngle.toDouble()).toFloat(),
            params.haloPrism,
            params.haloPrismCenter
        )
        GLES30.glUniform4f(
            compU.uDreamLensD,
            params.spectralPrism,
            Math.toRadians(params.spectralPrismAngle.toDouble()).toFloat(),
            0.0f,
            0.0f
        )
        GLES30.glUniform4f(
            compU.uPorcelainGloss,
            params.porcelainGloss,
            params.porcelainTint,
            0.0f,
            0.0f
        )
        GLES30.glUniform4f(
            compU.uStarDiffraction,
            params.starDiffIntensity,
            (0.50f + params.starDiffLength).coerceIn(0.08f, 1.0f),
            Math.toRadians(params.starDiffAngle.toDouble()).toFloat(),
            (0.78f + params.starDiffThreshold).coerceIn(0.40f, 0.98f)
        )
        GLES30.glUniform1f(
            compU.uStarDiffRays,
            if (params.starDiffRays >= 0.5f) 6.0f else 4.0f
        )
        GLES30.glUniform4f(
            compU.uSpectralCross,
            params.spectralCrossIntensity,
            params.spectralCrossHiHue,
            params.spectralCrossShHue,
            0.0f
        )
        GLES30.glUniform4f(
            compU.uHologram,
            params.hologramIntensity,
            params.hologramSpectrum,
            (0.50f + params.hologramReach).coerceIn(0.15f, 0.95f),
            params.hologramPalette.toFloat()
        )
        GLES30.glUniform4f(
            compU.uSilkNet,
            params.silkNetIntensity,
            params.silkNetGrid,
            params.silkNetWarmth,
            0.0f
        )
        GLES30.glUniform4f(
            compU.uCcdFlash,
            params.ccdFlashIntensity,
            params.ccdVerticalSmear,
            params.ccdFlashTone,
            0.0f
        )
        GLES30.glUniform4f(
            compU.uFilmLeak,
            params.filmLeakIntensity,
            Math.toRadians(params.filmLeakAngle.toDouble()).toFloat(),
            (0.50f + params.filmLeakSoftness).coerceIn(0.05f, 1.0f),
            params.filmLeakPalette.shaderCode.toFloat()
        )
        GLES30.glUniform4f(
            compU.uDreamcoreOptics,
            params.dreamcorePrismIntensity,
            Math.toRadians(params.dreamcorePrismAngle.toDouble()).toFloat(),
            params.dreamcoreAuraIntensity,
            params.dreamcoreAuraStyle.toFloat()
        )
        GLES30.glUniform4f(
            compU.uRainyGlass,
            params.rainyGlassIntensity,
            params.rainyGlassCenter,
            params.rainyGlassGlow,
            params.rainyGlassTone.toFloat()
        )
        GLES30.glUniform4f(
            compU.uLiquidChrome,
            params.liquidChromeIntensity,
            params.liquidChromeScale,
            params.liquidChromeMetal,
            params.liquidChromeStyle.toFloat()
        )
        GLES30.glUniform4f(
            compU.uAuraHalo,
            effAuraHaloIntensity,
            params.auraHaloRadius,
            params.auraHaloSoftness,
            params.auraHaloPalette.toFloat()
        )
        GLES30.glUniform2f(
            compU.uGelFloodExtra,
            params.gelFloodSoftness,
            params.gelFloodBalance
        )
        GLES30.glUniform4f(
            compU.uEditorialFringe,
            params.spectralFringeIntensity,
            Math.toRadians(params.spectralFringeAngle.toDouble()).toFloat(),
            params.spectralFringeSpread,
            effVaselineVeil
        )
        GLES30.glUniform4f(
            compU.uBatch11Optics,
            effGrainChroma,
            effOrtonSpillIntensity,
            params.ortonSpillTone,
            effRisoMisregistration
        )
        GLES30.glUniform1f(compU.uFlashFalloff, effFlashFalloff)
        GLES30.glUniform4f(
            compU.uStarDiffExt,
            params.starDiffShape.toFloat(),
            (0.72f + params.starDiffDispersion).coerceIn(0.0f, 1.0f),
            params.starDiffSoftness.coerceIn(0.0f, 1.0f),
            params.starDiffTone.toFloat()
        )
        GLES30.glUniform4f(
            compU.uFrostedGlassExt,
            params.frostedGlassPattern.toFloat(),
            (0.50f + params.frostedGlassScale).coerceIn(0.05f, 1.05f),
            Math.toRadians(params.frostedGlassAngle.toDouble()).toFloat(),
            0.0f
        )
        GLES30.glUniform4f(
            compU.uRetroPixel,
            effRetroPixelIntensity,
            params.retroPixelScale.coerceIn(0.0f, 1.0f),
            params.retroPixelDither.coerceIn(0.0f, 1.0f),
            params.retroPixelPalette.toFloat()
        )
        GLES30.glUniform4f(
            compU.uCrtMonitor,
            effCrtIntensity,
            params.crtPitch.coerceIn(0.0f, 1.0f),
            params.crtGlow.coerceIn(0.0f, 1.0f),
            params.crtStyle.toFloat()
        )
        GLES30.glUniform4f(
            compU.uY2kLcd,
            effY2kLcdIntensity,
            params.y2kLcdScale.coerceIn(0.0f, 1.0f),
            params.y2kLcdGlare.coerceIn(0.0f, 1.0f),
            params.y2kLcdStyle.toFloat()
        )
        GLES30.glUniform1f(compU.uPushProcess, effPushProcess)
        GLES30.glUniform1f(compU.uFilmRollOff, effFilmRollOff)
        GLES30.glUniform1f(compU.uFilmChemistry, params.filmChemistry)
        GLES30.glUniform1f(compU.uChannelShiftIntensity, effChannelShift)
        GLES30.glUniform1f(compU.uVignette, effVignette)
        GLES30.glUniform1f(compU.uVignetteSize, params.vignetteSize)
        GLES30.glUniform1f(compU.uVignetteAspectRatio, params.vignetteAspectRatio)
        GLES30.glUniform1f(compU.uVignetteFeather, params.vignetteFeather)

        // Dehancer Modular Analog Stages
        if (params.bypassDeveloper) {
            GLES30.glUniform3f(compU.uDeveloperParams, 0.0f, 0.0f, 0.0f)
        } else {
            GLES30.glUniform3f(
                compU.uDeveloperParams,
                params.devContrastBoost,
                params.devGamma,
                params.devColorSeparation
            )
        }

        if (params.bypassCompression) {
            GLES30.glUniform3f(compU.uCompressionParams, 0.85f, 0.50f, 0.0f)
        } else {
            GLES30.glUniform3f(
                compU.uCompressionParams,
                params.compWhitePoint,
                params.compTonalRange,
                params.compImpact
            )
        }

        if (params.bypassExpand) {
            GLES30.glUniform2f(compU.uExpandParams, 0.0f, 0.0f)
        } else {
            GLES30.glUniform2f(
                compU.uExpandParams,
                params.expandBlackPoint,
                params.expandWhitePoint
            )
        }

        if (params.bypassPrint) {
            GLES30.glUniform1i(compU.uPrintPaperProfile, 0)
            GLES30.glUniform1f(compU.uPrintTonalContrast, 0.0f)
        } else {
            GLES30.glUniform1i(compU.uPrintPaperProfile, params.printPaperProfile.shaderCode)
            GLES30.glUniform1f(compU.uPrintTonalContrast, params.printTonalContrast)
        }

        if (params.bypassColorHead) {
            GLES30.glUniform3f(compU.uColorHeadYMC, 0.0f, 0.0f, 0.0f)
            GLES30.glUniform3f(compU.uColorHeadTones, 0.50f, 0.75f, 0.50f)
            GLES30.glUniform1f(compU.uColorHeadPreserveExp, 1.0f)
        } else {
            GLES30.glUniform3f(
                compU.uColorHeadYMC,
                params.colorHeadYellowBlue,
                params.colorHeadMagentaGreen,
                params.colorHeadCyanRed
            )
            GLES30.glUniform3f(
                compU.uColorHeadTones,
                params.colorHeadShadowsTone,
                params.colorHeadMidtonesTone,
                params.colorHeadHighlightsTone
            )
            GLES30.glUniform1f(compU.uColorHeadPreserveExp, params.colorHeadPreserveExposure)
        }

        GLES30.glUniform1f(compU.uFilterIntensity, effFilterIntensity)
        GLES30.glUniform1f(compU.uExposure, params.exposure)
        GLES30.glUniform1f(compU.uBrightness, params.brightness)
        GLES30.glUniform1f(compU.uContrast, params.contrast)
        GLES30.glUniform1f(compU.uClarity, effClarity)
        GLES30.glUniform1f(compU.uDehaze, params.dehaze)
        GLES30.glUniform1f(compU.uDenoise, params.denoise)
        GLES30.glUniform1f(compU.uSharpness, params.sharpness)
        GLES30.glUniform1f(compU.uHighlights, params.highlights)
        GLES30.glUniform1f(compU.uShadows, params.shadows)
        GLES30.glUniform1f(compU.uWarmthShift, params.warmthShift)
        GLES30.glUniform1f(compU.uTintShift, params.tintShift)
        GLES30.glUniform1f(compU.uSaturation, params.saturation)
        GLES30.glUniform1f(compU.uColorDensity, params.colorDensity)
        GLES30.glUniform1f(compU.uSubtractiveDepth, params.subtractiveDepth)

        GLES30.glUniform1f(compU.uFade, params.fade)
        GLES30.glUniform3f(compU.uShadowTint, params.shadowTintR, params.shadowTintG, params.shadowTintB)
        GLES30.glUniform3f(compU.uHighlightTint, params.highlightTintR, params.highlightTintG, params.highlightTintB)

        GLES30.glUniform1f(compU.uSpotlightIntensity, effSpotlightIntensity)
        GLES30.glUniform1f(compU.uSpotlightRadius, params.spotlightRadius)
        GLES30.glUniform2f(compU.uSpotlightCenter, params.spotlightX, params.spotlightY)

        val splitHue = params.toneRotations.isNotEmpty()
        GLES30.glUniform1i(compU.uHasHslAdjustments, when {
            splitHue -> 2
            params.hasHslAdjustments -> 1
            else -> 0
        })
        if (splitHue) {
            compU.toneAngles.fill(0f)
            for ((band, rotation) in params.toneRotations) {
                compU.toneAngles[2 * band.ordinal] = rotation.shadows / 360f
                compU.toneAngles[2 * band.ordinal + 1] = rotation.highlights / 360f
            }
            GLES30.glUniform2fv(compU.toneLocation, 6, compU.toneAngles, 0)
        }
        GLES30.glUniform3f(compU.uHslRed, params.hslRedHue, params.hslRedSat, params.hslRedLum)
        GLES30.glUniform3f(compU.uHslOrange, params.hslOrangeHue, params.hslOrangeSat, params.hslOrangeLum)
        GLES30.glUniform3f(compU.uHslYellow, params.hslYellowHue, params.hslYellowSat, params.hslYellowLum)
        GLES30.glUniform3f(compU.uHslGreen, params.hslGreenHue, params.hslGreenSat, params.hslGreenLum)
        GLES30.glUniform3f(compU.uHslCyan, params.hslCyanHue, params.hslCyanSat, params.hslCyanLum)
        GLES30.glUniform3f(compU.uHslBlue, params.hslBlueHue, params.hslBlueSat, params.hslBlueLum)

        GLES30.glUniform1i(compU.uHasCustomCurve, if (params.hasCurveAdjustments) 1 else 0)
        GLES30.glUniform4f(
            compU.uCurveBlack,
            params.curveMasterBlack,
            params.curveRedBlack,
            params.curveGreenBlack,
            params.curveBlueBlack
        )
        GLES30.glUniform4f(
            compU.uCurveShadows,
            params.curveMasterShadows,
            params.curveRedShadows,
            params.curveGreenShadows,
            params.curveBlueShadows
        )
        GLES30.glUniform4f(
            compU.uCurveMidtones,
            params.curveMasterMidtones,
            params.curveRedMidtones,
            params.curveGreenMidtones,
            params.curveBlueMidtones
        )
        GLES30.glUniform4f(
            compU.uCurveHighlights,
            params.curveMasterHighlights,
            params.curveRedHighlights,
            params.curveGreenHighlights,
            params.curveBlueHighlights
        )
        GLES30.glUniform4f(
            compU.uCurveWhite,
            params.curveMasterWhite,
            params.curveRedWhite,
            params.curveGreenWhite,
            params.curveBlueWhite
        )

        GLES30.glUniform1f(compU.uGrainAmount, effGrainAmount)
        GLES30.glUniform1f(compU.uGrainSize, params.grainSize)
        GLES30.glUniform1f(compU.uGrainResolution, params.grainResolution)
        GLES30.glUniform1f(compU.uGrainShadows, params.grainShadows)
        GLES30.glUniform1f(compU.uGrainMidtones, params.grainMidtones)
        GLES30.glUniform1f(compU.uGrainHighlights, params.grainHighlights)
        GLES30.glUniform4f(
            compU.uPrintOptics,
            if (params.bypassGrain) 0f else params.emulsionTraces,
            params.gelOffset, params.mistScatter, params.pointIsolation
        )
        fun uploadBand(location: Int, band: com.example.SpectralBand) {
            GLES30.glUniform4f(location, band.source / 360f, band.target / 360f, band.width / 360f, band.amount)
        }
        // Two primary vectors per tool. Extra palette ranges and IR masks follow.
        for (tool in LabTool.entries) {
            val values = params.editorial.lab[tool]
            val primary = min(values.size, 8)
            // Vectors 14..19 hold the three palette slots and IR masks.
            val start = when (tool) {
                LabTool.GRADIENT -> 80
                LabTool.GLOW -> 88
                else -> tool.ordinal * 8
            }
            for (i in 0 until primary) compU.labValues[start + i] = values[i]
            if (tool == LabTool.PALETTE) {
                for (i in 19..21) compU.labValues[56 + i - 19] = values[i]
                for (i in 7..18) compU.labValues[64 + i - 7] = values[i]
            } else if (tool == LabTool.INFRARED) {
                for (i in 8..11) compU.labValues[76 + i - 8] = values[i]
            }
        }
        GLES30.glUniform4fv(compU.labLocation, compU.labValues.size / 4, compU.labValues, 0)
        compU.portraitData.fill(0f)
        params.editorial.portraitRegions.forEachIndexed { i, value -> compU.portraitData[i] = value }
        GLES30.glUniform4fv(compU.uPortraits, 4, compU.portraitData, 0)
        uploadBand(compU.uBandA, params.editorial.bandA)
        uploadBand(compU.uBandB, params.editorial.bandB)
        uploadBand(compU.uFluor, params.editorial.fluorescence)
        with(params.editorial.chemicalBath) {
            GLES30.glUniform4f(compU.uBath, crystals, 0f, erosion, scale)
        }
        GLES30.glUniform1f(compU.uGrainRoughness, params.grainRoughness)
        GLES30.glUniform1f(compU.uSeed, params.grainSeed)
            if (!hasModuleFallbackOverride) {
                lastCompositeUniformProgram = progComposite
                lastCompositeUniformKey = gradingUniformKey
                lastCompositeLutUniformId = activeLutKey
            } else {
                lastCompositeUniformKey = null
            }
        }
        if (superseded()) return false
        GLES30.glUniform2f(compU.uTileOrigin, tileX, tileY)
        GLES30.glUniform2f(compU.uResolution, imageWidth.toFloat(), imageHeight.toFloat())
        val swappedAxes = ((params.quarterTurns % 2) + 2) % 2 != 0
        val uprightW = if (swappedAxes) imageHeight.toFloat() else imageWidth.toFloat()
        val uprightH = if (swappedAxes) imageWidth.toFloat() else imageHeight.toFloat()
        val applyCrop = !params.isGeometryEditActive
        val cropSpanW = if (applyCrop) (params.cropRight - params.cropLeft).coerceIn(0.05f, 1.0f) else 1.0f
        val cropSpanH = if (applyCrop) (params.cropBottom - params.cropTop).coerceIn(0.05f, 1.0f) else 1.0f
        GLES30.glUniform2f(
            compU.uFrameResolution,
            max(1.0f, uprightW * cropSpanW),
            max(1.0f, uprightH * cropSpanH)
        )
        GLES30.glUniform1i(compU.uSplitEnabled, if (params.isSplitEnabled) 1 else 0)
        GLES30.glUniform1f(compU.uSplitPosition, params.splitPosition)
        GLES30.glUniform1i(compU.uDiagnosticMode, effDiagnosticMode)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        GLES30.glBindVertexArray(0)
        GLES30.glUseProgram(0)

        if (checkGlErrors) {
            val compError = drainGlErrors()
            if (compError != GLES30.GL_NO_ERROR) {
                Log.e(TAG, "Composite shader GL error ($compError)")
                return false
            }
        }
        return true
    }

    fun releaseGlResources() {
        warmedGeneration = -1
        lastFisheyeKey = null
        lastHalationKey = null
        lastBloomKey = null
        lastStarburstKey = null
        lastCompositeUniformProgram = 0
        lastCompositeUniformKey = null
        lastCompositeLutUniformId = null
        fboFisheye.release()
        fboHalationA.release()
        fboHalationB.release()
        fboBloomHalfA.release()
        fboBloomHalfB.release()
        fboBloomQuarterA.release()
        fboBloomQuarterB.release()
        fboBloomEighthA.release()
        fboBloomEighthB.release()
        fboStarSource.release()
        fboStarPing.release()
        fboStarPong.release()
        fboStarAcc.release()

        if (sourceTextureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(sourceTextureId), 0)
            sourceTextureId = 0
        }
        if (identityLutTextureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(identityLutTextureId), 0)
            identityLutTextureId = 0
        }
        if (customLutTextureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(customLutTextureId), 0)
            customLutTextureId = 0
        }
        activeCustomLut = null
        uploadedBitmapGenerationId = -1
        uploadedBitmap = null
        if (vboId != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
        if (vaoId != 0) {
            GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
            vaoId = 0
        }
        if (progPassthrough != 0) {
            GLES30.glDeleteProgram(progPassthrough)
            progPassthrough = 0
        }
        if (progSolidMatte != 0) {
            GLES30.glDeleteProgram(progSolidMatte)
            progSolidMatte = 0
        }
        if (progFrameOverlay != 0) {
            GLES30.glDeleteProgram(progFrameOverlay)
            progFrameOverlay = 0
        }
        uFrameOverlay = null
        if (progFisheyeOptics != 0) {
            GLES30.glDeleteProgram(progFisheyeOptics)
            progFisheyeOptics = 0
        }
        if (progHalationExtract != 0) {
            GLES30.glDeleteProgram(progHalationExtract)
            progHalationExtract = 0
        }
        if (progBloomExtract != 0) {
            GLES30.glDeleteProgram(progBloomExtract)
            progBloomExtract = 0
        }
        if (progSeparableBlur != 0) {
            GLES30.glDeleteProgram(progSeparableBlur)
            progSeparableBlur = 0
        }
        if (progStarburstExtract != 0) {
            GLES30.glDeleteProgram(progStarburstExtract)
            progStarburstExtract = 0
        }
        if (progStarburstStreak != 0) {
            GLES30.glDeleteProgram(progStarburstStreak)
            progStarburstStreak = 0
        }
        standardProgram?.let { GLES30.glDeleteProgram(it.id) }
        legacyProgram?.let { GLES30.glDeleteProgram(it.id) }
        standardProgram = null
        legacyProgram = null
        progComposite = 0
        uPassthrough = null
        uSolidMatte = null
        uFisheyeOptics = null
        uHalationExtract = null
        uBloomExtract = null
        uSeparableBlur = null
        uStarburstExtract = null
        uStarburstStreak = null
        uComposite = null
    }

    private fun drainGlErrors(): Int {
        var firstError = GLES30.GL_NO_ERROR
        var err = GLES30.glGetError()
        var remaining = 16
        while (err != GLES30.GL_NO_ERROR && remaining-- > 0) {
            if (firstError == GLES30.GL_NO_ERROR) {
                firstError = err
            }
            err = GLES30.glGetError()
        }
        return firstError
    }

    private fun bindTextureUnit(uniformLoc: Int, unit: Int, textureId: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        if (uniformLoc >= 0) {
            GLES30.glUniform1i(uniformLoc, unit)
        }
    }

    private fun bindTexture3dUnit(uniformLoc: Int, unit: Int, textureId: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, textureId)
        if (uniformLoc >= 0) {
            GLES30.glUniform1i(uniformLoc, unit)
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val cachedProgram = ShaderBinaryCache.tryLoadProgram(vertexSource, fragmentSource)
        if (cachedProgram != 0) {
            return cachedProgram
        }

        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        if (vs == 0) return 0
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        if (fs == 0) {
            GLES30.glDeleteShader(vs)
            return 0
        }
        val program = GLES30.glCreateProgram()
        if (program == 0) {
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)
            return 0
        }
        GLES30.glAttachShader(program, vs)
        GLES30.glAttachShader(program, fs)
        if (ShaderBinaryCache.supportsProgramBinary()) {
            GLES30.glProgramParameteri(
                program,
                GLES30.GL_PROGRAM_BINARY_RETRIEVABLE_HINT,
                GLES30.GL_TRUE
            )
        }
        GLES30.glLinkProgram(program)

        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            val info = GLES30.glGetProgramInfoLog(program)
            Log.e(TAG, "Program link error: $info")
            GLES30.glDeleteProgram(program)
            return 0
        }
        ShaderBinaryCache.saveProgram(program, vertexSource, fragmentSource)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        if (shader == 0) return 0
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES30.glGetShaderInfoLog(shader)
            Log.e(TAG, "Shader compile error ($type): $info")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}
