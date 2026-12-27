package com.junkfood.seal.ui.page.tools

import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.PreferenceUtil.getString
import com.junkfood.seal.util.PreferenceUtil.updateString
import java.io.File

const val MEDIA_CONVERTER_DIRECTORY = "media_converter_directory"
const val MANGA_CONVERTER_DIRECTORY = "manga_converter_directory"
const val KARAOKE_TOOLS_DIRECTORY = "karaoke_tools_directory"
const val SUBTITLE_TOOLS_DIRECTORY = "subtitle_tools_directory"

object ConverterPreferences {
    fun defaultMediaDirectory(): File =
        File(FileUtil.getExternalDownloadDirectory(), "Media Converter")

    fun defaultMangaDirectory(): File =
        File(FileUtil.getExternalDownloadDirectory(), "Manga Converter")

    fun defaultKaraokeDirectory(): File =
        File(FileUtil.getExternalDownloadDirectory(), "Karaoke Tools")

    fun defaultSubtitleDirectory(): File =
        File(FileUtil.getExternalDownloadDirectory(), "Subtitles")

    fun mediaDirectory(): File =
        MEDIA_CONVERTER_DIRECTORY.getString().takeIf { it.isNotBlank() }?.let(::File)
            ?: defaultMediaDirectory()

    fun mangaDirectory(): File =
        MANGA_CONVERTER_DIRECTORY.getString().takeIf { it.isNotBlank() }?.let(::File)
            ?: defaultMangaDirectory()

    fun karaokeDirectory(): File =
        KARAOKE_TOOLS_DIRECTORY.getString().takeIf { it.isNotBlank() }?.let(::File)
            ?: defaultKaraokeDirectory()

    fun subtitleDirectory(): File =
        SUBTITLE_TOOLS_DIRECTORY.getString().takeIf { it.isNotBlank() }?.let(::File)
            ?: defaultSubtitleDirectory()

    fun setMediaDirectory(path: String) {
        MEDIA_CONVERTER_DIRECTORY.updateString(path)
    }

    fun setMangaDirectory(path: String) {
        MANGA_CONVERTER_DIRECTORY.updateString(path)
    }

    fun resetMediaDirectory() {
        MEDIA_CONVERTER_DIRECTORY.updateString("")
    }

    fun resetMangaDirectory() {
        MANGA_CONVERTER_DIRECTORY.updateString("")
    }

    fun setKaraokeDirectory(path: String) {
        KARAOKE_TOOLS_DIRECTORY.updateString(path)
    }

    fun resetKaraokeDirectory() {
        KARAOKE_TOOLS_DIRECTORY.updateString("")
    }

    fun setSubtitleDirectory(path: String) {
        SUBTITLE_TOOLS_DIRECTORY.updateString(path)
    }

    fun resetSubtitleDirectory() {
        SUBTITLE_TOOLS_DIRECTORY.updateString("")
    }
}
