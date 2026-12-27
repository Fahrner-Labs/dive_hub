package dev.divehub.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** FAH-988: the indeterminate segment enters from outside the left edge and leaves outside the right edge. */
class ProgressBarTest {
    @Test
    fun `the segment starts fully outside the left edge`() {
        assertEquals(-18f, syncSegmentX(trackWidth = 100f, segmentWidth = 18f, offset = 0f), 0.001f)
    }

    @Test
    fun `the segment ends fully outside the right edge`() {
        assertEquals(100f, syncSegmentX(trackWidth = 100f, segmentWidth = 18f, offset = 1f), 0.001f)
    }

    @Test
    fun `the segment moves linearly`() {
        assertEquals(41f, syncSegmentX(trackWidth = 100f, segmentWidth = 18f, offset = 0.5f), 0.001f)
    }
}
