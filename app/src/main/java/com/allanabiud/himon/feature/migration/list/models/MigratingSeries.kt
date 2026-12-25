package com.allanabiud.himon.feature.migration.list.models

import com.allanabiud.himon.domain.series.model.Series
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.coroutines.CoroutineContext

class MigratingSeries(
    val series: Series,
    val issueCount: Int,
    val latestIssue: Double?,
    val source: String,
    parentContext: CoroutineContext,
) {
    val migrationScope = CoroutineScope(parentContext + SupervisorJob() + Dispatchers.Default)

    val searchResult = MutableStateFlow<SearchResult>(SearchResult.Searching)

    sealed interface SearchResult {
        data object Searching : SearchResult
        data object NotFound : SearchResult
        data class Success(
            val series: Series,
            val issueCount: Int,
            val latestIssue: Double?,
            val source: String,
        ) : SearchResult
    }
}
