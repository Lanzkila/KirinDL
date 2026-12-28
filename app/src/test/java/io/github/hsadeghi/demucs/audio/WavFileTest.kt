package io.github.hsadeghi.demucs.audio

import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WavFileTest {
    @Test
    fun readsFloatWavIntoPlanarStereoWithoutChangingSamples() {
        val file = File.createTempFile("demucs-wav-reader-", ".wav")
        val expected = floatArrayOf(0.125f, -0.25f, 0.5f, -0.75f)
        try {
            WavWriter(file.toPath(), 44_100, 2, WavWriter.Format.FLOAT32).use { writer ->
                writer.write(expected, 0, 2, 2)
            }

            val decoded = WavFile.read(file.toPath())

            assertEquals(2, decoded.channels())
            assertEquals(2, decoded.frames())
            assertEquals(44_100, decoded.sampleRate())
            assertArrayEquals(expected, decoded.samples(), 0.000001f)
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsTruncatedRiffHeader() {
        val file = File.createTempFile("demucs-wav-invalid-", ".wav")
        try {
            file.writeBytes(byteArrayOf(
                'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
                0, 0, 0, 0,
            ))
            assertThrows(IOException::class.java) {
                WavFile.read(file.toPath())
            }
        } finally {
            file.delete()
        }
    }
}
