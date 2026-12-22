package mihon.domain.source.interactor

import app.himon.source.Source
import dev.zacsweers.metro.Inject
import eu.kanade.domain.issue.interactor.SyncIssuesWithSource
import eu.kanade.domain.issue.interactor.SyncReadingProgress
import eu.kanade.domain.series.model.hasCustomCover
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.data.download.DownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.domain.source.models.RemoteSeriesUpdate
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.repository.IssueRepository
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.SeriesRemoteUpdate
import tachiyomi.domain.series.repository.SeriesRepository
import tachiyomi.domain.source.model.toSeries
import tachiyomi.domain.source.model.toSourceIssue
import tachiyomi.domain.source.model.toSourceSeries
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.isLocal
import kotlin.time.Clock

@Inject
class UpdateSeriesFromRemote(
    private val sourceManager: SourceManager,
    private val issueRepository: IssueRepository,
    private val seriesRepository: SeriesRepository,
    private val syncIssuesWithSource: SyncIssuesWithSource,
    private val syncReadingProgress: SyncReadingProgress,
    private val coverCache: CoverCache,
    private val libraryPreferences: LibraryPreferences,
    private val downloadManager: DownloadManager,
) {
    suspend operator fun invoke(
        series: Series,
        fetchDetails: Boolean = false,
        fetchIssues: Boolean = false,
        manualFetch: Boolean = false,
    ): Result<RemoteSeriesUpdate> {
        val source = sourceManager.getOrStub(series.source)
        return invoke(
            source = source,
            series = series,
            fetchDetails = fetchDetails,
            fetchIssues = fetchIssues,
            manualFetch = manualFetch,
        )
    }

    suspend operator fun invoke(
        source: Source,
        series: Series,
        fetchDetails: Boolean = false,
        fetchIssues: Boolean = false,
        manualFetch: Boolean = false,
    ): Result<RemoteSeriesUpdate> = withContext(Dispatchers.IO) {
        try {
            // The first in the source's order is the most recent
            val issues = issueRepository.getIssueBySeriesId(series.id)
                .sortedByDescending { it.sourceOrder }
            val update = source.getSeries(series.toSourceSeries(), issues.map(Issue::toSourceIssue))
            if (fetchDetails) awaitUpdateFromSource(series, update.series.toSeries(source.id), manualFetch)
            val newIssues = if (fetchIssues) {
                syncIssuesWithSource.await(
                    sourceIssues = update.issues,
                    series = series,
                    source = source,
                )
            } else {
                emptyList()
            }
            if (fetchIssues) syncReadingProgress.pull(series)
            val updatedSeries = seriesRepository.getSeriesById(series.id)

            Result.success(RemoteSeriesUpdate(series = updatedSeries, newIssues = newIssues))
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.failure(e)
        }
    }

    private suspend fun awaitUpdateFromSource(
        localSeries: Series,
        remoteSeries: Series,
        manualFetch: Boolean,
    ): Boolean {
        val remoteTitle = remoteSeries.title

        // if the series isn't a favorite (or 'update titles' preference is enabled), set its title from source and update in db
        val title =
            if (remoteTitle.isNotEmpty() && (!localSeries.favorite || libraryPreferences.updateSeriesTitles.get())) {
                remoteTitle
            } else {
                null
            }

        val coverLastModified = when {
            // Never refresh covers if the url is empty to avoid "losing" existing covers
            remoteSeries.thumbnailUrl.isNullOrEmpty() -> null
            !manualFetch && localSeries.thumbnailUrl == remoteSeries.thumbnailUrl -> null
            localSeries.isLocal() -> Clock.System.now()
            localSeries.hasCustomCover(coverCache) -> {
                coverCache.deleteFromCache(localSeries, false)
                null
            }
            else -> {
                coverCache.deleteFromCache(localSeries, false)
                Clock.System.now()
            }
        }

        val thumbnailUrl = remoteSeries.thumbnailUrl?.takeIf { it.isNotEmpty() }

        val success = seriesRepository.updateRemote(
            SeriesRemoteUpdate(
                id = localSeries.id,
                title = title,
                coverLastModified = coverLastModified,
                creators = remoteSeries.creators,
                publisher = remoteSeries.publisher,
                startYear = remoteSeries.startYear,
                description = remoteSeries.description,
                genre = remoteSeries.genre,
                thumbnailUrl = thumbnailUrl,
                status = remoteSeries.status,
                issueCount = remoteSeries.issueCount,
                readingDirection = remoteSeries.readingDirection,
                initialized = true,
                memo = remoteSeries.memo,
            ),
        )
        if (success && title != null) {
            downloadManager.renameSeries(localSeries, title)
        }
        return success
    }
}
