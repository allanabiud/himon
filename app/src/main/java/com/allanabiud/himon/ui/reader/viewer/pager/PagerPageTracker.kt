package com.allanabiud.himon.ui.reader.viewer.pager

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.ui.reader.model.InsertPage
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.PagePair
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues

/**
 * The item a pager of [items] is on, shared by the view and Compose pagers. It tells [activity] of each new page,
 * preloads the issues around it, and gives [onPageHolderSelected] the page along with whether it was reached moving
 * forward. Issues set while the pager moves are held until it's idle and then given to [setIssuesNow].
 */
class PagerPageTracker(
    private val activity: ReaderActivity,
    private val items: PagerItems,
    private val setIssuesNow: (ViewerIssues) -> Unit,
    private val onPageHolderSelected: (page: ReaderPage, forward: Boolean) -> Unit,
) {

    /**
     * Currently active item. It can be an issue page, the last one of a [PagePair], or an issue transition.
     */
    var currentPage: Any? = null
        private set

    /**
     * Viewer issues to set when the pager enters idle mode. Otherwise, if the view was settling
     * or dragging, there'd be a noticeable and annoying jump.
     */
    private var awaitingIdleViewerIssues: ViewerIssues? = null

    /**
     * Whether the pager is currently in idle mode. It sets the awaiting issues if setting
     * this field to true.
     */
    var isIdle = true
        set(value) {
            field = value
            if (value) {
                awaitingIdleViewerIssues?.let { viewerIssues ->
                    setIssuesNow(viewerIssues)
                    awaitingIdleViewerIssues = null
                    if (viewerIssues.currIssue.pages?.size == 1) {
                        items.nextTransition?.to?.let(activity::requestPreloadIssue)
                    }
                }
            }
        }

    /**
     * Sets the given [issues] now if the pager is idle, otherwise once it becomes idle.
     */
    fun setIssues(issues: ViewerIssues) {
        if (isIdle) {
            setIssuesNow(issues)
        } else {
            awaitingIdleViewerIssues = issues
        }
    }

    /**
     * Called when a new page (either a [ReaderPage] or [IssueTransition]) is marked as active
     */
    fun onPageChange(position: Int) {
        val page = items.items.getOrNull(position).let { if (it is PagePair) it.second else it }
        if (page != null && currentPage != page) {
            val allowPreload = checkAllowPreload(page as? ReaderPage)
            val forward = when {
                currentPage is ReaderPage && page is ReaderPage -> {
                    // if both pages have the same number, it's a split page with an InsertPage
                    if (page.number == (currentPage as ReaderPage).number) {
                        // the InsertPage is always the second in the reading direction
                        page is InsertPage
                    } else {
                        page.number > (currentPage as ReaderPage).number
                    }
                }
                currentPage is IssueTransition.Prev && page is ReaderPage ->
                    false
                else -> true
            }
            currentPage = page
            when (page) {
                is ReaderPage -> onReaderPageSelected(page, allowPreload, forward)
                is IssueTransition -> onTransitionSelected(page)
            }
        }
    }

    private fun checkAllowPreload(page: ReaderPage?): Boolean {
        // Page is transition page - preload allowed
        page ?: return true

        // Initial opening - preload allowed
        currentPage ?: return true

        // Allow preload for
        // 1. Going to next issue from issue transition
        // 2. Going between pages of same issue
        // 3. Next issue page
        return when (page.issue) {
            (currentPage as? IssueTransition.Next)?.to -> true
            (currentPage as? ReaderPage)?.issue -> true
            items.nextTransition?.to -> true
            else -> false
        }
    }

    /**
     * Called when a [ReaderPage] is marked as active. It notifies the
     * activity of the change and requests the preload of the next issue if this is the last page.
     */
    private fun onReaderPageSelected(page: ReaderPage, allowPreload: Boolean, forward: Boolean) {
        val pages = page.issue.pages ?: return
        logcat { "onReaderPageSelected: ${page.number}/${pages.size}" }
        activity.onPageSelected(page)

        // Notify holder of page change
        onPageHolderSelected(page, forward)

        // Skip preload on inserts it causes unwanted page jumping
        if (page is InsertPage) {
            return
        }

        // Preload next issue once we're within the last 5 pages of the current issue
        val inPreloadRange = pages.size - page.number < 5
        if (inPreloadRange && allowPreload && page.issue == items.currentIssue) {
            logcat { "Request preload next issue because we're at page ${page.number} of ${pages.size}" }
            items.nextTransition?.to?.let(activity::requestPreloadIssue)
        }
    }

    /**
     * Called when an [IssueTransition] is marked as active. It request the
     * preload of the destination issue of the transition.
     */
    private fun onTransitionSelected(transition: IssueTransition) {
        logcat { "onTransitionSelected: $transition" }
        val toIssue = transition.to
        if (toIssue != null) {
            logcat { "Request preload destination issue because we're on the transition" }
            activity.requestPreloadIssue(toIssue)
        } else if (transition is IssueTransition.Next) {
            // No more issues, show menu because the user is probably going to close the reader
            activity.showMenu()
        }
    }
}
