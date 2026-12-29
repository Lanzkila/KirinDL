package com.junkfood.seal.ui.page.home

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.util.APP_UPDATE_NOTIFICATIONS
import com.junkfood.seal.util.NotificationUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.UpdateUtil
import kotlinx.coroutines.launch

private const val HOME_UPDATE_PREFERENCES = "kirindl_home_update_alert"
private const val KEY_DISMISSED_STABLE_RELEASE = "dismissed_stable_release"

@Composable
fun KirinDLHomeUpdateAlert(onOpenUpdate: (UpdateUtil.Release, () -> Unit) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val automaticChecksEnabled = PreferenceUtil.isAutoUpdateEnabled()
    val availableUpdate by UpdateUtil.availableAppUpdate.collectAsStateWithLifecycle()
    val preferences =
        remember(context) {
            context.getSharedPreferences(HOME_UPDATE_PREFERENCES, Context.MODE_PRIVATE)
        }

    var dismissedReleaseKey by remember(preferences) {
        mutableStateOf(preferences.getString(KEY_DISMISSED_STABLE_RELEASE, null))
    }

    fun refreshUpdates() {
        if (!automaticChecksEnabled) return
        scope.launch {
            // Revalidate the cached result after a channel switch before displaying it.
            UpdateUtil.restoreCachedAvailableUpdate(context)
            if (!PreferenceUtil.isNetworkAvailableForDownload()) return@launch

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
                    error.printStackTrace()
                }
        }
    }

    LaunchedEffect(context, automaticChecksEnabled) {
        if (automaticChecksEnabled) {
            UpdateUtil.restoreCachedAvailableUpdate(context)
            refreshUpdates()
        }
    }

    // The Home destination resumes after navigating back from Settings. Re-checking here
    // picks up a changed Stable/Pre-release selection without changing About's implementation.
    DisposableEffect(context, lifecycleOwner, automaticChecksEnabled) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME && automaticChecksEnabled) {
                    refreshUpdates()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val releaseToShow =
        availableUpdate?.takeIf { automaticChecksEnabled }?.takeIf { release ->
            release.draft != true &&
                !(release.tagName ?: release.name).isNullOrBlank() &&
                UpdateUtil.run { release.hasDownloadableApk() }
        }
    val releaseKey = releaseToShow?.let(::updateReleaseKey)
    val isDismissed = releaseKey != null && releaseKey == dismissedReleaseKey

    if (releaseToShow != null && !isDismissed) {
        HomeUpdateAlertCard(
            release = releaseToShow,
            onOpen = {
                onOpenUpdate(releaseToShow) {
                    val key = updateReleaseKey(releaseToShow)
                    dismissedReleaseKey = key
                    preferences.edit().putString(KEY_DISMISSED_STABLE_RELEASE, key).apply()
                }
            },
            onDismiss = {
                val key = updateReleaseKey(releaseToShow)
                dismissedReleaseKey = key
                preferences.edit().putString(KEY_DISMISSED_STABLE_RELEASE, key).apply()
            },
        )
    }
}

@Composable
private fun HomeUpdateAlertCard(
    release: UpdateUtil.Release,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val version =
        (release.tagName ?: release.name ?: "New version")
            .removePrefix("v")
            .takeIf(String::isNotBlank)
            ?: "New version"
    val channelLabel = if (release.preRelease == true) "Pre-release" else "Stable"

    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NewReleases,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp).size(23.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "KirinDL update available",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "v$version • $channelLabel • Tap to view release notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
            }

            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Clear,
                    contentDescription = "Dismiss this update",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

private fun updateReleaseKey(release: UpdateUtil.Release): String {
    val tag =
        release.tagName?.takeIf { it.isNotBlank() }
            ?: release.name?.takeIf { it.isNotBlank() }
            ?: "unknown"
    return if (release.preRelease == true) "pre-release:${tag.trim()}" else tag.trim()
}
