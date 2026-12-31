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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.text.BreakIterator

/** How long the "hold to end" note stays after a touch that was too short. */
private const val NOTE_MS = 2000L

/**
 * One speaker's turn: colour across the whole screen, so it can be read from
 * anywhere in the circle and from any side of the phone. The [topic], unless
 * it is empty, stands over the colour until the time is up.
 *
 * The lighter bar grows from the phone's bottom edge to its top, also when the
 * phone lies on its side, where the topic is usually larger. Green and orange end on a one-second hold, so a hand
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
    topic: String,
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

    // 0 to 3 quarter turns. Read on every frame, because turning the phone from
    // one side to the other changes nothing else.
    val degrees = (LocalView.current.display?.rotation ?: 0) * 90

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
            val from = barFrom(size.width.toInt(), size.height.toInt(), degrees)
            val sideways = from == Edge.LEFT || from == Edge.RIGHT
            val filled = if (sideways) Size(size.width * state.fill, size.height) else Size(size.width, size.height * state.fill)
            val corner = Offset(
                if (from == Edge.RIGHT) size.width - filled.width else 0f,
                if (from == Edge.BOTTOM) size.height - filled.height else 0f,
            )
            drawRect(bar, topLeft = corner, size = filled)
        }
        if (topic.isNotEmpty() && state.phase != Phase.RED) BigTopic(topic)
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

/** The [topic] as large as the screen allows, clear of the edges and of a camera cut-out. */
@Composable
private fun BigTopic(topic: String) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().displayCutoutPadding().padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) {
        val layout = remember(topic, constraints, density) {
            fitTopic(measurer, density, topic, constraints.maxWidth, constraints.maxHeight)
        }
        val size = with(density) { DpSize(layout.size.width.toDp(), layout.size.height.toDp()) }
        Canvas(Modifier.size(size).testTag("turn-topic").semantics { text = AnnotatedString(topic) }) {
            // White alone would drown in the light green and the light orange,
            // so the letters have a dark edge.
            val edge = layout.layoutInput.style.fontSize.toPx() * EDGE
            drawText(layout, Color.Black, drawStyle = Stroke(edge, join = StrokeJoin.Round))
            drawText(layout, Color.White, drawStyle = Fill)
        }
    }
}

/** The dark edge around the topic's letters, half of it hidden under them, as a part of their size. */
private const val EDGE = 0.07f

/** The smallest letters of a topic, in pixels, for one that would not fit at any size. */
private const val MIN_TOPIC_PX = 8

/**
 * Lays [topic] out in the largest letters with which all of it fits into
 * [width] by [height] pixels and no word is broken in two.
 */
fun fitTopic(measurer: TextMeasurer, density: Density, topic: String, width: Int, height: Int): TextLayoutResult {
    val breaks = BreakIterator.getLineInstance().apply { setText(topic) }
    fun layout(px: Int) = measurer.measure(
        topic,
        TextStyle(
            fontSize = with(density) { px.toSp() },
            // Tight, because on a phone on its side the height is what runs out.
            // The first line keeps its room for a háček, the last for a g.
            lineHeight = 1.em,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineBreak = LineBreak.Heading,
        ),
        constraints = Constraints(minWidth = width, maxWidth = width),
        density = density,
    )
    val px = largestFit(MIN_TOPIC_PX, maxOf(width, height)) { px ->
        val tried = layout(px)
        tried.size.height <= height && (0 until tried.lineCount).all {
            breaks.isBoundary(tried.getLineEnd(it)) && tried.getLineRight(it) - tried.getLineLeft(it) <= width
        }
    }
    return layout(px)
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
