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
    private var renderRequested: Boolean = false
    private var sizeChanged: Boolean = false
    private var isShutDown: Boolean = false

    private var lastReportedGlHealthy: Boolean? = null

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    private fun reportHealth(ok: Boolean) {
        if (lastReportedGlHealthy == ok) return
        lastReportedGlHealthy = ok
        mainHandler.post { if (!isShutDown) onGlAvailabilityChanged(ok) }
    }

    /**
     * Synchronizes bitmap, shader parameters, and optional custom 3D LUT into [FortnoxGlRenderer]
     * and requests at most one OpenGL frame ONLY when something actually changed.
     * Prevents Compose UI-only recompositions (tab switches, animations, dialogs) from stalling the GPU.
     */
    fun syncRenderState(bitmap: Bitmap?, params: FortnoxParams, customLut: Lut3dData? = null): Boolean {
        synchronized(lock) {
            if (isShutDown || bitmap?.isRecycled == true) return false
            if (!renderer.submitPreview(bitmap, params, customLut)) return false
            scheduleLocked()
            return true
        }
    }

    private fun startIfNeeded() {
        if (!isShutDown && !paused && surfaceAvailable && renderThread == null) {
            renderThread = RenderThread().also { it.start() }
        }
    }

    private fun scheduleLocked() {
        renderRequested = true
        startIfNeeded()
        lock.notifyAll()
    }

    private fun requestRender() = synchronized(lock) {
        if (!isShutDown) scheduleLocked()
    }

    fun setPreviewSize(width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown || (previewWidth == width && previewHeight == height)) return
            previewWidth = width
            previewHeight = height
            sizeChanged = true
            scheduleLocked()
        }
    }

    fun onResume() {
        synchronized(lock) {
            if (isShutDown) return
            paused = false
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
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            surfaceAvailable = true
            sizeChanged = true
            scheduleLocked()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown || pendingSurfaceTexture !== surface) return
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            sizeChanged = true
            scheduleLocked()
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        synchronized(lock) {
            if (pendingSurfaceTexture === surface) {
                surfaceAvailable = false
                pendingSurfaceTexture = null
            }
            // Transfer ownership until the GL thread has unbound the old window. Never
            // block the UI waiting for a shader compilation or a vsync-limited swap.
            if (renderThread == null) return true
            retiredSurfaces.addLast(surface)
            lock.notifyAll()
            return false
        }
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        // Rendered frame committed to HWUI layer
    }

    private inner class RenderThread : Thread("FortnoxGlThread") {
        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglConfig: EGLConfig? = null
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        private var initializedProgramSurface = false

        override fun run() {
            var retrying = false
            var failedFrame: FortnoxGlRenderer.PreviewFrame? = null
            try {
                ShaderBinaryCache.init(context)
                while (true) {
                    var currentSt: SurfaceTexture? = null
                    var w = 1
                    var h = 1
                    var visibleWidth = 1
                    var visibleHeight = 1
                    var doSizeChanged = false

                    var retired: SurfaceTexture? = null
                    synchronized(lock) {
                        while (true) {
                            if (isShutDown) return
                            if (retiredSurfaces.isNotEmpty()) {
                                retired = retiredSurfaces.removeFirst()
                                break
                            }
                            if (surfaceAvailable && !paused && pendingSurfaceTexture != null &&
                                (renderRequested || sizeChanged)
                            ) {
                                currentSt = pendingSurfaceTexture
                                w = surfaceWidth
                                h = surfaceHeight
                                visibleWidth = previewWidth.coerceIn(1, w)
                                visibleHeight = previewHeight.coerceIn(1, h)
                                doSizeChanged = sizeChanged
                                renderRequested = false
                                sizeChanged = false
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
                    if (eglContext == EGL14.EGL_NO_CONTEXT) {
                        if (!initEglContext()) {
                            reportHealth(false)
                            return
                        }
                    }

                    if (eglSurface == EGL14.EGL_NO_SURFACE) {
                        if (!createEglSurface(surfaceTex)) {
                            destroyEglSurfaceOnly()
                            reportHealth(false)
                            // Wait for a fresh render request instead of spinning on a bad window.
                            continue
                        }
                        if (!initializedProgramSurface) {
                            renderer.onSurfaceCreated(null, null)
                            initializedProgramSurface = true
                        }
                        doSizeChanged = true
                    }

                    // createEglSurface binds this context on this dedicated thread.
                    if (doSizeChanged) {
                        renderer.setPreviewViewport(
                            width = visibleWidth,
                            height = visibleHeight,
                            x = (w - visibleWidth) / 2,
                            y = (h - visibleHeight + 1) / 2
                        )
                    }

                    // Coalesce selections made during EGL setup. Never hold the UI
                    // lock while drawing or waiting for the display at swap.
                    val frame = synchronized(lock) {
                        if (!paused && pendingSurfaceTexture === surfaceTex) {
                            renderRequested = false
                            renderer.latestPreview()
                        } else null
                    } ?: continue
                    val rendered = renderer.drawPreview(frame)
                    val present = synchronized(lock) {
                        !isShutDown && !paused && pendingSurfaceTexture === surfaceTex &&
                            renderer.isCurrent(frame)
                    }
                    if (!present) continue

                    if (!rendered && failedFrame !== frame) {
                        // Rebuild a lost context once. Never loop on an unsupported driver.
                        failedFrame = frame
                        teardownAllEgl()
                        requestRender()
                        continue
                    }
                    failedFrame = null
                    if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                        val swapErr = EGL14.eglGetError()
                        Log.w(TAG, "eglSwapBuffers failed: $swapErr")
                        reportHealth(false)
                        if (swapErr == EGL14.EGL_CONTEXT_LOST) {
                            teardownAllEgl()
                        } else {
                            destroyEglSurfaceOnly()
                        }
                        // One retry per failed frame. A persistent EGL failure must sleep.
                        if (!retrying) requestRender()
                        retrying = true
                    } else {
                        if (renderer.isCurrent(frame)) reportHealth(rendered)
                        retrying = false
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Fatal error in FortnoxGlTextureView render thread", t)
                reportHealth(false)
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
