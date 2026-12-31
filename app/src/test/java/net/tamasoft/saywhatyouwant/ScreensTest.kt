package net.tamasoft.saywhatyouwant

import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.time.Duration

/**
 * The real app in a simulated phone: every screen is opened and a turn is
 * played to its end. The simulated phone is set to English.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp")
// The simulated phone's own cryptography library has no build for an ARM
// Linux machine, and no screen here needs it.
@ConscryptMode(ConscryptMode.Mode.OFF)
class ScreensTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private fun start(time: String) = app.onNodeWithText("Start the clock  ·  $time")

    /** Moves the phone's clock and the screen's frames on together. */
    private fun pass(ms: Long) {
        SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis())
        org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofMillis(ms))
        app.mainClock.advanceTimeBy(ms)
        app.mainClock.advanceTimeByFrame()
    }

    /** From here on the screen redraws only when [pass] says so, as a running turn never comes to rest. */
    private fun freezeFrames() {
        app.waitForIdle()
        app.mainClock.autoAdvance = false
    }

    private fun phaseOnScreen(): String? = listOf("green", "orange", "red").firstOrNull {
        app.onAllNodes(androidx.compose.ui.test.hasTestTag("turn-$it")).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun `the first screen opens in English with two minutes`() {
        app.onNodeWithText("Say What You Want").assertIsDisplayed()
        start("2:00").assertIsDisplayed()
        app.onNodeWithText("No topic drawn yet").assertIsDisplayed()
    }

    @Test fun `a drawn topic is one of the six`() {
        app.onNodeWithText("Draw a topic").performClick()
        val shown = English.topics.filter {
            app.onAllNodes(androidx.compose.ui.test.hasText(it)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, shown.size)
        app.onNodeWithText("Draw another topic").assertIsDisplayed()
    }

    @Test fun `the language switches to Czech and the drawn topic stays the same topic`() {
        app.onNodeWithText("Draw a topic").performClick()
        val topic = English.topics.indexOfFirst {
            app.onAllNodes(androidx.compose.ui.test.hasText(it)).fetchSemanticsNodes().isNotEmpty()
        }
        app.onNodeWithText("Language: English").performClick()
        app.onNodeWithText("Čeština").performClick()
        app.onNodeWithText("Řekni, co chceš").assertIsDisplayed()
        app.onNodeWithText("Spustit čas  ·  2:00").assertIsDisplayed()
        app.onNodeWithText(Czech.topics[topic]).assertIsDisplayed()
    }

    @Test fun `the suggested times and the buttons set the time`() {
        app.onNodeWithText("Children").performScrollTo().performClick()
        start("1:00").assertIsDisplayed()
        app.onNodeWithText("Very young").performScrollTo().performClick()
        start("0:30").assertIsDisplayed()
        app.onNodeWithText("−  Shorter").performScrollTo().performClick()
        start("0:25").assertIsDisplayed()
        app.onNodeWithText("Longer  +").performScrollTo().performClick()
        app.onNodeWithText("Longer  +").performClick()
        start("0:35").assertIsDisplayed()
    }

    @Test fun `the gong can be chosen`() {
        app.onNodeWithText("Large bowl  ▾").performScrollTo().performClick()
        app.onNodeWithText("Small bowl").performClick()
        app.onNodeWithText("Small bowl  ▾").assertIsDisplayed()
        app.onNodeWithText("Listen").performClick()
    }

    @Test fun `the rules page shows the four rules and goes back`() {
        app.onNodeWithText("Rules").performScrollTo().performClick()
        app.onNodeWithText(English.talkingObject).assertExists()
        English.rules.forEach { app.onNodeWithText(it).assertExists() }
        app.onNodeWithText(English.topicOnScreen).assertExists()
        English.topics.forEach { app.onNodeWithText(it).assertExists() }
        app.onNodeWithText("Back").performClick()
        start("2:00").assertIsDisplayed()
    }

    @Test fun `a turn goes green, orange, red, and a touch on red returns`() {
        app.onNodeWithText("Very young").performScrollTo().performClick()
        freezeFrames()
        start("0:30").performClick()
        pass(100)
        assertEquals("green", phaseOnScreen())
        pass(26_000)
        assertEquals("green", phaseOnScreen())
        pass(1_500)
        assertEquals("orange", phaseOnScreen())
        pass(3_000)
        assertEquals("red", phaseOnScreen())
        // Left alone it stays red and keeps ringing.
        pass(20_000)
        assertEquals("red", phaseOnScreen())
        app.onNodeWithTag("turn-red").performTouchInput { down(center) }
        pass(100)
        assertEquals(null, phaseOnScreen())
        app.mainClock.autoAdvance = true
        start("0:30").assertIsDisplayed()
    }

    @Test fun `a short touch does not end a turn, a one-second hold does`() {
        freezeFrames()
        start("2:00").performClick()
        pass(5_000)
        app.onNodeWithTag("turn-green").performTouchInput { down(center) }
        pass(300)
        app.onNodeWithTag("turn-green").performTouchInput { up() }
        pass(100)
        assertEquals("green", phaseOnScreen())
        assertTrue(app.onAllNodes(androidx.compose.ui.test.hasText("Hold to end the turn")).fetchSemanticsNodes().isNotEmpty())
        // The note goes away by itself.
        pass(2_500)
        assertTrue(app.onAllNodes(androidx.compose.ui.test.hasText("Hold to end the turn")).fetchSemanticsNodes().isEmpty())
        app.onNodeWithTag("turn-green").performTouchInput { down(center) }
        pass(900)
        assertEquals("green", phaseOnScreen())
        pass(300)
        assertEquals(null, phaseOnScreen())
        app.mainClock.autoAdvance = true
        start("2:00").assertIsDisplayed()
    }

    @Test fun `a red screen nobody touches returns by itself after ten minutes`() {
        app.onNodeWithText("Very young").performScrollTo().performClick()
        freezeFrames()
        start("0:30").performClick()
        pass(31_000)
        assertEquals("red", phaseOnScreen())
        pass(9 * 60_000L)
        assertEquals("red", phaseOnScreen())
        pass(61_000)
        assertEquals(null, phaseOnScreen())
    }

    /** The topic standing on the running turn, or null when there is only colour. */
    private fun topicOnTurn(): String? = app.onAllNodes(androidx.compose.ui.test.hasTestTag("turn-topic"))
        .fetchSemanticsNodes().firstOrNull()?.config?.get(SemanticsProperties.Text)?.joinToString { it.text }

    /** Ends a running turn early, and lifts the finger so that the test can go on pressing. */
    private fun holdToEnd() {
        app.onNodeWithTag("turn-green").performTouchInput { down(center) }
        pass(1_200)
        app.onRoot().performTouchInput { up() }
        app.mainClock.autoAdvance = true
    }

    @Test fun `the drawn topic stands on the turn until the time is up`() {
        app.onNodeWithText("Draw a topic").performClick()
        val drawn = English.topics.single {
            app.onAllNodes(androidx.compose.ui.test.hasText(it)).fetchSemanticsNodes().isNotEmpty()
        }
        app.onNodeWithText("Very young").performScrollTo().performClick()
        freezeFrames()
        start("0:30").performClick()
        pass(100)
        assertEquals(drawn, topicOnTurn())
        pass(27_500)
        assertEquals("orange", phaseOnScreen())
        assertEquals(drawn, topicOnTurn())
        pass(3_000)
        assertEquals("red", phaseOnScreen())
        assertEquals(null, topicOnTurn())
    }

    @Test fun `a typed topic stands on the turn and is still there after it`() {
        app.onNodeWithText("Write your own").performClick()
        app.onNodeWithTag("own-topic").performTextInput("My first\nday at school ")
        freezeFrames()
        start("2:00").performClick()
        pass(100)
        assertEquals("My first day at school", topicOnTurn())
        holdToEnd()
        app.onNodeWithTag("own-topic").assertTextContains("My first day at school ")
        // Drawing puts a drawn topic on the table; the typed one waits.
        app.onNodeWithText("Draw a topic").performClick()
        app.onNodeWithTag("own-topic").assertDoesNotExist()
        app.onNodeWithText("Write your own").performClick()
        app.onNodeWithTag("own-topic").assertTextContains("My first day at school ")
    }

    @Test fun `with the switch off, or without a topic, a turn is only colour`() {
        freezeFrames()
        start("2:00").performClick()
        pass(100)
        assertEquals("green", phaseOnScreen())
        assertEquals(null, topicOnTurn())
        holdToEnd()
        app.onNodeWithText("Draw a topic").performClick()
        app.onNodeWithText("Show the topic while the clock runs").assertIsOn().performClick().assertIsOff()
        assertEquals(false, Settings(app.activity).showTopic)
        freezeFrames()
        start("2:00").performClick()
        pass(100)
        assertEquals("green", phaseOnScreen())
        assertEquals(null, topicOnTurn())
    }

    @Test fun `every topic fits on the screen without a broken word`() {
        val density = Density(2.625f, 1.3f)
        val measurer = TextMeasurer(createFontFamilyResolver(app.activity), density, LayoutDirection.Ltr, 0)
        val typed = listOf("Me", "Nejneobhospodařovávatelnějšího", "word ".repeat(24).trim())
        for (topic in Language.entries.flatMap { it.texts.topics } + typed) {
            for ((width, height) in listOf(1000 to 2200, 600 to 1100)) {
                val layout = fitTopic(measurer, density, topic, width, height)
                assertTrue(topic, layout.size.width <= width && layout.size.height <= height)
                assertEquals(topic, topic.length, layout.getLineEnd(layout.lineCount - 1))
                for (line in 0 until layout.lineCount - 1) {
                    assertTrue("$topic, line $line", topic[layout.getLineEnd(line) - 1] == ' ')
                }
            }
        }
    }
}
