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
import android.os.Trace
import android.util.Log
import android.view.TextureView
import com.example.FortnoxParams
import java.util.concurrent.ConcurrentLinkedQueue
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
    private val eventQueue = ConcurrentLinkedQueue<Runnable>()

    private var renderThread: RenderThread? = null
    private var pendingSurfaceTexture: SurfaceTexture? = null
    private var surfaceWidth: Int = 1
    private var surfaceHeight: Int = 1
    private var surfaceAvailable: Boolean = false
    private var paused: Boolean = false
    private var renderRequested: Boolean = false
    private var sizeChanged: Boolean = false
    private var hasEglSurface: Boolean = false
    private var isShutDown: Boolean = false

    private var lastReportedGlHealthy: Boolean? = null
    private var lastSyncedBitmapRefHash: Int = 0
    private var lastSyncedBitmapGenId: Int = -1
    private var lastSyncedParams: FortnoxParams? = null
    private var lastSyncedCustomLutId: String? = null

    init {
        ShaderBinaryCache.init(context)
        isOpaque = false
        surfaceTextureListener = this
        renderer.onFrameRenderedListener = { ok ->
            if (lastReportedGlHealthy != ok) {
                lastReportedGlHealthy = ok
                mainHandler.post {
                    onGlAvailabilityChanged(ok)
                }
            }
        }
    }

    /**
     * Synchronizes bitmap, shader parameters, and optional custom 3D LUT into [FortnoxGlRenderer]
     * and requests at most one OpenGL frame ONLY when something actually changed.
     * Prevents Compose UI-only recompositions (tab switches, animations, dialogs) from stalling the GPU.
     */
    fun syncRenderState(bitmap: Bitmap?, params: FortnoxParams, customLut: Lut3dData? = null): Boolean {
        var needsRender = false
        if (bitmap != null && !bitmap.isRecycled) {
            val refHash = System.identityHashCode(bitmap)
            val genId = bitmap.generationId
            if (refHash != lastSyncedBitmapRefHash || genId != lastSyncedBitmapGenId) {
                lastSyncedBitmapRefHash = refHash
                lastSyncedBitmapGenId = genId
                renderer.setBitmap(bitmap)
                needsRender = true
            }
        }
        val lutId = customLut?.id
        if (lutId != lastSyncedCustomLutId) {
            lastSyncedCustomLutId = lutId
            renderer.setCustomLut(customLut)
            needsRender = true
        }
        if (lastSyncedParams != params) {
            lastSyncedParams = params
            renderer.updateParams(params)
            needsRender = true
        }
        if (needsRender) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                schedulePreviewFrame()
            } else {
                requestRender()
            }
        }
        return needsRender
    }

    fun setBitmap(bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        val refHash = System.identityHashCode(bitmap)
        val genId = bitmap.generationId
        if (refHash == lastSyncedBitmapRefHash && genId == lastSyncedBitmapGenId) return
        lastSyncedBitmapRefHash = refHash
        lastSyncedBitmapGenId = genId
        renderer.setBitmap(bitmap)
        requestRender()
    }

    fun updateParams(params: FortnoxParams) {
        if (lastSyncedParams == params) return
        lastSyncedParams = params
        renderer.updateParams(params)
        requestRender()
    }

    private var previewFrameScheduled = false

    private fun schedulePreviewFrame() {
        if (previewFrameScheduled) return
        previewFrameScheduled = true
        postOnAnimation {
            previewFrameScheduled = false
            requestRender()
        }
    }

    fun requestRender() {
        synchronized(lock) {
            if (isShutDown) return
            renderRequested = true
            lock.notifyAll()
        }
    }

    fun onResume() {
        synchronized(lock) {
            if (isShutDown) return
            paused = false
            renderRequested = true
            lock.notifyAll()
        }
    }

    fun onPause() {
        synchronized(lock) {
            paused = true
            lock.notifyAll()
        }
    }

    fun queueEvent(runnable: Runnable) {
        synchronized(lock) {
            if (isShutDown || renderThread == null) return
            eventQueue.add(runnable)
            lock.notifyAll()
        }
    }

    fun shutdown() {
        val threadToJoin: RenderThread?
        synchronized(lock) {
            isShutDown = true
            surfaceAvailable = false
            pendingSurfaceTexture = null
            threadToJoin = renderThread
            renderThread = null
            lock.notifyAll()
        }
        if (threadToJoin != null && Thread.currentThread() !== threadToJoin) {
            try {
                threadToJoin.join(500L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    override fun onDetachedFromWindow() {
        shutdown()
        super.onDetachedFromWindow()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown) return
            pendingSurfaceTexture = surface
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            surfaceAvailable = true
            sizeChanged = true
            renderRequested = true
            if (renderThread == null) {
                renderThread = RenderThread().also { it.start() }
            }
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (isShutDown) return
            pendingSurfaceTexture = surface
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            sizeChanged = true
            renderRequested = true
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        synchronized(lock) {
            surfaceAvailable = false
            pendingSurfaceTexture = null
            lock.notifyAll()
            val deadline = System.currentTimeMillis() + 450L
            while (hasEglSurface && !isShutDown && renderThread?.isAlive == true) {
                val remaining = deadline - System.currentTimeMillis()
                if (remaining <= 0L) break
                try {
                    lock.wait(remaining)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                }
            }
        }
        return true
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
            val drawableSize = IntArray(2)
            var recheckDrawableSize = false
            try {
                while (true) {
                    var currentSt: SurfaceTexture? = null
                    var w = 1
                    var h = 1
                    var doSizeChanged = false

                    synchronized(lock) {
                        while (true) {
                            while (true) {
                                val task = eventQueue.poll() ?: break
                                try {
                                    task.run()
                                } catch (t: Throwable) {
                                    Log.w(TAG, "Queued GL event error", t)
                                }
                            }

                            if (!surfaceAvailable && hasEglSurface) {
                                // Detach and destroy ONLY the window EGLSurface; keep EGLContext,
                                // compiled 500KB+ shader programs, textures, and FBO caches warm!
                                destroyEglSurfaceOnly()
                                hasEglSurface = false
                                lock.notifyAll()
                            }

                            if (isShutDown) {
                                return
                            }

                            val readyToDraw = surfaceAvailable &&
                                !paused &&
                                pendingSurfaceTexture != null &&
                                surfaceWidth > 0 &&
                                surfaceHeight > 0 &&
                                (renderRequested || sizeChanged || !hasEglSurface)

                            if (readyToDraw) {
                                currentSt = pendingSurfaceTexture
                                w = surfaceWidth
                                h = surfaceHeight
                                doSizeChanged = sizeChanged || !hasEglSurface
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

                    val surfaceTex = currentSt ?: continue
                    if (eglContext == EGL14.EGL_NO_CONTEXT) {
                        if (!initEglContext()) {
                            notifyGlHealthy(false)
                            return
                        }
                    }

                    if (eglSurface == EGL14.EGL_NO_SURFACE) {
                        if (!createEglSurface(surfaceTex)) {
                            notifyGlHealthy(false)
                            synchronized(lock) {
                                hasEglSurface = false
                                lock.notifyAll()
                            }
                            continue
                        }
                        synchronized(lock) {
                            hasEglSurface = true
                        }
                        if (!initializedProgramSurface) {
                            renderer.onSurfaceCreated(null, null)
                            initializedProgramSurface = true
                        }
                        doSizeChanged = true
                    }

                    if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                        val err = EGL14.eglGetError()
                        Log.w(TAG, "eglMakeCurrent failed: $err")
                        if (err == EGL14.EGL_CONTEXT_LOST) {
                            teardownAllEgl()
                            requestRender()
                        } else {
                            destroyEglSurfaceOnly()
                            synchronized(lock) { hasEglSurface = false }
                        }
                        continue
                    }

                    if (doSizeChanged || recheckDrawableSize) {
                        recheckDrawableSize = false
                        val sizeKnown =
                            EGL14.eglQuerySurface(eglDisplay, eglSurface, EGL14.EGL_WIDTH, drawableSize, 0) &&
                                EGL14.eglQuerySurface(eglDisplay, eglSurface, EGL14.EGL_HEIGHT, drawableSize, 1)
                        val drawableWidth = if (sizeKnown && drawableSize[0] > 0) drawableSize[0] else w
                        val drawableHeight = if (sizeKnown && drawableSize[1] > 0) drawableSize[1] else h
                        // A window surface can still report its previous buffer size until the next swap.
                        renderer.updatePreviewSize(w, h, drawableWidth, drawableHeight)
                        recheckDrawableSize = doSizeChanged && (drawableWidth != w || drawableHeight != h)
                    }

                    Trace.beginSection("Fortnox GL draw")
                    try {
                        renderer.onDrawFrame(null)
                    } finally {
                        Trace.endSection()
                    }

                    if (EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                        if (recheckDrawableSize) requestRender()
                    } else {
                        val swapErr = EGL14.eglGetError()
                        Log.w(TAG, "eglSwapBuffers failed: $swapErr")
                        if (swapErr == EGL14.EGL_CONTEXT_LOST) {
                            teardownAllEgl()
                            requestRender()
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Fatal error in FortnoxGlTextureView render thread", t)
                notifyGlHealthy(false)
            } finally {
                teardownAllEgl()
                synchronized(lock) {
                    hasEglSurface = false
                    lock.notifyAll()
                }
            }
        }

        private fun notifyGlHealthy(healthy: Boolean) {
            mainHandler.post {
                onGlAvailabilityChanged(healthy)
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
