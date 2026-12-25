package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.source.IssueRating
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException

class RateIssueTest {

    private val source = mockk<IssueRating>(relaxed = true)
    private val issueRepository = mockk<IssueRepository>(relaxed = true)
    private val rateIssue = RateIssue(issueRepository)
    private val issue = Issue.create().copy(id = 1, url = "issue", rating = 3)

    @Test
    fun `a rating is saved on both sides`() = runTest {
        val update = slot<IssueUpdate>()
        coEvery { issueRepository.update(capture(update)) } returns Unit

        rateIssue.await(source, issue, 5)

        coVerify { source.setRating(match { it.key == "issue" }, 5) }
        update.captured.rating shouldBe 5
    }

    @Test
    fun `removing a rating sends none`() = runTest {
        rateIssue.await(source, issue, 0)

        coVerify { source.setRating(any(), null) }
    }

    @Test
    fun `nothing changes when the source can't save it`() = runTest {
        coEvery { source.setRating(any(), any()) } throws IOException()

        shouldThrow<IOException> { rateIssue.await(source, issue, 5) }

        coVerify(exactly = 0) { issueRepository.update(any()) }
    }
}
