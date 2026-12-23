package app.himon.domain.issue.interactor

import app.himon.domain.library.service.LibraryPreferences
import app.himon.domain.series.interactor.GetFavorites
import app.himon.domain.series.interactor.SetSeriesIssueFlags
import app.himon.domain.series.model.Series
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
