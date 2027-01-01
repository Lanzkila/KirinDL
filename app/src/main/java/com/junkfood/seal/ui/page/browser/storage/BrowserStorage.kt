package com.junkfood.seal.ui.page.browser.storage

import com.junkfood.seal.util.PreferenceUtil.getString
import com.junkfood.seal.util.PreferenceUtil.updateString
import org.json.JSONArray
import org.json.JSONObject

internal data class BrowserLibraryEntry(
    val title: String,
    val url: String,
    val savedAt: Long,
)

internal object BrowserStorage {
    private const val HISTORY_KEY = "kirindl_browser_history_v1"
    private const val BOOKMARKS_KEY = "kirindl_browser_bookmarks_v1"
    private const val MAX_HISTORY_ITEMS = 200
    private const val MAX_BOOKMARK_ITEMS = 500

    fun getHistory(): List<BrowserLibraryEntry> = decode(HISTORY_KEY.getString())

    fun getBookmarks(): List<BrowserLibraryEntry> = decode(BOOKMARKS_KEY.getString())

    fun addHistory(title: String, url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val entries = getHistory().filterNot { it.url == url }.toMutableList()
        entries.add(
            0,
            BrowserLibraryEntry(
                title = title.ifBlank { url },
                url = url,
                savedAt = System.currentTimeMillis(),
            ),
        )
        HISTORY_KEY.updateString(encode(entries.take(MAX_HISTORY_ITEMS)))
    }

    fun toggleBookmark(title: String, url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val entries = getBookmarks().toMutableList()
        val existingIndex = entries.indexOfFirst { it.url == url }
        if (existingIndex >= 0) {
            entries.removeAt(existingIndex)
            BOOKMARKS_KEY.updateString(encode(entries))
            return false
        }
        entries.add(
            0,
            BrowserLibraryEntry(
                title = title.ifBlank { url },
                url = url,
                savedAt = System.currentTimeMillis(),
            ),
        )
        BOOKMARKS_KEY.updateString(encode(entries.take(MAX_BOOKMARK_ITEMS)))
        return true
    }

    fun clearHistory() {
        HISTORY_KEY.updateString("[]")
    }

    private fun decode(raw: String): List<BrowserLibraryEntry> =
        runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url")
                    if (url.isBlank()) continue
                    add(
                        BrowserLibraryEntry(
                            title = item.optString("title").ifBlank { url },
                            url = url,
                            savedAt = item.optLong("savedAt"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())

    private fun encode(entries: List<BrowserLibraryEntry>): String =
        JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject()
                        .put("title", entry.title)
                        .put("url", entry.url)
                        .put("savedAt", entry.savedAt),
                )
            }
        }.toString()
}
