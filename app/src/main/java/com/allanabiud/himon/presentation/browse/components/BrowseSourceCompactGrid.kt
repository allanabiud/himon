package com.allanabiud.himon.presentation.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesCover
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.library.components.CommonSeriesItemDefaults
import com.allanabiud.himon.presentation.library.components.SeriesCompactGridItem
import kotlinx.coroutines.flow.StateFlow

@Composable
fun BrowseSourceCompactGrid(
    seriesList: LazyPagingItems<StateFlow<Series>>,
    columns: GridCells,
    showTitle: Boolean,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
) {
    LazyVerticalGrid(
        columns = columns,
        contentPadding = contentPadding + PaddingValues(CommonSeriesItemDefaults.GridPadding),
        verticalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridVerticalSpacer),
        horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
    ) {
        if (seriesList.loadState.prepend is LoadState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceLoadingItem()
            }
        }

        items(count = seriesList.itemCount) { index ->
            val series by seriesList[index]?.collectAsState() ?: return@items
            BrowseSourceCompactGridItem(
                series = series,
                showTitle = showTitle,
                isSelected = series.id in selection,
                onClick = { onSeriesClick(series) },
                onLongClick = { onSeriesLongClick(series) },
            )
        }

        if (seriesList.loadState.refresh is LoadState.Loading || seriesList.loadState.append is LoadState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceLoadingItem()
            }
        }
    }
}

@Composable
internal fun BrowseSourceCompactGridItem(
    series: Series,
    showTitle: Boolean,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = onClick,
) {
    SeriesCompactGridItem(
        title = series.title.takeIf { showTitle },
        coverData = SeriesCover(
            seriesId = series.id,
            sourceId = series.source,
            isSeriesFavorite = series.favorite,
            url = series.thumbnailUrl,
            lastModified = series.coverLastModified,
        ),
        coverAlpha = if (series.favorite) CommonSeriesItemDefaults.BrowseFavoriteCoverAlpha else 1f,
        coverBadgeStart = {
            InLibraryBadge(enabled = series.favorite)
        },
        isSelected = isSelected,
        onLongClick = onLongClick,
        onClick = onClick,
    )
}
