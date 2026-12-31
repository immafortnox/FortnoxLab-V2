package com.example.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.TextureView
import com.example.FortnoxParams
import kotlin.math.max

// Reserve only the latest revision. The single GL consumer owns the surface
// until it processes the retirement queue, including during a slow swap.
internal inline fun presentIfCurrent(lock: Any, current: () -> Boolean, reserve: () -> Boolean): Boolean? =
    synchronized(lock) { if (current()) reserve() else null }

internal inline fun swapCurrent(lock: Any, current: () -> Boolean, drawn: Boolean, swap: () -> Boolean): Boolean? {
    val ready = presentIfCurrent(lock, current) { drawn } ?: return null
    return ready && swap()
}

// Access under the view lock. A failed swap is not a displayed preview.
// Retry a transient failure once per request, including failures during EGL setup.
internal class PreviewDelivery {
    private var retried: FortnoxGlRenderer.PreviewFrame? = null
    var failed = false
        private set

    fun retry(frame: FortnoxGlRenderer.PreviewFrame): Boolean {
        failed = retried === frame
        retried = frame
        return !failed
    }

    fun reset() {
        retried = null
        failed = false
    }
}

/**
 * Hardware-accelerated OpenGL ES 3.0 viewport built on [TextureView] + [EGL14].
 *
 * Unlike [android.opengl.GLSurfaceView], [TextureView] renders directly inside Compose/HWUI
 * RenderNodes, eliminating hole-punching occlusion bugs under rounded clips and backgrounds
 * and surviving Photo Picker (`PickVisualMedia`) surface destruction without blanking.
 */
class FortnoxGlTextureView(
    context: Context,
    private val renderer: FortnoxGlRenderer,
    private val onGlAvailabilityChanged: (glHealthy: Boolean) -> Unit = {}
) : TextureView(context), TextureView.SurfaceTextureListener {

    companion object {
        private const val TAG = "FortnoxGlTextureView"
        private const val EGL_OPENGL_ES3_BIT_KHR = 0x0040
    }

    // Optional on-device timing probe. No frame references are retained by the view.
    @Volatile internal var timing: ((String, Float, Long) -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Object()
    private val retiredSurfaces = ArrayDeque<SurfaceTexture>()

    private var renderThread: RenderThread? = null
    private var pendingSurfaceTexture: SurfaceTexture? = null
    private var surfaceWidth: Int = 1
    private var surfaceHeight: Int = 1
    private var previewWidth: Int = 1
    private var previewHeight: Int = 1
    private var surfaceAvailable: Boolean = false
    private var paused: Boolean = false
    private val delivery = PreviewDelivery()
    private var renderRequested: Boolean = false
    // Keep only one buffer ahead of HWUI. An occluded TextureView can miss
    // its callback, so the GL consumer always has a bounded fallback.
    private var latchDeadline = 0L
    private var galleryVisible = false
    private var warmAfter = 0L

    // Delay speculative work only. Requests and surface retirement always wake the consumer.
    internal fun setGalleryVisible(visible: Boolean) {
        synchronized(lock) {
            if (galleryVisible == visible) return
            galleryVisible = visible
            if (!visible) warmAfter = android.os.SystemClock.uptimeMillis() + 750L
            lock.notifyAll()
        }
    }
    private var revision = 0L
    private var isShutDown: Boolean = false

    private var lastReportedGlHealthy: Boolean? = null

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    // Update the delivered state only on the UI thread. A newer selection or
    // window can invalidate a queued success just as easily as a queued error.
    private fun reportHealth(ok: Boolean, surface: SurfaceTexture, frame: FortnoxGlRenderer.PreviewFrame, request: Long) {
        if (lastReportedGlHealthy == ok) return
        mainHandler.post {
            synchronized(lock) {
                if (request != revision || isShutDown || paused || pendingSurfaceTexture !== surface ||
                    !renderer.isCurrent(frame) || lastReportedGlHealthy == ok) return@post
                lastReportedGlHealthy = ok
            }
            onGlAvailabilityChanged(ok)
        }
    }

    fun retryPreview() {
        synchronized(lock) {
            if (isShutDown) return
            delivery.reset()
            scheduleLocked()
        }
    }

    /**
     * Synchronizes bitmap, shader parameters, and optional custom 3D LUT into [FortnoxGlRenderer]
     * and requests at most one OpenGL frame ONLY when something actually changed.
     * Prevents Compose UI-only recompositions (tab switches, animations, dialogs) from stalling the GPU.
     */
    fun syncRenderState(bitmap: Bitmap?, params: FortnoxParams, customLut: Lut3dData? = null): Boolean {
        val begin = System.nanoTime()
        synchronized(lock) {
            if (isShutDown || bitmap?.isRecycled == true) return false
            if (!renderer.submitPreview(bitmap, params, customLut)) return false
            delivery.reset()
            scheduleLocked()
            timing?.invoke("sync", params.filterIntensity, System.nanoTime() - begin)
            return true
        }
    }

    private fun startIfNeeded() {
        if (!isShutDown && !paused && surfaceAvailable && renderThread == null) {
            renderThread = RenderThread().also { it.start() }
        }
    }

    private fun scheduleLocked() {
        revision++
        renderRequested = true
        startIfNeeded()
        lock.notifyAll()
    }

    fun setPreviewSize(width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown || (previewWidth == width && previewHeight == height)) return
            previewWidth = width
            previewHeight = height
            scheduleLocked()
        }
    }

    fun onResume() {
        synchronized(lock) {
            if (isShutDown) return
            paused = false
            delivery.reset()
            scheduleLocked()
        }
    }

    fun onPause() {
        synchronized(lock) {
            paused = true
            lock.notifyAll()
        }
    }

    // A temporary detach only retires the EGL window. AndroidView.onRelease
    // owns permanent shutdown, including when the window has already detached.
    fun shutdown() {
        synchronized(lock) {
            isShutDown = true
            surfaceAvailable = false
            pendingSurfaceTexture = null
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown) return
            pendingSurfaceTexture = surface
            latchDeadline = 0L
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            surfaceAvailable = true
            delivery.reset()
            scheduleLocked()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown || pendingSurfaceTexture !== surface) return
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            scheduleLocked()
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        synchronized(lock) {
            if (pendingSurfaceTexture === surface) {
                surfaceAvailable = false
                pendingSurfaceTexture = null
            }
            // Transfer ownership until the GL thread has unbound the old window.
            if (renderThread == null) return true
            retiredSurfaces.addLast(surface)
            lock.notifyAll()
            return false
        }
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        synchronized(lock) {
            if (pendingSurfaceTexture === surface) {
                latchDeadline = 0L
                lock.notifyAll()
            }
        }
    }

    private inner class RenderThread : Thread("FortnoxGlThread") {
        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglConfig: EGLConfig? = null
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        private var initializedProgramSurface = false

        override fun run() {

            try {
                ShaderBinaryCache.init(context)
                while (true) {
                    var currentSt: SurfaceTexture? = null
                    var w = 1
                    var h = 1
                    var visibleWidth = 1
                    var visibleHeight = 1
                    var request = 0L
                    var selected: FortnoxGlRenderer.PreviewFrame? = null

                    var retired: SurfaceTexture? = null
                    synchronized(lock) {
                        while (true) {
                            if (isShutDown) return
                            if (retiredSurfaces.isNotEmpty()) {
                                retired = retiredSurfaces.removeFirst()
                                break
                            }
                            if (surfaceAvailable && !paused && pendingSurfaceTexture != null &&
                                renderRequested
                            ) {
                                val remaining = latchDeadline - android.os.SystemClock.uptimeMillis()
                                if (remaining > 0) {
                                    try {
                                        lock.wait(remaining)
                                    } catch (_: InterruptedException) {
                                        return
                                    }
                                    continue
                                }
                                currentSt = pendingSurfaceTexture
                                w = surfaceWidth
                                h = surfaceHeight
                                visibleWidth = previewWidth.coerceIn(1, w)
                                visibleHeight = previewHeight.coerceIn(1, h)
                                request = revision
                                selected = renderer.latestPreview()
                                renderRequested = false
                                break
                            }
                            try {
                                lock.wait()
                            } catch (_: InterruptedException) {
                                return
                            }
                        }
                    }

                    if (retired != null) {
                        try {
                            destroyEglSurfaceOnly()
                        } finally {
                            retired.release()
                        }
                        continue
                    }
                    val surfaceTex = currentSt ?: continue
                    val frame = selected ?: continue
                    val success = try {
                        if (!prepareWindow(surfaceTex)) {
                            false
                        } else {
                            if (!canPresent(surfaceTex, frame, request)) continue
                            renderer.setPreviewViewport(
                                visibleWidth, visibleHeight,
                                (w - visibleWidth) / 2, (h - visibleHeight + 1) / 2
                            )
                            val begin = System.nanoTime()
                            val drawn = renderer.drawPreview(frame)
                            timing?.invoke("draw", frame.params.filterIntensity, System.nanoTime() - begin)
                            swapCurrent(lock, {
                                val valid = canPresentLocked(surfaceTex, frame, request)
                                if (valid && drawn) latchDeadline = android.os.SystemClock.uptimeMillis() + 34L
                                valid
                            }, drawn) {
                                val start = System.nanoTime()
                                EGL14.eglSwapBuffers(eglDisplay, eglSurface).also {
                                    if (it) timing?.invoke("swap", frame.params.filterIntensity, System.nanoTime() - start)
                                }
                            } ?: continue
                        }
                    } catch (e: OutOfMemoryError) {
                        Log.e(TAG, "Insufficient memory for preview")
                        false
                    } catch (e: RuntimeException) {
                        Log.e(TAG, "Preview frame failed", e)
                        false
                    }
                    if (!success) {
                        Log.w(TAG, "Preview delivery failed, EGL error ${EGL14.eglGetError()}")
                        teardownAllEgl()
                    }
                    synchronized(lock) {
                        if (canPresentLocked(surfaceTex, frame, request)) {
                            if (success) {
                                delivery.reset()
                                reportHealth(true, surfaceTex, frame, request)
                            } else if (delivery.retry(frame)) {
                                scheduleLocked()
                            } else {
                                reportHealth(false, surfaceTex, frame, request)
                            }
                        }
                    }
                    if (success && frame.bitmap != null && awaitWarmWindow(surfaceTex, frame, request)) {
                        renderer.warmPreview(frame)
                    }
                }
            } finally {
                try {
                    teardownAllEgl()
                } finally {
                    val remaining = synchronized(lock) {
                        renderThread = null
                        // A request may have arrived while a failed worker was exiting.
                        if (renderRequested) startIfNeeded()
                        retiredSurfaces.toList().also { retiredSurfaces.clear() }
                    }
                    remaining.forEach { it.release() }
                }
            }
        }

        private fun awaitWarmWindow(
            surface: SurfaceTexture, frame: FortnoxGlRenderer.PreviewFrame, request: Long
        ): Boolean = synchronized(lock) {
            while (canPresentLocked(surface, frame, request) && retiredSurfaces.isEmpty()) {
                val remaining = warmAfter - android.os.SystemClock.uptimeMillis()
                if (!galleryVisible && remaining <= 0L) return@synchronized true
                try {
                    lock.wait(if (galleryVisible) 0L else remaining)
                } catch (_: InterruptedException) {
                    return@synchronized false
                }
            }
            false
        }

        private fun canPresent(surface: SurfaceTexture, frame: FortnoxGlRenderer.PreviewFrame, request: Long) =
            synchronized(lock) { canPresentLocked(surface, frame, request) }

        private fun canPresentLocked(surface: SurfaceTexture, frame: FortnoxGlRenderer.PreviewFrame, request: Long) =
            revision == request && !isShutDown && !paused && pendingSurfaceTexture === surface &&
                renderer.isCurrent(frame) && (frame.bitmap == null ||
                (!frame.bitmap.isRecycled && frame.bitmap.generationId == frame.generation))

        private fun prepareWindow(surface: SurfaceTexture): Boolean {
            if (eglContext == EGL14.EGL_NO_CONTEXT && !initEglContext()) return false
            if (eglSurface == EGL14.EGL_NO_SURFACE && !createEglSurface(surface)) return false
            if (!initializedProgramSurface) {
                renderer.onSurfaceCreated(null, null)
                initializedProgramSurface = true
            }
            return true
        }

        private fun initEglContext(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            val attribsEs3 = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT or EGL_OPENGL_ES3_BIT_KHR,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_NONE
            )
            val attribsEs2 = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_NONE
            )
            val chosen =
                (EGL14.eglChooseConfig(eglDisplay, attribsEs3, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) ||
                    (EGL14.eglChooseConfig(eglDisplay, attribsEs2, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0)
            if (!chosen) return false

            eglConfig = configs[0] ?: return false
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
            return eglContext != EGL14.EGL_NO_CONTEXT
        }

        private fun createEglSurface(surfaceTexture: SurfaceTexture): Boolean {
            val cfg = eglConfig ?: return false
            if (eglDisplay == EGL14.EGL_NO_DISPLAY || eglContext == EGL14.EGL_NO_CONTEXT) return false
            val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, cfg, surfaceTexture, surfaceAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false
            val madeCurrent = EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
            if (madeCurrent) {
                // Pace frame commits to display vsync so rapid drags stay smooth without GPU queue pileup
                EGL14.eglSwapInterval(eglDisplay, 1)
            }
            return madeCurrent
        }

        private fun destroyEglSurfaceOnly() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(
                    eglDisplay,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT
                )
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    eglSurface = EGL14.EGL_NO_SURFACE
                }
            }
        }

        private fun destroyEglSurfaceAndGlResources() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                if (eglSurface != EGL14.EGL_NO_SURFACE && eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
                    if (initializedProgramSurface) {
                        try {
                            renderer.releaseGlResources()
                        } catch (_: Throwable) {
                        }
                        initializedProgramSurface = false
                    }
                } else {
                    initializedProgramSurface = false
                }
                EGL14.eglMakeCurrent(
                    eglDisplay,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT
                )
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    eglSurface = EGL14.EGL_NO_SURFACE
                }
            }
        }

        private fun teardownAllEgl() {
            destroyEglSurfaceAndGlResources()
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                    eglContext = EGL14.EGL_NO_CONTEXT
                }
                EGL14.eglTerminate(eglDisplay)
                eglDisplay = EGL14.EGL_NO_DISPLAY
            }
            eglConfig = null
            initializedProgramSurface = false
        }
    }
}
