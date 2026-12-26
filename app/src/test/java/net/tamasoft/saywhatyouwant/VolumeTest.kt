package net.tamasoft.saywhatyouwant

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeTest {
    @Test fun `the stream's range maps to 0-100`() {
        assertEquals(0, volumePercent(1, 1, 7))
        assertEquals(100, volumePercent(7, 1, 7))
        assertEquals(50, volumePercent(4, 1, 7))
    }

    @Test fun `a level outside the range is clamped, an empty range reads 0`() {
        assertEquals(0, volumePercent(0, 1, 7))
        assertEquals(100, volumePercent(9, 1, 7))
        assertEquals(0, volumePercent(3, 5, 5))
    }
}
