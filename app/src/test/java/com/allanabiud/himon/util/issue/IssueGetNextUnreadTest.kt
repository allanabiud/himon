package com.allanabiud.himon.util.issue

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class IssueGetNextUnreadTest {

    private val ascending = Series.create().copy(issueFlags = Series.ISSUE_SORT_ASC)
    private val descending = Series.create().copy(issueFlags = Series.ISSUE_SORT_DESC)

    private fun issue(id: Long, read: Boolean = false) = Issue.create().copy(id = id, read = read)

    @Test
    fun `an issue left in the middle comes before earlier unread ones`() {
        listOf(issue(1), issue(2), issue(3)).getNextUnread(ascending, lastOpenedId = 2)?.id shouldBe 2
    }

    @Test
    fun `a finished issue leads to the next unread one`() {
        listOf(issue(1, read = true), issue(2, read = true), issue(3))
            .getNextUnread(ascending, lastOpenedId = 2)?.id shouldBe 3
    }

    @Test
    fun `without anything opened the first unread issue comes in reading order`() {
        listOf(issue(3), issue(2), issue(1, read = true)).getNextUnread(descending, lastOpenedId = null)?.id shouldBe 2
    }

    @Test
    fun `nothing is left when everything is read`() {
        listOf(issue(1, read = true)).getNextUnread(ascending, lastOpenedId = 1) shouldBe null
    }
}
