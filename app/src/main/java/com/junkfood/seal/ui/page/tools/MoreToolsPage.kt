package com.junkfood.seal.ui.page.tools

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.junkfood.seal.R
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.LocalGradientDarkMode
import com.junkfood.seal.ui.common.ThemedIconColors
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.SealDialog
import com.junkfood.seal.ui.page.tools.mangaconverter.MangaConverterPage
import com.junkfood.seal.ui.page.tools.karaoke.KaraokeVideoMakerPage
import com.junkfood.seal.ui.page.tools.karaoke.LyricsSynchronizerPage
import com.junkfood.seal.ui.page.tools.karaoke.VocalSeparatorPage
import com.junkfood.seal.ui.page.tools.mediaconverter.MediaConverterPage
import com.junkfood.seal.ui.page.tools.subtitle.SubtitleEditorPage
import com.junkfood.seal.ui.theme.GradientBrushes
import com.junkfood.seal.ui.theme.GradientDarkColors
import com.junkfood.seal.util.makeToast

private data class ToolItem(
    val id: Int,
    val titleRes: Int,
    /** One-line summary shown directly on the card. Keep this short so it never wraps/clips. */
    val shortDescRes: Int,
    /** Full description shown in the info dialog (tap the (i) icon or long-press the card). */
    val descRes: Int,
    val icon: ImageVector,
    val isComingSoon: Boolean = true,
)

/** Each tool cycles through one of these theme-derived gradient pairs for its icon badge. */
private enum class AccentStyle { PRIMARY, SECONDARY, TERTIARY }

private const val TOOL_MEDIA_CONVERTER = 6
private const val TOOL_MANGA_CONVERTER = 7
private const val TOOL_SUBTITLE_DOWNLOADER = 8
private const val TOOL_PLAYLIST_EXTRACTOR = 9
private const val TOOL_MEDIA_INSPECTOR = 10
private const val TOOL_METADATA_EDITOR = 11
private const val TOOL_CHAPTER_CLIP_MAKER = 12
private const val TOOL_VOCAL_SEPARATOR = 13
private const val TOOL_LYRICS_SYNCHRONIZER = 14
private const val TOOL_KARAOKE_VIDEO_MAKER = 15
private const val TOOL_SUBTITLE_EDITOR = 16

// Converter tools stay at the top because they are full utilities rather than small actions.
// Existing IDs remain stable so old click routing is not changed.
private val tools = listOf(
    ToolItem(
        id = TOOL_MEDIA_CONVERTER,
        titleRes = R.string.media_converter,
        shortDescRes = R.string.media_converter_short_desc,
        descRes = R.string.media_converter_desc,
        icon = Icons.Outlined.VideoLibrary,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_MANGA_CONVERTER,
        titleRes = R.string.manga_converter,
        shortDescRes = R.string.manga_converter_short_desc,
        descRes = R.string.manga_converter_desc,
        icon = Icons.Outlined.Image,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_SUBTITLE_DOWNLOADER,
        titleRes = R.string.subtitle_downloader_tool,
        shortDescRes = R.string.subtitle_downloader_tool_short_desc,
        descRes = R.string.subtitle_downloader_tool_desc,
        icon = Icons.Outlined.Subtitles,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_PLAYLIST_EXTRACTOR,
        titleRes = R.string.playlist_extractor_tool,
        shortDescRes = R.string.playlist_extractor_tool_short_desc,
        descRes = R.string.playlist_extractor_tool_desc,
        icon = Icons.Outlined.PlaylistAdd,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_MEDIA_INSPECTOR,
        titleRes = R.string.media_inspector_tool,
        shortDescRes = R.string.media_inspector_tool_short_desc,
        descRes = R.string.media_inspector_tool_desc,
        icon = Icons.Outlined.Info,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_METADATA_EDITOR,
        titleRes = R.string.metadata_editor_tool,
        shortDescRes = R.string.metadata_editor_tool_short_desc,
        descRes = R.string.metadata_editor_tool_desc,
        icon = Icons.Outlined.Description,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_CHAPTER_CLIP_MAKER,
        titleRes = R.string.chapter_clip_maker_tool,
        shortDescRes = R.string.chapter_clip_maker_tool_short_desc,
        descRes = R.string.chapter_clip_maker_tool_desc,
        icon = Icons.Outlined.VideoLibrary,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_VOCAL_SEPARATOR,
        titleRes = R.string.vocal_separator_tool,
        shortDescRes = R.string.vocal_separator_tool_short_desc,
        descRes = R.string.vocal_separator_tool_desc,
        icon = Icons.Outlined.MicOff,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_LYRICS_SYNCHRONIZER,
        titleRes = R.string.lyrics_synchronizer_tool,
        shortDescRes = R.string.lyrics_synchronizer_tool_short_desc,
        descRes = R.string.lyrics_synchronizer_tool_desc,
        icon = Icons.Outlined.Subtitles,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_KARAOKE_VIDEO_MAKER,
        titleRes = R.string.karaoke_video_maker_tool,
        shortDescRes = R.string.karaoke_video_maker_tool_short_desc,
        descRes = R.string.karaoke_video_maker_tool_desc,
        icon = Icons.Outlined.VideoLibrary,
        isComingSoon = false,
    ),
    ToolItem(
        id = 1,
        titleRes = R.string.batch_url_import,
        shortDescRes = R.string.batch_url_import_short_desc,
        descRes = R.string.batch_url_import_desc,
        icon = Icons.Outlined.PlaylistAdd,
        isComingSoon = false,
    ),
    ToolItem(
        id = 4,
        titleRes = R.string.thumbnail_download,
        shortDescRes = R.string.thumbnail_download_short_desc,
        descRes = R.string.thumbnail_download_desc,
        icon = Icons.Outlined.Image,
        isComingSoon = false,
    ),
    ToolItem(
        id = 2,
        titleRes = R.string.video_info_download,
        shortDescRes = R.string.video_info_download_short_desc,
        descRes = R.string.video_info_download_desc,
        icon = Icons.Outlined.Description,
        isComingSoon = false,
    ),
    ToolItem(
        id = 3,
        titleRes = R.string.comment_download,
        shortDescRes = R.string.comment_download_short_desc,
        descRes = R.string.comment_download_desc,
        icon = Icons.Outlined.Chat,
        isComingSoon = false,
    ),
    ToolItem(
        id = 5,
        titleRes = R.string.gallery_dl,
        shortDescRes = R.string.gallery_dl_short_desc,
        descRes = R.string.gallery_dl_desc,
        icon = Icons.Outlined.AutoAwesome,
        isComingSoon = false,
    ),
    ToolItem(
        id = TOOL_SUBTITLE_EDITOR,
        titleRes = R.string.subtitle_editor_tool,
        shortDescRes = R.string.subtitle_editor_tool_short_desc,
        descRes = R.string.subtitle_editor_tool_desc,
        icon = Icons.Outlined.Subtitles,
        isComingSoon = false,
    ),
)

private val galleryTools = tools.filter { it.id == TOOL_MANGA_CONVERTER || it.id == 5 }
private val karaokeToolIds = setOf(TOOL_VOCAL_SEPARATOR, TOOL_LYRICS_SYNCHRONIZER, TOOL_KARAOKE_VIDEO_MAKER)
private val karaokeTools = tools.filter { it.id in karaokeToolIds }
private val subtitleToolIds = setOf(TOOL_SUBTITLE_DOWNLOADER, TOOL_SUBTITLE_EDITOR)
private val subtitleTools = tools.filter { it.id in subtitleToolIds }
private val videoTools = tools.filterNot {
    it.id == TOOL_MANGA_CONVERTER || it.id == 5 || it.id in karaokeToolIds || it.id in subtitleToolIds
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreToolsPage(
    onNavigateBack: () -> Unit,
    onNavigateToBatchUrlImport: (() -> Unit)? = null,
    onNavigateToVideoInfoDownload: (() -> Unit)? = null,
    onNavigateToThumbnailDownload: (() -> Unit)? = null,
    onNavigateToCommentDownload: (() -> Unit)? = null,
    onNavigateToGalleryDl: (() -> Unit)? = null,
) {
    val rememberedToolDropdown = rememberLastPage()
    var activeConverter by remember { mutableStateOf<Int?>(null) }
    var activeUtility by remember { mutableStateOf<Int?>(null) }
    BackHandler(enabled = activeConverter != null || activeUtility != null) {
        if (activeUtility != null) activeUtility = null else activeConverter = null
    }
    when (activeUtility) {
        TOOL_SUBTITLE_DOWNLOADER -> {
            SubtitleDownloaderPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_SUBTITLE_EDITOR -> {
            SubtitleEditorPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_PLAYLIST_EXTRACTOR -> {
            PlaylistExtractorPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_MEDIA_INSPECTOR -> {
            MediaInspectorPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_METADATA_EDITOR -> {
            MetadataEditorPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_CHAPTER_CLIP_MAKER -> {
            ChapterClipMakerPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_VOCAL_SEPARATOR -> {
            VocalSeparatorPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_LYRICS_SYNCHRONIZER -> {
            LyricsSynchronizerPage(onNavigateBack = { activeUtility = null })
            return
        }
        TOOL_KARAOKE_VIDEO_MAKER -> {
            KaraokeVideoMakerPage(onNavigateBack = { activeUtility = null })
            return
        }
    }
    when (activeConverter) {
        TOOL_MEDIA_CONVERTER -> {
            MediaConverterPage(onNavigateBack = { activeConverter = null })
            return
        }
        TOOL_MANGA_CONVERTER -> {
            MangaConverterPage(onNavigateBack = { activeConverter = null })
            return
        }
    }

    val context = LocalContext.current
    val resources = LocalResources.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val isDarkTheme = LocalDarkTheme.current.isDarkTheme()
    val isGradientDark = LocalGradientDarkMode.current
    val useGradientColors = isGradientDark && isDarkTheme
    var infoDialogTool by remember { mutableStateOf<ToolItem?>(null) }
    val videoToolsExpanded =
        rememberedToolDropdown.expandedSection == MoreToolsDropdownSection.VIDEO
    val galleryToolsExpanded =
        rememberedToolDropdown.expandedSection == MoreToolsDropdownSection.GALLERY
    val karaokeToolsExpanded =
        rememberedToolDropdown.expandedSection == MoreToolsDropdownSection.KARAOKE
    val subtitleToolsExpanded =
        rememberedToolDropdown.expandedSection == MoreToolsDropdownSection.SUBTITLE

    val backgroundColor = if (useGradientColors) {
        GradientDarkColors.Background
    } else {
        MaterialTheme.colorScheme.background
    }

    fun openTool(tool: ToolItem) {
        when (tool.id) {
            TOOL_MEDIA_CONVERTER -> activeConverter = TOOL_MEDIA_CONVERTER
            TOOL_MANGA_CONVERTER -> activeConverter = TOOL_MANGA_CONVERTER
            TOOL_SUBTITLE_DOWNLOADER -> activeUtility = TOOL_SUBTITLE_DOWNLOADER
            TOOL_SUBTITLE_EDITOR -> activeUtility = TOOL_SUBTITLE_EDITOR
            TOOL_PLAYLIST_EXTRACTOR -> activeUtility = TOOL_PLAYLIST_EXTRACTOR
            TOOL_MEDIA_INSPECTOR -> activeUtility = TOOL_MEDIA_INSPECTOR
            TOOL_METADATA_EDITOR -> activeUtility = TOOL_METADATA_EDITOR
            TOOL_CHAPTER_CLIP_MAKER -> activeUtility = TOOL_CHAPTER_CLIP_MAKER
            TOOL_VOCAL_SEPARATOR -> activeUtility = TOOL_VOCAL_SEPARATOR
            TOOL_LYRICS_SYNCHRONIZER -> activeUtility = TOOL_LYRICS_SYNCHRONIZER
            TOOL_KARAOKE_VIDEO_MAKER -> activeUtility = TOOL_KARAOKE_VIDEO_MAKER
            1 -> onNavigateToBatchUrlImport?.invoke()
            2 -> onNavigateToVideoInfoDownload?.invoke()
            3 -> onNavigateToCommentDownload?.invoke()
            4 -> onNavigateToThumbnailDownload?.invoke()
            5 -> onNavigateToGalleryDl?.invoke()
            else -> {
                context.makeToast(
                    "${resources.getString(tool.titleRes)} — ${resources.getString(R.string.feature_unavailable)}"
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = stringResource(id = R.string.more_tools)) },
                navigationIcon = { BackButton(onNavigateBack) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = backgroundColor,
                    scrolledContainerColor = if (useGradientColors) {
                        GradientDarkColors.Background
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ),
            )
        },
        containerColor = backgroundColor,
    ) { paddingValues ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 176.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 4.dp,
                bottom = paddingValues.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HeroBanner(useGradientColors = useGradientColors)
            }

            item(key = "video-tools-dropdown", span = { GridItemSpan(maxLineSpan) }) {
                ToolCategoryDropdown(
                    title = "Video Tools",
                    description = "Downloads, converters and video utilities",
                    icon = Icons.Outlined.VideoLibrary,
                    toolCount = videoTools.size,
                    expanded = videoToolsExpanded,
                    useGradientColors = useGradientColors,
                    accentStyle = AccentStyle.PRIMARY,
                    onClick = { rememberedToolDropdown.toggle(MoreToolsDropdownSection.VIDEO) },
                )
            }

            if (videoToolsExpanded) {
                videoTools.forEach { tool ->
                    item(key = "video-tool-${tool.id}") {
                        val index = tools.indexOf(tool)
                        ToolCard(
                            tool = tool,
                            index = index,
                            accentStyle = AccentStyle.entries[index % AccentStyle.entries.size],
                            useGradientColors = useGradientColors,
                            onClick = { openTool(tool) },
                            onLongClick = { infoDialogTool = tool },
                            onInfoClick = { infoDialogTool = tool },
                        )
                    }
                }
            }

            item(key = "gallery-tools-dropdown", span = { GridItemSpan(maxLineSpan) }) {
                ToolCategoryDropdown(
                    title = "Gallery Tools",
                    description = "GalleryDL and image or manga utilities",
                    icon = Icons.Outlined.Image,
                    toolCount = galleryTools.size,
                    expanded = galleryToolsExpanded,
                    useGradientColors = useGradientColors,
                    accentStyle = AccentStyle.TERTIARY,
                    onClick = { rememberedToolDropdown.toggle(MoreToolsDropdownSection.GALLERY) },
                )
            }

            if (galleryToolsExpanded) {
                galleryTools.forEach { tool ->
                    item(key = "gallery-tool-${tool.id}") {
                        val index = tools.indexOf(tool)
                        ToolCard(
                            tool = tool,
                            index = index,
                            accentStyle = AccentStyle.entries[index % AccentStyle.entries.size],
                            useGradientColors = useGradientColors,
                            onClick = { openTool(tool) },
                            onLongClick = { infoDialogTool = tool },
                            onInfoClick = { infoDialogTool = tool },
                        )
                    }
                }
            }

            item(key = "karaoke-tools-dropdown", span = { GridItemSpan(maxLineSpan) }) {
                ToolCategoryDropdown(
                    title = "Karaoke Tools",
                    description = "Vocal processing, synchronized lyrics and karaoke video",
                    icon = Icons.Outlined.MusicNote,
                    toolCount = karaokeTools.size,
                    expanded = karaokeToolsExpanded,
                    useGradientColors = useGradientColors,
                    accentStyle = AccentStyle.SECONDARY,
                    showBetaBadge = true,
                    onClick = { rememberedToolDropdown.toggle(MoreToolsDropdownSection.KARAOKE) },
                )
            }

            if (karaokeToolsExpanded) {
                karaokeTools.forEach { tool ->
                    item(key = "karaoke-tool-${tool.id}") {
                        val index = tools.indexOf(tool)
                        ToolCard(
                            tool = tool,
                            index = index,
                            accentStyle = AccentStyle.entries[index % AccentStyle.entries.size],
                            useGradientColors = useGradientColors,
                            onClick = { openTool(tool) },
                            onLongClick = { infoDialogTool = tool },
                            onInfoClick = { infoDialogTool = tool },
                        )
                    }
                }
            }

            item(key = "subtitle-tools-dropdown", span = { GridItemSpan(maxLineSpan) }) {
                ToolCategoryDropdown(
                    title = "Subtitle Tools",
                    description = "Download and edit subtitle files",
                    icon = Icons.Outlined.Subtitles,
                    toolCount = subtitleTools.size,
                    expanded = subtitleToolsExpanded,
                    useGradientColors = useGradientColors,
                    accentStyle = AccentStyle.PRIMARY,
                    showBetaBadge = true,
                    onClick = { rememberedToolDropdown.toggle(MoreToolsDropdownSection.SUBTITLE) },
                )
            }

            if (subtitleToolsExpanded) {
                subtitleTools.forEach { tool ->
                    item(key = "subtitle-tool-${tool.id}") {
                        val index = tools.indexOf(tool)
                        ToolCard(
                            tool = tool,
                            index = index,
                            accentStyle = AccentStyle.entries[index % AccentStyle.entries.size],
                            useGradientColors = useGradientColors,
                            onClick = { openTool(tool) },
                            onLongClick = { infoDialogTool = tool },
                            onInfoClick = { infoDialogTool = tool },
                        )
                    }
                }
            }
        }
    }

    infoDialogTool?.let { tool ->
        SealDialog(
            onDismissRequest = { infoDialogTool = null },
            icon = { Icon(tool.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(tool.titleRes)) },
            text = { Text(stringResource(tool.descRes)) },
            confirmButton = {
                ConfirmButton(text = stringResource(R.string.got_it)) { infoDialogTool = null }
            },
        )
    }
}

@Composable
private fun HeroBanner(useGradientColors: Boolean) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "hero_alpha",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(alpha = alpha)
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (useGradientColors) {
                        GradientBrushes.Primary
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer,
                            ),
                        )
                    }
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (useGradientColors) Color.White.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.25f)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = if (useGradientColors) {
                            GradientDarkColors.OnPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.more_tools),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (useGradientColors) {
                            GradientDarkColors.OnPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.more_tools_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (useGradientColors) {
                            GradientDarkColors.OnPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolCategoryDropdown(
    title: String,
    description: String,
    icon: ImageVector,
    toolCount: Int,
    expanded: Boolean,
    useGradientColors: Boolean,
    accentStyle: AccentStyle,
    showBetaBadge: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val iconColor = accentColor(accentStyle)
    val borderColor = if (useGradientColors) {
        GradientDarkColors.GlassWhiteBorder
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val surfaceColor = if (useGradientColors) {
        GradientDarkColors.GlassSurface.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val titleColor = if (useGradientColors) {
        GradientDarkColors.OnSurface
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtleColor = if (useGradientColors) {
        GradientDarkColors.OnSurface.copy(alpha = 0.68f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconColor.copy(alpha = if (useGradientColors) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showBetaBadge) {
                        val betaColor = if (useGradientColors) {
                            Color(0xFFFF6B6B)
                        } else {
                            Color(0xFFD32F2F)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = betaColor.copy(alpha = 0.12f),
                            border = BorderStroke(0.75.dp, betaColor.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "BETA",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = betaColor,
                            )
                        }
                    }
                }
                Text(
                    text = "$description · $toolCount tools",
                    style = MaterialTheme.typography.bodySmall,
                    color = subtleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(24.dp),
            )
        }
    }
}

@Composable
private fun accentColor(style: AccentStyle): Color = when (style) {
    AccentStyle.PRIMARY -> ThemedIconColors.primary
    AccentStyle.SECONDARY -> ThemedIconColors.secondary
    AccentStyle.TERTIARY -> ThemedIconColors.tertiary
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolCard(
    tool: ToolItem,
    index: Int,
    accentStyle: AccentStyle,
    useGradientColors: Boolean,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
) {
    var visible by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val entranceSpec = tween<Float>(
        durationMillis = 380,
        delayMillis = index * 60,
        easing = FastOutSlowInEasing,
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = entranceSpec,
        label = "card_alpha",
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 20.dp,
        animationSpec = tween(
            durationMillis = 380,
            delayMillis = index * 60,
            easing = FastOutSlowInEasing,
        ),
        label = "card_offset",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "card_scale",
    )

    LaunchedEffect(Unit) { visible = true }

    val borderColor = if (useGradientColors) {
        GradientDarkColors.GlassWhiteBorder
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val surfaceColor = if (useGradientColors) {
        GradientDarkColors.GlassSurface.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val titleColor = if (useGradientColors) GradientDarkColors.OnSurface else MaterialTheme.colorScheme.onSurface
    val subtleColor = if (useGradientColors) {
        GradientDarkColors.OnSurface.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .scale(scale)
            .offset(y = offsetY)
            .graphicsLayer(alpha = alpha)
            .fillMaxWidth()
            .heightIn(min = 172.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .background(surfaceColor)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                val iconColor = accentColor(accentStyle)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconColor.copy(alpha = if (useGradientColors) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(tool.titleRes),
                        tint = subtleColor,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(tool.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.sp,
                ),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(tool.shortDescRes),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = subtleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(8.dp))

            if (tool.isComingSoon) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (useGradientColors) {
                                GradientDarkColors.GradientPrimaryStart.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.coming_soon_placeholder),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = if (useGradientColors) {
                            GradientDarkColors.GradientPrimaryEnd
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.open),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
