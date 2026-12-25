package com.allanabiud.himon.presentation.series.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Check
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Bookmark
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Circle
import com.allanabiud.himon.presentation.core.components.material.DISABLED_ALPHA
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.selectedBackground
import com.allanabiud.himon.presentation.library.components.CoverTextOverlay
import com.allanabiud.himon.ui.series.IssueList

private val IssueGridMinCellWidth = 116.dp
private const val READ_COVER_ALPHA = 0.5f
private const val DOWNLOAD_BACKGROUND_ALPHA = 0.8f

private const val ISSUE_GRID_MIN_COLUMNS = 2

internal fun issueGridColumns(width: Dp): Int = (width / IssueGridMinCellWidth).toInt().coerceAtLeast(
    ISSUE_GRID_MIN_COLUMNS,
)

/**
 * Splits the list into rows of up to [columns] issues, with each missing issues divider on a row of its own.
 */
internal fun List<IssueList>.toIssueGridRows(columns: Int): List<List<IssueList>> {
    val rows = mutableListOf<MutableList<IssueList>>()
    forEach { item ->
        val row = rows.lastOrNull()
        if (item is IssueList.Item && row != null && row.size < columns && row.last() is IssueList.Item) {
            row += item
        } else {
            rows += mutableListOf(item)
        }
    }
    return rows
}

@Composable
fun <T> IssueGridRow(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // With the padding of the items, as far apart as covers are in the library
            .padding(horizontal = 8.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            Box(modifier = Modifier.weight(1f)) { content(item) }
        }
        repeat(columns - items.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun IssueGridItem(
    displayMode: LibraryDisplayMode,
    cover: @Composable (Modifier) -> Unit,
    title: String,
    readProgress: String?,
    read: Boolean,
    bookmark: Boolean,
    selected: Boolean,
    downloadIndicatorEnabled: Boolean,
    downloadStateProvider: () -> Download.State,
    downloadProgressProvider: () -> Int,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    onDownloadClick: ((IssueDownloadAction) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .selectedBackground(selected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(4.dp),
    ) {
        Box {
            cover(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (read) READ_COVER_ALPHA else 1f),
            )
            if (read) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Check,
                        contentDescription = stringResource(MR.strings.read),
                        modifier = Modifier
                            .padding(4.dp)
                            .size(16.dp),
                    )
                }
            }
            if (bookmark) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                        contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                        modifier = Modifier
                            .padding(4.dp)
                            .size(16.dp),
                    )
                }
            }
            val downloadIndicator: (@Composable () -> Unit)? = onDownloadClick?.let { onClick ->
                {
                    Surface(
                        modifier = Modifier.padding(4.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = DOWNLOAD_BACKGROUND_ALPHA),
                    ) {
                        IssueDownloadIndicator(
                            enabled = downloadIndicatorEnabled,
                            downloadStateProvider = downloadStateProvider,
                            downloadProgressProvider = downloadProgressProvider,
                            onClick = onClick,
                        )
                    }
                }
            }
            if (displayMode == LibraryDisplayMode.CompactGrid) {
                CoverTextOverlay(title = title, action = downloadIndicator)
            } else {
                Box(modifier = Modifier.align(Alignment.BottomEnd)) { downloadIndicator?.invoke() }
            }
        }
        if (displayMode != LibraryDisplayMode.ComfortableGrid) return@Column
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!read) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Circle,
                        contentDescription = stringResource(MR.strings.unread),
                        modifier = Modifier.size(8.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = LocalContentColor.current.copy(alpha = if (read) DISABLED_ALPHA else 1f),
                )
            }
            if (readProgress != null) {
                Text(
                    text = readProgress,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = LocalContentColor.current.copy(alpha = DISABLED_ALPHA),
                )
            }
        }
    }
}
