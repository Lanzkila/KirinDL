package com.junkfood.seal.ui.page.tools

import android.app.Application
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * These tests exercise the More Tools category state stored in SharedPreferences.
 * Use the platform Application so production startup does not initialize MMKV in Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RememberLastPageTest {
    private fun resetPreferences(context: Context) {
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun subtitleDropdownStatePersistsAcrossPageRecreation() {
        val context = RuntimeEnvironment.getApplication()
        resetPreferences(context)

        val remembered = RememberLastPage(context)
        remembered.toggle(MoreToolsDropdownSection.SUBTITLE)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, remembered.expandedSection)

        val restored = RememberLastPage(context)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, restored.expandedSection)
    }

    @Test
    fun selectingSubtitleReplacesThePreviouslyExpandedVideoCategory() {
        val context = RuntimeEnvironment.getApplication()
        resetPreferences(context)

        val remembered = RememberLastPage(context)
        remembered.toggle(MoreToolsDropdownSection.VIDEO)
        assertEquals(MoreToolsDropdownSection.VIDEO, remembered.expandedSection)

        remembered.toggle(MoreToolsDropdownSection.SUBTITLE)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, remembered.expandedSection)
    }

    @Test
    fun oldKaraokeCategoryPreferenceFallsBackToNoExpandedCategory() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .putString("expanded_section", "karaoke")
            .commit()

        val restored = RememberLastPage(context)
        assertEquals(MoreToolsDropdownSection.NONE, restored.expandedSection)
    }
}
