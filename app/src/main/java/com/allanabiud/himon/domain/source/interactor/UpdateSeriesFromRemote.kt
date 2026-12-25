package com.allanabiud.himon.domain.source.interactor

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.issue.interactor.SyncIssuesWithSource
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesRemoteUpdate
import com.allanabiud.himon.domain.series.model.hasCustomCover
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import com.allanabiud.himon.domain.source.model.toSeries
import com.allanabiud.himon.domain.source.model.toSourceIssue
import com.allanabiud.himon.domain.source.model.toSourceSeries
import com.allanabiud.himon.domain.source.models.RemoteSeriesUpdate
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.source.Source
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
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
                characters = remoteSeries.characters,
                teams = remoteSeries.teams,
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
