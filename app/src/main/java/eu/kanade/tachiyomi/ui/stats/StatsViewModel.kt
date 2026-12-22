package eu.kanade.tachiyomi.ui.stats

import androidx.compose.ui.util.fastDistinctBy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.core.util.fastCountNot
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.tachiyomi.data.download.DownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tachiyomi.domain.history.interactor.GetTotalReadDuration
import tachiyomi.domain.library.model.LibrarySeries
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.SERIES_HAS_UNREAD
import tachiyomi.domain.library.service.LibraryPreferences.Companion.SERIES_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.SERIES_NON_READ
import tachiyomi.domain.series.interactor.GetLibrarySeries
import tachiyomi.domain.series.model.SeriesStatus
import tachiyomi.source.local.isLocal

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class StatsViewModel(
    private val downloadManager: DownloadManager,
    private val getLibrarySeries: GetLibrarySeries,
    private val getTotalReadDuration: GetTotalReadDuration,
    private val preferences: LibraryPreferences,
) : ViewModel() {

    val state: StateFlow<StatsScreenState>
        field = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val librarySeries = getLibrarySeries.await()

            val distinctLibrarySeries = librarySeries.fastDistinctBy { it.id }

            val overviewStatData = StatsData.Overview(
                librarySeriesCount = distinctLibrarySeries.size,
                completedSeriesCount = distinctLibrarySeries.count {
                    it.series.status == SeriesStatus.COMPLETED && it.unreadCount == 0L
                },
                totalReadDuration = getTotalReadDuration.await(),
            )

            val titlesStatData = StatsData.Titles(
                globalUpdateItemCount = getGlobalUpdateItemCount(librarySeries),
                startedSeriesCount = distinctLibrarySeries.count { it.hasStarted },
                localSeriesCount = distinctLibrarySeries.count { it.series.isLocal() },
            )

            val issuesStatData = StatsData.Issues(
                totalIssueCount = distinctLibrarySeries.sumOf { it.totalIssues }.toInt(),
                readIssueCount = distinctLibrarySeries.sumOf { it.readCount }.toInt(),
                downloadCount = downloadManager.getDownloadCount(),
            )

            state.update {
                StatsScreenState.Success(
                    overview = overviewStatData,
                    titles = titlesStatData,
                    issues = issuesStatData,
                )
            }
        }
    }

    private fun getGlobalUpdateItemCount(librarySeries: List<LibrarySeries>): Int {
        val includedCategories = preferences.updateCategories.get().map { it.toLong() }
        val excludedCategories = preferences.updateCategoriesExclude.get().map { it.toLong() }
        val updateRestrictions = preferences.autoUpdateSeriesRestrictions.get()

        return librarySeries.filter {
            val included = includedCategories.isEmpty() || it.categories.intersect(includedCategories).isNotEmpty()
            val excluded = it.categories.intersect(excludedCategories).isNotEmpty()
            included && !excluded
        }
            .fastCountNot {
                (SERIES_NON_COMPLETED in updateRestrictions && it.series.status == SeriesStatus.COMPLETED) ||
                    (SERIES_HAS_UNREAD in updateRestrictions && it.unreadCount != 0L) ||
                    (SERIES_NON_READ in updateRestrictions && it.totalIssues > 0 && !it.hasStarted)
            }
    }
}
