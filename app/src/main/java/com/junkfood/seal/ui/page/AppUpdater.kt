package com.junkfood.seal.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.junkfood.seal.util.APP_UPDATE_NOTIFICATIONS
import com.junkfood.seal.util.NotificationUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.UpdateUtil
import kotlinx.coroutines.launch

@Composable
fun AppUpdater() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    fun refreshUpdates() {
        scope.launch {
            if (
                !PreferenceUtil.isNetworkAvailableForDownload() ||
                    !PreferenceUtil.isAutoUpdateEnabled()
            ) {
                return@launch
            }

            val result =
                UpdateUtil.checkForUpdateIfDue(
                    context = context,
                    intervalMs = UpdateUtil.AUTO_UPDATE_CHECK_INTERVAL_MS,
                ) ?: return@launch

            result
                .onSuccess { candidate ->
                    if (candidate != null && APP_UPDATE_NOTIFICATIONS.getBoolean()) {
                        NotificationUtil.notifyAppUpdateAvailable(candidate)
                    }
                }
                .onFailure { error ->
                    // Failed checks are not recorded as successful checks.
                    error.printStackTrace()
                }
        }
    }

    LaunchedEffect(context) {
        UpdateUtil.syncInstalledVersionState(context)

        // Restore and validate the saved release before attempting a network request.
        UpdateUtil.restoreCachedAvailableUpdate(context)?.let { cached ->
            if (APP_UPDATE_NOTIFICATIONS.getBoolean()) {
                NotificationUtil.notifyAppUpdateAvailable(cached)
            }
        }
        refreshUpdates()
    }

    // Re-check after returning to KirinDL. A release published since the last successful
    // check is therefore picked up on the next resume, subject to the one-hour cooldown.
    DisposableEffect(context, lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshUpdates()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
