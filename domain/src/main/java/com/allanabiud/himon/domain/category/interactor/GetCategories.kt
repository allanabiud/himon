package com.allanabiud.himon.domain.category.interactor

import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.category.repository.CategoryRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetCategories(
    private val categoryRepository: CategoryRepository,
) {

    fun subscribe(): Flow<List<Category>> {
        return categoryRepository.getAllAsFlow()
    }

    fun subscribe(seriesId: Long): Flow<List<Category>> {
        return categoryRepository.getCategoriesBySeriesIdAsFlow(seriesId)
    }

    suspend fun await(): List<Category> {
        return categoryRepository.getAll()
    }

    suspend fun await(seriesId: Long): List<Category> {
        return categoryRepository.getCategoriesBySeriesId(seriesId)
    }
}
