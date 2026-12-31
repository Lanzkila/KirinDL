package com.junkfood.seal.ui.page.settings.interaction

import androidx.compose.foundation.lazy.LazyColumn
// Temporarily disabled with Settings announcement indicators.
// import androidx.compose.material.icons.Icons
// Temporarily disabled with Settings announcement indicators.
// import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import com.junkfood.seal.R
import com.junkfood.seal.ui.component.BackButton
// Temporarily disabled with Settings announcement indicators.
// import com.junkfood.seal.ui.component.NewSettingIndicator
import com.junkfood.seal.ui.component.PreferenceItem
import com.junkfood.seal.ui.component.PreferenceSubtitle
import com.junkfood.seal.ui.component.PreferenceSwitch
import com.junkfood.seal.util.DOWNLOAD_TYPE_INITIALIZATION
import com.junkfood.seal.util.CONFIRM_CANCEL_DOWNLOAD
import com.junkfood.seal.util.CLIPBOARD_URL_SUGGESTION
import com.junkfood.seal.util.DOWNLOAD_SWIPE_ACTIONS
import com.junkfood.seal.util.INTERACTION_HAPTIC_FEEDBACK
import com.junkfood.seal.util.PreferenceUtil.getInt
import com.junkfood.seal.util.PreferenceUtil.updateInt
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.PreferenceUtil.updateBoolean
import com.junkfood.seal.util.USE_PREVIOUS_SELECTION

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractionPreferencePage(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // Temporarily disabled with Settings announcement indicators.
    //     var hasUnreadSettings by remember { mutableStateOf(NewSettingIndicator.hasUnread()) }

    var showDownloadTypeDialog by remember { mutableStateOf(false) }
    var confirmCancelDownload by remember { mutableStateOf(CONFIRM_CANCEL_DOWNLOAD.getBoolean()) }
    var clipboardUrlSuggestion by remember { mutableStateOf(CLIPBOARD_URL_SUGGESTION.getBoolean()) }
    var hapticFeedback by remember { mutableStateOf(INTERACTION_HAPTIC_FEEDBACK.getBoolean()) }
    var swipeActions by remember { mutableStateOf(DOWNLOAD_SWIPE_ACTIONS.getBoolean()) }
    val initialType by
        remember(showDownloadTypeDialog) {
            mutableIntStateOf(DOWNLOAD_TYPE_INITIALIZATION.getInt())
        }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = stringResource(id = R.string.interface_and_interaction)) },
                scrollBehavior = scrollBehavior,
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) {
        LazyColumn(modifier = Modifier, contentPadding = it) {
            // Temporarily disabled: no Settings indicators are currently shown.
            // if (hasUnreadSettings) {
            // item {
            // PreferenceItem(
            // title = "Mark all read",
            // description = "Dismiss all new-setting indicators in Settings.",
            // icon = Icons.Outlined.Check,
            // onClick = {
            // NewSettingIndicator.markAllRead()
            // hasUnreadSettings = false
            // },
            // )
            // }
            // }


            item {
                PreferenceSubtitle(text = stringResource(id = R.string.settings_before_download))
            }

            item {
                PreferenceItem(
                    title = "Default download type",
                    description =
                        when (initialType) {
                            USE_PREVIOUS_SELECTION ->
                                "Remember the previous Audio/Video selection"
                            else -> "No remembered default; choose when configuring a download"
                        },
                ) {
                    showDownloadTypeDialog = true
                }
            }

            item {
                PreferenceSubtitle(text = "Download confirmation")
            }
            item {
                PreferenceSwitch(
                    title = "Confirm Cancel Download",
                    description = "Ask before stopping a running or queued download.",
                    isChecked = confirmCancelDownload,
                    onClick = {
                        confirmCancelDownload = !confirmCancelDownload
                        CONFIRM_CANCEL_DOWNLOAD.updateBoolean(confirmCancelDownload)
                    },
                )
            }

            item {
                PreferenceSubtitle(text = "Touch & Gestures")
            }
            item {
                PreferenceSwitch(
                    title = "Haptic Feedback",
                    description = "Use subtle vibration for tap and long-press actions.",
                    isChecked = hapticFeedback,
                    onClick = {
                        hapticFeedback = !hapticFeedback
                        INTERACTION_HAPTIC_FEEDBACK.updateBoolean(hapticFeedback)
                    },
                )
            }
            item {
                PreferenceSwitch(
                    title = "Swipe Actions",
                    description = "Swipe a download card to reveal its quick actions.",
                    isChecked = swipeActions,
                    onClick = {
                        swipeActions = !swipeActions
                        DOWNLOAD_SWIPE_ACTIONS.updateBoolean(swipeActions)
                    },
                )
            }

            item {
                PreferenceSubtitle(text = "Link Input")
            }
            item {
                PreferenceSwitch(
                    title = "Clipboard URL Suggestion",
                    description = "Show a paste suggestion when a valid URL is found in the clipboard.",
                    isChecked = clipboardUrlSuggestion,
                    onClick = {
                        clipboardUrlSuggestion = !clipboardUrlSuggestion
                        CLIPBOARD_URL_SUGGESTION.updateBoolean(clipboardUrlSuggestion)
                    },
                )
            }

            // Card Shortcuts are temporarily disabled. Keep this block for later reactivation.
            // item {
            //     PreferenceSubtitle(text = "Card Shortcuts")
            // }
            // item {
            //     PreferenceInfo(text = "Long-press a download card to open its quick-action menu.")
            // }
            // item {
            //     PreferenceInfo(text = "Use Undo in the removal snackbar to restore a task before it is removed.")
            // }
        }
    }

    if (showDownloadTypeDialog) {
        DownloadTypeCustomizationDialog(
            onDismissRequest = { showDownloadTypeDialog = false },
            selectedItem = initialType,
        ) {
            DOWNLOAD_TYPE_INITIALIZATION.updateInt(it)
            showDownloadTypeDialog = false
        }
    }
}
