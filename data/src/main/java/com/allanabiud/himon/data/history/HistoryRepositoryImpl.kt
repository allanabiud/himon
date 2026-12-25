package com.allanabiud.himon.data.history

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.Database
import com.allanabiud.himon.data.subscribeToList
import com.allanabiud.himon.domain.history.model.History
import com.allanabiud.himon.domain.history.model.HistoryUpdate
import com.allanabiud.himon.domain.history.model.HistoryWithRelations
import com.allanabiud.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import logcat.LogPriority

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class HistoryRepositoryImpl(
    private val database: Database,
) : HistoryRepository {

    override fun getHistory(query: String): Flow<List<HistoryWithRelations>> {
        return database.historyViewQueries
            .history(query, HistoryMapper::mapHistoryWithRelations)
            .subscribeToList()
    }

    override suspend fun getLastHistory(): HistoryWithRelations? {
        return database.historyViewQueries
            .getLatestHistory(HistoryMapper::mapHistoryWithRelations)
            .awaitAsOneOrNull()
    }

    override fun getUnfinished(limit: Long): Flow<List<History>> {
        return database.historyQueries
            .getUnfinished(limit, HistoryMapper::mapHistory)
            .subscribeToList()
    }

    override suspend fun getTotalReadDuration(): Long {
        return database.historyQueries
            .getReadDuration()
            .awaitAsOne()
    }

    override suspend fun getHistoryBySeriesId(seriesId: Long): List<History> {
        return database.historyQueries
            .getHistoryBySeriesId(seriesId, HistoryMapper::mapHistory)
            .awaitAsList()
    }

    override suspend fun getHistoryBySeriesIds(seriesIds: List<Long>): Map<Long, List<History>> {
        return database.historyQueries
            .getHistoryBySeriesIds(seriesIds) { seriesId, id, issueId, readAt, readDuration ->
                seriesId to HistoryMapper.mapHistory(id, issueId, readAt, readDuration)
            }
            .awaitAsList()
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun resetHistory(historyId: Long) {
        try {
            database.historyQueries.resetHistoryById(historyId)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun resetHistoryBySeriesId(seriesId: Long) {
        try {
            database.historyQueries.resetHistoryBySeriesId(seriesId)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun deleteAllHistory(): Boolean {
        return try {
            database.historyQueries.removeAllHistory()
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
            false
        }
    }

    override suspend fun deleteResetHistory() {
        database.historyQueries.removeResettedHistory()
    }

    override suspend fun upsertHistory(historyUpdate: HistoryUpdate) {
        try {
            database.historyQueries.upsert(
                issueId = historyUpdate.issueId,
                readAt = historyUpdate.readAt,
                readDuration = historyUpdate.sessionReadDuration,
            )
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }
}
