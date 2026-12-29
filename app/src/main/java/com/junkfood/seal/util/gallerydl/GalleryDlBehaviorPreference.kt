package com.junkfood.seal.util

import android.net.Uri
import com.junkfood.seal.App
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Behavior switches for Kirin Gallery DL that should survive app restarts. */
object GalleryDlBehaviorPreference {
    private const val PREFS_NAME = "kirin_gallery_behavior"
    private const val KEY_CONFIRM_BEFORE_DOWNLOAD = "confirm_before_download"
    private const val KEY_PENDING_HOME_URL = "pending_home_url"
    private const val KEY_EXPORT_FILTER = "export_filter"
    private const val KEY_EXPERT_CONFIG_ENABLED = "expert_config_enabled"
    private const val KEY_SITE_EXPORT_PREFIX = "site_export_"
    private const val KEY_LAST_TAB = "last_tab"

    const val EXPORT_ALL = 0
    const val EXPORT_IMAGES = 1
    const val EXPORT_VIDEOS = 2
    const val EXPORT_MEDIA = 3

    private val preferences by lazy { App.context.getSharedPreferences(PREFS_NAME, 0) }

    private val mutableConfirmBeforeDownload =
        MutableStateFlow(preferences.getBoolean(KEY_CONFIRM_BEFORE_DOWNLOAD, true))
    private val mutableExportFilter =
        MutableStateFlow(preferences.getInt(KEY_EXPORT_FILTER, EXPORT_ALL))
    private val mutableExpertConfigEnabled =
        MutableStateFlow(preferences.getBoolean(KEY_EXPERT_CONFIG_ENABLED, false))

    val confirmBeforeDownload = mutableConfirmBeforeDownload.asStateFlow()
    val exportFilter = mutableExportFilter.asStateFlow()
    val expertConfigEnabled = mutableExpertConfigEnabled.asStateFlow()

    fun setConfirmBeforeDownload(value: Boolean) {
        preferences.edit().putBoolean(KEY_CONFIRM_BEFORE_DOWNLOAD, value).apply()
        mutableConfirmBeforeDownload.value = value
    }

    fun setExportFilter(value: Int) {
        val safeValue = value.takeIf { it in EXPORT_ALL..EXPORT_MEDIA } ?: EXPORT_ALL
        preferences.edit().putInt(KEY_EXPORT_FILTER, safeValue).apply()
        mutableExportFilter.value = safeValue
    }

    fun exportFilterLabel(value: Int = mutableExportFilter.value): String =
        when (value) {
            EXPORT_IMAGES -> "Images only"
            EXPORT_VIDEOS -> "Videos only"
            EXPORT_MEDIA -> "Images + videos"
            else -> "All files"
        }

    fun setExpertConfigEnabled(value: Boolean) {
        preferences.edit().putBoolean(KEY_EXPERT_CONFIG_ENABLED, value).apply()
        mutableExpertConfigEnabled.value = value
    }

    fun isExpertConfigEnabled(): Boolean = mutableExpertConfigEnabled.value

    fun siteExportFilter(url: String): Int? {
        val key = sitePreferenceKey(url) ?: return null
        if (!preferences.contains(key)) return null
        return preferences
            .getInt(key, EXPORT_ALL)
            .takeIf { it in EXPORT_ALL..EXPORT_MEDIA }
    }

    fun effectiveExportFilter(url: String): Int = siteExportFilter(url) ?: mutableExportFilter.value

    fun rememberSiteExportFilter(url: String, value: Int) {
        val key = sitePreferenceKey(url) ?: return
        val safeValue = value.takeIf { it in EXPORT_ALL..EXPORT_MEDIA } ?: EXPORT_ALL
        preferences.edit().putInt(key, safeValue).apply()
    }

    fun clearSiteExportFilter(url: String) {
        val key = sitePreferenceKey(url) ?: return
        preferences.edit().remove(key).apply()
    }

    /** Snapshot and restore per-site export choices as part of a settings backup. */
    fun getSiteExportFilters(): Map<String, Int> =
        preferences.all.entries.mapNotNull { (key, value) ->
            if (!key.startsWith(KEY_SITE_EXPORT_PREFIX)) return@mapNotNull null
            val filter = (value as? Int) ?: return@mapNotNull null
            if (filter !in EXPORT_ALL..EXPORT_MEDIA) return@mapNotNull null
            key to filter
        }.toMap()

    fun replaceSiteExportFilters(filters: Map<String, Int>) {
        val editor = preferences.edit()
        preferences.all.keys
            .filter { it.startsWith(KEY_SITE_EXPORT_PREFIX) }
            .forEach { editor.remove(it) }

        filters.forEach { (key, value) ->
            val suffix = key.removePrefix(KEY_SITE_EXPORT_PREFIX)
            if (
                key.startsWith(KEY_SITE_EXPORT_PREFIX) &&
                    suffix.matches(Regex("[a-z0-9_]+")) &&
                    value in EXPORT_ALL..EXPORT_MEDIA
            ) {
                editor.putInt(key, value)
            }
        }
        check(editor.commit()) { "Could not restore Gallery DL site filters." }
    }

    fun siteLabel(url: String): String? =
        runCatching {
            Uri.parse(url.trim()).host.orEmpty().lowercase().removePrefix("www.")
        }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    private fun sitePreferenceKey(url: String): String? =
        siteLabel(url)?.let { host -> KEY_SITE_EXPORT_PREFIX + host.replace('.', '_') }

    fun setLastTab(value: Int) {
        preferences.edit().putInt(KEY_LAST_TAB, value.coerceIn(0, 2)).apply()
    }

    fun lastTab(): Int = preferences.getInt(KEY_LAST_TAB, 0).coerceIn(0, 2)

    /** One-shot handoff used by the compact Gallery DL URL field on Home. */
    fun setPendingHomeUrl(value: String) {
        preferences.edit().putString(KEY_PENDING_HOME_URL, value.trim()).apply()
    }

    fun consumePendingHomeUrl(): String? {
        val value = preferences.getString(KEY_PENDING_HOME_URL, null)?.trim().orEmpty()
        preferences.edit().remove(KEY_PENDING_HOME_URL).apply()
        return value.takeIf { it.isNotBlank() }
    }
}
