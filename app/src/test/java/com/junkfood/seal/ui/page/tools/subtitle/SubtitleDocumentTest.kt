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
        val input = "1\\r\\n00:00:01,000 --> 00:00:03,000\\r\\nHello\\r\\n"
        val result = SubtitleDocument.shiftTimestamps(input, SubtitleFormat.SRT, 1_000L)

        assertEquals(1, result.shiftedCueCount)
        assertEquals("1\\r\\n00:00:02,000 --> 00:00:04,000\\r\\nHello\\r\\n", result.content)
        assertTrue(SubtitleDocument.validate(result.content, SubtitleFormat.SRT).isValid)
    }

}
