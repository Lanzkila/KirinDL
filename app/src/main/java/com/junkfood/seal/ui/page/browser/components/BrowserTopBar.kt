package com.junkfood.seal.ui.page.browser.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.junkfood.seal.R

/** Browser title and shortcuts to the browser library. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowserTopBar(
    pageTitle: String,
    currentUrl: String,
    isBookmarked: Boolean,
    onClose: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShowHistory: () -> Unit,
    onShowBookmarks: () -> Unit,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = pageTitle.ifBlank { stringResource(R.string.browser) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = currentUrl,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
            }
        },
        actions = {
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(
                        if (isBookmarked) R.string.browser_remove_bookmark else R.string.browser_add_bookmark,
                    ),
                )
            }
            IconButton(onClick = onShowHistory) {
                Icon(Icons.Outlined.History, contentDescription = stringResource(R.string.browser_history))
            }
            IconButton(onClick = onShowBookmarks) {
                Icon(Icons.Outlined.Bookmarks, contentDescription = stringResource(R.string.browser_bookmarks))
            }
        },
    )
}
