package net.tamasoft.saywhatyouwant

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** The real app on a simulated phone that lies on its side. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-rUS-w891dp-h411dp-land")
@ConscryptMode(ConscryptMode.Mode.OFF)
class SidewaysTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun `the app turns with the phone and is not restarted by it`() {
        val info = app.activity.packageManager.getActivityInfo(app.activity.componentName, 0)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR, info.screenOrientation)
        val turned = ActivityInfo.CONFIG_ORIENTATION or ActivityInfo.CONFIG_SCREEN_SIZE or ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE
        assertEquals(turned, info.configChanges and turned)
    }

    @Test fun `the start button stands beside the settings, in reach`() {
        val start = app.onNodeWithText("Start the clock  ·  2:00").assertIsDisplayed().getUnclippedBoundsInRoot()
        val draw = app.onNodeWithText("Draw a topic").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(start.left > draw.right)
        assertTrue(start.bottom < 411.dp)
    }

    @Test fun `a turn on its side shows the topic`() {
        app.onNodeWithText("Write your own").performClick()
        app.onNodeWithTag("own-topic").performTextInput("What makes me happy now")
        app.waitForIdle()
        app.mainClock.autoAdvance = false
        app.onNodeWithText("Start the clock  ·  2:00").performClick()
        app.mainClock.advanceTimeBy(100)
        val topic = app.onNodeWithTag("turn-topic").getUnclippedBoundsInRoot()
        assertTrue(topic.left >= 0.dp && topic.right <= 891.dp && topic.top >= 0.dp && topic.bottom <= 411.dp)
    }
}
