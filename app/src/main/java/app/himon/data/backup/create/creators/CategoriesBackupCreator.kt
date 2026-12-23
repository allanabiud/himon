package app.himon.data.backup.create.creators

import app.himon.data.backup.models.BackupCategory
import app.himon.data.backup.models.backupCategoryMapper
import app.himon.domain.category.interactor.GetCategories
import app.himon.domain.category.model.Category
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
