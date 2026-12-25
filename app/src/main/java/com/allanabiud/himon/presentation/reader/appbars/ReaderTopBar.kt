package com.allanabiud.himon.presentation.reader.appbars

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.ArrowBack
import com.allanabiud.himon.icons.materialsymbols.rounded.Bookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.MoreVert
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Bookmark
import com.allanabiud.himon.presentation.components.DropdownMenu
import com.allanabiud.himon.presentation.core.i18n.stringResource

@Composable
fun ReaderTopBar(
    seriesTitle: String?,
    issueTitle: String?,
    navigateUp: () -> Unit,
    onClickTitle: (() -> Unit)?,
    bookmarked: Boolean,
    onToggleBookmarked: (() -> Unit)?,
    onOpenPageActions: () -> Unit,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ReaderBarColor,
    ) {
        Row(
            modifier = Modifier
                .height(ReaderBarHeight)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = navigateUp) {
                Icon(
                    imageVector = MaterialSymbols.AutoMirroredRounded.ArrowBack,
                    contentDescription = stringResource(MR.strings.action_bar_up_description),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .then(if (onClickTitle != null) Modifier.clickable(onClick = onClickTitle) else Modifier)
                    .padding(horizontal = 8.dp),
            ) {
                Text(
                    text = seriesTitle.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (issueTitle != null) {
                    Text(
                        text = issueTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (onToggleBookmarked != null) {
                IconButton(onClick = onToggleBookmarked) {
                    Icon(
                        imageVector = if (bookmarked) {
                            MaterialSymbols.RoundedFilled.Bookmark
                        } else {
                            MaterialSymbols.Rounded.Bookmark
                        },
                        contentDescription = stringResource(
                            if (bookmarked) MR.strings.action_remove_bookmark else MR.strings.action_bookmark,
                        ),
                    )
                }
            }
            OverflowMenu(
                actions = listOfNotNull(
                    stringResource(MR.strings.action_page_actions) to onOpenPageActions,
                    onOpenInBrowser?.let { stringResource(MR.strings.action_open_in_browser) to it },
                    onShare?.let { stringResource(MR.strings.action_share) to it },
                ),
            )
        }
    }
}

@Composable
private fun OverflowMenu(actions: List<Pair<String, () -> Unit>>) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            )
        }
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            actions.forEach { (title, onClick) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        isExpanded = false
                        onClick()
                    },
                )
            }
        }
    }
}
