package com.example.gl

import android.content.Context
import android.opengl.GLES30
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Persistent OpenGL ES 3.0 Program Binary disk cache (`glGetProgramBinary` / `glProgramBinary`).
 *
 * Eliminates repeated 500KB+ uber-shader GLSL compilation stalls on app relaunch,
 * Photo Picker return, and every full-resolution offscreen export.
 *
 * Cache keys incorporate the exact vertex + fragment shader sources AND GPU driver fingerprint
 * (`GL_VENDOR`, `GL_RENDERER`, `GL_VERSION`), automatically invalidating on driver updates or shader edits.
 */
object ShaderBinaryCache {

    private const val TAG = "ShaderBinaryCache"
    private const val CACHE_DIR_NAME = "fortnox_gl_prog_bin_v1"
    private const val CACHE_MAGIC = 0x464E4C42 // "FNLB"
    private const val MAX_CACHE_FILES = 36
    private const val HEADER_BYTES = 12
    private const val MAX_BINARY_BYTES = 32 * 1024 * 1024

    @Volatile
    private var cacheDir: File? = null

    fun init(context: Context) {
        if (cacheDir != null) return
        // A missing or inaccessible cache should never prevent rendering.
        cacheDir = runCatching { File(context.applicationContext.cacheDir, CACHE_DIR_NAME) }.getOrNull()
    }

    // Keep the existing big-endian header. Transfer the payload directly to/from
    // the native GL buffer without a second binary-sized allocation on the heap.
    internal fun readBinary(file: File): Pair<Int, ByteBuffer> = file.inputStream().use { stream ->
        val channel = stream.channel
        fun readFully(buffer: ByteBuffer) {
            while (buffer.hasRemaining()) check(channel.read(buffer) > 0)
            buffer.flip()
        }
        val header = ByteBuffer.allocate(HEADER_BYTES)
        readFully(header)
        require(header.int == CACHE_MAGIC)
        val format = header.int
        val length = header.int
        require(length in 1..MAX_BINARY_BYTES && channel.size() == HEADER_BYTES + length.toLong())
        val payload = ByteBuffer.allocateDirect(length).order(ByteOrder.nativeOrder())
        readFully(payload)
        format to payload
    }

    internal fun writeBinary(file: File, format: Int, payload: ByteBuffer) {
        require(payload.remaining() in 1..MAX_BINARY_BYTES)
        val header = ByteBuffer.allocate(HEADER_BYTES)
        header.putInt(CACHE_MAGIC).putInt(format).putInt(payload.remaining())
        header.flip()
        // Preview and export may compile the same shader concurrently.
        val temp = File.createTempFile("gl_", ".tmp", file.parentFile)
        try {
            temp.outputStream().use { stream ->
                val channel = stream.channel
                while (header.hasRemaining()) check(channel.write(header) > 0)
                while (payload.hasRemaining()) check(channel.write(payload) > 0)
            }
            if (!temp.renameTo(file)) {
                // Android's same-directory rename replaces atomically on every
                // supported SDK. Never remove a valid cache entry on I/O failure.
                check(File.separator == "\\" && file.isFile)
                // Windows File.renameTo cannot replace a target in JVM tests.
                val old = File(temp.path + ".old")
                check(file.renameTo(old))
                try {
                    check(temp.renameTo(file))
                } finally {
                    if (file.exists()) old.delete() else check(old.renameTo(file))
                }
            }
        } finally {
            temp.delete()
        }
    }

    fun supportsProgramBinary(): Boolean {
        val count = IntArray(1)
        GLES30.glGetIntegerv(GLES30.GL_NUM_PROGRAM_BINARY_FORMATS, count, 0)
        return count[0] > 0
    }

    /**
     * Attempts to load and link a previously compiled GL program binary from disk.
     * Returns a valid linked GL program handle, or 0 on cache miss / driver rejection.
     */
    fun tryLoadProgram(vertexSource: String, fragmentSource: String): Int {
        val dir = cacheDir ?: return 0
        if (!supportsProgramBinary()) return 0

        val file = File(dir, "${computeCacheKey(vertexSource, fragmentSource)}.bin")
        if (!file.isFile || file.length() <= HEADER_BYTES) return 0

        val program = GLES30.glCreateProgram()
        if (program == 0) return 0

        return try {
            val (format, buffer) = readBinary(file)
            drainErrors()
            GLES30.glProgramBinary(program, format, buffer, buffer.remaining())

            val linkStatus = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
            val glErr = drainErrors()

            if (linkStatus[0] == GLES30.GL_TRUE && glErr == GLES30.GL_NO_ERROR) {
                file.setLastModified(System.currentTimeMillis())
                program
            } else {
                file.delete()
                GLES30.glDeleteProgram(program)
                0
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Binary cache load failed; falling back to GLSL compile", t)
            runCatching { file.delete() }
            GLES30.glDeleteProgram(program)
            0
        }
    }

    /**
     * Extracts and persists a linked GL program binary to disk if supported by the GPU driver.
     */
    fun saveProgram(program: Int, vertexSource: String, fragmentSource: String) {
        val dir = cacheDir ?: return
        if (program == 0 || !supportsProgramBinary()) return

        try {
            val lengthArr = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_PROGRAM_BINARY_LENGTH, lengthArr, 0)
            val binaryLen = lengthArr[0]
            if (binaryLen <= 0 || binaryLen > MAX_BINARY_BYTES) return

            val actualLen = IntArray(1)
            val formatArr = IntArray(1)
            val buffer = ByteBuffer.allocateDirect(binaryLen).order(ByteOrder.nativeOrder())

            drainErrors()
            GLES30.glGetProgramBinary(program, binaryLen, actualLen, 0, formatArr, 0, buffer)
            if (drainErrors() != GLES30.GL_NO_ERROR || actualLen[0] <= 0) return

            buffer.position(0)
            buffer.limit(actualLen[0])
            if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) return
            val key = computeCacheKey(vertexSource, fragmentSource)
            writeBinary(File(dir, "$key.bin"), formatArr[0], buffer)
            pruneOldEntries(dir)
        } catch (t: Throwable) {
            Log.w(TAG, "Binary cache save skipped", t)
        }
    }

    private fun computeCacheKey(vertexSource: String, fragmentSource: String): String {
        val vendor = GLES30.glGetString(GLES30.GL_VENDOR) ?: ""
        val renderer = GLES30.glGetString(GLES30.GL_RENDERER) ?: ""
        val version = GLES30.glGetString(GLES30.GL_VERSION) ?: ""
        val md = MessageDigest.getInstance("SHA-256")
        md.update(vendor.toByteArray(Charsets.UTF_8))
        md.update(0)
        md.update(renderer.toByteArray(Charsets.UTF_8))
        md.update(0)
        md.update(version.toByteArray(Charsets.UTF_8))
        md.update(0)
        md.update(vertexSource.toByteArray(Charsets.UTF_8))
        md.update(0)
        md.update(fragmentSource.toByteArray(Charsets.UTF_8))
        val digest = md.digest()
        val sb = StringBuilder(32)
        for (i in 0 until 16) {
            val v = digest[i].toInt() and 0xFF
            if (v < 16) sb.append('0')
            sb.append(v.toString(16))
        }
        return sb.toString()
    }

    private fun pruneOldEntries(dir: File) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".bin") } ?: return
        if (files.size <= MAX_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    private fun drainErrors(): Int {
        var first = GLES30.GL_NO_ERROR
        var err = GLES30.glGetError()
        // A lost context can keep reporting an error until EGL recreates it.
        var remaining = 16
        while (err != GLES30.GL_NO_ERROR && remaining-- > 0) {
            if (first == GLES30.GL_NO_ERROR) first = err
            err = GLES30.glGetError()
        }
        return first
    }
}
