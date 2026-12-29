package com.junkfood.seal.ui.page.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.junkfood.seal.R
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.PreferenceItem
import com.junkfood.seal.ui.component.PreferenceSubtitle
import com.junkfood.seal.util.AppIconManager
import com.junkfood.seal.util.AppIconVariant
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppIconPreferences(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val iconUpdatedMessage = stringResource(R.string.app_icon_updated)
    val iconUpdateFailedMessage = stringResource(R.string.app_icon_update_failed)
    val supportsColorVariants = AppIconManager.supportsColorVariants(Build.VERSION.SDK_INT)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedVariant by remember(context) {
        mutableStateOf(AppIconManager.selectedVariant(context))
    }
    var showIconInfo by remember { mutableStateOf(false) }
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            rememberTopAppBarState(),
            canScroll = { true },
        )
    val iconInfoText =
        when {
            supportsColorVariants -> stringResource(R.string.app_icon_legacy_hint)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                listOf(
                    stringResource(R.string.app_icon_system_desc),
                    stringResource(R.string.app_icon_system_steps),
                    stringResource(R.string.app_icon_info_system_theme_note),
                ).joinToString("\n\n")
            else -> stringResource(R.string.app_icon_unavailable_desc)
        }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text(text = stringResource(R.string.app_icon)) },
                navigationIcon = { BackButton(onNavigateBack) },
                actions = {
                    IconButton(onClick = { showIconInfo = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.app_icon_info_title),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = contentPadding,
        ) {
            if (supportsColorVariants) {
                item {
                    PreferenceSubtitle(text = stringResource(R.string.app_icon_choose_header))
                }
                item {
                    Text(
                        text = stringResource(R.string.app_icon_legacy_hint),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(AppIconVariant.entries.size) { index ->
                    val variant = AppIconVariant.entries[index]
                    PreferenceItem(
                        title = stringResource(variant.titleRes),
                        description = stringResource(variant.descriptionRes),
                        leadingIcon = {
                            Image(
                                painter = painterResource(variant.previewRes),
                                contentDescription = stringResource(variant.titleRes),
                                modifier =
                                    Modifier
                                        .padding(start = 4.dp, end = 12.dp)
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        },
                        trailingIcon =
                            if (selectedVariant == variant) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = stringResource(R.string.checked),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else {
                                null
                            },
                        onClick = {
                            val selected = AppIconManager.select(context, variant.id)
                            if (selected) selectedVariant = variant
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (selected) iconUpdatedMessage else iconUpdateFailedMessage
                                )
                            }
                        },
                    )
                }
                item { Spacer(modifier = Modifier.size(12.dp)) }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PreferenceSubtitle(text = stringResource(R.string.app_icon_system_title))
                }
                item {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_ocean_preview),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(20.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_icon_system_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.app_icon_system_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    Text(
                        text = stringResource(R.string.app_icon_system_steps),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    PreferenceSubtitle(text = stringResource(R.string.app_icon_unavailable_title))
                }
                item {
                    Text(
                        text = stringResource(R.string.app_icon_unavailable_desc),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showIconInfo) {
        AlertDialog(
            onDismissRequest = { showIconInfo = false },
            title = { Text(stringResource(R.string.app_icon_info_title)) },
            text = { Text(iconInfoText) },
            confirmButton = {
                TextButton(onClick = { showIconInfo = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}
