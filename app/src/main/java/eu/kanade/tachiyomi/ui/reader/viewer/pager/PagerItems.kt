package eu.kanade.tachiyomi.ui.reader.viewer.pager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.ui.reader.model.InsertPage
import eu.kanade.tachiyomi.ui.reader.model.IssueTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderIssue
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerIssues
import eu.kanade.tachiyomi.ui.reader.viewer.viewerItems

/**
 * Items of a pager, where [ViewerIssues] updates are posted, inverted when the pager [isReversed] reads right to
 * left. Wide pages split in two get an [InsertPage] for their second half.
 */
class PagerItems(private val isReversed: Boolean) {

    /**
     * List of currently set items.
     */
    var items: List<Any> by mutableStateOf(emptyList())
        private set

    /**
     * Holds preprocessed items so they don't get removed when changing issue
     */
    private var preprocessed: List<InsertPage> = emptyList()

    var nextTransition: IssueTransition.Next? = null
        private set

    var currentIssue: ReaderIssue? = null
        private set

    /**
     * Updates the items with the given [issues] while the pager is at [currentPosition], and returns where it must
     * go next.
     */
    fun setIssues(issues: ViewerIssues, forceTransition: Boolean, currentPosition: Int): Update {
        var insertPageLastPage: InsertPage? = null

        val currPages = issues.currIssue.pages?.toMutableList()?.also { pages ->
            val lastPage = pages.last()

            // Insert preprocessed pages into current page list. Pages of the adjacent issues are split too, and
            // placed by their index, so only this issue's belong here.
            preprocessed.filter { it.issue.issue.id == issues.currIssue.issue.id }
                .sortedByDescending { it.index }
                .forEach { page ->
                    if (lastPage.index == page.index) {
                        insertPageLastPage = page
                    }
                    pages.add(page.index + 1, page)
                }
        }

        val newItems = viewerItems(issues, forceTransition, currPages)
        currentIssue = issues.currIssue
        nextTransition = IssueTransition.Next(issues.currIssue, issues.nextIssue)

        val currentItem = items.getOrNull(currentPosition)

        if (isReversed) {
            newItems.reverse()
        }

        val adjacentIssueIds = setOfNotNull(issues.prevIssue?.issue?.id, issues.nextIssue?.issue?.id)
        preprocessed = preprocessed.filter { it.issue.issue.id in adjacentIssueIds }
        items = newItems

        // The pager only follows the pages it has laid out, so before its first layout it would stay at the same
        // position while pages are added in front, e.g. the next issue's in right to left, and land in another
        // issue
        val position = items.indexOf(currentItem).takeIf { it != -1 && it != currentPosition }
        return Update(position, insertPageLastPage)
    }

    /**
     * Adds [newPage], the second half of [currentPage], and returns whether the items changed.
     */
    fun onPageSplit(currentPage: Any?, newPage: InsertPage): Boolean {
        if (currentPage !is ReaderPage) return false

        val currentIndex = items.indexOf(currentPage)

        // Put aside pages of an adjacent issue until it becomes the current one, so they are not lost on the change
        if (currentPage.issue.issue.id != currentIssue?.issue?.id) {
            val issueId = newPage.issue.issue.id
            if (preprocessed.none { it.issue.issue.id == issueId && it.index == newPage.index }) {
                preprocessed = preprocessed + newPage
            }
            return false
        }

        val placeAtIndex = if (isReversed) currentIndex else currentIndex + 1

        // It will enter a endless cycle of insert pages
        if (isReversed && placeAtIndex - 1 >= 0 && items[placeAtIndex - 1] is InsertPage) {
            return false
        }

        // Same here it will enter a endless cycle of insert pages
        if (items[placeAtIndex] is InsertPage) {
            return false
        }

        items = items.toMutableList().apply { add(placeAtIndex, newPage) }
        return true
    }

    fun cleanupPageSplit() {
        items = items.filterNot { it is InsertPage }
    }

    /**
     * Where the pager goes after the items change: to [position] to stay on the same item, then to [insertPage] at
     * the end of the issue, which it would skip otherwise.
     */
    class Update(val position: Int?, val insertPage: InsertPage?)
}
