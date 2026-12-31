package net.tamasoft.saywhatyouwant

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

/**
 * The running turn alone, in a simulated phone, with the gong replaced by a
 * list that writes down when it was asked to ring and with how many strikes.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class GongsOfATurnTest {
    @get:Rule val screen = createComposeRule()

    /** Seconds into the turn (rounded down) to strikes, for every gong asked for. */
    private val rung = mutableListOf<Pair<Int, Int>>()
    private var ended = false

    private fun turn(seconds: Int, alreadyRunningMs: Long = 0) {
        screen.mainClock.autoAdvance = false
        val startedAt = SystemClock.elapsedRealtime() - alreadyRunningMs
        screen.setContent {
            TurnScreen(
                totalMs = seconds * 1000L,
                startedAt = startedAt,
                texts = English,
                topic = "",
                onGong = { strikes, _ ->
                    rung += ((SystemClock.elapsedRealtime() - startedAt) / 1000).toInt() to strikes
                },
                onEnd = { ended = true },
            )
        }
    }

    private fun pass(ms: Long, stepMs: Long = 250) {
        var left = ms
        while (left > 0) {
            val step = minOf(stepMs, left)
            ShadowSystemClock.advanceBy(Duration.ofMillis(step))
            screen.mainClock.advanceTimeBy(step)
            left -= step
        }
        screen.mainClock.advanceTimeByFrame()
    }

    @Test fun `no gong while the time runs`() {
        turn(30)
        pass(29_500)
        assertEquals(emptyList<Pair<Int, Int>>(), rung)
    }

    @Test fun `a 30 second turn left alone rings 1 1 2 3 4 5 5 every 3 seconds`() {
        turn(30)
        pass(49_000)
        assertEquals(
            listOf(30 to 1, 33 to 1, 36 to 2, 39 to 3, 42 to 4, 45 to 5, 48 to 5),
            rung,
        )
    }

    @Test fun `a 2 minute turn rings at the end and every 12 seconds after`() {
        turn(120)
        pass(150_000)
        assertEquals(listOf(120 to 1, 132 to 1, 144 to 2), rung)
    }

    @Test fun `gongs missed while the app was away are not rung in a heap`() {
        turn(30)
        pass(20_000)
        // The app is left: the phone's clock goes on, the screen does not.
        ShadowSystemClock.advanceBy(Duration.ofMillis(20_000))
        pass(250)
        assertEquals(listOf(40 to 3), rung)
        pass(2_000)
        assertEquals(listOf(40 to 3, 42 to 4), rung)
    }

    @Test fun `a turn found already over its time waits for the next gong`() {
        turn(30, alreadyRunningMs = 37_000)
        pass(1_000)
        assertEquals(emptyList<Pair<Int, Int>>(), rung)
        pass(1_500)
        assertEquals(listOf(39 to 3), rung)
    }

    @Test fun `it ends by itself ten minutes after the time is up, not before`() {
        turn(30)
        pass(30_000 + 599_000, stepMs = 1000)
        assertEquals(false, ended)
        pass(2_000)
        assertEquals(true, ended)
    }
}
