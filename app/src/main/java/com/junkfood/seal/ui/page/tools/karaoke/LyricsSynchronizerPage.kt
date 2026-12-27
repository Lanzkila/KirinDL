package com.junkfood.seal.ui.page.tools.karaoke

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.page.tools.ConverterPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSynchronizerPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel = remember { LyricsSynchronizerViewModel() }
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) { onDispose { viewModel.close() } }

    var newTimestamp by remember { mutableStateOf("00:00.00") }
    var newLyric by remember { mutableStateOf("") }
    var formatMenuExpanded by remember { mutableStateOf(false) }

    val openPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.load(context, it) }
    }
    val savePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let { viewModel.save(context, it) }
    }
    val parsed = remember(state.lyricsText) {
        runCatching { KaraokeLyrics.parse(state.lyricsText) }.getOrNull()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lyrics Synchronizer") },
                navigationIcon = { BackButton(onNavigateBack) },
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
                    "LRC lyric editor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Import or create timed lyrics. Supports LRC, SRT, VTT, ASS and SSA. Subtitle styling and original cue end times are not retained in the lyric editor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            openPicker.launch(
                                arrayOf(
                                    "text/*",
                                    "application/octet-stream",
                                    "application/x-subrip",
                                    "application/x-ass",
                                )
                            )
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Import")
                    }
                    Button(
                        onClick = { viewModel.saveToOutputDirectory(context) },
                        enabled = parsed != null && !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export to Subtitle Tools")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val baseName = state.sourceName
                            .substringBeforeLast('.', state.sourceName)
                            .ifBlank { "lyrics" }
                        savePicker.launch("$baseName.${state.outputFormat.extension}")
                    },
                    enabled = parsed != null && !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save As…")
                }
                Text(
                    "Output folder: " + ConverterPreferences.subtitleDirectory().absolutePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        "Export format",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(
                            onClick = { formatMenuExpanded = true },
                            enabled = !state.isBusy,
                        ) {
                            Text(state.outputFormat.label)
                        }
                        DropdownMenu(
                            expanded = formatMenuExpanded,
                            onDismissRequest = { formatMenuExpanded = false },
                        ) {
                            LyricsSubtitleFormat.entries.forEach { format ->
                                DropdownMenuItem(
                                    text = { Text(format.label) },
                                    onClick = {
                                        viewModel.setOutputFormat(format)
                                        formatMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (state.sourceName.isNotBlank()) {
                    Text(
                        "File: " + state.sourceName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = state.lyricsText,
                    onValueChange = viewModel::setDraft,
                    label = { Text("Timed lyric content (LRC editor)") },
                    enabled = !state.isBusy,
                    minLines = 7,
                    maxLines = 16,
                    modifier = Modifier.fillMaxWidth(),
                )
                parsed?.let {
                    Text(
                        it.lines.size.toString() + " timed lyric lines",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                HorizontalDivider()
                Text(
                    "Add a lyric line",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = newTimestamp,
                    onValueChange = { newTimestamp = it },
                    label = { Text("Timestamp (mm:ss.xx)") },
                    singleLine = true,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newLyric,
                    onValueChange = { newLyric = it },
                    label = { Text("Lyric text") },
                    singleLine = true,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        viewModel.addLine(newTimestamp, newLyric)
                        if (newLyric.isNotBlank()) newLyric = ""
                    },
                    enabled = !state.isBusy && newLyric.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add line")
                }
            }

            item {
                HorizontalDivider()
                Text(
                    "Timing adjustment",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Shift all lyric timestamps together. Negative values move lyrics earlier; positive values move them later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.shiftOffset(-250L) },
                        enabled = parsed != null && !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("−250 ms")
                    }
                    OutlinedButton(
                        onClick = { viewModel.shiftOffset(250L) },
                        enabled = parsed != null && !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+250 ms")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.shiftOffset(-1_000L) },
                        enabled = parsed != null && !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("−1 second")
                    }
                    OutlinedButton(
                        onClick = { viewModel.shiftOffset(1_000L) },
                        enabled = parsed != null && !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+1 second")
                    }
                }
                Spacer(Modifier.height(4.dp))
                state.message?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                state.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (state.isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                parsed?.let { document ->
                    HorizontalDivider()
                    Text(
                        "Preview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    document.lines.take(8).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                KaraokeLyrics.formatTimestamp(line.timestampMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(line.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (document.lines.size > 8) {
                        Text(
                            "And " + (document.lines.size - 8) + " more lines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}