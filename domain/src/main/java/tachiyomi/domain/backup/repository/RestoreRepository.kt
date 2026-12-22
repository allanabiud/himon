package tachiyomi.domain.backup.repository

import tachiyomi.domain.backup.model.RestoredSeries

interface RestoreRepository {

    /**
     * Restores [entries] all together: either every one of them is restored or none is.
     */
    suspend fun restoreSeries(entries: List<RestoredSeries>)
}
