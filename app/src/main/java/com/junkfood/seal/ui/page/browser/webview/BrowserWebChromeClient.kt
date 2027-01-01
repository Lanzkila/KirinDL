package com.junkfood.seal.ui.page.browser.webview

import android.net.Uri
import android.os.Message
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

/** Reports page state and delegates browser popups, uploads, and site permission prompts. */
internal class BrowserWebChromeClient(
    private val onTitleChanged: (String) -> Unit,
    private val onProgressChanged: (Int) -> Unit,
    private val onCreatePopup: (Message) -> Boolean,
    private val onCloseWindow: () -> Unit,
    private val onFileChooserRequested: (
        ValueCallback<Array<Uri>>,
        WebChromeClient.FileChooserParams,
    ) -> Boolean,
    private val onSitePermissionRequested: (PermissionRequest) -> Unit,
    private val onGeolocationRequested: (
        String,
        GeolocationPermissions.Callback,
    ) -> Unit,
    private val onSitePermissionCancelled: (PermissionRequest) -> Unit,
) : WebChromeClient() {
    override fun onReceivedTitle(view: WebView, title: String?) {
        super.onReceivedTitle(view, title)
        onTitleChanged(title.orEmpty())
    }

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onProgressChanged(newProgress)
    }

    override fun onCreateWindow(
        view: WebView,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
    ): Boolean {
        if (!isUserGesture || resultMsg == null) return false
        return onCreatePopup(resultMsg)
    }

    override fun onCloseWindow(window: WebView) {
        super.onCloseWindow(window)
        onCloseWindow()
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams,
    ): Boolean = onFileChooserRequested(filePathCallback, fileChooserParams)

    override fun onPermissionRequest(request: PermissionRequest) {
        onSitePermissionRequested(request)
    }

    override fun onPermissionRequestCanceled(request: PermissionRequest) {
        super.onPermissionRequestCanceled(request)
        onSitePermissionCancelled(request)
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String,
        callback: GeolocationPermissions.Callback,
    ) {
        onGeolocationRequested(origin, callback)
    }
}