package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.issue.store.PendingProgressStore
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.source.ProgressSync
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.ReadingState
import com.allanabiud.himon.source.model.SourceIssue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SyncReadingProgressTest {

    private val series = Series.create().copy(id = 1, source = 10, title = "Series", url = "series")
    private val source = mockk<Source>(moreInterfaces = arrayOf(ProgressSync::class))
    private val progressSync = source as ProgressSync
    private val sourceManager = mockk<SourceManager>()
    private val seriesRepository = mockk<SeriesRepository>()
    private val issueRepository = mockk<IssueRepository>(relaxed = true)
    private val pendingProgressStore = mockk<PendingProgressStore>(relaxed = true)

    private val syncReadingProgress = SyncReadingProgress(
        context = mockk(),
        sourceManager = sourceManager,
        seriesRepository = seriesRepository,
        issueRepository = issueRepository,
        pendingProgressStore = pendingProgressStore,
    )

    @BeforeEach
    fun setup() {
        coEvery { sourceManager.get(10) } returns source
        coEvery { seriesRepository.getSeriesById(1) } returns series
        every { pendingProgressStore.getAll() } returns emptyMap()
        coEvery { progressSync.getProgress(any(), any()) } returns emptyList()
        coEvery { progressSync.setProgress(any(), any()) } returns Unit
    }

    @Test
    fun `progress from the source is applied`() = runTest {
        val updates = pull(issue(1), progress(1, ReadingState.OnPage(7)))

        updates.single().run {
            id shouldBe 1
            read shouldBe false
            lastPageRead shouldBe 7
        }
    }

    @Test
    fun `the source is not asked on the calling thread`() = runTest {
        val caller = Thread.currentThread()
        var asked: Thread? = null
        coEvery { issueRepository.getIssueBySeriesId(1) } returns listOf(issue(1))
        coEvery { progressSync.getProgress(any(), any()) } answers {
            asked = Thread.currentThread()
            emptyList()
        }

        syncReadingProgress.pull(series)

        asked shouldNotBe null
        asked shouldNotBe caller
    }

    @Test
    fun `an issue read again elsewhere follows the source`() = runTest {
        pull(issue(1, page = 12), progress(1, ReadingState.OnPage(3))).single().lastPageRead shouldBe 3
    }

    @Test
    fun `an unread issue in the source keeps the local progress`() = runTest {
        pull(issue(1, page = 12), progress(1, ReadingState.Unread)) shouldBe emptyList()
    }

    @Test
    fun `a read issue never becomes unread`() = runTest {
        pull(issue(1, page = 20, read = true), progress(1, ReadingState.OnPage(3))).single().read shouldBe true
    }

    @Test
    fun `progress that is still queued is kept`() = runTest {
        val issue = issue(1, page = 12)
        queued(issue)
        coEvery { progressSync.setProgress(any(), any()) } throws IOException()

        pull(issue, progress(1, ReadingState.OnPage(3))) shouldBe emptyList()
    }

    @Test
    fun `sent progress leaves the queue`() = runTest {
        queued(issue(1, page = 12))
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
        queued(issue(1, page = 12))
        coEvery { progressSync.getProgress(any(), any()) } returns
            listOf(progress(1, ReadingState.OnPage(3), readAt = QUEUED_AT + 1.hours))

        syncReadingProgress.push() shouldBe true

        coVerify(exactly = 0) { progressSync.setProgress(any(), any()) }
        verify { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    @Test
    fun `progress is sent if the source's clock is slightly ahead`() = runTest {
        queued(issue(1, page = 12))
        coEvery { progressSync.getProgress(any(), any()) } returns
            listOf(progress(1, ReadingState.OnPage(3), readAt = QUEUED_AT + 1.minutes))

        syncReadingProgress.push() shouldBe true

        coVerify(exactly = 1) { progressSync.setProgress(any(), any()) }
    }

    @Test
    fun `progress that fails to send stays queued`() = runTest {
        queued(issue(1, page = 12))
        coEvery { progressSync.setProgress(any(), any()) } throws IOException()

        syncReadingProgress.push() shouldBe false

        verify(exactly = 0) { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    @Test
    fun `progress without its extension stays queued without retrying`() = runTest {
        queued(issue(1, page = 12))
        coEvery { sourceManager.get(10) } returns null

        syncReadingProgress.push() shouldBe true

        verify(exactly = 0) { pendingProgressStore.remove(mapOf(1L to QUEUED_AT)) }
    }

    private suspend fun pull(issue: Issue, progress: IssueProgress): List<IssueUpdate> {
        val updates = mutableListOf<IssueUpdate>()
        coEvery { issueRepository.getIssueBySeriesId(1) } returns listOf(issue)
        coEvery { issueRepository.updateAll(any()) } answers { updates += firstArg<List<IssueUpdate>>() }
        coEvery { progressSync.getProgress(any(), any()) } returns listOf(progress)

        syncReadingProgress.pull(series)
        return updates
    }

    private fun queued(issue: Issue) {
        every { pendingProgressStore.getAll() } returns mapOf(issue.id to QUEUED_AT)
        coEvery { issueRepository.getIssueById(issue.id) } returns issue
    }

    private fun issue(id: Long, page: Int = 0, read: Boolean = false) =
        Issue.create().copy(id = id, seriesId = 1, url = "issue/$id", lastPageRead = page, read = read)

    private fun progress(id: Long, state: ReadingState, readAt: Instant? = null) =
        IssueProgress(SourceIssue("issue/$id", ""), state, readAt)

    private companion object {
        val QUEUED_AT = Instant.fromEpochMilliseconds(1_000)
    }
}
