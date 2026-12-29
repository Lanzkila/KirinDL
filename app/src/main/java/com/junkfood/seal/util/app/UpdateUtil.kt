package com.junkfood.seal.util

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.junkfood.seal.App
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.util.PreferenceUtil.getInt
import com.junkfood.seal.util.PreferenceUtil.updateInt
import com.junkfood.seal.util.PreferenceUtil.updateLong
import com.yausername.youtubedl_android.YoutubeDL
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.regex.Pattern
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

object UpdateUtil {

    const val FOREGROUND_UPDATE_POLL_INTERVAL_MS = 5L * 60L * 1000L
    private val automaticUpdateCheckMutex = Mutex()

    private const val OWNER = "Lanzkila"
    private const val REPO = "KirinDL"
    private const val RELEASE_HISTORY_MAX_VERSION = "3.2.8"

    private const val APP_UPDATE_PREFS = "kirin_app_update_state"
    private const val KEY_PENDING_DOWNLOAD_ID = "pending_download_id"
    private const val KEY_PENDING_VERSION = "pending_version"
    private const val KEY_PENDING_APK_PATH = "pending_apk_path"
    private const val KEY_LAST_INSTALLED_VERSION = "last_installed_version"
    private const val KEY_AVAILABLE_RELEASE_JSON = "available_release_json"
    private const val KEY_WAITING_INSTALL_PERMISSION = "waiting_install_permission"
    private const val NO_DOWNLOAD_ID = -1L
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val UPDATE_NOTIFICATION_CHANNEL = "kirin_app_updates"
    private const val UPDATE_NOTIFICATION_ID = 32001

    private const val YTDLP_STABLE_RELEASE =
        "https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest"
    private const val YTDLP_NIGHTLY_RELEASE =
        "https://api.github.com/repos/yt-dlp/yt-dlp-nightly-builds/releases/latest"

    private val jsonFormat = Json { ignoreUnknownKeys = true }

    private val _availableAppUpdate = MutableStateFlow<Release?>(null)
    val availableAppUpdate: StateFlow<Release?> = _availableAppUpdate.asStateFlow()

    /**
     * A durable one-shot request used when the app is opened from the update notification.
     * StateFlow keeps the request until AppEntry is ready (after splash/onboarding/lock).
     */
    data class AppUpdateDialogRequest internal constructor(
        val releaseTag: String?,
        val requestId: Long,
    )

    private val updateDialogRequestSequence = AtomicLong()
    private val _appUpdateDialogRequest = MutableStateFlow<AppUpdateDialogRequest?>(null)
    val appUpdateDialogRequest: StateFlow<AppUpdateDialogRequest?> =
        _appUpdateDialogRequest.asStateFlow()

    fun requestAppUpdateDialog(releaseTag: String? = null) {
        _appUpdateDialogRequest.value =
            AppUpdateDialogRequest(
                releaseTag = releaseTag?.trim()?.takeIf(String::isNotEmpty),
                requestId = updateDialogRequestSequence.incrementAndGet(),
            )
    }

    fun consumeAppUpdateDialogRequest(requestId: Long) {
        if (_appUpdateDialogRequest.value?.requestId == requestId) {
            _appUpdateDialogRequest.value = null
        }
    }

    private fun getClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

    suspend fun updateYtDlp(): YoutubeDL.UpdateStatus? =
        withContext(Dispatchers.IO) {
            val channel =
                when (YT_DLP_UPDATE_CHANNEL.getInt()) {
                    YT_DLP_NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
                    else -> YoutubeDL.UpdateChannel.STABLE
                }

            YoutubeDL.getInstance()
                .updateYoutubeDL(appContext = context, updateChannel = channel)
                .also { status ->
                    if (status == YoutubeDL.UpdateStatus.DONE) {
                        YoutubeDL.getInstance().version(context)?.takeIf { it.isNotBlank() }?.let {
                            version -> PreferenceUtil.encodeString(YT_DLP_VERSION, version)
                        }
                    }
                    YT_DLP_UPDATE_TIME.updateLong(System.currentTimeMillis())
                }
        }

    suspend fun checkLatestYtDlpVersion(): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val endpoint =
                    when (YT_DLP_UPDATE_CHANNEL.getInt()) {
                        YT_DLP_NIGHTLY -> YTDLP_NIGHTLY_RELEASE
                        else -> YTDLP_STABLE_RELEASE
                    }

                val request =
                    Request.Builder()
                        .url(endpoint)
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "KirinDL yt-dlp update checker")
                        .build()

                val release =
                    getClient().newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("yt-dlp release check failed (HTTP ${response.code})")
                        }
                        val body =
                            response.body?.string()?.takeIf { it.isNotBlank() }
                                ?: throw IOException("yt-dlp release check returned an empty response")
                        jsonFormat.decodeFromString<Release>(body)
                    }

                release.tagName?.takeIf { it.isNotBlank() }
                    ?: release.name?.takeIf { it.isNotBlank() }
                    ?: throw IOException("yt-dlp release did not include a version tag")
            }
        }

    private fun getReleaseList(page: Int = 1): List<Release> {
        val request =
            Request.Builder()
                .url("https://api.github.com/repos/${OWNER}/${REPO}/releases?per_page=100&page=$page")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KirinDL Android update checker")
                .build()

        return getClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("KirinDL releases request failed (HTTP ${response.code})")
            }
            val body =
                response.body?.string()?.takeIf { it.isNotBlank() }
                    ?: throw IOException("Empty response body from KirinDL releases API")
            jsonFormat.decodeFromString<List<Release>>(body)
        }
    }

    private fun getCompleteReleaseList(): List<Release> {
        val releases = mutableListOf<Release>()
        var page = 1
        while (true) {
            val pageReleases = getReleaseList(page)
            releases += pageReleases
            if (pageReleases.size < 100) break
            page++
        }
        return releases
    }

    private fun getLatestRelease(): Release =
        selectLatestReleaseForChannel(
            getReleaseList().filter { it.hasDownloadableApk() },
            UPDATE_CHANNEL.getInt(),
        ) ?: throw IOException(
            if (UPDATE_CHANNEL.getInt() == PRE_RELEASE) {
                "No KirinDL Stable or Pre-release APK found"
            } else {
                "No Stable KirinDL APK found"
            }
        )

    internal fun Release.hasDownloadableApk(): Boolean =
        assets.any { asset ->
            asset.name?.endsWith(".apk", ignoreCase = true) == true &&
                asset.browserDownloadUrl?.startsWith("https://") == true
        }

    /**
     * Selects the newest published, versioned release for the chosen update channel.
     * Stable excludes GitHub Pre-releases. The Pre-release channel can see both Stable
     * and Pre-release releases, matching the v3.2.6 channel behavior.
     */
    internal fun selectLatestReleaseForChannel(
        releases: List<Release>,
        updateChannel: Int,
    ): Release? {
        val includePreRelease = updateChannel == PRE_RELEASE
        return releases.asSequence()
            .filter { it.draft != true }
            .filter { includePreRelease || it.preRelease != true }
            .mapNotNull { release ->
                val version = (release.tagName ?: release.name).toVersionOrNull()
                    ?: return@mapNotNull null
                release to version
            }
            .maxByOrNull { it.second }
            ?.first
    }

    /**
     * Finds notes for the installed numeric version regardless of GitHub's channel flag.
     * This is required because an installed build such as 3.2.7.1 is published as a
     * Pre-release even though its version parser represents it as a four-part Stable version.
     */
    internal fun selectCurrentReleaseForNotes(
        releases: List<Release>,
        installedVersionName: String,
    ): Release? {
        val currentVersion = installedVersionName.toVersionOrNull() ?: return null
        return releases.asSequence()
            .filter { it.draft != true }
            .filter { release ->
                (release.tagName ?: release.name)
                    .toVersionOrNull()
                    ?.compareTo(currentVersion) == 0
            }
            .maxByOrNull { it.publishedAt ?: it.createdAt.orEmpty() }
    }

    /**
     * Builds the separate historical Stable and Pre-release menus.
     * The archive is intentionally capped at v3.2.8; newer releases remain in the two
     * "latest notes" cards above and do not silently change the requested historical range.
     */
    internal fun selectReleaseHistory(
        releases: List<Release>,
        maxVersionName: String = RELEASE_HISTORY_MAX_VERSION,
    ): ReleaseHistory {
        val maxVersion =
            maxVersionName.toVersionOrNull()
                ?: throw IllegalArgumentException("Invalid release-history version: $maxVersionName")

        fun selectChannel(includePreRelease: Boolean): List<Release> =
            releases.asSequence()
                .filter { it.draft != true }
                .filter { if (includePreRelease) it.preRelease == true else it.preRelease != true }
                .mapNotNull { release ->
                    val version = (release.tagName ?: release.name).toVersionOrNull()
                        ?: return@mapNotNull null
                    release to version
                }
                .filter { (_, version) -> version <= maxVersion }
                .sortedWith(
                    Comparator { left, right ->
                        val versionOrder = right.second.compareTo(left.second)
                        if (versionOrder != 0) {
                            versionOrder
                        } else {
                            val leftDate = left.first.publishedAt ?: left.first.createdAt.orEmpty()
                            val rightDate = right.first.publishedAt ?: right.first.createdAt.orEmpty()
                            rightDate.compareTo(leftDate)
                        }
                    }
                )
                .distinctBy { it.first.tagName ?: it.first.name }
                .map { it.first }
                .toList()

        return ReleaseHistory(
            stable = selectChannel(includePreRelease = false),
            preRelease = selectChannel(includePreRelease = true),
        )
    }

    private fun isReleaseUpdateAvailable(current: Version, latest: Version): Boolean =
        current < latest

    /**
     * Synchronize the installed app version with updater state.
     *
     * Android keeps SharedPreferences across an in-place APK update. A changed installed
     * version clears pending download state and stale release data so the new installation
     * becomes the updater baseline.
     */
    fun syncInstalledVersionState(context: Context = App.context): Boolean {
        val installed = context.getCurrentVersionName()
        val prefs = context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getString(KEY_LAST_INSTALLED_VERSION, null)
        if (previous == installed) return false

        prefs.edit()
            .putString(KEY_LAST_INSTALLED_VERSION, installed)
            .remove(KEY_PENDING_DOWNLOAD_ID)
            .remove(KEY_PENDING_VERSION)
            .remove(KEY_PENDING_APK_PATH)
            .remove(KEY_AVAILABLE_RELEASE_JSON)
            .putBoolean(KEY_WAITING_INSTALL_PERMISSION, false)
            .apply()
        _availableAppUpdate.value = null
        NotificationUtil.cancelAppUpdateAvailableNotification(context)
        return previous != null
    }

    /**
     * Kept for the existing App startup hook. Version-state cleanup now replaces the legacy APK
     * cache cleanup that KirinDL no longer needs.
     */
    suspend fun deleteOutdatedApk() {
        syncInstalledVersionState(App.context)
    }

    /**
     * Downloads the selected KirinDL APK into the app cache, reporting progress like YTDLnis.
     * The caller owns cancellation through its coroutine Job. Incomplete files are deleted.
     */
    suspend fun downloadReleaseApk(
        context: Context,
        release: Release,
        onProgress: suspend (Int?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val asset =
            preferredInAppApkAsset(release)
                ?: throw IOException("No APK compatible with this device was attached to the release")
        val downloadUrl =
            asset.browserDownloadUrl?.takeIf { it.startsWith("https://") }
                ?: throw IOException("The KirinDL APK download URL is unavailable")

        val safeVersion =
            (release.tagName ?: release.name ?: "update")
                .removePrefix("v")
                .replace(Regex("[^A-Za-z0-9._-]"), "-")
        val apkFile = File.createTempFile("KirinDL-update-$safeVersion-", ".apk", context.cacheDir)
        var completed = false

        try {
            val request =
                Request.Builder()
                    .url(downloadUrl)
                    .header("Accept", "application/octet-stream")
                    .header("User-Agent", "KirinDL in-app updater")
                    .build()

            val coroutineContext = currentCoroutineContext()
            val call = getClient().newCall(request)
            val cancellationHandle =
                coroutineContext[Job]?.invokeOnCompletion { cause ->
                    if (cause is CancellationException) call.cancel()
                }

            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("KirinDL APK download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: throw IOException("The KirinDL APK response was empty")
                    val expectedBytes =
                        body.contentLength().takeIf { it > 0L }
                            ?: asset.size?.takeIf { it > 0L }
                    var downloadedBytes = 0L
                    var lastProgress: Int? = null

                    body.byteStream().use { input ->
                        apkFile.outputStream().buffered().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                downloadedBytes += count

                                val progress =
                                    expectedBytes?.let {
                                        ((downloadedBytes * 100L) / it).toInt().coerceIn(0, 99)
                                    }
                                if (progress != lastProgress) {
                                    onProgress(progress)
                                    lastProgress = progress
                                }
                            }
                        }
                    }

                    if (expectedBytes != null && downloadedBytes != expectedBytes) {
                        throw IOException(
                            "KirinDL APK download was incomplete ($downloadedBytes/$expectedBytes bytes)"
                        )
                    }
                }
            } finally {
                cancellationHandle?.dispose()
            }

            if (apkFile.length() <= 0L) throw IOException("The downloaded KirinDL APK is empty")
            onProgress(100)
            completed = true
            apkFile
        } finally {
            if (!completed) apkFile.delete()
        }
    }

    /**
     * Opens Android's package installer for an APK downloaded by the in-app updater.
     * If Android requires install permission, remember the cache file and resume from MainActivity.
     */
    fun installDownloadedAppUpdate(context: Context, apkFile: File): Result<Unit> =
        runCatching {
            if (!apkFile.isFile || apkFile.length() <= 0L) {
                throw IOException("The downloaded KirinDL APK is unavailable")
            }

            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
            ) {
                context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PENDING_APK_PATH, apkFile.absolutePath)
                    .putBoolean(KEY_WAITING_INSTALL_PERMISSION, true)
                    .apply()
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } else {
                openDownloadedAppUpdateInstaller(context, apkFile)
            }
        }

    /**
     * Starts the APK download through Android's DownloadManager. This is deliberately separate
     * from the normal media downloader: Android owns the background transfer and its notification,
     * while KirinDL keeps app installation manual.
     */
    /**
     * Starts a background APK download from the system update notification.
     * The cached release is revalidated against the selected channel and installed version.
     */
    fun enqueueBackgroundAppUpdateFromNotification(
        context: Context,
        releaseTag: String,
    ): Result<Long> =
        runCatching {
            val release =
                restoreCachedAvailableUpdate(context)
                    ?: throw IOException("The KirinDL update is no longer available")
            val cachedTag = (release.tagName ?: release.name).orEmpty().removePrefix("v")
            if (cachedTag != releaseTag.removePrefix("v")) {
                throw IOException("The selected KirinDL update is no longer current")
            }
            enqueueBackgroundAppUpdate(
                context = context,
                release = release,
                showProgressNotification = true,
            ).getOrThrow()
        }

    fun enqueueBackgroundAppUpdate(
        context: Context = App.context,
        release: Release,
        showProgressNotification: Boolean = false,
    ): Result<Long> =
        runCatching {
            val asset = preferredApkAsset(release)
                ?: throw IOException("No downloadable KirinDL APK was attached to this release")
            val downloadUrl =
                asset.browserDownloadUrl?.takeIf { it.startsWith("https://") }
                    ?: throw IOException("The KirinDL APK download URL is unavailable")
            val rawVersion = release.tagName ?: release.name ?: "update"
            val safeVersion = rawVersion.removePrefix("v").replace(Regex("[^A-Za-z0-9._-]"), "-")
            val fileName =
                asset.name?.takeIf { it.endsWith(".apk", ignoreCase = true) }
                    ?: "KirinDL-$safeVersion-universal.apk"

            val request =
                DownloadManager.Request(Uri.parse(downloadUrl))
                    .setTitle("KirinDL $rawVersion")
                    .setDescription("Downloading app update in background")
                    .setMimeType("application/vnd.android.package-archive")
                    .setAllowedOverRoaming(false)
                    .setNotificationVisibility(
                        if (showProgressNotification) {
                            DownloadManager.Request.VISIBILITY_VISIBLE
                        } else {
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        }
                    )
                    .setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        "KirinDL/Updates/$fileName",
                    )

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = manager.enqueue(request)
            context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_PENDING_DOWNLOAD_ID, downloadId)
                .putString(KEY_PENDING_VERSION, rawVersion.removePrefix("v"))
                .putBoolean(KEY_WAITING_INSTALL_PERMISSION, false)
                .apply()
            downloadId
        }

    fun isPendingAppUpdateDownload(
        context: Context,
        downloadId: Long,
    ): Boolean =
        context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_PENDING_DOWNLOAD_ID, NO_DOWNLOAD_ID) == downloadId

    /**
     * Called from the DownloadManager completion receiver. A successful KirinDL APK download is
     * handed directly to Android's package installer. Android still owns the final confirmation;
     * with the same release signature this is an in-place update/overwrite, not a second app.
     */
    fun handleCompletedAppUpdateDownload(
        context: Context,
        downloadId: Long,
    ): Result<Boolean> =
        runCatching {
            if (!isPendingAppUpdateDownload(context, downloadId)) return@runCatching false

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val status =
                manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                    if (!cursor.moveToFirst()) null
                    else {
                        val index = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        if (index >= 0) cursor.getInt(index) else null
                    }
                }

            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    showInstallReadyNotification(context, downloadId)
                    openDownloadedAppUpdateInstaller(context, downloadId)
                }
                DownloadManager.STATUS_FAILED -> {
                    clearPendingAppUpdate(context)
                    false
                }
                else -> false
            }
        }

    /**
     * If Android required the user to enable "Install unknown apps", MainActivity calls this on
     * resume so the installer continues automatically after permission is granted.
     */
    fun resumePendingAppUpdateInstall(context: Context): Result<Boolean> =
        runCatching {
            val prefs = context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_WAITING_INSTALL_PERMISSION, false)) {
                return@runCatching false
            }
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
            ) {
                return@runCatching false
            }
            val pendingApkPath = prefs.getString(KEY_PENDING_APK_PATH, null)
            if (!pendingApkPath.isNullOrBlank()) {
                val apkFile = File(pendingApkPath)
                if (!apkFile.isFile || apkFile.length() <= 0L) {
                    clearPendingAppUpdate(context)
                    throw IOException("The downloaded KirinDL APK is no longer available")
                }
                prefs.edit()
                    .remove(KEY_PENDING_APK_PATH)
                    .putBoolean(KEY_WAITING_INSTALL_PERMISSION, false)
                    .apply()
                openDownloadedAppUpdateInstaller(context, apkFile)
                true
            } else {
                val downloadId = prefs.getLong(KEY_PENDING_DOWNLOAD_ID, NO_DOWNLOAD_ID)
                if (downloadId == NO_DOWNLOAD_ID) return@runCatching false
                prefs.edit().putBoolean(KEY_WAITING_INSTALL_PERMISSION, false).apply()
                openDownloadedAppUpdateInstaller(context, downloadId)
            }
        }

    private fun openDownloadedAppUpdateInstaller(
        context: Context,
        downloadId: Long,
    ): Boolean {
        val prefs = context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
        ) {
            prefs.edit().putBoolean(KEY_WAITING_INSTALL_PERMISSION, true).apply()
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return true
        }

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val apkUri =
            manager.getUriForDownloadedFile(downloadId)
                ?: throw IOException("Downloaded KirinDL APK is unavailable")

        val installIntent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(apkUri, APK_MIME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        context.startActivity(installIntent)
        return true
    }

    private fun openDownloadedAppUpdateInstaller(context: Context, apkFile: File) {
        val apkUri =
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile,
            )
        val installIntent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(apkUri, APK_MIME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        installIntent.clipData =
            ClipData.newUri(context.contentResolver, apkFile.name, apkUri)

        context.startActivity(installIntent)
    }

    private fun showInstallReadyNotification(
        context: Context,
        downloadId: Long,
    ) {
        runCatching {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val apkUri = manager.getUriForDownloadedFile(downloadId) ?: return@runCatching
            val installIntent =
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(apkUri, APK_MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            val pendingIntent =
                PendingIntent.getActivity(
                    context,
                    UPDATE_NOTIFICATION_ID,
                    installIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notificationManager.createNotificationChannel(
                    NotificationChannel(
                        UPDATE_NOTIFICATION_CHANNEL,
                        "KirinDL app updates",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Install downloaded KirinDL application updates"
                    }
                )
            }

            val notification =
                NotificationCompat.Builder(context, UPDATE_NOTIFICATION_CHANNEL)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle("KirinDL update ready")
                    .setContentText("Tap to install and update KirinDL")
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .build()

            notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }

    private fun clearPendingAppUpdate(context: Context) {
        context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_DOWNLOAD_ID)
            .remove(KEY_PENDING_VERSION)
            .remove(KEY_PENDING_APK_PATH)
            .putBoolean(KEY_WAITING_INSTALL_PERMISSION, false)
            .apply()
    }

    fun hasInAppAppUpdate(release: Release): Boolean = preferredInAppApkAsset(release) != null

    // The About → App Update page keeps its original Universal-APK DownloadManager behavior.
    fun hasBackgroundAppUpdate(release: Release): Boolean = preferredApkAsset(release) != null

    private fun preferredApkAsset(release: Release): ReleaseAsset? =
        release.assets
            .asSequence()
            .filter { asset ->
                asset.name?.endsWith(".apk", ignoreCase = true) == true &&
                    asset.name.orEmpty().contains("universal", ignoreCase = true) &&
                    asset.browserDownloadUrl?.startsWith("https://") == true
            }
            .sortedByDescending {
                it.name.orEmpty().contains("release", ignoreCase = true)
            }
            .firstOrNull()

    private fun preferredInAppApkAsset(release: Release): ReleaseAsset? =
        selectCompatibleAppUpdateAsset(release.assets, Build.SUPPORTED_ABIS.toList())

    internal fun selectCompatibleAppUpdateAsset(
        assets: List<ReleaseAsset>,
        supportedAbis: List<String>,
    ): ReleaseAsset? {
        val apkAssets =
            assets.filter { asset ->
                asset.name?.endsWith(".apk", ignoreCase = true) == true &&
                    asset.browserDownloadUrl?.startsWith("https://") == true
            }

        supportedAbis.forEach { abi ->
            apkAssets.firstOrNull { it.name.orEmpty().contains(abi, ignoreCase = true) }?.let {
                return it
            }
        }

        return apkAssets.firstOrNull { it.name.orEmpty().contains("universal", ignoreCase = true) }
    }

    /**
     * Performs an immediate release check. This is intentionally not gated by a cooldown:
     * AppUpdater calls it on resume and periodically while KirinDL is in the foreground.
     * The mutex only prevents simultaneous requests from multiple app entry points.
     */
    suspend fun checkForUpdateNow(
        context: Context = App.context,
    ): Result<Release?> =
        automaticUpdateCheckMutex.withLock {
            checkForUpdateResult(context)
        }

    suspend fun checkForUpdateResult(context: Context = App.context): Result<Release?> =
        withContext(Dispatchers.IO) {
            runCatching {
                    val currentVersion = context.getCurrentVersion()
                    val latestRelease = getLatestRelease()
                    val latestVersion = (latestRelease.tagName ?: latestRelease.name).toVersion()
                    if (isReleaseUpdateAvailable(currentVersion, latestVersion)) latestRelease else null
                }
                .onSuccess { candidate ->
                    _availableAppUpdate.value = candidate
                    val prefs = context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
                    if (candidate != null) {
                        prefs.edit()
                            .putString(KEY_AVAILABLE_RELEASE_JSON, jsonFormat.encodeToString(candidate))
                            .apply()
                    } else {
                        prefs.edit().remove(KEY_AVAILABLE_RELEASE_JSON).apply()
                        NotificationUtil.cancelAppUpdateAvailableNotification(context)
                    }
                }
        }

    suspend fun checkForUpdate(context: Context = App.context): Release? =
        checkForUpdateResult(context).getOrNull()
    fun restoreCachedAvailableUpdate(context: Context = App.context): Release? {
        val prefs = context.getSharedPreferences(APP_UPDATE_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_AVAILABLE_RELEASE_JSON, null)
        // Always validate the in-memory value too. The selected channel can change while the
        // process stays alive, so returning StateFlow.value immediately can resurrect a release
        // from the previous channel.
        val cached =
            _availableAppUpdate.value
                ?: raw?.let { value ->
                    runCatching { jsonFormat.decodeFromString<Release>(value) }.getOrNull()
                }
        val cachedVersion = (cached?.tagName ?: cached?.name).toVersionOrNull()
        val stableChannel = UPDATE_CHANNEL.getInt() != PRE_RELEASE
        if (
            cached == null ||
                cached.draft == true ||
                (stableChannel && cached.preRelease == true) ||
                cachedVersion == null ||
                !isReleaseUpdateAvailable(context.getCurrentVersion(), cachedVersion) ||
                !cached.hasDownloadableApk()
        ) {
            _availableAppUpdate.value = null
            if (raw != null) prefs.edit().remove(KEY_AVAILABLE_RELEASE_JSON).apply()
            return null
        }

        _availableAppUpdate.value = cached
        return cached
    }


    suspend fun getCurrentReleaseResult(context: Context = App.context): Result<Release> =
        withContext(Dispatchers.IO) {
            runCatching {
                selectCurrentReleaseForNotes(getReleaseList(), context.getCurrentVersionName())
                    ?: throw IOException("Release notes for installed KirinDL version were not found")
            }
        }
    suspend fun getLatestStableReleaseResult(): Result<Release> =
        withContext(Dispatchers.IO) {
            runCatching {
                getReleaseList()
                    .asSequence()
                    .filter { it.draft != true && it.preRelease != true }
                    .filter { (it.tagName ?: it.name).toVersionOrNull() != null }
                    .maxByOrNull { (it.tagName ?: it.name).toVersionOrNull()!! }
                    ?: throw IOException("No Stable KirinDL release notes were found")
            }
        }

    suspend fun getLatestPreReleaseResult(): Result<Release> =
        withContext(Dispatchers.IO) {
            runCatching {
                getReleaseList()
                    .asSequence()
                    .filter { it.draft != true && it.preRelease == true }
                    .filter { (it.tagName ?: it.name).toVersionOrNull() != null }
                    .maxByOrNull { (it.tagName ?: it.name).toVersionOrNull()!! }
                    ?: throw IOException("No KirinDL Pre-release notes were found")
            }
        }

    suspend fun getReleaseHistoryResult(): Result<ReleaseHistory> =
        withContext(Dispatchers.IO) {
            runCatching {
                selectReleaseHistory(getCompleteReleaseList())
            }
        }

    fun installedVersionName(context: Context = App.context): String =
        context.getCurrentVersionName()

    private fun Context.getCurrentVersionName(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager
                .getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
                .versionName
                .orEmpty()
        } else {
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        }

    private fun Context.getCurrentVersion(): Version = getCurrentVersionName().toVersion()

    data class ReleaseHistory(
        val stable: List<Release>,
        val preRelease: List<Release>,
    )

    @Serializable
    data class Release(
        @SerialName("html_url") val htmlUrl: String? = null,
        @SerialName("tag_name") val tagName: String? = null,
        val name: String? = null,
        val draft: Boolean? = null,
        @SerialName("prerelease") val preRelease: Boolean? = null,
        @SerialName("created_at") val createdAt: String? = null,
        @SerialName("published_at") val publishedAt: String? = null,
        val body: String? = null,
        val assets: List<ReleaseAsset> = emptyList(),
    )

    @Serializable
    data class ReleaseAsset(
        val name: String? = null,
        @SerialName("browser_download_url") val browserDownloadUrl: String? = null,
        @SerialName("content_type") val contentType: String? = null,
        val size: Long? = null,
    )

    private val pattern =
        Pattern.compile(
            """v?(\d+)\.(\d+)\.(\d+)(?:\.(\d+))?(?:-([a-zA-Z]+)(?:[-.]?(\d+))?)?""",
            Pattern.CASE_INSENSITIVE,
        )
    private val EMPTY_VERSION = Version.Stable()

    fun String?.toVersion(): Version = toVersionOrNull() ?: EMPTY_VERSION

    fun String?.toVersionOrNull(): Version? =
        this?.run {
            val matcher = pattern.matcher(this)
            if (matcher.find()) {
                val major = matcher.group(1)?.toInt() ?: 0
                val minor = matcher.group(2)?.toInt() ?: 0
                val patch = matcher.group(3)?.toInt() ?: 0
                val stableRevision = matcher.group(4)?.toInt() ?: 0
                val preReleaseBuild = matcher.group(6)?.toInt() ?: 0
                when (matcher.group(5)?.lowercase()) {
                    "alpha" -> Version.Alpha(major, minor, patch, preReleaseBuild)
                    "beta" -> Version.Beta(major, minor, patch, preReleaseBuild)
                    "rc" -> Version.ReleaseCandidate(major, minor, patch, preReleaseBuild)
                    "devpatch", "dev" -> Version.DevPatch(major, minor, patch, preReleaseBuild)
                    null, "", "stable" -> Version.Stable(major, minor, patch, stableRevision)
                    else -> Version.Stable(major, minor, patch, stableRevision)
                }
            } else {
                null
            }
        }

    sealed class Version(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val build: Int = 0,
    ) : Comparable<Version> {
        companion object {
            private const val BUILD = 10L
            private const val VARIANT = 100L
            private const val PATCH = 10_000L
            private const val MINOR = 1_000_000L
            private const val MAJOR = 100_000_000L

            private const val STABLE = VARIANT * 5
            private const val ALPHA = VARIANT
            private const val BETA = VARIANT * 2
            private const val RELEASE_CANDIDATE = VARIANT * 3
            private const val DEVPATCH = VARIANT * 4
        }

        abstract fun toVersionName(): String
        abstract fun toNumber(): Long

        class Alpha(
            versionMajor: Int = 0,
            versionMinor: Int = 0,
            versionPatch: Int = 0,
            versionBuild: Int = 0,
        ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
            override fun toVersionName(): String = "${major}.${minor}.${patch}-alpha.$build"

            override fun toNumber(): Long =
                major * MAJOR + minor * MINOR + patch * PATCH + build * BUILD + ALPHA
        }

        class Beta(
            versionMajor: Int,
            versionMinor: Int,
            versionPatch: Int,
            versionBuild: Int,
        ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
            override fun toVersionName(): String = "${major}.${minor}.${patch}-beta.$build"

            override fun toNumber(): Long =
                major * MAJOR + minor * MINOR + patch * PATCH + build * BUILD + BETA
        }

        class ReleaseCandidate(
            versionMajor: Int,
            versionMinor: Int,
            versionPatch: Int,
            versionBuild: Int,
        ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
            override fun toVersionName(): String = "${major}.${minor}.${patch}-rc.$build"

            override fun toNumber(): Long =
                major * MAJOR +
                    minor * MINOR +
                    patch * PATCH +
                    build * BUILD +
                    RELEASE_CANDIDATE
        }

        class DevPatch(
            versionMajor: Int,
            versionMinor: Int,
            versionPatch: Int,
            versionBuild: Int,
        ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
            override fun toVersionName(): String = "${major}.${minor}.${patch}-devpatch$build"

            override fun toNumber(): Long =
                major * MAJOR + minor * MINOR + patch * PATCH + build * BUILD + DEVPATCH
        }

        class Stable(
            versionMajor: Int = 0,
            versionMinor: Int = 0,
            versionPatch: Int = 0,
            versionBuild: Int = 0,
        ) : Version(versionMajor, versionMinor, versionPatch, versionBuild) {
            override fun toVersionName(): String =
                if (build > 0) "${major}.${minor}.${patch}.${build}"
                else "${major}.${minor}.${patch}"

            override fun toNumber(): Long =
                major * MAJOR + minor * MINOR + patch * PATCH + build * BUILD + STABLE
        }

        private fun channelRank(): Int =
            when (this) {
                is Alpha -> 1
                is Beta -> 2
                is ReleaseCandidate -> 3
                is DevPatch -> 4
                is Stable -> 5
            }

        override operator fun compareTo(other: Version): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)

            val rankComparison = channelRank().compareTo(other.channelRank())
            if (rankComparison != 0) return rankComparison
            return build.compareTo(other.build)
        }
    }
}
