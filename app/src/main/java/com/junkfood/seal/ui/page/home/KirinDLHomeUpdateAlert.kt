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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.ui.page.UpdateDialog
import com.junkfood.seal.util.DEFAULT_INTERVAL
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.UpdateUtil

private const val HOME_UPDATE_PREFERENCES = "kirindl_home_update_alert"
private const val KEY_DISMISSED_STABLE_RELEASE = "dismissed_stable_release"

/**
 * Displays the latest Stable KirinDL update on Home.
 *
 * Automatic checking follows the existing App Update preference and cooldown. The About page
 * remains an independent manual entry point, so dismissing this alert never blocks a manual check.
 */
@Composable
fun KirinDLHomeUpdateAlert() {
    val context = LocalContext.current
    val availableUpdate by UpdateUtil.availableAppUpdate.collectAsStateWithLifecycle()
    val preferences =
        remember(context) {
            context.getSharedPreferences(HOME_UPDATE_PREFERENCES, Context.MODE_PRIVATE)
        }

    var dismissedReleaseKey by remember(preferences) {
        mutableStateOf(preferences.getString(KEY_DISMISSED_STABLE_RELEASE, null))
    }
    var selectedRelease by remember { mutableStateOf<UpdateUtil.Release?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        if (!PreferenceUtil.isAutoUpdateEnabled()) return@LaunchedEffect

        // Restore a valid cached Stable release immediately, then refresh it when due.
        val cachedRelease = UpdateUtil.restoreCachedAvailableUpdate(context)
        if (
            UpdateUtil.shouldRunAutomaticUpdateCheck(
                context = context,
                intervalMs = DEFAULT_INTERVAL,
            )
        ) {
            // checkForUpdateResult keeps the cached StateFlow value intact if the network fails.
            UpdateUtil.checkForUpdateResult(context).onFailure {
                if (cachedRelease != null) {
                    // The cached release was already restored into availableAppUpdate above.
                }
            }
        }
    }

    val stableRelease =
        availableUpdate?.takeIf { release ->
            release.draft != true &&
                release.preRelease != true &&
                !(release.tagName ?: release.name).isNullOrBlank()
        }
    val releaseKey = stableRelease?.let(::stableReleaseKey)
    val isDismissed = releaseKey != null && releaseKey == dismissedReleaseKey

    if (stableRelease != null && !isDismissed) {
        HomeUpdateAlertCard(
            release = stableRelease,
            onOpen = {
                selectedRelease = stableRelease
                showUpdateDialog = true
            },
            onDismiss = {
                val key = stableReleaseKey(stableRelease)
                dismissedReleaseKey = key
                preferences.edit().putString(KEY_DISMISSED_STABLE_RELEASE, key).apply()
            },
        )
    }

    selectedRelease?.takeIf { showUpdateDialog }?.let { release ->
        UpdateDialog(
            onDismissRequest = {
                // Later/Cancel hides this Stable release on Home only. About can still find it.
                val key = stableReleaseKey(release)
                dismissedReleaseKey = key
                preferences.edit().putString(KEY_DISMISSED_STABLE_RELEASE, key).apply()
                showUpdateDialog = false
                selectedRelease = null
            },
            release = release,
            isUpdateAvailable = true,
            useInAppUpdate = true,
            onUpdateLaunched = {
                // Do not dismiss the release: the user may cancel Android's package installer.
                showUpdateDialog = false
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
                    text = "v$version • Stable • Tap to view release notes",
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

private fun stableReleaseKey(release: UpdateUtil.Release): String =
    (release.tagName ?: release.name ?: "stable-update").trim()
