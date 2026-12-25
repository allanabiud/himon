package app.himon.domain.history.repository

import app.himon.domain.history.model.History
import app.himon.domain.history.model.HistoryUpdate
import app.himon.domain.history.model.HistoryWithRelations
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {

    fun getHistory(query: String): Flow<List<HistoryWithRelations>>

    suspend fun getLastHistory(): HistoryWithRelations?

    fun getUnfinished(limit: Long): Flow<List<History>>

    suspend fun getTotalReadDuration(): Long

    suspend fun getHistoryBySeriesId(seriesId: Long): List<History>

    suspend fun getHistoryBySeriesIds(seriesIds: List<Long>): Map<Long, List<History>>

    suspend fun resetHistory(historyId: Long)

    suspend fun resetHistoryBySeriesId(seriesId: Long)

    suspend fun deleteAllHistory(): Boolean

    suspend fun deleteResetHistory()

    suspend fun upsertHistory(historyUpdate: HistoryUpdate)
}
