package com.junkfood.seal.ui.page

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.UrlAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.junkfood.seal.R
import com.junkfood.seal.ui.component.KirinDLWaveProgressIndicator
import com.junkfood.seal.util.UpdateUtil
import com.junkfood.seal.util.makeToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val KIRIN_RELEASES_URL = "https://github.com/Lanzkila/KirinDL/releases"
private val releaseLinkPattern =
    Regex("""\[([^\]]+)]\((https?://[^)]+)\)|(https?://\S+)""")
private val releaseVersionPattern =
    Regex(
        """v?(\d+\.\d+\.\d+(?:\.\d+)?(?:-(?:(?:alpha|beta|rc)\.\d+|devpatch\d+))?)""",
        RegexOption.IGNORE_CASE,
    )

@Composable
fun UpdateDialog(
    onDismissRequest: () -> Unit,
    release: UpdateUtil.Release,
    isUpdateAvailable: Boolean = true,
    onBackgroundUpdate: (() -> Unit)? = null,
    onLater: () -> Unit = onDismissRequest,
    useInAppUpdate: Boolean = false,
    onUpdateLaunched: () -> Unit = onDismissRequest,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember(release.tagName) { mutableStateOf(false) }
    var downloadProgress by remember(release.tagName) { mutableStateOf<Int?>(null) }
    var downloadJob by remember(release.tagName) { mutableStateOf<Job?>(null) }

    // Keep the complete version name here. Pre-release builds must not be shown as Stable.
    val currentVersion = UpdateUtil.installedVersionName(context).ifBlank { "Unknown" }
    val releaseVersion = release.versionLabel()
    val releaseTitle =
        release.name?.takeIf { it.isNotBlank() }
            ?: release.tagName?.takeIf { it.isNotBlank() }
            ?: if (isUpdateAvailable) "KirinDL $releaseVersion" else "KirinDL release"
    val channelLabel = if (release.preRelease == true) "Pre-release" else "Stable"
    val availableBuilds = release.availableApkVariants()
    val canDownloadInApp =
        isUpdateAvailable && useInAppUpdate && UpdateUtil.hasInAppAppUpdate(release)
    val hasBackgroundDownload = isUpdateAvailable && onBackgroundUpdate != null

    fun cancelDownload() {
        // Let the cancelled coroutine finish cleanup before the dialog allows a retry.
        downloadJob?.cancel()
    }

    fun startDownload() {
        if (isDownloading) return
        isDownloading = true
        downloadProgress = null
        downloadJob =
            scope.launch {
                try {
                    val apkFile =
                        UpdateUtil.downloadReleaseApk(context, release) { progress ->
                            withContext(Dispatchers.Main.immediate) {
                                downloadProgress = progress
                            }
                        }
                    UpdateUtil.installDownloadedAppUpdate(context, apkFile).getOrThrow()
                    // Keep the release eligible for another prompt if the user cancels Android's
                    // installer. Closing the details screen here does not add it to the dismissed list.
                    onUpdateLaunched()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    context.makeToast(error.message ?: "Could not download the KirinDL update")
                } finally {
                    isDownloading = false
                    downloadProgress = null
                    downloadJob = null
                }
            }
    }

    val dismissOrCancel: () -> Unit = {
        if (isDownloading) cancelDownload() else onDismissRequest()
    }

    UpdateDialogImpl(
        onDismissRequest = dismissOrCancel,
        dialogTitle = if (isUpdateAvailable) "New KirinDL Update" else "What's New",
        releaseTitle = releaseTitle,
        channelLabel = channelLabel,
        availableBuilds = availableBuilds,
        currentVersion = currentVersion,
        releaseVersion = releaseVersion,
        publishedDate = release.publishedAt?.take(10) ?: release.createdAt?.take(10),
        isUpdateAvailable = isUpdateAvailable,
        backgroundUpdateMode = canDownloadInApp || hasBackgroundDownload,
        inAppDownloadMode = canDownloadInApp,
        isDownloading = isDownloading,
        downloadProgress = downloadProgress,
        onCancelDownload = ::cancelDownload,
        onLater = onLater,
        onConfirmUpdate = {
            when {
                canDownloadInApp -> startDownload()
                isUpdateAvailable && onBackgroundUpdate != null -> {
                    onBackgroundUpdate()
                    onDismissRequest()
                }
                else -> {
                    val target =
                        release.htmlUrl?.takeIf { it.startsWith("https://") } ?: KIRIN_RELEASES_URL
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }.onFailure {
                        context.makeToast("Could not open the KirinDL release page")
                    }
                    onDismissRequest()
                }
            }
        },
        releaseNote = release.body.orEmpty(),
    )
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun UpdateDialogImpl(
    onDismissRequest: () -> Unit,
    dialogTitle: String,
    releaseTitle: String,
    channelLabel: String,
    availableBuilds: String?,
    currentVersion: String,
    releaseVersion: String,
    publishedDate: String?,
    isUpdateAvailable: Boolean,
    backgroundUpdateMode: Boolean = false,
    inAppDownloadMode: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgress: Int? = null,
    onCancelDownload: (() -> Unit)? = null,
    onLater: () -> Unit = onDismissRequest,
    onConfirmUpdate: () -> Unit,
    releaseNote: String,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Column {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = releaseTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        icon = {
            Icon(
                Icons.Outlined.NewReleases,
                null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        confirmButton = {
            if (isUpdateAvailable) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isDownloading) {
                        TextButton(onClick = onLater) {
                            Text("Later")
                        }
                    }
                    Button(onClick = onConfirmUpdate, enabled = !isDownloading) {
                        Text(
                            when {
                                isDownloading && downloadProgress != null -> "Downloading ${downloadProgress}%"
                                isDownloading -> "Downloading…"
                                backgroundUpdateMode -> "Update"
                                else -> "Open update"
                            }
                        )
                    }
                }
            } else {
                Button(onClick = onConfirmUpdate, enabled = !isDownloading) {
                    Text("Open release")
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = if (isDownloading) {
                    onCancelDownload ?: onDismissRequest
                } else {
                    onDismissRequest
                }
            ) {
                Text(
                    text = when {
                        isUpdateAvailable || isDownloading -> "Cancel"
                        else -> stringResource(id = R.string.dismiss)
                    }
                )
            }
        },
        text = {
            Column {
                if (isUpdateAvailable) {
                    Text(
                        text = "Installed v$currentVersion  →  Available v$releaseVersion",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = "Installed v$currentVersion",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                val releaseMeta =
                    buildList {
                        add(channelLabel)
                        publishedDate?.let { add("Published $it") }
                    }.joinToString("  •  ")

                Text(
                    text = releaseMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val progress = downloadProgress?.coerceIn(0, 100)
                        KirinDLWaveProgressIndicator(
                            progress = progress?.div(100f),
                            indicatorSize = 60.dp,
                            strokeWidth = 4.dp,
                            contentDescription =
                                progress?.let { "Downloading KirinDL update: $it percent" }
                                    ?: "Downloading KirinDL update",
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = progress?.let { "Downloading APK · $it%" }
                                    ?: "Downloading APK…",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text =
                                    "KirinDL is downloading the update package. " +
                                        "Android's installer will open when it is ready.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                availableBuilds?.let {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "APK builds: $it",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (backgroundUpdateMode && !isDownloading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text =
                            if (inAppDownloadMode) {
                                "Tap Update to download the APK directly in KirinDL. " +
                                    "When it finishes, Android's installer opens so you can confirm the update."
                            } else {
                                "Tap Update to download with Android Download Manager. " +
                                    "When it finishes, KirinDL hands the APK to Android's package installer."
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Release notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(7.dp))

                // Only the release-note area scrolls. Header, version comparison and buttons
                // stay visible even when GitHub contains a long changelog.
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    ReleaseNotesContent(
                        releaseNote.ifBlank {
                            "No release notes were published for this KirinDL version."
                        }
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalTextApi::class)
internal sealed interface ReleaseNoteSegment {
    data class Markdown(val lines: List<String>) : ReleaseNoteSegment
    data class Collapsible(val summary: String, val lines: List<String>) : ReleaseNoteSegment
}

private val releaseDetailsSummaryPattern =
    Regex("""(?is)<summary[^>]*>(.*?)</summary>""")
private val releaseHtmlTagPattern = Regex("""<[^>]+>""")

internal fun parseReleaseNoteSegments(markdown: String): List<ReleaseNoteSegment> {
    val lines = markdown.lines()
    val segments = mutableListOf<ReleaseNoteSegment>()
    val plainLines = mutableListOf<String>()

    fun flushPlainLines() {
        if (plainLines.isNotEmpty()) {
            segments += ReleaseNoteSegment.Markdown(plainLines.toList())
            plainLines.clear()
        }
    }

    var index = 0
    while (index < lines.size) {
        if (lines[index].trim().startsWith("<details", ignoreCase = true)) {
            val closingIndex = (index + 1 until lines.size).firstOrNull {
                lines[it].trim().equals("</details>", ignoreCase = true)
            }
            if (closingIndex != null) {
                val detailsContent = lines.subList(index + 1, closingIndex).joinToString("\n")
                val summaryMatch = releaseDetailsSummaryPattern.find(detailsContent)
                if (summaryMatch != null) {
                    val summary = releaseHtmlTagPattern.replace(summaryMatch.groupValues[1], "")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .trim()
                    val body = (
                        detailsContent.substring(0, summaryMatch.range.first) +
                            detailsContent.substring(summaryMatch.range.last + 1)
                        ).trim('\n')
                    flushPlainLines()
                    segments += ReleaseNoteSegment.Collapsible(
                        summary = summary.ifBlank { "Show release details" },
                        lines = body.takeIf { it.isNotBlank() }?.lines().orEmpty(),
                    )
                    index = closingIndex + 1
                    continue
                }
            }
        }
        plainLines += lines[index]
        index++
    }

    flushPlainLines()
    return segments
}

@Composable
internal fun ReleaseNotesContent(markdown: String) {
    val segments = remember(markdown) { parseReleaseNoteSegments(markdown) }
    val uriHandler = LocalUriHandler.current

    Column {
        segments.forEachIndexed { index, segment ->
            when (segment) {
                is ReleaseNoteSegment.Markdown -> {
                    ReleaseNoteMarkdownLines(
                        lines = segment.lines,
                        onOpenUrl = uriHandler::openUri,
                    )
                }

                is ReleaseNoteSegment.Collapsible -> {
                    var expanded by remember(markdown, index) { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ReleaseNoteLine(
                                    text = segment.summary,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    onOpenUrl = uriHandler::openUri,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (expanded) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (expanded) {
                            ReleaseNoteMarkdownLines(
                                lines = segment.lines,
                                onOpenUrl = uriHandler::openUri,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteMarkdownLines(
    lines: List<String>,
    onOpenUrl: (String) -> Unit,
) {
    Column {
        var inCodeBlock = false

        lines.forEach { sourceLine ->
            val line = sourceLine.trimEnd()
            val trimmed = line.trim()
            val leadingSpaces = line.takeWhile(Char::isWhitespace).length
            val listIndent = (leadingSpaces / 2).coerceIn(0, 3)

            // The dialog header already shows the release/version. GitHub notes often repeat the same
            // "# KirinDL vX.Y.Z" at the top and again near the footer, which made the popup look noisy.
            val duplicateVersionHeading =
                trimmed.matches(
                    Regex(
                        """#{1,3}\s+KirinDL\s+v?\d+\.\d+\.\d+(?:\.\d+)?(?:-[A-Za-z0-9.]+)?""",
                        RegexOption.IGNORE_CASE,
                    )
                )

            when {
                duplicateVersionHeading -> Unit

                trimmed.startsWith("~~~") || trimmed.startsWith("```") -> {
                    inCodeBlock = !inCodeBlock
                    Spacer(modifier = Modifier.height(3.dp))
                }

                trimmed.isBlank() -> Spacer(modifier = Modifier.height(6.dp))

                trimmed == "---" -> {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }

                inCodeBlock -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = line,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                trimmed.startsWith(">") -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        ReleaseNoteLine(
                            text = trimmed.removePrefix(">").trim(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }

                trimmed.startsWith("### ") -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    ReleaseNoteLine(
                        text = trimmed.removePrefix("### "),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        onOpenUrl = onOpenUrl,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                trimmed.startsWith("## ") -> {
                    Spacer(modifier = Modifier.height(7.dp))
                    ReleaseNoteLine(
                        text = trimmed.removePrefix("## "),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        onOpenUrl = onOpenUrl,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                trimmed.startsWith("# ") -> {
                    Spacer(modifier = Modifier.height(7.dp))
                    ReleaseNoteLine(
                        text = trimmed.removePrefix("# "),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        onOpenUrl = onOpenUrl,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = (listIndent * 12).dp, bottom = 3.dp)
                    ) {
                        Text(
                            text = "•",
                            modifier = Modifier.padding(end = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ReleaseNoteLine(
                            text = trimmed.drop(2),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }

                trimmed.matches(Regex("""\d+\.\s+.*""")) -> {
                    val marker = trimmed.substringBefore(" ") + " "
                    val body = trimmed.substringAfter(" ", "")
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = (listIndent * 12).dp, bottom = 3.dp)
                    ) {
                        Text(
                            text = marker,
                            modifier = Modifier.padding(end = 5.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ReleaseNoteLine(
                            text = body,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }

                else -> {
                    ReleaseNoteLine(
                        text = trimmed,
                        modifier = Modifier.padding(bottom = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        onOpenUrl = onOpenUrl,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun ReleaseNoteLine(
    text: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle,
    fontWeight: FontWeight? = null,
    onOpenUrl: (String) -> Unit,
) {
    val annotated = buildReleaseAnnotatedString(text)
    ClickableText(
        modifier = modifier,
        text = annotated,
        style =
            style.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = fontWeight,
            ),
        onClick = { index ->
            annotated.getUrlAnnotations(index, index).firstOrNull()?.let { annotation ->
                onOpenUrl(annotation.item.url)
            }
        },
    )
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun buildReleaseAnnotatedString(source: String): AnnotatedString {
    val linkColor = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        var cursor = 0
        releaseLinkPattern.findAll(source).forEach { match ->
            if (match.range.first > cursor) {
                append(cleanInlineMarkdown(source.substring(cursor, match.range.first)))
            }

            val markdownLabel = match.groups[1]?.value
            val markdownUrl = match.groups[2]?.value
            val bareUrl = match.groups[3]?.value
            val label = markdownLabel ?: bareUrl.orEmpty()
            val url = markdownUrl ?: bareUrl.orEmpty()
            val start = length
            append(cleanInlineMarkdown(label))
            val end = length
            addUrlAnnotation(UrlAnnotation(url), start, end)
            addStyle(
                SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                ),
                start,
                end,
            )
            cursor = match.range.last + 1
        }
        if (cursor < source.length) {
            append(cleanInlineMarkdown(source.substring(cursor)))
        }
    }
}

private fun cleanInlineMarkdown(text: String): String =
    text.replace("**", "").replace("__", "").replace("`", "")

private fun UpdateUtil.Release.versionLabel(): String {
    val source = tagName ?: name.orEmpty()
    val parsed = releaseVersionPattern.find(source)?.groupValues?.get(1)
    return parsed?.takeIf { it.isNotBlank() }
        ?: source.removePrefix("v").takeIf { it.isNotBlank() }
        ?: "Unknown"
}

private fun UpdateUtil.Release.availableApkVariants(): String? {
    val names =
        assets.mapNotNull { it.name }
            .filter { it.endsWith(".apk", ignoreCase = true) }

    if (names.isEmpty()) return null

    return buildList {
        if (names.any { it.contains("arm64", ignoreCase = true) }) {
            add("ARM64")
        }
        if (names.any { it.contains("universal", ignoreCase = true) }) {
            add("Universal")
        }
    }.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

@Preview
@Composable
private fun Preview() {
    UpdateDialogImpl(
        onDismissRequest = {},
        dialogTitle = "New KirinDL Update",
        releaseTitle = "KirinDL v3.1.6",
        channelLabel = "Stable",
        availableBuilds = "ARM64 • Universal",
        currentVersion = "3.1.5",
        releaseVersion = "3.1.6",
        publishedDate = "2026-09-20",
        isUpdateAvailable = true,
        backgroundUpdateMode = false,
        onConfirmUpdate = {},
        releaseNote =
            "## Highlights\n" +
                "- Better updater popup\n" +
                "- Cleaner About update card\n" +
                "- ARM64 and Universal builds",
    )
}
