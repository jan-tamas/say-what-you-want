package net.tamasoft.saywhatyouwant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every language must carry the whole game: a list that is short would crash a screen. */
class TextsTest {
    @Test fun `every language has the same rules, topics and choices`() {
        for (language in Language.entries) {
            val t = language.texts
            assertEquals(language.name, 4, t.rules.size)
            assertEquals(language.name, 6, t.topics.size)
            assertEquals(language.name, PRESET_SECONDS.size, t.presets.size)
            assertEquals(language.name, Bell.entries.size, t.bells.size)
            assertEquals(language.name, English.timing.size, t.timing.size)
        }
    }

    @Test fun `no text is empty`() {
        for (language in Language.entries) {
            val t = language.texts
            val all = listOf(
                t.title, t.language, t.topic, t.noTopic, t.drawTopic, t.drawAnother,
                t.writeTopic, t.writeTopicHint, t.showTopic, t.time, t.shorter,
                t.longer, t.gong, t.listen, t.volume, t.volumeHint, t.start, t.startHint, t.holdToEnd,
                t.rulesButton, t.back, t.rulesTitle, t.talkingObject, t.topicsTitle, t.timingTitle, t.topicOnScreen,
            ) + t.presets + t.bells + t.rules + t.topics + t.timing
            assertTrue(language.name, all.none { it.isBlank() })
        }
    }

    @Test fun `language codes are unique and found again`() {
        assertEquals(Language.entries.size, Language.entries.map { it.code }.toSet().size)
        for (language in Language.entries) assertEquals(language, Language.of(language.code))
        assertEquals(null, Language.of(null))
        assertEquals(null, Language.of("xx"))
    }

    @Test fun `a Czech or Slovak phone starts in Czech, any other in English`() {
        assertEquals(Language.CZECH, Language.forPhone("cs"))
        assertEquals(Language.CZECH, Language.forPhone("sk"))
        assertEquals(Language.ENGLISH, Language.forPhone("en"))
        assertEquals(Language.ENGLISH, Language.forPhone("de"))
    }

    @Test fun `the suggested times are the default and two shorter ones`() {
        assertEquals(DEFAULT_SECONDS, PRESET_SECONDS.first())
        assertEquals(PRESET_SECONDS.sortedDescending(), PRESET_SECONDS)
        assertTrue(PRESET_SECONDS.all { it in MIN_SECONDS..MAX_SECONDS })
    }
}
