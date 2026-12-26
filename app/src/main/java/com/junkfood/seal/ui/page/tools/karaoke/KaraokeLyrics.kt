package com.junkfood.seal.ui.page.tools.karaoke

data class KaraokeLyricLine(val timestampMs: Long, val text: String)

data class KaraokeLyricsDocument(
    val metadata: List<String>,
    val lines: List<KaraokeLyricLine>,
)

object KaraokeLyrics {
    private val timestampAtStart =
        Regex("""^\[(\d{1,3}):([0-5]\d)(?:[.:](\d{1,3}))?]""")
    private val timestampValue =
        Regex("""^(\d{1,3}):([0-5]\d)(?:[.:](\d{1,3}))?$""")
    private val metadataTag = Regex("""^\[[A-Za-z][A-Za-z0-9_-]*:.*]$""")

    fun parseTimestamp(value: String): Long {
        val match = timestampValue.matchEntire(value.trim())
            ?: throw IllegalArgumentException("Use timestamp format mm:ss.xx")
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        val milliseconds = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return (minutes * 60L + seconds) * 1_000L + milliseconds
    }

    fun parse(source: String): KaraokeLyricsDocument {
        require(source.isNotBlank()) { "The LRC document is empty" }
        val metadata = mutableListOf<String>()
        val lines = mutableListOf<KaraokeLyricLine>()

        source.removePrefix("\uFEFF").lineSequence().forEachIndexed { index, rawLine ->
            var remaining = rawLine.trim()
            if (remaining.isBlank()) return@forEachIndexed

            val timestamps = mutableListOf<Long>()
            while (remaining.startsWith("[")) {
                val match = timestampAtStart.find(remaining) ?: break
                val fraction = match.groupValues[3]
                val value = match.groupValues[1] + ":" + match.groupValues[2] +
                    if (fraction.isNotBlank()) "." + fraction else ""
                timestamps += parseTimestamp(value)
                remaining = remaining.substring(match.range.last + 1)
            }

            if (timestamps.isEmpty()) {
                if (metadataTag.matches(remaining)) {
                    metadata += remaining
                } else {
                    throw IllegalArgumentException(
                        "Line " + (index + 1) + " has no valid LRC timestamp or metadata tag"
                    )
                }
            } else {
                val text = remaining.trimStart()
                timestamps.forEach { timestamp ->
                    lines += KaraokeLyricLine(timestamp, text)
                }
            }
        }

        require(lines.isNotEmpty()) { "No timestamped lyric lines were found" }
        return KaraokeLyricsDocument(metadata.distinct(), lines.sortedBy { it.timestampMs })
    }

    fun shift(document: KaraokeLyricsDocument, deltaMs: Long): KaraokeLyricsDocument {
        val shifted = document.lines.map { line ->
            val next = when {
                deltaMs == Long.MIN_VALUE -> 0L
                deltaMs < 0L && line.timestampMs < -deltaMs -> 0L
                deltaMs > 0L && line.timestampMs > Long.MAX_VALUE - deltaMs -> Long.MAX_VALUE
                else -> (line.timestampMs + deltaMs).coerceAtLeast(0L)
            }
            line.copy(timestampMs = next)
        }.sortedBy { it.timestampMs }
        return document.copy(lines = shifted)
    }

    fun serialize(document: KaraokeLyricsDocument): String = buildString {
        document.metadata.forEach { append(it).append('\n') }
        document.lines.sortedBy { it.timestampMs }.forEach { line ->
            append('[').append(formatTimestamp(line.timestampMs)).append(']')
            append(line.text.replace('\r', ' ').replace('\n', ' '))
            append('\n')
        }
    }.trimEnd()

    fun formatTimestamp(timestampMs: Long): String {
        val safe = timestampMs.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe / 1_000L) % 60L
        val centiseconds = (safe % 1_000L) / 10L
        return minutes.toString().padStart(2, '0') + ":" +
            seconds.toString().padStart(2, '0') + "." +
            centiseconds.toString().padStart(2, '0')
    }

    fun toAss(document: KaraokeLyricsDocument, durationMs: Long): String {
        require(durationMs > 0L) { "Audio duration is unavailable" }
        val validLines = document.lines
            .filter { it.timestampMs < durationMs && it.text.isNotBlank() }
            .sortedBy { it.timestampMs }
        require(validLines.isNotEmpty()) { "No lyric lines fall within the audio duration" }

        // Lines sharing a timestamp remain visible until the next strictly later lyric.
        val endTimes = LongArray(validLines.size)
        var nextGreaterTimestamp: Long? = null
        for (index in validLines.indices.reversed()) {
            val start = validLines[index].timestampMs
            val immediateNext = validLines.getOrNull(index + 1)?.timestampMs
            if (immediateNext != null && immediateNext > start) {
                nextGreaterTimestamp = immediateNext
            }
            endTimes[index] = minOf(nextGreaterTimestamp ?: durationMs, durationMs)
        }

        return buildString {
            appendLine("[Script Info]")
            appendLine("ScriptType: v4.00+")
            appendLine("PlayResX: 1280")
            appendLine("PlayResY: 720")
            appendLine("ScaledBorderAndShadow: yes")
            appendLine("WrapStyle: 2")
            appendLine()
            appendLine("[V4+ Styles]")
            appendLine(
                "Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, " +
                    "OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, " +
                    "ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, " +
                    "Alignment, MarginL, MarginR, MarginV, Encoding"
            )
            appendLine(
                "Style: Default,Arial,46,&H00FFFFFF,&H0000D7FF,&H00101010," +
                    "&H80000000,1,0,0,0,100,100,0,0,1,3,1,2,72,72,72,1"
            )
            appendLine()
            appendLine("[Events]")
            appendLine("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
            validLines.forEachIndexed { index, line ->
                val end = endTimes[index]
                if (end > line.timestampMs) {
                    append("Dialogue: 0,")
                    append(formatAssTime(line.timestampMs))
                    append(',')
                    append(formatAssTime(end))
                    append(",Default,,0,0,0,,")
                    append(
                        line.text.replace('\\', ' ')
                            .replace('{', '（')
                            .replace('}', '）')
                            .replace('\r', ' ')
                            .replace('\n', ' ')
                    )
                    append('\n')
                }
            }
        }
    }

    private fun formatAssTime(timestampMs: Long): String {
        val centiseconds = timestampMs.coerceAtLeast(0L) / 10L
        val hours = centiseconds / 360_000L
        val minutes = (centiseconds / 6_000L) % 60L
        val seconds = (centiseconds / 100L) % 60L
        val fraction = centiseconds % 100L
        return hours.toString() + ":" +
            minutes.toString().padStart(2, '0') + ":" +
            seconds.toString().padStart(2, '0') + "." +
            fraction.toString().padStart(2, '0')
    }
}