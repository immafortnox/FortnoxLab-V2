package com.example

import org.junit.Assert.*
import org.junit.Test

class SeriesMatchTest {
    private val source = blankProject().current
    private fun sample(rgb: Int) = checkNotNull(SeriesMatch.measure(IntArray(100) { rgb or -0x1000000 }))

    @Test fun neutralExposureAndHighlightLimits() {
        val ref = sample(0x888888)
        assertEquals(source.params, ref.adapt(source, ref).params)
        assertTrue(ref.adapt(source, sample(0x666666)).params.exposure > 0f)
        assertTrue(ref.adapt(source, sample(0xaaaaaa)).params.exposure < 0f)
        val clipped = SeriesMatch.measure(IntArray(100) { if (it < 10) -1 else 0xff555555.toInt() })!!
        assertEquals(0f, ref.adapt(source, clipped).params.exposure, 0f)
        assertNull(SeriesMatch.measure(IntArray(100) { -1 }))
    }

    @Test fun correctsBlueCastButDoesNotNeutralizeSkin() {
        val ref = sample(0x888888)
        val matched = ref.adapt(source, sample(0x808090))
        assertTrue(matched.params.warmthShift > 0f)
        assertTrue("warmthShift" in matched.overriddenParams)
        assertEquals(0f, ref.adapt(source, sample(0xbeaa9f)).params.warmthShift, 0f)
    }
}
