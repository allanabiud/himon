package com.allanabiud.himon.domain.issue.service

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.source.model.IssueFormat
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class MissingIssuesTest {

    @Test
    fun `missingIssuesCount returns 0 when empty list`() {
        emptyList<Issue>().missingIssuesCount() shouldBe 0
    }

    @Test
    fun `missingIssuesCount returns 0 when all unknown issue numbers`() {
        issues(-1.0, -1.0, -1.0).missingIssuesCount() shouldBe 0
    }

    @Test
    fun `missingIssuesCount handles repeated base issue numbers`() {
        issues(1.0, 1.0, 1.1, 1.5, 1.6, 1.99).missingIssuesCount() shouldBe 0
    }

    @Test
    fun `missingIssuesCount returns number of missing issues`() {
        issues(-1.0, 1.0, 2.0, 2.2, 4.0, 6.0, 10.0, 11.0).missingIssuesCount() shouldBe 5
    }

    @Test
    fun `calculateIssueGap returns difference`() {
        calculateIssueGap(issue(10.0), issue(9.0)) shouldBe 0f
        calculateIssueGap(issue(10.0), issue(8.0)) shouldBe 1f
        calculateIssueGap(issue(10.0), issue(8.5)) shouldBe 1f
        calculateIssueGap(issue(10.0), issue(1.1)) shouldBe 8f

        calculateIssueGap(10.0, 9.0) shouldBe 0f
        calculateIssueGap(10.0, 8.0) shouldBe 1f
        calculateIssueGap(10.0, 8.5) shouldBe 1f
        calculateIssueGap(10.0, 1.1) shouldBe 8f
    }

    @Test
    fun `calculateIssueGap returns 0 if either are not valid issue numbers`() {
        calculateIssueGap(issue(-1.0), issue(10.0)) shouldBe 0
        calculateIssueGap(issue(99.0), issue(-1.0)) shouldBe 0

        calculateIssueGap(-1.0, 10.0) shouldBe 0
        calculateIssueGap(99.0, -1.0) shouldBe 0
    }

    @Test
    fun `other formats don't count as missing issues`() {
        val annual = issue(4.0).copy(format = IssueFormat.ANNUAL)
        (issues(1.0, 2.0) + annual).missingIssuesCount() shouldBe 0
        (issues(1.0, 3.0) + issue(2.0).copy(format = IssueFormat.COLLECTION)).missingIssuesCount() shouldBe 1
        calculateIssueGap(annual, issue(1.0)) shouldBe 0
    }

    private fun issues(vararg numbers: Double) = numbers.map(::issue)

    private fun issue(number: Double) = Issue.create().copy(
        issueNumber = number,
    )
}
