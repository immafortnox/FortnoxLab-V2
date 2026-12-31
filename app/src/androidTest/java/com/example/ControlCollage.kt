package com.example

import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

// The release job can provision the approved image inside the test APK only.
// Local device runs may still supply it with adb run-as in the debug cache.
internal fun controlCollage(cache: File): File {
    val target = File(cache, "control-collage.jpg")
    val assets = InstrumentationRegistry.getInstrumentation().context.assets
    if (assets.list("")?.contains(target.name) == true) {
        assets.open(target.name).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
    return target
}
