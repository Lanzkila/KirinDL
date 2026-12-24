package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokMediaRoutingTest {
    @Test
    fun directVideoPostsUseYtDlp() {
        assertEquals(
            TikTokMediaRouting.Route.YTDLP,
            TikTokMediaRouting.routeFor("https://www.tiktok.com/@creator/video/1234567890"),
        )
        assertEquals(
            TikTokMediaRouting.Route.YTDLP,
            TikTokMediaRouting.routeFor("https://m.tiktok.com/v/1234567890"),
        )
    }

    @Test
    fun photoPostsUseGalleryDl() {
        assertEquals(
            TikTokMediaRouting.Route.GALLERY_DL,
            TikTokMediaRouting.routeFor("https://www.tiktok.com/@creator/photo/1234567890"),
        )
    }

    @Test
    fun profilesUseGalleryDl() {
        assertEquals(
            TikTokMediaRouting.Route.GALLERY_DL,
            TikTokMediaRouting.routeFor("https://www.tiktok.com/@creator"),
        )
    }

    @Test
    fun sharedProfileLinksUseGalleryDl() {
        assertEquals(
            TikTokMediaRouting.Route.GALLERY_DL,
            TikTokMediaRouting.routeFor("https://www.tiktok.com/share/user/188294915489964032"),
        )
        assertEquals(
            TikTokMediaRouting.Route.GALLERY_DL,
            TikTokMediaRouting.routeFor("https://m.tiktok.com/h5/share/usr/188294915489964032.html"),
        )
    }

    @Test
    fun shortAndShareLinksAreProbedBeforeSelectingAnEngine() {
        assertEquals(
            TikTokMediaRouting.Route.PROBE_WITH_YTDLP,
            TikTokMediaRouting.routeFor("https://vm.tiktok.com/ZM123456/"),
        )
        assertEquals(
            TikTokMediaRouting.Route.PROBE_WITH_YTDLP,
            TikTokMediaRouting.routeFor("https://www.tiktok.com/t/ZM123456/"),
        )
    }

    @Test
    fun unrelatedHostsAreNotClassifiedAsTikTok() {
        assertEquals(
            TikTokMediaRouting.Route.NOT_TIKTOK,
            TikTokMediaRouting.routeFor("https://example.com/@creator/video/123"),
        )
        assertFalse(TikTokMediaRouting.isTikTokUrl("https://evil-tiktok.com/@creator/video/123"))
        assertTrue(TikTokMediaRouting.isTikTokUrl("https://vm.tiktok.com/ZM123456/"))
    }
}
