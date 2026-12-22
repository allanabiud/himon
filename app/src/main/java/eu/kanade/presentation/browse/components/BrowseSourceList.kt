package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import eu.kanade.presentation.library.components.CommonSeriesItemDefaults
import eu.kanade.presentation.library.components.SeriesListItem
import kotlinx.coroutines.flow.StateFlow
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.SeriesCover
import tachiyomi.presentation.core.util.plus

@Composable
fun BrowseSourceList(
    seriesList: LazyPagingItems<StateFlow<Series>>,
    contentPadding: PaddingValues,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
) {
    LazyColumn(
        contentPadding = contentPadding + PaddingValues(vertical = 8.dp),
    ) {
        item {
            if (seriesList.loadState.prepend is LoadState.Loading) {
                BrowseSourceLoadingItem()
            }
        }

        items(count = seriesList.itemCount) { index ->
            val series by seriesList[index]?.collectAsState() ?: return@items
            BrowseSourceListItem(
                series = series,
                onClick = { onSeriesClick(series) },
                onLongClick = { onSeriesLongClick(series) },
            )
        }

        item {
            if (seriesList.loadState.refresh is LoadState.Loading || seriesList.loadState.append is LoadState.Loading) {
                BrowseSourceLoadingItem()
            }
        }
    }
}

@Composable
private fun BrowseSourceListItem(
    series: Series,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = onClick,
) {
    SeriesListItem(
        title = series.title,
        coverData = SeriesCover(
            seriesId = series.id,
            sourceId = series.source,
            isSeriesFavorite = series.favorite,
            url = series.thumbnailUrl,
            lastModified = series.coverLastModified,
        ),
        coverAlpha = if (series.favorite) CommonSeriesItemDefaults.BrowseFavoriteCoverAlpha else 1f,
        badge = {
            InLibraryBadge(enabled = series.favorite)
        },
        onLongClick = onLongClick,
        onClick = onClick,
    )
}
