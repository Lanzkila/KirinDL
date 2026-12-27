package com.junkfood.seal.ui.page.tools.subtitle

import java.io.File
import java.io.IOException

internal object SubtitleOutputFiles {
    private const val MAX_UNIQUE_NAME_ATTEMPTS = 10_000

    fun createUniqueFile(directory: File, suggestedFileName: String): File {
        val (baseName, extension) = splitAndSanitizeFileName(suggestedFileName)
        repeat(MAX_UNIQUE_NAME_ATTEMPTS) { index ->
            val suffix = if (index == 0) "" else " ($index)"
            val candidate = File(directory, "$baseName$suffix.$extension")
            if (candidate.createNewFile()) return candidate
        }
        throw IOException("Unable to create a unique subtitle filename in ${directory.absolutePath}")
    }

    private fun splitAndSanitizeFileName(fileName: String): Pair<String, String> {
        val rawBase = fileName.substringBeforeLast('.', fileName)
        val rawExtension = fileName.substringAfterLast('.', "srt")
        val baseName = rawBase
            .map { character ->
                if (character.code < 32 || character.code == 127 || character in "\\\\/:*?\"<>|") {
                    '_'
                } else {
                    character
                }
            }
            .joinToString("")
            .trim()
            .trim('.')
            .ifBlank { "subtitle" }
        val extension = rawExtension
            .filter(Char::isLetterOrDigit)
            .lowercase()
            .take(8)
            .ifBlank { "srt" }
        return baseName to extension
    }
}
