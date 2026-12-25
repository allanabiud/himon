package com.allanabiud.himon.domain.history.interactor

import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.history.repository.HistoryRepository
import com.allanabiud.himon.domain.issue.interactor.GetIssue
import com.allanabiud.himon.domain.series.interactor.GetSeries
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Inject
class GetUnfinishedIssues(
    private val historyRepository: HistoryRepository,
    private val getIssue: GetIssue,
    private val getSeries: GetSeries,
) {

    /**
     * The issues left partway, with the one opened last first.
     */
    fun subscribe(): Flow<List<UnfinishedIssue>> {
        return historyRepository.getUnfinished(MAX_ISSUES)
            .map { history ->
                history.mapNotNull {
                    val issue = getIssue.await(it.issueId) ?: return@mapNotNull null
                    val series = getSeries.await(issue.seriesId) ?: return@mapNotNull null
                    UnfinishedIssue(series, issue)
                }
            }
            .distinctUntilChanged()
    }

    private companion object {
        // Of all categories together
        const val MAX_ISSUES = 60L
    }
}
