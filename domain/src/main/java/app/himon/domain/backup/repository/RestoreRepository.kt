package app.himon.domain.backup.repository

import app.himon.domain.backup.model.RestoredSeries

interface RestoreRepository {

    /**
     * Restores [entries] all together: either every one of them is restored or none is.
     */
    suspend fun restoreSeries(entries: List<RestoredSeries>)
}
