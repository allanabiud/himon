package com.allanabiud.himon.domain.extension.repository

import com.allanabiud.himon.domain.extension.model.ExtensionStore
import com.allanabiud.himon.extension.model.Extension
import kotlinx.coroutines.flow.Flow

interface ExtensionStoreRepository {
    suspend fun insert(indexUrl: String): Result<Unit>

    suspend fun upsert(store: ExtensionStore)

    suspend fun refreshAll()

    suspend fun fetchExtensions(): List<Extension.Available>

    suspend fun getAll(): List<ExtensionStore>

    fun getAllAsFlow(): Flow<List<ExtensionStore>>

    fun getCountAsFlow(): Flow<Long>

    suspend fun remove(indexUrl: String)
}
