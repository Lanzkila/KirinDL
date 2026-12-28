package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.junkfood.seal.ui.page.tools.ConverterPreferences
import com.junkfood.seal.ui.page.tools.mediaconverter.MediaConverterEngine
import com.junkfood.seal.ui.page.tools.mediaconverter.MediaInput
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

enum class VocalSeparationMode(val label: String, val outputSuffix: String) {
    INSTRUMENTAL("Instrumental · stereo center reduction", "Instrumental"),
    VOCAL_FOCUS("Vocal focus · center extraction", "Vocal Focus"),
}

enum class VocalOutputFormat(
    val label: String,
    val extension: String,
    val encoder: String,
    val encoderOptions: List<String>,
    val isLossless: Boolean,
) {
    WAV("WAV · PCM 16-bit", "wav", "pcm_s16le", emptyList(), true),
    FLAC("FLAC · lossless", "flac", "flac", listOf("-compression_level", "8"), true),
    MP3("MP3 · 320 kbps", "mp3", "libmp3lame", listOf("-b:a", "320k"), false),
    M4A("M4A · AAC 256 kbps", "m4a", "aac", listOf("-b:a", "256k"), false),
    OPUS("Opus · 192 kbps", "opus", "libopus", listOf("-b:a", "192k"), false),
    OGG("Ogg Vorbis · quality 6", "ogg", "libvorbis", listOf("-q:a", "6"), false),
}

data class KaraokeProgress(
    val stage: String,
    val fraction: Float?,
    val detail: String = "",
)

object KaraokeEngine {
    suspend fun separate(
        context: Context,
        input: MediaInput,
        mode: VocalSeparationMode,
        format: VocalOutputFormat,
        onProgress: suspend (KaraokeProgress) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        coroutineContext.ensureActive()
        initializeFfmpeg(appContext)
        onProgress(KaraokeProgress("Preparing audio", 0f, input.name))

        val destination = outputDirectory()
        val tempInput = copyUriToTemp(appContext, input.uri, input.name, "vocal_input")
        val output = uniqueOutputFile(destination, input.name, mode.outputSuffix, format.extension)
        try {
            val channelCount = readAudioChannelCount(tempInput)
            if (channelCount != 2) {
                throw IOException(
                    "Vocal center processing requires two-channel stereo audio. " +
                        "Detected ${channelCount} channel(s)."
                )
            }

            ensureFfmpegComponentAvailable(
                appContext,
                component = "aformat",
                componentType = "filter",
                displayName = "audio format filter",
            )
            val separationFilter = when (mode) {
                VocalSeparationMode.INSTRUMENTAL -> "stereotools"
                VocalSeparationMode.VOCAL_FOCUS -> "pan"
            }
            ensureFfmpegComponentAvailable(
                appContext,
                component = separationFilter,
                componentType = "filter",
                displayName = "stereo separation filter",
            )
            ensureFfmpegComponentAvailable(
                appContext,
                component = format.encoder,
                componentType = "encoder",
                displayName = format.label,
            )

            val duration = readDurationSeconds(tempInput)
            val command = buildSeparationCommand(
                input = tempInput,
                output = output,
                mode = mode,
                format = format,
            )
            val exitCode = MediaConverterEngine.runFfmpeg(appContext, command) { line ->
                val fraction = MediaConverterEngine.parseProgressFraction(line, duration)
                if (fraction != null) {
                    val stage = if (mode == VocalSeparationMode.INSTRUMENTAL) {
                        "Reducing stereo center"
                    } else {
                        "Extracting stereo center"
                    }
                    onProgress(KaraokeProgress(stage, fraction, input.name))
                }
            }
            coroutineContext.ensureActive()
            if (exitCode != 0) {
                throw IOException(
                    "Stereo processing failed (FFmpeg exit code $exitCode). " +
                        "Try a two-channel stereo source or select another output format."
                )
            }
            verifyOutput(output)
            MediaScannerConnection.scanFile(appContext, arrayOf(output.absolutePath), null, null)
            onProgress(KaraokeProgress("Done", 1f, output.name))
            output.absolutePath
        } catch (error: Throwable) {
            output.delete()
            throw error
        } finally {
            tempInput.delete()
        }
    }

    internal fun buildSeparationCommand(
        input: File,
        output: File,
        mode: VocalSeparationMode,
        format: VocalOutputFormat,
    ): List<String> {
        val filter = when (mode) {
            // Keep stereo output and reduce the Mid (center) signal instead of collapsing
            // the Left-minus-Right signal to mono. Center-panned instruments are reduced too.
            VocalSeparationMode.INSTRUMENTAL ->
                "aformat=channel_layouts=stereo,stereotools=mlev=0.015625:slev=1.0"
            VocalSeparationMode.VOCAL_FOCUS ->
                "aformat=channel_layouts=stereo," +
                    "pan=stereo|c0=0.5*FL+0.5*FR|c1=0.5*FL+0.5*FR"
        }
        return buildList {
            addAll(listOf("-y", "-hide_banner", "-nostdin"))
            addAll(listOf("-i", input.absolutePath))
            addAll(listOf("-map", "0:a:0", "-vn", "-af", filter, "-ac", "2"))
            addAll(listOf("-c:a", format.encoder))
            addAll(format.encoderOptions)
            add(output.absolutePath)
        }
    }

    private suspend fun ensureFfmpegComponentAvailable(
        context: Context,
        component: String,
        componentType: String,
        displayName: String,
    ) {
        val listing = StringBuilder()
        val command = when (componentType) {
            "filter" -> listOf("-hide_banner", "-filters")
            "encoder" -> listOf("-hide_banner", "-encoders")
            else -> throw IllegalArgumentException("Unsupported FFmpeg component type: $componentType")
        }
        val exitCode = MediaConverterEngine.runFfmpeg(context, command) { line ->
            listing.appendLine(line)
        }
        if (exitCode != 0) {
            throw IOException("Unable to inspect bundled FFmpeg $componentType capabilities")
        }

        val available = hasFfmpegComponent(listing.toString(), component)
        if (!available) {
            throw IOException(
                "Bundled FFmpeg does not include $displayName ($component). " +
                    "Choose another format supported by this FFmpeg build."
            )
        }
    }

    private fun readAudioChannelCount(file: File): Int {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            for (index in 0 until extractor.trackCount) {
                val track = extractor.getTrackFormat(index)
                val mime = track.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    if (!track.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        throw IOException("Unable to read the source audio channel count")
                    }
                    return track.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                }
            }
            throw IOException("The selected file has no readable audio track")
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Unable to inspect the source audio channel layout", error)
        } finally {
            runCatching { extractor.release() }
        }
    }

    internal fun hasFfmpegComponent(listing: String, component: String): Boolean =
        listing.lineSequence().any { line ->
            line.trim().split(Regex("\\s+")).getOrNull(1) == component
        }

    suspend fun createVideo(
        context: Context,
        audio: MediaInput,
        background: MediaInput?,
        lyrics: KaraokeLyricsDocument,
        onProgress: suspend (KaraokeProgress) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        coroutineContext.ensureActive()
        initializeFfmpeg(appContext)
        onProgress(KaraokeProgress("Preparing karaoke video", 0f, audio.name))

        val tempAudio = copyUriToTemp(appContext, audio.uri, audio.name, "karaoke_audio")
        var tempBackground: File? = null
        var generatedBackground: File? = null
        var assFile: File? = null
        var output: File? = null

        try {
            val durationSeconds = readDurationSeconds(tempAudio)
                ?: throw IOException("Unable to read the selected audio duration")
            val durationMs = (durationSeconds * 1_000.0).toLong()
            require(durationMs > 0L) { "The selected audio file has no readable duration" }

            val backgroundFile = if (background != null) {
                copyUriToTemp(appContext, background.uri, background.name, "karaoke_background")
            } else {
                createDefaultBackground(appContext.cacheDir).also { generatedBackground = it }
            }
            tempBackground = backgroundFile

            val tempDirectory = File(appContext.cacheDir, "kirin_karaoke").apply { mkdirs() }
            val lyricsFile = File.createTempFile("karaoke_lyrics_", ".ass", tempDirectory)
            assFile = lyricsFile
            lyricsFile.writeText(KaraokeLyrics.toAss(lyrics, durationMs), Charsets.UTF_8)

            val subtitleFilter = detectSubtitleFilter(appContext)
            val outputFile = uniqueOutputFile(outputDirectory(), audio.name, "Karaoke", "mp4")
            output = outputFile
            val filterPath = escapeFilterPath(lyricsFile.absolutePath)
            val videoFilter =
                "scale=1280:720:force_original_aspect_ratio=increase," +
                    "crop=1280:720," + subtitleFilter + "=filename='" + filterPath + "'"

            val command = listOf(
                "-y", "-hide_banner", "-nostdin",
                "-loop", "1", "-framerate", "30",
                "-i", backgroundFile.absolutePath,
                "-i", tempAudio.absolutePath,
                "-map", "0:v:0", "-map", "1:a:0",
                "-vf", videoFilter,
                "-c:v", "libx264", "-preset", "veryfast",
                "-crf", "23", "-pix_fmt", "yuv420p", "-r", "30",
                "-c:a", "aac", "-b:a", "192k",
                "-shortest", "-movflags", "+faststart",
                outputFile.absolutePath,
            )

            onProgress(KaraokeProgress("Rendering karaoke video", 0f, audio.name))
            val exitCode = MediaConverterEngine.runFfmpeg(appContext, command) { line ->
                val fraction = MediaConverterEngine.parseProgressFraction(line, durationSeconds)
                if (fraction != null) {
                    onProgress(KaraokeProgress("Rendering karaoke video", fraction, audio.name))
                }
            }
            coroutineContext.ensureActive()
            if (exitCode != 0) {
                throw IOException("Karaoke video rendering failed (FFmpeg exit code " + exitCode + ")")
            }
            verifyOutput(outputFile)
            MediaScannerConnection.scanFile(appContext, arrayOf(outputFile.absolutePath), null, null)
            onProgress(KaraokeProgress("Done", 1f, outputFile.name))
            outputFile.absolutePath
        } catch (error: Throwable) {
            output?.delete()
            throw error
        } finally {
            tempAudio.delete()
            tempBackground?.delete()
            generatedBackground?.delete()
            assFile?.delete()
        }
    }

    private fun initializeFfmpeg(context: Context) {
        YoutubeDL.init(context.applicationContext)
        FFmpeg.init(context.applicationContext)
    }

    private fun outputDirectory(): File {
        val directory = ConverterPreferences.karaokeDirectory().apply { mkdirs() }
        if (!directory.exists() || !directory.canWrite()) {
            throw IOException("Karaoke output folder is not writable: " + directory.absolutePath)
        }
        return directory
    }

    private fun copyUriToTemp(
        context: Context,
        uri: Uri,
        name: String,
        prefix: String,
    ): File {
        val extension = name.substringAfterLast('.', "bin")
            .filter(Char::isLetterOrDigit)
            .take(8)
            .ifBlank { "bin" }
        val directory = File(context.cacheDir, "kirin_karaoke").apply { mkdirs() }
        val tempFile = File.createTempFile(prefix + "_", "." + extension, directory)
        try {
            context.contentResolver.openInputStream(uri)?.use { source ->
                tempFile.outputStream().buffered().use { destination ->
                    source.copyTo(destination)
                }
            } ?: throw IOException("Unable to open " + name)
            if (tempFile.length() <= 0L) throw IOException(name + " is empty")
            return tempFile
        } catch (error: Throwable) {
            tempFile.delete()
            throw error
        }
    }

    private fun readDurationSeconds(file: File): Double? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toDoubleOrNull()
                ?.div(1_000.0)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private suspend fun detectSubtitleFilter(context: Context): String {
        val output = StringBuilder()
        val exitCode = MediaConverterEngine.runFfmpeg(
            context,
            listOf("-hide_banner", "-filters"),
        ) { line ->
            output.appendLine(line)
        }
        if (exitCode != 0) throw IOException("Unable to inspect the bundled FFmpeg filters")
        val filterList = output.toString()
        return when {
            Regex("""\bass\b""").containsMatchIn(filterList) -> "ass"
            Regex("""\bsubtitles\b""").containsMatchIn(filterList) -> "subtitles"
            else -> throw IOException(
                "This FFmpeg build does not include the ASS/subtitles video filter. " +
                    "Karaoke video rendering is unavailable in this build."
            )
        }
    }

    private fun createDefaultBackground(cacheDirectory: File): File {
        val directory = File(cacheDirectory, "kirin_karaoke").apply { mkdirs() }
        val output = File.createTempFile("karaoke_default_", ".jpg", directory)
        val bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.RGB_565)
        try {
            Canvas(bitmap).drawColor(Color.rgb(18, 22, 32))
            output.outputStream().buffered().use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)) {
                    throw IOException("Unable to create the default karaoke background")
                }
            }
        } catch (error: Throwable) {
            output.delete()
            throw error
        } finally {
            bitmap.recycle()
        }
        return output
    }

    private fun escapeFilterPath(path: String): String = path
        .replace("\\", "\\\\")
        .replace(":", "\\:")
        .replace("'", "\\'")
        .replace(",", "\\,")

    private fun uniqueOutputFile(
        directory: File,
        sourceName: String,
        suffix: String,
        extension: String,
    ): File {
        val rawBase = sourceName.substringBeforeLast('.', sourceName)
        val base = rawBase
            .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
            .trim()
            .take(100)
            .ifBlank { "KirinDL" }
        var candidate = File(directory, base + " - " + suffix + "." + extension)
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, base + " - " + suffix + " (" + index + ")." + extension)
            index++
        }
        return candidate
    }

    private fun verifyOutput(file: File) {
        if (!file.exists() || file.length() <= 0L) {
            throw IOException("FFmpeg finished without creating a valid output file")
        }
    }

    fun describeInput(context: Context, uri: Uri): MediaInput {
        val document = DocumentFile.fromSingleUri(context, uri)
        return MediaInput(
            uri = uri,
            name = document?.name ?: uri.lastPathSegment ?: "media",
            sizeBytes = document?.length()?.takeIf { it > 0L },
        )
    }
}