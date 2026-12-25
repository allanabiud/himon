package com.allanabiud.himon.presentation.series.components

import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.ui.series.IssueList
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class IssueGridTest {

    @Test
    fun `issues fill rows up to the column count`() {
        val issues = List(5) { issue(it) }

        issues.toIssueGridRows(3) shouldBe listOf(issues.subList(0, 3), issues.subList(3, 5))
    }

    @Test
    fun `missing issues take a row of their own`() {
        val missing = IssueList.MissingCount(id = "1-0", count = 2)
        val list = listOf(issue(0), missing, issue(1), issue(2))

        list.toIssueGridRows(3) shouldBe listOf(listOf(issue(0)), listOf(missing), listOf(issue(1), issue(2)))
    }

    @Test
    fun `no issues make no rows`() {
        emptyList<IssueList>().toIssueGridRows(3) shouldBe emptyList()
    }

    private fun issue(id: Int) = IssueList.Item(
        issue = Issue.create().copy(id = id.toLong()),
        downloadState = Download.State.NOT_DOWNLOADED,
    )
}
