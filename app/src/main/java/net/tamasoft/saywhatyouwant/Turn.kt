package net.tamasoft.saywhatyouwant

/**
 * The timing of one speaker's turn. Plain Kotlin, no Android, unit-tested.
 *
 * A turn of length T is green for the first 90 % of T, orange for the last
 * 10 %, and red once T has passed. In green and in orange a lighter bar fills
 * the screen from empty to full. A gong rings when T is up and again after
 * every further 10 % of T, for as long as nobody touches the screen.
 */

enum class Phase { GREEN, ORANGE, RED }

/** [fill] is how much of the screen the lighter bar covers, 0 to 1. */
data class TurnState(val phase: Phase, val fill: Float)

/** The shortest and the longest turn the title screen can set. */
const val MIN_SECONDS = 10
const val MAX_SECONDS = 30 * 60

/** How long the screen is held to end a turn before its time is up. */
const val HOLD_MS = 1000L

/** The gongs stop growing at this many strikes. */
const val MAX_STRIKES = 5

/** When the screen turns orange. */
fun warnMs(totalMs: Long): Long = totalMs * 9 / 10

/** A tenth of the turn: the length of orange, and the time between gongs. */
fun stepMs(totalMs: Long): Long = (totalMs / 10).coerceAtLeast(1)

fun turnState(elapsedMs: Long, totalMs: Long): TurnState {
    val warn = warnMs(totalMs)
    return when {
        elapsedMs >= totalMs -> TurnState(Phase.RED, 1f)
        elapsedMs >= warn -> TurnState(Phase.ORANGE, fraction(elapsedMs - warn, totalMs - warn))
        else -> TurnState(Phase.GREEN, fraction(elapsedMs, warn))
    }
}

private fun fraction(part: Long, whole: Long): Float =
    if (whole <= 0) 1f else (part.toFloat() / whole).coerceIn(0f, 1f)

/**
 * Which gong is due: -1 while the time is not up, 0 at the end of the time,
 * 1 at 10 % over, 2 at 20 % over, and so on.
 */
fun gongIndex(elapsedMs: Long, totalMs: Long): Int =
    if (elapsedMs < totalMs) -1 else ((elapsedMs - totalMs) / stepMs(totalMs)).toInt()

/** Strikes of gong number [index]: 1, 1, 2, 3, 4, 5, then 5 every time. */
fun strikes(index: Int): Int = when {
    index < 0 -> 0
    index == 0 -> 1
    else -> index.coerceAtMost(MAX_STRIKES)
}

/**
 * The pause between two strikes of one gong. A little over a second, shorter
 * when the turn is short, so that a group of strikes ends before the next
 * group begins and the count can still be heard.
 */
fun strikeGapMs(totalMs: Long, strikes: Int): Long =
    (stepMs(totalMs) / (strikes + 1)).coerceIn(250, 1200)

/**
 * A red screen nobody touches returns to the title screen by itself after
 * this long, so a forgotten phone does not ring all night: ten minutes, or
 * the length of the turn if that is longer.
 */
fun giveUpAfterMs(totalMs: Long): Long = maxOf(10 * 60_000L, totalMs)

/** An edge of the screen. */
enum class Edge { BOTTOM, TOP, LEFT, RIGHT }

/**
 * The edge the bar grows from. It always runs between the two short sides,
 * and keeps starting at the phone's own bottom edge when the phone is turned.
 * [degrees] is how far the picture has turned on the phone: 0, 90, 180 or 270.
 */
fun barFrom(width: Int, height: Int, degrees: Int): Edge = when {
    width > height -> if (degrees == 90) Edge.RIGHT else Edge.LEFT
    else -> if (degrees == 180) Edge.TOP else Edge.BOTTOM
}

/** The next longer time the + button sets: finer steps for short turns. */
fun stepUp(seconds: Int): Int {
    val step = when {
        seconds < 60 -> 5
        seconds < 180 -> 15
        seconds < 600 -> 30
        else -> 60
    }
    return ((seconds / step + 1) * step).coerceIn(MIN_SECONDS, MAX_SECONDS)
}

/** The next shorter time the - button sets. */
fun stepDown(seconds: Int): Int {
    val step = when {
        seconds <= 60 -> 5
        seconds <= 180 -> 15
        seconds <= 600 -> 30
        else -> 60
    }
    return ((seconds - 1) / step * step).coerceIn(MIN_SECONDS, MAX_SECONDS)
}

/** "2:00", "0:30". The same in every language. */
fun clockText(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
