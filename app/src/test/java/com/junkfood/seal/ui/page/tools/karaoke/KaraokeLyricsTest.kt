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

    @Test
    fun importsSrtCuesAndExportsBackToSrt() {
        val source = "1\n00:00:01,000 --> 00:00:03,000\nFirst line\n\n" +
            "2\n00:00:04,500 --> 00:00:06,000\nSecond line"
        val parsed = LyricsSubtitleCodec.parse(source, LyricsSubtitleFormat.SRT)

        assertEquals(listOf(1_000L, 4_500L), parsed.lines.map { it.timestampMs })
        assertEquals(listOf("First line", "Second line"), parsed.lines.map { it.text })

        val exported = LyricsSubtitleCodec.serialize(parsed, LyricsSubtitleFormat.SRT)
        assertTrue(exported.contains("00:00:01,000 --> 00:00:04,500"))
        assertTrue(exported.contains("00:00:04,500 --> 00:00:07,500"))
    }

    @Test
    fun importsWebVttAndExportsWebVttHeader() {
        val parsed = LyricsSubtitleCodec.parse(
            "WEBVTT\n\nintro\n00:01.200 --> 00:03.000 align:start\nHello there",
            LyricsSubtitleFormat.VTT,
        )

        assertEquals(1_200L, parsed.lines.single().timestampMs)
        assertTrue(
            LyricsSubtitleCodec.serialize(parsed, LyricsSubtitleFormat.VTT)
                .startsWith("WEBVTT\n\n")
        )
    }

    @Test
    fun importsAssDialogueAndPreservesCommaInLyricText() {
        val source = "[Events]\n" +
            "Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: 0,0:00:01.20,0:00:03.00,Default,,0,0,0,,Hello, world"
        val parsed = LyricsSubtitleCodec.parse(source, LyricsSubtitleFormat.ASS)

        assertEquals(1_200L, parsed.lines.single().timestampMs)
        assertEquals("Hello, world", parsed.lines.single().text)
        val exported = LyricsSubtitleCodec.serialize(parsed, LyricsSubtitleFormat.ASS)
        assertTrue(exported.contains("Dialogue: 0,0:00:01.20,0:00:04.20"))
    }

    @Test
    fun importsSsaMarkedDialogueAndExportsLegacySsaHeader() {
        val source = "[Events]\n" +
            "Format: Marked, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: Marked=0,0:00:02.30,0:00:04.00,Default,,0,0,0,,SSA line"
        val parsed = LyricsSubtitleCodec.parse(source, LyricsSubtitleFormat.SSA)

        assertEquals(2_300L, parsed.lines.single().timestampMs)
        val exported = LyricsSubtitleCodec.serialize(parsed, LyricsSubtitleFormat.SSA)
        assertTrue(exported.contains("ScriptType: v4.00"))
        assertTrue(exported.contains("[V4 Styles]"))
        assertTrue(exported.contains("Dialogue: Marked=0,0:00:02.30"))
    }

    @Test
    fun detectsSubtitleFormatFromExtensionAndHeader() {
        assertEquals(LyricsSubtitleFormat.SRT, LyricsSubtitleCodec.detect("song.srt", ""))
        assertEquals(LyricsSubtitleFormat.VTT, LyricsSubtitleCodec.detect("unknown.txt", "WEBVTT\n"))
        assertEquals(LyricsSubtitleFormat.LRC, LyricsSubtitleCodec.detect("song.lrc", "[00:01.00]Line"))
    }


    @Test
    fun exportsAllSrtCuesThatShareTheSameTimestamp() {
        val document = KaraokeLyricsDocument(
            metadata = emptyList(),
            lines = listOf(
                KaraokeLyricLine(1_000L, "First"),
                KaraokeLyricLine(1_000L, "Second"),
                KaraokeLyricLine(4_000L, "Third"),
            ),
        )
        val exported = LyricsSubtitleCodec.serialize(document, LyricsSubtitleFormat.SRT)

        assertEquals(
            2,
            exported.lineSequence().count { it == "00:00:01,000 --> 00:00:04,000" },
        )
    }

    @Test
    fun assVideoOutputRetainsSimultaneousLyricLines() {
        val document = KaraokeLyricsDocument(
            metadata = emptyList(),
            lines = listOf(
                KaraokeLyricLine(1_000L, "First"),
                KaraokeLyricLine(1_000L, "Second"),
                KaraokeLyricLine(3_500L, "Third"),
            ),
        )
        val ass = KaraokeLyrics.toAss(document, durationMs = 8_000L)
        val dialogueLines = ass.lineSequence().filter { it.startsWith("Dialogue:") }.toList()

        assertEquals(3, dialogueLines.size)
        assertTrue(dialogueLines.take(2).all { it.contains(",0:00:03.50,") })
    }


    @Test
    fun stripsAssOverrideTagsWhenImportingLyricText() {
        val source = "[Events]\n" +
            "Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: 0,0:00:01.00,0:00:03.00,Default,,0,0,0,,Hello, {\\i1}world{\\i0}"
        val parsed = LyricsSubtitleCodec.parse(source, LyricsSubtitleFormat.ASS)

        assertEquals("Hello, world", parsed.lines.single().text)
    }

    @Test
    fun stripsWebVttMarkupFromLyricsText() {
        val source = "WEBVTT\n\n00:01.000 --> 00:03.000\n<i>Hello</i> there"
        val parsed = LyricsSubtitleCodec.parse(source, LyricsSubtitleFormat.VTT)

        assertEquals("Hello there", parsed.lines.single().text)
    }

}