package com.junkfood.seal.ui.page.home

import kotlin.math.max
import kotlin.math.min
import android.Manifest
import android.net.Uri
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.contextmenu.modifier.filterTextContextMenuComponents
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.junkfood.seal.R
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task
import com.junkfood.seal.ui.common.HapticFeedback.slightHapticFeedback
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.LocalGradientDarkMode
import com.junkfood.seal.ui.common.ThemedIconColors
import com.junkfood.seal.ui.page.downloadv2.UiAction
import com.junkfood.seal.ui.page.downloadv2.configure.Config
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialog
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.browser.SharedLinkBrowserPage
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.junkfood.seal.ui.page.downloadv2.configure.FormatPage
import com.junkfood.seal.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.DismissButton
import com.junkfood.seal.ui.component.SealDialog
import com.junkfood.seal.ui.theme.GradientDarkColors
import com.junkfood.seal.util.DatabaseUtil
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.GalleryDlStore
import com.junkfood.seal.util.GalleryDlBehaviorPreference
import com.junkfood.seal.util.GalleryDlRunner
import com.junkfood.seal.util.InstagramMediaRouting
import com.junkfood.seal.util.TikTokMediaRouting
// import com.junkfood.seal.util.instaloader.InstagramProfileRouting // disabled; Gallery-DL handles all Instagram URL types
import com.junkfood.seal.util.HOME_RECENT_LIMIT
import com.junkfood.seal.util.HOME_TRANSFER_DETAILS
import com.junkfood.seal.util.HOME_INPUT_ANIMATION
import com.junkfood.seal.util.HOME_QUICK_TOOLS
import com.junkfood.seal.util.HOME_SHOW_ACTIVITY
import com.junkfood.seal.util.HOME_COMPACT_ACTIVITY
import com.junkfood.seal.util.CLIPBOARD_URL_SUGGESTION
import com.junkfood.seal.util.SMART_DOWNLOAD_PROFILE
import com.junkfood.seal.util.SmartDownloadProfiles
import com.junkfood.seal.util.SiteProfileManager
import java.io.File
// import java.util.Calendar
import java.util.UUID
import com.junkfood.seal.util.toFileSizeText
import com.junkfood.seal.util.getErrorReport
import com.junkfood.seal.util.makeToast
import com.junkfood.seal.util.resolveFirstUrlFromInput
import com.junkfood.seal.util.BatteryUtil
import com.junkfood.seal.util.VideoInfo
import com.junkfood.seal.util.PreferenceUtil.getInt
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.UpdateUtil
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

internal enum class HomePreviewEngine {
    YTDLP,
    GALLERY_DL,
}

private enum class HomePreviewPlatform(val title: String) {
    INSTAGRAM("Instagram Preview"),
    TIKTOK("TikTok Preview"),
    TWITCH("Twitch Preview"),
    TWITTER("Twitter Preview"),
}

private data class HomePreviewRequest(
    val platform: HomePreviewPlatform,
    val url: String,
)

internal data class SocialMediaPreviewItem(
    val id: String,
    val title: String,
    val thumbnailUrl: String,
)

internal data class SocialMediaPreviewData(
    val title: String,
    val author: String,
    val thumbnailUrl: String,
    val description: String,
    val mediaLabel: String,
    val engineLabel: String,
    val downloadEngine: HomePreviewEngine,
    val itemCountLabel: String? = null,
    val details: List<String> = emptyList(),
    val previewItems: List<SocialMediaPreviewItem> = emptyList(),
    val warning: String? = null,
)

private fun VideoInfo.hasVideoStream(): Boolean =
    formats.orEmpty().any { it.containsVideo() } ||
        (!vcodec.isNullOrBlank() && !vcodec.equals("none", ignoreCase = true))

private fun isSocialHost(value: String, vararg domains: String): Boolean {
    val uri = runCatching { Uri.parse(value.trim()) }.getOrNull() ?: return false
    if (uri.scheme?.lowercase() !in setOf("http", "https")) return false
    val host = uri.host?.lowercase() ?: return false
    return domains.any { domain -> host == domain || host.endsWith(".$domain") }
}

private fun isTwitchUrl(value: String): Boolean =
    isSocialHost(value, "twitch.tv")

private fun isTwitterUrl(value: String): Boolean =
    isSocialHost(value, "twitter.com", "x.com")

private fun isTwitterSpaceUrl(value: String): Boolean =
    runCatching { Uri.parse(value.trim()).path.orEmpty().lowercase().contains("/i/spaces/") }
        .getOrDefault(false)

private fun shouldProbeTwitterWithYtDlp(value: String): Boolean {
    val path = runCatching { Uri.parse(value.trim()).path.orEmpty().lowercase() }
        .getOrDefault("")
    return path.contains("/status/") ||
        path.contains("/i/spaces/") ||
        path.contains("/i/broadcasts/") ||
        path.contains("/i/live/")
}

private fun createTwitchPreview(
    info: VideoInfo?,
    url: String,
    warning: String? = null,
): SocialMediaPreviewData {
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    val host = uri?.host.orEmpty().lowercase()
    val path = uri?.path.orEmpty().lowercase()
    val mediaLabel = when {
        host == "clips.twitch.tv" || path.contains("/clip/") -> "Twitch clip"
        path.startsWith("/videos/") || path.contains("/v/") -> "Twitch VOD"
        path.contains("/collections/") -> "Twitch collection"
        else -> "Twitch livestream"
    }

    return SocialMediaPreviewData(
        title = info?.title?.takeIf(String::isNotBlank) ?: mediaLabel,
        author = info?.uploaderId?.takeIf(String::isNotBlank)
            ?: info?.uploader?.takeIf(String::isNotBlank)
            ?: info?.channel?.takeIf(String::isNotBlank).orEmpty(),
        thumbnailUrl = info?.thumbnail?.takeIf(String::isNotBlank).orEmpty(),
        description = info?.description?.takeIf(String::isNotBlank).orEmpty(),
        mediaLabel = mediaLabel,
        engineLabel = "yt-dlp",
        downloadEngine = HomePreviewEngine.YTDLP,
        details = info?.previewDetails().orEmpty(),
        warning = warning,
    )
}

private fun createTwitterVideoPreview(
    info: VideoInfo?,
    url: String,
    warning: String? = null,
): SocialMediaPreviewData {
    val path = runCatching { Uri.parse(url).path.orEmpty().lowercase() }.getOrDefault("")
    val mediaLabel = when {
        path.contains("/i/spaces/") -> "Twitter Space"
        path.contains("/i/broadcasts/") || path.contains("/i/live/") -> "Twitter broadcast"
        else -> "X / Twitter video"
    }

    return SocialMediaPreviewData(
        title = info?.title?.takeIf(String::isNotBlank) ?: "X / Twitter post",
        author = info?.uploaderId?.takeIf(String::isNotBlank)
            ?: info?.uploader?.takeIf(String::isNotBlank)
            ?: info?.channel?.takeIf(String::isNotBlank).orEmpty(),
        thumbnailUrl = info?.thumbnail?.takeIf(String::isNotBlank).orEmpty(),
        description = info?.description?.takeIf(String::isNotBlank).orEmpty(),
        mediaLabel = mediaLabel,
        engineLabel = "yt-dlp",
        downloadEngine = HomePreviewEngine.YTDLP,
        details = info?.previewDetails().orEmpty(),
        warning = warning,
    )
}

private fun createTwitterGalleryPreview(
    info: GalleryDlRunner.ExtractorInfo?,
    warning: String? = null,
): SocialMediaPreviewData = SocialMediaPreviewData(
    title = info?.title?.takeIf(String::isNotBlank) ?: "X / Twitter media",
    author = info?.author?.takeIf(String::isNotBlank).orEmpty(),
    thumbnailUrl = info?.thumbnailUrl?.takeIf(String::isNotBlank)
        ?: info?.previewItems?.firstOrNull()?.thumbnailUrl.orEmpty(),
    description = info?.mediaType?.takeIf(String::isNotBlank)
        ?: info?.label?.takeIf(String::isNotBlank).orEmpty(),
    mediaLabel = info?.label?.takeIf(String::isNotBlank)
        ?: if (info?.isCollection == true) "X / Twitter collection" else "X / Twitter media",
    engineLabel = "Gallery-DL",
    downloadEngine = HomePreviewEngine.GALLERY_DL,
    itemCountLabel = info?.estimatedItemCount?.takeIf { it > 0 }?.let { "$it items" }
        ?: info?.scannedItemCount?.takeIf { it > 0 }?.let { "$it preview items" },
    details = info?.previewDetails().orEmpty(),
    previewItems = info?.toSocialPreviewItems().orEmpty(),
    warning = warning ?: info?.preflightError?.takeIf(String::isNotBlank),
)

private fun createInstagramVideoPreview(
    info: VideoInfo?,
    warning: String? = null,
): SocialMediaPreviewData = SocialMediaPreviewData(
    title = info?.title?.takeIf(String::isNotBlank) ?: "Instagram video",
    author = info?.uploaderId?.takeIf(String::isNotBlank)
        ?: info?.uploader?.takeIf(String::isNotBlank)
        ?: info?.channel?.takeIf(String::isNotBlank).orEmpty(),
    thumbnailUrl = info?.thumbnail?.takeIf(String::isNotBlank).orEmpty(),
    description = info?.description?.takeIf(String::isNotBlank).orEmpty(),
    mediaLabel = "Video / Reel",
    engineLabel = "yt-dlp",
    downloadEngine = HomePreviewEngine.YTDLP,
    details = info?.previewDetails().orEmpty(),
    warning = warning,
)

private fun createInstagramGalleryPreview(
    info: GalleryDlRunner.ExtractorInfo?,
    warning: String? = null,
): SocialMediaPreviewData = SocialMediaPreviewData(
    title = info?.title?.takeIf(String::isNotBlank) ?: "Instagram media",
    author = info?.author?.takeIf(String::isNotBlank).orEmpty(),
    thumbnailUrl = info?.thumbnailUrl?.takeIf(String::isNotBlank)
        ?: info?.previewItems?.firstOrNull()?.thumbnailUrl.orEmpty(),
    description = info?.mediaType?.takeIf(String::isNotBlank)
        ?: info?.label?.takeIf(String::isNotBlank).orEmpty(),
    mediaLabel = info?.label?.takeIf(String::isNotBlank)
        ?: if (info?.isCollection == true) "Instagram collection" else "Instagram media",
    engineLabel = "Gallery-DL",
    downloadEngine = HomePreviewEngine.GALLERY_DL,
    itemCountLabel = info?.estimatedItemCount?.takeIf { it > 0 }?.let { "$it items" }
        ?: info?.scannedItemCount?.takeIf { it > 0 }?.let { "$it preview items" },
    details = info?.previewDetails().orEmpty(),
    previewItems = info?.toSocialPreviewItems().orEmpty(),
    warning = warning ?: info?.preflightError?.takeIf(String::isNotBlank),
)

private fun createTikTokVideoPreview(
    info: VideoInfo?,
    warning: String? = null,
): SocialMediaPreviewData = SocialMediaPreviewData(
    title = info?.title?.takeIf(String::isNotBlank) ?: "TikTok video",
    author = info?.uploaderId?.takeIf(String::isNotBlank)
        ?: info?.uploader?.takeIf(String::isNotBlank)
        ?: info?.channel?.takeIf(String::isNotBlank).orEmpty(),
    thumbnailUrl = info?.thumbnail?.takeIf(String::isNotBlank).orEmpty(),
    description = info?.description?.takeIf(String::isNotBlank).orEmpty(),
    mediaLabel = "TikTok video",
    engineLabel = "yt-dlp",
    downloadEngine = HomePreviewEngine.YTDLP,
    details = info?.previewDetails().orEmpty(),
    warning = warning,
)

private fun createTikTokGalleryPreview(
    info: GalleryDlRunner.ExtractorInfo?,
    warning: String? = null,
): SocialMediaPreviewData = SocialMediaPreviewData(
    title = info?.title?.takeIf(String::isNotBlank) ?: "TikTok media",
    author = info?.author?.takeIf(String::isNotBlank).orEmpty(),
    thumbnailUrl = info?.thumbnailUrl?.takeIf(String::isNotBlank)
        ?: info?.previewItems?.firstOrNull()?.thumbnailUrl.orEmpty(),
    description = info?.mediaType?.takeIf(String::isNotBlank)
        ?: info?.label?.takeIf(String::isNotBlank).orEmpty(),
    mediaLabel = info?.label?.takeIf(String::isNotBlank)
        ?: if (info?.isCollection == true) "TikTok collection" else "TikTok photo / collection",
    engineLabel = "Gallery-DL",
    downloadEngine = HomePreviewEngine.GALLERY_DL,
    itemCountLabel = info?.estimatedItemCount?.takeIf { it > 0 }?.let { "$it items" }
        ?: info?.scannedItemCount?.takeIf { it > 0 }?.let { "$it preview items" },
    details = info?.previewDetails().orEmpty(),
    previewItems = info?.toSocialPreviewItems().orEmpty(),
    warning = warning ?: info?.preflightError?.takeIf(String::isNotBlank),
)

private fun formatPreviewDuration(info: VideoInfo): String? {
    info.durationString?.trim()?.takeIf(String::isNotBlank)?.let { return it }
    val totalSeconds = info.duration
        ?.takeIf { it.isFinite() && it > 0.0 }
        ?.toLong()
        ?.takeIf { it > 0L }
        ?: return null
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

private fun Long.toPreviewCountLabel(): String = when {
    this >= 1_000_000_000L -> String.format(java.util.Locale.ROOT, "%.1fB", this / 1_000_000_000.0)
    this >= 1_000_000L -> String.format(java.util.Locale.ROOT, "%.1fM", this / 1_000_000.0)
    this >= 1_000L -> String.format(java.util.Locale.ROOT, "%.1fK", this / 1_000.0)
    else -> toString()
}

private fun VideoInfo.previewDetails(): List<String> = buildList {
    formatPreviewDuration(this@previewDetails)?.let { add(it) }
    val highestResolution = formats.orEmpty()
        .mapNotNull { it.height?.toInt()?.takeIf { height -> height > 0 } }
        .maxOrNull()
        ?: height?.toInt()?.takeIf { it > 0 }
    highestResolution?.let { add(it.toString() + "p") }
    viewCount?.takeIf { it > 0L }?.let { add(it.toPreviewCountLabel() + " views") }
}

private fun GalleryDlRunner.ExtractorInfo.toSocialPreviewItems(): List<SocialMediaPreviewItem> =
    previewItems
        .asSequence()
        .take(8)
        .mapIndexed { index, item ->
            SocialMediaPreviewItem(
                id = item.id.ifBlank { index.toString() },
                title = item.title.ifBlank { "Media " + (index + 1) },
                thumbnailUrl = item.thumbnailUrl,
            )
        }
        .toList()

private fun GalleryDlRunner.ExtractorInfo.previewDetails(): List<String> = buildList {
    mediaType.takeIf(String::isNotBlank)?.let { add(it) }
    if (isCollection) add("Collection")
    if (cookiesLoaded) add("Session ready")
}

private fun galleryPreviewWarning(
    result: Result<GalleryDlRunner.ExtractorInfo>,
    fallback: String? = null,
): String? {
    val info = result.getOrNull()
    return result.exceptionOrNull()?.localizedMessage
        ?: info?.takeUnless { it.supported }?.preflightError?.takeIf(String::isNotBlank)
        ?: fallback
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewHomePage(
    modifier: Modifier = Modifier,
    onMenuOpen: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToDownloads: () -> Unit = {},
    onNavigateToSupport: () -> Unit = {},
    onNavigateToBatchUrlImport: () -> Unit = {},
    onNavigateToVideoInfoDownload: () -> Unit = {},
    onNavigateToThumbnailDownload: () -> Unit = {},
    onNavigateToCommentDownload: () -> Unit = {},
    onNavigateToGalleryDl: () -> Unit = {},
    onOpenAppUpdate: (UpdateUtil.Release, () -> Unit) -> Unit = { _, _ -> },
    dialogViewModel: DownloadDialogViewModel,
    downloader: DownloaderV2 = koinInject(),
) {
    val view = LocalView.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var showExitDialog by remember { mutableStateOf(false) }
    var urlText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    var socialPreviewRequest by remember { mutableStateOf<HomePreviewRequest?>(null) }
    var socialPreviewData by remember { mutableStateOf<SocialMediaPreviewData?>(null) }
    var socialPreviewLoading by remember { mutableStateOf(false) }

    LaunchedEffect(socialPreviewRequest) {
        val request = socialPreviewRequest ?: return@LaunchedEffect
        val previewUrl = request.url
        socialPreviewLoading = true
        socialPreviewData = null

        try {
            val requestJob = currentCoroutineContext()[Job]
            val preview = withContext(Dispatchers.IO) {
                when (request.platform) {
                    HomePreviewPlatform.INSTAGRAM -> {
                        when (InstagramMediaRouting.routeFor(previewUrl)) {
                            InstagramMediaRouting.Route.YTDLP -> {
                                val result = DownloadUtil.fetchVideoInfoFromUrl(
                                    url = previewUrl,
                                    taskKey = "InstagramPreview_${UUID.randomUUID()}",
                                    preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                                    cancellationCheck = { requestJob?.ensureActive() },
                                )
                                createInstagramVideoPreview(
                                    info = result.getOrNull(),
                                    warning = result.exceptionOrNull()?.localizedMessage
                                        ?: if (result.isFailure) "Preview details are unavailable. You can still continue with yt-dlp." else null,
                                )
                            }

                            InstagramMediaRouting.Route.PROBE_WITH_YTDLP -> {
                                val videoResult = DownloadUtil.fetchVideoInfoFromUrl(
                                    url = previewUrl,
                                    taskKey = "InstagramPreview_${UUID.randomUUID()}",
                                    preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                                    cancellationCheck = { requestJob?.ensureActive() },
                                )
                                val videoInfo = videoResult.getOrNull()
                                if (videoInfo?.hasVideoStream() == true) {
                                    createInstagramVideoPreview(videoInfo)
                                } else {
                                    val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                                    createInstagramGalleryPreview(
                                        info = galleryResult.getOrNull(),
                                        warning = galleryPreviewWarning(
                                            galleryResult,
                                            videoResult.exceptionOrNull()?.localizedMessage,
                                        ),
                                    )
                                }
                            }

                            InstagramMediaRouting.Route.GALLERY_DL -> {
                                val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                                createInstagramGalleryPreview(
                                    info = galleryResult.getOrNull(),
                                    warning = galleryPreviewWarning(galleryResult),
                                )
                            }

                            InstagramMediaRouting.Route.NOT_INSTAGRAM -> {
                                createInstagramVideoPreview(
                                    info = null,
                                    warning = "This link is not recognized as an Instagram URL.",
                                )
                            }
                        }
                    }

                    HomePreviewPlatform.TIKTOK -> {
                        when (TikTokMediaRouting.routeFor(previewUrl)) {
                            TikTokMediaRouting.Route.YTDLP -> {
                                val result = DownloadUtil.fetchVideoInfoFromUrl(
                                    url = previewUrl,
                                    taskKey = "TikTokPreview_${UUID.randomUUID()}",
                                    preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                                    cancellationCheck = { requestJob?.ensureActive() },
                                )
                                createTikTokVideoPreview(
                                    info = result.getOrNull(),
                                    warning = result.exceptionOrNull()?.localizedMessage
                                        ?: if (result.isFailure) "Preview details are unavailable. You can still continue with yt-dlp." else null,
                                )
                            }

                            TikTokMediaRouting.Route.GALLERY_DL -> {
                                val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                                createTikTokGalleryPreview(
                                    info = galleryResult.getOrNull(),
                                    warning = galleryPreviewWarning(galleryResult),
                                )
                            }

                            TikTokMediaRouting.Route.PROBE_WITH_YTDLP -> {
                                val videoResult = DownloadUtil.fetchVideoInfoFromUrl(
                                    url = previewUrl,
                                    taskKey = "TikTokPreview_${UUID.randomUUID()}",
                                    preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                                    cancellationCheck = { requestJob?.ensureActive() },
                                )
                                val videoInfo = videoResult.getOrNull()
                                if (videoInfo?.hasVideoStream() == true) {
                                    createTikTokVideoPreview(videoInfo)
                                } else {
                                    val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                                    createTikTokGalleryPreview(
                                        info = galleryResult.getOrNull(),
                                        warning = galleryPreviewWarning(
                                            galleryResult,
                                            videoResult.exceptionOrNull()?.localizedMessage,
                                        ),
                                    )
                                }
                            }

                            TikTokMediaRouting.Route.NOT_TIKTOK -> {
                                createTikTokVideoPreview(
                                    info = null,
                                    warning = "This link is not recognized as a TikTok URL.",
                                )
                            }
                        }
                    }

                    HomePreviewPlatform.TWITCH -> {
                        val result = DownloadUtil.fetchVideoInfoFromUrl(
                            url = previewUrl,
                            taskKey = "TwitchPreview_${UUID.randomUUID()}",
                            preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                            cancellationCheck = { requestJob?.ensureActive() },
                        )
                        createTwitchPreview(
                            info = result.getOrNull(),
                            url = previewUrl,
                            warning = result.exceptionOrNull()?.localizedMessage
                                ?: if (result.isFailure) {
                                    "Preview details are unavailable. You can still continue with yt-dlp."
                                } else {
                                    null
                                },
                        )
                    }

                    HomePreviewPlatform.TWITTER -> {
                        if (shouldProbeTwitterWithYtDlp(previewUrl)) {
                            val videoResult = DownloadUtil.fetchVideoInfoFromUrl(
                                url = previewUrl,
                                taskKey = "TwitterPreview_${UUID.randomUUID()}",
                                preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                                cancellationCheck = { requestJob?.ensureActive() },
                            )
                            val videoInfo = videoResult.getOrNull()
                            if (videoInfo != null &&
                                (videoInfo.hasVideoStream() || isTwitterSpaceUrl(previewUrl))
                            ) {
                                createTwitterVideoPreview(videoInfo, previewUrl)
                            } else {
                                val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                                createTwitterGalleryPreview(
                                    info = galleryResult.getOrNull(),
                                    warning = galleryPreviewWarning(
                                        galleryResult,
                                        videoResult.exceptionOrNull()?.localizedMessage,
                                    ),
                                )
                            }
                        } else {
                            val galleryResult = GalleryDlRunner.inspectUrl(context, previewUrl)
                            createTwitterGalleryPreview(
                                info = galleryResult.getOrNull(),
                                warning = galleryPreviewWarning(galleryResult),
                            )
                        }
                    }
                }
            }

            if (socialPreviewRequest == request) {
                socialPreviewData = preview
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (socialPreviewRequest == request) {
                val warning = error.localizedMessage ?: "Preview details are unavailable."
                socialPreviewData =
                    when (request.platform) {
                        HomePreviewPlatform.INSTAGRAM ->
                            if (InstagramMediaRouting.routeFor(previewUrl) == InstagramMediaRouting.Route.YTDLP) {
                                createInstagramVideoPreview(info = null, warning = warning)
                            } else {
                                createInstagramGalleryPreview(info = null, warning = warning)
                            }

                        HomePreviewPlatform.TIKTOK ->
                            if (TikTokMediaRouting.routeFor(previewUrl) == TikTokMediaRouting.Route.YTDLP) {
                                createTikTokVideoPreview(info = null, warning = warning)
                            } else {
                                createTikTokGalleryPreview(info = null, warning = warning)
                            }

                        HomePreviewPlatform.TWITCH ->
                            createTwitchPreview(info = null, url = previewUrl, warning = warning)

                        HomePreviewPlatform.TWITTER ->
                            createTwitterGalleryPreview(info = null, warning = warning)
                    }
            }
        } finally {
            if (socialPreviewRequest == request) {
                socialPreviewLoading = false
            }
        }
    }

    // Pre-fill URL from share intent
    val sharedUrl by dialogViewModel.sharedUrlFlow.collectAsState()
    val browserUrl by dialogViewModel.browserUrlFlow.collectAsStateWithLifecycle()
    LaunchedEffect(sharedUrl) {
        if (sharedUrl.isNotBlank()) {
            urlText = resolveFirstUrlFromInput(sharedUrl) ?: sharedUrl.trim()
            dialogViewModel.consumeSharedUrl()
        }
    }
    
    // Get lifecycle owner
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    
    // State to track lifecycle and force refresh
    var lifecycleRefreshTrigger by remember { mutableStateOf(0) }

    var clipboardUrlSuggestion by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lifecycleRefreshTrigger) {
        clipboardUrlSuggestion =
            if (CLIPBOARD_URL_SUGGESTION.getBoolean() && urlText.isBlank()) {
                resolveFirstUrlFromInput(clipboardManager.getText()?.text.orEmpty())
            } else {
                null
            }
    }
    
    // Monitor lifecycle events to trigger refresh when screen resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lifecycleRefreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    
    // Permission states
    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
    var showBatteryOptimizationDialog by remember { mutableStateOf(false) }
    var permissionsChecked by remember { mutableStateOf(false) }
    
    // Check notification permission
    val hasNotificationPermission = remember(lifecycleRefreshTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true // Not needed below Android 13
        }
    }
    
    // Check battery optimization
    // NOTE: no cooldown/dismissal flag at all — this reminder should show every single time the
    // app is opened for as long as battery optimization is still not disabled, since disabling
    // it is required for reliable background downloads. There's nothing to remember between
    // launches: shouldPromptBatteryDialog() always reflects the live, real-time system state.
    //
    // This is a directly settable mutableStateOf (not a remember(key) derived value) because we
    // need to refresh it from TWO independent triggers: (1) lifecycleRefreshTrigger on every
    // ON_RESUME, and (2) the battery settings activity-result callback below. #2 exists because
    // on some OEM ROMs, the OS does not commit/propagate the new battery-optimization
    // whitelist state instantly — there can be a short delay between the user picking "No
    // restrictions" in the settings screen and PowerManager.isIgnoringBatteryOptimizations()
    // actually reflecting it. Reading it at the exact instant ON_RESUME fires (right as the
    // user presses back) can race that propagation and read the stale "still restricted" value,
    // which is exactly why the dialog kept reappearing even after the user had correctly fixed
    // the setting. Re-checking again after a short delay closes that race.
    var isBatteryOptimizationDisabled by remember {
        mutableStateOf(BatteryUtil.isIgnoringBatteryOptimizations(context))
    }
    val shouldPromptBatteryDialog = { !isBatteryOptimizationDisabled }

    LaunchedEffect(lifecycleRefreshTrigger) {
        isBatteryOptimizationDisabled = BatteryUtil.isIgnoringBatteryOptimizations(context)
    }
    
    // Notification permission launcher - tries system permission first
    // Notification settings launcher - opens app notification settings
    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* Permission state will be checked on resume */ }
    
    // Battery optimization launcher. The activity-result callback fires right when the user
    // returns from the OS battery settings screen (whether via back press or completing a
    // system dialog) — we re-check immediately AND again after a short delay (see the NOTE
    // above the isBatteryOptimizationDisabled declaration) to avoid racing a delayed OS-side
    // whitelist update on some OEM ROMs.
    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isBatteryOptimizationDisabled = BatteryUtil.isIgnoringBatteryOptimizations(context)
        scope.launch {
            delay(500L)
            isBatteryOptimizationDisabled = BatteryUtil.isIgnoringBatteryOptimizations(context)
        }
    }

    
    // Check permissions on first load
    LaunchedEffect(Unit) {
        if (!permissionsChecked) {
            permissionsChecked = true
            if (!hasNotificationPermission) {
                showNotificationPermissionDialog = true
            } else if (shouldPromptBatteryDialog()) {
                showBatteryOptimizationDialog = true
            }
        }
    }
    
    // Monitor permission state changes to show next dialog when user returns from settings
    LaunchedEffect(hasNotificationPermission, isBatteryOptimizationDisabled) {
        if (permissionsChecked) {
            // If notification dialog was shown and is now dismissed
            if (!showNotificationPermissionDialog && hasNotificationPermission && shouldPromptBatteryDialog()) {
                // Show battery optimization dialog after notification permission is granted
                showBatteryOptimizationDialog = true
            }
        }
    }

    // Re-prompt on every app resume, even when isBatteryOptimizationDisabled's VALUE hasn't
    // changed. NOTE: the effect above only fires when hasNotificationPermission or
    // isBatteryOptimizationDisabled actually CHANGE VALUE — if battery optimization was already
    // restricted before this resume and is STILL restricted after it (the common case: the user
    // dismissed the dialog without touching the setting), the boolean is identical and that
    // effect does not re-run. That silently broke the requirement that this dialog show every
    // single time the app is opened/resumed for as long as the setting is wrong — it only
    // actually resurfaced after a full process restart (which resets permissionsChecked), not on
    // a simple background→foreground resume. Keying directly on lifecycleRefreshTrigger (which
    // increments on every ON_RESUME, regardless of whether the derived booleans changed) closes
    // that gap.
    LaunchedEffect(lifecycleRefreshTrigger) {
        if (permissionsChecked &&
            !showNotificationPermissionDialog &&
            hasNotificationPermission &&
            shouldPromptBatteryDialog()
        ) {
            showBatteryOptimizationDialog = true
        }
    }
    
    // Always-on collection: LaunchedEffect is tied to the composition lifetime (not Android
    // lifecycle), so Room emissions are NEVER missed — not when on the back stack, not when
    // the app is backgrounded, not during navigation transitions. This prevents the stale-card
    // bug where a deletion on VideoListPage wasn't reflected until the process was killed.
    var recentDownloads by remember { mutableStateOf(emptyList<DownloadedVideoInfo>()) }
    LaunchedEffect(Unit) {
        DatabaseUtil.getVisibleDownloadHistoryFlow().collect { list ->
            recentDownloads = list
        }
    }

    // Tracks IDs that have been hidden this session for instant optimistic UI removal
    var localHiddenIds by remember { mutableStateOf(setOf<Int>()) }

    // Purge stale IDs from localHiddenIds once the DB confirms their removal,
    // so a later re-insertion doesn't get incorrectly suppressed.
    LaunchedEffect(recentDownloads) {
        val currentIds = recentDownloads.map { it.id }.toSet()
        localHiddenIds = localHiddenIds.intersect(currentIds)
    }
    
    // KirinDL Extras controls how many completed items Home keeps visible.
    val homeRecentLimit = HOME_RECENT_LIMIT.getInt().coerceIn(3, 10)
    val showTransferDetails = HOME_TRANSFER_DETAILS.getBoolean()
    val animateUrlHints = HOME_INPUT_ANIMATION.getBoolean()
    val showQuickTools = HOME_QUICK_TOOLS.getBoolean()
    val showHomeActivity = HOME_SHOW_ACTIVITY.getBoolean()
    val compactHomeActivity = HOME_COMPACT_ACTIVITY.getBoolean()
    var smartProfile by remember { mutableStateOf(SMART_DOWNLOAD_PROFILE.getInt()) }
    var smartProfileRevision by remember { mutableStateOf(0) }
    var siteProfileRevision by remember { mutableStateOf(0) }
    val activeSite =
        remember(urlText, siteProfileRevision) { SiteProfileManager.detect(urlText) }
    val rememberedSiteProfile =
        remember(urlText, siteProfileRevision) {
            SiteProfileManager.rememberedProfile(activeSite)
        }
    LaunchedEffect(activeSite.key, rememberedSiteProfile) {
        val remembered = rememberedSiteProfile ?: return@LaunchedEffect
        if (
            urlText.isNotBlank() &&
                remembered != smartProfile &&
                SmartDownloadProfiles.apply(remembered)
        ) {
            smartProfile = remembered
            smartProfileRevision++
        }
    }
    val recentFiveDownloads = remember(recentDownloads, homeRecentLimit) {
        recentDownloads
            .distinctBy { it.videoUrl + it.videoPath }
            .takeLast(homeRecentLimit)
            .reversed()
    }
    
    // Get active downloads with proper state observation for real-time updates.
    // SnapshotStateMap is a stable reference; derivedStateOf tracks snapshot reads internally.
    val taskStateMap = downloader.getTaskStateMap()

    // Build the set of URLs that currently have an *active* (non-completed) task so we can
    // suppress those entries from the "completed" database section and avoid dual-listing.
    val activeTaskUrls by remember {
        derivedStateOf {
            taskStateMap
                .filter { (_, state) -> state.downloadState !is Task.DownloadState.Completed }
                .keys
                .map { it.url }
                .toSet()
        }
    }

    // Create a comprehensive set of identifiers from recent downloads to avoid duplicates
    val recentDownloadIdentifiers = remember(recentFiveDownloads) {
        recentFiveDownloads.flatMap { download ->
            listOf(
                download.videoUrl,
                download.videoPath,
                "${download.videoUrl}|${download.videoPath}"
            )
        }.toSet()
    }

    // Filter active downloads:
    //   • Always show non-completed tasks (running, queued, paused, canceled, error)
    //   • Show completed tasks only if they haven't yet appeared in the recent-downloads DB section
    // Sort order (strict, stable):
    //   1. Running / FetchingInfo   — actively working right now
    //   2. ReadyWithInfo            — info fetched, waiting for a download slot (more advanced than Idle)
    //   3. Idle                     — just queued, nothing started yet
    //   4. Paused                   — user paused
    //   5. Canceled / Error         — terminal but user-visible
    //   6. Completed                — transition state before DB write, shown below
    // Within each group: newer tasks (higher timeCreated) appear first.
    // IMPORTANT: recentDownloadIdentifiers is a plain Set (not snapshot state), so
    // derivedStateOf cannot track it. We pass it as a key to remember() so the
    // derivedStateOf object is recreated (and re-evaluated) whenever the DB-backed
    // identifiers set changes — e.g. when a completed task is flushed to the DB.
    val activeDownloads by remember(recentDownloadIdentifiers) {
        derivedStateOf {
            taskStateMap
                .filter { (task, state) ->
                    val ds = state.downloadState
                    when {
                        ds is Task.DownloadState.Completed -> {
                            val filePath = ds.filePath
                            val taskUrl  = task.url
                            val isInRecent =
                                recentDownloadIdentifiers.contains(taskUrl) ||
                                recentDownloadIdentifiers.contains(filePath) ||
                                recentDownloadIdentifiers.contains("$taskUrl|$filePath")
                            !isInRecent
                        }
                        else -> true
                    }
                }
                .toList()
                .sortedWith(
                    compareBy<Pair<Task, Task.State>> { (_, state) ->
                        downloadStateSortPriority(state.downloadState)
                    }.thenByDescending { (task, _) -> task.timeCreated }
                )
        }
    }

    // Exclude recent-DB entries whose URL still has a live (non-completed) active task so items
    // don't appear in both sections simultaneously during the Running → Completed transition.
    // Also exclude optimistically hidden items so the card vanishes before the DB Flow re-emits.
    val recentFiveDownloadsFiltered = remember(recentFiveDownloads, activeTaskUrls, localHiddenIds) {
        recentFiveDownloads.filter { it.videoUrl !in activeTaskUrls && it.id !in localHiddenIds }
    }

    // Phase 8: compact Home activity overview. These are UI-only counts derived from the
    // existing DownloaderV2 state map; no queue/download behavior is changed here.
    val runningDownloadCount by remember {
        derivedStateOf {
            activeDownloads.count { (_, state) ->
                state.downloadState is Task.DownloadState.Running ||
                    state.downloadState is Task.DownloadState.FetchingInfo
            }
        }
    }
    val queuedDownloadCount by remember {
        derivedStateOf {
            activeDownloads.count { (_, state) ->
                state.downloadState == Task.DownloadState.Idle ||
                    state.downloadState == Task.DownloadState.ReadyWithInfo
            }
        }
    }
    val pausedDownloadCount by remember {
        derivedStateOf {
            activeDownloads.count { (_, state) -> state.downloadState is Task.DownloadState.Paused }
        }
    }
    val queuedTaskIds =
        activeDownloads
            .filter { (_, state) ->
                state.downloadState == Task.DownloadState.Idle ||
                    state.downloadState == Task.DownloadState.ReadyWithInfo
            }
            .map { (task, _) -> task.id }

    // The Home preview follows the newest real DownloaderV2 task, regardless of queue priority.
    // It is only a shortcut to the shared Download Center, not a second download-state store.
    val latestDownloadPreview = activeDownloads.maxByOrNull { (task, _) -> task.timeCreated }
    val clearableDownloadCount = activeDownloads.count { (_, state) ->
        state.downloadState !is Task.DownloadState.Completed
    }

    // Gallery DL uses its own persistent queue/history. Refresh these light-weight counters when
    // Home resumes so the Gallery input gets the same compact dashboard treatment as yt-dlp.
    val galleryQueue = remember(lifecycleRefreshTrigger) { GalleryDlStore.loadQueue(context) }
    val galleryHistory = remember(lifecycleRefreshTrigger) { GalleryDlStore.loadHistory(context) }
    val galleryPendingCount = galleryQueue.count { it.state == "pending" }
    val galleryFailedCount = galleryQueue.count { it.state == "failed" }
    val galleryDoneCount = galleryHistory.count { it.success }
    val galleryFileCount = galleryHistory.filter { it.success }.sumOf { it.fileCount }

    // Prune Completed tasks from the in-memory taskStateMap as soon as their DB row is confirmed
    // present. taskStateMap lives inside the process-scoped DownloaderV2 singleton, so a
    // Completed task otherwise lingers there FOREVER (it's only ever removed via the Active
    // Downloads card's own delete button). If left unpruned and the user later deletes/hides
    // that same item from History or Recent Downloads, the DB row disappears but the stale
    // Completed task does not — so it silently satisfies the "not yet synced to DB" condition
    // in activeDownloads below and gets wrongly resurrected as a ghost card. This only became
    // visible after a fresh process start because enqueueFromBackup() never restores Completed
    // tasks, masking the leak on cold boot. Pruning here, right when we know the DB has taken
    // over as source of truth, closes that gap.
    // Checked against the FULL visible download list (not just the last-5 window used for the
    // Recent Downloads cards) so a task that ages out of the top 5 still gets pruned instead of
    // resurfacing indefinitely.
    val allVisibleIdentifiers = remember(recentDownloads) {
        recentDownloads.flatMap { download ->
            listOf(
                download.videoUrl,
                download.videoPath,
                "${download.videoUrl}|${download.videoPath}"
            )
        }.toSet()
    }
    LaunchedEffect(allVisibleIdentifiers) {
        taskStateMap.entries
            .filter { (task, state) ->
                val downloadState = state.downloadState
                downloadState is Task.DownloadState.Completed &&
                    (allVisibleIdentifiers.contains(task.url) ||
                        allVisibleIdentifiers.contains(downloadState.filePath) ||
                        allVisibleIdentifiers.contains("${task.url}|${downloadState.filePath}"))
            }
            .map { it.key }
            .forEach { task -> downloader.remove(task) }
    }

    // Hoisted state for the Spotify-style swipeable download-details sheet: holds the index
    // (within recentFiveDownloadsFiltered) of the card whose details are being viewed, or null
    // when the sheet is closed. Kept as an index (not the item itself) so left/right swipes
    // inside the sheet can move to adjacent list entries.
    var detailsDialogIndex by remember { mutableStateOf<Int?>(null) }
    
    // Handle back press to show exit confirmation
    BackHandler {
        showExitDialog = true
    }
    
    // Notification Permission Dialog
    if (showNotificationPermissionDialog) {
        AlertDialog(
            onDismissRequest = { 
                showNotificationPermissionDialog = false
                if (shouldPromptBatteryDialog()) {
                    showBatteryOptimizationDialog = true
                }
            },
            icon = { 
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { 
                Text(
                    text = stringResource(R.string.notification_permission_required),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { 
                Text(
                    text = stringResource(R.string.notification_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationPermissionDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            // Open notification settings directly
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            notificationSettingsLauncher.launch(intent)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.grant_permission),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showNotificationPermissionDialog = false
                        if (shouldPromptBatteryDialog()) {
                            showBatteryOptimizationDialog = true
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        )
    }
    
    // Battery Optimization Dialog — no dismissal state is persisted, so this simply hides for
    // the current screen visit. It will show again on the next app open/resume as long as
    // battery optimization is still not disabled (see shouldPromptBatteryDialog above).
    if (showBatteryOptimizationDialog) {
        AlertDialog(
            onDismissRequest = {
                showBatteryOptimizationDialog = false
            },
            icon = { 
                Icon(
                    imageVector = Icons.Outlined.BatteryChargingFull,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { 
                Text(
                    text = stringResource(R.string.battery_configuration),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { 
                Column {
                    Text(
                        text = stringResource(R.string.battery_configuration_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val batteryDescResId = remember {
                        BatteryUtil.getBatterySettingsDescResId(BatteryUtil.getManufacturer())
                    }
                    Text(
                        text = stringResource(batteryDescResId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatteryOptimizationDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            val intent = BatteryUtil.buildBatterySettingsIntent(context)
                            batteryOptimizationLauncher.launch(intent)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.open_settings),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBatteryOptimizationDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        )
    }

    // Exit confirmation dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            icon = { Icon(Icons.Outlined.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
            title = { Text(stringResource(R.string.exit_app_title)) },
            text = { Text(stringResource(R.string.exit_app_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        activity?.finish()
                    }
                ) {
                    Text(stringResource(R.string.exit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = stringResource(R.string.home),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onMenuOpen) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Menu",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Kirin Search",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    IconButton(onClick = onNavigateToSupport) {
                        Icon(
                            imageVector = Icons.Outlined.AttachMoney,
                            contentDescription = "Support Developer",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    val downloadCenterBadgeCount =
                        runningDownloadCount + queuedDownloadCount + pausedDownloadCount + galleryPendingCount
                    Box {
                        IconButton(onClick = onNavigateToDownloads) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = "Download Center",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (downloadCenterBadgeCount > 0) {
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd).size(18.dp),
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (downloadCenterBadgeCount > 99) "99+" else downloadCenterBadgeCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onError,
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                    // KirinDL branding
            item {
                val titleBackground = MaterialTheme.colorScheme.background
                val titleAccentBase = MaterialTheme.colorScheme.tertiary
                val titleAccent = remember(titleAccentBase, titleBackground) {
                    readableBrandAccentColor(
                        accent = titleAccentBase,
                        background = titleBackground,
                    )
                }
                val titleStyle = MaterialTheme.typography.headlineLarge

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Kirin",
                            style = titleStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "DL",
                            style = titleStyle,
                            fontWeight = FontWeight.Bold,
                            color = titleAccent,
                        )
                    }
                }
            }

            // Show the available Stable/Pre-release build detected by the shared updater.
            item {
                KirinDLHomeUpdateAlert(onOpenUpdate = onOpenAppUpdate)
            }

            // Quick-access row for the 5 More Tools — icon-only, no labels/section header per
            // design intent, so it reads as a native strip of shortcuts rather than a separate
            // "section" bolted onto the home screen.
            if (showQuickTools) {
                item {
                    QuickToolsRow(
                        onThumbnailDownload = onNavigateToThumbnailDownload,
                        onVideoInfoDownload = onNavigateToVideoInfoDownload,
                        onCommentDownload = onNavigateToCommentDownload,
                        onBatchUrlImport = onNavigateToBatchUrlImport,
                        onGalleryDl = onNavigateToGalleryDl,
                    )
                }
            }

            // Keep Quick Profile above the media divider so profile choice happens before
            // entering the yt-dlp URL. The divider now cleanly starts the Media input block.
            item {
                SmartProfileQuickPicker(
                    selected = smartProfile,
                    onSelect = { selected ->
                        if (SmartDownloadProfiles.apply(selected)) {
                            smartProfile = selected
                            smartProfileRevision++
                        }
                    },
                )
            }
            item {
                HomeInputDivider("Media / yt-dlp")
            }
            if (urlText.isNotBlank() && activeSite != SiteProfileManager.generic) {
                item {
                    SiteProfileMemoryRow(
                        site = activeSite,
                        selectedProfile = smartProfile,
                        rememberedProfile = rememberedSiteProfile,
                        onSave = {
                            SiteProfileManager.remember(urlText, smartProfile)
                            siteProfileRevision++
                        },
                        onClear = {
                            SiteProfileManager.clear(urlText)
                            siteProfileRevision++
                        },
                    )
                }
            }
            item {
                URLInputField(
                    value = urlText,
                    // Keep native Android editing intact. Paste/Autofill is allowed to place raw
                    // clipboard text here; the resolver runs only when the user submits it.
                    onValueChange = {
                        urlText = it
                        if (it.isNotBlank()) clipboardUrlSuggestion = null
                    },
                    onDownloadClick = {
                        val resolvedUrl = resolveFirstUrlFromInput(urlText)
                        when {
                            resolvedUrl != null -> {
                                view.slightHapticFeedback()
                                when {
                                    InstagramMediaRouting.isInstagramUrl(resolvedUrl) -> {
                                        socialPreviewRequest = HomePreviewRequest(
                                            platform = HomePreviewPlatform.INSTAGRAM,
                                            url = resolvedUrl,
                                        )
                                        keyboardController?.hide()
                                    }

                                    TikTokMediaRouting.isTikTokUrl(resolvedUrl) -> {
                                        socialPreviewRequest = HomePreviewRequest(
                                            platform = HomePreviewPlatform.TIKTOK,
                                            url = resolvedUrl,
                                        )
                                        keyboardController?.hide()
                                    }

                                    isTwitchUrl(resolvedUrl) -> {
                                        socialPreviewRequest = HomePreviewRequest(
                                            platform = HomePreviewPlatform.TWITCH,
                                            url = resolvedUrl,
                                        )
                                        keyboardController?.hide()
                                    }

                                    isTwitterUrl(resolvedUrl) -> {
                                        socialPreviewRequest = HomePreviewRequest(
                                            platform = HomePreviewPlatform.TWITTER,
                                            url = resolvedUrl,
                                        )
                                        keyboardController?.hide()
                                    }

                                    else -> {
                                        // Other links keep the normal yt-dlp flow.
                                        dialogViewModel.postAction(Action.ShowSheet(listOf(resolvedUrl)))
                                        urlText = ""
                                        keyboardController?.hide()
                                    }
                                }
                            }
                            urlText.isBlank() -> context.makeToast(R.string.url_empty)
                            else -> context.makeToast("Could not detect a valid URL")
                        }
                    },
                    onPasteClick = {
                        val clipText = clipboardManager.getText()?.text.orEmpty()
                        val resolvedUrl = resolveFirstUrlFromInput(clipText)
                        if (resolvedUrl != null) {
                            urlText = resolvedUrl
                            clipboardUrlSuggestion = null
                            context.makeToast(R.string.paste_msg)
                        } else {
                            context.makeToast(R.string.paste_fail_msg)
                        }
                    },
                    onClearClick = { urlText = "" },
                    animatePlaceholder = animateUrlHints,
                )
            }
            clipboardUrlSuggestion?.takeIf { urlText.isBlank() }?.let { suggestedUrl ->
                item(key = "home_clipboard_url_suggestion") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Link detected in clipboard", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(suggestedUrl, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(
                                onClick = {
                                    urlText = suggestedUrl
                                    clipboardUrlSuggestion = null
                                }
                            ) { Text("Paste") }
                            IconButton(onClick = { clipboardUrlSuggestion = null }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Dismiss clipboard suggestion")
                            }
                        }
                    }
                }
            }
            if (showHomeActivity) {
                item {
                    HomeInputLabel("Download Center")
                }
                item {
                    DownloadActivityStrip(
                        activeCount = runningDownloadCount,
                        queuedCount = queuedDownloadCount,
                        pausedCount = pausedDownloadCount,
                        completedCount = recentDownloads.size,
                        compact = compactHomeActivity,
                        onClick = onNavigateToDownloads,
                    )
                }
                latestDownloadPreview?.let { (task, state) ->
                    item(key = "home_download_preview_" + task.id) {
                        HomeDownloadPreviewCard(
                            task = task,
                            state = state,
                            onClick = onNavigateToDownloads,
                            clearableDownloadCount = clearableDownloadCount,
                            onClearAll = {
                                val tasksToClear = activeDownloads.filter { (_, taskState) ->
                                    taskState.downloadState !is Task.DownloadState.Completed
                                }
                                tasksToClear.forEach { (downloadTask, _) ->
                                    // cancel() is safe for queued, paused and running tasks; it is
                                    // a no-op for terminal Error/Canceled states. Remove only
                                    // after asking the downloader to stop any active work.
                                    downloader.cancel(downloadTask)
                                    downloader.remove(downloadTask)
                                }
                                context.makeToast("Cleared ${tasksToClear.size} download tasks; downloaded files were kept")
                            },
                        )
                    }
                }
            }

            // Bottom spacing
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

//            // Dynamic copyright footer — reads the device's current year using API-24-compatible Calendar.
//            item {
//                Text(
//                    text = "© Lanzkila • ${Calendar.getInstance().get(Calendar.YEAR)}",
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(top = 8.dp, bottom = 8.dp),
//                    style = MaterialTheme.typography.labelMedium,
//                    color = MaterialTheme.colorScheme.onSurfaceVariant,
//                    textAlign = TextAlign.Center,
//                )
//            }
        }
    }

    if (socialPreviewRequest != null) {
        val previewRequest = socialPreviewRequest
        val previewUrl = previewRequest?.url.orEmpty()
        val preview = socialPreviewData

        SocialMediaPreviewDialog(
            platformTitle = previewRequest?.platform?.title ?: "Media Preview",
            platformKey = previewRequest?.platform?.name.orEmpty(),
            sourceUrl = previewUrl,
            preview = preview,
            isLoading = socialPreviewLoading,
            onDismiss = {
                socialPreviewRequest = null
                socialPreviewData = null
            },
            onDownload = {
                val selectedPreview = socialPreviewData
                val selectedRequest = socialPreviewRequest
                val selectedUrl = selectedRequest?.url
                if (selectedPreview != null && !selectedUrl.isNullOrBlank()) {
                    socialPreviewRequest = null
                    socialPreviewData = null
                    urlText = ""
                    keyboardController?.hide()

                    when (selectedPreview.downloadEngine) {
                        HomePreviewEngine.YTDLP -> {
                            dialogViewModel.postAction(Action.ShowSheet(listOf(selectedUrl)))
                        }
                        HomePreviewEngine.GALLERY_DL -> {
                            GalleryDlBehaviorPreference.setPendingHomeUrl(selectedUrl)
                            onNavigateToGalleryDl()
                        }
                    }
                }
            },
        )
    }

    // Download Dialog
    var preferences by remember {
        mutableStateOf(DownloadUtil.DownloadPreferences.createFromPreferences())
    }
    LaunchedEffect(smartProfileRevision) {
        preferences = DownloadUtil.DownloadPreferences.createFromPreferences()
    }
    val sheetValue by dialogViewModel.sheetValueFlow.collectAsStateWithLifecycle()
    val dialogState by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()
    val selectionState = dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle().value
    
    var showDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    LaunchedEffect(sheetValue) {
        if (sheetValue == DownloadDialogViewModel.SheetValue.Expanded) {
            // Rebuild the popup snapshot every time it opens so Preset/Custom never reuse
            // stale cookies, format, subtitle or other download preferences from the last sheet.
            preferences = DownloadUtil.DownloadPreferences.createFromPreferences()
            showDialog = true
        } else {
            launch { sheetState.hide() }.invokeOnCompletion { showDialog = false }
        }
    }
    
    if (showDialog) {
        DownloadDialog(
            state = dialogState,
            sheetState = sheetState,
            config = Config(),
            preferences = preferences,
            onPreferencesUpdate = { preferences = it },
            onOpenInBrowser = { dialogViewModel.openInBrowser(it) },
            onActionPost = { dialogViewModel.postAction(it) },
        )
    }
    

    if (browserUrl.isNotBlank()) {
        Dialog(
            onDismissRequest = { dialogViewModel.consumeBrowserUrl() },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                SharedLinkBrowserPage(
                    url = browserUrl,
                    onClose = { dialogViewModel.consumeBrowserUrl() },
                )
            }
        }
    }

    when (selectionState) {
        is DownloadDialogViewModel.SelectionState.FormatSelection ->
            FormatPage(
                state = selectionState,
                onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
            )
        
        is DownloadDialogViewModel.SelectionState.PlaylistSelection -> {
            PlaylistSelectionPage(
                state = selectionState,
                onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
            )
        }
        
        DownloadDialogViewModel.SelectionState.Idle -> {}
    }
}

@Composable
private fun HomeInputLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun SmartProfileQuickPicker(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Quick profile",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        SmartDownloadProfiles.label(selected),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SmartDownloadProfiles.builtIns.forEach { profile ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(profile.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                profile.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(profile.id)
                    },
                )
            }
            listOf(
                SmartDownloadProfiles.CUSTOM_1 to "Custom Slot 1",
                SmartDownloadProfiles.CUSTOM_2 to "Custom Slot 2",
                SmartDownloadProfiles.CUSTOM_3 to "Custom Slot 3",
            ).forEach { (id, label) ->
                if (SmartDownloadProfiles.customSlotSaved(id)) {
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            expanded = false
                            onSelect(id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteProfileMemoryRow(
    site: SiteProfileManager.Site,
    selectedProfile: Int,
    rememberedProfile: Int?,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    site.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    rememberedProfile?.let {
                        "Remembered • ${SmartDownloadProfiles.label(it)}"
                    } ?: "No site profile saved",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (rememberedProfile != selectedProfile) {
                    TextButton(onClick = onSave) { Text("Remember") }
                } else {
                    Text(
                        "Active",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                if (rememberedProfile != null) {
                    TextButton(onClick = onClear) { Text("Clear") }
                }
            }
        }
    }
}

@Composable
private fun HomeInputDivider(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun GalleryActivityStrip(
    pendingCount: Int,
    failedCount: Int,
    completedCount: Int,
    fileCount: Int,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActivityMetric("Pending", pendingCount, Modifier.weight(1f))
            ActivityMetric("Failed", failedCount, Modifier.weight(1f))
            ActivityMetric("Done", completedCount, Modifier.weight(1f))
            ActivityMetric("Files", fileCount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DownloadActivityStrip(
    activeCount: Int,
    queuedCount: Int,
    pausedCount: Int,
    completedCount: Int,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActivityMetric("Active", activeCount, Modifier.weight(1f))
            ActivityMetric("Queue", queuedCount, Modifier.weight(1f))
            ActivityMetric("Paused", pausedCount, Modifier.weight(1f))
            ActivityMetric("Done", completedCount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ActivityMetric(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun URLInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onDownloadClick: () -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String? = null,
    onClearClick: (() -> Unit)? = null,
    animatePlaceholder: Boolean = true,
) {
    val isDarkTheme = LocalDarkTheme.current.isDarkTheme()
    val isGradientDark = LocalGradientDarkMode.current
    val defaultPlaceholder = stringResource(R.string.enter_url_to_download)
    val fullPlaceholder = placeholderText ?: defaultPlaceholder

    // Optional typewriter + gradient hint. KirinDL Extras can disable it for a quieter Home.
    var displayedLength by remember(fullPlaceholder, animatePlaceholder) {
        mutableStateOf(if (animatePlaceholder) 0 else fullPlaceholder.length)
    }

    LaunchedEffect(fullPlaceholder, animatePlaceholder) {
        if (!animatePlaceholder) {
            displayedLength = fullPlaceholder.length
            return@LaunchedEffect
        }
        displayedLength = 0
        for (i in 1..fullPlaceholder.length) {
            delay(50L)
            displayedLength = i
        }
    }

    val gradientShift =
        if (animatePlaceholder) {
            val infiniteTransition = rememberInfiniteTransition(label = "placeholderGradient")
            val shift by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "placeholderShift"
            )
            shift
        } else {
            0f
        }

    val gradientColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.primary,
    )

    val gradientBrush = Brush.linearGradient(
        colors = gradientColors,
        start = Offset(gradientShift, 0f),
        end = Offset(gradientShift + 400f, 0f),
        tileMode = TileMode.Mirror
    )
    
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            // Keep paste available from the dedicated button / keyboard while suppressing the
            // buggy floating Android Paste/Autofill toolbar on this media URL field.
            .filterTextContextMenuComponents { false },
        placeholder = {
            if (animatePlaceholder) {
                Text(
                    text = fullPlaceholder.take(displayedLength),
                    style = MaterialTheme.typography.bodyLarge.merge(TextStyle(brush = gradientBrush)),
                )
            } else {
                Text(
                    text = fullPlaceholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(32.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDownloadClick() }),
        trailingIcon = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (value.isEmpty()) {
                    IconButton(onClick = onPasteClick) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = "Paste",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (onClearClick != null) {
                    IconButton(onClick = onClearClick) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Clear URL",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                
                FilledIconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier
                        .size(48.dp)
                        .padding(end = 4.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isGradientDark && isDarkTheme) {
                            GradientDarkColors.GradientPrimaryStart
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = stringResource(R.string.download),
                        tint = Color.White
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (isGradientDark && isDarkTheme) {
                GradientDarkColors.GradientPrimaryStart
            } else {
                MaterialTheme.colorScheme.primary
            },
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
fun RecentDownloadCard(
    downloadInfo: DownloadedVideoInfo,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onShowDetails: () -> Unit,
    onDelete: () -> Unit,
    onHide: () -> Unit = {},
    refreshKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalDarkTheme.current.isDarkTheme()
    val isGradientDark = LocalGradientDarkMode.current
    var showMenu by remember { mutableStateOf(false) }
    // Use produceState so fileExists is re-checked on every recomposition trigger (refreshKey
    // changes on ON_RESUME), and also whenever the video path itself changes.
    val fileExists by produceState(initialValue = java.io.File(downloadInfo.videoPath).exists(), key1 = downloadInfo.videoPath, key2 = refreshKey) {
        value = java.io.File(downloadInfo.videoPath).exists()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (fileExists) 1f else 0.55f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGradientDark && isDarkTheme) {
                GradientDarkColors.SurfaceVariant
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            AsyncImage(
                model = downloadInfo.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop
            )
            
            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = downloadInfo.videoTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (fileExists) {
                        Text(
                            text = stringResource(R.string.completed),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isGradientDark && isDarkTheme) {
                                Color(0xFF4ADE80)
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "100%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = stringResource(R.string.file_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            // More button with dropdown menu
            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.details)) },
                        onClick = {
                            onShowDetails()
                            showMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.share)) },
                        onClick = {
                            onShare()
                            showMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_link)) },
                        onClick = {
                            onCopyLink()
                            showMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.hide)) },
                        onClick = {
                            onHide()
                            showMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete)) },
                        onClick = {
                            onDelete()
                            showMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveDownloadCard(
    task: Task,
    state: Task.State,
    showTransferDetails: Boolean = true,
    onAction: (UiAction) -> Unit,
    modifier: Modifier = Modifier,
    queuePosition: Int? = null,
) {
    val isDarkTheme = LocalDarkTheme.current.isDarkTheme()
    val isGradientDark = LocalGradientDarkMode.current
    var showMenu by remember { mutableStateOf(false) }
    
    val downloadState = state.downloadState
    val progress = when (downloadState) {
        is Task.DownloadState.Running -> downloadState.progress
        is Task.DownloadState.Paused -> downloadState.progress ?: -1f
        is Task.DownloadState.Canceled -> downloadState.progress ?: -1f
        else -> 0f
    }
    
    val statusText = when (downloadState) {
        is Task.DownloadState.Running ->
            if (progress >= 0) stringResource(R.string.status_downloading) + " ${(progress * 100).toInt()}%"
            else stringResource(R.string.status_downloading)
        is Task.DownloadState.Paused ->
            if (progress >= 0) stringResource(R.string.status_paused) + " ${(progress * 100).toInt()}%"
            else stringResource(R.string.status_paused)
        is Task.DownloadState.Canceled -> stringResource(R.string.status_canceled)
        is Task.DownloadState.Error -> stringResource(R.string.download_error)
        is Task.DownloadState.Completed -> stringResource(R.string.completed) + " 100%"
        is Task.DownloadState.FetchingInfo -> stringResource(R.string.fetching_info)
        Task.DownloadState.Idle,
        Task.DownloadState.ReadyWithInfo -> stringResource(R.string.queue_status)
        else -> ""
    }

    val statusColor = when (downloadState) {
        is Task.DownloadState.Running -> if (isGradientDark && isDarkTheme) {
            GradientDarkColors.GradientPrimaryStart
        } else {
            MaterialTheme.colorScheme.primary
        }
        is Task.DownloadState.Paused -> Color(0xFFFBBF24)
        is Task.DownloadState.Canceled -> Color(0xFFEF4444)
        is Task.DownloadState.Error -> Color(0xFFEF4444)
        is Task.DownloadState.Completed -> Color(0xFF4ADE80)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Parse speed and ETA from yt-dlp progressText.
    // Example line: "45.3% of 10.00MiB at 2.50MiB/s ETA 00:03"
    val speedEtaText: String? = null
    /*
    if (downloadState is Task.DownloadState.Running && progressText.isNotEmpty()) {
        val speed = Regex("""at\s+([\d.]+\s*\S+/s)""").find(progressText)?.groupValues?.get(1)
        val eta = Regex("""ETA\s+(\d+:\d+)""").find(progressText)?.groupValues?.get(1)
        when {
            speed != null && eta != null -> "$speed  •  ETA $eta"
            speed != null -> speed
            eta != null -> "ETA $eta"
            else -> null
        }
    } else null
    */
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGradientDark && isDarkTheme) {
                GradientDarkColors.SurfaceVariant
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                state.videoInfo?.thumbnail?.let { thumbnailUrl ->
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop
                    )
                } ?: Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                // Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = state.viewState.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                            fontWeight = FontWeight.Medium
                        )
                        
                        // Show Queue badge for Idle or ReadyWithInfo tasks
                        if (downloadState is Task.DownloadState.Idle || downloadState is Task.DownloadState.ReadyWithInfo) {
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isGradientDark && isDarkTheme) {
                                    GradientDarkColors.GradientSecondaryStart.copy(alpha = 0.3f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                val queueLabel = stringResource(R.string.queue_status)
                                Text(
                                    text = queuePosition?.let { "$queueLabel #$it" } ?: queueLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGradientDark && isDarkTheme) {
                                        GradientDarkColors.GradientSecondaryEnd
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Speed + ETA line — only shown during active download
                    if (showTransferDetails && speedEtaText != null) {
                        Text(
                            text = speedEtaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                }
                
                // Pause/Resume action button
                if (downloadState is Task.DownloadState.Running) {
                    IconButton(
                        onClick = { onAction(UiAction.Pause) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Pause,
                            contentDescription = stringResource(R.string.pause),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                if (downloadState is Task.DownloadState.Paused) {
                    IconButton(
                        onClick = { onAction(UiAction.Resume) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.resume),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                // More button with dropdown menu
                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        val downloadState = state.downloadState
                        
                        // Pause option for running downloads
                        if (downloadState is Task.DownloadState.Running) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.pause)) },
                                onClick = {
                                    onAction(UiAction.Pause)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Pause,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                        
                        // Resume option for paused downloads
                        if (downloadState is Task.DownloadState.Paused) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.resume)) },
                                onClick = {
                                    onAction(UiAction.Resume)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                        
                        // Retry option for canceled or failed downloads
                        if (downloadState is Task.DownloadState.Canceled || downloadState is Task.DownloadState.Error) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.retry)) },
                                onClick = {
                                    onAction(UiAction.Retry)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                        
                        // Cancel option for running/fetching/paused/queued downloads.
                        // Idle and ReadyWithInfo are queued states — DownloaderV2.cancelImpl()
                        // handles them correctly but the UI must expose the action.
                        if (downloadState is Task.DownloadState.Running ||
                            downloadState is Task.DownloadState.FetchingInfo ||
                            downloadState is Task.DownloadState.Paused ||
                            downloadState == Task.DownloadState.Idle ||
                            downloadState == Task.DownloadState.ReadyWithInfo) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cancel)) },
                                onClick = {
                                    onAction(UiAction.Cancel)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Cancel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            )
                        }
                        
                        // Copy link option
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.copy_link)) },
                            onClick = {
                                onAction(UiAction.CopyVideoURL)
                                showMenu = false
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        )
                        
                        // Details option (only for completed downloads)
                        if (downloadState is Task.DownloadState.Completed) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.details)) },
                                onClick = {
                                    onAction(UiAction.ShowDetails)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            )
                        }
                        
                        // Delete option
                        if (downloadState is Task.DownloadState.Completed || downloadState is Task.DownloadState.Error || downloadState is Task.DownloadState.Canceled) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete)) },
                                onClick = {
                                    onAction(UiAction.Delete)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            )
                        }
                    }
                }
            }
            
            // Progress bar for active and paused downloads
            if (downloadState is Task.DownloadState.Running || downloadState is Task.DownloadState.Paused) {
                val barColor = when (downloadState) {
                    is Task.DownloadState.Paused -> Color(0xFFFBBF24)
                    else -> if (isGradientDark && isDarkTheme) GradientDarkColors.GradientPrimaryStart
                            else MaterialTheme.colorScheme.primary
                }
                if (progress >= 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDetailsDialog(
    task: Task,
    state: Task.State,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showFilePathDialog by remember { mutableStateOf(false) }
    
    BackHandler {
        onDismiss()
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // Header with gradient background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.download_details),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = state.viewState.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            
            // Thumbnail Card
            state.videoInfo?.thumbnail?.let { thumbnailUrl ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            
            // Media Information Section
            Text(
                text = stringResource(R.string.media_info),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.primary
            )
            
            // Grid Layout for Details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: File Format and File Size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.viewState.videoFormats?.firstOrNull()?.ext?.let { ext ->
                        if (ext.isNotBlank()) {
                            DetailCard(
                                icon = Icons.Outlined.VideoFile,
                                label = stringResource(R.string.file_format),
                                value = ext.uppercase(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    
                    val fileSize = state.viewState.fileSizeApprox
                    if (fileSize > 0) {
                        DetailCard(
                            icon = Icons.Outlined.Storage,
                            label = stringResource(R.string.file_size),
                            value = fileSize.toFileSizeText(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                // Row 2: Creator and Platform
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.viewState.uploader.isNotBlank()) {
                        DetailCard(
                            icon = Icons.Outlined.Person,
                            label = stringResource(R.string.video_creator_label),
                            value = state.viewState.uploader,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    if (state.viewState.extractorKey.isNotBlank()) {
                        DetailCard(
                            icon = Icons.Outlined.Language,
                            label = stringResource(R.string.platform),
                            value = state.viewState.extractorKey,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                // Row 3: File Path and Download Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.downloadState is Task.DownloadState.Completed) {
                        state.downloadState.filePath?.let { path ->
                            DetailCard(
                                icon = Icons.Outlined.Folder,
                                label = stringResource(R.string.file_path),
                                value = path,
                                modifier = Modifier.weight(1f),
                                onClick = { showFilePathDialog = true }
                            )
                        }
                    }
                    
                    DetailCard(
                        icon = Icons.Outlined.CalendarToday,
                        label = stringResource(R.string.download_date),
                        value = java.text.SimpleDateFormat("MMM dd, yyyy", LocalLocale.current.platformLocale)
                            .format(java.util.Date(task.timeCreated)),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Source URL Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            clipboardManager.setText(AnnotatedString(state.viewState.url))
                            context.makeToast(R.string.link_copied)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.source_url),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                text = state.viewState.url,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // File Path Dialog
    if (showFilePathDialog && state.downloadState is Task.DownloadState.Completed) {
        state.downloadState.filePath?.let { path ->
            AlertDialog(
                onDismissRequest = { showFilePathDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.file_path),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    SelectionContainer {
                        Text(
                            text = path,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFilePathDialog = false }) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            )
        }
    }
}

/**
 * Spotify-style swipeable download-details sheet. Wraps a [HorizontalPager] over
 * [downloadInfoList] so the user can swipe left/right to move between the details of
 * adjacent recent-download cards without closing and reopening the sheet. When the list
 * has only one item, the pager still mounts but swiping is disabled (no-op, no crash).
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RecentDownloadDetailsDialog(
    downloadInfoList: List<DownloadedVideoInfo>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeInitialIndex = initialIndex.coerceIn(0, (downloadInfoList.size - 1).coerceAtLeast(0))
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = safeInitialIndex
    ) { downloadInfoList.size }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current

    // BUG FIX — continuous up/down flicker after releasing a swipe-up gesture:
    //
    // The sheet's own drag-to-expand/dismiss gesture and each page's inner verticalScroll
    // both live on the same vertical axis. Once a swipe-up reaches the top/bottom of the
    // scrollable content, any velocity/delta the inner scroll can't consume is normally
    // handed UP to the ModalBottomSheet's drag handler (that's how nested scroll works by
    // default: children consume first, parents get the "pre" pass and any leftovers).
    // Because the sheet height is a fixed 85% of the screen, its resting/expanded anchor sits
    // very close to the content's natural bounds on most devices — so that tiny leftover
    // delta/velocity is just enough to nudge the sheet, which nudges the scroll state back,
    // which nudges the sheet again... an unstable feedback loop that never settles. That is
    // the repeating up/down flicker: it does not stop on its own once triggered by a
    // swipe-and-release.
    //
    // Fix: swallow all scroll deltas AND fling velocity in a NestedScrollConnection placed
    // between the pager/content and the ModalBottomSheet, so nothing above this point ever
    // sees "leftover" scroll to react to. The sheet still drags normally from its own drag
    // handle / empty areas — this only isolates the content's internal scrolling.
    val swallowNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = available

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                available
        }
    }

    BackHandler {
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(swallowNestedScroll),
        ) {
            // Page indicator dots — only shown when there's more than one item to swipe between.
            if (downloadInfoList.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(downloadInfoList.size) { dotIndex ->
                        val isSelected = dotIndex == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (isSelected) 8.dp else 6.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                        )
                    }
                }
            }

            // IMPORTANT: use a FIXED height here (not heightIn(max=...)). Each page's intrinsic
            // content height differs (some items have extra detail rows, longer URLs, etc.).
            // With only a max-height constraint, HorizontalPager re-measures its own height to
            // match whichever page is being settled on during a drag, and that continuous
            // height renegotiation while the inner verticalScroll is also tracking its own
            // bounds is what produced the up/down flicker when scrolling a page to its end.
            // Giving every page the exact same fixed height removes that feedback loop entirely.
            val pagerHeight = (configuration.screenHeightDp * 0.85f).dp
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerHeight),
                // Disable swipe gestures entirely when there's nothing to swipe to — keeps a
                // single-item list on its one and only details page with no dead gesture area.
                userScrollEnabled = downloadInfoList.size > 1,
            ) { page ->
                RecentDownloadDetailsContent(
                    downloadInfo = downloadInfoList[page],
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun RecentDownloadDetailsContent(
    downloadInfo: DownloadedVideoInfo,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showFilePathDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
            // Header with gradient background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.download_details),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = downloadInfo.videoTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            
            // Thumbnail Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                AsyncImage(
                    model = downloadInfo.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Crop
                )
            }
            
            // Media Information Section
            Text(
                text = stringResource(R.string.media_info),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.primary
            )
            
            // Grid Layout for Details
            val file = java.io.File(downloadInfo.videoPath)
            val fileExtension = downloadInfo.videoPath.substringAfterLast(".", "")
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: File Format and File Size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (fileExtension.isNotEmpty()) {
                        DetailCard(
                            icon = Icons.Outlined.VideoFile,
                            label = stringResource(R.string.file_format),
                            value = fileExtension.uppercase(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    if (file.exists()) {
                        val fileSize = file.length()
                        DetailCard(
                            icon = Icons.Outlined.Storage,
                            label = stringResource(R.string.file_size),
                            value = fileSize.toFileSizeText(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                // Row 2: Resolution and Platform
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Extract resolution from video file
                    val resolution = remember(downloadInfo.videoPath) {
                        try {
                            if (file.exists()) {
                                val retriever = android.media.MediaMetadataRetriever()
                                retriever.setDataSource(downloadInfo.videoPath)
                                val width = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                                val height = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                                retriever.release()
                                
                                if (width != null && height != null) {
                                    "${width}x${height}"
                                } else {
                                    "N/A"
                                }
                            } else {
                                "N/A"
                            }
                        } catch (e: Exception) {
                            "N/A"
                        }
                    }
                    
                    if (resolution != "N/A") {
                        DetailCard(
                            icon = Icons.Outlined.HighQuality,
                            label = stringResource(R.string.resolution),
                            value = resolution,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    DetailCard(
                        icon = Icons.Outlined.Language,
                        label = stringResource(R.string.platform),
                        value = downloadInfo.extractor,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Row 3: File Path and Download Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailCard(
                        icon = Icons.Outlined.Folder,
                        label = stringResource(R.string.file_path),
                        value = downloadInfo.videoPath,
                        modifier = Modifier.weight(1f),
                        onClick = { showFilePathDialog = true }
                    )
                    
                    val downloadDate = if (file.exists()) {
                        java.text.SimpleDateFormat("MMM dd, yyyy", LocalLocale.current.platformLocale)
                            .format(java.util.Date(file.lastModified()))
                    } else {
                        "N/A"
                    }
                    DetailCard(
                        icon = Icons.Outlined.CalendarToday,
                        label = stringResource(R.string.download_date),
                        value = downloadDate,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: Download Time and Average Speed
                if (downloadInfo.downloadTimeMillis > 0L || downloadInfo.averageSpeedBytesPerSec > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (downloadInfo.downloadTimeMillis > 0L) {
                            DetailCard(
                                icon = Icons.Outlined.Timer,
                                label = stringResource(R.string.download_time),
                                value = formatDownloadTime(downloadInfo.downloadTimeMillis),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (downloadInfo.averageSpeedBytesPerSec > 0L) {
                            DetailCard(
                                icon = Icons.Outlined.Speed,
                                label = stringResource(R.string.average_speed),
                                value = formatAverageSpeed(downloadInfo.averageSpeedBytesPerSec),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Source URL Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            clipboardManager.setText(AnnotatedString(downloadInfo.videoUrl))
                            context.makeToast(R.string.link_copied)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.source_url),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                text = downloadInfo.videoUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
    }

    // File Path Dialog
    if (showFilePathDialog) {
        AlertDialog(
            onDismissRequest = { showFilePathDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.file_path),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                SelectionContainer {
                    Text(
                        text = downloadInfo.videoPath,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilePathDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }
}

private fun formatDownloadTime(millis: Long): String {
    val totalSeconds = millis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun formatAverageSpeed(bytesPerSec: Long): String {
    val mb = 1024L * 1024L
    val kb = 1024L
    return when {
        bytesPerSec >= mb -> "%.1f MB/s".format(bytesPerSec.toDouble() / mb)
        bytesPerSec >= kb -> "${bytesPerSec / kb} KB/s"
        else -> "$bytesPerSec B/s"
    }
}

@Composable
private fun DetailCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable { onClick() }
            } else Modifier
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Returns a numeric sort priority for a [Task.DownloadState] so that the
 * Recent Downloads list always shows items in the order:
 *
 *   Running                (0)    →  actively downloading NOW
 *   FetchingInfo           (1)    →  actively fetching metadata NOW
 *   ReadyWithInfo          (2)    →  info fetched, waiting for a download slot
 *   Idle                   (3)    →  just queued, nothing started yet
 *   Paused                 (4)    →  user-paused
 *   Canceled               (5)    →  user-canceled
 *   Error                  (6)    →  failed
 *   Completed              (7)    →  transition state before DB flush
 *
 * Lower number = shown closer to the top of the list.
 */
private fun downloadStateSortPriority(state: Task.DownloadState): Int = when (state) {
    is Task.DownloadState.Running       -> 0  // actively downloading right now
    is Task.DownloadState.FetchingInfo  -> 1  // actively fetching metadata right now
    Task.DownloadState.ReadyWithInfo    -> 2  // info fetched, waiting for a download slot — more advanced than Idle
    Task.DownloadState.Idle             -> 3  // just queued, nothing started yet
    is Task.DownloadState.Paused        -> 4  // user-paused
    is Task.DownloadState.Canceled      -> 5  // user-canceled
    is Task.DownloadState.Error         -> 6  // failed
    is Task.DownloadState.Completed     -> 7  // done, transitioning to DB section
}

/**
 * Animated glowing "+" text with continuously cycling gradient colors
 * and a pulsing glow effect that matches the app theme.
 */
@Composable
fun AnimatedGlowingPlus() {
    val infiniteTransition = rememberInfiniteTransition(label = "plusGlow")

    // Animate the gradient offset to make colors flow continuously
    val gradientShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1500f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradientShift"
    )

    // Animate glow intensity (pulsing alpha for the shadow)
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val gradientColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.primary,
    )

    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha * 0.6f)

    val gradientBrush = Brush.linearGradient(
        colors = gradientColors,
        start = Offset(gradientShift, 0f),
        end = Offset(gradientShift + 500f, 500f),
        tileMode = TileMode.Mirror
    )

    Text(
        text = "+",
        style = MaterialTheme.typography.displayMedium.merge(
            TextStyle(
                brush = gradientBrush,
                shadow = Shadow(
                    color = glowColor,
                    offset = Offset.Zero,
                    blurRadius = 16f * glowAlpha
                )
            )
        ),
        fontWeight = FontWeight.Bold
    )
}

/**
 * Quick-access row for the 5 More Tools (Batch URL Import, Thumbnail Download, Video Info
 * Download, Comment Download, Gallery DL), placed between the KirinDL branding and the URL input field.
 *
 * Icon-only by design — no labels/section header — so it reads as a native strip of shortcuts
 * baked into the home screen rather than a bolted-on section. Colors reuse the same
 * primary/secondary/tertiary role-color language already used for icons in the nav drawer and
 * the More Tools page ([ThemedIconColors]), so the row feels like part of the existing UI
 * instead of a new visual style.
 */
private data class QuickTool(
    val icon: ImageVector,
    val labelRes: Int,
    val container: @Composable () -> Color,
    val tint: @Composable () -> Color,
    val onClick: () -> Unit,
)

@Composable
private fun QuickToolsRow(
    onThumbnailDownload: () -> Unit,
    onVideoInfoDownload: () -> Unit,
    onCommentDownload: () -> Unit,
    onBatchUrlImport: () -> Unit,
    onGalleryDl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tools = remember(
        onBatchUrlImport,
        onThumbnailDownload,
        onVideoInfoDownload,
        onCommentDownload,
        onGalleryDl,
    ) {
        listOf(
            QuickTool(
                icon = Icons.Outlined.PlaylistAdd,
                labelRes = R.string.batch_url_import,
                container = { MaterialTheme.colorScheme.primaryContainer },
                tint = { MaterialTheme.colorScheme.onPrimaryContainer },
                onClick = onBatchUrlImport,
            ),
            QuickTool(
                icon = Icons.Outlined.Image,
                labelRes = R.string.thumbnail_download,
                container = { MaterialTheme.colorScheme.secondaryContainer },
                tint = { MaterialTheme.colorScheme.onSecondaryContainer },
                onClick = onThumbnailDownload,
            ),
            QuickTool(
                icon = Icons.Outlined.Description,
                labelRes = R.string.video_info_download,
                container = { MaterialTheme.colorScheme.tertiaryContainer },
                tint = { MaterialTheme.colorScheme.onTertiaryContainer },
                onClick = onVideoInfoDownload,
            ),
            QuickTool(
                icon = Icons.Outlined.Chat,
                labelRes = R.string.comment_download,
                container = { MaterialTheme.colorScheme.primaryContainer },
                tint = { MaterialTheme.colorScheme.onPrimaryContainer },
                onClick = onCommentDownload,
            ),
            QuickTool(
                icon = Icons.Outlined.AutoAwesome,
                labelRes = R.string.gallery_dl,
                container = { MaterialTheme.colorScheme.secondaryContainer },
                tint = { MaterialTheme.colorScheme.onSecondaryContainer },
                onClick = onGalleryDl,
            ),
        )
    }

    // Gentle entrance animation (fade + rise), matching the staggered-card language used
    // elsewhere in the app (e.g. MoreToolsPage's ToolCard) instead of appearing abruptly.
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        tools.forEachIndexed { index, tool ->
            QuickToolIcon(
                tool = tool,
                visible = visible,
                animationDelayMs = index * 60,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickToolIcon(
    tool: QuickTool,
    visible: Boolean,
    animationDelayMs: Int,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 380,
            delayMillis = animationDelayMs,
            easing = FastOutSlowInEasing,
        ),
        label = "quickTool_alpha",
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 12.dp,
        animationSpec = tween(
            durationMillis = 380,
            delayMillis = animationDelayMs,
            easing = FastOutSlowInEasing,
        ),
        label = "quickTool_offset",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "quickTool_scale",
    )

    val containerColor = tool.container()
    val tint = tool.tint()

    Box(
        modifier = Modifier
            .graphicsLayer(alpha = alpha)
            .offset(y = offsetY)
            .scale(scale)
            // Sized to match the same icon-badge scale used for icons in the nav drawer /
            // More Tools page (44dp container / 22dp glyph) instead of the earlier oversized
            // 56dp/26dp, so this row reads proportionate on every screen size from small
            // phones to tablets rather than dominating the space between the title and search
            // bar.
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    view.slightHapticFeedback()
                    tool.onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = stringResource(tool.labelRes),
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}


internal fun readableBrandAccentColor(accent: Color, background: Color): Color {
    val backgroundLuminance = background.luminance()
    val candidates = listOf(
        accent,
        lerp(accent, Color.White, 0.18f),
        lerp(accent, Color.White, 0.30f),
        lerp(accent, Color.White, 0.42f),
        lerp(accent, Color.Black, 0.12f),
        lerp(accent, Color.Black, 0.24f),
    )

    return candidates.maxByOrNull { candidate ->
        val foregroundLuminance = candidate.luminance()
        val lighter = max(foregroundLuminance, backgroundLuminance)
        val darker = min(foregroundLuminance, backgroundLuminance)
        (lighter + 0.05f) / (darker + 0.05f)
    } ?: accent
}
