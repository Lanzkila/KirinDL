package com.junkfood.seal.ui.page.tools.karaoke

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KaraokeLyricsTest {
    @Test
    fun parsesMetadataMultipleTimestampsAndVariableFractions() {
        val document = KaraokeLyrics.parse(
            "[ti:Song]\n[ar:Artist]\n[00:01.2][00:02.50]First line\n[00:03.456]Second line"
        )

        assertEquals(listOf("[ti:Song]", "[ar:Artist]"), document.metadata)
        assertEquals(listOf(1_200L, 2_500L, 3_456L), document.lines.map { it.timestampMs })
        assertEquals("First line", document.lines[0].text)
        assertEquals("First line", document.lines[1].text)
    }

    @Test
    fun negativeOffsetClampsAtZeroAndPositiveOffsetMovesForward() {
        val original = KaraokeLyricsDocument(
            metadata = emptyList(),
            lines = listOf(
                KaraokeLyricLine(100L, "A"),
                KaraokeLyricLine(1_000L, "B"),
            ),
        )

        val earlier = KaraokeLyrics.shift(original, -250L)
        assertEquals(listOf(0L, 750L), earlier.lines.map { it.timestampMs })

        val later = KaraokeLyrics.shift(original, 500L)
        assertEquals(listOf(600L, 1_500L), later.lines.map { it.timestampMs })
    }

    @Test
    fun serializeAndParsePreserveTimedLyrics() {
        val original = KaraokeLyricsDocument(
            metadata = listOf("[ti:Test]"),
            lines = listOf(
                KaraokeLyricLine(61_230L, "Second"),
                KaraokeLyricLine(1_010L, "First"),
            ),
        )

        val parsed = KaraokeLyrics.parse(KaraokeLyrics.serialize(original))
        assertEquals(listOf("[ti:Test]"), parsed.metadata)
        assertEquals(listOf("First", "Second"), parsed.lines.map { it.text })
        assertEquals(listOf(1_010L, 61_230L), parsed.lines.map { it.timestampMs })
    }

    @Test
    fun assOutputCreatesOrderedSubtitleEventsAndEscapesOverrideBraces() {
        val ass = KaraokeLyrics.toAss(
            KaraokeLyricsDocument(
                metadata = emptyList(),
                lines = listOf(
                    KaraokeLyricLine(1_000L, "First {line}"),
                    KaraokeLyricLine(3_500L, "Second line"),
                ),
            ),
            durationMs = 8_000L,
        )

        assertTrue(ass.contains("Dialogue: 0,0:00:01.00,0:00:03.50"))
        assertTrue(ass.contains("First （line）"))
        assertTrue(ass.contains("Dialogue: 0,0:00:03.50,0:00:08.00"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUntimedLyrics() {
        KaraokeLyrics.parse("This line does not have an LRC timestamp")
    }
}