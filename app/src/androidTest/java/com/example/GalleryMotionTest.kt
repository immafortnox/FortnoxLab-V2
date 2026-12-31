package com.example

import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.io.mediaCollection
import com.example.io.mediaPermissions
import java.util.concurrent.ConcurrentLinkedQueue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class GalleryMotionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun galleryScrollAlbumSelectionAndEditorHandoff() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val resolver = app.contentResolver
        val automation = instrumentation.uiAutomation
        fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(
            automation.executeShellCommand(cmd)).bufferedReader().use { it.readText().trim() }
        val scale = shell("settings get global animator_duration_scale")
        val originals = mutableListOf<Uri>()
        val previous = SeriesStore.active(app)
        var created: String? = null
        val album = "FLTest" + System.currentTimeMillis()
        val samples = ConcurrentLinkedQueue<Pair<String, Long>>()
        val phase = java.util.concurrent.atomic.AtomicReference("open")
        val looper = HandlerThread("GalleryMetrics").apply { start() }
        val window = compose.activity.window
        val listener = Window.OnFrameMetricsAvailableListener { _, frame, _ ->
            samples.add(phase.get() to frame.getMetric(FrameMetrics.TOTAL_DURATION))
        }
        val vm = compose.runOnIdle { ViewModelProvider(compose.activity)[FortnoxViewModel::class.java] }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performClick()
        fun waitFor(tag: String) = compose.waitUntil(20000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        fun photo(i: Int) = "photo_" + ContentUris.parseId(originals[i])
        var attached = false
        try {
            automation.grantRuntimePermission(app.packageName, mediaPermissions().first())
            shell("settings put global animator_duration_scale 1")
            val bytes = instrumentation.context.assets.open("frame.jpg").use { it.readBytes() }
            repeat(40) { i ->
                val uri = checkNotNull(resolver.insert(mediaCollection, ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "frame-$i.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$album")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }))
                originals.add(uri)
                checkNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
                check(resolver.update(uri, ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null) == 1)
            }
            compose.runOnUiThread {
                window.addOnFrameMetricsAvailableListener(listener, Handler(looper.looper))
                attached = true
            }
            tap("load_image_button")
            waitFor(photo(39))
            val grid = compose.onNodeWithTag("gallery_grid")
            phase.set("scroll")
            grid.performTouchInput { swipeUp() }
            compose.waitForIdle()
            grid.performScrollToIndex(0)
            phase.set("album")
            tap("gallery_ALBUMS")
            compose.onNodeWithContentDescription("$album · 40").performClick()
            waitFor(photo(39))
            phase.set("editor")
            tap(photo(39))
            compose.waitUntil(30000) { vm.uiState.value.sourceUri == originals.last() }
            compose.waitForIdle()
            phase.set("return")
            tap("load_image_button")
            waitFor(photo(39))
            compose.onNodeWithTag(photo(38)).performTouchInput { longClick() }
            tap(photo(39))
            compose.onNodeWithTag(photo(38)).assertIsSelected()
            compose.onNodeWithTag(photo(39)).assertIsSelected()
            phase.set("series")
            tap("gallery_import")
            compose.waitUntil(30000) { vm.series.value.frames.size == 2 && !vm.series.value.busy }
            assertEquals(listOf("frame-38.jpg", "frame-39.jpg"), vm.series.value.frames.map { it.displayName })
            created = vm.series.value.series
            tap("load_image_button")
            waitFor("gallery_back")
            if (compose.onAllNodesWithTag("gallery_SERIES").fetchSemanticsNodes().isEmpty()) tap("gallery_back")
            tap("gallery_SERIES")
            val first = vm.series.value.frames.first()
            compose.onNodeWithContentDescription(first.displayName + " · 2").performClick()
            compose.onNodeWithTag("series_strip").assertIsDisplayed()
            val sorted = samples.map { it.second }.sorted()
            samples.groupBy({ it.first }, { it.second }).forEach { (name, times) ->
                val ms = times.sorted()[(times.size * 95 - 1) / 100] / 1e6
                Log.i("GalleryTiming", "$name frames=${times.size} p95ms=$ms")
            }
            check(sorted.isNotEmpty())
            Log.i("GalleryTiming", "frames=${sorted.size} p95ms=${sorted[(sorted.size*95-1)/100]/1e6} " +
                "slow16ms=${sorted.count { it > 16666667L }}")
        } finally {
            if (attached) compose.runOnUiThread { window.removeOnFrameMetricsAvailableListener(listener) }
            looper.quitSafely()
            if (scale == "null") shell("settings delete global animator_duration_scale")
            else shell("settings put global animator_duration_scale $scale")
            originals.forEach { resolver.delete(it, null, null) }
            SeriesStore.remember(app, previous)
            created?.let { com.example.io.RecentPlatesStore.removeSeries(app, it) }
        }
    }
}
