package eu.kanade.domain.chapter.interactor

import android.content.Context
import app.himon.source.ProgressSync
import app.himon.source.model.IssueProgress
import app.himon.source.model.ReadingState
import dev.zacsweers.metro.Inject
import eu.kanade.domain.chapter.service.ReadingProgressWorker
import eu.kanade.domain.chapter.store.PendingProgressStore
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ChapterUpdate
import tachiyomi.domain.chapter.repository.ChapterRepository
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.repository.MangaRepository
import tachiyomi.domain.source.model.toSourceIssue
import tachiyomi.domain.source.model.toSourceSeries
import tachiyomi.domain.source.service.SourceManager
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Keeps the reading progress in sync with the sources that support it.
 */
@Inject
class SyncReadingProgress(
    private val context: Context,
    private val sourceManager: SourceManager,
    private val mangaRepository: MangaRepository,
    private val chapterRepository: ChapterRepository,
    private val pendingProgressStore: PendingProgressStore,
) {

    /**
     * Queues the progress of chapters the user just changed, to be sent in the background.
     */
    suspend fun queue(chapters: List<Chapter>) {
        val chapterIds = chapters.groupBy { it.mangaId }
            .filterKeys { sourceManager.get(mangaRepository.getMangaById(it).source) is ProgressSync }
            .flatMap { (_, chapters) -> chapters.map { it.id } }
        if (chapterIds.isEmpty()) return

        pendingProgressStore.add(chapterIds, Clock.System.now())
        ReadingProgressWorker.start(context)
    }

    /**
     * Sends the queued progress, of one manga or of all of them.
     *
     * @return whether everything that could be sent was.
     */
    suspend fun push(mangaId: Long? = null): Boolean {
        val pending = pendingProgressStore.getAll()
        val chapters = pending.keys.mapNotNull { chapterRepository.getChapterById(it) }
        pendingProgressStore.remove(pending - chapters.mapTo(HashSet()) { it.id })

        var sentAll = true
        chapters.groupBy { it.mangaId }
            .filterKeys { mangaId == null || it == mangaId }
            .forEach { (id, chapters) ->
                val manga = mangaRepository.getMangaById(id)
                // Stays queued in case the extension comes back
                val source = sourceManager.get(manga.source) ?: return@forEach
                if (source !is ProgressSync) return@forEach
                try {
                    send(source, manga, chapters.associateWith { pending.getValue(it.id) })
                    pendingProgressStore.remove(chapters.associate { it.id to pending.getValue(it.id) })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e) { "Failed to send reading progress to ${source.name}" }
                    sentAll = false
                }
            }
        return sentAll
    }

    /**
     * Updates the manga's chapters with the progress its source has. Progress that couldn't be sent yet is kept.
     */
    suspend fun pull(manga: Manga) {
        try {
            val source = sourceManager.get(manga.source) as? ProgressSync ?: return
            push(manga.id)

            val chapters = chapterRepository.getChapterByMangaId(manga.id)
            if (chapters.isEmpty()) return

            val progress = source.getProgress(manga.toSourceSeries(), chapters.map { it.toSourceIssue() })
                .associateBy { it.issue.key }
            // Read after the request, as the user may have kept reading during it
            val pending = pendingProgressStore.getAll()
            val updates = chapters
                .filter { it.id !in pending }
                .mapNotNull { chapter -> progress[chapter.url]?.let { getUpdate(chapter, it) } }
            if (updates.isNotEmpty()) chapterRepository.updateAll(updates)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to get reading progress for ${manga.title}" }
        }
    }

    /**
     * Sends the progress of [chapters], made at the time each is mapped to, unless the source has newer progress from
     * another device.
     */
    private suspend fun send(source: ProgressSync, manga: Manga, chapters: Map<Chapter, Instant>) {
        val series = manga.toSourceSeries()
        val issues = chapters.keys.associateWith { it.toSourceIssue() }
        val remote = source.getProgress(series, issues.values.toList()).associateBy { it.issue.key }
        val toSend = chapters.filter { (chapter, changedAt) ->
            val remoteReadAt = remote[chapter.url]?.readAt
            remoteReadAt == null || remoteReadAt <= changedAt + CLOCK_TOLERANCE
        }
        if (toSend.isEmpty()) return

        source.setProgress(
            series,
            toSend.map { (chapter, changedAt) ->
                val state = when {
                    chapter.read -> ReadingState.Finished
                    chapter.lastPageRead > 0 -> ReadingState.OnPage(chapter.lastPageRead)
                    else -> ReadingState.Unread
                }
                IssueProgress(issues.getValue(chapter), state, changedAt)
            },
        )
    }

    /**
     * The source can't tell a chapter that was never synced from one marked as unread, so it never removes progress.
     */
    private fun getUpdate(chapter: Chapter, progress: IssueProgress): ChapterUpdate? {
        val state = progress.state
        val newRead = chapter.read || state is ReadingState.Finished
        val newPage = (state as? ReadingState.OnPage)?.index?.takeIf { it > 0 } ?: chapter.lastPageRead
        if (newRead == chapter.read && newPage == chapter.lastPageRead) return null

        return ChapterUpdate(chapter.id) {
            read = newRead
            lastPageRead = newPage
        }
    }

    private companion object {
        /** How far the clocks of this device and the source's may be apart. */
        val CLOCK_TOLERANCE = 5.minutes
    }
}
