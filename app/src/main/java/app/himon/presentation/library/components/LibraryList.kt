package app.himon.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.himon.domain.library.model.LibrarySeries
import app.himon.domain.series.model.SeriesCover
import app.himon.presentation.core.components.FastScrollLazyColumn
import app.himon.presentation.core.util.plus
import app.himon.ui.library.LibraryItem

@Composable
internal fun LibraryList(
    items: List<LibraryItem>,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    onClick: (LibrarySeries) -> Unit,
    onLongClick: (LibrarySeries) -> Unit,
    onClickContinueReading: ((LibrarySeries) -> Unit)?,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    FastScrollLazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding + PaddingValues(vertical = 8.dp),
    ) {
        item {
            if (!searchQuery.isNullOrEmpty()) {
                GlobalSearchItem(
                    modifier = Modifier.fillMaxWidth(),
                    searchQuery = searchQuery,
                    onClick = onGlobalSearchClicked,
                )
            }
        }

        items(
            items = items,
            contentType = { "library_list_item" },
        ) { libraryItem ->
            val series = libraryItem.librarySeries.series
            SeriesListItem(
                isSelected = series.id in selection,
                title = series.title,
                coverData = SeriesCover(
                    seriesId = series.id,
                    sourceId = series.source,
                    isSeriesFavorite = series.favorite,
                    url = series.thumbnailUrl,
                    lastModified = series.coverLastModified,
                ),
                badge = {
                    DownloadsBadge(count = libraryItem.badges.downloadCount)
                    UnreadBadge(count = libraryItem.badges.unreadCount)
                    SourceBadge(source = libraryItem.badges.source)
                    LanguageBadge(sourceLanguage = libraryItem.badges.sourceLanguage)
                },
                onLongClick = { onLongClick(libraryItem.librarySeries) },
                onClick = { onClick(libraryItem.librarySeries) },
                onClickContinueReading = if (onClickContinueReading != null && libraryItem.unreadCount > 0) {
                    { onClickContinueReading(libraryItem.librarySeries) }
                } else {
                    null
                },
            )
        }
    }
}
