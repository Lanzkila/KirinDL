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
}
