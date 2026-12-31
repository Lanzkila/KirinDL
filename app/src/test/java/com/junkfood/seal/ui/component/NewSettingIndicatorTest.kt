package com.junkfood.seal.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewSettingIndicatorTest {
    @Test
    fun announcedAndUnseenSettingShowsIndicator() {
        assertTrue(
            shouldShowNewSettingIndicator(
                isAnnounced = true,
                isSeen = false,
            )
        )
    }

    @Test
    fun seenSettingHidesIndicator() {
        assertFalse(
            shouldShowNewSettingIndicator(
                isAnnounced = true,
                isSeen = true,
            )
        )
    }

    @Test
    fun unannouncedSettingDoesNotShowIndicator() {
        assertFalse(
            shouldShowNewSettingIndicator(
                isAnnounced = false,
                isSeen = false,
            )
        )
    }

    @Test
    fun markAllReadIsNeededOnlyWhenAnAnnouncementIsUnread() {
        val announcedIds = setOf("engine_updates", "interface_refresh")
        val seenIds = setOf("engine_updates")

        assertTrue(
            hasUnreadNewSettingIndicators(announcedIds) { it in seenIds }
        )
        assertFalse(
            hasUnreadNewSettingIndicators(announcedIds) { true }
        )
        assertFalse(
            hasUnreadNewSettingIndicators(emptySet()) { false }
        )
    }
}
