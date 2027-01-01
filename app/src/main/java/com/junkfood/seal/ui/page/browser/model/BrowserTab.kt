package com.junkfood.seal.ui.page.browser.model

import android.os.Message
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** State owned by one browser tab. Each tab keeps its own WebView instance and history stack. */
internal class BrowserTab(
    val id: Int,
    initialUrl: String,
) {
    var currentUrl by mutableStateOf(initialUrl)
    var title by mutableStateOf("")
    var progress by mutableStateOf(0)
    var isLoading by mutableStateOf(initialUrl != "about:blank")
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var webView by mutableStateOf<WebView?>(null)
    var pendingPopupMessage by mutableStateOf<Message?>(null)
}
