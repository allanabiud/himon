package com.allanabiud.himon.domain.migration.usecases

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.SetSeriesCategories
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.migration.models.MigrationFlag
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.model.hasCustomCover
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.source.model.IssueFormat
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import logcat.LogPriority
import kotlin.time.Clock

@Inject
class MigrateSeriesUseCase(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val sourcePreferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
    private val updateSeries: UpdateSeries,
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val issueRepository: IssueRepository,
    private val syncReadingProgress: SyncReadingProgress,
    private val getCategories: GetCategories,
    private val setSeriesCategories: SetSeriesCategories,
    private val coverCache: CoverCache,
    private val updateSeriesFromRemote: UpdateSeriesFromRemote,
) {
    /** @return whether [target] is in the library with the selected data of [current]. */
    suspend operator fun invoke(current: Series, target: Series, replace: Boolean): Boolean {
        if (sourceManager.get(target.source) == null) return false
        val currentSource = sourceManager.get(current.source)
        val flags = sourcePreferences.migrationFlags.get()

        try {
            updateSeriesFromRemote(target, fetchIssues = true).getOrThrow()

            // Update issues read, bookmark and dateFetch
            if (MigrationFlag.ISSUE in flags) {
                val prevSeriesIssues = getIssuesBySeriesId.await(current.id)
                val seriesIssues = getIssuesBySeriesId.await(target.id)

                val maxIssueRead = prevSeriesIssues
                    .filter { it.read && it.format == IssueFormat.ISSUE }
                    .maxOfOrNull { it.issueNumber }

                val issueUpdates = seriesIssues
                    .filter { it.isRecognizedNumber }
                    .map { seriesIssue ->
                        val prevIssue = prevSeriesIssues
                            .find { it.isRecognizedNumber && it.duplicateKey == seriesIssue.duplicateKey }

                        IssueUpdate(seriesIssue.id) {
                            if (prevIssue != null) {
                                dateFetch = prevIssue.dateFetch
                                bookmark = prevIssue.bookmark
                            }

                            val isBeforeLastRead = maxIssueRead != null &&
                                seriesIssue.format == IssueFormat.ISSUE &&
                                seriesIssue.issueNumber <= maxIssueRead
                            if (isBeforeLastRead || prevIssue?.read == true) read = true
                        }
                    }
                issueRepository.updateAll(issueUpdates)

                val newlyReadIds = issueUpdates.filter { it.read == true }.map { it.id }.toSet()
                syncReadingProgress.queue(seriesIssues.filter { !it.read && it.id in newlyReadIds })
            }

            // Update categories
            if (MigrationFlag.CATEGORY in flags) {
                val categoryIds = getCategories.await(current.id).map { it.id }
                setSeriesCategories.await(target.id, categoryIds)
            }

            // Update custom cover (recheck if custom cover exists)
            if (MigrationFlag.CUSTOM_COVER in flags && current.hasCustomCover(coverCache)) {
                coverCache.getCustomCoverFile(current.id).inputStream().use {
                    coverCache.setCustomCoverToCache(target, it)
                }
            }

            val currentSeriesUpdate = SeriesUpdate(current.id) {
                favoriteAt = null
            }
                .takeIf { replace }
            val targetSeriesUpdate = SeriesUpdate(target.id) {
                favoriteAt = current.favoriteAt?.takeIf { replace } ?: Clock.System.now()
                issueFlags = current.issueFlags
                viewerFlags = current.viewerFlags
                if (MigrationFlag.NOTES in flags) notes = current.notes
            }

            if (!updateSeries.awaitAll(listOfNotNull(currentSeriesUpdate, targetSeriesUpdate))) return false

            // Delete downloaded
            if (MigrationFlag.REMOVE_DOWNLOAD in flags && currentSource != null) {
                // Not awaited, so a slow storage delete doesn't hold up the migration
                scope.launch { downloadManager.deleteSeries(current, currentSource) }
            }
            return true
        } catch (e: Throwable) {
            if (e is CancellationException) {
                throw e
            }
            logcat(LogPriority.ERROR, e) { "Failed to migrate ${current.title}" }
            return false
        }
    }
}
