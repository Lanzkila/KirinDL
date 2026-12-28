package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.nio.file.Path

/**
 * Installs the checksum-pinned model from the APK into app-private storage for ONNX Runtime.
 * The large model is bundled as an uncompressed asset; it is never committed to the Git repository.
 */
@RequiresApi(Build.VERSION_CODES.O)
internal object DemucsModelInstaller {
    private const val ASSET_MODEL = "demucs/htdemucs.onnx"
    private const val MODEL_NAME = "htdemucs.onnx"
    private const val SIDECAR_NAME = "htdemucs.json"
    private const val EXPECTED_SHA256 =
        "abaac48bc8fd55fa672268c8f13228b9b00f52f0c4cd10945048982eca4643bc"
    private const val MIN_MODEL_BYTES = 150L * 1024L * 1024L

    private val sidecarContent = """
        {
          "name": "htdemucs",
          "sources": ["drums", "bass", "other", "vocals"],
          "samplerate": 44100,
          "audio_channels": 2,
          "segment_samples": 343980,
          "nfft": 4096,
          "hop": 1024,
          "freq_bins": 2048,
          "frames": 336,
          "cac": true
        }
    """.trimIndent()

    @Throws(IOException::class)
    fun install(context: Context): Path {
        val modelDirectory = File(context.filesDir, "kirin_karaoke/models")
        if (!modelDirectory.exists() && !modelDirectory.mkdirs()) {
            throw IOException("Unable to create private Demucs model directory")
        }

        val modelFile = File(modelDirectory, MODEL_NAME)
        val sidecarFile = File(modelDirectory, SIDECAR_NAME)
        if (!isValidModel(modelFile)) {
            modelFile.delete()
            val partialFile = File(modelDirectory, "$MODEL_NAME.part")
            partialFile.delete()
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                context.assets.open(ASSET_MODEL).buffered().use { input ->
                    partialFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(1024 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (count > 0) {
                                digest.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                }

                val actualHash = digest.digest().toHexString()
                if (partialFile.length() < MIN_MODEL_BYTES || actualHash != EXPECTED_SHA256) {
                    throw IOException(
                        "The bundled Demucs model failed its integrity check. " +
                            "Please reinstall KirinDL."
                    )
                }
                if (!partialFile.renameTo(modelFile)) {
                    throw IOException("Unable to install the verified Demucs model")
                }
            } catch (error: Exception) {
                partialFile.delete()
                if (error is IOException) throw error
                throw IOException("Unable to extract the bundled Demucs model", error)
            }
        }

        if (!sidecarFile.isFile || sidecarFile.readText() != sidecarContent) {
            sidecarFile.writeText(sidecarContent, Charsets.UTF_8)
        }
        return modelFile.toPath()
    }

    private fun isValidModel(file: File): Boolean {
        if (!file.isFile || file.length() < MIN_MODEL_BYTES) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) digest.update(buffer, 0, count)
            }
        }
        return digest.digest().toHexString() == EXPECTED_SHA256
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
}
