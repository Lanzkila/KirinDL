package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class KaraokeTextFile(
    val displayName: String,
    val text: String,
)

internal object KaraokeFileIO {
    const val MAX_LYRICS_FILE_BYTES = 2 * 1024 * 1024

    suspend fun readDocument(context: Context, uri: Uri): KaraokeTextFile =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(context, uri) ?: "lyrics.lrc"
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_LYRICS_FILE_BYTES) {
                        throw IOException("Lyrics and subtitle files must be 2 MB or smaller")
                    }
                    output.write(buffer, 0, count)
                }
                output.toString(Charsets.UTF_8.name()).removePrefix("\uFEFF")
            } ?: throw IOException("Unable to open the selected lyrics or subtitle file")
            KaraokeTextFile(displayName, text)
        }

    suspend fun readText(context: Context, uri: Uri): String =
        readDocument(context, uri).text

    suspend fun writeText(context: Context, uri: Uri, value: String) =
        withContext(Dispatchers.IO) {
            if (value.toByteArray(Charsets.UTF_8).size > MAX_LYRICS_FILE_BYTES) {
                throw IOException("Lyrics and subtitle files must be 2 MB or smaller")
            }
            context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(value)
            } ?: throw IOException("Unable to create the destination lyrics or subtitle file")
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
