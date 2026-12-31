package net.tamasoft.saywhatyouwant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnTest {
    private val twoMinutes = 120_000L

    @Test fun `green fills during the first 90 percent`() {
        assertEquals(TurnState(Phase.GREEN, 0f), turnState(0, twoMinutes))
        assertEquals(TurnState(Phase.GREEN, 0.5f), turnState(54_000, twoMinutes))
        val last = turnState(107_999, twoMinutes)
        assertEquals(Phase.GREEN, last.phase)
        assertTrue(last.fill > 0.999f)
    }

    @Test fun `orange starts empty at 90 percent and fills during the last 10`() {
        assertEquals(TurnState(Phase.ORANGE, 0f), turnState(108_000, twoMinutes))
        assertEquals(TurnState(Phase.ORANGE, 0.5f), turnState(114_000, twoMinutes))
        val last = turnState(119_999, twoMinutes)
        assertEquals(Phase.ORANGE, last.phase)
        assertTrue(last.fill > 0.999f)
    }

    @Test fun `red from the moment the time is up`() {
        assertEquals(Phase.RED, turnState(120_000, twoMinutes).phase)
        assertEquals(Phase.RED, turnState(999_000, twoMinutes).phase)
    }

    @Test fun `a turn opened with a clock that went backwards is at its start`() {
        assertEquals(TurnState(Phase.GREEN, 0f), turnState(-5, twoMinutes))
    }

    @Test fun `no gong before the time is up`() {
        assertEquals(-1, gongIndex(0, twoMinutes))
        assertEquals(-1, gongIndex(119_999, twoMinutes))
        assertEquals(0, strikes(-1))
    }

    @Test fun `a gong at the end and after every further 10 percent`() {
        assertEquals(0, gongIndex(120_000, twoMinutes))
        assertEquals(0, gongIndex(131_999, twoMinutes))
        assertEquals(1, gongIndex(132_000, twoMinutes))
        assertEquals(2, gongIndex(144_000, twoMinutes))
        assertEquals(10, gongIndex(240_000, twoMinutes))
    }

    @Test fun `strikes go 1 1 2 3 4 5 and stay at 5`() {
        assertEquals(listOf(1, 1, 2, 3, 4, 5, 5, 5, 5), (0..8).map { strikes(it) })
    }

    @Test fun `a group of strikes ends before the next group begins`() {
        for (seconds in listOf(30, 60, 120, 300, 1800)) {
            val total = seconds * 1000L
            for (index in 0..8) {
                val n = strikes(index)
                val span = strikeGapMs(total, n) * (n - 1)
                assertTrue("$seconds s, gong $index", span < stepMs(total))
            }
        }
    }

    @Test fun `strikes are never more than 1200 ms apart nor closer than 250`() {
        assertEquals(1200, strikeGapMs(twoMinutes, 2))
        assertEquals(1200, strikeGapMs(1_800_000, 5))
        assertEquals(500, strikeGapMs(30_000, 5))
        assertEquals(250, strikeGapMs(10_000, 5))
    }

    @Test fun `a forgotten red screen gives up after ten minutes or one more turn`() {
        assertEquals(600_000, giveUpAfterMs(30_000))
        assertEquals(600_000, giveUpAfterMs(twoMinutes))
        assertEquals(1_800_000, giveUpAfterMs(1_800_000))
    }

    @Test fun `the suggested times can be reached with the buttons`() {
        assertEquals(35, stepUp(30))
        assertEquals(25, stepDown(30))
        assertEquals(60, stepUp(55))
        assertEquals(75, stepUp(60))
        assertEquals(55, stepDown(60))
        assertEquals(60, stepDown(75))
        assertEquals(135, stepUp(120))
        assertEquals(105, stepDown(120))
        assertEquals(210, stepUp(180))
        assertEquals(165, stepDown(180))
        assertEquals(660, stepUp(600))
        assertEquals(570, stepDown(600))
    }

    @Test fun `the buttons stop at the shortest and the longest turn`() {
        assertEquals(MIN_SECONDS, stepDown(MIN_SECONDS))
        assertEquals(MAX_SECONDS, stepUp(MAX_SECONDS))
    }

    @Test fun `going up and back down returns to the same time`() {
        var s = MIN_SECONDS
        while (s < MAX_SECONDS) {
            val up = stepUp(s)
            assertTrue(up > s)
            assertEquals(s, stepDown(up))
            s = up
        }
    }

    @Test fun `a time set off the steps snaps onto them`() {
        assertEquals(15, stepUp(12))
        assertEquals(10, stepDown(12))
    }

    @Test fun `the time reads as minutes and seconds`() {
        assertEquals("2:00", clockText(120))
        assertEquals("0:30", clockText(30))
        assertEquals("1:15", clockText(75))
        assertEquals("30:00", clockText(1800))
    }

    @Test fun `the bar keeps starting at the phone's own bottom edge`() {
        assertEquals(Edge.BOTTOM, barFrom(1080, 2400, 0))
        assertEquals(Edge.RIGHT, barFrom(2400, 1080, 90))
        assertEquals(Edge.TOP, barFrom(1080, 2400, 180))
        assertEquals(Edge.LEFT, barFrom(2400, 1080, 270))
        // A tablet whose natural position is on its side.
        assertEquals(Edge.LEFT, barFrom(2560, 1600, 0))
    }
}
