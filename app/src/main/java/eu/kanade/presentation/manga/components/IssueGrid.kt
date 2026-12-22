package eu.kanade.presentation.manga.components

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
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import mihon.icons.materialsymbols.roundedfilled.Circle
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.selectedBackground

private val IssueGridMinCellWidth = 116.dp
private const val READ_COVER_ALPHA = 0.5f
private const val DOWNLOAD_BACKGROUND_ALPHA = 0.8f

private const val ISSUE_GRID_MIN_COLUMNS = 2
private const val ISSUE_GRID_MAX_COLUMNS = 4
private const val ISSUE_GRID_MAX_COLUMNS_TABLET = 5

internal fun issueGridColumnChoices(isTabletUi: Boolean): IntRange =
    ISSUE_GRID_MIN_COLUMNS..(if (isTabletUi) ISSUE_GRID_MAX_COLUMNS_TABLET else ISSUE_GRID_MAX_COLUMNS)

internal fun issueGridColumns(width: Dp): Int = (width / IssueGridMinCellWidth).toInt().coerceAtLeast(
    ISSUE_GRID_MIN_COLUMNS,
)

/**
 * Splits the list into rows of up to [columns] issues, with each missing issues divider on a row of its own.
 */
internal fun List<ChapterList>.toIssueGridRows(columns: Int): List<List<ChapterList>> {
    val rows = mutableListOf<MutableList<ChapterList>>()
    forEach { item ->
        val row = rows.lastOrNull()
        if (item is ChapterList.Item && row != null && row.size < columns && row.last() is ChapterList.Item) {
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
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
    onDownloadClick: ((ChapterDownloadAction) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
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
                        .padding(4.dp),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Check,
                        contentDescription = stringResource(MR.strings.read),
                        modifier = Modifier
                            .padding(2.dp)
                            .size(16.dp),
                    )
                }
            }
            if (bookmark) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                        contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                        modifier = Modifier
                            .padding(2.dp)
                            .size(16.dp),
                    )
                }
            }
            if (onDownloadClick != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = DOWNLOAD_BACKGROUND_ALPHA),
                ) {
                    ChapterDownloadIndicator(
                        enabled = downloadIndicatorEnabled,
                        downloadStateProvider = downloadStateProvider,
                        downloadProgressProvider = downloadProgressProvider,
                        onClick = onDownloadClick,
                    )
                }
            }
        }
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
