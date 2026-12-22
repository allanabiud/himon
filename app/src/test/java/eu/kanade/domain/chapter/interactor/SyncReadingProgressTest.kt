package eu.kanade.domain.chapter.interactor

import app.himon.source.ProgressSync
import app.himon.source.Source
import app.himon.source.model.IssueProgress
import app.himon.source.model.ReadingState
import app.himon.source.model.SourceIssue
import eu.kanade.domain.chapter.store.PendingProgressStore
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ChapterUpdate
import tachiyomi.domain.chapter.repository.ChapterRepository
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.repository.MangaRepository
import tachiyomi.domain.source.service.SourceManager
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SyncReadingProgressTest {

    private val manga = Manga.create().copy(id = 1, source = 10, title = "Series", url = "series")
    private val source = mockk<Source>(moreInterfaces = arrayOf(ProgressSync::class))
    private val progressSync = source as ProgressSync
    private val sourceManager = mockk<SourceManager>()
    private val mangaRepository = mockk<MangaRepository>()
    private val chapterRepository = mockk<ChapterRepository>(relaxed = true)
    private val pendingProgressStore = mockk<PendingProgressStore>(relaxed = true)

    private val syncReadingProgress = SyncReadingProgress(
        context = mockk(),
        sourceManager = sourceManager,
        mangaRepository = mangaRepository,
        chapterRepository = chapterRepository,
        pendingProgressStore = pendingProgressStore,
    )

    @BeforeEach
    fun setup() {
        coEvery { sourceManager.get(10) } returns source
        coEvery { mangaRepository.getMangaById(1) } returns manga
        every { pendingProgressStore.getAll() } returns emptyMap()
        coEvery { progressSync.getProgress(any(), any()) } returns emptyList()
        coEvery { progressSync.setProgress(any(), any()) } returns Unit
    }

    @Test
    fun `progress from the source is applied`() = runTest {
        val updates = pull(chapter(1), progress(1, ReadingState.OnPage(7)))

        updates.single().run {
            id shouldBe 1
            read shouldBe false
            lastPageRead shouldBe 7
        }
    }

    @Test
    fun `an issue read again elsewhere follows the source`() = runTest {
        pull(chapter(1, page = 12), progress(1, ReadingState.OnPage(3))).single().lastPageRead shouldBe 3
    }

    @Test
    fun `an unread issue in the source keeps the local progress`() = runTest {
        pull(chapter(1, page = 12), progress(1, ReadingState.Unread)) shouldBe emptyList()
    }

    @Test
    fun `a read issue never becomes unread`() = runTest {
        pull(chapter(1, page = 20, read = true), progress(1, ReadingState.OnPage(3))).single().read shouldBe true
    }

    @Test
    fun `progress that is still queued is kept`() = runTest {
        val chapter = chapter(1, page = 12)
        queued(chapter)
        coEvery { progressSync.setProgress(any(), any()) } throws IOException()

        pull(chapter, progress(1, ReadingState.OnPage(3))) shouldBe emptyList()
    }

    @Test
    fun `sent progress leaves the queue`() = runTest {
        queued(chapter(1, page = 12))
        val sent = slot<List<IssueProgress>>()
        coEvery { progressSync.setProgress(any(), capture(sent)) } returns Unit

        syncReadingProgress.push() shouldBe true

        sent.captured.single().run {
            state shouldBe ReadingState.OnPage(12)
            readAt shouldBe QUEUED_AT
        }
        verify { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    @Test
    fun `newer progress in the source is not overwritten`() = runTest {
        queued(chapter(1, page = 12))
        coEvery { progressSync.getProgress(any(), any()) } returns
            listOf(progress(1, ReadingState.OnPage(3), readAt = QUEUED_AT + 1.hours))

        syncReadingProgress.push() shouldBe true

        coVerify(exactly = 0) { progressSync.setProgress(any(), any()) }
        verify { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    @Test
    fun `progress is sent if the source's clock is slightly ahead`() = runTest {
        queued(chapter(1, page = 12))
        coEvery { progressSync.getProgress(any(), any()) } returns
            listOf(progress(1, ReadingState.OnPage(3), readAt = QUEUED_AT + 1.minutes))

        syncReadingProgress.push() shouldBe true

        coVerify(exactly = 1) { progressSync.setProgress(any(), any()) }
    }

    @Test
    fun `progress that fails to send stays queued`() = runTest {
        queued(chapter(1, page = 12))
        coEvery { progressSync.setProgress(any(), any()) } throws IOException()

        syncReadingProgress.push() shouldBe false

        verify(exactly = 0) { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    @Test
    fun `progress without its extension stays queued without retrying`() = runTest {
        queued(chapter(1, page = 12))
        coEvery { sourceManager.get(10) } returns null

        syncReadingProgress.push() shouldBe true

        verify(exactly = 0) { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    private suspend fun pull(chapter: Chapter, progress: IssueProgress): List<ChapterUpdate> {
        val updates = mutableListOf<ChapterUpdate>()
        coEvery { chapterRepository.getChapterByMangaId(1) } returns listOf(chapter)
        coEvery { chapterRepository.updateAll(any()) } answers { updates += firstArg<List<ChapterUpdate>>() }
        coEvery { progressSync.getProgress(any(), any()) } returns listOf(progress)

        syncReadingProgress.pull(manga)
        return updates
    }

    private fun queued(chapter: Chapter) {
        every { pendingProgressStore.getAll() } returns mapOf(chapter.id to QUEUED_AT)
        coEvery { chapterRepository.getChapterById(chapter.id) } returns chapter
    }

    private fun chapter(id: Long, page: Int = 0, read: Boolean = false) =
        Chapter.create().copy(id = id, mangaId = 1, url = "issue/$id", lastPageRead = page, read = read)

    private fun progress(id: Long, state: ReadingState, readAt: Instant? = null) =
        IssueProgress(SourceIssue("issue/$id", ""), state, readAt)

    private companion object {
        val QUEUED_AT = Instant.fromEpochMilliseconds(1_000)
    }
}
