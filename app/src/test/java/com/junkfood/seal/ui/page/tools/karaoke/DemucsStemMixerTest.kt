package com.junkfood.seal.ui.page.tools.karaoke

import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DemucsStemMixerTest {
    private val names = listOf("drums", "bass", "other", "vocals")
    private val indices = DemucsStemMixer.resolveIndices(names)

    @Test
    fun resolvesVocalAndAccompanimentStemsWithoutDependingOnOrder() {
        val resolved = DemucsStemMixer.resolveIndices(listOf("other", "vocals", "drums", "bass"))
        assertEquals(1, resolved.vocals)
        assertEquals(listOf(0, 2, 3), resolved.accompaniment)
    }

    @Test
    fun rejectsModelsWithoutVocalsOrAccompaniment() {
        assertThrows(IOException::class.java) {
            DemucsStemMixer.resolveIndices(listOf("drums", "bass", "other"))
        }
        assertThrows(IOException::class.java) {
            DemucsStemMixer.resolveIndices(listOf("vocals"))
        }
    }

    @Test
    fun instrumentalModeSumsEveryNonVocalStemInStereo() {
        val block = floatArrayOf(
            1f, 2f, 3f, 4f,
            10f, 20f, 30f, 40f,
            100f, 200f, 300f, 400f,
            1000f, 2000f, 3000f, 4000f,
        )

        val output = DemucsStemMixer.mixBlock(
            block = block,
            sourceCount = 4,
            channelCount = 2,
            sampleCount = 2,
            indices = indices,
            mode = VocalSeparationMode.INSTRUMENTAL,
        )

        assertArrayEquals(floatArrayOf(111f, 222f, 333f, 444f), output, 0.0001f)
    }

    @Test
    fun vocalFocusReturnsOnlyTheVocalStemInStereo() {
        val block = floatArrayOf(
            1f, 2f, 3f, 4f,
            10f, 20f, 30f, 40f,
            100f, 200f, 300f, 400f,
            1000f, 2000f, 3000f, 4000f,
        )

        val output = DemucsStemMixer.mixBlock(
            block = block,
            sourceCount = 4,
            channelCount = 2,
            sampleCount = 2,
            indices = indices,
            mode = VocalSeparationMode.VOCAL_FOCUS,
        )

        assertArrayEquals(floatArrayOf(1000f, 2000f, 3000f, 4000f), output, 0.0001f)
    }

    @Test
    fun encoderCommandUsesSameSelectedOutputPreset() {
        VocalOutputFormat.entries.forEach { format ->
            val command = KaraokeEngine.buildDemucsEncodeCommand(
                input = File("demucs-stems.wav"),
                output = File("result.${format.extension}"),
                format = format,
            )
            val codecIndex = command.indexOf("-c:a")
            assertEquals(format.encoder, command[codecIndex + 1])
            format.encoderOptions.forEach { option -> assertTrue(command.contains(option)) }
            assertEquals(File("result.${format.extension}").absolutePath, command.last())
        }
    }
}
