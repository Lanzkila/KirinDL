package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object KaraokeFileIO {
    const val MAX_LRC_BYTES = 2 * 1024 * 1024

    suspend fun readText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_LRC_BYTES) {
                    throw IOException("LRC files must be 2 MB or smaller")
                }
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        } ?: throw IOException("Unable to open the selected LRC file")
    }

    suspend fun writeText(context: Context, uri: Uri, value: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(value)
        } ?: throw IOException("Unable to create the destination LRC file")
    }
}