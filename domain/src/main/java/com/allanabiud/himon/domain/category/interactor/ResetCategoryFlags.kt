package com.allanabiud.himon.domain.category.interactor

import com.allanabiud.himon.domain.category.repository.CategoryRepository
import com.allanabiud.himon.domain.library.model.plus
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import dev.zacsweers.metro.Inject

@Inject
class ResetCategoryFlags(
    private val preferences: LibraryPreferences,
    private val categoryRepository: CategoryRepository,
) {

    suspend fun await() {
        val sort = preferences.sortingMode.get()
        categoryRepository.updateAllFlags(sort.type + sort.direction)
    }
}
