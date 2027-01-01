package com.junkfood.seal.ui.page.browser.webview

import android.view.View
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.junkfood.seal.ui.page.browser.model.BrowserTab
import com.junkfood.seal.ui.page.browser.storage.BrowserStorage

/** Creates and retains one WebView for each tab while exposing browser events to its state. */
@Composable
internal fun BrowserWebView(
    tab: BrowserTab,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            WebView(viewContext).apply {
                tab.webView = this

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.allowFileAccess = false
                settings.allowContentAccess = true
                settings.javaScriptCanOpenWindowsAutomatically = true
                settings.mediaPlaybackRequiresUserGesture = true
                settings.setSupportMultipleWindows(false)

                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)

                webViewClient = BrowserWebViewClient(
                    context = viewContext,
                    onPageStartedCallback = { view, pageUrl ->
                        pageUrl?.takeIf { it.isNotBlank() }?.let { tab.currentUrl = it }
                        tab.progress = 0
                        tab.isLoading = true
                        tab.canGoBack = view.canGoBack()
                        tab.canGoForward = view.canGoForward()
                    },
                    onPageFinishedCallback = { view, pageUrl ->
                        pageUrl?.takeIf { it.isNotBlank() }?.let { tab.currentUrl = it }
                        tab.isLoading = false
                        tab.progress = 100
                        tab.canGoBack = view.canGoBack()
                        tab.canGoForward = view.canGoForward()
                        cookieManager.flush()
                        BrowserStorage.addHistory(tab.title, tab.currentUrl)
                    },
                )
                webChromeClient = BrowserWebChromeClient(
                    onTitleChanged = { tab.title = it },
                    onProgressChanged = {
                        tab.progress = it
                        tab.isLoading = it < 100
                    },
                )

                loadUrl(tab.currentUrl)
                visibility = if (isActive) View.VISIBLE else View.INVISIBLE
            }
        },
        update = { view ->
            view.visibility = if (isActive) View.VISIBLE else View.INVISIBLE
        },
        onRelease = { view ->
            tab.webView = null
            view.stopLoading()
            view.destroy()
        },
    )
}
