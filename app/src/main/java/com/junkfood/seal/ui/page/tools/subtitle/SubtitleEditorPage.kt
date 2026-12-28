package com.junkfood.seal.ui.page.tools.subtitle

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.page.tools.ConverterPreferences
import kotlinx.coroutines.launch

private enum class SubtitleEditorMenuAction {
    CLEAR,
    RESET,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleEditorPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var subtitleText by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("") }
    var originalSubtitleText by remember { mutableStateOf<String?>(null) }
    var originalFormat by remember { mutableStateOf<SubtitleFormat?>(null) }
    var format by remember { mutableStateOf(SubtitleFormat.SRT) }
    var searchText by remember { mutableStateOf("") }
    var replacementText by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var informationVisible by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<SubtitleEditorMenuAction?>(null) }
    var findReplaceExpanded by remember { mutableStateOf(false) }
    var timingExpanded by remember { mutableStateOf(true) }

    val validation = remember(subtitleText, format) {
        SubtitleDocument.validate(subtitleText, format)
    }
    val hasUnsavedChanges = originalSubtitleText != null &&
        (subtitleText != originalSubtitleText || format != originalFormat)
    val canClear = subtitleText.isNotBlank() || sourceName.isNotBlank() ||
        searchText.isNotBlank() || replacementText.isNotBlank()

    fun selectFormat(targetFormat: SubtitleFormat) {
        if (isBusy || targetFormat == format) return
        try {
            val usesStyledFormat = format == SubtitleFormat.ASS ||
                format == SubtitleFormat.SSA ||
                targetFormat == SubtitleFormat.ASS ||
                targetFormat == SubtitleFormat.SSA
            subtitleText = SubtitleDocument.convertFormat(subtitleText, format, targetFormat)
            format = targetFormat
            statusMessage = if (usesStyledFormat) {
                "Converted to " + targetFormat.extension.uppercase() +
                    ". Advanced styling and positioning may not be retained."
            } else {
                "Converted to " + targetFormat.extension.uppercase() + "."
            }
        } catch (exception: Exception) {
            dialogMessage = exception.message ?: "Unable to convert the subtitle format."
        }
    }

    fun applyTimeShift(offsetMs: Long) {
        val result = SubtitleDocument.shiftTimestamps(subtitleText, format, offsetMs)
        if (result.shiftedCueCount == 0) {
            dialogMessage = "No valid cue timestamps were found to shift."
        } else {
            subtitleText = result.content
            statusMessage = result.shiftedCueCount.toString() + " cue(s) shifted."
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
                        originalSubtitleText = file.text
                        originalFormat = detectedFormat
                        searchText = ""
                        replacementText = ""
                        statusMessage = "Loaded " + file.displayName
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

    val displayFileName = sourceName
        .substringBeforeLast('.', sourceName)
        .ifBlank { "New subtitle" } + "." + format.extension

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Subtitle Editor") },
                navigationIcon = { BackButton(onNavigateBack) },
                actions = {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            enabled = !isBusy,
                        ) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Subtitle information") },
                                onClick = {
                                    menuExpanded = false
                                    informationVisible = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Clear editor") },
                                enabled = canClear && !isBusy,
                                onClick = {
                                    menuExpanded = false
                                    pendingAction = SubtitleEditorMenuAction.CLEAR
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Reset changes") },
                                enabled = hasUnsavedChanges && !isBusy,
                                onClick = {
                                    menuExpanded = false
                                    pendingAction = SubtitleEditorMenuAction.RESET
                                },
                            )
                        }
                    }
                },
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Subtitles,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            displayFileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (validation.isValid) {
                                "Valid · " + validation.cueCount + " cues"
                            } else if (subtitleText.isBlank()) {
                                "No subtitle loaded"
                            } else {
                                validation.message
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (validation.isValid) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SubtitleFormat.entries.forEach { option ->
                    val buttonModifier = Modifier.weight(1f)
                    if (option == format) {
                        Button(
                            onClick = { selectFormat(option) },
                            enabled = !isBusy,
                            modifier = buttonModifier,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        ) {
                            Text(option.extension.uppercase(), maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectFormat(option) },
                            enabled = !isBusy,
                            modifier = buttonModifier,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        ) {
                            Text(option.extension.uppercase(), maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        openLauncher.launch(arrayOf("text/*", "application/octet-stream"))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open subtitle", maxLines = 1)
                }
                Button(
                    onClick = {
                        val baseName = sourceName
                            .substringBeforeLast('.', sourceName)
                            .ifBlank { "subtitle" }
                        saveLauncher.launch(baseName + "." + format.extension)
                    },
                    enabled = !isBusy && subtitleText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save As", maxLines = 1)
                }
            }

            Button(
                onClick = {
                    val baseName = sourceName
                        .substringBeforeLast('.', sourceName)
                        .ifBlank { "subtitle" }
                    coroutineScope.launch {
                        isBusy = true
                        statusMessage = null
                        try {
                            val output = SubtitleFileIO.writeToOutputDirectory(
                                context,
                                baseName + "." + format.extension,
                                subtitleText,
                            )
                            statusMessage = "Saved to " + output.absolutePath
                        } catch (exception: Exception) {
                            dialogMessage = exception.message ?: "Unable to export the subtitle file."
                        } finally {
                            isBusy = false
                        }
                    }
                },
                enabled = !isBusy && subtitleText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Export subtitle", maxLines = 1)
            }

            Text(
                "Output folder: " + ConverterPreferences.subtitleDirectory().absolutePath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Subtitle content",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            format.extension.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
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
                        color = if (validation.isValid) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    TextButton(
                        onClick = { findReplaceExpanded = !findReplaceExpanded },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Find & replace",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(if (findReplaceExpanded) "−" else "+")
                        }
                    }
                    if (findReplaceExpanded) {
                        Spacer(Modifier.height(8.dp))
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
                                statusMessage = replacementCount.toString() + " replacement(s) made."
                            },
                            enabled = !isBusy && searchText.isNotEmpty() && subtitleText.contains(searchText),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Replace all")
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    TextButton(
                        onClick = { timingExpanded = !timingExpanded },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Timing adjustment",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(if (timingExpanded) "−" else "+")
                        }
                    }
                    if (timingExpanded) {
                        Text(
                            "Adjust subtitle timing by a specific amount.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { applyTimeShift(-250L) },
                                enabled = !isBusy && validation.cueCount > 0,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("−250 ms", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { applyTimeShift(250L) },
                                enabled = !isBusy && validation.cueCount > 0,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("+250 ms", maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { applyTimeShift(-1_000L) },
                                enabled = !isBusy && validation.cueCount > 0,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("−1 sec", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { applyTimeShift(1_000L) },
                                enabled = !isBusy && validation.cueCount > 0,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("+1 sec", maxLines = 1)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    try {
                        subtitleText = SubtitleDocument.appendCue(subtitleText, format)
                        statusMessage = "A new cue was appended."
                    } catch (exception: Exception) {
                        dialogMessage = exception.message ?: "Unable to add a subtitle cue."
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("＋  Add subtitle cue", maxLines = 1)
            }

            statusMessage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (informationVisible) {
        AlertDialog(
            onDismissRequest = { informationVisible = false },
            title = { Text("Subtitle information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("File: " + (sourceName.ifBlank { "New document" }))
                    Text("Working format: " + format.extension.uppercase())
                    Text("Cues: " + validation.cueCount)
                    Text("Validation: " + validation.message)
                    Text("Output folder: " + ConverterPreferences.subtitleDirectory().absolutePath)
                }
            },
            confirmButton = {
                TextButton(onClick = { informationVisible = false }) {
                    Text("OK")
                }
            },
        )
    }

    pendingAction?.let { action ->
        val isClear = action == SubtitleEditorMenuAction.CLEAR
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(if (isClear) "Clear subtitle editor?" else "Reset changes?") },
            text = {
                Text(
                    if (isClear) {
                        "This clears the current text and file name from the editor. The original file on storage will not be changed."
                    } else {
                        "This restores the subtitle text and format from the moment the file was opened. Your current edits will be discarded."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (action) {
                            SubtitleEditorMenuAction.CLEAR -> {
                                subtitleText = ""
                                sourceName = ""
                                originalSubtitleText = null
                                originalFormat = null
                                searchText = ""
                                replacementText = ""
                                statusMessage = "Editor cleared."
                            }

                            SubtitleEditorMenuAction.RESET -> {
                                val restoredText = originalSubtitleText
                                val restoredFormat = originalFormat
                                if (restoredText != null && restoredFormat != null) {
                                    subtitleText = restoredText
                                    format = restoredFormat
                                    searchText = ""
                                    replacementText = ""
                                    statusMessage = "Original subtitle restored."
                                }
                            }
                        }
                        pendingAction = null
                    },
                ) {
                    Text(if (isClear) "Clear" else "Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    dialogMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { dialogMessage = null },
            title = { Text("Subtitle Editor") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { dialogMessage = null }) {
                    Text("OK")
                }
            },
        )
    }
}
