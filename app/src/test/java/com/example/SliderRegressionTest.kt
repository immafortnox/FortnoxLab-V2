package com.example

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.StudioParameterSlider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SliderRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun gradientsRemainVisibleAndGesturesReachBothStopsAndReset() {
        val values = List(2) { mutableStateOf(0f) }
        lateinit var host: android.view.View
        compose.setContent {
            host = LocalView.current
            Column {
                values.forEachIndexed { i, value ->
                    StudioParameterSlider("Test", value.value, 0f, -1f..1f, value.value.toString(),
                        androidx.compose.ui.graphics.Color.White, "track$i", host,
                        temperatureTrack = i == 0, tintTrack = i == 1) { value.value = it }
                }
            }
        }
        val frame = compose.runOnIdle {
            Bitmap.createBitmap(host.width, host.height, Bitmap.Config.ARGB_8888).also {
                host.draw(android.graphics.Canvas(it))
            }
        }
        values.forEachIndexed { i, value ->
            val track = compose.onNodeWithTag("track$i")
            val rect = track.fetchSemanticsNode().boundsInRoot
            fun sample(x: Float) = frame.getPixel((rect.left + x * rect.width).toInt(), rect.center.y.toInt())
            val left = sample(.125f)
            val right = sample(.875f)
            if (i == 0) {
                assertTrue(Color.blue(left) > Color.red(left))
                assertTrue(Color.red(right) > Color.blue(right))
            } else {
                assertTrue(Color.green(left) > Color.red(left))
                assertTrue(Color.red(right) > Color.green(right))
            }
            track.performTouchInput { swipe(center, centerRight) }
            compose.runOnIdle { assertEquals(1f, value.value, .001f) }
            track.performTouchInput { swipe(centerRight, centerLeft) }
            compose.runOnIdle { assertEquals(-1f, value.value, .001f) }
            track.performTouchInput { doubleClick(centerRight) }
            compose.runOnIdle { assertEquals(0f, value.value, .001f) }
        }
    }
}
