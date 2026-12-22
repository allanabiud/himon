package eu.kanade.domain.chapter.interactor

import app.himon.source.Source
import app.himon.source.model.IssueFormat
import app.himon.source.model.SourceIssue
import dev.zacsweers.metro.Inject
import eu.kanade.domain.manga.interactor.GetExcludedScanlators
import eu.kanade.domain.manga.interactor.UpdateManga
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.download.DownloadProvider
import tachiyomi.data.chapter.ChapterSanitizer
import tachiyomi.domain.chapter.interactor.ShouldUpdateDbChapter
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ChapterRemoteUpdate
import tachiyomi.domain.chapter.model.NoChaptersException
import tachiyomi.domain.chapter.repository.ChapterRepository
import tachiyomi.domain.chapter.service.ChapterRecognition
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.toChapter
import tachiyomi.source.local.isLocal
import java.lang.Long.max
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Inject
class SyncChaptersWithSource(
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
    private val chapterRepository: ChapterRepository,
    private val shouldUpdateDbChapter: ShouldUpdateDbChapter,
    private val updateManga: UpdateManga,
    private val getExcludedScanlators: GetExcludedScanlators,
    private val libraryPreferences: LibraryPreferences,
) {

    /**
     * Method to synchronize db chapters with source ones
     *
     * @param sourceIssues the issues from the source, in reading order.
     * @param manga the manga the chapters belong to.
     * @param source the source the manga belongs to.
     * @return Newly added chapters
     */
    suspend fun await(
        sourceIssues: List<SourceIssue>,
        manga: Manga,
        source: Source,
    ): List<Chapter> {
        if (sourceIssues.isEmpty() && !source.isLocal()) {
            throw NoChaptersException()
        }

        val now = Clock.System.now()

        val sourceChapters = sourceIssues
            .distinctBy { it.key }
            // Kept from the most to the least recent
            .asReversed()
            .mapIndexed { i, issue ->
                issue.toChapter().copy(
                    name = with(ChapterSanitizer) { issue.name.sanitize(manga.title) },
                    mangaId = manga.id,
                    sourceOrder = i.toLong(),
                )
            }

        val dbChapters = chapterRepository.getChapterByMangaId(manga.id)
        val dbChaptersByUrl = dbChapters.associateBy { it.url }

        val newChapters = mutableListOf<Chapter>()
        val updatedChapters = mutableListOf<ChapterRemoteUpdate>()
        val sourceUrls = mutableSetOf<String>()

        // Used to not set upload date of older chapters
        // to a higher value than newer chapters
        var maxSeenUploadDate: Instant? = null

        // Recognize chapter numbers, from the whole list since names alone don't always tell.
        val recognizedChapters = sourceChapters
            .zip(ChapterRecognition.parseChapterNumbers(manga.title, sourceChapters)) { chapter, numbering ->
                chapter.copy(chapterNumber = numbering.chapter?.let(ChapterRecognition::toDouble) ?: -1.0)
            }

        for (chapter in recognizedChapters) {
            if (!sourceUrls.add(chapter.url)) continue

            val dbChapter = dbChaptersByUrl[chapter.url]

            if (dbChapter == null) {
                val toAddChapter = if (chapter.dateUpload == null) {
                    chapter.copy(dateUpload = maxSeenUploadDate ?: now)
                } else {
                    maxSeenUploadDate = listOfNotNull(maxSeenUploadDate, chapter.dateUpload).maxOrNull()
                    chapter
                }
                newChapters.add(toAddChapter)
            } else {
                if (shouldUpdateDbChapter.await(dbChapter, chapter)) {
                    val shouldRenameChapter = downloadProvider.isChapterDirNameChanged(dbChapter, chapter) &&
                        downloadManager.isChapterDownloaded(
                            dbChapter.name,
                            dbChapter.scanlator,
                            dbChapter.url,
                            manga.title,
                            manga.source,
                        )

                    if (shouldRenameChapter) {
                        downloadManager.renameChapter(source, manga, dbChapter, chapter)
                    }

                    updatedChapters.add(
                        ChapterRemoteUpdate(
                            id = dbChapter.id,
                            name = chapter.name,
                            chapterNumber = chapter.chapterNumber,
                            printedNumber = chapter.printedNumber,
                            format = chapter.format,
                            releaseDate = chapter.releaseDate,
                            pageCount = chapter.pageCount,
                            coverUrl = chapter.coverUrl,
                            scanlator = chapter.scanlator,
                            sourceOrder = chapter.sourceOrder,
                            dateUpload = chapter.dateUpload,
                            memo = chapter.memo,
                        ),
                    )
                }
            }
        }

        val removedChapters = dbChapters.filterNot { it.url in sourceUrls }

        // The source no longer lists these, so their queued downloads could only fail
        removedChapters.mapNotNull { downloadManager.getQueuedDownloadOrNull(it.id) }
            .takeIf { it.isNotEmpty() }
            ?.let { downloadManager.cancelQueuedDownloads(it) }

        // Return if there's nothing to add, delete, or update to avoid unnecessary db transactions.
        if (newChapters.isEmpty() && removedChapters.isEmpty() && updatedChapters.isEmpty()) {
            return emptyList()
        }

        val changedOrDuplicateReadUrls = mutableSetOf<String>()

        val deletedChapterNumbers = mutableSetOf<Pair<IssueFormat, Double>>()
        val deletedReadChapterNumbers = mutableSetOf<Pair<IssueFormat, Double>>()
        val deletedBookmarkedChapterNumbers = mutableSetOf<Pair<IssueFormat, Double>>()

        val readChapterNumbers = dbChapters
            .asSequence()
            .filter { it.read && it.isRecognizedNumber }
            .map { it.duplicateKey }
            .toSet()

        removedChapters.forEach { chapter ->
            if (chapter.read) deletedReadChapterNumbers.add(chapter.duplicateKey)
            if (chapter.bookmark) deletedBookmarkedChapterNumbers.add(chapter.duplicateKey)
            deletedChapterNumbers.add(chapter.duplicateKey)
        }

        val deletedChapterNumberDateFetchMap = removedChapters.sortedByDescending { it.dateFetch }
            .associate { it.duplicateKey to it.dateFetch }

        val markDuplicateAsRead = libraryPreferences.markDuplicateReadChapterAsRead.get()
            .contains(LibraryPreferences.MARK_DUPLICATE_CHAPTER_READ_NEW)

        // Date fetch is set in such a way that the upper ones will have bigger value than the lower ones
        var itemCount = newChapters.size
        val toAdd = newChapters.map { toAddItem ->
            var chapter = toAddItem.copy(dateFetch = now + (itemCount--).milliseconds)

            if (chapter.duplicateKey in readChapterNumbers && markDuplicateAsRead) {
                changedOrDuplicateReadUrls.add(chapter.url)
                chapter = chapter.copy(read = true)
            }

            if (!chapter.isRecognizedNumber || chapter.duplicateKey !in deletedChapterNumbers) return@map chapter

            chapter = chapter.copy(
                read = chapter.duplicateKey in deletedReadChapterNumbers,
                bookmark = chapter.duplicateKey in deletedBookmarkedChapterNumbers,
            )

            // Try to to use the fetch date of the original entry to not pollute 'Updates' tab
            deletedChapterNumberDateFetchMap[chapter.duplicateKey]?.let {
                chapter = chapter.copy(dateFetch = it)
            }

            changedOrDuplicateReadUrls.add(chapter.url)

            chapter
        }

        val added = chapterRepository.updateFromRemote(
            removedIds = removedChapters.map { it.id },
            added = toAdd,
            updated = updatedChapters,
        )

        val excludedScanlators = getExcludedScanlators.await(manga.id).toHashSet()

        // Set this manga as updated since chapters were changed
        // Note that last_update actually represents last time the chapter list changed at all
        updateManga.awaitUpdateLastUpdate(manga.id)

        return added.filterNot { it.url in changedOrDuplicateReadUrls || it.scanlator in excludedScanlators }
    }
}
