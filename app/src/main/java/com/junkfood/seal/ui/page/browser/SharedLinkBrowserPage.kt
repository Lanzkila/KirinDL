package com.junkfood.seal.ui.page.browser

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.junkfood.seal.ui.page.browser.components.BrowserNavigationBar
import com.junkfood.seal.ui.page.browser.components.BrowserTopBar
import com.junkfood.seal.ui.page.browser.webview.BrowserWebView

/** Hosts KirinDL's in-app browser screen and coordinates its toolbar and WebView state. */
@Composable
fun SharedLinkBrowserPage(
    url: String,
    onClose: () -> Unit,
) {
    val startUrl = remember(url) {
        when {
            url.startsWith("http://", true) || url.startsWith("https://", true) -> url
            else -> "https://" + url
        }
    }

    var webView by remember(startUrl) { mutableStateOf<WebView?>(null) }
    var pageTitle by remember(startUrl) { mutableStateOf("") }
    var currentUrl by remember(startUrl) { mutableStateOf(startUrl) }
    var progress by remember(startUrl) { mutableIntStateOf(0) }
    var isLoading by remember(startUrl) { mutableStateOf(true) }
    var canGoBack by remember(startUrl) { mutableStateOf(false) }
    var canGoForward by remember(startUrl) { mutableStateOf(false) }

    BackHandler {
        val currentWebView = webView
        if (currentWebView != null && canGoBack) {
            currentWebView.goBack()
        } else {
            onClose()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BrowserTopBar(
                pageTitle = pageTitle,
                currentUrl = currentUrl,
                onClose = onClose,
                onRefresh = { webView?.reload() },
            )
        },
        bottomBar = {
            BrowserNavigationBar(
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                onBack = { webView?.goBack() },
                onForward = { webView?.goForward() },
            )
        },
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
            if (isLoading) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            key(startUrl) {
                BrowserWebView(
                    url = startUrl,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    onWebViewChanged = { webView = it },
                    onUrlChanged = { currentUrl = it },
                    onTitleChanged = { pageTitle = it },
                    onProgressChanged = { progress = it },
                    onLoadingChanged = { isLoading = it },
                    onNavigationChanged = { back, forward ->
                        canGoBack = back
                        canGoForward = forward
                    },
                )
            }
        }
    }
}
