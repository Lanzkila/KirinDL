package com.junkfood.seal.ui.page.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.junkfood.seal.R
import com.junkfood.seal.download.Task

/**
 * Compact Home shortcut for the newest yt-dlp download task.
 *
 * This component observes the real [Task.State] supplied by [NewHomePage]. It does not own
 * download state or controls; the whole card opens the existing Download Center.
 */
@Composable
internal fun HomeDownloadPreviewCard(
    task: Task,
    state: Task.State,
    onClick: () -> Unit,
    clearableDownloadCount: Int,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearAllDialog by remember { mutableStateOf(false) }
    val downloadState = state.downloadState
    val progressValue = when (downloadState) {
        is Task.DownloadState.Running -> downloadState.progress
        is Task.DownloadState.Paused -> downloadState.progress
        else -> null
    }
    val progress = progressValue
        ?.takeIf { it.isFinite() && it >= 0f }
        ?.coerceIn(0f, 1f)

    val progressSuffix = progress?.let { " ${(it * 100f).toInt()}%" }.orEmpty()
    val statusText = when (downloadState) {
        is Task.DownloadState.Running ->
            stringResource(R.string.status_downloading) + progressSuffix
        is Task.DownloadState.FetchingInfo ->
            stringResource(R.string.fetching_info)
        is Task.DownloadState.Paused ->
            stringResource(R.string.status_paused) + progressSuffix
        is Task.DownloadState.Canceled ->
            stringResource(R.string.status_canceled)
        is Task.DownloadState.Error ->
            stringResource(R.string.download_error)
        is Task.DownloadState.Completed ->
            stringResource(R.string.completed)
        Task.DownloadState.Idle,
        Task.DownloadState.ReadyWithInfo ->
            stringResource(R.string.queue_status)
    }

    val statusColor = when (downloadState) {
        is Task.DownloadState.Running,
        is Task.DownloadState.Completed -> MaterialTheme.colorScheme.primary
        is Task.DownloadState.Paused -> MaterialTheme.colorScheme.tertiary
        is Task.DownloadState.Canceled,
        is Task.DownloadState.Error -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shouldShowProgress = downloadState is Task.DownloadState.Running ||
        downloadState is Task.DownloadState.FetchingInfo ||
        (downloadState is Task.DownloadState.Paused && progress != null)
    val thumbnailUrl = state.videoInfo?.thumbnail
        ?.takeIf(String::isNotBlank)
        ?: state.viewState.thumbnailUrl?.takeIf(String::isNotBlank)
    val title = state.videoInfo?.title?.takeIf(String::isNotBlank)
        ?: state.viewState.title.takeIf(String::isNotBlank)
        ?: task.url
    val creator = state.viewState.uploader.takeIf(String::isNotBlank)
        ?: state.viewState.extractorKey.takeIf(String::isNotBlank)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbnailUrl != null) {
                        AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.size(68.dp),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.VideoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "LATEST DOWNLOAD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!creator.isNullOrBlank()) {
                        Text(
                            text = creator,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Download Center",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            if (shouldShowProgress) {
                Spacer(modifier = Modifier.height(1.dp))
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.surface,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.surface,
                    )
                }
            }

            if (clearableDownloadCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showClearAllDialog = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Clear All")
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all active downloads?") },
            text = {
                Text(
                    "This stops and removes $clearableDownloadCount active, queued, paused or failed tasks. Downloaded files and download history are kept."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    }
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            },
        )
    }
}
