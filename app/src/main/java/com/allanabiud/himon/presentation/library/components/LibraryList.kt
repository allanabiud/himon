package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.SeriesCover
import com.allanabiud.himon.presentation.core.components.FastScrollLazyColumn
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.ui.library.LibraryItem

@Composable
internal fun LibraryList(
    items: List<LibraryItem>,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    continueReading: (@Composable (Modifier) -> Unit)?,
    onClick: (LibrarySeries) -> Unit,
    onLongClick: (LibrarySeries) -> Unit,
    onClickContinueReading: ((LibrarySeries) -> Unit)?,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    FastScrollLazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding + PaddingValues(vertical = ListPadding),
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

        if (continueReading != null) {
            item(contentType = "library_continue_reading_item") {
                continueReading(Modifier.ignorePadding(top = ListPadding).padding(bottom = ContinueReadingBottomGap))
            }
        }

        itemsIndexed(
            items = items,
            contentType = { _, _ -> "library_list_item" },
        ) { index, libraryItem ->
            val series = libraryItem.librarySeries.series
            SeriesListItem(
                index = index,
                count = items.size,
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

private val ListPadding = 8.dp
