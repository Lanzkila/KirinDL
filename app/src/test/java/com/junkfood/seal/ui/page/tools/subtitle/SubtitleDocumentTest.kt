package com.junkfood.seal.ui.page.tools.subtitle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleDocumentTest {
    @Test
    fun shiftsSrtStartAndEndTimesWithoutChangingCueText() {
        val input = "1\n00:00:01,000 --> 00:00:03,500\nHello world\n"
        val result = SubtitleDocument.shiftTimestamps(input, SubtitleFormat.SRT, 1_000L)
        assertEquals(1, result.shiftedCueCount)
        assertEquals("1\n00:00:02,000 --> 00:00:04,500\nHello world\n", result.content)
    }

    @Test
    fun shiftsWebVttTimestampsAndPreservesCueSettings() {
        val input = "WEBVTT\n\n00:01.000 --> 00:03.000 align:start\nHello\n"
        val result = SubtitleDocument.shiftTimestamps(input, SubtitleFormat.VTT, 500L)
        assertEquals(1, result.shiftedCueCount)
        assertTrue(result.content.contains("00:01.500 --> 00:03.500 align:start"))
    }

    @Test
    fun shiftsAssDialogueUsingEventsFormatAndPreservesCommaInText() {
        val input = "[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" +
            "Dialogue: 0,0:00:01.00,0:00:03.00,Default,,0,0,0,,Hello, world\n"
        val result = SubtitleDocument.shiftTimestamps(input, SubtitleFormat.ASS, 1_000L)
        assertEquals(1, result.shiftedCueCount)
        assertTrue(result.content.contains("Dialogue: 0,0:00:02.00,0:00:04.00,Default,,0,0,0,,Hello, world"))
    }

    @Test
    fun appendsValidSrtCueToAnEmptyDocument() {
        val result = SubtitleDocument.appendCue("", SubtitleFormat.SRT)
        assertTrue(result.contains("00:00:00,000 --> 00:00:03,000"))
        assertTrue(SubtitleDocument.validate(result, SubtitleFormat.SRT).isValid)
    }

    @Test
    fun validatesMalformedSrtTimingLines() {
        val validation = SubtitleDocument.validate(
            "1\n00:00:01 --> 00:00:02\nMissing milliseconds",
            SubtitleFormat.SRT,
        )
        assertFalse(validation.isValid)
        assertEquals(0, validation.cueCount)
    }
    @Test
    fun shiftsSrtTimestampsAndPreservesWindowsLineEndings() {
        val input = "1\r\n00:00:01,000 --> 00:00:03,000\r\nHello\r\n"
        val result = SubtitleDocument.shiftTimestamps(input, SubtitleFormat.SRT, 1_000L)

        assertEquals(1, result.shiftedCueCount)
        assertEquals("1\r\n00:00:02,000 --> 00:00:04,000\r\nHello\r\n", result.content)
        assertTrue(SubtitleDocument.validate(result.content, SubtitleFormat.SRT).isValid)
    }

    @Test
    fun appendsValidAssCueToAnEmptyDocument() {
        val result = SubtitleDocument.appendCue("", SubtitleFormat.ASS)
        assertTrue(result.contains("[V4+ Styles]"))
        assertTrue(SubtitleDocument.validate(result, SubtitleFormat.ASS).isValid)
    }

    @Test
    fun appendsValidSsaCueToAnEmptyDocument() {
        val result = SubtitleDocument.appendCue("", SubtitleFormat.SSA)
        assertTrue(result.contains("[V4 Styles]"))
        assertTrue(result.contains("Dialogue: Marked=0,"))
        assertTrue(SubtitleDocument.validate(result, SubtitleFormat.SSA).isValid)
    }

    @Test
    fun convertsSrtToVttAndPreservesCueTextAndTiming() {
        val srt = "1\n00:00:01,200 --> 00:00:03,400\nHello again\n\n"
        val vtt = SubtitleDocument.convertFormat(srt, SubtitleFormat.SRT, SubtitleFormat.VTT)

        assertTrue(vtt.startsWith("WEBVTT\n\n"))
        assertTrue(vtt.contains("00:00:01.200 --> 00:00:03.400"))
        assertTrue(vtt.contains("Hello again"))
        assertTrue(SubtitleDocument.validate(vtt, SubtitleFormat.VTT).isValid)

        val restored = SubtitleDocument.convertFormat(vtt, SubtitleFormat.VTT, SubtitleFormat.SRT)
        assertTrue(restored.contains("00:00:01,200 --> 00:00:03,400"))
        assertTrue(restored.contains("Hello again"))
    }

    @Test
    fun convertsSrtToAssAndBackWithAValidEventsSection() {
        val srt = "1\n00:00:01,230 --> 00:00:03,450\nHello, world\n"
        val ass = SubtitleDocument.convertFormat(srt, SubtitleFormat.SRT, SubtitleFormat.ASS)

        assertTrue(ass.contains("[V4+ Styles]"))
        assertTrue(ass.contains("[Events]"))
        assertTrue(ass.contains("Dialogue: 0,0:00:01.23,0:00:03.45"))
        assertTrue(SubtitleDocument.validate(ass, SubtitleFormat.ASS).isValid)

        val restored = SubtitleDocument.convertFormat(ass, SubtitleFormat.ASS, SubtitleFormat.SRT)
        assertTrue(restored.contains("00:00:01,230 --> 00:00:03,450"))
        assertTrue(restored.contains("Hello, world"))
    }

    @Test
    fun convertsSrtToSsaUsingLegacyStyleSection() {
        val srt = "1\n00:00:01,000 --> 00:00:02,000\nLegacy subtitle\n"
        val ssa = SubtitleDocument.convertFormat(srt, SubtitleFormat.SRT, SubtitleFormat.SSA)

        assertTrue(ssa.contains("ScriptType: v4.00"))
        assertTrue(ssa.contains("[V4 Styles]"))
        assertTrue(ssa.contains("Format: Marked, Start, End"))
        assertTrue(ssa.contains("Dialogue: Marked=0,"))
        assertTrue(SubtitleDocument.validate(ssa, SubtitleFormat.SSA).isValid)
    }

    @Test
    fun keepsBlankDocumentWhenChangingItsSelectedFormat() {
        SubtitleFormat.entries.forEach { target ->
            assertEquals(
                "",
                SubtitleDocument.convertFormat("", SubtitleFormat.SRT, target),
            )
        }
    }

}
