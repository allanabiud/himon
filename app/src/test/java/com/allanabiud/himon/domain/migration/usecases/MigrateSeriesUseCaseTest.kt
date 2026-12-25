package com.allanabiud.himon.domain.migration.usecases

import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.migration.models.MigrationFlag
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

class MigrateSeriesUseCaseTest {

    private val current = Series.create().copy(id = 1, source = 10, title = "Series")
    private val target = Series.create().copy(id = 2, source = 20, title = "Series")

    private val sourcePreferences = mockk<SourcePreferences>()
    private val sourceManager = mockk<SourceManager>()
    private val downloadManager = mockk<DownloadManager>(relaxed = true)
    private val updateSeries = mockk<UpdateSeries>()
    private val getIssuesBySeriesId = mockk<GetIssuesBySeriesId>()
    private val issueRepository = mockk<IssueRepository>(relaxed = true)
    private val syncReadingProgress = mockk<SyncReadingProgress>(relaxed = true)
    private val updateSeriesFromRemote = mockk<UpdateSeriesFromRemote>()

    private val migrateSeries = MigrateSeriesUseCase(
        scope = CoroutineScope(Dispatchers.Unconfined),
        sourcePreferences = sourcePreferences,
        sourceManager = sourceManager,
        downloadManager = downloadManager,
        updateSeries = updateSeries,
        getIssuesBySeriesId = getIssuesBySeriesId,
        issueRepository = issueRepository,
        syncReadingProgress = syncReadingProgress,
        getCategories = mockk(),
        setSeriesCategories = mockk(),
        coverCache = mockk(),
        updateSeriesFromRemote = updateSeriesFromRemote,
    )

    @BeforeEach
    fun setup() {
        every { sourcePreferences.migrationFlags.get() } returns
            setOf(MigrationFlag.ISSUE, MigrationFlag.REMOVE_DOWNLOAD)
        coEvery { sourceManager.get(any()) } returns mockk()
        coEvery { updateSeriesFromRemote(target, fetchIssues = true) } returns Result.success(mockk())
        coEvery { updateSeries.awaitAll(any()) } returns true
        coEvery { getIssuesBySeriesId.await(1) } returns listOf(issue(11, 1), issue(12, 2, read = true))
        coEvery { getIssuesBySeriesId.await(2) } returns
            listOf(issue(21, 1), issue(22, 2, read = true), issue(23, 3))
    }

    @Test
    fun `newly read issues are queued for the new source`() = runTest {
        migrateSeries(current, target, replace = true) shouldBe true

        coVerify(exactly = 1) { syncReadingProgress.queue(match { issues -> issues.map { it.id } == listOf(21L) }) }
        coVerify { downloadManager.deleteSeries(current, any()) }
    }

    @Test
    fun `an unreachable source fails and changes nothing`() = runTest {
        coEvery { updateSeriesFromRemote(target, fetchIssues = true) } returns Result.failure(IOException())

        migrateSeries(current, target, replace = true) shouldBe false
        verifyCurrentKept()
    }

    @Test
    fun `read marks that can't be saved keep the current series`() = runTest {
        coEvery { issueRepository.updateAll(any()) } throws IOException()

        migrateSeries(current, target, replace = true) shouldBe false
        verifyCurrentKept()
    }

    @Test
    fun `downloads are kept if the library can't be updated`() = runTest {
        coEvery { updateSeries.awaitAll(any()) } returns false

        migrateSeries(current, target, replace = true) shouldBe false
        coVerify(exactly = 0) { downloadManager.deleteSeries(any(), any()) }
    }

    private fun verifyCurrentKept() {
        coVerify(exactly = 0) {
            updateSeries.awaitAll(any())
            syncReadingProgress.queue(any())
            downloadManager.deleteSeries(any(), any())
        }
    }

    private fun issue(id: Long, number: Int, read: Boolean = false) =
        Issue.create().copy(id = id, issueNumber = number.toDouble(), read = read)
}
