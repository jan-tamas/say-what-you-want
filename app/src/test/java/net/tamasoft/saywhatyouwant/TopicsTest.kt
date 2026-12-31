package net.tamasoft.saywhatyouwant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class TopicsTest {
    @Test fun `nothing is on the table before the first draw`() {
        assertNull(Deck().current)
    }

    @Test fun `six draws give all six topics once`() {
        for (seed in 0..50) {
            val random = Random(seed)
            var deck = Deck()
            val drawn = (1..6).map {
                deck = deck.draw(6, random)
                deck.current!!
            }
            assertEquals((0..5).toList(), drawn.sorted())
        }
    }

    @Test fun `the seventh draw is not the topic just played`() {
        for (seed in 0..200) {
            val random = Random(seed)
            var deck = Deck()
            repeat(6) { deck = deck.draw(6, random) }
            val sixth = deck.current
            deck = deck.draw(6, random)
            assertNotEquals(sixth, deck.current)
        }
    }

    @Test fun `the second round has all six topics again`() {
        for (seed in 0..50) {
            val random = Random(seed)
            var deck = Deck()
            repeat(6) { deck = deck.draw(6, random) }
            val second = (1..6).map {
                deck = deck.draw(6, random)
                deck.current!!
            }
            assertEquals((0..5).toList(), second.sorted())
        }
    }

    @Test fun `a single topic can be drawn again and again`() {
        var deck = Deck()
        repeat(3) {
            deck = deck.draw(1)
            assertEquals(0, deck.current)
        }
    }

    @Test fun `a pile survives being saved and restored`() {
        val deck = Deck().draw(6, Random(1)).draw(6, Random(2))
        assertEquals(deck, Deck.fromList(deck.toList()))
        assertEquals(Deck(), Deck.fromList(Deck().toList()))
        assertEquals(Deck(), Deck.fromList(emptyList()))
    }

    @Test fun `a typed topic is one paragraph of at most 120 characters`() {
        assertEquals("one two", typedTopic("one\ntwo"))
        assertEquals("a".repeat(120), typedTopic("a".repeat(500)))
        // An emoji across the limit is dropped whole.
        assertEquals("a".repeat(119), typedTopic("a".repeat(119) + "\uD83D\uDE00"))
        assertEquals("a".repeat(118) + "\uD83D\uDE00", typedTopic("a".repeat(118) + "\uD83D\uDE00" + "b"))
    }

    @Test fun `the largest size that fits is found`() {
        for (limit in listOf(8, 9, 57, 99, 100)) assertEquals(limit, largestFit(8, 100) { it <= limit })
        assertEquals(8, largestFit(8, 100) { false })
        assertEquals(100, largestFit(8, 100) { true })
    }
}
