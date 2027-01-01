package com.junkfood.seal.ui.page.browser.webview

import android.content.Context
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/** Handles page navigation and sends unsupported URI schemes to Android. */
internal class BrowserWebViewClient(
    private val context: Context,
    private val onPageStartedCallback: (WebView, String?) -> Unit,
    private val onPageFinishedCallback: (WebView, String?) -> Unit,
) : WebViewClient() {
    override fun onPageStarted(
        view: WebView,
        url: String?,
        favicon: android.graphics.Bitmap?,
    ) {
        super.onPageStarted(view, url, favicon)
        onPageStartedCallback(view, url)
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        onPageFinishedCallback(view, url)
    }

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        val scheme = request.url.scheme?.lowercase()
        if (scheme == null || scheme == "http" || scheme == "https") return false

        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, request.url))
            true
        }.getOrDefault(true)
    }
}
