package com.allanabiud.himon.data.backup.restore.restorers

import com.allanabiud.himon.data.backup.models.BackupCategory
import com.allanabiud.himon.data.backup.models.BackupSeries
import com.allanabiud.himon.domain.backup.model.RestoredHistory
import com.allanabiud.himon.domain.backup.model.RestoredSeries
import com.allanabiud.himon.domain.backup.repository.RestoreRepository
import com.allanabiud.himon.domain.category.interactor.GetCategories
import dev.zacsweers.metro.Inject

@Inject
class SeriesRestorer(
    private val restoreRepository: RestoreRepository,
    private val getCategories: GetCategories,
) {

    /**
     * Restores [backupSeriesList] all together, so either every one of them is restored or none is.
     */
    suspend fun restore(
        backupSeriesList: List<BackupSeries>,
        backupCategories: List<BackupCategory>,
    ) {
        val dbCategoriesByName = getCategories.await().associateBy { it.name }
        val backupCategoriesByOrder = backupCategories.associateBy { it.order }

        val entries = backupSeriesList.map { backupSeries ->
            RestoredSeries(
                series = backupSeries.getSeriesImpl(),
                issues = backupSeries.issues.map { it.toIssueImpl() },
                categoryIds = backupSeries.categories.mapNotNull { backupCategoryOrder ->
                    backupCategoriesByOrder[backupCategoryOrder]?.let { backupCategory ->
                        dbCategoriesByName[backupCategory.name]?.id
                    }
                },
                history = backupSeries.history.map {
                    val history = it.getHistoryImpl()
                    RestoredHistory(it.url, history.readAt, history.readDuration)
                },
                excludedScanlators = backupSeries.excludedScanlators,
            )
        }

        restoreRepository.restoreSeries(entries)
    }
}
