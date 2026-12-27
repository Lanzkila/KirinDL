package com.junkfood.seal.ui.page.tools.subtitle

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.SealDialog
import com.junkfood.seal.ui.page.tools.ConverterPreferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleEditorPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var subtitleText by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(SubtitleFormat.SRT) }
    var searchText by remember { mutableStateOf("") }
    var replacementText by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }

    val validation = remember(subtitleText, format) {
        SubtitleDocument.validate(subtitleText, format)
    }
    val applyTimeShift: (Long) -> Unit = { offsetMs ->
        val result = SubtitleDocument.shiftTimestamps(subtitleText, format, offsetMs)
        if (result.shiftedCueCount == 0) {
            dialogMessage = "No valid cue timestamps were found to shift."
        } else {
            subtitleText = result.content
            statusMessage = "${result.shiftedCueCount} cue(s) shifted."
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isBusy = true
                statusMessage = null
                try {
                    val file = SubtitleFileIO.read(context, uri)
                    val detectedFormat = SubtitleFormat.fromFileName(file.displayName)
                    if (detectedFormat == null) {
                        dialogMessage = "Unsupported file type. Choose an SRT, VTT, ASS or SSA subtitle file."
                    } else {
                        subtitleText = file.text
                        sourceName = file.displayName
                        format = detectedFormat
                        statusMessage = "Loaded ${file.displayName}"
                    }
                } catch (exception: Exception) {
                    dialogMessage = exception.message ?: "Unable to read the selected subtitle file."
                } finally {
                    isBusy = false
                }
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isBusy = true
                statusMessage = null
                try {
                    SubtitleFileIO.write(context, uri, subtitleText)
                    statusMessage = "Subtitle file saved successfully."
                } catch (exception: Exception) {
                    dialogMessage = exception.message ?: "Unable to save the subtitle file."
                } finally {
                    isBusy = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Subtitle Editor") },
                navigationIcon = { BackButton(onNavigateBack) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 12.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Edit local SRT, WebVTT, ASS or SSA subtitle files. Imported files are never changed in place.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { openLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open subtitle")
                }
                Button(
                    onClick = {
                        val baseName = sourceName
                            .substringBeforeLast('.', sourceName)
                            .ifBlank { "subtitle" }
                        val suggestedName = "$baseName.${format.extension}"
                        coroutineScope.launch {
                            isBusy = true
                            statusMessage = null
                            try {
                                val output = SubtitleFileIO.writeToOutputDirectory(
                                    context,
                                    suggestedName,
                                    subtitleText,
                                )
                                statusMessage = "Saved to ${output.absolutePath}"
                            } catch (exception: Exception) {
                                dialogMessage = exception.message ?: "Unable to export the subtitle file."
                            } finally {
                                isBusy = false
                            }
                        }
                    },
                    enabled = !isBusy && subtitleText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Export to Subtitle Tools")
                }
            }
            OutlinedButton(
                onClick = {
                    val suggestedName = sourceName.substringBeforeLast('.', "subtitle") +
                        ".${format.extension}"
                    saveLauncher.launch(suggestedName)
                },
                enabled = !isBusy && subtitleText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save As…")
            }
            Text(
                "Output folder: " + ConverterPreferences.subtitleDirectory().absolutePath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (sourceName.isNotBlank()) {
                Text(
                    "Source: $sourceName · ${format.extension.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "New document · SRT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text("Subtitle content", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = subtitleText,
                onValueChange = {
                    subtitleText = it
                    statusMessage = null
                },
                label = { Text("Subtitle source") },
                placeholder = { Text("Add or paste subtitle entries here…") },
                minLines = 12,
                maxLines = 24,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                validation.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (validation.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(4.dp))
            Text("Find and replace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                label = { Text("Find text") },
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = replacementText,
                onValueChange = { replacementText = it },
                label = { Text("Replace with") },
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val replacementCount = subtitleText.split(searchText).size - 1
                    subtitleText = subtitleText.replace(searchText, replacementText)
                    statusMessage = "$replacementCount replacement(s) made."
                },
                enabled = !isBusy && searchText.isNotEmpty() && subtitleText.contains(searchText),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Replace all")
            }

            Spacer(Modifier.height(4.dp))
            Text("Timing adjustment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Shift every cue's start and end time together. Values below zero are clamped to the beginning of the timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { applyTimeShift(-250L) },
                    enabled = !isBusy && validation.cueCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("−250 ms")
                }
                OutlinedButton(
                    onClick = { applyTimeShift(250L) },
                    enabled = !isBusy && validation.cueCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+250 ms")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { applyTimeShift(-1_000L) },
                    enabled = !isBusy && validation.cueCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("−1 second")
                }
                OutlinedButton(
                    onClick = { applyTimeShift(1_000L) },
                    enabled = !isBusy && validation.cueCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+1 second")
                }
            }
            OutlinedButton(
                onClick = {
                    subtitleText = SubtitleDocument.appendCue(subtitleText, format)
                    statusMessage = "A new cue was appended."
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add subtitle cue")
            }

            statusMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }

    dialogMessage?.let { message ->
        SealDialog(
            onDismissRequest = { dialogMessage = null },
            icon = { Icon(Icons.Outlined.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Subtitle Editor") },
            text = { Text(message) },
            confirmButton = { ConfirmButton(text = "OK") { dialogMessage = null } },
        )
    }
}
