package com.allanabiud.himon.data.backup

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import com.allanabiud.himon.data.Database
import com.allanabiud.himon.domain.backup.model.RestoredHistory
import com.allanabiud.himon.domain.backup.model.RestoredSeries
import com.allanabiud.himon.domain.backup.repository.RestoreRepository
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonObject
import kotlin.math.max
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class RestoreRepositoryImpl(
    private val database: Database,
    private val seriesRepository: SeriesRepository,
    private val issueRepository: IssueRepository,
) : RestoreRepository {

    override suspend fun restoreSeries(entries: List<RestoredSeries>) {
        database.transaction {
            entries.forEach { entry ->
                // A cancelled restore stops between entries and rolls the whole batch back
                currentCoroutineContext().ensureActive()
                restore(entry)
            }
        }
    }

    private suspend fun restore(entry: RestoredSeries) {
        val dbSeries = seriesRepository.getSeriesByUrlAndSourceId(entry.series.url, entry.series.source)
        val series = if (dbSeries == null) {
            entry.series.copy(id = insertSeries(entry.series))
        } else {
            updateSeries(mergeSeries(entry.series, dbSeries))
        }

        if (entry.categoryIds.isNotEmpty()) {
            seriesRepository.setSeriesCategories(series.id, entry.categoryIds)
        }
        restoreIssues(series, entry.issues)
        restoreHistory(series, entry.history)
        restoreExcludedScanlators(series, entry.excludedScanlators)
    }

    private fun mergeSeries(series: Series, dbSeries: Series): Series {
        val details = if (dbSeries.initialized || !series.initialized) dbSeries else series
        return dbSeries.copy(
            favoriteAt = if (dbSeries.favorite || series.favorite) {
                listOfNotNull(dbSeries.favoriteAt, series.favoriteAt)
                    .filter { it > Series.UNKNOWN_FAVORITE_AT }
                    .minOrNull()
                    ?: Series.UNKNOWN_FAVORITE_AT
            } else {
                null
            },
            title = details.title,
            creators = details.creators,
            characters = details.characters,
            teams = details.teams,
            publisher = details.publisher,
            startYear = details.startYear,
            description = details.description,
            genre = details.genre,
            status = details.status,
            thumbnailUrl = details.thumbnailUrl,
            issueCount = details.issueCount,
            readingDirection = details.readingDirection,
            initialized = dbSeries.initialized || series.initialized,
            // Merge both backup and local data with local winning
            memo = JsonObject(series.memo + dbSeries.memo),
        )
    }

    private suspend fun updateSeries(series: Series): Series {
        database.seriesQueries.updateFromBackup(
            userFavoriteAt = series.favoriteAt,
            remoteCreators = series.creators,
            remoteCharacters = series.characters,
            remoteTeams = series.teams,
            remotePublisher = series.publisher,
            remoteStartYear = series.startYear,
            remoteDescription = series.description,
            remoteGenre = series.genre,
            remoteTitle = series.title,
            remoteStatus = series.status,
            remoteCover = series.thumbnailUrl,
            stateIssueLastUpdate = series.lastUpdate,
            stateInitialized = series.initialized,
            userReaderFlags = series.viewerFlags,
            userIssueFlags = series.issueFlags,
            stateCoverLastModified = series.coverLastModified,
            id = series.id,
            remoteIssueCount = series.issueCount,
            remoteReadingDirection = series.readingDirection,
            userNotes = series.notes,
            remoteMemo = series.memo,
        )
        return series
    }

    private suspend fun insertSeries(series: Series): Long {
        return database.seriesQueries.insertReturningId(
            userFavoriteAt = series.favoriteAt,
            sourceId = series.source,
            remoteUrl = series.url,
            remoteCreators = series.creators,
            remoteCharacters = series.characters,
            remoteTeams = series.teams,
            remotePublisher = series.publisher,
            remoteStartYear = series.startYear,
            remoteDescription = series.description,
            remoteGenre = series.genre,
            remoteTitle = series.title,
            remoteStatus = series.status,
            remoteCover = series.thumbnailUrl,
            stateIssueLastUpdate = series.lastUpdate,
            stateInitialized = series.initialized,
            userReaderFlags = series.viewerFlags,
            userIssueFlags = series.issueFlags,
            stateCoverLastModified = series.coverLastModified,
            remoteIssueCount = series.issueCount,
            remoteReadingDirection = series.readingDirection,
            userNotes = series.notes,
            remoteMemo = series.memo,
        )
            .awaitAsOne()
    }

    private suspend fun restoreIssues(series: Series, restoredIssues: List<Issue>) {
        val dbIssuesByUrl = issueRepository.getIssueBySeriesId(series.id)
            .associateBy { it.url }

        val (existingIssues, newIssues) = restoredIssues
            .groupBy { it.url }
            .map { (_, copies) ->
                copies.reduce { kept, other ->
                    kept.copy(
                        read = kept.read || other.read,
                        bookmark = kept.bookmark || other.bookmark,
                        lastPageRead = max(kept.lastPageRead, other.lastPageRead),
                    )
                }
            }
            .mapNotNull {
                val issue = it.copy(seriesId = series.id)

                val dbIssue = dbIssuesByUrl[issue.url]
                    ?: // New issue
                    return@mapNotNull issue

                if (issue.forComparison() == dbIssue.forComparison()) {
                    // Same state; skip
                    return@mapNotNull null
                }

                issue
                    .copyFrom(dbIssue)
                    .copy(
                        id = dbIssue.id,
                        read = issue.read || dbIssue.read,
                        bookmark = issue.bookmark || dbIssue.bookmark,
                        lastPageRead = max(issue.lastPageRead, dbIssue.lastPageRead),
                        dateFetch = dbIssue.dateFetch,
                        sourceOrder = dbIssue.sourceOrder,
                        // Merge both backup and local data with local winning
                        memo = JsonObject(issue.memo + dbIssue.memo),
                    )
            }
            .partition { it.id > 0 }

        newIssues.forEach { issue ->
            database.issueQueries.insertReturningId(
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
                .awaitAsOneOrNull()
        }
        existingIssues.forEach { issue ->
            database.issueQueries.updateFromBackup(
                userRead = issue.read,
                userBookmark = issue.bookmark,
                userLastPageRead = issue.lastPageRead,
                id = issue.id,
                remoteMemo = issue.memo,
            )
        }
    }

    private fun Issue.forComparison() =
        this.copy(id = 0L, seriesId = 0L, dateFetch = Instant.DISTANT_PAST, dateUpload = null)

    private suspend fun restoreHistory(series: Series, restoredHistory: List<RestoredHistory>) {
        if (restoredHistory.isEmpty()) return
        val issueIdsByUrl = issueRepository.getIssueBySeriesId(series.id).associate { it.url to it.id }
        val dbHistoryByIssueId = database.historyQueries
            .getHistoryBySeriesId(series.id)
            .awaitAsList()
            .associateBy { it.issue_id }

        val toUpdate = restoredHistory
            // Issue doesn't exist; skip
            .filter { it.issueUrl in issueIdsByUrl }
            // A backup of a library that still had duplicate issues carries a history entry for
            // each copy; they are one issue now, read as late as any copy and for as long as all
            .groupBy { issueIdsByUrl.getValue(it.issueUrl) }
            .map { (issueId, copies) ->
                val readAt = copies.mapNotNull { it.readAt }.maxOrNull()
                val readDuration = copies.sumOf { it.readDuration }
                val dbHistory = dbHistoryByIssueId[issueId]
                    // New history entry
                    ?: return@map Triple(issueId, readAt, readDuration)

                // Update history entry
                Triple(
                    issueId,
                    listOfNotNull(readAt, dbHistory.read_at).maxOrNull(),
                    max(readDuration, dbHistory.read_duration) - dbHistory.read_duration,
                )
            }

        toUpdate.forEach { (issueId, readAt, readDuration) ->
            database.historyQueries.upsert(issueId = issueId, readAt = readAt, readDuration = readDuration)
        }
    }

    private suspend fun restoreExcludedScanlators(series: Series, excludedScanlators: List<String>) {
        excludedScanlators.forEach { database.excluded_scanlatorQueries.insert(series.id, it) }
    }
}
