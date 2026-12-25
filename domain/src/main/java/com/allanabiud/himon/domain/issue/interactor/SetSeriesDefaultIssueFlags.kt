package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetFavorites
import com.allanabiud.himon.domain.series.interactor.SetSeriesIssueFlags
import com.allanabiud.himon.domain.series.model.Series
import dev.zacsweers.metro.Inject

@Inject
class SetSeriesDefaultIssueFlags(
    private val libraryPreferences: LibraryPreferences,
    private val setSeriesIssueFlags: SetSeriesIssueFlags,
    private val getFavorites: GetFavorites,
) {

    suspend fun await(series: Series) {
        setDefaultFlags(listOf(series.id))
    }

    suspend fun awaitAll() {
        setDefaultFlags(getFavorites.await().map { it.id })
    }

    private suspend fun setDefaultFlags(seriesIds: List<Long>) {
        with(libraryPreferences) {
            setSeriesIssueFlags.awaitSetAllFlags(
                seriesIds = seriesIds,
                unreadFilter = filterIssueByRead.get(),
                downloadedFilter = filterIssueByDownloaded.get(),
                bookmarkedFilter = filterIssueByBookmarked.get(),
                sortingMode = sortIssueBySourceOrNumber.get(),
                sortingDirection = sortIssueByAscendingOrDescending.get(),
                displayMode = displayIssueByNameOrNumber.get(),
                issueLayout = issueLayout.get(),
            )
        }
    }
}
