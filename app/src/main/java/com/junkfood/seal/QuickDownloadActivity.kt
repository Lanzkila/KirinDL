package com.junkfood.seal

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.SettingsProvider
import com.junkfood.seal.ui.common.ThemedToastHost
import com.junkfood.seal.ui.page.downloadv2.configure.Config
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialog
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.SelectionState
import com.junkfood.seal.ui.page.downloadv2.configure.FormatPage
import com.junkfood.seal.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.junkfood.seal.ui.page.share.ShareLinkDialog
import com.junkfood.seal.ui.theme.SealTheme
import com.junkfood.seal.util.CONFIGURE
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.matchUrlFromSharedText
import com.junkfood.seal.util.setLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.getViewModel

class QuickDownloadActivity : AppCompatActivity() {
    private var sharedUrlCached: String = ""
    private var askedUrl by mutableStateOf<String?>(null)

    private fun Intent.getSharedURL(): String? =
        when (action) {
            Intent.ACTION_VIEW -> dataString
            Intent.ACTION_SEND ->
                getStringExtra(Intent.EXTRA_TEXT)?.let(::matchUrlFromSharedText)
            else -> null
        }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getSharedURL()?.let { sharedUrlCached = it }

        if (sharedUrlCached.isBlank()) {
            finish()
            return
        }

        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT < 33) {
            lifecycleScope.launch(Dispatchers.IO) {
                setLanguage(PreferenceUtil.getLocaleFromPreference())
            }
        }

        val viewModel: DownloadDialogViewModel = getViewModel()
        if (viewModel.sheetValueFlow.value == DownloadDialogViewModel.SheetValue.Hidden &&
            viewModel.selectionStateFlow.value == SelectionState.Idle
        ) {
            show(sharedUrlCached, viewModel)
        }

        setContent {
            SettingsProvider(calculateWindowSizeClass(this).widthSizeClass) {
                SealTheme(
                    darkTheme = LocalDarkTheme.current.isDarkTheme(),
                    isHighContrastModeEnabled = LocalDarkTheme.current.isHighContrastModeEnabled,
                ) {
                    var preferences by remember {
                        mutableStateOf(DownloadUtil.DownloadPreferences.createFromPreferences())
                    }
                    val sheetValue = viewModel.sheetValueFlow.collectAsStateWithLifecycle().value
                    val state = viewModel.sheetStateFlow.collectAsStateWithLifecycle().value
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val selectionState = viewModel.selectionStateFlow.collectAsStateWithLifecycle().value
                    var showDialog by remember { mutableStateOf(false) }

                    LaunchedEffect(sheetValue, selectionState, askedUrl) {
                        if (sheetValue == DownloadDialogViewModel.SheetValue.Expanded) {
                            showDialog = true
                        } else if (sheetValue == DownloadDialogViewModel.SheetValue.Hidden) {
                            launch { sheetState.hide() }.invokeOnCompletion {
                                showDialog = false
                                if (selectionState == SelectionState.Idle && askedUrl == null) {
                                    this@QuickDownloadActivity.finish()
                                }
                            }
                        }
                    }

                    askedUrl?.let { url ->
                        ShareLinkDialog(
                            url = url,
                            onQuickDownload = {
                                askedUrl = null
                                viewModel.startDownload(listOf(url))
                                finish()
                            },
                            onOpenInBrowser = { openInBrowser(url, viewModel) },
                            onDismissRequest = { finish() },
                        )
                    }

                    if (showDialog) {
                        DownloadDialog(
                            state = state,
                            sheetState = sheetState,
                            config = Config(),
                            preferences = preferences,
                            onPreferencesUpdate = { preferences = it },
                            onOpenInBrowser = { openInBrowser(it, viewModel) },
                            onActionPost = { viewModel.postAction(it) },
                        )
                    }

                    when (selectionState) {
                        is SelectionState.FormatSelection ->
                            FormatPage(
                                state = selectionState,
                                onDismissRequest = {
                                    viewModel.postAction(Action.Reset)
                                    finish()
                                },
                            )

                        SelectionState.Idle -> Unit
                        is SelectionState.PlaylistSelection ->
                            PlaylistSelectionPage(
                                state = selectionState,
                                onDismissRequest = {
                                    viewModel.postAction(Action.Reset)
                                    finish()
                                },
                            )
                    }
                    ThemedToastHost()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.getSharedURL()?.takeIf { it.isNotBlank() } ?: return
        sharedUrlCached = url
        val viewModel: DownloadDialogViewModel = getViewModel()
        viewModel.postAction(Action.Reset)
        show(url, viewModel)
    }

    private fun show(url: String, viewModel: DownloadDialogViewModel) {
        if (CONFIGURE.getBoolean()) {
            askedUrl = null
            viewModel.postAction(Action.ShowSheet(listOf(url)))
        } else {
            askedUrl = url
            viewModel.postAction(Action.HideSheet)
        }
    }

    private fun openInBrowser(url: String, viewModel: DownloadDialogViewModel) {
        viewModel.postAction(Action.HideSheet)
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(MainActivity.ACTION_OPEN_IN_BROWSER)
                .putExtra(Intent.EXTRA_TEXT, url)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
