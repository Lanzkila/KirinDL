package com.junkfood.seal.ui.page.tools.subtitle

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleOutputFilesTest {
    @Test
    fun allocatesAnotherNameWithoutOverwritingAnExistingSubtitle() {
        val directory = Files.createTempDirectory("kirindl-subtitles").toFile()
        try {
            val original = File(directory, "episode.srt")
            original.writeText("original subtitle")

            val output = SubtitleOutputFiles.createUniqueFile(directory, "episode.srt")

            assertEquals("episode (1).srt", output.name)
            assertTrue(output.isFile)
            assertEquals("original subtitle", original.readText())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun sanitizesUnsafePathCharactersAndKeepsTheSubtitleExtension() {
        val directory = Files.createTempDirectory("kirindl-subtitle-name").toFile()
        try {
            val output = SubtitleOutputFiles.createUniqueFile(directory, "/episode:01.srt")

            assertEquals("_episode_01.srt", output.name)
        } finally {
            directory.deleteRecursively()
        }
    }
}
