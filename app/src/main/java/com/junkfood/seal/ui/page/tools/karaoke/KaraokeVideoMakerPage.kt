package com.junkfood.seal.ui.page.tools.karaoke

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.page.tools.ConverterPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaraokeVideoMakerPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel = remember { KaraokeVideoViewModel() }
    val state by viewModel.state.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    DisposableEffect(viewModel) { onDispose { viewModel.close() } }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.setAudio(context, it) }
    }
    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.loadLyrics(context, it) }
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.setBackground(context, it) }
    }
    val lyricsReady = remember(state.lyricsText) {
        runCatching { KaraokeLyrics.parse(state.lyricsText) }.isSuccess
    }
    val hasSelections = state.audio != null ||
        state.background != null ||
        state.lyricsText.isNotBlank() ||
        state.isLoadingLyrics ||
        state.outputPath != null ||
        state.errorMessage != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Karaoke Video Maker") },
                navigationIcon = { BackButton(onNavigateBack) },
                actions = {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            enabled = !state.isRunning,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Clear audio") },
                                enabled = state.audio != null && !state.isRunning,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.clearAudio()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Clear lyrics") },
                                enabled = (
                                    state.lyricsText.isNotBlank() ||
                                        state.isLoadingLyrics ||
                                        state.lyricsName.isNotBlank()
                                ) && !state.isRunning,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.clearLyrics()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Use default background") },
                                enabled = state.background != null && !state.isRunning,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.clearBackground()
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Reset all selections") },
                                enabled = hasSelections && !state.isRunning,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.resetSelections()
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Create a lyric video",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Choose an audio track and an LRC file. A background image is optional; when omitted, " +
                        "KirinDL creates a plain dark background. Lyrics are synchronized line-by-line, " +
                        "not word-by-word.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    enabled = !state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.audio == null) "Select audio" else "Change audio")
                }
                state.audio?.let {
                    Text(
                        it.name,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { lyricsPicker.launch(arrayOf("text/*", "application/octet-stream")) },
                    enabled = !state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            state.isLoadingLyrics -> "Loading lyrics..."
                            state.lyricsText.isBlank() -> "Select LRC lyrics"
                            else -> "Change LRC lyrics"
                        },
                    )
                }
                state.lyricsName.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { backgroundPicker.launch(arrayOf("image/*")) },
                    enabled = !state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (state.background == null) {
                            "Choose background image (optional)"
                        } else {
                            "Change background image"
                        },
                    )
                }
                state.background?.let {
                    Text(
                        it.name,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OutlinedButton(
                        onClick = viewModel::clearBackground,
                        enabled = !state.isRunning,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Use default background")
                    }
                }
                Text(
                    "Output: " + ConverterPreferences.karaokeDirectory().absolutePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                HorizontalDivider()
                if (state.isLoadingLyrics) {
                    Text(
                        "Loading and validating LRC lyrics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (state.isRunning || state.progress != null) {
                    Text(
                        state.stage,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.detail.isNotBlank()) {
                        Text(
                            state.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    state.progress?.let {
                        LinearProgressIndicator(
                            progress = { it.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                state.errorMessage?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.outputPath?.let {
                    Text(
                        "Saved: " + it,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (state.isRunning) {
                    OutlinedButton(
                        onClick = viewModel::cancel,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Cancel rendering")
                    }
                } else {
                    Button(
                        onClick = { viewModel.create(context) },
                        enabled = state.audio != null && lyricsReady && !state.isLoadingLyrics,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Create karaoke MP4")
                    }
                }
            }
        }
    }
}
