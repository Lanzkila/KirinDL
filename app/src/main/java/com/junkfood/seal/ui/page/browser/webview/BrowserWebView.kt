package com.junkfood.seal.ui.page.browser.webview

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Creates and releases the WebView while exposing browser events to the screen. */
@Composable
internal fun BrowserWebView(
    url: String,
    modifier: Modifier = Modifier,
    onWebViewChanged: (WebView?) -> Unit,
    onUrlChanged: (String) -> Unit,
    onTitleChanged: (String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onNavigationChanged: (Boolean, Boolean) -> Unit,
) {
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            WebView(viewContext).apply {
                onWebViewChanged(this)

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
                        pageUrl?.takeIf { it.isNotBlank() }?.let(onUrlChanged)
                        onProgressChanged(0)
                        onLoadingChanged(true)
                        onNavigationChanged(view.canGoBack(), view.canGoForward())
                    },
                    onPageFinishedCallback = { view, pageUrl ->
                        pageUrl?.takeIf { it.isNotBlank() }?.let(onUrlChanged)
                        onLoadingChanged(false)
                        onProgressChanged(100)
                        onNavigationChanged(view.canGoBack(), view.canGoForward())
                        cookieManager.flush()
                    },
                )
                webChromeClient = BrowserWebChromeClient(
                    onTitleChanged = onTitleChanged,
                    onProgressChanged = { newProgress ->
                        onProgressChanged(newProgress)
                        onLoadingChanged(newProgress < 100)
                    },
                )

                loadUrl(url)
            }
        },
        onRelease = { view ->
            onWebViewChanged(null)
            view.stopLoading()
            view.webChromeClient = null
            view.webViewClient = null
            view.destroy()
        },
    )
}
