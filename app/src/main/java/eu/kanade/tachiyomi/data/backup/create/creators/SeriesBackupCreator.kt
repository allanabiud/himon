package eu.kanade.tachiyomi.data.backup.create.creators

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.create.BackupOptions
import eu.kanade.tachiyomi.data.backup.models.BackupCreator
import eu.kanade.tachiyomi.data.backup.models.BackupHistory
import eu.kanade.tachiyomi.data.backup.models.BackupSeries
import eu.kanade.tachiyomi.data.backup.models.toBackupIssue
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mihon.core.common.extensions.toByteArray
import mihon.core.common.extensions.toEpochMillisOrZero
import tachiyomi.domain.category.repository.CategoryRepository
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.issue.repository.IssueRepository
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class SeriesBackupCreator(
    private val seriesRepository: SeriesRepository,
    private val issueRepository: IssueRepository,
    private val categoryRepository: CategoryRepository,
    private val historyRepository: HistoryRepository,
) {

    /**
     * Builds the entries a chunk at a time, so only one chunk's issues are held at once.
     */
    operator fun invoke(seriesList: List<Series>, options: BackupOptions): Flow<BackupSeries> = flow {
        seriesList.chunked(CHUNK_SIZE).forEach { chunk ->
            backupSeriesList(chunk, options).forEach { emit(it) }
        }
    }

    private suspend fun backupSeriesList(seriesList: List<Series>, options: BackupOptions): List<BackupSeries> {
        val seriesIds = seriesList.map { it.id }

        val excludedScanlatorsBySeriesId = seriesRepository.getExcludedScanlatorsBySeriesIds(seriesIds)
        // History is backed up by issue URL, so it needs the issues too
        val issuesBySeriesId = if (options.issues || options.history) {
            issueRepository.getIssuesBySeriesIds(seriesIds)
        } else {
            emptyMap()
        }
        val categoriesBySeriesId = if (options.categories) {
            categoryRepository.getCategoriesBySeriesIds(seriesIds)
        } else {
            emptyMap()
        }
        val historyBySeriesId = if (options.history) historyRepository.getHistoryBySeriesIds(seriesIds) else emptyMap()

        return seriesList.map { series ->
            val seriesObject = series.toBackupSeries()
            val issues = issuesBySeriesId[series.id].orEmpty()

            seriesObject.excludedScanlators = excludedScanlatorsBySeriesId[series.id].orEmpty()

            if (options.issues) {
                seriesObject.issues = issues.map { it.toBackupIssue() }
            }

            if (options.categories) {
                seriesObject.categories = categoriesBySeriesId[series.id].orEmpty().map { it.order }
            }

            if (options.history) {
                val issueUrlsById = issues.associate { it.id to it.url }
                seriesObject.history = historyBySeriesId[series.id].orEmpty().mapNotNull { history ->
                    // An issue removed since its history was read takes that history with it
                    val url = issueUrlsById[history.issueId] ?: return@mapNotNull null
                    BackupHistory(url, history.readAt.toEpochMillisOrZero(), history.readDuration)
                }
            }

            seriesObject
        }
    }

    private companion object {
        const val CHUNK_SIZE = 100
    }
}

private fun Series.toBackupSeries() =
    BackupSeries(
        url = this.url,
        title = this.title,
        artist = this.artist,
        author = this.author,
        description = this.description,
        genre = this.genre.orEmpty(),
        status = this.status.toInt(),
        thumbnailUrl = this.thumbnailUrl,
        favorite = this.favorite,
        source = this.source,
        dateAdded = this.favoriteAt.toEpochMillisOrZero(),
        viewer = (this.viewerFlags.toInt() and ReadingMode.MASK),
        viewer_flags = this.viewerFlags.toInt(),
        issueFlags = this.issueFlags.toInt(),
        notes = this.notes,
        initialized = this.initialized,
        memo = this.memo.toByteArray(),
        nextUpdate = this.nextUpdate.toEpochMillisOrZero(),
        creators = this.creators.map { BackupCreator(it.name, it.role.name) },
        publisher = this.publisher,
        startYear = this.startYear,
        issueCount = this.issueCount,
        readingDirection = this.readingDirection?.name,
    )
