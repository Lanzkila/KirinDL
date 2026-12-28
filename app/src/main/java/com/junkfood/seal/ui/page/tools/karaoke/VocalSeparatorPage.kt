package com.junkfood.seal.ui.page.tools.karaoke

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
fun VocalSeparatorPage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel = remember { VocalSeparatorViewModel() }
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) { onDispose { viewModel.close() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.setInput(context, it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vocal Separator") },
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
                    "Separation engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                SeparatorEngineDropdown(
                    selected = state.engine,
                    enabled = !state.isRunning,
                    onSelected = viewModel::setEngine,
                )
                Text(
                    when (state.engine) {
                        VocalSeparatorEngine.STANDARD ->
                            "Standard uses FFmpeg stereo center processing. Center-panned instruments may also be reduced; this is a fast effect, not full vocal isolation."
                        VocalSeparatorEngine.AI_DEMUCS ->
                            "Demucs AI separates vocals, drums, bass and other instruments. It is CPU-intensive, supports tracks up to 15 minutes, and extracts its bundled 169 MB model to private storage on first use. Requires Android 8.0+."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("audio/*")) },
                    enabled = !state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.input == null) "Select audio" else "Change audio")
                }
                state.input?.let {
                    Text(
                        it.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SeparatorModeDropdown(
                    selected = state.mode,
                    enabled = !state.isRunning,
                    onSelected = viewModel::setMode,
                )
                SeparatorFormatDropdown(
                    selected = state.format,
                    enabled = !state.isRunning,
                    onSelected = viewModel::setFormat,
                )
                Text(
                    if (state.format.isLossless) {
                        "Lossless output. Separation quality depends on the selected engine."
                    } else {
                        "Compressed output preset. Separation quality depends on the selected engine."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Output: " + ConverterPreferences.karaokeDirectory().absolutePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                HorizontalDivider()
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
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                state.outputPath?.let {
                    Text("Saved: " + it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                if (state.isRunning) {
                    OutlinedButton(
                        onClick = viewModel::cancel,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Cancel processing")
                    }
                } else {
                    Button(
                        onClick = { viewModel.start(context) },
                        enabled = state.input != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Process audio")
                    }
                }
            }
        }
    }
}


@Composable
private fun SeparatorEngineDropdown(
    selected: VocalSeparatorEngine,
    enabled: Boolean,
    onSelected: (VocalSeparatorEngine) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text("Engine", style = MaterialTheme.typography.labelMedium)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(selected.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                VocalSeparatorEngine.entries.forEach { engine ->
                    val supported = engine != VocalSeparatorEngine.AI_DEMUCS ||
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    DropdownMenuItem(
                        text = { Text(engine.label) },
                        enabled = supported,
                        onClick = {
                            expanded = false
                            if (supported) onSelected(engine)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SeparatorFormatDropdown(
    selected: VocalOutputFormat,
    enabled: Boolean,
    onSelected: (VocalOutputFormat) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text("Output format", style = MaterialTheme.typography.labelMedium)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(selected.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                VocalOutputFormat.entries.forEach { format ->
                    DropdownMenuItem(
                        text = { Text(format.label) },
                        onClick = {
                            expanded = false
                            onSelected(format)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SeparatorModeDropdown(
    selected: VocalSeparationMode,
    enabled: Boolean,
    onSelected: (VocalSeparationMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text("Output mode", style = MaterialTheme.typography.labelMedium)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(selected.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                VocalSeparationMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.label) },
                        onClick = {
                            expanded = false
                            onSelected(mode)
                        },
                    )
                }
            }
        }
    }
}