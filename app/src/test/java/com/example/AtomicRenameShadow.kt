package com.example

import android.util.AtomicFile
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.*
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

// Android rename(2) replaces an existing target. Windows File.renameTo does not.
@Implements(AtomicFile::class)
class AtomicRenameShadow {
    companion object {
        @JvmStatic @Implementation
        fun rename(source: File, target: File) {
            Files.move(source.toPath(), target.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        }
    }
}
