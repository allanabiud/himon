package com.allanabiud.himon.domain.category.repository

import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.category.model.NewCategory
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {

    suspend fun get(id: Long): Category?

    suspend fun getAll(): List<Category>

    fun getAllAsFlow(): Flow<List<Category>>

    suspend fun getCategoriesBySeriesId(seriesId: Long): List<Category>

    fun getCategoriesBySeriesIdAsFlow(seriesId: Long): Flow<List<Category>>

    suspend fun getCategoriesBySeriesIds(seriesIds: List<Long>): Map<Long, List<Category>>

    suspend fun insert(category: NewCategory)

    suspend fun insertAll(categories: List<NewCategory>)

    suspend fun updateName(categoryId: Long, name: String)

    suspend fun updateFlags(categoryId: Long, flags: Long)

    suspend fun updateAllFlags(flags: Long)

    suspend fun updateAllOrders(orderedIds: List<Long>)

    suspend fun delete(categoryId: Long)
}
