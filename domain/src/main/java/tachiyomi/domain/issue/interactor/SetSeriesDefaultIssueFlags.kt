package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.series.interactor.GetFavorites
import tachiyomi.domain.series.interactor.SetSeriesIssueFlags
import tachiyomi.domain.series.model.Series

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
