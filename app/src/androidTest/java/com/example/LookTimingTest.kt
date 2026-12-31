package com.example

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.FrameMetrics
import android.view.ViewGroup
import android.view.Window
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.view.descendants
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gl.FortnoxGlTextureView
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ConcurrentHashMap
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LookTimingTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Workload only. Color comparisons belong to the private control suite.
    @Test fun rapidRequestsReachSwapInBothModes() {
        val plate = InstrumentationRegistry.getInstrumentation().context.assets.open("frame.jpg").use {
            requireNotNull(BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 }))
        }
        val vm = compose.runOnIdle {
            ViewModelProvider(compose.activity)[FortnoxViewModel::class.java].also {
                it.setDecodedPlate(plate, "timing.jpg")
                it.selectPresetCategory(PresetCategory.ALL)
            }
        }
        compose.onNodeWithTag("tab_filters").performClick()
        val window = compose.activity.window
        val view = compose.runOnIdle {
            (window.decorView as ViewGroup).descendants.filterIsInstance<FortnoxGlTextureView>().single()
        }
        val looks = vm.visiblePresetsFor().filter { it.id != "bypass_raw" && !it.isUserRecipe }.take(2)
        val starts = ConcurrentHashMap<Float, Long>()
        val samples = ConcurrentLinkedQueue<Pair<String, Long>>()
        val swaps = java.util.concurrent.LinkedBlockingQueue<Float>()
        val frames = ConcurrentLinkedQueue<Long>()
        val listener = Window.OnFrameMetricsAvailableListener { _, frame, _ ->
            frames.add(frame.getMetric(FrameMetrics.TOTAL_DURATION))
        }
        view.timing = { stage, value, elapsed ->
            starts[value]?.let { start ->
                samples.add(stage to elapsed)
                if (stage == "sync") samples.add("toSync" to System.nanoTime() - start)
                if (stage == "swap") {
                    samples.add("total" to System.nanoTime() - start)
                    swaps.offer(value)
                }
            }
        }
        fun request(i: Int): Float {
            val strength = .25f + i * .006f
            compose.runOnUiThread {
                val start = System.nanoTime()
                starts[strength] = start
                vm.applyFilterOrPreset(looks[i % 2])
                samples.add("apply" to System.nanoTime() - start)
                vm.updateFilterIntensity(strength)
            }
            return strength
        }
        fun await(value: Float) {
            compose.waitUntil(timeoutMillis = 120000) { swaps.contains(value) }
            samples.add("settle" to System.nanoTime() - starts.getValue(value))
        }
        val metrics = android.os.HandlerThread("LookMetrics").apply { start() }
        var attached = false
        try {
            await(request(0))
            Log.i("LookTiming", "firstMs=" + samples.last().second / 1e6)
            starts.clear()
            // Subscribe after the cold GL draw and receive callbacks off the busy UI thread.
            compose.runOnUiThread {
                window.addOnFrameMetricsAvailableListener(listener, Handler(metrics.looper))
                attached = true
            }
            // Swapping an unchanged texture does not guarantee a new HWUI
            // window frame. Exercise both the Compose slider and the preview
            // before collecting the timed requests. Keep warm-up values distinct.
            var nextDraw = 0L
            var warmStrength = .245f
            compose.waitUntil(10000) {
                val now = android.os.SystemClock.uptimeMillis()
                if (frames.isEmpty() && now >= nextDraw) {
                    nextDraw = now + 100
                    compose.runOnUiThread { vm.updateFilterIntensity(warmStrength) }
                    warmStrength = if (warmStrength == .245f) .255f else .245f
                }
                frames.isNotEmpty()
            }
            compose.runOnUiThread { vm.updateFilterIntensity(.25f) }
            compose.waitForIdle()
            samples.clear()
            frames.clear()
            for (mode in FilterApplyMode.entries) {
                compose.runOnUiThread { vm.setFilterApplyMode(mode) }
                repeat(5) { burst ->
                    repeat(10) { step ->
                        val value = request(1 + mode.ordinal * 50 + burst * 10 + step)
                        if (step == 9) await(value) else {
                            compose.mainClock.advanceTimeByFrame()
                            Thread.sleep(40)
                        }
                    }
                    check(vm.uiState.value.filterApplyMode == mode)
                    check(vm.uiState.value.activeFilterId == looks[0].id)
                }
            }
            compose.waitForIdle()
            val stats = samples.groupBy({ it.first }, { it.second }).mapValues { (_, v) ->
                val sorted = v.sorted()
                sorted[(v.size * 95 - 1) / 100] / 1e6
            }
            check(frames.isNotEmpty())
            Log.i("LookTiming", "p95ms=$stats swaps=${samples.count { it.first == "swap" }} " +
                "slow16ms=${frames.count { it > 16_666_667L }}/${frames.size}")

            // Sustained input without idle barriers between events. Distinct strengths
            // identify each request even when the same recipe comes back (A-B-A).
            starts.clear()
            swaps.clear()
            val handler = Handler(Looper.getMainLooper())
            val producer = object : Runnable {
                var index = 0
                override fun run() {
                    val i = index++
                    if (i % 50 == 0) vm.setFilterApplyMode(FilterApplyMode.entries[i / 50])
                    val strength = .3f + i * .005f
                    starts[strength] = System.nanoTime()
                    vm.applyFilterOrPreset(looks[i % 2])
                    vm.updateFilterIntensity(strength)
                    if (index < 100) handler.postDelayed(this, 16)
                }
            }
            try {
                handler.post(producer)
                val finalStrength = .3f + 99 * .005f
                await(finalStrength)
                compose.waitForIdle()
                val delivered = swaps.toList()
                check(delivered.last() == finalStrength)
                check(delivered.zipWithNext().all { (a, b) -> b >= a })
                check(delivered.any { it < finalStrength }) { "Preview starved during sustained input" }
                Log.i("LookTiming", "continuousSwaps=${delivered.size} finalStrength=$finalStrength")
            } finally {
                handler.removeCallbacks(producer)
            }
        } finally {
            view.timing = null
            if (attached) compose.runOnUiThread { window.removeOnFrameMetricsAvailableListener(listener) }
            metrics.quitSafely()
        }
    }
}
