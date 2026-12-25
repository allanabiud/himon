package com.allanabiud.himon.ui.reader.viewer.pager

import android.content.Context
import android.content.res.Configuration
import android.graphics.ColorFilter
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.viewpager.widget.ViewPager
import com.allanabiud.himon.R
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.ui.reader.model.InsertPage
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.PagePair
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues
import com.allanabiud.himon.ui.reader.setting.GeneralSettings
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.viewer.LocalPageColorFilter
import com.allanabiud.himon.ui.reader.viewer.PagedSettings
import com.allanabiud.himon.ui.reader.viewer.ReaderPageImageView.ZoomStartPosition
import com.allanabiud.himon.ui.reader.viewer.Viewer
import com.allanabiud.himon.ui.reader.viewer.collectChanges
import com.allanabiud.himon.ui.reader.viewer.mouseWheelPaging
import com.allanabiud.himon.ui.reader.viewer.position
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlin.math.min

/**
 * Implementation of a [Viewer] to display pages with a [ViewPager].
 */
@Suppress("LeakingThis")
abstract class PagerViewer(val activity: ReaderActivity) : Viewer {

    val graph by lazy { activity.appGraph }
    val downloadManager by lazy { graph.downloadManager }

    private val scope = MainScope()

    /**
     * View pager used by this viewer. It's abstract to implement L2R, R2L and vertical pagers on
     * top of this class.
     */
    val pager = createPager()

    private val settingsViewModel = activity.settingsViewModel

    /**
     * Settings every paged viewer uses, like scale mode on images or tap zones.
     */
    val paged: PagedSettings
        get() = settingsViewModel.paged.value

    /**
     * Settings only the pager viewers use, like splitting double pages.
     */
    val simplePaged: SimplePagedSettings
        get() = settingsViewModel.simplePaged.value.let {
            // Wide pages already have the space of two
            if (showsPagePairs) it.copy(dualPageSplit = false, dualPageRotateToFit = false) else it
        }

    /**
     * Whether pages are shown two by two. Guided reading goes through one page at a time.
     */
    private val showsPagePairs: Boolean
        get() = !settingsViewModel.guided.value.isEnabled &&
            when (settingsViewModel.simplePaged.value.pagePairs) {
                ReaderPreferences.PagePairs.NEVER -> false
                ReaderPreferences.PagePairs.LANDSCAPE ->
                    activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                ReaderPreferences.PagePairs.ALWAYS -> true
            }

    /**
     * Settings shared by every viewer, like allow taps or page transitions.
     */
    val general: GeneralSettings
        get() = settingsViewModel.general.value

    val imageZoomType: ZoomStartPosition
        get() = paged.page.zoomStart.position(
            auto = when (this) {
                is L2RPagerViewer -> ZoomStartPosition.LEFT
                is R2LPagerViewer -> ZoomStartPosition.RIGHT
                else -> ZoomStartPosition.CENTER
            },
        )

    private val pagerItems = PagerItems(isReversed = this is R2LPagerViewer)

    /**
     * Adapter of the pager.
     */
    private val adapter = PagerViewerAdapter(this, pagerItems)

    private val tracker = PagerPageTracker(activity, pagerItems, ::setIssuesInternal) { page, forward ->
        shownPart = getPageHolder(page)?.shownArea() ?: FullArea
        guidedReading.onPageSelected(page, forward)
        if (!guidedReading.isActive) getPageHolder(page)?.onPageSelected(forward)
    }

    /**
     * Currently active item, either a page or an issue transition.
     */
    val currentPage: Any?
        get() = tracker.currentPage

    val guidedReading = GuidedReading(this, scope)

    // Until a page tells, it may take the whole screen
    private var shownPart by mutableStateOf(FullArea)

    override val shownArea: Rect
        get() = shownPart

    /**
     * Called when [holder] shows its page or a part of it somewhere else on the screen.
     */
    fun onShownAreaChanged(holder: PagerPageHolder) {
        if (currentPage in holder.pages) shownPart = holder.shownArea() ?: FullArea
    }

    private val pagerListener = object : ViewPager.SimpleOnPageChangeListener() {
        override fun onPageSelected(position: Int) {
            if (!activity.isScrollingThroughPages) {
                activity.hideMenu()
            }
            tracker.onPageChange(position)
        }

        override fun onPageScrollStateChanged(state: Int) {
            tracker.isIdle = state == ViewPager.SCROLL_STATE_IDLE
        }
    }

    init {
        pagerItems.isPaired = showsPagePairs
        pager.isVisible = false // Don't layout the pager yet
        pager.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        pager.isFocusable = false
        pager.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        pager.offscreenPageLimit = 1
        pager.id = R.id.reader_pager
        pager.adapter = adapter
        pager.addOnPageChangeListener(pagerListener)
        pager.tapListener = { event ->
            val viewPosition = IntArray(2)
            pager.getLocationOnScreen(viewPosition)
            val viewPositionRelativeToWindow = IntArray(2)
            pager.getLocationInWindow(viewPositionRelativeToWindow)
            val pos = Offset(
                (event.rawX - viewPosition[0] + viewPositionRelativeToWindow[0]) / pager.width,
                (event.rawY - viewPosition[1] + viewPositionRelativeToWindow[1]) / pager.height,
            )
            activity.onViewerTap(pos)
        }
        pager.isSwipeLocked = guidedReading::isSwipeLocked
        pager.swipeListener = { toEnd ->
            val holder = (currentPage as? ReaderPage)?.let(::getPageHolder)
            if (holder?.isPinched != true) {
                if (toEnd == isReversed) moveBackward() else moveForward()
            }
        }
        pager.longTapListener = f@{ event ->
            if (activity.viewModel.state.value.menuVisible || general.longTapEnabled) {
                val page = when (val item = adapter.items.getOrNull(pager.currentItem)) {
                    is ReaderPage -> item
                    is PagePair -> if ((event.x < pager.width / 2) != isReversed) item.first else item.second
                    else -> null
                }
                if (page != null) {
                    activity.onPageLongTap(page)
                    return@f true
                }
            }
            false
        }

        settingsViewModel.general.collectChanges(scope) { old, new ->
            if (old != null && old.theme != new.theme) {
                refreshAdapter()
            }
        }
        settingsViewModel.simplePaged.collectChanges(scope) { old, new ->
            if (old != null) {
                refreshAdapter()
            }
            if (old?.dualPageSplit != new.dualPageSplit && !new.dualPageSplit) {
                cleanupPageSplit()
            }
        }
        settingsViewModel.guided.collectChanges(scope) { _, _ ->
            if (pagerItems.isPaired != showsPagePairs) refreshAdapter()
        }
        settingsViewModel.paged.collectChanges(scope) { old, new ->
            if (old != null && old.page != new.page) {
                refreshAdapter()
            }
        }
    }

    override fun destroy() {
        super.destroy()
        scope.cancel()
        guidedReading.destroy()
    }

    /**
     * Creates a new ViewPager.
     */
    abstract fun createPager(): Pager

    /** The page images' colours, for holders made later - see [LocalPageColorFilter]. */
    var pageColorFilter: ColorFilter? = null
        private set

    @Composable
    override fun Content(modifier: Modifier) {
        val filter = LocalPageColorFilter.current
        val pageFilter = remember(filter) { filter?.asAndroidColorFilter() }
        SideEffect {
            pageColorFilter = pageFilter
            // The pager keeps every page it holds as a child.
            pageHolders.forEach { it.pageColorFilter = pageFilter }
        }
        AndroidView(
            factory = { context -> DisallowInterceptBarrier(context).apply { addView(pager) } },
            modifier = modifier.mouseWheelPaging(this),
        )
    }

    val pageHolders: Sequence<PagerPageHolder>
        get() = pager.children.filterIsInstance<PagerPageHolder>()

    /**
     * Returns the PagerPageHolder for the provided page
     */
    fun getPageHolder(page: ReaderPage): PagerPageHolder? = pageHolders.firstOrNull { page in it.pages }

    /**
     * Tells this viewer to set the given [issues] as active. If the pager is currently idle,
     * it sets the issues immediately, otherwise they are saved and set when it becomes idle.
     */
    override fun setIssues(issues: ViewerIssues) {
        tracker.setIssues(issues)
    }

    /**
     * Sets the active [issues] on this pager.
     */
    private fun setIssuesInternal(issues: ViewerIssues) {
        // Remove listener so the change in item doesn't trigger it
        pager.removeOnPageChangeListener(pagerListener)

        val forceTransition = general.alwaysShowIssueTransition ||
            adapter.items.getOrNull(pager.currentItem) is IssueTransition
        adapter.setIssues(issues, forceTransition)

        // Layout the pager once an issue is being set
        if (pager.isGone) {
            logcat { "Pager first layout" }
            val pages = issues.currIssue.pages ?: return
            moveToPage(pages[min(issues.currIssue.requestedPage, pages.lastIndex)])
            pager.isVisible = true
        }

        pager.addOnPageChangeListener(pagerListener)
        // Manually call onPageChange to update the UI
        tracker.onPageChange(pager.currentItem)
    }

    /**
     * Tells this viewer to move to the given [page].
     */
    override fun moveToPage(page: ReaderPage) {
        val position = pagerItems.positionOf(page)
        if (position != -1) {
            val currentPosition = pager.currentItem
            pager.setCurrentItem(position, true)
            // manually call onPageChange since ViewPager listener is not triggered in this case
            if (currentPosition == position) {
                tracker.onPageChange(position)
            }
        } else {
            logcat { "Page $page not found in adapter" }
        }
    }

    /**
     * Whether pages run right to left, so moving forward goes left.
     */
    protected open val isReversed = false

    override fun moveForward() {
        if (guidedReading.move(forward = true) || moveThroughZoomed(forward = true)) return
        if (isReversed) moveLeft() else moveRight()
    }

    override fun moveBackward() {
        if (guidedReading.move(forward = false) || moveThroughZoomed(forward = false)) return
        if (isReversed) moveRight() else moveLeft()
    }

    private fun moveThroughZoomed(forward: Boolean): Boolean {
        val settings = paged
        if (!settings.tapThroughZoomed || guidedReading.isActive) return false
        val path = if (isReversed) settings.zoomPathRightToLeft else settings.zoomPath
        val holder = (currentPage as? ReaderPage)?.let(::getPageHolder) ?: return false
        return holder.moveThroughZoomed(path, forward)
    }

    private fun moveRight() {
        if (pager.currentItem != adapter.count - 1) turnPage(1)
    }

    private fun moveLeft() {
        if (pager.currentItem != 0) turnPage(-1)
    }

    /**
     * Moves by [pages], fading between them in guided reading as it moves around each page on its own.
     */
    private fun turnPage(pages: Int) {
        if (!guidedReading.isActive || !general.usePageTransitions) {
            pager.setCurrentItem(pager.currentItem + pages, general.usePageTransitions)
            return
        }
        val page = currentPage
        pager.animate().alpha(0f).setDuration(FADE_MILLIS).withEndAction {
            // Another page may have been opened meanwhile
            if (currentPage === page) pager.setCurrentItem(pager.currentItem + pages, false)
            pager.animate().alpha(1f).setDuration(FADE_MILLIS)
        }
    }

    /**
     * Resets the adapter in order to recreate all the views. Used when a image configuration is
     * changed.
     */
    private fun refreshAdapter() {
        val currentItem = adapter.items.getOrNull(pager.currentItem)
        pagerItems.isPaired = showsPagePairs
        adapter.refresh()
        pager.adapter = adapter
        currentItem?.let { pager.setCurrentItem(pagerItems.positionOf(it), false) }
        guidedReading.onPagesRemade()
    }

    fun onPageSplit(currentPage: ReaderPage, newPage: InsertPage) {
        activity.runOnUiThread {
            // Need to insert on UI thread else images will go blank
            adapter.onPageSplit(currentPage, newPage)
        }
    }

    /**
     * Called when [pages], part of a pair, turn out to need the screen for themselves.
     */
    fun onPagesAlone(pages: Collection<ReaderPage>) {
        // Not while the pager lays out the holder that found it
        pager.post { adapter.showAlone(pages) }
    }

    private fun cleanupPageSplit() {
        adapter.cleanupPageSplit()
    }
}

private const val FADE_MILLIS = 200L
private val FullArea = Rect(0f, 0f, 1f, 1f)

/**
 * Keeps [requestDisallowInterceptTouchEvent] from reaching Compose. Its interop filter cancels the
 * gesture when a child re-allows intercepting mid-drag, which stops a zoomed page from handing the
 * drag to the pager at its edge.
 */
private class DisallowInterceptBarrier(context: Context) : FrameLayout(context) {
    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit
}
