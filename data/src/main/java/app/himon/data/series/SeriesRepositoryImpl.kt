package app.himon.data.series

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import app.himon.core.common.util.lang.toLong
import app.himon.core.common.util.system.logcat
import app.himon.data.Database
import app.himon.data.subscribeToList
import app.himon.data.subscribeToOne
import app.himon.data.subscribeToOneOrNull
import app.himon.domain.library.model.LibrarySeries
import app.himon.domain.series.model.Series
import app.himon.domain.series.model.SeriesRemoteUpdate
import app.himon.domain.series.model.SeriesUpdate
import app.himon.domain.series.model.SeriesWithIssueCount
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import logcat.LogPriority

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SeriesRepositoryImpl(
    private val database: Database,
) : SeriesRepository {

    override suspend fun getSeriesById(id: Long): Series {
        return database.seriesQueries
            .getSeriesById(id, SeriesMapper::mapSeries)
            .awaitAsOne()
    }

    override fun getSeriesByIdAsFlow(id: Long): Flow<Series> {
        return database.seriesQueries
            .getSeriesById(id, SeriesMapper::mapSeries)
            .subscribeToOne()
    }

    override suspend fun getSeriesByUrlAndSourceId(url: String, sourceId: Long): Series? {
        return database.seriesQueries
            .getSeriesByUrlAndSource(sourceId = sourceId, remoteUrl = url, mapper = SeriesMapper::mapSeries)
            .awaitAsOneOrNull()
    }

    override fun getSeriesByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Series?> {
        return database.seriesQueries
            .getSeriesByUrlAndSource(sourceId = sourceId, remoteUrl = url, mapper = SeriesMapper::mapSeries)
            .subscribeToOneOrNull()
    }

    override suspend fun getFavorites(): List<Series> {
        return database.seriesQueries
            .getFavorites(SeriesMapper::mapSeries)
            .awaitAsList()
    }

    override suspend fun getReadSeriesNotInLibrary(): List<Series> {
        return database.seriesQueries
            .getReadSeriesNotInLibrary(SeriesMapper::mapSeries)
            .awaitAsList()
    }

    override suspend fun getLibrarySeries(): List<LibrarySeries> {
        return database.libraryViewQueries
            .library(SeriesMapper::mapLibrarySeries)
            .awaitAsList()
    }

    override fun getLibrarySeriesAsFlow(): Flow<List<LibrarySeries>> {
        return database.libraryViewQueries
            .library(SeriesMapper::mapLibrarySeries)
            .subscribeToList()
    }

    override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Series>> {
        return database.seriesQueries
            .getFavoriteBySourceId(sourceId, SeriesMapper::mapSeries)
            .subscribeToList()
    }

    override suspend fun getDuplicateLibrarySeries(id: Long, title: String): List<SeriesWithIssueCount> {
        return database.seriesQueries
            .getDuplicateLibrarySeries(id, title, SeriesMapper::mapSeriesWithIssueCount)
            .awaitAsList()
    }

    override suspend fun resetViewerFlags(): Boolean {
        return try {
            database.seriesQueries.resetViewerFlags()
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun deleteNonLibrarySeries(sourceIds: List<Long>, keepReadSeries: Boolean) {
        database.seriesQueries.deleteNonLibrarySeries(sourceIds, keepReadSeries.toLong())
    }

    override suspend fun setSeriesCategories(seriesId: Long, categoryIds: List<Long>) {
        database.transaction {
            database.series_categoryQueries.deleteSeriesCategoryBySeriesId(seriesId)
            categoryIds.forEach { categoryId ->
                database.series_categoryQueries.insert(seriesId = seriesId, categoryId = categoryId)
            }
        }
    }

    override suspend fun getExcludedScanlators(seriesId: Long): Set<String> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsBySeriesId(seriesId)
            .awaitAsList()
            .toSet()
    }

    override suspend fun getExcludedScanlatorsBySeriesIds(seriesIds: List<Long>): Map<Long, List<String>> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsBySeriesIds(seriesIds)
            .awaitAsList()
            .groupBy({ it.series_id }, { it.scanlator })
    }

    override fun getExcludedScanlatorsAsFlow(seriesId: Long): Flow<Set<String>> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsBySeriesId(seriesId)
            .subscribeToList()
            .map { it.toSet() }
    }

    override suspend fun setExcludedScanlators(seriesId: Long, excludedScanlators: Set<String>) {
        database.transaction {
            val current = database.excluded_scanlatorQueries
                .getExcludedScanlatorsBySeriesId(seriesId)
                .awaitAsList()
                .toSet()
            excludedScanlators.minus(current).forEach { scanlator ->
                database.excluded_scanlatorQueries.insert(seriesId, scanlator)
            }
            val toRemove = current.minus(excludedScanlators)
            // An empty delete still tells every issue query to run again
            if (toRemove.isNotEmpty()) {
                database.excluded_scanlatorQueries.remove(seriesId, toRemove)
            }
        }
    }

    override suspend fun update(update: SeriesUpdate): Boolean {
        return try {
            partialUpdate(update)
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun updateAll(seriesUpdates: List<SeriesUpdate>): Boolean {
        return try {
            partialUpdate(*seriesUpdates.toTypedArray())
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun insertNetworkSeries(series: List<Series>): List<Series> {
        return database.transactionWithResult {
            series.map {
                database.seriesQueries.insertNetworkSeries(
                    sourceId = it.source,
                    remoteUrl = it.url,
                    remoteCreators = it.creators,
                    remoteCharacters = it.characters,
                    remoteTeams = it.teams,
                    remotePublisher = it.publisher,
                    remoteStartYear = it.startYear,
                    remoteDescription = it.description,
                    remoteGenre = it.genre,
                    remoteTitle = it.title,
                    remoteStatus = it.status,
                    remoteCover = it.thumbnailUrl,
                    userFavoriteAt = it.favoriteAt,
                    stateIssueLastUpdate = it.lastUpdate,
                    stateIssueNextUpdate = it.nextUpdate,
                    stateIssueFetchInterval = it.fetchInterval.toLong(),
                    stateInitialized = it.initialized,
                    userReaderFlags = it.viewerFlags,
                    userIssueFlags = it.issueFlags,
                    stateCoverLastModified = it.coverLastModified,
                    remoteIssueCount = it.issueCount,
                    remoteReadingDirection = it.readingDirection,
                    remoteMemo = it.memo,
                    updateTitle = it.title.isNotBlank(),
                    updateCover = !it.thumbnailUrl.isNullOrBlank(),
                    updateDetails = it.initialized,
                    mapper = SeriesMapper::mapSeries,
                )
                    .awaitAsOne()
            }
        }
    }

    override suspend fun updateRemote(update: SeriesRemoteUpdate): Boolean {
        return try {
            database.seriesQueries.updateRemote(
                remoteCreators = update.creators,
                remoteCharacters = update.characters,
                remoteTeams = update.teams,
                remotePublisher = update.publisher,
                remoteStartYear = update.startYear,
                remoteDescription = update.description,
                remoteGenre = update.genre,
                remoteTitle = update.title,
                remoteStatus = update.status,
                remoteCover = update.thumbnailUrl,
                stateInitialized = update.initialized,
                stateCoverLastModified = update.coverLastModified,
                remoteIssueCount = update.issueCount,
                remoteReadingDirection = update.readingDirection,
                remoteMemo = update.memo,
                id = update.id,
            )
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    private suspend fun partialUpdate(vararg seriesUpdates: SeriesUpdate) {
        database.transaction {
            seriesUpdates.forEach { value ->
                with(value) {
                    database.seriesQueries.update(
                        userFavoriteAtSet = isSet(::favoriteAt),
                        userFavoriteAt = favoriteAt,
                        stateIssueLastUpdate = lastUpdate,
                        stateIssueNextUpdate = nextUpdate,
                        stateIssueFetchInterval = fetchInterval?.toLong(),
                        userReaderFlags = viewerFlags,
                        userIssueFlags = issueFlags,
                        stateCoverLastModified = coverLastModified,
                        id = id,
                        userNotes = notes,
                    )
                }
            }
        }
    }
}
