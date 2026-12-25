package com.allanabiud.himon.domain.history.repository

import com.allanabiud.himon.domain.history.model.History
import com.allanabiud.himon.domain.history.model.HistoryUpdate
import com.allanabiud.himon.domain.history.model.HistoryWithRelations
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
