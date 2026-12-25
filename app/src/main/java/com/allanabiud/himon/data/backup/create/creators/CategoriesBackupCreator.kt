package com.allanabiud.himon.data.backup.create.creators

import com.allanabiud.himon.data.backup.models.BackupCategory
import com.allanabiud.himon.data.backup.models.backupCategoryMapper
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.model.Category
import dev.zacsweers.metro.Inject

@Inject
class CategoriesBackupCreator(
    private val getCategories: GetCategories,
) {

    suspend operator fun invoke(): List<BackupCategory> {
        return getCategories.await()
            .filterNot(Category::isSystemCategory)
            .map(backupCategoryMapper)
    }
}
