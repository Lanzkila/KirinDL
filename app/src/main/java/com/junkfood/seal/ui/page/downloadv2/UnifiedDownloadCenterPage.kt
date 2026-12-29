package com.junkfood.seal.ui.page.downloadv2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task
import com.junkfood.seal.download.TransferProgress
import coil3.compose.AsyncImagePainter
import com.junkfood.seal.ui.common.AsyncImageImpl
import com.junkfood.seal.ui.common.HapticFeedback.longPressHapticFeedback
import com.junkfood.seal.ui.common.HapticFeedback.slightHapticFeedback
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.util.DatabaseUtil
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.CONFIRM_CANCEL_DOWNLOAD
import com.junkfood.seal.util.DOWNLOAD_SWIPE_ACTIONS
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.GalleryDlStore
import com.junkfood.seal.util.makeToast
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class CenterEngine(val label: String) {
    All("All"),
    Media("Media"),
    Gallery("Gallery"),
}

private enum class CenterStatus(val label: String) {
    All("All"),
    Active("Active"),
    Queue("Queue"),
    Paused("Paused"),
    Failed("Failed"),
    Done("Completed"),
}

private enum class CenterSort(val label: String) {
    ActiveFirst("Active first"),
    Newest("Newest"),
    Oldest("Oldest"),
}

private enum class CenterKind {
    MediaLive,
    MediaHistory,
    GalleryQueue,
    GalleryHistory,
}

private data class PendingCenterRemoval(
    val recordId: String,
    val task: Task,
    val originalState: Task.State,
)

private data class CenterRecord(
    val id: String,
    val kind: CenterKind,
    val title: String,
    val subtitle: String,
    val url: String,
    val status: CenterStatus,
    val timestamp: Long,
    val badge: String,
    val accentColor: Color = Color(0xFF607D8B),
    val thumbnailUrl: String? = null,
    val task: Task? = null,
    val taskState: Task.State? = null,
    val mediaHistory: DownloadedVideoInfo? = null,
    val galleryFileCount: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedDownloadCenterPage(
    onNavigateBack: () -> Unit,
    onOpenMediaQueue: () -> Unit,
    onOpenMediaHistory: () -> Unit,
    onOpenGallery: () -> Unit,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val taskMap = downloader.getTaskStateMap()
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var mediaHistory by remember { mutableStateOf(emptyList<DownloadedVideoInfo>()) }
    var engine by rememberSaveable { mutableStateOf(CenterEngine.All) }
    var status by rememberSaveable { mutableStateOf(CenterStatus.All) }
    var sort by rememberSaveable { mutableStateOf(CenterSort.ActiveFirst) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var showClearCompletedDialog by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }
    var selectedRecordIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingCompletedDelete by remember { mutableStateOf<CenterRecord?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRemoval by remember { mutableStateOf<PendingCenterRemoval?>(null) }
    var pendingRemovalJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        DatabaseUtil.getVisibleDownloadHistoryFlow().collect { mediaHistory = it }
    }

    val galleryQueue = remember(refreshKey) { GalleryDlStore.loadQueue(context) }
    val galleryHistory = remember(refreshKey) { GalleryDlStore.loadHistory(context) }

    val liveRecords by remember {
        derivedStateOf {
            taskMap.mapNotNull { (task, state) ->
                val mappedStatus = centerStatus(state.downloadState)
                if (mappedStatus == CenterStatus.Done) return@mapNotNull null
                val sourceStyle = mediaSourceStyle(state.viewState.extractorKey, task.url)
                CenterRecord(
                    id = "media-live:${task.id}",
                    kind = CenterKind.MediaLive,
                    title = state.viewState.title.ifBlank { task.url },
                    subtitle =
                        listOf(state.viewState.uploader, state.viewState.extractorKey)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                    url = task.url,
                    status = mappedStatus,
                    timestamp = task.timeCreated,
                    badge = sourceStyle.badge,
                    accentColor = sourceStyle.accentColor,
                    thumbnailUrl = state.viewState.thumbnailUrl,
                    task = task,
                    taskState = state,
                )
            }
        }
    }

    val completedMedia =
        remember(mediaHistory) {
            mediaHistory.take(100).map { info ->
                val sourceStyle = mediaSourceStyle(info.extractor, info.videoUrl)
                CenterRecord(
                    id = "media-history:${info.id}",
                    kind = CenterKind.MediaHistory,
                    title = info.videoTitle,
                    subtitle =
                        listOf(info.videoAuthor, info.extractor)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                    url = info.videoUrl,
                    status = CenterStatus.Done,
                    timestamp = if (info.downloadTimeMillis > 0) info.downloadTimeMillis else info.id.toLong(),
                    badge = sourceStyle.badge,
                    accentColor = sourceStyle.accentColor,
                    thumbnailUrl = info.thumbnailUrl.takeIf { it.isNotBlank() },
                    mediaHistory = info,
                )
            }
        }

    val galleryQueueRecords =
        remember(galleryQueue) {
            galleryQueue.map { record ->
                val recordStatus =
                    when (record.state.lowercase()) {
                        "running" -> CenterStatus.Active
                        "paused" -> CenterStatus.Paused
                        "failed" -> CenterStatus.Failed
                        "completed" -> CenterStatus.Done
                        else -> CenterStatus.Queue
                    }
                CenterRecord(
                    id = "gallery-queue:${record.id}",
                    kind = CenterKind.GalleryQueue,
                    title = galleryTitle(record.url),
                    subtitle = record.extractor.ifBlank { record.error },
                    url = record.url,
                    status = recordStatus,
                    timestamp = 0L,
                    badge = "Gallery",
                    accentColor = Color(0xFF7350A8),
                )
            }
        }

    val galleryHistoryRecords =
        remember(galleryHistory) {
            galleryHistory.take(100).map { record ->
                CenterRecord(
                    id = "gallery-history:${record.id}",
                    kind = CenterKind.GalleryHistory,
                    title = galleryTitle(record.url),
                    subtitle =
                        buildString {
                            append(record.extractor.ifBlank { "Gallery DL" })
                            if (record.fileCount > 0) append(" • ${record.fileCount} files")
                            if (!record.success && record.error.isNotBlank()) append(" • ${record.error}")
                        },
                    url = record.url,
                    status = if (record.success) CenterStatus.Done else CenterStatus.Failed,
                    timestamp = record.finishedAt,
                    badge = "Gallery",
                    accentColor = Color(0xFF7350A8),
                    galleryFileCount = record.fileCount,
                )
            }
        }

    // Unified center: Media and Gallery DL records share the same filter/search/sort pipeline.
    // A pending removal is hidden immediately but kept alive until the Undo snackbar expires.
    val allRecords = (liveRecords + completedMedia + galleryQueueRecords + galleryHistoryRecords)
        .filterNot { it.id == pendingRemoval?.recordId }
    val filteredRecords =
        remember(allRecords, engine, status, sort, searchQuery) {
            val q = searchQuery.trim()
            allRecords
                .asSequence()
                .filter { record ->
                    when (engine) {
                        CenterEngine.All -> true
                        CenterEngine.Media -> record.kind == CenterKind.MediaLive || record.kind == CenterKind.MediaHistory
                        CenterEngine.Gallery -> record.kind == CenterKind.GalleryQueue || record.kind == CenterKind.GalleryHistory
                    }
                }
                .filter { record -> status == CenterStatus.All || record.status == status }
                .filter { record ->
                    q.isBlank() ||
                        record.title.contains(q, ignoreCase = true) ||
                        record.subtitle.contains(q, ignoreCase = true) ||
                        record.url.contains(q, ignoreCase = true) ||
                        record.badge.contains(q, ignoreCase = true)
                }
                .toList()
                .let { records ->
                    when (sort) {
                        CenterSort.Newest -> records.sortedByDescending { it.timestamp }
                        CenterSort.Oldest -> records.sortedBy { it.timestamp }
                        CenterSort.ActiveFirst ->
                            records.sortedWith(
                                compareBy<CenterRecord> { statusPriority(it.status) }
                                    .thenByDescending { it.timestamp }
                            )
                    }
                }
        }

    val allCompletedIds = allRecords.filter { it.status == CenterStatus.Done }.map { it.id }.toSet()
    LaunchedEffect(allCompletedIds) {
        selectedRecordIds = selectedRecordIds.intersect(allCompletedIds)
    }
    val filteredCompletedIds = filteredRecords
        .filter { it.status == CenterStatus.Done }
        .map { it.id }
        .toSet()
    val allFilteredCompletedSelected =
        filteredCompletedIds.isNotEmpty() && selectedRecordIds.containsAll(filteredCompletedIds)
    val selectedCompletedRecords =
        allRecords.filter { it.status == CenterStatus.Done && it.id in selectedRecordIds }
    val selectedCount = selectedCompletedRecords.size

    fun removeCompletedRecords(records: List<CenterRecord>) {
        if (records.isEmpty()) return
        val removedIds = records.map { it.id }.toSet()
        scope.launch {
            val mediaInfo = records.mapNotNull { it.mediaHistory }
            if (mediaInfo.isNotEmpty()) {
                // Remove history only; the downloaded media files stay on device.
                DatabaseUtil.deleteInfoList(mediaInfo, deleteFile = false)
            }

            val galleryQueueIds = records
                .filter { it.kind == CenterKind.GalleryQueue }
                .map { it.id.removePrefix("gallery-queue:") }
                .toSet()
            if (galleryQueueIds.isNotEmpty()) {
                GalleryDlStore.saveQueue(
                    context,
                    GalleryDlStore.loadQueue(context).filterNot { it.id in galleryQueueIds },
                )
            }

            val galleryHistoryIds = records
                .filter { it.kind == CenterKind.GalleryHistory }
                .map { it.id.removePrefix("gallery-history:") }
                .toSet()
            if (galleryHistoryIds.isNotEmpty()) {
                GalleryDlStore.saveHistory(
                    context,
                    GalleryDlStore.loadHistory(context).filterNot { it.id in galleryHistoryIds },
                )
            }

            selectedRecordIds = selectedRecordIds - removedIds
            refreshKey++
            snackbarHostState.showSnackbar(
                if (records.size == 1) "Removed from Download Center. Downloaded files were kept."
                else "${records.size} entries removed. Downloaded files were kept."
            )
        }
    }

    val activeCount = allRecords.count { it.status == CenterStatus.Active }
    val queueCount = allRecords.count { it.status == CenterStatus.Queue }
    val pausedCount = allRecords.count { it.status == CenterStatus.Paused }
    val failedCount = allRecords.count { it.status == CenterStatus.Failed }
    val doneCount = allRecords.count { it.status == CenterStatus.Done }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(if (selectedCount > 0) "${selectedCount} selected" else "Download Center") },
                    navigationIcon = { BackButton(onNavigateBack) },
                    actions = {
                        IconButton(
                            onClick = {
                                if (isSearchExpanded) {
                                    isSearchExpanded = false
                                    searchQuery = ""
                                } else {
                                    isSearchExpanded = true
                                }
                            },
                        ) {
                            Icon(
                                if (isSearchExpanded) Icons.Outlined.Clear else Icons.Outlined.Search,
                                contentDescription = if (isSearchExpanded) "Close search" else "Search downloads",
                            )
                        }
                        IconButton(onClick = { refreshKey++ }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                        }
                        if (selectedCount > 0) {
                            IconButton(
                                enabled = filteredCompletedIds.isNotEmpty(),
                                onClick = {
                                    selectedRecordIds =
                                        if (allFilteredCompletedSelected) {
                                            selectedRecordIds - filteredCompletedIds
                                        } else {
                                            selectedRecordIds + filteredCompletedIds
                                        }
                                },
                            ) {
                                Icon(
                                    if (allFilteredCompletedSelected) Icons.Outlined.CheckBox
                                    else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription =
                                        if (allFilteredCompletedSelected) "Deselect all visible completed downloads"
                                        else "Select all visible completed downloads",
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { showActionsMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Download Center actions")
                            }
                            DropdownMenu(
                                expanded = showActionsMenu,
                                onDismissRequest = { showActionsMenu = false },
                            ) {
                                if (selectedCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Delete Selected (${selectedCount})") },
                                        leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                        onClick = {
                                            showActionsMenu = false
                                            showBulkDeleteDialog = true
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Media Queue") },
                                    leadingIcon = { Icon(Icons.Outlined.FileDownload, null) },
                                    onClick = {
                                        showActionsMenu = false
                                        onOpenMediaQueue()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Media History") },
                                    leadingIcon = { Icon(Icons.Outlined.History, null) },
                                    onClick = {
                                        showActionsMenu = false
                                        onOpenMediaHistory()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Gallery DL") },
                                    leadingIcon = { Icon(Icons.Outlined.Folder, null) },
                                    onClick = {
                                        showActionsMenu = false
                                        onOpenGallery()
                                    },
                                )
                                if (failedCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Retry Failed") },
                                        leadingIcon = { Icon(Icons.Outlined.Replay, null) },
                                        onClick = {
                                            showActionsMenu = false
                                            val failedMedia =
                                                taskMap
                                                    .filterValues { state ->
                                                        state.downloadState is Task.DownloadState.Error ||
                                                            state.downloadState is Task.DownloadState.Canceled
                                                    }
                                                    .keys
                                                    .toList()
                                            failedMedia.forEach(downloader::restart)
                                            if (failedMedia.isEmpty()) {
                                                context.makeToast("No failed Media tasks to retry")
                                            } else {
                                                context.makeToast(
                                                    "Retrying ${failedMedia.size} Media task${if (failedMedia.size == 1) "" else "s"}",
                                                )
                                            }
                                        },
                                    )
                                }
                                if (doneCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Clear Completed") },
                                        leadingIcon = { Icon(Icons.Outlined.Clear, null) },
                                        onClick = {
                                            showActionsMenu = false
                                            showClearCompletedDialog = true
                                        },
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                )
                AnimatedVisibility(
                    visible = isSearchExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon =
                            if (searchQuery.isNotBlank()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                                    }
                                }
                            } else {
                                null
                            },
                        placeholder = { Text("Search downloads") },
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            item {
                CenterFilterPanel(
                    active = activeCount,
                    queued = queueCount,
                    paused = pausedCount,
                    failed = failedCount,
                    downloaded = doneCount,
                    engine = engine,
                    onEngineChange = { engine = it },
                    status = status,
                    onStatusChange = { status = it },
                    sort = sort,
                    onSortChange = { sort = it },
                )
            }

            if (filteredRecords.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, tonalElevation = 1.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                if (searchQuery.isNotBlank() || status != CenterStatus.All || engine != CenterEngine.All)
                                    "No matching activity"
                                else
                                    "No download activity yet",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (searchQuery.isNotBlank() || status != CenterStatus.All || engine != CenterEngine.All)
                                    "Try clearing Search or changing the current filters."
                                else
                                    "New Media or Gallery DL activity will appear here.",
                                modifier = Modifier.padding(top = 6.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredRecords, key = { it.id }) { record ->
                    CenterRecordCard(
                        record = record,
                        isSelected = record.id in selectedRecordIds,
                        onToggleSelection = {
                            selectedRecordIds =
                                if (record.id in selectedRecordIds) selectedRecordIds - record.id
                                else selectedRecordIds + record.id
                        },
                        onRequestDeleteCompleted = { pendingCompletedDelete = record },
                        onOpenMediaQueue = onOpenMediaQueue,
                        onOpenGallery = onOpenGallery,
                        onMediaAction = { action ->
                            record.task?.let { task ->
                                when (action) {
                                    "pause" -> downloader.pause(task)
                                    "resume" -> downloader.resume(task)
                                    "retry" -> downloader.restart(task)
                                    "cancel" -> if (taskMap.containsKey(task)) downloader.cancel(task)
                                }
                            }
                        },
                        onRequestRemove = { task, originalState ->
                            pendingRemoval?.let { previous ->
                                if (taskMap.containsKey(previous.task)) {
                                    downloader.cancel(previous.task)
                                    downloader.remove(previous.task)
                                }
                            }
                            pendingRemovalJob?.cancel()
                            val pending = PendingCenterRemoval(record.id, task, originalState)
                            pendingRemoval = pending
                            pendingRemovalJob = scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Download removed",
                                    actionLabel = "UNDO",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short,
                                )
                                if (pendingRemoval?.recordId == pending.recordId) {
                                    if (result == androidx.compose.material3.SnackbarResult.Dismissed) {
                                        taskMap[task]?.let { latestState ->
                                            when (latestState.downloadState) {
                                                is Task.DownloadState.Running,
                                                is Task.DownloadState.FetchingInfo,
                                                Task.DownloadState.Idle,
                                                Task.DownloadState.ReadyWithInfo,
                                                is Task.DownloadState.Paused -> downloader.cancel(task)
                                                else -> Unit
                                            }
                                            downloader.remove(task)
                                        }
                                    }
                                    pendingRemoval = null
                                }
                            }
                        },
                        onOpenMediaFile = {
                            record.mediaHistory?.let { info ->
                                FileUtil.openFile(info.videoPath) { context.makeToast("File unavailable") }
                            }
                        },
                    )
                }
            }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    pendingCompletedDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingCompletedDelete = null },
            title = { Text("Delete completed entry?") },
            text = {
                Text("This removes the entry from Download Center. The downloaded files will remain on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingCompletedDelete = null
                        removeCompletedRecords(listOf(record))
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCompletedDelete = null }) { Text("Keep") }
            },
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { Text("Delete ${selectedCount} selected entries?") },
            text = {
                Text("The selected entries will be removed from Download Center. Downloaded files will remain on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkDeleteDialog = false
                        removeCompletedRecords(selectedCompletedRecords)
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) { Text("Keep") }
            },
        )
    }

    if (showClearCompletedDialog) {
        AlertDialog(
            onDismissRequest = { showClearCompletedDialog = false },
            title = { Text("Clear completed history?") },
            text = {
                Text(
                    "This removes completed Media history, completed Gallery queue entries, and completed Gallery history. Downloaded files are kept.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCompletedDialog = false
                        scope.launch {
                            DatabaseUtil.deleteInfoList(mediaHistory, deleteFile = false)
                            GalleryDlStore.clearCompleted(context)
                            refreshKey += 1
                            context.makeToast("Completed Media and Gallery activity cleared")
                        }
                    },
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompletedDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CenterMetrics(
    active: Int,
    queued: Int,
    paused: Int,
    failed: Int,
    downloaded: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CenterMetricCompact("Active", active)
        CenterMetricCompact("Queue", queued)
        CenterMetricCompact("Paused", paused)
        CenterMetricCompact("Failed", failed)
        CenterMetricCompact("Downloaded", downloaded)
    }
}

@Composable
private fun CenterMetricCompact(label: String, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CenterFilterPanel(
    active: Int,
    queued: Int,
    paused: Int,
    failed: Int,
    downloaded: Int,
    engine: CenterEngine,
    onEngineChange: (CenterEngine) -> Unit,
    status: CenterStatus,
    onStatusChange: (CenterStatus) -> Unit,
    sort: CenterSort,
    onSortChange: (CenterSort) -> Unit,
) {
    var engineMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    OutlinedButton(onClick = { engineMenu = true }) {
                        Text("Engine: ${engine.label}")
                    }
                    DropdownMenu(expanded = engineMenu, onDismissRequest = { engineMenu = false }) {
                        CenterEngine.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    engineMenu = false
                                    onEngineChange(option)
                                },
                            )
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { statusMenu = true }) {
                        Text("Status: ${status.label}")
                    }
                    DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                        CenterStatus.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    statusMenu = false
                                    onStatusChange(option)
                                },
                            )
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { sortMenu = true }) {
                        Text("Sort: ${sort.label}")
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        CenterSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortMenu = false
                                    onSortChange(option)
                                },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            CenterMetrics(
                active = active,
                queued = queued,
                paused = paused,
                failed = failed,
                downloaded = downloaded,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CenterRecordCard(
    record: CenterRecord,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onRequestDeleteCompleted: () -> Unit,
    onOpenMediaQueue: () -> Unit,
    onOpenGallery: () -> Unit,
    onMediaAction: (String) -> Unit,
    onRequestRemove: (Task, Task.State) -> Unit,
    onOpenMediaFile: () -> Unit,
) {
    var showLog by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(false) }
    var showSwipeAction by remember { mutableStateOf(false) }
    var showCancelConfirmation by remember { mutableStateOf(false) }
    val task = record.task
    val taskState = record.taskState
    val downloadState = taskState?.downloadState
    val context = LocalContext.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val swipeActionsEnabled = DOWNLOAD_SWIPE_ACTIONS.getBoolean()
    val confirmCancelEnabled = CONFIRM_CANCEL_DOWNLOAD.getBoolean()
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val swipeActionWidth = 84.dp
    val swipeActionLabel = when {
        record.status == CenterStatus.Done -> "Delete"
        record.kind == CenterKind.MediaLive && downloadState is Task.DownloadState.Running -> "Cancel"
        else -> null
    }
    val swipeActionOffset by animateDpAsState(
        targetValue = if (showSwipeAction && swipeActionLabel != null) -swipeActionWidth else 0.dp,
        label = "download-center-swipe-action",
    )
    var horizontalDrag by remember { mutableFloatStateOf(0f) }

    fun requestCancel() {
        showSwipeAction = false
        showQuickActions = false
        if (confirmCancelEnabled) {
            showCancelConfirmation = true
        } else {
            onMediaAction("cancel")
        }
    }

    if (showLog && task != null) {
        DownloadLogDialog(task.id) { showLog = false }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (swipeActionLabel != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .width(swipeActionWidth)
                    .height(96.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (swipeActionLabel == "Cancel") {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                TextButton(
                    onClick = {
                        showSwipeAction = false
                        if (swipeActionLabel == "Cancel") requestCancel()
                        else onRequestDeleteCompleted()
                    },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(4.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            if (swipeActionLabel == "Cancel") Icons.Outlined.Cancel else Icons.Outlined.Delete,
                            contentDescription = null,
                        )
                        Text(swipeActionLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = swipeActionOffset)
                .pointerInput(swipeActionsEnabled, swipeThresholdPx, swipeActionLabel, showSwipeAction) {
                    if (swipeActionsEnabled && swipeActionLabel != null) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                horizontalDrag += dragAmount
                                change.consume()
                            },
                            onDragEnd = {
                                when {
                                    horizontalDrag <= -swipeThresholdPx -> {
                                        showSwipeAction = true
                                        view.slightHapticFeedback()
                                    }
                                    horizontalDrag >= swipeThresholdPx -> {
                                        if (showSwipeAction) {
                                            showSwipeAction = false
                                        } else if (record.status == CenterStatus.Done) {
                                            onToggleSelection()
                                            view.slightHapticFeedback()
                                        }
                                    }
                                }
                                horizontalDrag = 0f
                            },
                            onDragCancel = { horizontalDrag = 0f },
                        )
                    }
                }
                .combinedClickable(
                    onClick = {
                        if (showSwipeAction) {
                            showSwipeAction = false
                        } else {
                            when (record.kind) {
                                CenterKind.MediaLive -> onOpenMediaQueue()
                                CenterKind.MediaHistory -> onOpenMediaFile()
                                CenterKind.GalleryQueue,
                                CenterKind.GalleryHistory -> onOpenGallery()
                            }
                        }
                    },
                    onLongClick = {
                        showSwipeAction = false
                        view.longPressHapticFeedback()
                        showQuickActions = true
                    },
                ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                if (isSelected) 2.dp else 1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else record.accentColor.copy(alpha = 0.58f),
            ),
            colors = CardDefaults.cardColors(
                containerColor =
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    else record.accentColor.copy(alpha = 0.085f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CenterThumbnail(
                        thumbnailUrl = record.thumbnailUrl,
                        kind = record.kind,
                        accentColor = record.accentColor,
                        modifier = Modifier.width(112.dp),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CenterBadge(record.badge, record.accentColor)
                            CenterStatusBadge(record.status, Modifier.padding(start = 6.dp))
                            Spacer(Modifier.weight(1f))
                            if (record.kind == CenterKind.GalleryHistory && record.galleryFileCount > 0) {
                                Text(
                                    "${record.galleryFileCount} files",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            record.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (record.subtitle.isNotBlank()) {
                            Text(
                                record.subtitle,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            record.url,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (record.kind == CenterKind.MediaLive) {
                    if (downloadState is Task.DownloadState.Running) {
                        val stage = ytDlpExperimentStage(task, downloadState)
                        val progress = downloadState.progress
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stage,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = record.accentColor,
                                )
                                Spacer(Modifier.weight(1f))
                                if (progress >= 0f) {
                                    Text(
                                        "%.1f%%".format(progress * 100f),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = record.accentColor,
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = record.accentColor,
                                )
                            }
                            if (downloadState.progressText.isNotBlank()) {
                                Text(
                                    TransferProgress.cleanText(downloadState.progressText),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        when (downloadState) {
                            is Task.DownloadState.Running ->
                                TextButton(onClick = { onMediaAction("pause") }) {
                                    Icon(Icons.Outlined.Pause, null, Modifier.size(18.dp))
                                    Text(" Pause")
                                }
                            is Task.DownloadState.Paused ->
                                TextButton(onClick = { onMediaAction("resume") }) {
                                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                                    Text(" Resume")
                                }
                            is Task.DownloadState.Error,
                            is Task.DownloadState.Canceled ->
                                TextButton(onClick = { onMediaAction("retry") }) {
                                    Icon(Icons.Outlined.Replay, null, Modifier.size(18.dp))
                                    Text(" Retry")
                                }
                            else -> Unit
                        }
                        TextButton(onClick = { showLog = true }) { Text("Log") }
                        TextButton(onClick = onOpenMediaQueue) { Text("Open Queue") }
                    }
                }
            }
        }

        if (isSelected) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(24.dp),
            )
        }

        DropdownMenu(
            expanded = showQuickActions,
            onDismissRequest = { showQuickActions = false },
        ) {
            if (record.kind == CenterKind.MediaLive && task != null && taskState != null) {
                when (downloadState) {
                    is Task.DownloadState.Running -> {
                        DropdownMenuItem(
                            text = { Text("Pause") },
                            leadingIcon = { Icon(Icons.Outlined.Pause, null) },
                            onClick = {
                                showQuickActions = false
                                onMediaAction("pause")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Cancel Download") },
                            leadingIcon = { Icon(Icons.Outlined.Cancel, null) },
                            onClick = { requestCancel() },
                        )
                    }
                    is Task.DownloadState.Paused -> {
                        DropdownMenuItem(
                            text = { Text("Resume") },
                            leadingIcon = { Icon(Icons.Outlined.PlayArrow, null) },
                            onClick = {
                                showQuickActions = false
                                onMediaAction("resume")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Cancel Download") },
                            leadingIcon = { Icon(Icons.Outlined.Cancel, null) },
                            onClick = { requestCancel() },
                        )
                    }
                    is Task.DownloadState.Error,
                    is Task.DownloadState.Canceled -> {
                        DropdownMenuItem(
                            text = { Text("Retry") },
                            leadingIcon = { Icon(Icons.Outlined.Replay, null) },
                            onClick = {
                                showQuickActions = false
                                onMediaAction("retry")
                            },
                        )
                    }
                    Task.DownloadState.Idle,
                    Task.DownloadState.ReadyWithInfo,
                    is Task.DownloadState.FetchingInfo -> {
                        DropdownMenuItem(
                            text = { Text("Cancel Download") },
                            leadingIcon = { Icon(Icons.Outlined.Cancel, null) },
                            onClick = { requestCancel() },
                        )
                    }
                    else -> Unit
                }
            }

            DropdownMenuItem(
                text = { Text("Copy URL") },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                onClick = {
                    showQuickActions = false
                    clipboardManager.setText(AnnotatedString(record.url))
                    context.makeToast("URL copied")
                },
            )
            DropdownMenuItem(
                text = { Text("Open URL") },
                leadingIcon = { Icon(Icons.Outlined.OpenInNew, null) },
                onClick = {
                    showQuickActions = false
                    runCatching { uriHandler.openUri(record.url) }
                        .onFailure { context.makeToast("Unable to open URL") }
                },
            )
            if (task != null) {
                DropdownMenuItem(
                    text = { Text("Show Logs") },
                    leadingIcon = { Icon(Icons.Outlined.History, null) },
                    onClick = {
                        showQuickActions = false
                        showLog = true
                    },
                )
            }
            if (record.kind == CenterKind.MediaLive && task != null && taskState != null) {
                DropdownMenuItem(
                    text = { Text("Remove") },
                    leadingIcon = { Icon(Icons.Outlined.Clear, null) },
                    onClick = {
                        showQuickActions = false
                        onRequestRemove(task, taskState)
                    },
                )
            }
            if (record.status == CenterStatus.Done) {
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                    onClick = {
                        showQuickActions = false
                        onRequestDeleteCompleted()
                    },
                )
            }
        }
    }

    if (showCancelConfirmation && task != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("Cancel this download?") },
            text = {
                Text("The current download will stop. Its task record will remain in Download Center so you can retry it later.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirmation = false
                        onMediaAction("cancel")
                    },
                ) { Text("Cancel Download") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) { Text("Keep Downloading") }
            },
        )
    }
}

@Composable
private fun CenterThumbnail(
    thumbnailUrl: String?,
    kind: CenterKind,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    var imageLoadFailed by remember(thumbnailUrl) { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbnailUrl.isNullOrBlank() && !imageLoadFailed) {
            AsyncImageImpl(
                model = thumbnailUrl,
                contentDescription = "Download thumbnail",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onState = { state ->
                    if (state is AsyncImagePainter.State.Error) imageLoadFailed = true
                },
            )
        } else {
            val fallbackIcon =
                when (kind) {
                    CenterKind.GalleryQueue,
                    CenterKind.GalleryHistory -> Icons.Outlined.Folder
                    CenterKind.MediaLive,
                    CenterKind.MediaHistory -> Icons.Outlined.FileDownload
                }
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = accentColor,
            )
        }
    }
}

@Composable
private fun CenterBadge(
    text: String,
    accentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.16f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
        )
    }
}

@Composable
private fun CenterStatusBadge(status: CenterStatus, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier) {
        Text(
            status.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

private fun ytDlpExperimentStage(
    task: Task?,
    state: Task.DownloadState.Running,
): String {
    return TransferProgress.stageLabel(state.progressText, task?.preferences?.extractAudio == true)
}

private fun centerStatus(state: Task.DownloadState): CenterStatus =
    when (state) {
        is Task.DownloadState.FetchingInfo,
        is Task.DownloadState.Running -> CenterStatus.Active
        Task.DownloadState.Idle,
        Task.DownloadState.ReadyWithInfo -> CenterStatus.Queue
        is Task.DownloadState.Paused -> CenterStatus.Paused
        is Task.DownloadState.Error,
        is Task.DownloadState.Canceled -> CenterStatus.Failed
        is Task.DownloadState.Completed -> CenterStatus.Done
    }

private fun statusPriority(status: CenterStatus): Int =
    when (status) {
        CenterStatus.Active -> 0
        CenterStatus.Queue -> 1
        CenterStatus.Paused -> 2
        CenterStatus.Failed -> 3
        CenterStatus.Done -> 4
        CenterStatus.All -> 5
    }

private fun galleryTitle(url: String): String {
    val host = runCatching { Uri.parse(url).host }.getOrNull()?.removePrefix("www.")
    return host?.let { "Gallery • $it" } ?: "Gallery download"
}

private data class CenterSourceStyle(
    val badge: String,
    val accentColor: Color,
)

private fun mediaSourceStyle(extractor: String, url: String): CenterSourceStyle {
    val source = "$extractor $url".lowercase()

    return when {
        "music.youtube" in source || "youtubemusic" in source ->
            CenterSourceStyle("YT Music", Color(0xFFB00020))
        "youtube" in source || "youtu.be" in source ->
            CenterSourceStyle("YouTube", Color(0xFFCC0000))
        "bilibili" in source || "b23.tv" in source ->
            CenterSourceStyle("Bilibili", Color(0xFF007EA8))
        "tiktok" in source ->
            CenterSourceStyle("TikTok", Color(0xFFCB1F49))
        "instagram" in source ->
            CenterSourceStyle("Instagram", Color(0xFFB92D5A))
        "facebook" in source || "fb.watch" in source ->
            CenterSourceStyle("Facebook", Color(0xFF0754B8))
        "twitter" in source || "x.com" in source ->
            CenterSourceStyle("X", Color(0xFF4B4D52))
        "twitch" in source ->
            CenterSourceStyle("Twitch", Color(0xFF6F36C5))
        "reddit" in source ->
            CenterSourceStyle("Reddit", Color(0xFFC13B0B))
        "pinterest" in source ->
            CenterSourceStyle("Pinterest", Color(0xFFA50A22))
        "soundcloud" in source ->
            CenterSourceStyle("SoundCloud", Color(0xFFB94700))
        "vimeo" in source ->
            CenterSourceStyle("Vimeo", Color(0xFF007FA7))
        "dailymotion" in source ->
            CenterSourceStyle("Dailymotion", Color(0xFF007C99))
        else ->
            CenterSourceStyle("Media", Color(0xFF607D8B))
    }
}
