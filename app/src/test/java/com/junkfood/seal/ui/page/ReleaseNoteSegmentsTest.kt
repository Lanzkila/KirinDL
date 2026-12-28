package com.junkfood.seal.ui.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNoteSegmentsTest {
    @Test
    fun parsesDetailsSummaryAsCollapsedSectionAndKeepsSurroundingMarkdown() {
        val markdown = """
            # KirinDL v3.2.9

            <details>
            <summary><strong>✦ Highlights</strong></summary>

            - First change
            - Second change
            </details>

            End of notes
        """.trimIndent()

        val segments = parseReleaseNoteSegments(markdown)

        assertEquals(3, segments.size)
        assertTrue(segments[0] is ReleaseNoteSegment.Markdown)
        val collapsed = segments[1] as ReleaseNoteSegment.Collapsible
        assertEquals("✦ Highlights", collapsed.summary)
        assertEquals(listOf("- First change", "- Second change"), collapsed.lines)
        assertTrue(segments[2] is ReleaseNoteSegment.Markdown)
    }

    @Test
    fun leavesUnclosedDetailsMarkupVisibleInsteadOfDroppingContent() {
        val markdown = """
            <details>
            - Keep this content visible
        """.trimIndent()

        val segments = parseReleaseNoteSegments(markdown)

        assertEquals(1, segments.size)
        val plain = segments.single() as ReleaseNoteSegment.Markdown
        assertTrue(plain.lines.any { it.contains("Keep this content visible") })
    }
}
