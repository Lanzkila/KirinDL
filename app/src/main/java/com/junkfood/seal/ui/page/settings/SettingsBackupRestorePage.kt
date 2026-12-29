package com.junkfood.seal.ui.page.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.junkfood.seal.R
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.util.SettingsBackupFile
import com.junkfood.seal.util.SettingsBackupSummary
import com.junkfood.seal.util.SettingsBackupUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupRestorePage(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingBackup by remember { mutableStateOf<SettingsBackupFile?>(null) }
    var pendingSummary by remember { mutableStateOf<SettingsBackupSummary?>(null) }

    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    errorMessage = null
                    statusMessage = null
                    try {
                        val summary =
                            withContext(Dispatchers.IO) {
                                val backup = SettingsBackupUtil.createBackup(context)
                                SettingsBackupUtil.writeBackup(context, uri, backup).getOrThrow()
                                SettingsBackupUtil.summary(backup)
                            }
                        statusMessage =
                            "Backup saved: ${summary.preferenceCount} settings, " +
                                "${summary.commandTemplateCount} command templates and " +
                                "${summary.shortcutCount} shortcuts."
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "Could not create the settings backup."
                    } finally {
                        isBusy = false
                    }
                }
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    isBusy = true
                    errorMessage = null
                    statusMessage = null
                    try {
                        val backup =
                            withContext(Dispatchers.IO) {
                                SettingsBackupUtil.readBackup(context, uri).getOrThrow()
                            }
                        pendingBackup = backup
                        pendingSummary = SettingsBackupUtil.summary(backup)
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "Could not read this settings backup."
                    } finally {
                        isBusy = false
                    }
                }
            }
        }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings_backup_restore)) },
                navigationIcon = { BackButton(onNavigateBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.settings_backup_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = {
                    val timestamp =
                        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                    exportLauncher.launch("KirinDL-settings-$timestamp.json")
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.material3.Icon(Icons.Outlined.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.settings_backup_create),
                )
            }

            OutlinedButton(
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/json", "text/plain")
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.material3.Icon(
                    Icons.Outlined.FolderOpen,
                    contentDescription = null,
                )
                Text(
                    stringResource(R.string.settings_backup_restore),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.padding(vertical = 4.dp))
            }

            statusMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            errorMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.settings_backup_scope_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val backupToRestore = pendingBackup
    val summary = pendingSummary
    if (backupToRestore != null && summary != null) {
        AlertDialog(
            onDismissRequest = {
                pendingBackup = null
                pendingSummary = null
            },
            title = { Text(stringResource(R.string.settings_backup_restore_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This backup contains ${summary.preferenceCount} settings, " +
                            "${summary.commandTemplateCount} command templates and " +
                            "${summary.shortcutCount} shortcuts (created with KirinDL ${summary.appVersion})."
                    )
                    Text(stringResource(R.string.settings_backup_restore_warning))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        pendingBackup = null
                        pendingSummary = null
                        scope.launch {
                            isBusy = true
                            errorMessage = null
                            statusMessage = null
                            try {
                                val result =
                                    withContext(Dispatchers.IO) {
                                        SettingsBackupUtil.restoreBackup(context, backupToRestore)
                                    }
                                result.onSuccess { restored ->
                                    AppCompatDelegate.setApplicationLocales(
                                        LocaleListCompat.forLanguageTags(backupToRestore.appLocaleTags)
                                    )
                                    statusMessage =
                                        "Restored ${restored.restoredPreferenceCount} settings. " +
                                            "Added ${restored.addedCommandTemplates} command templates and " +
                                            "${restored.addedShortcuts} shortcuts."
                                }.onFailure { error ->
                                    errorMessage =
                                        error.message ?: "Could not restore the settings backup."
                                }
                            } catch (error: Exception) {
                                errorMessage = error.message ?: "Could not restore the settings backup."
                            } finally {
                                isBusy = false
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.settings_backup_restore_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingBackup = null
                        pendingSummary = null
                    },
                    enabled = !isBusy,
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
