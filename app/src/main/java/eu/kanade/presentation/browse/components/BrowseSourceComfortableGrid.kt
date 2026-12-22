package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import eu.kanade.presentation.library.components.CommonSeriesItemDefaults
import eu.kanade.presentation.library.components.SeriesComfortableGridItem
import kotlinx.coroutines.flow.StateFlow
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.SeriesCover
import tachiyomi.presentation.core.util.plus

@Composable
fun BrowseSourceComfortableGrid(
    seriesList: LazyPagingItems<StateFlow<Series>>,
    columns: GridCells,
    contentPadding: PaddingValues,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
) {
    LazyVerticalGrid(
        columns = columns,
        contentPadding = contentPadding + PaddingValues(8.dp),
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
            BrowseSourceComfortableGridItem(
                series = series,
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
private fun BrowseSourceComfortableGridItem(
    series: Series,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = onClick,
) {
    SeriesComfortableGridItem(
        title = series.title,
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
        onLongClick = onLongClick,
        onClick = onClick,
    )
}
