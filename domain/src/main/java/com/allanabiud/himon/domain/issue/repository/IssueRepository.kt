package com.allanabiud.himon.domain.issue.repository

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueRemoteUpdate
import com.allanabiud.himon.domain.issue.model.IssueSummary
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import kotlinx.coroutines.flow.Flow

interface IssueRepository {

    suspend fun update(issueUpdate: IssueUpdate)

    suspend fun updateAll(issueUpdates: List<IssueUpdate>)

    suspend fun updateFromRemote(
        removedIds: List<Long>,
        added: List<Issue>,
        updated: List<IssueRemoteUpdate>,
    ): List<Issue>

    suspend fun getIssueBySeriesId(seriesId: Long, applyScanlatorFilter: Boolean = false): List<Issue>

    suspend fun getIssuesBySeriesIds(seriesIds: List<Long>): Map<Long, List<Issue>>

    suspend fun getIssueSummaryBySeriesId(seriesId: Long): IssueSummary

    suspend fun getScanlatorsBySeriesId(seriesId: Long): List<String>

    fun getScanlatorsBySeriesIdAsFlow(seriesId: Long): Flow<List<String>>

    suspend fun getBookmarkedIssuesBySeriesId(seriesId: Long): List<Issue>

    suspend fun getIssueById(id: Long): Issue?

    suspend fun getIssueBySeriesIdAsFlow(seriesId: Long, applyScanlatorFilter: Boolean = false): Flow<List<Issue>>

    suspend fun getIssueByUrlAndSeriesId(url: String, seriesId: Long): Issue?
}
