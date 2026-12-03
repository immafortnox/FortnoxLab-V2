package com.example

import com.example.io.ImageIoManager
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun legacyDecodeCapsIntermediatePixelsForLargeAndPanoramicPhotos() {
    assertEquals(2, ImageIoManager.calculateInSampleSize(8000, 6000, 4096, 4096))
    assertEquals(4, ImageIoManager.calculateInSampleSize(16000, 2000, 4096, 4096))
    assertEquals(1, ImageIoManager.calculateInSampleSize(1920, 1080, 1920, 1920))
  }
}
