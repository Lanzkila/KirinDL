package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KirinSearchUniversalTest {
    @Test
    fun resolvesDuckDuckGoRedirectsToActualMediaPageUrls() {
        val html =
            """<a class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fwww.tiktok.com%2F%40creator%2Fvideo%2F123&amp;rut=abc">TikTok &amp; clip</a>"""

        val candidate = KirinSearchEngine.parseSearchCandidates(html, limit = 5).single()

        assertEquals("https://www.tiktok.com/@creator/video/123", candidate.url)
        assertEquals("TikTok & clip", candidate.title)
    }

    @Test
    fun acceptsDirectHttpResultsFromDifferentExtractorDomains() {
        val urls =
            listOf(
                "https://www.tiktok.com/@creator/video/123",
                "https://www.instagram.com/reel/ABC123/",
                "https://vimeo.com/123456",
                "https://www.twitch.tv/videos/123456",
                "https://www.bilibili.com/video/BV123",
            )

        urls.forEach { url ->
            assertTrue("Expected URL to be accepted: $url", KirinSearchEngine.looksLikeMediaUrl(url))
        }
    }

    @Test
    fun rejectsNonWebAndMalformedSearchTargets() {
        assertFalse(KirinSearchEngine.looksLikeMediaUrl("artist new song"))
        assertFalse(KirinSearchEngine.looksLikeMediaUrl("ftp://media.example/video"))
        assertFalse(KirinSearchEngine.looksLikeMediaUrl("https:///missing-host"))

        assertEquals(null, KirinSearchEngine.normalizeSearchResultUrl("javascript:alert(1)"))
        assertEquals(
            null,
            KirinSearchEngine.normalizeSearchResultUrl(
                "https://duckduckgo.com/l/?uddg=javascript%3Aalert%281%29",
            ),
        )
    }

    @Test
    fun distinguishesDirectVideoUrlsFromCollectionPages() {
        assertTrue(KirinSearchEngine.looksLikeDirectVideoUrl("https://youtu.be/abc123"))
        assertTrue(KirinSearchEngine.looksLikeDirectVideoUrl("https://www.youtube.com/watch?v=abc123"))
        assertTrue(KirinSearchEngine.looksLikeDirectVideoUrl("https://www.bilibili.com/video/BV123"))
        assertTrue(KirinSearchEngine.looksLikeDirectVideoUrl("https://cdn.example/video.mp4?token=abc"))
        assertTrue(KirinSearchEngine.looksLikeDirectVideoUrl("https://cdn.example/live/index.m3u8"))

        assertFalse(KirinSearchEngine.looksLikeDirectVideoUrl("https://www.youtube.com/@creator"))
        assertFalse(KirinSearchEngine.looksLikeDirectVideoUrl("https://www.youtube.com/playlist?list=abc"))
        assertFalse(KirinSearchEngine.looksLikeDirectVideoUrl("https://vimeo.com/123456"))
    }

    @Test
    fun filtersDuplicateAndNonSearchAnchors() {
        val html =
            """
            <a class="result__a" href="https://vimeo.com/123">Vimeo result</a>
            <a class="result-link" href="https://vimeo.com/123">Duplicate</a>
            <a class="other-link" href="https://example.com/no-search-result">Not a search row</a>
            """.trimIndent()

        val candidates = KirinSearchEngine.parseSearchCandidates(html, limit = 10)

        assertEquals(1, candidates.size)
        assertEquals("Vimeo result", candidates.single().title)
    }
    @Test
    fun buildsPlatformSiteFiltersWithoutChangingUniversalSearch() {
        assertEquals("ambient piano", KirinSearchEngine.buildSearchQuery("ambient piano", emptyList()))
        assertEquals(
            "(site:tiktok.com OR site:twitch.tv) ambient piano",
            KirinSearchEngine.buildSearchQuery("ambient piano", listOf("tiktok.com", "twitch.tv")),
        )
    }

    @Test
    fun ignoresInvalidAndDuplicatePlatformSiteFilters() {
        assertEquals(
            "(site:kick.com) live stream",
            KirinSearchEngine.buildSearchQuery(
                "live stream",
                listOf("kick.com", "kick.com", "bad domain", "https://example.com"),
            ),
        )
    }

}