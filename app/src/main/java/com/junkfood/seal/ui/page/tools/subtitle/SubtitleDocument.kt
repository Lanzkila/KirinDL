package com.junkfood.seal.ui.page.tools.subtitle

import java.util.Locale

internal enum class SubtitleFormat(val extension: String) {
    SRT("srt"),
    VTT("vtt"),
    ASS("ass"),
    SSA("ssa");

    companion object {
        fun fromFileName(fileName: String): SubtitleFormat? {
            val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return entries.firstOrNull { it.extension == extension }
        }
    }
}

internal data class SubtitleValidation(
    val isValid: Boolean,
    val cueCount: Int,
    val message: String,
)

internal data class SubtitleShiftResult(
    val content: String,
    val shiftedCueCount: Int,
)

internal object SubtitleDocument {
    private val timedCuePattern = Regex(
        """(?m)^(\s*)((?:\d{1,2}:)?\d{2}:\d{2})([,.])(\d{3})(\s*-->\s*)((?:\d{1,2}:)?\d{2}:\d{2})([,.])(\d{3})([^\n]*)$"""
    )
    private val assDialoguePattern = Regex("""(?mi)^[ \t]*Dialogue:[^\r\n]*""")
    private val assTimePattern = Regex("""^(\d+):(\d{2}):(\d{2})\.(\d{2})$""")

    fun validate(content: String, format: SubtitleFormat): SubtitleValidation {
        if (content.isBlank()) return SubtitleValidation(false, 0, "The subtitle document is empty.")

        return when (format) {
            SubtitleFormat.SRT, SubtitleFormat.VTT -> {
                val timingLines = content.lineSequence().filter { it.contains("-->") }.toList()
                val validCueCount = timingLines.count { timedCuePattern.matches(it) }
                val malformedCount = timingLines.size - validCueCount
                when {
                    validCueCount == 0 ->
                        SubtitleValidation(false, 0, "No valid subtitle timing lines were found.")
                    malformedCount > 0 ->
                        SubtitleValidation(false, validCueCount, "$validCueCount cue(s) found; $malformedCount timing line(s) need correction.")
                    else ->
                        SubtitleValidation(true, validCueCount, "$validCueCount subtitle cue(s) detected.")
                }
            }

            SubtitleFormat.ASS, SubtitleFormat.SSA -> {
                val dialogueLines = assDialoguePattern.findAll(content).map { it.value }.toList()
                val fields = eventFormatFields(content)
                val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
                val endIndex = fields.indexOfFirst { it.equals("End", ignoreCase = true) }
                val validCueCount = if (startIndex >= 0 && endIndex >= 0) {
                    dialogueLines.count { parseAssDialogue(it, fields, startIndex, endIndex) != null }
                } else 0
                val malformedCount = dialogueLines.size - validCueCount
                when {
                    dialogueLines.isEmpty() ->
                        SubtitleValidation(false, 0, "No ASS/SSA Dialogue entries were found.")
                    validCueCount == 0 ->
                        SubtitleValidation(false, 0, "The Events Format or Dialogue timing fields are invalid.")
                    malformedCount > 0 ->
                        SubtitleValidation(false, validCueCount, "$validCueCount cue(s) found; $malformedCount Dialogue line(s) need correction.")
                    else ->
                        SubtitleValidation(true, validCueCount, "$validCueCount subtitle cue(s) detected.")
                }
            }
        }
    }

    fun shiftTimestamps(content: String, format: SubtitleFormat, offsetMs: Long): SubtitleShiftResult {
        if (offsetMs == 0L || content.isEmpty()) return SubtitleShiftResult(content, 0)
        return when (format) {
            SubtitleFormat.SRT, SubtitleFormat.VTT -> {
                var shiftedCount = 0
                val updated = timedCuePattern.replace(content) { match ->
                    val start = parseClock(match.groupValues[2], match.groupValues[4])
                    val end = parseClock(match.groupValues[6], match.groupValues[8])
                    if (start == null || end == null) match.value else {
                        shiftedCount++
                        match.groupValues[1] +
                            formatClock(shift(start, offsetMs), match.groupValues[2].count { it == ':' } == 2, match.groupValues[3]) +
                            match.groupValues[5] +
                            formatClock(shift(end, offsetMs), match.groupValues[6].count { it == ':' } == 2, match.groupValues[7]) +
                            match.groupValues[9]
                    }
                }
                SubtitleShiftResult(updated, shiftedCount)
            }
            SubtitleFormat.ASS, SubtitleFormat.SSA -> shiftAssTimestamps(content, offsetMs)
        }
    }

    fun appendCue(content: String, format: SubtitleFormat): String {
        val base = content.trimEnd()
        val separator = if (base.isEmpty()) "" else "\n\n"
        return when (format) {
            SubtitleFormat.SRT -> {
                val nextNumber = timedCuePattern.findAll(content).count() + 1
                "$base$separator$nextNumber\n00:00:00,000 --> 00:00:03,000\nNew subtitle"
            }
            SubtitleFormat.VTT -> {
                val header = if (base.isEmpty()) "WEBVTT\n\n" else "$base$separator"
                "${header}00:00:00.000 --> 00:00:03.000\nNew subtitle"
            }
            SubtitleFormat.ASS, SubtitleFormat.SSA -> appendAssCue(base, format)
        }
    }

    fun convertFormat(
        content: String,
        sourceFormat: SubtitleFormat,
        targetFormat: SubtitleFormat,
    ): String {
        if (sourceFormat == targetFormat || content.isBlank()) return content

        val cues = when (sourceFormat) {
            SubtitleFormat.SRT, SubtitleFormat.VTT -> parseTimedCues(content)
            SubtitleFormat.ASS, SubtitleFormat.SSA -> parseAssCues(content)
        }
        if (cues.isEmpty()) {
            throw IllegalArgumentException(
                "No valid subtitle cues could be converted from ${sourceFormat.extension.uppercase(Locale.ROOT)}."
            )
        }

        return when (targetFormat) {
            SubtitleFormat.SRT -> cues.mapIndexed { index, cue ->
                "${index + 1}\n" +
                    "${formatClock(cue.startMs, includeHours = true, separator = ",")} --> ${formatClock(cue.endMs, includeHours = true, separator = ",")}\n" +
                    cue.text
            }.joinToString("\n\n") + "\n"

            SubtitleFormat.VTT -> "WEBVTT\n\n" + cues.joinToString("\n\n") { cue ->
                "${formatClock(cue.startMs, includeHours = true, separator = ".")} --> ${formatClock(cue.endMs, includeHours = true, separator = ".")}\n" +
                    cue.text
            } + "\n"

            SubtitleFormat.ASS -> createAssDocument(cues, useAdvancedFormat = true)
            SubtitleFormat.SSA -> createAssDocument(cues, useAdvancedFormat = false)
        }
    }

    private data class SubtitleCue(
        val startMs: Long,
        val endMs: Long,
        val text: String,
    )

    private fun parseTimedCues(content: String): List<SubtitleCue> {
        val lines = content.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val cues = ArrayList<SubtitleCue>()
        var lineIndex = 0

        while (lineIndex < lines.size) {
            val match = timedCuePattern.matchEntire(lines[lineIndex])
            if (match == null) {
                lineIndex++
                continue
            }

            val startMs = parseClock(match.groupValues[2], match.groupValues[4])
            val endMs = parseClock(match.groupValues[6], match.groupValues[8])
            val cueLines = ArrayList<String>()
            lineIndex++

            while (lineIndex < lines.size && lines[lineIndex].isNotBlank()) {
                cueLines += lines[lineIndex]
                lineIndex++
            }
            while (lineIndex < lines.size && lines[lineIndex].isBlank()) {
                lineIndex++
            }

            if (startMs != null && endMs != null && endMs >= startMs) {
                cues += SubtitleCue(
                    startMs = startMs,
                    endMs = endMs,
                    text = cueLines.joinToString("\n"),
                )
            }
        }
        return cues
    }

    private fun parseAssCues(content: String): List<SubtitleCue> {
        val fields = eventFormatFields(content)
        val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
        val endIndex = fields.indexOfFirst { it.equals("End", ignoreCase = true) }
        val textIndex = fields.indexOfFirst { it.equals("Text", ignoreCase = true) }
        if (startIndex < 0 || endIndex < 0 || textIndex < 0) return emptyList()

        return assDialoguePattern.findAll(content).mapNotNull { match ->
            val parsed = parseAssDialogue(match.value, fields, startIndex, endIndex) ?: return@mapNotNull null
            val values = parsed.second
            val start = parseAssTime(values[startIndex].trim()) ?: return@mapNotNull null
            val end = parseAssTime(values[endIndex].trim()) ?: return@mapNotNull null
            if (end < start) return@mapNotNull null

            SubtitleCue(
                startMs = start,
                endMs = end,
                text = values[textIndex]
                    .replace(Regex("""\{\\[^}]*}"""), "")
                    .replace("\\N", "\n")
                    .replace("\\n", "\n")
                    .replace("\\h", " "),
            )
        }.toList()
    }

    private fun createAssDocument(cues: List<SubtitleCue>, useAdvancedFormat: Boolean): String {
        val styleSection = if (useAdvancedFormat) {
            """
            [V4+ Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
            Style: Default,Arial,48,&H00FFFFFF,&H0000FFFF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2,1,2,10,10,30,1
            """.trimIndent()
        } else {
            """
            [V4 Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, TertiaryColour, BackColour, Bold, Italic, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, AlphaLevel, Encoding
            Style: Default,Arial,48,16777215,65535,0,0,0,0,1,2,1,2,10,10,30,0,1
            """.trimIndent()
        }
        val scriptType = if (useAdvancedFormat) "v4.00+" else "v4.00"
        val eventField = if (useAdvancedFormat) "Layer" else "Marked"
        val dialogueMarker = if (useAdvancedFormat) "0" else "Marked=0"
        val dialogues = cues.joinToString("\n") { cue ->
            val start = formatAssTime(cue.startMs)
            val end = formatAssTime(cue.endMs)
            val text = cue.text
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace("\n", "\\N")
            "Dialogue: $dialogueMarker,$start,$end,Default,,0,0,0,,$text"
        }

        return buildString {
            appendLine("[Script Info]")
            appendLine("; Generated by KirinDL Subtitle Editor")
            appendLine("ScriptType: $scriptType")
            appendLine("PlayResX: 1920")
            appendLine("PlayResY: 1080")
            appendLine("ScaledBorderAndShadow: yes")
            appendLine()
            appendLine(styleSection)
            appendLine()
            appendLine("[Events]")
            appendLine("Format: $eventField, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
            if (dialogues.isNotEmpty()) appendLine(dialogues)
        }
    }

    private fun shiftAssTimestamps(content: String, offsetMs: Long): SubtitleShiftResult {
        val fields = eventFormatFields(content)
        val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
        val endIndex = fields.indexOfFirst { it.equals("End", ignoreCase = true) }
        if (startIndex < 0 || endIndex < 0) return SubtitleShiftResult(content, 0)

        var shiftedCount = 0
        val updated = assDialoguePattern.replace(content) { match ->
            val parsed = parseAssDialogue(match.value, fields, startIndex, endIndex)
            if (parsed == null) match.value else {
                val (prefix, values) = parsed
                values[startIndex] = replaceAssTimePadding(
                    values[startIndex],
                    formatAssTime(shift(parseAssTime(values[startIndex].trim())!!, offsetMs)),
                )
                values[endIndex] = replaceAssTimePadding(
                    values[endIndex],
                    formatAssTime(shift(parseAssTime(values[endIndex].trim())!!, offsetMs)),
                )
                shiftedCount++
                "$prefix${values.joinToString(",")}"
            }
        }
        return SubtitleShiftResult(updated, shiftedCount)
    }

    private fun parseAssDialogue(
        line: String,
        fields: List<String>,
        startIndex: Int,
        endIndex: Int,
    ): Pair<String, MutableList<String>>? {
        val colon = line.indexOf(':')
        if (colon < 0) return null
        val prefix = line.substring(0, colon + 1)
        val payload = line.substring(colon + 1)
        val indentation = payload.takeWhile { it.isWhitespace() }
        val values = payload.trimStart().split(',', limit = fields.size).toMutableList()
        if (values.size != fields.size) return null
        if (parseAssTime(values[startIndex].trim()) == null || parseAssTime(values[endIndex].trim()) == null) return null
        return (prefix + indentation) to values
    }

    private fun eventFormatFields(content: String): List<String> {
        val eventsStart = content.indexOf("[Events]", ignoreCase = true)
        val eventsContent = if (eventsStart >= 0) content.substring(eventsStart) else content
        val formatLine = Regex("""(?im)^\s*Format:\s*(.+)$""").find(eventsContent)
            ?.groupValues?.getOrNull(1) ?: return emptyList()
        return formatLine.split(',').map(String::trim).filter(String::isNotEmpty)
    }

    private fun appendAssCue(content: String, format: SubtitleFormat): String {
        val fields = eventFormatFields(content)
        if (fields.isEmpty()) {
            if (content.isEmpty()) {
                return createAssDocument(
                    cues = listOf(SubtitleCue(0L, 3_000L, "New subtitle")),
                    useAdvancedFormat = format == SubtitleFormat.ASS,
                )
            }
            throw IllegalArgumentException("The ASS/SSA Events Format line is missing.")
        }

        val startIndex = fields.indexOfFirst { it.equals("Start", ignoreCase = true) }
        val endIndex = fields.indexOfFirst { it.equals("End", ignoreCase = true) }
        val textIndex = fields.indexOfFirst { it.equals("Text", ignoreCase = true) }
        if (startIndex < 0 || endIndex < 0 || textIndex < 0) {
            throw IllegalArgumentException("The ASS/SSA Events Format must include Start, End and Text fields.")
        }

        val values = fields.map { field ->
            when (field.lowercase(Locale.ROOT)) {
                "layer" -> "0"
                "marked" -> "Marked=0"
                "marginl", "marginr", "marginv" -> "0"
                "start" -> "0:00:00.00"
                "end" -> "0:00:03.00"
                "style" -> "Default"
                "text" -> "New subtitle"
                else -> ""
            }
        }
        val line = "Dialogue: " + values.joinToString(",")
        return if (content.isEmpty()) line else "$content\n$line"
    }

    private fun parseClock(clock: String, milliseconds: String): Long? {
        val pieces = clock.split(':')
        if (pieces.size !in 2..3) return null
        val values = pieces.map { it.toLongOrNull() }
        if (values.any { it == null }) return null

        val hours: Long
        val minutes: Long
        val seconds: Long
        if (pieces.size == 3) {
            hours = values[0]!!
            minutes = values[1]!!
            seconds = values[2]!!
        } else {
            hours = 0L
            minutes = values[0]!!
            seconds = values[1]!!
        }
        val millis = milliseconds.toLongOrNull() ?: return null
        if (minutes > 59 || seconds > 59 || millis > 999) return null
        return ((hours * 60 + minutes) * 60 + seconds) * 1_000 + millis
    }

    private fun parseAssTime(value: String): Long? {
        val match = assTimePattern.matchEntire(value) ?: return null
        val hours = match.groupValues[1].toLongOrNull() ?: return null
        val minutes = match.groupValues[2].toLongOrNull() ?: return null
        val seconds = match.groupValues[3].toLongOrNull() ?: return null
        val centiseconds = match.groupValues[4].toLongOrNull() ?: return null
        if (minutes > 59 || seconds > 59 || centiseconds > 99) return null
        return ((hours * 60 + minutes) * 60 + seconds) * 1_000 + centiseconds * 10
    }

    private fun formatClock(valueMs: Long, includeHours: Boolean, separator: String): String {
        val safeValue = valueMs.coerceAtLeast(0)
        val hours = safeValue / 3_600_000
        val minutes = (safeValue % 3_600_000) / 60_000
        val seconds = (safeValue % 60_000) / 1_000
        val millis = safeValue % 1_000
        val clock = if (includeHours) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", hours * 60 + minutes, seconds)
        }
        return clock + separator + String.format(Locale.US, "%03d", millis)
    }

    private fun formatAssTime(valueMs: Long): String {
        val safeValue = valueMs.coerceAtLeast(0)
        val hours = safeValue / 3_600_000
        val minutes = (safeValue % 3_600_000) / 60_000
        val seconds = (safeValue % 60_000) / 1_000
        val centiseconds = (safeValue % 1_000) / 10
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds)
    }

    private fun replaceAssTimePadding(original: String, replacement: String): String {
        val leading = original.takeWhile { it.isWhitespace() }
        val trailing = original.takeLastWhile { it.isWhitespace() }
        return leading + replacement + trailing
    }

    private fun shift(valueMs: Long, offsetMs: Long): Long {
        val shifted = when {
            offsetMs > 0 && valueMs > Long.MAX_VALUE - offsetMs -> Long.MAX_VALUE
            offsetMs < 0 && valueMs < Long.MIN_VALUE - offsetMs -> Long.MIN_VALUE
            else -> valueMs + offsetMs
        }
        return shifted.coerceAtLeast(0L)
    }
}
