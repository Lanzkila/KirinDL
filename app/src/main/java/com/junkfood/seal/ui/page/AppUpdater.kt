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

        val result =
            UpdateUtil.checkForUpdateIfDue(
                context = context,
                intervalMs = UpdateUtil.AUTO_UPDATE_CHECK_INTERVAL_MS,
            ) ?: return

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

    LaunchedEffect(context, lifecycleOwner) {
        UpdateUtil.syncInstalledVersionState(context)

        // Restore and validate the saved release before starting network checks.
        UpdateUtil.restoreCachedAvailableUpdate(context)?.let { cached ->
            if (APP_UPDATE_NOTIFICATIONS.getBoolean()) {
                NotificationUtil.notifyAppUpdateAvailable(cached)
            }
        }

        // Check immediately on resume, then periodically while KirinDL stays in the foreground.
        // repeatOnLifecycle cancels the loop in the background and restarts it on the next resume.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                refreshUpdates()
                delay(UpdateUtil.AUTO_UPDATE_CHECK_INTERVAL_MS)
            }
        }
    }
}
