package eu.kanade.presentation.manga.components

import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import tachiyomi.domain.chapter.model.Chapter

@Execution(ExecutionMode.CONCURRENT)
class IssueGridTest {

    @Test
    fun `issues fill rows up to the column count`() {
        val issues = List(5) { issue(it) }

        issues.toIssueGridRows(3) shouldBe listOf(issues.subList(0, 3), issues.subList(3, 5))
    }

    @Test
    fun `missing issues take a row of their own`() {
        val missing = ChapterList.MissingCount(id = "1-0", count = 2)
        val list = listOf(issue(0), missing, issue(1), issue(2))

        list.toIssueGridRows(3) shouldBe listOf(listOf(issue(0)), listOf(missing), listOf(issue(1), issue(2)))
    }

    @Test
    fun `no issues make no rows`() {
        emptyList<ChapterList>().toIssueGridRows(3) shouldBe emptyList()
    }

    @Test
    fun `five columns are only offered on tablets`() {
        issueGridColumnChoices(isTabletUi = false).toList() shouldBe listOf(2, 3, 4)
        issueGridColumnChoices(isTabletUi = true).toList() shouldBe listOf(2, 3, 4, 5)
    }

    private fun issue(id: Int) = ChapterList.Item(
        chapter = Chapter.create().copy(id = id.toLong()),
        downloadState = Download.State.NOT_DOWNLOADED,
    )
}
