package com.allanabiud.himon.data.issue

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import com.allanabiud.himon.core.common.util.lang.toLong
import com.allanabiud.himon.data.Database
import com.allanabiud.himon.data.subscribeToList
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueRemoteUpdate
import com.allanabiud.himon.domain.issue.model.IssueSummary
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.source.model.IssueFormat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class IssueRepositoryImpl(
    private val database: Database,
) : IssueRepository {

    override suspend fun update(issueUpdate: IssueUpdate) {
        partialUpdate(issueUpdate)
    }

    override suspend fun updateAll(issueUpdates: List<IssueUpdate>) {
        partialUpdate(*issueUpdates.toTypedArray())
    }

    override suspend fun updateFromRemote(
        removedIds: List<Long>,
        added: List<Issue>,
        updated: List<IssueRemoteUpdate>,
    ): List<Issue> {
        return database.transactionWithResult {
            if (removedIds.isNotEmpty()) {
                database.issueQueries.removeIssuesWithIds(removedIds)
            }
            val existing = added.map { it.seriesId }
                .distinct()
                .flatMap { seriesId ->
                    database.issueQueries
                        .getIssuesBySeriesId(
                            seriesId = seriesId,
                            applyScanlatorFilter = false.toLong(),
                            mapper = ::mapIssue,
                        )
                        .awaitAsList()
                        .map { seriesId to it.url }
                }
                .toMutableSet()
            val stored = added.filter { existing.add(it.seriesId to it.url) }.map { issue ->
                val issueId = database.issueQueries.insertReturningId(
                    seriesId = issue.seriesId,
                    remoteUrl = issue.url,
                    remoteName = issue.name,
                    remoteScanlator = issue.scanlator,
                    userRead = issue.read,
                    userBookmark = issue.bookmark,
                    userLastPageRead = issue.lastPageRead,
                    remoteIssueNumber = issue.issueNumber,
                    remotePrintedNumber = issue.printedNumber,
                    remoteFormat = issue.format,
                    remoteReleaseDate = issue.releaseDate,
                    remotePageCount = issue.pageCount,
                    remoteRating = issue.rating,
                    remoteCover = issue.coverUrl,
                    remoteOrder = issue.sourceOrder,
                    stateDateFetch = issue.dateFetch,
                    remoteDateUpload = issue.dateUpload,
                    remoteMemo = issue.memo,
                )
                    .awaitAsOne()
                issue.copy(id = issueId)
            }
            updated.forEach { issueUpdate ->
                database.issueQueries.updateRemote(
                    remoteName = issueUpdate.name,
                    remoteScanlator = issueUpdate.scanlator,
                    remoteIssueNumber = issueUpdate.issueNumber,
                    remotePrintedNumber = issueUpdate.printedNumber,
                    remoteFormat = issueUpdate.format,
                    remoteReleaseDate = issueUpdate.releaseDate,
                    remotePageCount = issueUpdate.pageCount,
                    remoteRating = issueUpdate.rating,
                    remoteCover = issueUpdate.coverUrl,
                    remoteOrder = issueUpdate.sourceOrder,
                    remoteDateUpload = issueUpdate.dateUpload,
                    id = issueUpdate.id,
                    remoteMemo = issueUpdate.memo,
                )
            }
            stored
        }
    }

    private suspend fun partialUpdate(vararg issueUpdates: IssueUpdate) {
        database.transaction {
            issueUpdates.forEach { issueUpdate ->
                database.issueQueries.update(
                    userRead = issueUpdate.read,
                    userBookmark = issueUpdate.bookmark,
                    userLastPageRead = issueUpdate.lastPageRead,
                    remotePageCount = issueUpdate.pageCount,
                    remoteRating = issueUpdate.rating,
                    stateDateFetch = issueUpdate.dateFetch,
                    id = issueUpdate.id,
                )
            }
        }
    }

    override suspend fun getIssueBySeriesId(seriesId: Long, applyScanlatorFilter: Boolean): List<Issue> {
        return database.issueQueries
            .getIssuesBySeriesId(
                seriesId = seriesId,
                applyScanlatorFilter = applyScanlatorFilter.toLong(),
                mapper = ::mapIssue,
            )
            .awaitAsList()
    }

    override suspend fun getIssuesBySeriesIds(seriesIds: List<Long>): Map<Long, List<Issue>> {
        return database.issueQueries
            .getIssuesBySeriesIds(seriesIds, ::mapIssue)
            .awaitAsList()
            .groupBy { it.seriesId }
    }

    override suspend fun getIssueSummaryBySeriesId(seriesId: Long): IssueSummary {
        return database.issueQueries
            .getIssueSummaryBySeriesId(seriesId) { total, latestIssueNumber ->
                IssueSummary(issueCount = total, latestIssueNumber = latestIssueNumber)
            }
            .awaitAsOne()
    }

    override suspend fun getScanlatorsBySeriesId(seriesId: Long): List<String> {
        return database.issueQueries
            .getScanlatorsBySeriesId(seriesId) { it.orEmpty() }
            .awaitAsList()
    }

    override fun getScanlatorsBySeriesIdAsFlow(seriesId: Long): Flow<List<String>> {
        return database.issueQueries
            .getScanlatorsBySeriesId(seriesId) { it.orEmpty() }
            .subscribeToList()
    }

    override suspend fun getBookmarkedIssuesBySeriesId(seriesId: Long): List<Issue> {
        return database.issueQueries
            .getBookmarkedIssuesBySeriesId(seriesId, ::mapIssue)
            .awaitAsList()
    }

    override suspend fun getIssueById(id: Long): Issue? {
        return database.issueQueries
            .getIssueById(id, ::mapIssue)
            .awaitAsOneOrNull()
    }

    override suspend fun getIssueBySeriesIdAsFlow(seriesId: Long, applyScanlatorFilter: Boolean): Flow<List<Issue>> {
        return database.issueQueries
            .getIssuesBySeriesId(
                seriesId = seriesId,
                applyScanlatorFilter = applyScanlatorFilter.toLong(),
                mapper = ::mapIssue,
            )
            .subscribeToList()
    }

    override suspend fun getIssueByUrlAndSeriesId(url: String, seriesId: Long): Issue? {
        return database.issueQueries
            .getIssueByUrlAndSeriesId(seriesId = seriesId, remoteUrl = url, mapper = ::mapIssue)
            .awaitAsOneOrNull()
    }

    private fun mapIssue(
        id: Long,
        seriesId: Long,
        remoteUrl: String,
        remoteName: String,
        remoteScanlator: String?,
        remoteIssueNumber: Double,
        remotePrintedNumber: String?,
        remoteFormat: IssueFormat,
        remoteReleaseDate: ReleaseDate?,
        remotePageCount: Int?,
        remoteRating: Int,
        remoteCover: String?,
        remoteDateUpload: Instant?,
        remoteOrder: Long,
        remoteMemo: JsonObject,
        userRead: Boolean,
        userBookmark: Boolean,
        userLastPageRead: Int,
        stateDateFetch: Instant,
    ): Issue = Issue(
        id = id,
        seriesId = seriesId,
        read = userRead,
        bookmark = userBookmark,
        lastPageRead = userLastPageRead,
        dateFetch = stateDateFetch,
        sourceOrder = remoteOrder,
        url = remoteUrl,
        name = remoteName,
        dateUpload = remoteDateUpload,
        issueNumber = remoteIssueNumber,
        printedNumber = remotePrintedNumber,
        format = remoteFormat,
        releaseDate = remoteReleaseDate,
        pageCount = remotePageCount,
        rating = remoteRating,
        coverUrl = remoteCover,
        scanlator = remoteScanlator,
        memo = remoteMemo,
    )
}
