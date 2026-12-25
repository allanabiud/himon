package com.allanabiud.himon.domain.history.interactor

import com.allanabiud.himon.domain.history.model.History
import com.allanabiud.himon.domain.history.model.HistoryWithRelations
import com.allanabiud.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetHistory(
    private val repository: HistoryRepository,
) {

    suspend fun await(seriesId: Long): List<History> {
        return repository.getHistoryBySeriesId(seriesId)
    }

    suspend fun awaitLastOpenedIssueId(seriesId: Long): Long? {
        return await(seriesId)
            .filter { it.readAt != null }
            .maxByOrNull { it.readAt!! }
            ?.issueId
    }

    fun subscribe(query: String): Flow<List<HistoryWithRelations>> {
        return repository.getHistory(query)
    }
}
