package com.junkfood.seal.util

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import com.junkfood.seal.App
import com.junkfood.seal.database.objects.CommandTemplate
import com.junkfood.seal.database.objects.OptionShortcut
import com.junkfood.seal.ui.page.tools.MANGA_CONVERTER_DIRECTORY
import com.junkfood.seal.ui.page.tools.MEDIA_CONVERTER_DIRECTORY
import com.junkfood.seal.ui.page.tools.SUBTITLE_TOOLS_DIRECTORY
import com.tencent.mmkv.MMKV
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.junkfood.seal.util.PreferenceUtil.getInt
import com.junkfood.seal.util.PreferenceUtil.getString
import com.junkfood.seal.util.PreferenceUtil.updateInt

private const val SETTINGS_BACKUP_FORMAT = "kirindl-settings-backup"
private const val SETTINGS_BACKUP_VERSION = 1
private const val MAX_SETTINGS_BACKUP_BYTES = 2 * 1024 * 1024
private const val MAX_SETTINGS_VALUE_LENGTH = 512 * 1024

@Serializable
data class SettingsPreferenceSnapshot(
    val booleans: Map<String, Boolean> = emptyMap(),
    val integers: Map<String, Int> = emptyMap(),
    val longs: Map<String, Long> = emptyMap(),
    val strings: Map<String, String> = emptyMap(),
)

@Serializable
data class SettingsCustomColors(
    val lightBody: Int,
    val lightAccent: Int,
    val darkBody: Int,
    val darkAccent: Int,
)

@Serializable
data class SettingsGalleryTheme(
    val styleKey: String,
    val customAccent: Int,
)

@Serializable
data class SettingsGalleryBehavior(
    val confirmBeforeDownload: Boolean,
    val exportFilter: Int,
    val expertConfigEnabled: Boolean,
    val siteExportFilters: Map<String, Int> = emptyMap(),
)

@Serializable
data class SettingsTemplateSelection(
    val name: String,
    val template: String,
)

@Serializable
data class SettingsBackupFile(
    val format: String = SETTINGS_BACKUP_FORMAT,
    val schemaVersion: Int = SETTINGS_BACKUP_VERSION,
    val appVersion: String = "unknown",
    val createdAtMillis: Long,
    val preferences: SettingsPreferenceSnapshot,
    val customColors: SettingsCustomColors,
    val sealPlusFollowTheme: Boolean,
    val galleryTheme: SettingsGalleryTheme,
    val galleryBehavior: SettingsGalleryBehavior,
    val galleryDlConfig: String,
    val appIconVariant: String,
    val commandTemplates: List<CommandTemplate>,
    val commandShortcuts: List<OptionShortcut>,
    val selectedTemplate: SettingsTemplateSelection? = null,
    val appLocaleTags: String = "",
)

data class SettingsBackupSummary(
    val preferenceCount: Int,
    val commandTemplateCount: Int,
    val shortcutCount: Int,
    val appVersion: String,
)

data class SettingsRestoreSummary(
    val restoredPreferenceCount: Int,
    val addedCommandTemplates: Int,
    val addedShortcuts: Int,
)

object SettingsBackupUtil {
    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    /*
     * These lists are the supported user-configurable entries in MMKV.defaultMMKV().
     * Keep them in sync when a new persistent setting is added. Runtime state, task state,
     * credentials, cookie contents, App Lock material and other secrets are deliberately omitted.
     */
    private val booleanKeys =
        setOf(
            CUSTOM_COMMAND,
            EXTRACT_AUDIO,
            THUMBNAIL,
            PLAYLIST,
            AUDIO_CONVERT,
            FORMAT_SORTING,
            "sdcard_download",
            SUBDIRECTORY_EXTRACTOR,
            SUBDIRECTORY_PLAYLIST_TITLE,
            SUBTITLE,
            EMBED_SUBTITLE,
            KEEP_SUBTITLE_FILES,
            ORIGINAL_SUBTITLE,
            AUTO_SUBTITLE,
            AUTO_TRANSLATED_SUBTITLES,
            FORMAT_SELECTION,
            CONFIGURE,
            CELLULAR_DOWNLOAD,
            YT_DLP_AUTO_UPDATE,
            GALLERY_DL_AUTO_UPDATE,
            NOTIFICATION,
            EMBED_METADATA,
            USE_CUSTOM_AUDIO_PRESET,
            AUTO_UPDATE,
            APP_UPDATE_NOTIFICATIONS,
            PRIVATE_MODE,
            RATE_LIMIT,
            "dynamic_color",
            "high_contrast",
            "gradient_dark_mode",
            DISABLE_PREVIEW,
            PRIVATE_DIRECTORY,
            CROP_ARTWORK,
            EMBED_THUMBNAIL,
            DOWNLOAD_ARCHIVE,
            RESTRICT_FILENAMES,
            AV1_HARDWARE_ACCELERATED,
            FORCE_IPV4,
            NO_CHECK_CERTIFICATE,
            MERGE_OUTPUT_MKV,
            LIVE_FROM_START,
            HLS_SPLIT_DISCONTINUITY,
            WRITE_ALL_THUMBNAILS,
            MERGE_MULTI_AUDIO_STREAM,
            FORMAT_LIST_VIEW,
            HOME_TRANSFER_DETAILS,
            HOME_INPUT_ANIMATION,
            HOME_QUICK_TOOLS,
            HOME_SHOW_ACTIVITY,
            HOME_COMPACT_ACTIVITY,
            QUEUE_BULK_CONFIRM,
            CONFIRM_CANCEL_DOWNLOAD,
            CLIPBOARD_URL_SUGGESTION,
            INTERACTION_HAPTIC_FEEDBACK,
            DOWNLOAD_SWIPE_ACTIONS,
            FORMAT_MP4_ONLY,
            DOWNLOAD_DOCS,
            VIDEO_CLIP,
            NOTIFICATION_SOUND,
            NOTIFICATION_VIBRATE,
            NOTIFICATION_LED,
            NOTIFICATION_SUCCESS_SOUND,
            NOTIFICATION_ERROR_SOUND,
            SPONSORBLOCK,
            ARIA2C,
            COOKIES,
            USER_AGENT,
            DEBUG,
        )

    private val integerKeys =
        setOf(
            AUDIO_CONVERSION_FORMAT,
            AUDIO_FORMAT,
            AUDIO_QUALITY,
            VIDEO_FORMAT,
            VIDEO_QUALITY,
            AUDIO_CODEC,
            AUDIO_COVER_MODE,
            AUDIO_COVER_FORMAT,
            VIDEO_CODEC,
            VIDEO_CONTAINER,
            CONCURRENT,
            "language",
            PALETTE_STYLE,
            DARK_THEME_VALUE,
            CONVERT_SUBTITLE,
            SUBTITLE_LANGUAGE_MODE,
            YT_DLP_UPDATE_CHANNEL,
            UPDATE_CHANNEL,
            SHOW_SPONSOR_MSG,
            SPONSOR_DIALOG_FREQUENCY,
            ARIA2C_CONNECTIONS,
            NETWORK_TYPE_RESTRICTION,
            NETWORK_PAUSE_DELAY_SECONDS,
            MAX_CONCURRENT_DOWNLOADS,
            HOME_RECENT_LIMIT,
            DOWNLOAD_TYPE_INITIALIZATION,
            "download_type",
            SMART_DOWNLOAD_PROFILE,
            "theme_color",
            "kirin_body_color_preset",
            "kirin_button_color_preset",
            "kirin_favorite_body_color_preset",
            "kirin_favorite_button_color_preset",
        )

    private val longKeys =
        setOf(
            YT_DLP_UPDATE_INTERVAL,
            GALLERY_DL_UPDATE_INTERVAL,
        )

    private val stringKeys =
        setOf(
            SPONSORBLOCK_CATEGORIES,
            MAX_RATE,
            SUBTITLE_LANGUAGE,
            OUTPUT_TEMPLATE,
            CUSTOM_OUTPUT_TEMPLATE,
            EXTRACTOR_ARGS,
            VIDEO_DIRECTORY,
            AUDIO_DIRECTORY,
            COMMAND_DIRECTORY,
            GALLERY_DL_DIRECTORY,
            SDCARD_URI,
            USER_AGENT_STRING,
            MAX_FILE_SIZE,
            SORTING_FIELDS,
            SMART_PROFILE_SLOT_1,
            SMART_PROFILE_SLOT_2,
            SMART_PROFILE_SLOT_3,
            MEDIA_CONVERTER_DIRECTORY,
            MANGA_CONVERTER_DIRECTORY,
            SUBTITLE_TOOLS_DIRECTORY,
        )

    private val backupableBooleanKeys = booleanKeys

    private val backupableIntegerKeys = integerKeys

    private val backupableLongKeys = longKeys

    private val backupableStringKeys = stringKeys

    suspend fun createBackup(context: Context): SettingsBackupFile {
        val kv = MMKV.defaultMMKV()
        val storedKeys = kv.allKeys()?.toSet().orEmpty()
        val templates = DatabaseUtil.getTemplateList()
        val shortcuts = DatabaseUtil.getShortcutList()
        val selectedTemplateId = TEMPLATE_ID.getInt()
        val selectedTemplate =
            templates.firstOrNull { it.id == selectedTemplateId }?.let {
                SettingsTemplateSelection(name = it.name, template = it.template)
            }
        val customColors = CustomThemeColorPreference.colors.value

        return SettingsBackupFile(
            appVersion = App.packageInfo.versionName ?: "unknown",
            createdAtMillis = System.currentTimeMillis(),
            preferences =
                SettingsPreferenceSnapshot(
                    booleans =
                        backupableBooleanKeys
                            .filter { it in storedKeys }
                            .associateWith { kv.decodeBool(it) },
                    integers =
                        backupableIntegerKeys
                            .filter { it in storedKeys }
                            .associateWith { kv.decodeInt(it) },
                    longs =
                        backupableLongKeys
                            .filter { it in storedKeys }
                            .associateWith { kv.decodeLong(it) },
                    strings =
                        backupableStringKeys
                            .filter { it in storedKeys }
                            .associateWith { kv.decodeString(it).orEmpty() },
                ),
            customColors =
                SettingsCustomColors(
                    lightBody = customColors.lightBody,
                    lightAccent = customColors.lightAccent,
                    darkBody = customColors.darkBody,
                    darkAccent = customColors.darkAccent,
                ),
            sealPlusFollowTheme = SealPlusThemePreference.followTheme.value,
            galleryTheme =
                SettingsGalleryTheme(
                    styleKey = GalleryDlThemePreference.style.value.key,
                    customAccent = GalleryDlThemePreference.customAccent.value,
                ),
            galleryBehavior =
                SettingsGalleryBehavior(
                    confirmBeforeDownload = GalleryDlBehaviorPreference.confirmBeforeDownload.value,
                    exportFilter = GalleryDlBehaviorPreference.exportFilter.value,
                    expertConfigEnabled = GalleryDlBehaviorPreference.expertConfigEnabled.value,
                    siteExportFilters = GalleryDlBehaviorPreference.getSiteExportFilters(),
                ),
            galleryDlConfig =
                GalleryDlConfig.prepare(context.applicationContext).configFile.readText(),
            appIconVariant = AppIconManager.selectedVariant(context).id,
            commandTemplates = templates,
            commandShortcuts = shortcuts,
            selectedTemplate = selectedTemplate,
            appLocaleTags = AppCompatDelegate.getApplicationLocales().toLanguageTags(),
        )
    }

    fun encodeBackup(backup: SettingsBackupFile): String = json.encodeToString(backup)

    fun decodeBackup(content: String): Result<SettingsBackupFile> =
        runCatching {
            require(content.toByteArray(Charsets.UTF_8).size <= MAX_SETTINGS_BACKUP_BYTES) {
                "Backup file is larger than the supported 2 MB limit."
            }
            val backup = json.decodeFromString<SettingsBackupFile>(content)
            validateBackup(backup)
            backup
        }

    fun readBackup(context: Context, uri: Uri): Result<SettingsBackupFile> =
        runCatching {
            val input =
                context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Could not open the selected backup file.")
            val content =
                input.use { stream ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_SETTINGS_BACKUP_BYTES) {
                            throw IOException("Backup file is larger than the supported 2 MB limit.")
                        }
                        output.write(buffer, 0, count)
                    }
                    output.toString(Charsets.UTF_8.name())
                }
            decodeBackup(content).getOrThrow()
        }

    fun writeBackup(context: Context, uri: Uri, backup: SettingsBackupFile): Result<Unit> =
        runCatching {
            val content = encodeBackup(backup)
            require(content.toByteArray(Charsets.UTF_8).size <= MAX_SETTINGS_BACKUP_BYTES) {
                "The generated backup is larger than the supported 2 MB limit."
            }
            val output =
                context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Could not create the backup file.")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(content)
            }
        }

    fun summary(backup: SettingsBackupFile): SettingsBackupSummary {
        val preferenceCount =
            backup.preferences.booleans.size +
                backup.preferences.integers.size +
                backup.preferences.longs.size +
                backup.preferences.strings.size +
                4 + // Custom Light/Dark colors
                1 + // SealPlus theme bridge
                2 + // Gallery DL theme
                3 + // Gallery DL behavior
                backup.galleryBehavior.siteExportFilters.size +
                1 + // Launcher icon selection
                1 + // Gallery DL expert config
                1 // App language
        return SettingsBackupSummary(
            preferenceCount = preferenceCount,
            commandTemplateCount = backup.commandTemplates.size,
            shortcutCount = backup.commandShortcuts.size,
            appVersion = backup.appVersion,
        )
    }

    suspend fun restoreBackup(
        context: Context,
        backup: SettingsBackupFile,
    ): Result<SettingsRestoreSummary> =
        runCatching {
            validateBackup(backup)
            val kv = MMKV.defaultMMKV()
            val preferences = backup.preferences

            // Remove only the supported settings first. Keys omitted from the source backup
            // represent their normal app defaults; clearing stale values makes restore exact
            // instead of silently keeping settings from the destination installation.
            (backupableBooleanKeys + backupableIntegerKeys + backupableLongKeys + backupableStringKeys)
                .forEach(kv::removeValueForKey)

            preferences.booleans
                .filterKeys { it in backupableBooleanKeys }
                .forEach { (key, value) -> check(kv.encode(key, value)) }
            preferences.integers
                .filterKeys { it in backupableIntegerKeys }
                .forEach { (key, value) -> check(kv.encode(key, value)) }
            preferences.longs
                .filterKeys { it in backupableLongKeys }
                .forEach { (key, value) -> check(kv.encode(key, value)) }
            preferences.strings
                .filterKeys { it in backupableStringKeys }
                .forEach { (key, value) -> check(kv.encode(key, value)) }

            CustomThemeColorPreference.setColors(
                lightBody = backup.customColors.lightBody,
                lightAccent = backup.customColors.lightAccent,
                darkBody = backup.customColors.darkBody,
                darkAccent = backup.customColors.darkAccent,
            )
            SealPlusThemePreference.setFollowTheme(backup.sealPlusFollowTheme)

            GalleryDlThemePreference.setCustomAccent(backup.galleryTheme.customAccent)
            GalleryDlThemePreference.setStyle(
                GalleryDlThemeStyle.entries.first { it.key == backup.galleryTheme.styleKey }
            )

            GalleryDlBehaviorPreference.setConfirmBeforeDownload(
                backup.galleryBehavior.confirmBeforeDownload
            )
            GalleryDlBehaviorPreference.setExportFilter(backup.galleryBehavior.exportFilter)
            GalleryDlBehaviorPreference.setExpertConfigEnabled(
                backup.galleryBehavior.expertConfigEnabled
            )
            GalleryDlBehaviorPreference.replaceSiteExportFilters(
                backup.galleryBehavior.siteExportFilters
            )

            GalleryDlConfig.saveConfig(
                context.applicationContext,
                backup.galleryDlConfig,
            ).getOrThrow()

            if (AppIconManager.supportsColorVariants()) {
                check(AppIconManager.select(context, backup.appIconVariant)) {
                    "Could not restore the saved launcher icon."
                }
            }

            var addedTemplates = 0
            val existingTemplates = DatabaseUtil.getTemplateList().toMutableList()
            backup.commandTemplates.forEach { template ->
                if (
                    existingTemplates.none {
                        it.name == template.name && it.template == template.template
                    }
                ) {
                    DatabaseUtil.insertTemplate(template.copy(id = 0))
                    addedTemplates++
                }
            }

            var addedShortcuts = 0
            val existingShortcuts = DatabaseUtil.getShortcutList().toMutableList()
            backup.commandShortcuts.forEach { shortcut ->
                if (existingShortcuts.none { it.option == shortcut.option }) {
                    DatabaseUtil.insertShortcut(shortcut.copy(id = 0))
                    addedShortcuts++
                }
            }

            backup.selectedTemplate?.let { selection ->
                DatabaseUtil.getTemplateList()
                    .firstOrNull {
                        it.name == selection.name && it.template == selection.template
                    }
                    ?.let { TEMPLATE_ID.updateInt(it.id) }
            }

            PreferenceUtil.refreshAppSettingsFromStorage()

            // App caches the active video/audio paths in static properties after startup.
            // Refresh them immediately so restored directory choices take effect without
            // requiring an app restart.
            App.videoDownloadDir =
                VIDEO_DIRECTORY.getString(FileUtil.getExternalDownloadDirectory().absolutePath)
            App.audioDownloadDir =
                AUDIO_DIRECTORY.getString(File(App.videoDownloadDir, "Audio").absolutePath)

            SettingsRestoreSummary(
                restoredPreferenceCount = summary(backup).preferenceCount,
                addedCommandTemplates = addedTemplates,
                addedShortcuts = addedShortcuts,
            )
        }

    private fun validateBackup(backup: SettingsBackupFile) {
        require(backup.format == SETTINGS_BACKUP_FORMAT) {
            "This is not a KirinDL settings backup."
        }
        require(backup.schemaVersion in 1..SETTINGS_BACKUP_VERSION) {
            "This backup uses an unsupported format version."
        }
        require(backup.preferences.booleans.keys.all { it in backupableBooleanKeys }) {
            "The backup contains an unsupported boolean preference."
        }
        require(backup.preferences.integers.keys.all { it in backupableIntegerKeys }) {
            "The backup contains an unsupported integer preference."
        }
        require(backup.preferences.longs.keys.all { it in backupableLongKeys }) {
            "The backup contains an unsupported long preference."
        }
        require(backup.preferences.strings.keys.all { it in backupableStringKeys }) {
            "The backup contains an unsupported text preference."
        }
        require(
            backup.preferences.strings.values.all { it.length <= MAX_SETTINGS_VALUE_LENGTH }
        ) {
            "The backup contains an oversized setting."
        }
        require(backup.galleryBehavior.exportFilter in GalleryDlBehaviorPreference.EXPORT_ALL..GalleryDlBehaviorPreference.EXPORT_MEDIA) {
            "The Gallery DL export filter is invalid."
        }
        require(
            backup.galleryBehavior.siteExportFilters.all { (key, value) ->
                key.startsWith("site_export_") &&
                    key.removePrefix("site_export_").matches(Regex("[a-z0-9_]+")) &&
                    value in GalleryDlBehaviorPreference.EXPORT_ALL..GalleryDlBehaviorPreference.EXPORT_MEDIA
            }
        ) {
            "The backup contains an invalid Gallery DL site filter."
        }
        require(GalleryDlThemeStyle.entries.any { it.key == backup.galleryTheme.styleKey }) {
            "The backup contains an unsupported Gallery DL theme."
        }
        require(AppIconVariant.entries.any { it.id == backup.appIconVariant }) {
            "The backup contains an unsupported app icon variant."
        }
        require(backup.appLocaleTags.length <= 128) {
            "The backup contains an invalid app language selection."
        }
        require(backup.galleryDlConfig.toByteArray(Charsets.UTF_8).size <= 1024 * 1024) {
            "The Gallery DL configuration is larger than 1 MB."
        }
        GalleryDlConfig.validateConfig(backup.galleryDlConfig).getOrThrow()
        require(
            backup.commandTemplates.all {
                it.name.length <= 200 && it.template.length <= MAX_SETTINGS_VALUE_LENGTH
            }
        ) {
            "A command template in the backup is invalid or too large."
        }
        require(backup.commandShortcuts.all { it.option.length <= 2000 }) {
            "A command shortcut in the backup is invalid or too large."
        }
        require(
            backup.selectedTemplate == null ||
                backup.commandTemplates.any {
                    it.name == backup.selectedTemplate.name &&
                        it.template == backup.selectedTemplate.template
                }
        ) {
            "The selected command template is missing from this backup."
        }
    }
}
