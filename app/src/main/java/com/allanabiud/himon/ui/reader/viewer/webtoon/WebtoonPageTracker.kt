package com.allanabiud.himon.ui.reader.viewer.webtoon

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.ReaderPage
import kotlin.math.abs

/**
 * The item a webtoon viewer of [items] is on, shared by the view and Compose viewers. It tells [activity] of each new
 * page and preloads the issues around it. A scroll further than [hideThreshold] hides the menu.
 */
class WebtoonPageTracker(
    private val activity: ReaderActivity,
    private val items: WebtoonItems,
    private val hideThreshold: Int,
) {

    /**
     * Currently active item. It can be an issue page or an issue transition.
     */
    var currentPage: Any? = null
        private set

    /**
     * Marks the item at [position], the last one whose end is visible, as active.
     */
    fun onScrolled(position: Int) {
        val item = items.items.getOrNull(position)
        val allowPreload = checkAllowPreload(item as? ReaderPage)
        if (item != null && currentPage != item) {
            currentPage = item
            when (item) {
                is ReaderPage -> onPageSelected(item, allowPreload)
                is IssueTransition -> onTransitionSelected(item)
            }
        }
    }

    /**
     * Called when the list scrolled by [dy] pixels, leaving the items from [firstVisible] to [lastEndVisible] on
     * screen.
     */
    fun onScrolledBy(dy: Float, firstVisible: Int, lastEndVisible: Int) {
        if (abs(dy) > hideThreshold && activity.viewModel.state.value.menuVisible) {
            activity.hideMenu()
        }

        if (dy < 0) {
            val firstItem = items.items.getOrNull(firstVisible)
            if (firstItem is IssueTransition.Prev && firstItem.to != null) {
                activity.requestPreloadIssue(firstItem.to)
            }
        }

        val lastItem = items.items.getOrNull(lastEndVisible)
        if (lastItem is IssueTransition.Next && lastItem.to == null) {
            activity.showMenu()
        }
    }

    private fun checkAllowPreload(page: ReaderPage?): Boolean {
        // Page is transition page - preload allowed
        page ?: return true

        // Initial opening - preload allowed
        currentPage ?: return true

        // Allow preload for
        // 1. Going between pages of same issue
        // 2. Next issue page
        return when (page.issue) {
            (currentPage as? ReaderPage)?.issue -> true
            lastIssue() -> true
            else -> false
        }
    }

    /**
     * Called when a [page] is marked as active. It notifies the activity of the change and requests the preload of
     * the next issue if this is the last page.
     */
    private fun onPageSelected(page: ReaderPage, allowPreload: Boolean) {
        val pages = page.issue.pages ?: return
        logcat { "onPageSelected: ${page.number}/${pages.size}" }
        activity.onPageSelected(page)

        // Preload next issue once we're within the last 5 pages of the current issue
        val inPreloadRange = pages.size - page.number < 5
        if (inPreloadRange && allowPreload && page.issue == items.currentIssue) {
            logcat { "Request preload next issue because we're at page ${page.number} of ${pages.size}" }
            val transitionIssue = lastIssue()
            if (transitionIssue != null) {
                logcat { "Requesting to preload issue ${transitionIssue.issue.issueNumber}" }
                activity.requestPreloadIssue(transitionIssue)
            }
        }
    }

    /**
     * Called when a [transition] is marked as active. It request the preload of the destination issue of the
     * transition.
     */
    private fun onTransitionSelected(transition: IssueTransition) {
        logcat { "onTransitionSelected: $transition" }
        val toIssue = transition.to
        if (toIssue != null) {
            logcat { "Request preload destination issue because we're on the transition" }
            activity.requestPreloadIssue(toIssue)
        }
    }

    /**
     * The issue at the end of the list: the next transition's, or that of the next issue's pages.
     */
    private fun lastIssue() = when (val lastItem = items.items.lastOrNull()) {
        is IssueTransition.Next -> lastItem.to
        is ReaderPage -> lastItem.issue
        else -> null
    }
}
