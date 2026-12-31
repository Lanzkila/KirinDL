package com.junkfood.seal.ui.component

/*
 * TEMPORARILY DISABLED: expanded version-scoped settings announcement implementation.
 * The implementation is retained in this comment for possible future reactivation.
 * The original DOT-only logic remains in source below, but its Settings UI attachment is commented out.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.junkfood.seal.BuildConfig
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.PreferenceUtil.updateBoolean

private const val SEEN_KEY_PREFIX = "new_setting_indicator_seen_"

enum class SettingAnnouncementStyle {
    DOT,
    NEW,
    UPDATED,
}

/**
 * A version-scoped announcement attached to any Settings menu or submenu item.
 *
 * [introducedInVersion] starts a fresh read state for the announcement.
 * [expiresAfterVersion] is exclusive: the indicator is hidden at that version and newer.
 * Re-announcing the same item in a later version resets its read state automatically.
 */
data class SettingAnnouncement(
    val id: String,
    val style: SettingAnnouncementStyle,
    val introducedInVersion: String,
    val expiresAfterVersion: String? = null,
    val animate: Boolean = true,
    val migrateLegacySeenState: Boolean = false,
)

/**
 * Central registry for temporary Settings indicators.
 *
 * To announce another menu or submenu item, add an entry here and pass its ID to
 * [PreferenceItem]'s newSettingId. Use DOT for a subtle marker, NEW for a new feature,
 * or UPDATED for a meaningful change. Mark All Read is intentionally hosted by
 * Interface & Interaction; it operates on every currently active announcement.
 */
object NewSettingIndicator {
    const val ENGINE_UPDATES = "engine_updates"

    private val announcements =
        listOf(
            SettingAnnouncement(
                id = ENGINE_UPDATES,
                style = SettingAnnouncementStyle.DOT,
                introducedInVersion = "3.3.0",
                expiresAfterVersion = "3.4.0",
                migrateLegacySeenState = true,
            ),
        )

    private val announcementsById = announcements.associateBy(SettingAnnouncement::id)

    // Reading this map during composition makes menu indicators react immediately when read.
    private val seenState = mutableStateMapOf<String, Boolean>()

    fun announcementFor(settingId: String): SettingAnnouncement? = announcementsById[settingId]

    fun shouldShow(settingId: String): Boolean =
        announcementsById[settingId]?.let(::isUnread) ?: false

    fun hasUnread(): Boolean = announcements.any(::isUnread)

    fun markAllRead() {
        announcements.filter(::isActive).forEach { markSeen(it.id) }
    }

    fun markSeen(settingId: String) {
        val announcement = announcementsById[settingId] ?: return
        if (!isActive(announcement)) return

        val key = versionedSeenKey(announcement)
        key.updateBoolean(true)
        seenState[key] = true
    }

    private fun isUnread(announcement: SettingAnnouncement): Boolean {
        if (!isActive(announcement)) return false

        val key = versionedSeenKey(announcement)
        val seen =
            seenState[key]
                ?: (
                    key.getBoolean() ||
                        (announcement.migrateLegacySeenState &&
                            legacySeenKey(announcement.id).getBoolean())
                )

        return shouldShowNewSettingIndicator(isActive = true, isSeen = seen)
    }

    private fun isActive(announcement: SettingAnnouncement): Boolean =
        isSettingAnnouncementActive(
            currentVersion = BuildConfig.VERSION_NAME,
            introducedInVersion = announcement.introducedInVersion,
            expiresAfterVersion = announcement.expiresAfterVersion,
        )

    private fun versionedSeenKey(announcement: SettingAnnouncement): String =
        SEEN_KEY_PREFIX + announcement.id + "_" + announcement.introducedInVersion

    private fun legacySeenKey(settingId: String): String = SEEN_KEY_PREFIX + settingId
}

internal fun isSettingAnnouncementActive(
    currentVersion: String,
    introducedInVersion: String,
    expiresAfterVersion: String?,
): Boolean {
    val introducedComparison = compareVersionNumbers(currentVersion, introducedInVersion) ?: return false
    if (introducedComparison < 0) return false

    if (expiresAfterVersion == null) return true
    val expiryComparison = compareVersionNumbers(currentVersion, expiresAfterVersion) ?: return false
    return expiryComparison < 0
}

private fun compareVersionNumbers(first: String, second: String): Int? {
    fun components(value: String): List<Int>? {
        val matches = Regex("""\d+""").findAll(value).toList()
        if (matches.isEmpty()) return null
        return matches.map { it.value.toIntOrNull() ?: return null }
    }

    val left = components(first) ?: return null
    val right = components(second) ?: return null
    val componentCount = maxOf(left.size, right.size)

    for (index in 0 until componentCount) {
        val leftValue = left.getOrElse(index) { 0 }
        val rightValue = right.getOrElse(index) { 0 }
        if (leftValue != rightValue) return leftValue.compareTo(rightValue)
    }

    return 0
}

internal fun shouldShowNewSettingIndicator(
    isActive: Boolean,
    isSeen: Boolean,
): Boolean = isActive && !isSeen

internal fun hasUnreadNewSettingIndicators(
    announcedIds: Set<String>,
    isSeen: (String) -> Boolean,
): Boolean = announcedIds.any { !isSeen(it) }

@Composable
internal fun SettingAnnouncementIndicator(
    announcement: SettingAnnouncement,
    visible: Boolean,
) {
    val enterTransition =
        if (announcement.animate) {
            fadeIn(animationSpec = tween(180)) +
                scaleIn(initialScale = 0.82f, animationSpec = tween(180))
        } else {
            EnterTransition.None
        }
    val exitTransition =
        if (announcement.animate) {
            fadeOut(animationSpec = tween(130)) +
                scaleOut(targetScale = 0.82f, animationSpec = tween(130))
        } else {
            ExitTransition.None
        }

    AnimatedVisibility(
        visible = visible,
        enter = enterTransition,
        exit = exitTransition,
    ) {
        Box(modifier = Modifier.padding(start = 6.dp)) {
            when (announcement.style) {
                SettingAnnouncementStyle.DOT -> {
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
                SettingAnnouncementStyle.NEW -> {
                    SettingAnnouncementPill(
                        label = "NEW",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                SettingAnnouncementStyle.UPDATED -> {
                    SettingAnnouncementPill(
                        label = "UPDATED",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingAnnouncementPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Text(
        text = label,
        modifier =
            Modifier
                .background(containerColor, CircleShape)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        color = contentColor,
        style =
            MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
            ),
        maxLines = 1,
    )
}

*/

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
