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
 * These tests exercise Android SharedPreferences only.
 *
 * Use the platform Application so the production App.onCreate() does not initialize MMKV,
 * whose native library is unavailable in Robolectric's JVM test environment.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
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
    @Test
    fun subtitleDropdownStatePersistsAcrossPageRecreation() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val remembered = RememberLastPage(context)
        remembered.toggle(MoreToolsDropdownSection.SUBTITLE)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, remembered.expandedSection)

        val restored = RememberLastPage(context)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, restored.expandedSection)
    }

    @Test
    fun selectingSubtitleReplacesThePreviouslyExpandedKaraokeCategory() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("more_tools_last_page", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val remembered = RememberLastPage(context)
        remembered.toggle(MoreToolsDropdownSection.KARAOKE)
        assertEquals(MoreToolsDropdownSection.KARAOKE, remembered.expandedSection)

        remembered.toggle(MoreToolsDropdownSection.SUBTITLE)
        assertEquals(MoreToolsDropdownSection.SUBTITLE, remembered.expandedSection)
    }

}
