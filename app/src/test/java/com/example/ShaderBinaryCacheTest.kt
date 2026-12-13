package com.example

import com.example.gl.ShaderBinaryCache
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class ShaderBinaryCacheTest {
    @Test fun nativeBufferRoundTripAndTruncatedHeader() {
        val dir = Files.createTempDirectory("shader-test").toFile()
        val file = File(dir, "shader.bin")
        try {
            val bytes = ByteArray(65537) { it.toByte() }
            val source = ByteBuffer.allocateDirect(bytes.size + 8)
            source.put(bytes)
            source.flip()
            ShaderBinaryCache.writeBinary(file, 42, source)
            val (format, result) = ShaderBinaryCache.readBinary(file)
            assertTrue(result.isDirect)
            assertEquals(42, format)
            assertArrayEquals(bytes, ByteArray(result.remaining()).also { result.get(it) })
            ShaderBinaryCache.writeBinary(file, 7, ByteBuffer.wrap(byteArrayOf(1)))
            assertEquals(7, ShaderBinaryCache.readBinary(file).first)
            assertEquals(1, dir.listFiles()!!.size)
            file.writeBytes(file.readBytes().copyOf(12))
            assertTrue(runCatching { ShaderBinaryCache.readBinary(file) }.isFailure)
        } finally {
            file.delete()
            dir.delete()
        }
    }
}
