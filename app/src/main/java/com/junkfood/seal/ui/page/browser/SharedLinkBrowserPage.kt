package com.junkfood.seal.ui.page.browser

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Message
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.junkfood.seal.R
import com.junkfood.seal.ui.page.browser.components.BrowserAddressBar
import com.junkfood.seal.ui.page.browser.components.BrowserLibraryDialog
import com.junkfood.seal.ui.page.browser.components.BrowserNavigationBar
import com.junkfood.seal.ui.page.browser.components.BrowserTabStrip
import com.junkfood.seal.ui.page.browser.components.BrowserTopBar
import com.junkfood.seal.ui.page.browser.download.BrowserDownloadManager
import com.junkfood.seal.ui.page.browser.download.BrowserDownloadRequest
import com.junkfood.seal.ui.page.browser.model.BrowserTab
import com.junkfood.seal.ui.page.browser.storage.BrowserLibraryEntry
import com.junkfood.seal.ui.page.browser.storage.BrowserStorage
import com.junkfood.seal.ui.page.browser.webview.BrowserWebView

private const val MAX_BROWSER_TABS = 12

private sealed interface PendingBrowserPermission {
    val tabId: Int
    val origin: String
    val androidPermissions: List<String>
    val descriptionRes: Int
}

private data class PendingMediaPermission(
    override val tabId: Int,
    override val origin: String,
    override val androidPermissions: List<String>,
    override val descriptionRes: Int,
    val request: PermissionRequest,
    val resources: Array<String>,
) : PendingBrowserPermission

private data class PendingLocationPermission(
    override val tabId: Int,
    override val origin: String,
    override val androidPermissions: List<String>,
    override val descriptionRes: Int,
    val callback: GeolocationPermissions.Callback,
) : PendingBrowserPermission

private enum class BrowserLibraryType {
    History,
    Bookmarks,
}

/** In-app WebView browser with address entry, independent tabs, bookmarks, and history. */
@Composable
fun SharedLinkBrowserPage(
    url: String,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val downloadStartedMessage = stringResource(R.string.browser_download_started)
    val downloadFailedMessage = stringResource(R.string.browser_download_failed)
    val startUrl = remember(url) { normalizeBrowserAddress(url) }
    val tabs = remember(startUrl) {
        mutableStateListOf(BrowserTab(id = 1, initialUrl = startUrl))
    }
    var nextTabId by remember(startUrl) { mutableIntStateOf(2) }
    var activeTabId by remember(startUrl) { mutableIntStateOf(1) }
    var addressText by remember(startUrl) { mutableStateOf(startUrl) }
    var libraryType by remember { mutableStateOf<BrowserLibraryType?>(null) }
    var libraryEntries by remember { mutableStateOf(emptyList<BrowserLibraryEntry>()) }
    var bookmarksRefreshKey by remember { mutableIntStateOf(0) }
    var pendingFileChooserCallback by remember {
        mutableStateOf<ValueCallback<Array<Uri>>?>(null)
    }
    var pendingFileChooserTabId by remember { mutableStateOf<Int?>(null) }
    var pendingSitePermission by remember { mutableStateOf<PendingBrowserPermission?>(null) }
    var siteRuntimePermissionInFlight by remember { mutableStateOf(false) }

    fun denySitePermission(permission: PendingBrowserPermission) {
        when (permission) {
            is PendingMediaPermission -> runCatching { permission.request.deny() }
            is PendingLocationPermission -> {
                runCatching { permission.callback.invoke(permission.origin, false, false) }
            }
        }
    }

    fun clearPendingSitePermission(tabId: Int? = null) {
        val pending = pendingSitePermission ?: return
        if (tabId != null && pending.tabId != tabId) return
        pendingSitePermission = null
        denySitePermission(pending)
    }

    fun resolveSitePermission(runtimeResults: Map<String, Boolean>) {
        siteRuntimePermissionInFlight = false
        val pending = pendingSitePermission ?: return
        val granted = when (pending) {
            is PendingMediaPermission -> pending.androidPermissions.all { permission ->
                runtimeResults[permission] == true ||
                    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
            is PendingLocationPermission -> pending.androidPermissions.any { permission ->
                runtimeResults[permission] == true ||
                    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
        }
        pendingSitePermission = null
        when (pending) {
            is PendingMediaPermission -> {
                runCatching {
                    if (granted) pending.request.grant(pending.resources) else pending.request.deny()
                }
            }
            is PendingLocationPermission -> {
                runCatching { pending.callback.invoke(pending.origin, granted, false) }
            }
        }
    }

    val sitePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = ::resolveSitePermission,
    )

    fun allowPendingSitePermission() {
        val pending = pendingSitePermission ?: return
        if (pending.tabId != activeTabId) {
            clearPendingSitePermission(pending.tabId)
            return
        }
        val missingPermissions = pending.androidPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isEmpty()) {
            resolveSitePermission(pending.androidPermissions.associateWith { true })
        } else {
            siteRuntimePermissionInFlight = true
            sitePermissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    fun isSecureSiteOrigin(origin: String): Boolean =
        runCatching {
            val parsed = Uri.parse(origin)
            parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
        }.getOrDefault(false)

    fun showMediaPermission(tabId: Int, request: PermissionRequest) {
        val resources = request.resources?.toList().orEmpty()
        val supportedResources = setOf(
            PermissionRequest.RESOURCE_VIDEO_CAPTURE,
            PermissionRequest.RESOURCE_AUDIO_CAPTURE,
        )
        if (
            siteRuntimePermissionInFlight ||
            tabId != activeTabId ||
            !isSecureSiteOrigin(request.origin.toString()) ||
            resources.isEmpty() ||
            resources.any { it !in supportedResources }
        ) {
            runCatching { request.deny() }
            return
        }

        clearPendingSitePermission()
        val permissions = buildList {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources) add(Manifest.permission.CAMERA)
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources) add(Manifest.permission.RECORD_AUDIO)
        }
        val descriptionRes = when {
            PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources &&
                PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources ->
                R.string.browser_permission_camera_microphone
            PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources -> R.string.browser_permission_camera
            else -> R.string.browser_permission_microphone
        }
        pendingSitePermission = PendingMediaPermission(
            tabId = tabId,
            origin = request.origin.toString(),
            androidPermissions = permissions,
            descriptionRes = descriptionRes,
            request = request,
            resources = resources.toTypedArray(),
        )
    }

    fun showLocationPermission(tabId: Int, origin: String, callback: GeolocationPermissions.Callback) {
        if (siteRuntimePermissionInFlight || tabId != activeTabId || !isSecureSiteOrigin(origin)) {
            runCatching { callback.invoke(origin, false, false) }
            return
        }
        clearPendingSitePermission()
        pendingSitePermission = PendingLocationPermission(
            tabId = tabId,
            origin = origin,
            androidPermissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
            descriptionRes = R.string.browser_permission_location,
            callback = callback,
        )
    }

    fun onSitePermissionCancelled(request: PermissionRequest) {
        val pending = pendingSitePermission
        if (pending is PendingMediaPermission && pending.request == request) {
            pendingSitePermission = null
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileChooserCallback
        pendingFileChooserCallback = null
        pendingFileChooserTabId = null
        callback?.onReceiveValue(
            if (result.resultCode == Activity.RESULT_OK) {
                WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            } else {
                null
            },
        )
    }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val isBookmarked = remember(activeTab.currentUrl, bookmarksRefreshKey) {
        BrowserStorage.getBookmarks().any { it.url == activeTab.currentUrl }
    }

    fun cancelPendingFileChooser(tabId: Int? = null) {
        if (tabId != null && pendingFileChooserTabId != tabId) return
        pendingFileChooserCallback?.onReceiveValue(null)
        pendingFileChooserCallback = null
        pendingFileChooserTabId = null
    }

    fun closeBrowser() {
        cancelPendingFileChooser()
        clearPendingSitePermission()
        onClose()
    }

    fun requestFileChooser(
        tabId: Int,
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams,
    ): Boolean {
        cancelPendingFileChooser()
        val chooserIntent = try {
            params.createIntent()
        } catch (_: RuntimeException) {
            callback.onReceiveValue(null)
            return true
        }

        pendingFileChooserCallback = callback
        pendingFileChooserTabId = tabId
        return try {
            fileChooserLauncher.launch(chooserIntent)
            true
        } catch (_: ActivityNotFoundException) {
            cancelPendingFileChooser(tabId)
            true
        } catch (_: SecurityException) {
            cancelPendingFileChooser(tabId)
            true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cancelPendingFileChooser()
            clearPendingSitePermission()
        }
    }

    LaunchedEffect(activeTabId, activeTab.currentUrl) {
        addressText = activeTab.currentUrl.takeUnless { it == "about:blank" }.orEmpty()
    }

    fun openAddress(rawAddress: String) {
        val target = normalizeBrowserAddress(rawAddress)
        if (target.isBlank()) return
        val tab = tabs.firstOrNull { it.id == activeTabId } ?: return
        addressText = target
        tab.currentUrl = target
        tab.webView?.loadUrl(target)
    }

    fun createTab(initialAddress: String = "about:blank") {
        if (tabs.size >= MAX_BROWSER_TABS) return
        val tab = BrowserTab(id = nextTabId++, initialUrl = initialAddress)
        tabs.add(tab)
        activeTabId = tab.id
        addressText = initialAddress.takeUnless { it == "about:blank" }.orEmpty()
    }

    fun createPopupTab(message: Message): Boolean {
        if (tabs.size >= MAX_BROWSER_TABS) return false
        val tab = BrowserTab(id = nextTabId++, initialUrl = "about:blank").apply {
            pendingPopupMessage = message
        }
        tabs.add(tab)
        activeTabId = tab.id
        addressText = ""
        return true
    }

    fun handleDownload(request: BrowserDownloadRequest) {
        val queued = BrowserDownloadManager.enqueue(context, request)
        val message = if (queued) downloadStartedMessage else downloadFailedMessage
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun closeTab(tabId: Int) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index < 0) return
        if (tabs.size == 1) {
            closeBrowser()
            return
        }
        cancelPendingFileChooser(tabId)
        clearPendingSitePermission(tabId)
        val wasActive = tabId == activeTabId
        tabs.removeAt(index)
        if (wasActive) {
            activeTabId = tabs.getOrNull(index)?.id ?: tabs.last().id
        }
    }

    fun showLibrary(type: BrowserLibraryType) {
        libraryEntries = when (type) {
            BrowserLibraryType.History -> BrowserStorage.getHistory()
            BrowserLibraryType.Bookmarks -> BrowserStorage.getBookmarks()
        }
        libraryType = type
    }

    fun openLibraryEntry(entry: BrowserLibraryEntry) {
        libraryType = null
        openAddress(entry.url)
    }

    fun refreshLibraryEntries() {
        libraryEntries = when (libraryType) {
            BrowserLibraryType.History -> BrowserStorage.getHistory()
            BrowserLibraryType.Bookmarks -> BrowserStorage.getBookmarks()
            null -> emptyList()
        }
        bookmarksRefreshKey++
    }

    BackHandler {
        val webView = activeTab.webView
        if (webView?.canGoBack() == true) {
            webView.goBack()
        } else if (tabs.size > 1) {
            closeTab(activeTabId)
        } else {
            closeBrowser()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BrowserTopBar(
                pageTitle = activeTab.title,
                currentUrl = activeTab.currentUrl,
                isBookmarked = isBookmarked,
                onClose = ::closeBrowser,
                onToggleBookmark = {
                    BrowserStorage.toggleBookmark(activeTab.title, activeTab.currentUrl)
                    bookmarksRefreshKey++
                },
                onShowHistory = { showLibrary(BrowserLibraryType.History) },
                onShowBookmarks = { showLibrary(BrowserLibraryType.Bookmarks) },
            )
        },
        bottomBar = {
            BrowserNavigationBar(
                canGoBack = activeTab.canGoBack,
                canGoForward = activeTab.canGoForward,
                onBack = { activeTab.webView?.goBack() },
                onForward = { activeTab.webView?.goForward() },
                onRefresh = { activeTab.webView?.reload() },
            )
        },
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
            BrowserAddressBar(
                value = addressText,
                onValueChange = { addressText = it },
                onSubmit = { openAddress(addressText) },
            )
            BrowserTabStrip(
                tabs = tabs,
                activeTabId = activeTabId,
                onSelectTab = {
                    if (it != activeTabId) clearPendingSitePermission()
                    activeTabId = it
                },
                onCloseTab = ::closeTab,
                onNewTab = { createTab() },
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                tabs.forEach { tab ->
                    key(tab.id) {
                        BrowserWebView(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            modifier = Modifier.fillMaxSize(),
                            onCreatePopup = ::createPopupTab,
                            onCloseTab = { closeTab(tab.id) },
                            onDownloadRequested = ::handleDownload,
                            onShowFileChooser = { callback, params ->
                                requestFileChooser(tab.id, callback, params)
                            },
                            onSitePermissionRequested = { request ->
                                showMediaPermission(tab.id, request)
                            },
                            onGeolocationRequested = { origin, callback ->
                                showLocationPermission(tab.id, origin, callback)
                            },
                            onSitePermissionCancelled = ::onSitePermissionCancelled,
                            onNavigationStarted = { clearPendingSitePermission(tab.id) },
                        )
                    }
                }
                if (activeTab.isLoading) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    val currentLibraryType = libraryType
    if (currentLibraryType != null) {
        val isHistory = currentLibraryType == BrowserLibraryType.History
        BrowserLibraryDialog(
            title = if (isHistory) stringResource(R.string.browser_history) else stringResource(R.string.browser_bookmarks),
            entries = libraryEntries,
            emptyMessage = stringResource(
                if (isHistory) R.string.browser_empty_history else R.string.browser_empty_bookmarks,
            ),
            clearLabel = if (isHistory) stringResource(R.string.browser_clear_history) else null,
            onSelect = ::openLibraryEntry,
            onClear = if (isHistory) {
                {
                    BrowserStorage.clearHistory()
                    refreshLibraryEntries()
                }
            } else {
                null
            },
            onDismiss = { libraryType = null },
        )
    }

    val currentSitePermission = pendingSitePermission
    if (currentSitePermission != null) {
        AlertDialog(
            onDismissRequest = { clearPendingSitePermission() },
            title = { Text(stringResource(R.string.browser_site_permission_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.browser_site_permission_message,
                        currentSitePermission.origin,
                        stringResource(currentSitePermission.descriptionRes),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = ::allowPendingSitePermission) {
                    Text(stringResource(R.string.browser_permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { clearPendingSitePermission() }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

}

private fun normalizeBrowserAddress(input: String): String {
    val value = input.trim()
    if (value.isEmpty()) return ""
    val lowerValue = value.lowercase()
    if (lowerValue.startsWith("https://") || lowerValue.startsWith("http://")) return value
    val looksLikeHost = value.contains('.') && !value.any(Char::isWhitespace)
    return if (looksLikeHost) "https://$value" else "https://www.google.com/search?q=" + Uri.encode(value)
}