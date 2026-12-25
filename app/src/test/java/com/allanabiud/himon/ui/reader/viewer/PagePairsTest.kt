package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.PagePair
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.viewer.pager.pairPages
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PagePairsTest {

    private fun issue() = ReaderIssue(Issue.create())

    private fun pages(issue: ReaderIssue, count: Int) = List(count) { index ->
        ReaderPage(index).also { it.issue = issue }
    }

    private fun List<Any>.shown() = map {
        when (it) {
            is PagePair -> listOf(it.first.number, it.second.number)
            is ReaderPage -> listOf(it.number)
            else -> emptyList()
        }
    }

    @Test
    fun `the cover stands alone and the pages after it are paired`() {
        pairPages(pages(issue(), 6)) { false }.shown() shouldBe
            listOf(listOf(1), listOf(2, 3), listOf(4, 5), listOf(6))
    }

    @Test
    fun `a wide page leaves the pages around it as they are printed`() {
        pairPages(pages(issue(), 8)) { it.number == 5 }.shown() shouldBe
            listOf(listOf(1), listOf(2, 3), listOf(4), listOf(5), listOf(6, 7), listOf(8))
    }

    @Test
    fun `pages of different issues aren't paired`() {
        val first = issue()
        val second = issue()
        pairPages(pages(first, 2) + pages(second, 3)) { false }.shown() shouldBe
            listOf(listOf(1), listOf(2), listOf(1), listOf(2, 3))
    }

    @Test
    fun `a transition isn't paired`() {
        val issue = issue()
        val items = pages(issue, 2) + IssueTransition.Next(issue, null)
        pairPages(items) { false }.shown() shouldBe listOf(listOf(1), listOf(2), emptyList())
    }
}
