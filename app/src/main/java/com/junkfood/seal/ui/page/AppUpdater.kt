package com.junkfood.seal.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.junkfood.seal.util.APP_UPDATE_NOTIFICATIONS
import com.junkfood.seal.util.NotificationUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.UpdateUtil
import kotlinx.coroutines.delay

@Composable
fun AppUpdater() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    suspend fun refreshUpdates() {
        if (
            !PreferenceUtil.isNetworkAvailable() ||
                !PreferenceUtil.isAutoUpdateEnabled()
        ) {
            return
        }

        UpdateUtil.checkForUpdateNow(context)
            .onSuccess { candidate ->
                if (candidate != null && APP_UPDATE_NOTIFICATIONS.getBoolean()) {
                    NotificationUtil.notifyAppUpdateAvailable(candidate)
                }
            }
            .onFailure { error ->
                // Failed requests are retried on the next foreground polling cycle.
                error.printStackTrace()
            }
    }

    LaunchedEffect(context, lifecycleOwner) {
        UpdateUtil.syncInstalledVersionState(context)

        // Restore a valid cached update before the first foreground check.
        UpdateUtil.restoreCachedAvailableUpdate(context)?.let { cached ->
            if (APP_UPDATE_NOTIFICATIONS.getBoolean()) {
                NotificationUtil.notifyAppUpdateAvailable(cached)
            }
        }

        // No cooldown: check immediately and keep checking while KirinDL is foregrounded.
        // The loop pauses in the background and starts again immediately on the next resume.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                refreshUpdates()
                delay(UpdateUtil.FOREGROUND_UPDATE_POLL_INTERVAL_MS)
            }
        }
    }
}
