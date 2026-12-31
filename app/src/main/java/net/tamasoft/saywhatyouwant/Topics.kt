package net.tamasoft.saywhatyouwant

import kotlin.random.Random

/**
 * The pile of topics, in place of slips of paper in a bowl. Topics are numbers
 * here; their words are in [Texts], so a drawn topic stays the same topic when
 * the language is switched. Plain Kotlin, unit-tested.
 *
 * [current] is the topic on the table, or null before the first draw.
 * [left] is what is still in the pile, in the order it will be drawn.
 */
data class Deck(val left: List<Int> = emptyList(), val current: Int? = null) {

    /**
     * Draws the next topic. No topic comes twice until all [size] have been
     * drawn. Then the pile is shuffled again, and the topic just played is
     * never the first of the new pile.
     */
    fun draw(size: Int, random: Random = Random.Default): Deck {
        if (size <= 0) return this
        var pile = left
        if (pile.isEmpty()) {
            pile = (0 until size).shuffled(random)
            if (size > 1 && pile.first() == current) pile = pile.drop(1) + pile.first()
        }
        return Deck(pile.drop(1), pile.first())
    }

    /** For saving across a screen rebuild: the current topic (or -1), then the pile. */
    fun toList(): List<Int> = listOf(current ?: -1) + left

    companion object {
        fun fromList(saved: List<Int>): Deck =
            if (saved.isEmpty()) Deck() else Deck(saved.drop(1), saved.first().takeIf { it >= 0 })
    }
}

/** The longest topic a player can type. Longer ones would be too small to read across a circle. */
const val MAX_TOPIC_LENGTH = 120

/** A topic being typed: always one paragraph, and never longer than [MAX_TOPIC_LENGTH]. */
fun typedTopic(typed: String): String {
    val line = typed.replace('\n', ' ')
    if (line.length <= MAX_TOPIC_LENGTH) return line
    // An emoji is two characters; half of one would show as a box.
    val end = if (line[MAX_TOPIC_LENGTH - 1].isHighSurrogate()) MAX_TOPIC_LENGTH - 1 else MAX_TOPIC_LENGTH
    return line.substring(0, end)
}

/**
 * The largest size from [min] to [max] at which something still [fits], found
 * by halving the range. [min] when nothing fits.
 */
fun largestFit(min: Int, max: Int, fits: (Int) -> Boolean): Int {
    var good = min
    var bad = max + 1
    while (bad - good > 1) {
        val middle = (good + bad) / 2
        if (fits(middle)) good = middle else bad = middle
    }
    return good
}
