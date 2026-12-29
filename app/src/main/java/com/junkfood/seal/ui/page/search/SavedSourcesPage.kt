package com.junkfood.seal.ui.page.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
// import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.GalleryDlBehaviorPreference
import com.junkfood.seal.util.SavedSourceStore
import com.junkfood.seal.util.SavedSourcesEngine
import com.junkfood.seal.util.makeToast
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedSourcesPage(
    dialogViewModel: DownloadDialogViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDownloads: () -> Unit,
    onNavigateToGalleryDl: () -> Unit,
    onConfigureUrls: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var sourceRevision by remember { mutableStateOf(0) }
    var selectedSourceId by remember { mutableStateOf<String?>(null) }
    var filterText by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSourceSearch by rememberSaveable { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<SavedSourceStore.SavedSource?>(null) }
    var deleteTarget by remember { mutableStateOf<SavedSourceStore.SavedSource?>(null) }
    var configureBusy by remember { mutableStateOf(false) }

    var browseItems by remember { mutableStateOf(emptyList<SavedSourceStore.SourceItem>()) }
    var browseLoading by remember { mutableStateOf(false) }
    var browseError by remember { mutableStateOf("") }
    var browseTitle by remember { mutableStateOf("") }
    var browseCreator by remember { mutableStateOf("") }
    var browseThumbnail by remember { mutableStateOf<String?>(null) }
    var browseFromCache by remember { mutableStateOf(false) }
    var browseCacheStale by remember { mutableStateOf(false) }
    var browseEngineUsed by remember { mutableStateOf(SavedSourceStore.SourceEngine.AUTO) }
    var refreshRevision by remember { mutableStateOf(0) }
    val selectedUrls = remember { mutableStateListOf<String>() }

    val sources = remember(sourceRevision) { SavedSourceStore.loadSources(context) }
    val selectedSource = sources.firstOrNull { it.id == selectedSourceId }
    val lastOpenedSource =
        remember(sourceRevision) {
            val id = SavedSourceStore.getLastOpenedSourceId(context)
            SavedSourceStore.loadSources(context).firstOrNull { it.id == id }
        }

    val visibleSources =
        remember(sources, filterText) {
            val query = filterText.trim()
            if (query.isBlank()) {
                sources
            } else {
                sources.filter { source ->
                    source.displayTitle.contains(query, ignoreCase = true) ||
                        source.url.contains(query, ignoreCase = true) ||
                        source.kind.label.contains(query, ignoreCase = true)
                }
            }
        }

    fun queueUrls(urls: List<String>) {
        val clean = urls.distinct().filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        dialogViewModel.postAction(
            Action.DownloadWithPreset(
                urlList = clean,
                preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
            ),
        )
        selectedUrls.clear()
        context.makeToast(
            "Added ${clean.size} item${if (clean.size == 1) "" else "s"} to Media queue",
        )
    }

    fun configureUrls(urls: List<String>) {
        val clean = urls.distinct().filter { it.isNotBlank() }
        if (configureBusy || clean.isEmpty()) return
        configureBusy = true
        selectedUrls.clear()
        onConfigureUrls(clean)
    }

    fun configure(url: String) {
        configureUrls(listOf(url))
    }

    fun openSource(source: SavedSourceStore.SavedSource) {
        SavedSourceStore.setLastOpenedSource(context, source.id)
        selectedUrls.clear()
        browseItems = emptyList()
        browseError = ""
        browseTitle = source.displayTitle
        browseCreator = ""
        browseThumbnail = source.thumbnail
        browseFromCache = false
        browseCacheStale = false
        browseEngineUsed = source.engine
        refreshRevision = 0
        selectedSourceId = source.id
    }

    fun closeBrowser() {
        selectedSourceId = null
        browseItems = emptyList()
        browseError = ""
        browseCacheStale = false
        browseEngineUsed = SavedSourceStore.SourceEngine.AUTO
        selectedUrls.clear()
        sourceRevision += 1
    }

    BackHandler(enabled = selectedSourceId != null) { closeBrowser() }

    LaunchedEffect(Unit) {
        SavedSourceStore.cleanupCache(context)
    }

    LaunchedEffect(selectedSourceId, refreshRevision) {
        val source = selectedSource ?: return@LaunchedEffect
        browseLoading = true
        browseError = ""
        val forceRefresh = refreshRevision > 0
        SavedSourcesEngine.browse(
                context = context,
                source = source,
                forceRefresh = forceRefresh,
            )
            .onSuccess { result ->
                browseItems = result.items
                browseTitle = result.title.ifBlank { source.displayTitle }
                browseCreator = result.creator
                browseThumbnail = result.thumbnail
                browseFromCache = result.fromCache
                browseCacheStale = result.cacheStale
                browseEngineUsed = result.engineUsed
                selectedUrls.clear()
                sourceRevision += 1
                browseError =
                    when {
                        result.items.isEmpty() -> "No media found in this source"
                        result.cacheStale -> "Refresh failed — showing the last cached copy"
                        else -> ""
                    }
            }
            .onFailure { throwable ->
                browseError = throwable.message ?: "Could not open this source"
            }
        browseLoading = false
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            if (selectedSource != null) browseTitle.ifBlank { selectedSource.displayTitle }
                            else "Global Feed",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        BackButton {
                            if (selectedSourceId != null) closeBrowser() else onNavigateBack()
                        }
                    },
                    actions = {
                        if (selectedSource != null) {
                            IconButton(
                                onClick = { refreshRevision += 1 },
                                enabled = !browseLoading,
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh source")
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (showSourceSearch) {
                                        showSourceSearch = false
                                        filterText = ""
                                    } else {
                                        showSourceSearch = true
                                    }
                                },
                            ) {
                                Icon(
                                    if (showSourceSearch) Icons.Outlined.Clear else Icons.Outlined.Search,
                                    contentDescription = if (showSourceSearch) "Close Global Feed search" else "Search Global Feed",
                                )
                            }
                            IconButton(onClick = { showAddDialog = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Global Feed source")
                            }
                        }
                        IconButton(onClick = onNavigateToDownloads) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = "Download Center")
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                )
                AnimatedVisibility(
                    visible = selectedSource == null && showSourceSearch,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    OutlinedTextField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon =
                            if (filterText.isNotBlank()) {
                                {
                                    IconButton(onClick = { filterText = "" }) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                                    }
                                }
                            } else {
                                null
                            },
                        placeholder = { Text("Search sources") },
                        shape = MaterialTheme.shapes.medium,
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (selectedSource == null) {
                SavedSourcesList(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
                sources = visibleSources,
                totalCount = sources.size,
                lastOpenedSource = lastOpenedSource,
                onOpen = ::openSource,
                onRename = { renameTarget = it },
                onTogglePinned = {
                    SavedSourceStore.togglePinned(context, it.id)
                    sourceRevision += 1
                },
                onMoveUp = {
                    SavedSourceStore.moveSource(context, it.id, -1)
                    sourceRevision += 1
                },
                onMoveDown = {
                    SavedSourceStore.moveSource(context, it.id, 1)
                    sourceRevision += 1
                },
                onDelete = { deleteTarget = it },
                onOpenExternal = { source ->
                        runCatching { uriHandler.openUri(source.url) }
                            .onFailure { context.makeToast("Could not open this source") }
                    },
                )
            } else {
                SavedSourceBrowser(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
                source = selectedSource,
                title = browseTitle,
                creator = browseCreator,
                thumbnail = browseThumbnail,
                fromCache = browseFromCache,
                cacheStale = browseCacheStale,
                engineUsed = browseEngineUsed,
                items = browseItems,
                loading = browseLoading,
                errorText = browseError,
                selectedUrls = selectedUrls,
                onSelectedChange = { url, checked ->
                    if (checked) {
                        if (url !in selectedUrls) selectedUrls.add(url)
                    } else {
                        selectedUrls.remove(url)
                    }
                },
                onConfigure = ::configure,
                onQueue = { queueUrls(listOf(it)) },
                onConfigureSelected = { configureUrls(selectedUrls.toList()) },
                onQueueSelected = { queueUrls(selectedUrls.toList()) },
                onOpenGallery = { url ->
                    GalleryDlBehaviorPreference.setPendingHomeUrl(url)
                    onNavigateToGalleryDl()
                },
                onClearSelection = { selectedUrls.clear() },
                onRetry = { refreshRevision += 1 },
                onOpen = { url ->
                        runCatching { uriHandler.openUri(url) }
                            .onFailure { context.makeToast("Could not open this link") }
                    },
                onCopy = {
                    clipboard.setText(AnnotatedString(it))
                    context.makeToast("Link copied")
                    },
                )
            }
        }
    }

    if (showAddDialog) {
        AddSourceDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { url, nickname, sourceEngine ->
                val kind = SavedSourcesEngine.classifySourceUrl(url)
                if (kind == null) {
                    SavedSourcesEngine.validationMessage(url)
                } else {
                    val duplicate = SavedSourceStore.findDuplicate(context, url)
                    if (duplicate != null) {
                        "Already saved as ${duplicate.displayTitle}"
                    } else {
                        val effectiveEngine =
                            if (SavedSourcesEngine.isHentaiMangaCollectionKind(kind)) {
                                SavedSourceStore.SourceEngine.GALLERY_DL
                            } else {
                                sourceEngine
                            }
                        val source =
                            SavedSourceStore.addSource(
                                context = context,
                                url = url,
                                kind = kind,
                                customName = nickname,
                                engine = effectiveEngine,
                            )
                        sourceRevision += 1
                        showAddDialog = false
                        openSource(source)
                        null
                    }
                }
            },
        )
    }

    renameTarget?.let { source ->
        RenameSourceDialog(
            source = source,
            onDismiss = { renameTarget = null },
            onSave = { newName ->
                SavedSourceStore.renameSource(context, source.id, newName)
                sourceRevision += 1
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { source ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete saved source?") },
            text = { Text(source.displayTitle) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SavedSourceStore.deleteSource(context, source.id)
                        sourceRevision += 1
                        deleteTarget = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SavedSourcesList(
    modifier: Modifier,
    sources: List<SavedSourceStore.SavedSource>,
    totalCount: Int,
    lastOpenedSource: SavedSourceStore.SavedSource?,
    onOpen: (SavedSourceStore.SavedSource) -> Unit,
    onRename: (SavedSourceStore.SavedSource) -> Unit,
    onTogglePinned: (SavedSourceStore.SavedSource) -> Unit,
    onMoveUp: (SavedSourceStore.SavedSource) -> Unit,
    onMoveDown: (SavedSourceStore.SavedSource) -> Unit,
    onDelete: (SavedSourceStore.SavedSource) -> Unit,
    onOpenExternal: (SavedSourceStore.SavedSource) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // item {
        //     SavedSourcesIntroCard()
        // }

        if (lastOpenedSource != null) {
            item {
                ContinueSourceCard(source = lastOpenedSource, onOpen = { onOpen(lastOpenedSource) })
            }
        }

        if (sources.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                        Text(
                            if (totalCount == 0) "No Global Feed sources yet" else "No matching sources",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (totalCount == 0) {
                                "Save a YouTube channel/playlist, YT Music collection or Bilibili space/collection."
                            } else {
                                "Try another filter."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        val pinnedSources = sources.filter { it.pinned }
        val regularSources = sources.filterNot { it.pinned }

        if (pinnedSources.isNotEmpty()) {
            item { SourceSectionHeader("Pinned", pinnedSources.size) }
            items(pinnedSources, key = { "pinned:${it.id}" }) { source ->
                SavedSourceCard(
                    source = source,
                    onOpen = { onOpen(source) },
                    onRename = { onRename(source) },
                    onTogglePinned = { onTogglePinned(source) },
                    onMoveUp = { onMoveUp(source) },
                    onMoveDown = { onMoveDown(source) },
                    onDelete = { onDelete(source) },
                    onOpenExternal = { onOpenExternal(source) },
                )
            }
        }

        if (regularSources.isNotEmpty()) {
            item { SourceSectionHeader("Sources", regularSources.size) }
            items(regularSources, key = { "source:${it.id}" }) { source ->
                SavedSourceCard(
                    source = source,
                    onOpen = { onOpen(source) },
                    onRename = { onRename(source) },
                    onTogglePinned = { onTogglePinned(source) },
                    onMoveUp = { onMoveUp(source) },
                    onMoveDown = { onMoveDown(source) },
                    onDelete = { onDelete(source) },
                    onOpenExternal = { onOpenExternal(source) },
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SourceSectionHeader(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text(
                count.toString(),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SavedSourcesIntroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Icon(Icons.Outlined.PlaylistPlay, contentDescription = null)
//                Column {
//                    Text(
//                        "Global Feed",
//                        style = MaterialTheme.typography.titleMedium,
//                        fontWeight = FontWeight.SemiBold,
//                    )
//                    // Text(
//                    //     "Browse saved feeds, channels, playlists, collections and galleries.",
//                    //     style = MaterialTheme.typography.bodySmall,
//                    //     color = MaterialTheme.colorScheme.onSurfaceVariant,
//                    // )
//                }
            }
            // Text(
            //     "Supports HTTP(S) collection sources through yt-dlp or gallery-dl. Direct single-video URLs stay in Home or Kirin Search.",
            //     style = MaterialTheme.typography.bodyMedium,
            // )
        }
    }
}

@Composable
private fun ContinueSourceCard(
    source: SavedSourceStore.SavedSource,
    onOpen: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text("Continue last opened", style = MaterialTheme.typography.labelMedium)
                Text(
                    source.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SavedSourceCard(
    source: SavedSourceStore.SavedSource,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onTogglePinned: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = source.thumbnail.takeIf { it.isNotBlank() },
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (source.pinned) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = "Pinned",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        source.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "${source.kind.label} • ${source.engine.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    source.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (source.lastFetchedAt > 0L) {
                    Text(
                        "${source.itemCount} items • ${cacheFreshnessLabel(source)} • ${formatTimestamp(source.lastFetchedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box {
                IconButton(
                    onClick = {
                        menuExpanded = true
                    },
                ) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Source actions")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Open source") },
                        leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Open original") },
                        leadingIcon = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenExternal()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (source.pinned) "Unpin" else "Pin") },
                        leadingIcon = {
                            Icon(
                                if (source.pinned) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePinned()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Move up") },
                        leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onMoveUp()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Move down") },
                        leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onMoveDown()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedSourceBrowser(
    modifier: Modifier,
    source: SavedSourceStore.SavedSource,
    title: String,
    creator: String,
    thumbnail: String?,
    fromCache: Boolean,
    cacheStale: Boolean,
    engineUsed: SavedSourceStore.SourceEngine,
    items: List<SavedSourceStore.SourceItem>,
    loading: Boolean,
    errorText: String,
    selectedUrls: List<String>,
    onSelectedChange: (String, Boolean) -> Unit,
    onConfigure: (String) -> Unit,
    onQueue: (String) -> Unit,
    onConfigureSelected: () -> Unit,
    onQueueSelected: () -> Unit,
    onOpenGallery: (String) -> Unit,
    onClearSelection: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
) {
    val pageSize = 20
    val pageCount = maxOf(1, (items.size + pageSize - 1) / pageSize)
    var currentPage by rememberSaveable(source.id) { mutableIntStateOf(0) }

    LaunchedEffect(items.size, pageCount) {
        currentPage = currentPage.coerceIn(0, pageCount - 1)
    }

    val pageItems =
        remember(items, currentPage) {
            items.drop(currentPage * pageSize).take(pageSize)
        }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BrowserHeaderCard(
                source = source,
                title = title,
                creator = creator,
                thumbnail = thumbnail,
                fromCache = fromCache,
                cacheStale = cacheStale,
                itemCount = items.size,
                engineUsed = engineUsed,
            )
        }

        if (loading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Column {
                            Text("Opening source…", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Reading ${source.kind.label} with ${if (engineUsed == SavedSourceStore.SourceEngine.AUTO) source.engine.label else engineUsed.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (errorText.isNotBlank() && !loading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(errorText, color = MaterialTheme.colorScheme.onErrorContainer)
                        OutlinedButton(onClick = onRetry) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Retry")
                        }
                    }
                }
            }
        }

        if (engineUsed == SavedSourceStore.SourceEngine.GALLERY_DL && !loading) {
            item {
                FilledTonalButton(
                    onClick = { onOpenGallery(source.url) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open this source in Gallery DL")
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            if (pageCount > 1) "${items.size} items • Page ${currentPage + 1}/$pageCount" else "${items.size} items",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (selectedUrls.isNotEmpty()) {
                            Text(
                                "${selectedUrls.size} selected",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (selectedUrls.isNotEmpty() && engineUsed != SavedSourceStore.SourceEngine.GALLERY_DL) {
                            TextButton(onClick = onClearSelection) { Text("Clear") }
                            OutlinedButton(onClick = onConfigureSelected) {
                                Text("Configure ${selectedUrls.size}")
                            }
                            FilledTonalButton(onClick = onQueueSelected) {
                                Text("Queue ${selectedUrls.size}")
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
            }

            items(pageItems, key = { "${it.id}:${it.url}" }) { item ->
                SavedSourceMediaCard(
                    item = item,
                    selected = item.url in selectedUrls,
                    onSelectedChange = { onSelectedChange(item.url, it) },
                    onConfigure = { onConfigure(item.url) },
                    onQueue = { onQueue(item.url) },
                    onOpen = { onOpen(item.url) },
                    onPlay = { onOpen(item.url) },
                    onCopy = { onCopy(item.url) },
                    galleryMode = engineUsed == SavedSourceStore.SourceEngine.GALLERY_DL,
                    onGallery = { onOpenGallery(item.url) },
                )
            }

            if (pageCount > 1) {
                item {
                    GlobalFeedPageNavigation(
                        currentPage = currentPage,
                        pageCount = pageCount,
                        onPrevious = { if (currentPage > 0) currentPage -= 1 },
                        onNext = { if (currentPage < pageCount - 1) currentPage += 1 },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(22.dp)) }
    }
}

@Composable
private fun BrowserHeaderCard(
    source: SavedSourceStore.SavedSource,
    title: String,
    creator: String,
    thumbnail: String?,
    fromCache: Boolean,
    cacheStale: Boolean,
    itemCount: Int,
    engineUsed: SavedSourceStore.SourceEngine,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!thumbnail.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = null,
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Surface(
                    modifier = Modifier.size(76.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    title.ifBlank { source.displayTitle },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(creator.ifBlank { source.kind.label })
                        append(" • ")
                        append(if (engineUsed == SavedSourceStore.SourceEngine.AUTO) source.engine.label else engineUsed.label)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "$itemCount items • ${when { cacheStale -> "Stale cache"; fromCache -> "Cached"; else -> "Fresh" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SavedSourceMediaCard(
    item: SavedSourceStore.SourceItem,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onConfigure: () -> Unit,
    onQueue: () -> Unit,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
    galleryMode: Boolean = false,
    onGallery: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column {
            if (!item.thumbnail.isNullOrBlank()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                        contentScale = ContentScale.Crop,
                    )
                    if (!galleryMode) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    ) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = onSelectedChange,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                    item.durationSeconds?.let { duration ->
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f),
                        ) {
                            Text(
                                formatDuration(duration),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Preview unavailable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    item.creator.ifBlank { item.extractor },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (galleryMode) {
                        FilledTonalButton(onClick = onGallery) {
                            Text("Open in Gallery DL")
                        }
                    } else {
                        Button(onClick = onConfigure) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Configure")
                        }
                        FilledTonalButton(onClick = onQueue) { Text("Queue") }
                        TextButton(onClick = onPlay) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Play")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More actions")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open source") },
                                leadingIcon = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpen()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Copy link") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onCopy()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalFeedPageNavigation(
    currentPage: Int,
    pageCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onPrevious, enabled = currentPage > 0) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(" Prev")
            }
            Text(
                "Page ${currentPage + 1} of $pageCount",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = onNext, enabled = currentPage < pageCount - 1) {
                Text("Next ")
                Icon(Icons.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AddSourceDialog(
    onDismiss: () -> Unit,
    onAdd: (url: String, nickname: String, engine: SavedSourceStore.SourceEngine) -> String?,
) {
    var url by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var sourceEngine by remember { mutableStateOf(SavedSourceStore.SourceEngine.AUTO) }
    var engineMenuExpanded by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Global Feed Source") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Add a feed, channel, playlist, collection or gallery URL. Auto tries yt-dlp first, then gallery-dl.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorText = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Source URL") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nickname (optional)") },
                    singleLine = true,
                )
                Box {
                    OutlinedButton(onClick = { engineMenuExpanded = true }) {
                        Text("Engine: ${sourceEngine.label}")
                    }
                    DropdownMenu(
                        expanded = engineMenuExpanded,
                        onDismissRequest = { engineMenuExpanded = false },
                    ) {
                        SavedSourceStore.SourceEngine.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sourceEngine = option
                                    engineMenuExpanded = false
                                    errorText = ""
                                },
                            )
                        }
                    }
                }
                if (errorText.isNotBlank()) {
                    Text(
                        errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val error = onAdd(url.trim(), nickname.trim(), sourceEngine)
                    if (error != null) errorText = error
                },
                enabled = url.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RenameSourceDialog(
    source: SavedSourceStore.SavedSource,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(source.id) { mutableStateOf(source.customName.ifBlank { source.displayTitle }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Source") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Display name") },
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun cacheFreshnessLabel(source: SavedSourceStore.SavedSource): String {
    val age = SavedSourceStore.cacheAgeMs(source) ?: return "Not cached"
    return when {
        age <= SavedSourceStore.CACHE_MAX_AGE_MS -> "Fresh cache"
        age < 24L * 60L * 60L * 1000L -> "Cache expired"
        else -> "Old cache"
    }
}

private fun formatTimestamp(timestamp: Long): String =
    if (timestamp <= 0L) {
        "Never refreshed"
    } else {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))
    }

private fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}
