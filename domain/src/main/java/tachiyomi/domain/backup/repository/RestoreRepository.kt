package tachiyomi.domain.backup.repository

import tachiyomi.domain.backup.model.RestoredManga

interface RestoreRepository {

    /**
     * Restores [entries] all together: either every one of them is restored or none is.
     */
    suspend fun restoreManga(entries: List<RestoredManga>)
}
