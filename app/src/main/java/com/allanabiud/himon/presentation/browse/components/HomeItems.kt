package com.allanabiud.himon.presentation.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.KeyboardArrowRight
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.library.components.CommonSeriesItemDefaults
import com.allanabiud.himon.presentation.library.components.GridItemSelectable
import com.allanabiud.himon.presentation.series.components.IssueCover
import com.allanabiud.himon.presentation.series.components.SeriesCover
import com.allanabiud.himon.presentation.series.issueTitle
import com.allanabiud.himon.source.model.Shelf
import java.text.NumberFormat
import com.allanabiud.himon.domain.series.model.SeriesCover as SeriesCoverModel

@Composable
internal fun HomeHeader(title: String, modifier: Modifier = Modifier, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) { Text(stringResource(MR.strings.home_see_all)) }
        }
    }
}

@Composable
internal fun RecentSeriesItem(
    series: Series,
    issue: Issue?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    GridItemSelectable(
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier.width(RecentCoverWidth),
    ) {
        Column {
            val shape = CommonSeriesItemDefaults.CoverShape
            if (issue != null) {
                IssueCover(series = series, issue = issue, modifier = Modifier.fillMaxWidth(), shape = shape)
            } else {
                SeriesCover.Book(data = series, modifier = Modifier.fillMaxWidth(), shape = shape)
            }
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                Text(
                    text = series.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                )
                if (issue != null) {
                    Text(
                        text = issueTitle(series, issue),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LibraryCard(library: Shelf, sourceId: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(GroupedRows.CornerSize))
            .background(GroupedRows.rowColor)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val covers = library.covers
            if (covers.size == 2) {
                FannedCover(covers[1], sourceId, Modifier.offset(x = 26.dp, y = 20.dp).rotate(5f))
                FannedCover(covers[0], sourceId, Modifier.offset(x = (-26).dp, y = 20.dp).rotate(-5f))
            } else {
                covers.getOrNull(1)?.let {
                    FannedCover(it, sourceId, Modifier.offset(x = (-44).dp, y = 20.dp).rotate(-8f))
                }
                covers.getOrNull(2)?.let { FannedCover(it, sourceId, Modifier.offset(x = 44.dp, y = 20.dp).rotate(8f)) }
                covers.firstOrNull()?.let { FannedCover(it, sourceId, Modifier.offset(y = 16.dp)) }
            }
        }
        ShelfTitle(
            shelf = library,
            modifier = Modifier
                .fillMaxWidth()
                .background(GroupedRows.rowColor)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun FannedCover(url: String, sourceId: Long, modifier: Modifier) {
    ShelfCover(url, sourceId, modifier.width(74.dp))
}

@Composable
internal fun FolderRow(folder: Shelf, sourceId: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(FolderHeight)
            .clip(CommonSeriesItemDefaults.CoverShape)
            .background(GroupedRows.rowColor)
            .clickable(onClick = onClick)
            .padding(end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(92.dp)) {
            folder.covers.withIndex().reversed().forEach { (index, url) ->
                ShelfCover(url, sourceId, Modifier.offset(x = 17.dp * index).height(FolderHeight))
            }
        }
        ShelfTitle(folder, Modifier.weight(1f))
        Icon(
            imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Outlined, as covers overlap here. */
@Composable
private fun ShelfCover(url: String, sourceId: Long, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    SeriesCover.Book(
        data = SeriesCoverModel(
            seriesId = -1,
            sourceId = sourceId,
            isSeriesFavorite = false,
            url = url,
            lastModified = null,
        ),
        modifier = modifier
            .clip(shape)
            .background(GroupedRows.rowColor)
            .border(2.dp, GroupedRows.rowColor, shape),
        shape = shape,
    )
}

@Composable
private fun ShelfTitle(shelf: Shelf, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = shelf.listing.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = pluralStringResource(
                MR.plurals.num_series,
                shelf.count,
                NumberFormat.getInstance().format(shelf.count),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
internal fun ShelfRow(title: String, count: Int, icon: ImageVector, onClick: () -> Unit) {
    SettingsRow(
        label = title,
        icon = icon,
        onClick = onClick,
        trailing = {
            Text(
                text = NumberFormat.getInstance().format(count),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}

private val RecentCoverWidth = 112.dp
private val FolderHeight = 88.dp
