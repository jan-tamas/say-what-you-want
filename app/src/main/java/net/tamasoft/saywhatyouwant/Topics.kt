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
