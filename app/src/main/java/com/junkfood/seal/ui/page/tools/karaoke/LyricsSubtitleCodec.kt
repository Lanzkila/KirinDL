package com.junkfood.seal.ui.page.tools.karaoke

import java.util.Locale

enum class LyricsSubtitleFormat(val extension: String, val label: String) {
    LRC("lrc", "LRC"),
    SRT("srt", "SubRip (SRT)"),
    VTT("vtt", "WebVTT"),
    ASS("ass", "Advanced SubStation Alpha (ASS)"),
    SSA("ssa", "Sub Station Alpha (SSA)");

    companion object {
        fun fromExtension(fileName: String): LyricsSubtitleFormat? {
            val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return entries.firstOrNull { it.extension == extension }
        }
    }
}

/**
 * Converts subtitle files to the timestamped lyric model used by Lyrics Synchronizer.
 * Import preserves cue start times and text, but not cue end times, styling or positioning.
 */
internal object LyricsSubtitleCodec {
    private val timedCuePattern = Regex(
        """^\s*((?:\d{1,2}:)?\d{2}:\d{2}[,.]\d{1,3})\s*-->\s*((?:\d{1,2}:)?\d{2}:\d{2}[,.]\d{1,3})(?:\s+.*)?\s*$"""
    )
    private val assDialoguePattern = Regex("""(?mi)^\s*Dialogue:\s*(.*)$""")
    private val assTimePattern = Regex("""^(\d{1,2}):([0-5]\d):([0-5]\d)\.(\d{1,2})$""")
    private val assOverridePattern = Regex("""\{\\[^}]*}""")
    private val htmlTagPattern = Regex("""</?[^>]+>""")

    fun detect(fileName: String, content: String): LyricsSubtitleFormat {
        LyricsSubtitleFormat.fromExtension(fileName)?.let { return it }
        val trimmed = content.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return when {
            trimmed.startsWith("WEBVTT", ignoreCase = true) -> LyricsSubtitleFormat.VTT
            trimmed.contains("[Events]", ignoreCase = true) &&
                assDialoguePattern.containsMatchIn(trimmed) -> LyricsSubtitleFormat.ASS
            timedCuePattern.containsMatchIn(trimmed) -> LyricsSubtitleFormat.SRT
            else -> LyricsSubtitleFormat.LRC
        }
    }

    fun parse(content: String, format: LyricsSubtitleFormat): KaraokeLyricsDocument =
        when (format) {
            LyricsSubtitleFormat.LRC -> KaraokeLyrics.parse(content)
            LyricsSubtitleFormat.SRT, LyricsSubtitleFormat.VTT -> parseTimedCues(content)
            LyricsSubtitleFormat.ASS, LyricsSubtitleFormat.SSA -> parseAssCues(content)
        }

    fun serialize(document: KaraokeLyricsDocument, format: LyricsSubtitleFormat): String {
        require(document.lines.isNotEmpty()) { "No timestamped lyric lines are available" }
        return when (format) {
            LyricsSubtitleFormat.LRC -> KaraokeLyrics.serialize(document)
            LyricsSubtitleFormat.SRT -> serializeTimedCues(document, isVtt = false)
            LyricsSubtitleFormat.VTT -> serializeTimedCues(document, isVtt = true)
            LyricsSubtitleFormat.ASS -> KaraokeLyrics.toAss(document, exportDuration(document))
            LyricsSubtitleFormat.SSA -> serializeSsa(document)
        }
    }

    private fun parseTimedCues(source: String): KaraokeLyricsDocument {
        val sourceLines = source.removePrefix("\uFEFF").lines()
        val lyricLines = mutableListOf<KaraokeLyricLine>()

        sourceLines.forEachIndexed { index, line ->
            val timing = timedCuePattern.matchEntire(line) ?: return@forEachIndexed
            val startMs = parseClock(timing.groupValues[1])
            val endMs = parseClock(timing.groupValues[2])
            require(endMs > startMs) {
                "Subtitle cue on line ${index + 1} has an end time before its start time"
            }

            val textLines = mutableListOf<String>()
            var next = index + 1
            while (next < sourceLines.size) {
                val candidate = sourceLines[next]
                if (candidate.isBlank() || timedCuePattern.matches(candidate)) break
                textLines += candidate.trim()
                next++
            }

            val text = textLines.joinToString(" ").replace(htmlTagPattern, "").trim()
            if (text.isNotBlank()) lyricLines += KaraokeLyricLine(startMs, text)
        }

        require(lyricLines.isNotEmpty()) { "No valid SRT/VTT subtitle cues were found" }
        return KaraokeLyricsDocument(emptyList(), lyricLines.sortedBy { it.timestampMs })
    }

    private fun parseAssCues(source: String): KaraokeLyricsDocument {
        val eventsStart = source.indexOf("[Events]", ignoreCase = true)
        require(eventsStart >= 0) { "The ASS/SSA file has no [Events] section" }
        val events = source.substring(eventsStart)
        val formatLine = Regex("""(?im)^\s*Format:\s*(.+)$""")
            .find(events)?.groupValues?.getOrNull(1)
            ?: throw IllegalArgumentException("The ASS/SSA file has no Events Format line")
        val fields = formatLine.split(',').map(String::trim)
        val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
        val textIndex = fields.indexOfFirst { it.equals("Text", ignoreCase = true) }

        require(startIndex >= 0 && textIndex >= 0 && textIndex == fields.lastIndex) {
            "The ASS/SSA Events Format must contain Start and a final Text field"
        }

        val lyricLines = assDialoguePattern.findAll(events).mapNotNull { match ->
            val values = match.groupValues[1].split(',', limit = fields.size)
            if (values.size != fields.size) return@mapNotNull null
            val timestamp = parseAssTime(values[startIndex].trim())
            val text = values[textIndex]
                .replace(assOverridePattern, "")
                .replace("\\N", " ")
                .replace("\\n", " ")
                .replace("\\h", " ")
                .trim()
            if (timestamp == null || text.isBlank()) null else KaraokeLyricLine(timestamp, text)
        }.toList()

        require(lyricLines.isNotEmpty()) { "No valid ASS/SSA Dialogue entries were found" }
        return KaraokeLyricsDocument(emptyList(), lyricLines.sortedBy { it.timestampMs })
    }

    private fun serializeTimedCues(document: KaraokeLyricsDocument, isVtt: Boolean): String {
        val lines = document.lines.filter { it.text.isNotBlank() }.sortedBy { it.timestampMs }
        require(lines.isNotEmpty()) { "No non-empty lyric lines are available" }

        val endTimes = cueEndTimes(lines)
        return buildString {
            if (isVtt) append("WEBVTT\n\n")
            lines.forEachIndexed { index, line ->
                if (!isVtt) append(index + 1).append('\n')
                val decimal = if (isVtt) '.' else ','
                append(formatClock(line.timestampMs, decimal))
                    .append(" --> ")
                    .append(formatClock(endTimes[index], decimal))
                    .append('\n')
                append(line.text.replace('\r', ' ').replace('\n', ' '))
                append("\n\n")
            }
        }.trimEnd()
    }

    private fun serializeSsa(document: KaraokeLyricsDocument): String {
        val lines = document.lines.filter { it.text.isNotBlank() }.sortedBy { it.timestampMs }
        require(lines.isNotEmpty()) { "No non-empty lyric lines are available" }

        val endTimes = cueEndTimes(lines)
        return buildString {
            appendLine("[Script Info]")
            appendLine("ScriptType: v4.00")
            appendLine("PlayResX: 1280")
            appendLine("PlayResY: 720")
            appendLine()
            appendLine("[V4 Styles]")
            appendLine(
                "Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, " +
                    "TertiaryColour, BackColour, Bold, Italic, BorderStyle, Outline, Shadow, " +
                    "Alignment, MarginL, MarginR, MarginV, AlphaLevel, Encoding"
            )
            appendLine(
                "Style: Default,Arial,46,&H00FFFFFF,&H0000D7FF,&H00000000,&H80000000," +
                    "1,0,1,3,1,2,72,72,72,0,1"
            )
            appendLine()
            appendLine("[Events]")
            appendLine("Format: Marked, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
            lines.forEachIndexed { index, line ->
                append("Dialogue: Marked=0,")
                    .append(formatAssTime(line.timestampMs))
                    .append(',')
                    .append(formatAssTime(endTimes[index]))
                    .append(",Default,,0,0,0,,")
                    .append(sanitizeAssText(line.text))
                    .append('\n')
            }
        }.trimEnd()
    }

    private fun cueEndTimes(lines: List<KaraokeLyricLine>): LongArray {
        val endTimes = LongArray(lines.size)
        var nextGreaterTimestamp: Long? = null

        for (index in lines.indices.reversed()) {
            val start = lines[index].timestampMs.coerceAtLeast(0L)
            val immediateNext = lines.getOrNull(index + 1)?.timestampMs
            if (immediateNext != null && immediateNext > start) {
                nextGreaterTimestamp = immediateNext
            }
            endTimes[index] = nextGreaterTimestamp ?: if (
                start > Long.MAX_VALUE - DEFAULT_CUE_DURATION_MS
            ) {
                Long.MAX_VALUE
            } else {
                start + DEFAULT_CUE_DURATION_MS
            }
        }
        return endTimes
    }

    private fun exportDuration(document: KaraokeLyricsDocument): Long {
        val last = document.lines.maxOfOrNull { it.timestampMs.coerceAtLeast(0L) } ?: 0L
        return if (last > Long.MAX_VALUE - DEFAULT_CUE_DURATION_MS) {
            Long.MAX_VALUE
        } else {
            (last + DEFAULT_CUE_DURATION_MS).coerceAtLeast(1L)
        }
    }

    private fun parseClock(value: String): Long {
        val clock = value.replace(',', '.')
        val pieces = clock.substringBefore('.').split(':')
        require(pieces.size == 2 || pieces.size == 3) { "Unsupported subtitle timestamp: $value" }
        val fraction = clock.substringAfter('.', "")
        val fractionMs = fraction.padEnd(3, '0').take(3).toLongOrNull() ?: 0L

        val hours: Long
        val minutes: Long
        val seconds: Long
        if (pieces.size == 3) {
            hours = pieces[0].toLong()
            minutes = pieces[1].toLong()
            seconds = pieces[2].toLong()
        } else {
            hours = 0L
            minutes = pieces[0].toLong()
            seconds = pieces[1].toLong()
        }
        require(minutes in 0..59 && seconds in 0..59) { "Invalid subtitle timestamp: $value" }
        return ((hours * 60L + minutes) * 60L + seconds) * 1_000L + fractionMs
    }

    private fun parseAssTime(value: String): Long? {
        val match = assTimePattern.matchEntire(value) ?: return null
        val hours = match.groupValues[1].toLongOrNull() ?: return null
        val minutes = match.groupValues[2].toLongOrNull() ?: return null
        val seconds = match.groupValues[3].toLongOrNull() ?: return null
        val centiseconds = match.groupValues[4].toLongOrNull() ?: return null
        return ((hours * 60L + minutes) * 60L + seconds) * 1_000L + centiseconds * 10L
    }

    private fun formatClock(timestampMs: Long, decimal: Char): String {
        val safe = timestampMs.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe / 60_000L) % 60L
        val seconds = (safe / 1_000L) % 60L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, decimal, millis)
    }

    private fun formatAssTime(timestampMs: Long): String {
        val centiseconds = timestampMs.coerceAtLeast(0L) / 10L
        val hours = centiseconds / 360_000L
        val minutes = (centiseconds / 6_000L) % 60L
        val seconds = (centiseconds / 100L) % 60L
        val fraction = centiseconds % 100L
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, fraction)
    }

    private fun sanitizeAssText(text: String): String = text
        .replace('\\', ' ')
        .replace('{', '（')
        .replace('}', '）')
        .replace('\r', ' ')
        .replace('\n', ' ')

    private const val DEFAULT_CUE_DURATION_MS = 3_000L
}
