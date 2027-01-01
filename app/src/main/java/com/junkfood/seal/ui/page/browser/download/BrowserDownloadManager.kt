package com.junkfood.seal.ui.page.browser.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import android.webkit.CookieManager
import android.webkit.URLUtil
import java.io.File

internal data class BrowserDownloadRequest(
    val url: String,
    val userAgent: String,
    val contentDisposition: String?,
    val mimeType: String?,
)

/** Queues ordinary browser downloads through Android's DownloadManager. */
internal object BrowserDownloadManager {
    private const val TAG = "BrowserDownload"

    fun enqueue(context: Context, request: BrowserDownloadRequest): Boolean {
        val uri = runCatching { Uri.parse(request.url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false

        return runCatching {
            val appContext = context.applicationContext
            val fileName = safeFileName(
                URLUtil.guessFileName(
                    request.url,
                    request.contentDisposition,
                    request.mimeType,
                ),
            )
            val downloadManager =
                appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                    ?: return false

            val download = DownloadManager.Request(uri)
                .setTitle(fileName)
                .setDescription(uri.host.orEmpty())
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(
                    appContext,
                    Environment.DIRECTORY_DOWNLOADS,
                    fileName,
                )

            if (!request.mimeType.isNullOrBlank()) {
                download.setMimeType(request.mimeType)
            }
            if (request.userAgent.isNotBlank()) {
                download.addRequestHeader("User-Agent", request.userAgent)
            }

            CookieManager.getInstance().getCookie(request.url)
                ?.takeIf { it.isNotBlank() }
                ?.let { download.addRequestHeader("Cookie", it) }

            downloadManager.enqueue(download)
            true
        }.onFailure { error ->
            Log.e(TAG, "Could not enqueue browser download: " + request.url, error)
        }.getOrDefault(false)
    }

    private fun safeFileName(value: String): String {
        val leafName = File(value).name
        val cleaned = leafName
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .trim('.')
        return cleaned.take(180).ifBlank { "download" }
    }
}
