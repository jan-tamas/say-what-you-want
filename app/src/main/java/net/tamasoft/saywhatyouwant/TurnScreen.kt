package net.tamasoft.saywhatyouwant

import android.app.Activity
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** How long the "hold to end" note stays after a touch that was too short. */
private const val NOTE_MS = 2000L

/**
 * One speaker's turn: nothing but colour, across the whole screen, so it can
 * be read from anywhere in the circle and from any side of the phone.
 *
 * The lighter bar grows from the bottom edge, the one nearest the Time
 * keeper, to the top. Green and orange end on a one-second hold, so a hand
 * that brushes the screen while the phone is put down does nothing; red ends
 * on a touch. The time is taken from the phone's clock on every frame, so a
 * slow frame cannot make the turn longer.
 *
 * [startedAt] is on the clock that counts from the phone's start
 * (`SystemClock.elapsedRealtime`). [onGong] is called when a gong is due,
 * with its number of strikes and the pause between them.
 */
@Composable
fun TurnScreen(
    totalMs: Long,
    startedAt: Long,
    texts: Texts,
    onGong: (strikes: Int, gapMs: Long) -> Unit,
    onEnd: () -> Unit,
) {
    fun elapsedNow() = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0)

    var elapsed by remember { mutableLongStateOf(elapsedNow()) }
    // The last gong rung. A turn found already over its time (the screen was
    // rebuilt, or the app was left and opened again) starts from the gong that
    // is due now, so the gongs that were missed are not all rung at once.
    var lastGong by remember { mutableIntStateOf(gongIndex(elapsedNow(), totalMs)) }
    // When the finger went down, or 0 when no finger is on the screen.
    var heldSince by remember { mutableLongStateOf(0L) }
    var noteUntil by remember { mutableLongStateOf(0L) }
    val end by rememberUpdatedState(onEnd)
    val gong by rememberUpdatedState(onGong)

    KeepScreenOnAndBare()
    BackHandler { end() }

    LaunchedEffect(startedAt, totalMs) {
        while (true) {
            withFrameMillis { }
            val now = elapsedNow()
            elapsed = now
            val due = gongIndex(now, totalMs)
            if (due > lastGong) {
                lastGong = due
                gong(strikes(due), strikeGapMs(totalMs, strikes(due)))
            }
            if (now - totalMs >= giveUpAfterMs(totalMs)) {
                end()
                break
            }
        }
    }

    val state = turnState(elapsed, totalMs)
    val red by rememberUpdatedState(state.phase == Phase.RED)
    val (screen, bar) = when (state.phase) {
        Phase.GREEN -> Green to LightGreen
        Phase.ORANGE -> Orange to LightOrange
        Phase.RED -> Red to Red
    }

    Box(
        Modifier
            .fillMaxSize()
            .testTag("turn-" + state.phase.name.lowercase())
            .background(screen)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (red) {
                        end()
                    } else {
                        heldSince = SystemClock.elapsedRealtime()
                        val lifted = withTimeoutOrNull(HOLD_MS) {
                            waitForUpOrCancellation()
                            true
                        } ?: false
                        heldSince = 0L
                        if (lifted) noteUntil = SystemClock.elapsedRealtime() + NOTE_MS else end()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val height = size.height * state.fill
            drawRect(bar, topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
        }
        // `elapsed` changes on every frame, so reading the clock here keeps
        // the hold bar moving and takes the note away when its time is over.
        val clock = SystemClock.elapsedRealtime()
        val holding = heldSince != 0L
        if (!red && (holding || clock < noteUntil)) {
            Column(
                Modifier
                    .background(Color(0xCC000000), RoundedCornerShape(16.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(texts.holdToEnd, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { if (holding) ((clock - heldSince).toFloat() / HOLD_MS).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.padding(top = 12.dp).width(200.dp),
                    color = Color.White,
                    trackColor = Color(0x55FFFFFF),
                )
            }
        }
    }
}

/**
 * While a turn runs the screen stays on and the status and navigation bars
 * are hidden, so the colour reaches every edge. Both are put back when the
 * turn ends.
 */
@Composable
private fun KeepScreenOnAndBare() {
    val window = (LocalContext.current as Activity).window
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
