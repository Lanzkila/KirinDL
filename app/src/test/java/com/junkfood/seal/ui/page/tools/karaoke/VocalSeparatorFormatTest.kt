package com.junkfood.seal.ui.page.tools.karaoke

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocalSeparatorFormatTest {
    @Test
    fun outputFormatsHaveUniqueExtensionsAndAccurateQualityLabels() {
        val formats = VocalOutputFormat.entries

        assertEquals(
            listOf("wav", "flac", "mp3", "m4a", "opus", "ogg"),
            formats.map { it.extension },
        )
        assertEquals(formats.size, formats.map { it.extension }.toSet().size)

        assertTrue(VocalOutputFormat.WAV.isLossless)
        assertTrue(VocalOutputFormat.FLAC.isLossless)
        assertFalse(VocalOutputFormat.MP3.isLossless)
        assertFalse(VocalOutputFormat.M4A.isLossless)
        assertFalse(VocalOutputFormat.OPUS.isLossless)
        assertFalse(VocalOutputFormat.OGG.isLossless)
    }

    @Test
    fun eachOutputFormatUsesItsDeclaredEncoderAndOptions() {
        val input = File("source.wav")

        VocalOutputFormat.entries.forEach { format ->
            val output = File("separated.${format.extension}")
            val command = KaraokeEngine.buildSeparationCommand(
                input = input,
                output = output,
                mode = VocalSeparationMode.INSTRUMENTAL,
                format = format,
            )
            val codecIndex = command.indexOf("-c:a")

            assertTrue("Missing audio codec argument for ${format.label}", codecIndex >= 0)
            assertEquals(format.encoder, command[codecIndex + 1])
            format.encoderOptions.forEach { option ->
                assertTrue("Missing encoder option $option for ${format.label}", command.contains(option))
            }
            assertEquals(format.extension, output.extension)
        }
    }

    @Test
    fun instrumentalModeRetainsStereoAndUsesStrongMidReduction() {
        val command = KaraokeEngine.buildSeparationCommand(
            input = File("source.wav"),
            output = File("instrumental.flac"),
            mode = VocalSeparationMode.INSTRUMENTAL,
            format = VocalOutputFormat.FLAC,
        )
        val filterIndex = command.indexOf("-af")
        val channelIndex = command.indexOf("-ac")

        assertTrue(filterIndex >= 0)
        assertEquals(
            "aformat=channel_layouts=stereo,stereotools=mlev=0.015625:slev=1.0",
            command[filterIndex + 1],
        )
        assertTrue(channelIndex >= 0)
        assertEquals("2", command[channelIndex + 1])
    }

    @Test
    fun vocalFocusDuplicatesTheCenterSignalIntoBothStereoChannels() {
        val command = KaraokeEngine.buildSeparationCommand(
            input = File("source.wav"),
            output = File("vocal-focus.wav"),
            mode = VocalSeparationMode.VOCAL_FOCUS,
            format = VocalOutputFormat.WAV,
        )
        val filterIndex = command.indexOf("-af")

        assertTrue(filterIndex >= 0)
        assertEquals(
            "aformat=channel_layouts=stereo," +
                "pan=stereo|c0=0.5*FL+0.5*FR|c1=0.5*FL+0.5*FR",
            command[filterIndex + 1],
        )
    }

    @Test
    fun ffmpegCapabilityLookupMatchesTheExactComponentName() {
        val listing = """
            Filters:
             T.C anull A->A Pass the source unchanged
             T.C stereotools A->A Apply stereo controls
            Audio encoders:
             A..... aac AAC
             A..... libopus libopus Opus
        """.trimIndent()

        assertTrue(KaraokeEngine.hasFfmpegComponent(listing, "stereotools"))
        assertTrue(KaraokeEngine.hasFfmpegComponent(listing, "libopus"))
        assertFalse(KaraokeEngine.hasFfmpegComponent(listing, "opus"))
        assertFalse(KaraokeEngine.hasFfmpegComponent(listing, "libmp3lame"))
    }
}
