package com.junkfood.seal.ui.page.tools

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RememberLastPageTest {
    @Test
    fun karaokeDropdownStatePersistsAcrossPageRecreation() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val remembered = RememberLastPage(context)
        assertEquals(MoreToolsDropdownSection.NONE, remembered.expandedSection)

        remembered.toggle(MoreToolsDropdownSection.KARAOKE)
        assertEquals(MoreToolsDropdownSection.KARAOKE, remembered.expandedSection)

        val restored = RememberLastPage(context)
        assertEquals(MoreToolsDropdownSection.KARAOKE, restored.expandedSection)
    }

    @Test
    fun selectingKaraokeReplacesThePreviouslyExpandedCategory() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val remembered = RememberLastPage(context)
        remembered.toggle(MoreToolsDropdownSection.VIDEO)
        assertEquals(MoreToolsDropdownSection.VIDEO, remembered.expandedSection)

        remembered.toggle(MoreToolsDropdownSection.KARAOKE)
        assertEquals(MoreToolsDropdownSection.KARAOKE, remembered.expandedSection)
    }
}
