package com.junkfood.seal.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewSettingIndicatorTest {
    @Test
    fun activeUnreadAnnouncementShowsIndicator() {
        assertTrue(shouldShowNewSettingIndicator(isActive = true, isSeen = false))
    }

    @Test
    fun readAnnouncementHidesIndicator() {
        assertFalse(shouldShowNewSettingIndicator(isActive = true, isSeen = true))
    }

    @Test
    fun expiredOrNotYetIntroducedAnnouncementDoesNotShowIndicator() {
        assertFalse(shouldShowNewSettingIndicator(isActive = false, isSeen = false))
    }

    @Test
    fun announcementIsActiveStartingAtItsIntroductionVersion() {
        assertTrue(
            isSettingAnnouncementActive(
                currentVersion = "3.3.0",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = "3.4.0",
            )
        )
    }

    @Test
    fun announcementExpiresAtTheConfiguredVersion() {
        assertFalse(
            isSettingAnnouncementActive(
                currentVersion = "3.4.0",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = "3.4.0",
            )
        )
    }

    @Test
    fun announcementRemainsActiveBeforeItsExpiryVersion() {
        assertTrue(
            isSettingAnnouncementActive(
                currentVersion = "3.3.9",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = "3.4.0",
            )
        )
    }

    @Test
    fun announcementCanHaveNoExpiryVersion() {
        assertTrue(
            isSettingAnnouncementActive(
                currentVersion = "4.2.0",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = null,
            )
        )
    }

    @Test
    fun versionBeforeIntroductionDoesNotActivateAnnouncement() {
        assertFalse(
            isSettingAnnouncementActive(
                currentVersion = "3.2.9",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = "3.4.0",
            )
        )
    }

    @Test
    fun invalidVersionFailsClosed() {
        assertFalse(
            isSettingAnnouncementActive(
                currentVersion = "unknown",
                introducedInVersion = "3.3.0",
                expiresAfterVersion = null,
            )
        )
    }

    @Test
    fun unreadAnnouncementsAreTrackedIndependently() {
        val announcedIds = setOf("engine_updates", "interface_refresh", "new_download_tool")
        val seenIds = setOf("engine_updates")

        assertTrue(hasUnreadNewSettingIndicators(announcedIds) { it in seenIds })
        assertFalse(hasUnreadNewSettingIndicators(announcedIds) { true })
        assertFalse(hasUnreadNewSettingIndicators(emptySet()) { false })
    }
}
