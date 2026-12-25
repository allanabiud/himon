package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class SetSeriesIssueFlags(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun awaitSetDownloadedFilter(series: Series, flag: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = series.issueFlags.setFlag(flag, Series.ISSUE_DOWNLOADED_MASK)
            },
        )
    }

    suspend fun awaitSetUnreadFilter(series: Series, flag: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = series.issueFlags.setFlag(flag, Series.ISSUE_UNREAD_MASK)
            },
        )
    }

    suspend fun awaitSetBookmarkFilter(series: Series, flag: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = series.issueFlags.setFlag(flag, Series.ISSUE_BOOKMARKED_MASK)
            },
        )
    }

    suspend fun awaitSetDisplayMode(series: Series, flag: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = series.issueFlags.setFlag(flag, Series.ISSUE_DISPLAY_MASK)
            },
        )
    }

    suspend fun awaitSetIssueLayout(series: Series, flag: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = series.issueFlags.setFlag(flag, Series.ISSUE_LAYOUT_MASK)
            },
        )
    }

    suspend fun awaitSetSortingModeOrFlipOrder(series: Series, flag: Long): Boolean {
        val newFlags = series.issueFlags.let {
            if (series.sorting == flag) {
                // Just flip the order
                val orderFlag = if (series.sortDescending()) {
                    Series.ISSUE_SORT_ASC
                } else {
                    Series.ISSUE_SORT_DESC
                }
                it.setFlag(orderFlag, Series.ISSUE_SORT_DIR_MASK)
            } else {
                // Set new flag with ascending order
                it
                    .setFlag(flag, Series.ISSUE_SORTING_MASK)
                    .setFlag(Series.ISSUE_SORT_ASC, Series.ISSUE_SORT_DIR_MASK)
            }
        }
        return seriesRepository.update(
            SeriesUpdate(series.id) {
                issueFlags = newFlags
            },
        )
    }

    suspend fun awaitSetAllFlags(
        seriesIds: List<Long>,
        unreadFilter: Long,
        downloadedFilter: Long,
        bookmarkedFilter: Long,
        sortingMode: Long,
        sortingDirection: Long,
        displayMode: Long,
        issueLayout: Long,
    ): Boolean {
        val flags = 0L.setFlag(unreadFilter, Series.ISSUE_UNREAD_MASK)
            .setFlag(downloadedFilter, Series.ISSUE_DOWNLOADED_MASK)
            .setFlag(bookmarkedFilter, Series.ISSUE_BOOKMARKED_MASK)
            .setFlag(sortingMode, Series.ISSUE_SORTING_MASK)
            .setFlag(sortingDirection, Series.ISSUE_SORT_DIR_MASK)
            .setFlag(displayMode, Series.ISSUE_DISPLAY_MASK)
            .setFlag(issueLayout, Series.ISSUE_LAYOUT_MASK)
        return seriesRepository.updateAll(seriesIds.map { SeriesUpdate(it) { issueFlags = flags } })
    }

    private fun Long.setFlag(flag: Long, mask: Long): Long {
        return this and mask.inv() or (flag and mask)
    }
}
