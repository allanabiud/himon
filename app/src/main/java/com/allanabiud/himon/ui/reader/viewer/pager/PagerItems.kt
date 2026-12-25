package com.allanabiud.himon.ui.reader.viewer.pager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.allanabiud.himon.ui.reader.model.InsertPage
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.PagePair
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues
import com.allanabiud.himon.ui.reader.viewer.viewerItems

/**
 * Items of a pager, where [ViewerIssues] updates are posted, inverted when the pager [isReversed] reads right to
 * left. Wide pages split in two get an [InsertPage] for their second half, unless pages are shown in [PagePair]s.
 */
class PagerItems(private val isReversed: Boolean) {

    /**
     * List of currently set items.
     */
    var items: List<Any> by mutableStateOf(emptyList())
        private set

    /**
     * [items] before pages were paired.
     */
    private var singleItems: List<Any> = emptyList()
        set(value) {
            field = value
            items = when {
                !isPaired -> value
                isReversed -> pairPages(value.asReversed(), pagesAlone::contains).asReversed()
                else -> pairPages(value, pagesAlone::contains)
            }
        }

    /**
     * Pages that turned out to need the screen for themselves.
     */
    private val pagesAlone = mutableSetOf<ReaderPage>()

    /**
     * Whether pages are shown two by two.
     */
    var isPaired = false
        set(value) {
            if (field == value) return
            field = value
            if (value) preprocessed = emptyList()
            singleItems = if (value) singleItems.filterNot { it is InsertPage } else singleItems
        }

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
        singleItems = newItems

        // The pager only follows the pages it has laid out, so before its first layout it would stay at the same
        // position while pages are added in front, e.g. the next issue's in right to left, and land in another
        // issue
        val position = currentItem?.let(::positionOf).takeIf { it != -1 && it != currentPosition }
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

        singleItems = singleItems.toMutableList().apply { add(placeAtIndex, newPage) }
        return true
    }

    fun cleanupPageSplit() {
        singleItems = singleItems.filterNot { it is InsertPage }
    }

    /**
     * Shows [pages] without another one next to them, and returns whether that is new.
     */
    fun showAlone(pages: Collection<ReaderPage>): Boolean {
        if (!pagesAlone.addAll(pages)) return false
        singleItems = singleItems
        return true
    }

    /**
     * The position of [item], or of its page if that was paired differently meanwhile. -1 if there is none.
     */
    fun positionOf(item: Any): Int {
        val position = items.indexOf(item)
        if (position != -1) return position
        val page = when (item) {
            is PagePair -> item.first
            is InsertPage -> item.parent
            else -> item
        }
        return items.indexOfFirst { it == page || (it is PagePair && (it.first == page || it.second == page)) }
    }

    /**
     * Where the pager goes after the items change: to [position] to stay on the same item, then to [insertPage] at
     * the end of the issue, which it would skip otherwise.
     */
    class Update(val position: Int?, val insertPage: InsertPage?)
}
