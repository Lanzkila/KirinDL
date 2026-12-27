package com.junkfood.seal.ui.page.tools.subtitle

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.OpenableColumns
import com.junkfood.seal.ui.page.tools.ConverterPreferences
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class SubtitleFileContents(
    val displayName: String,
    val text: String,
)

internal object SubtitleFileIO {
    const val MAX_FILE_BYTES = 2 * 1024 * 1024

    suspend fun read(context: Context, uri: Uri): SubtitleFileContents = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "subtitle.srt"
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var totalBytes = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                totalBytes += count
                if (totalBytes > MAX_FILE_BYTES) throw IOException("Subtitle files must be 2 MB or smaller.")
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name()).removePrefix("\uFEFF")
        } ?: throw IOException("Unable to open the selected subtitle file.")
        SubtitleFileContents(displayName, text)
    }

    suspend fun write(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_FILE_BYTES) {
            throw IOException("Subtitle files must be 2 MB or smaller.")
        }
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(text)
        } ?: throw IOException("Unable to create the destination subtitle file.")
    }

    suspend fun writeToOutputDirectory(
        context: Context,
        suggestedFileName: String,
        text: String,
    ): File = withContext(Dispatchers.IO) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_FILE_BYTES) {
            throw IOException("Subtitle files must be 2 MB or smaller.")
        }

        val directory = ConverterPreferences.subtitleDirectory()
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Unable to create the Subtitle Tools output folder: ${directory.absolutePath}")
        }
        if (!directory.isDirectory || !directory.canWrite()) {
            throw IOException("Subtitle Tools output folder is not writable: ${directory.absolutePath}")
        }

        val output = SubtitleOutputFiles.createUniqueFile(directory, suggestedFileName)
        try {
            output.outputStream().buffered().use { stream ->
                stream.write(bytes)
            }
            MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(output.absolutePath),
                arrayOf("text/plain"),
                null,
            )
            output
        } catch (error: Throwable) {
            output.delete()
            throw error
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) cursor.getString(column) else null
            } else {
                null
            }
        }
    }.getOrNull()
}
