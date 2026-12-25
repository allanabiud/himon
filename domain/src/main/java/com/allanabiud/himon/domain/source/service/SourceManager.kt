package com.allanabiud.himon.domain.source.service

import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.source.Source
import kotlinx.coroutines.flow.Flow

interface SourceManager {

    val sources: Flow<List<Source>>

    suspend fun get(sourceKey: Long): Source?

    suspend fun getOrStub(sourceKey: Long): Source

    suspend fun getAll(): List<Source>

    suspend fun getOnlineSources(): List<Source>

    suspend fun getStubSources(): List<StubSource>
}
