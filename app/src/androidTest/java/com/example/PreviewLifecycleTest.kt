package com.example

import android.graphics.BitmapFactory
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.descendants
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gl.FortnoxGlTextureView
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Geometric preview delivery on an actual TextureView, independent of private catalog material. */
@RunWith(AndroidJUnit4::class)
class PreviewLifecycleTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun lastTransformWinsAcrossBurstsAndResume() {
        val source = InstrumentationRegistry.getInstrumentation().context.assets.open("frame.jpg").use {
            requireNotNull(BitmapFactory.decodeStream(it))
        }
        val vm = compose.runOnIdle {
            ViewModelProvider(compose.activity)[FortnoxViewModel::class.java].also {
                it.setDecodedPlate(source, "frame.jpg")
            }
        }
        fun view() = (compose.activity.window.decorView as ViewGroup).descendants
            .filterIsInstance<FortnoxGlTextureView>().single()
        fun timestamp() = compose.runOnUiThread { view().surfaceTexture?.timestamp ?: 0L }
        fun read() = compose.runOnUiThread {
            val image = requireNotNull(view().getBitmap(160, 160))
            IntArray(160 * 160).also {
                image.getPixels(it, 0, 160, 0, 0, 160, 160)
                image.recycle()
            }
        }
        fun diff(a: IntArray, b: IntArray) = a.indices.count { a[it] != b[it] }
        fun await(previous: Long, expected: IntArray? = null): IntArray {
            var pixels = intArrayOf()
            var last = previous
            compose.waitUntil(60000) {
                val stamp = timestamp()
                if (stamp == 0L || stamp == last) false else {
                    last = stamp
                    pixels = read()
                    pixels.toSet().size > 500 && (expected == null || diff(pixels, expected) < 20)
                }
            }
            return pixels
        }
        compose.waitForIdle()
        val normal = await(0L)
        val first = timestamp()
        compose.runOnUiThread { vm.toggleFlipHorizontal() }
        val flipped = await(first)
        assertTrue(diff(normal, flipped) > 500)
        val baseline = Debug.getPss()
        val times = LongArray(24)
        for (i in times.indices) {
            val before = timestamp()
            val start = SystemClock.elapsedRealtime()
            compose.runOnUiThread { repeat(5) { vm.toggleFlipHorizontal() } }
            await(before, if (i % 2 == 0) normal else flipped)
            times[i] = SystemClock.elapsedRealtime() - start
        }
        val beforePause = timestamp()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        await(beforePause, flipped)
        times.sort()
        Log.i("FortnoxBench", "120 flips, burst-to-readback p95=${times[22]}ms PSS KiB=$baseline->${Debug.getPss()}")
    }
}
