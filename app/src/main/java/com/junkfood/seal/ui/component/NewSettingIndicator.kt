package com.junkfood.seal.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.PreferenceUtil.updateBoolean

private const val SEEN_KEY_PREFIX = "new_setting_indicator_seen_"

/**
 * Registry for settings menu entries that should currently show the new indicator.
 *
 * When introducing another menu entry, give it a stable, unique ID, add that ID to
 * `announcedSettingIds`, and pass the same ID as `newSettingId` to `PreferenceItem`.
 * Use a new ID for a later announcement of the same screen so users can see it again.
 */
object NewSettingIndicator {
    const val ENGINE_UPDATES = "engine_updates"

    private val announcedSettingIds = setOf(ENGINE_UPDATES)

    fun shouldShow(settingId: String): Boolean =
        shouldShowNewSettingIndicator(
            isAnnounced = settingId in announcedSettingIds,
            isSeen = seenKey(settingId).getBoolean(),
        )

    fun hasUnread(): Boolean =
        hasUnreadNewSettingIndicators(announcedSettingIds) { seenKey(it).getBoolean() }

    fun markAllRead() {
        announcedSettingIds.forEach(::markSeen)
    }

    fun markSeen(settingId: String) {
        if (settingId in announcedSettingIds) {
            seenKey(settingId).updateBoolean(true)
        }
    }

    private fun seenKey(settingId: String): String = SEEN_KEY_PREFIX + settingId
}

internal fun shouldShowNewSettingIndicator(
    isAnnounced: Boolean,
    isSeen: Boolean,
): Boolean = isAnnounced && !isSeen

internal fun hasUnreadNewSettingIndicators(
    announcedSettingIds: Set<String>,
    isSeen: (String) -> Boolean,
): Boolean = announcedSettingIds.any { !isSeen(it) }

@Composable
internal fun rememberNewSettingIndicatorState(settingId: String): MutableState<Boolean> =
    remember(settingId) {
        mutableStateOf(NewSettingIndicator.shouldShow(settingId))
    }

@Composable
internal fun NewSettingDot() {
    Box(
        modifier =
            Modifier
                .size(6.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                )
    )
}
