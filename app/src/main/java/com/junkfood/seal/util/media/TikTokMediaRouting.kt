package com.junkfood.seal.util

import java.net.URI

/**
 * Selects the Home preview/download engine for TikTok URLs.
 *
 * Direct video and photo paths are unambiguous. Short links and share URLs are probed with
 * yt-dlp first, then fall back to Gallery-DL when no video stream is returned.
 */
object TikTokMediaRouting {
    enum class Route {
        NOT_TIKTOK,
        GALLERY_DL,
        YTDLP,
        PROBE_WITH_YTDLP,
    }

    private val tiktokHosts = setOf(
        "tiktok.com",
        "www.tiktok.com",
        "m.tiktok.com",
        "vm.tiktok.com",
        "vt.tiktok.com",
        "t.tiktok.com",
        "v.tiktok.com",
    )

    fun isTikTokUrl(raw: String): Boolean {
        val uri = parse(raw) ?: return false
        val host = uri.host.orEmpty().lowercase()
        return host in tiktokHosts || host.endsWith(".tiktok.com")
    }

    fun routeFor(raw: String): Route {
        val uri = parse(raw) ?: return Route.NOT_TIKTOK
        val host = uri.host.orEmpty().lowercase()
        if (host !in tiktokHosts && !host.endsWith(".tiktok.com")) {
            return Route.NOT_TIKTOK
        }

        val segments = uri.path.orEmpty()
            .split('/')
            .filter(String::isNotBlank)
            .map(String::lowercase)

        return when {
            // TikTok photo posts are not video streams; use Gallery-DL's TikTok photo extractor.
            "photo" in segments -> Route.GALLERY_DL

            // Direct video posts are handled by yt-dlp.
            "video" in segments || segments.firstOrNull() == "v" -> Route.YTDLP

            // User pages and profile-share URLs use Gallery-DL.
            segments.firstOrNull()?.startsWith("@") == true ||
                "user" in segments ||
                "usr" in segments -> Route.GALLERY_DL

            // Short/share URLs need resolving by an extractor before the engine is chosen.
            else -> Route.PROBE_WITH_YTDLP
        }
    }

    private fun parse(raw: String): URI? =
        runCatching { URI(raw.trim()) }
            .getOrNull()
            ?.takeIf { it.scheme?.lowercase() in setOf("http", "https") }
}
