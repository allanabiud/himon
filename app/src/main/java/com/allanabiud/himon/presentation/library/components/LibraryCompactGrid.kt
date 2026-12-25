package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.SeriesCover
import com.allanabiud.himon.ui.library.LibraryItem

@Composable
internal fun LibraryCompactGrid(
    items: List<LibraryItem>,
    showTitle: Boolean,
    columns: Int,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    continueReading: (@Composable (Modifier) -> Unit)?,
    onClick: (LibrarySeries) -> Unit,
    onLongClick: (LibrarySeries) -> Unit,
    onClickContinueReading: ((LibrarySeries) -> Unit)?,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    LazyLibraryGrid(
        modifier = Modifier.fillMaxSize(),
        columns = columns,
        contentPadding = contentPadding,
    ) {
        globalSearchItem(searchQuery, onGlobalSearchClicked)
        continueReadingSection(continueReading)

        items(
            items = items,
            contentType = { "library_compact_grid_item" },
        ) { libraryItem ->
            val series = libraryItem.librarySeries.series
            SeriesCompactGridItem(
                isSelected = series.id in selection,
                title = series.title.takeIf { showTitle },
                coverData = SeriesCover(
                    seriesId = series.id,
                    sourceId = series.source,
                    isSeriesFavorite = series.favorite,
                    url = series.thumbnailUrl,
                    lastModified = series.coverLastModified,
                ),
                coverBadgeStart = {
                    DownloadsBadge(count = libraryItem.badges.downloadCount)
                    UnreadBadge(count = libraryItem.badges.unreadCount)
                },
                coverBadgeEnd = {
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
