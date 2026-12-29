package com.junkfood.seal.ui.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text

/**
 * Compact Settings header with the page title beside the back button.
 *
 * Existing settings actions and scroll behaviour can be supplied without changing
 * the title/navigation layout between the root page and nested settings pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactSettingsTopAppBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = { BackButton(onClick = onBack) },
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}
