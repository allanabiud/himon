package app.himon.ui.reader.viewer.pager

import androidx.activity.OnBackPressedCallback
import androidx.core.graphics.ColorUtils
import app.himon.core.common.util.system.ImageUtil
import app.himon.core.common.util.system.logcat
import app.himon.data.page.Page
import app.himon.ui.reader.model.ReaderPage
import app.himon.ui.reader.panel.Panel
import app.himon.ui.reader.panel.PanelDetector
import app.himon.ui.reader.panel.guidedSteps
import app.himon.ui.reader.panel.stepAt
import app.himon.ui.reader.viewer.GuidedSettings
import app.himon.ui.reader.viewer.ReaderPageImageView.PanelFocus
import app.himon.ui.reader.viewer.collectChanges
import app.himon.ui.reader.viewer.processPagedImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import okio.Buffer
import java.util.WeakHashMap

/**
 * Reads the pages of a [viewer] panel by panel, from the double tap that starts it until it's left. The panels of the
 * page being read and the next ones are found ahead, so they are usually known by then.
 */
class GuidedReading(
    private val viewer: PagerViewer,
    private val scope: CoroutineScope,
) {

    private val settingsFlow = viewer.activity.settingsViewModel.guided
    private val settings: GuidedSettings
        get() = settingsFlow.value

    private val detector = PanelDetector(viewer.activity.applicationContext)
    private val panels = WeakHashMap<ReaderPage, Deferred<List<Panel>>>()
    private var lookAheadJob: Job? = null

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = stop()
    }

    var isActive = false
        private set(value) {
            field = value
            backCallback.isEnabled = value
        }

    private var page: ReaderPage? = null

    /**
     * What to show of [page] one after the other. Null while its panels are being found.
     */
    private var steps: List<Panel?>? = null
    private var step = 0
    private var openJob: Job? = null

    /**
     * Whether swiping goes through the panels of the page instead of dragging it away.
     */
    val isSwipeLocked: Boolean
        get() = isActive && page === viewer.currentPage && (steps?.size ?: 0) > 1

    init {
        viewer.activity.onBackPressedDispatcher.addCallback(viewer.activity, backCallback)
        settingsFlow.collectChanges(scope) { old, new ->
            if (old == null) return@collectChanges
            when {
                !new.isEnabled -> {
                    lookAheadJob?.cancel()
                    if (isActive) stop()
                }
                !old.isEnabled -> page?.let(::lookAhead)
                isActive -> page?.let { page ->
                    val shown = steps?.getOrNull(step)
                    open(page, animate = true) { it.indexOf(shown).coerceAtLeast(0) }
                }
            }
        }
    }

    /**
     * Called when [page] becomes the current one, [forward] or not from the one before.
     */
    fun onPageSelected(page: ReaderPage, forward: Boolean) {
        val previous = this.page
        val isPageBefore = !forward &&
            (previous == null || previous.issue != page.issue || previous.number - page.number <= 1)
        this.page = page
        if (!settings.isEnabled) return
        lookAhead(page)
        if (isActive) {
            open(page, animate = false) { if (isPageBefore) it.lastIndex else 0 }
        }
    }

    /**
     * Called when the pages were made again, which loses their zoom and may change their images.
     */
    fun onPagesRemade() {
        panels.values.forEach { it.cancel() }
        panels.clear()
        val page = page ?: return
        if (!settings.isEnabled) return
        lookAhead(page)
        if (isActive) {
            val lastStep = step
            open(page, animate = false) { lastStep.coerceAtMost(it.lastIndex) }
        }
    }

    /**
     * Starts from the panel double tapped on [holder], or goes back to the whole page. Returns false to zoom instead.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun onDoubleTap(holder: PagerPageHolder, x: Float, y: Float): Boolean {
        if (isActive) {
            stop()
            return true
        }
        val page = holder.page
        if (!settings.isEnabled || page !== this.page) return false
        val point = holder.pointOnPage(x, y) ?: return false
        val found = panelsOf(page)
        if (found.isCompleted && found.getCompleted().isEmpty()) return false

        isActive = true
        open(page, animate = true) { it.stepAt(point.x, point.y) }
        return true
    }

    /**
     * Moves to the next or previous panel. Returns false when the page has no more of them.
     */
    fun move(forward: Boolean): Boolean {
        val page = page
        if (!isActive || page == null || page !== viewer.currentPage) return false
        // Moving on before the panels are known would skip them
        val steps = steps ?: return page.status == Page.State.Ready
        val next = if (forward) step + 1 else step - 1
        if (next !in steps.indices) return false
        step = next
        show(page, animate = true)
        return true
    }

    /**
     * Frees the model. The scope must be cancelled first.
     */
    fun destroy() {
        backCallback.remove()
        CoroutineScope(Dispatchers.Default).launch { detector.close() }
    }

    private fun stop() {
        isActive = false
        openJob?.cancel()
        viewer.pageHolders.forEach { it.focusOn(null, animate = it.page === page) }
    }

    private fun open(page: ReaderPage, animate: Boolean, firstStep: (List<Panel?>) -> Int) {
        openJob?.cancel()
        steps = null
        openJob = scope.launch(Dispatchers.Main.immediate) {
            val found = panelsOf(page)
            val holder = viewer.getPageHolder(page)
            val isWaiting = !found.isCompleted
            holder?.isFindingPanels = isWaiting
            val steps = try {
                found.await().guidedSteps(settings)
            } finally {
                holder?.isFindingPanels = false
            }
            this@GuidedReading.steps = steps
            step = firstStep(steps)
            // The whole page was showing until now
            show(page, animate || isWaiting)
        }
    }

    private fun show(page: ReaderPage, animate: Boolean) {
        val focus = steps?.getOrNull(step)?.let {
            PanelFocus(
                panel = it,
                space = settings.spacePercent / 100f,
                isCentered = settings.centerPanels,
                dimColor = ColorUtils.setAlphaComponent(settings.dimColor, settings.dimPercent * 255 / 100),
            )
        }
        viewer.getPageHolder(page)?.focusOn(focus, animate)
    }

    /**
     * Finds the panels of [page] and the ones after it, one at a time so the page being read never waits for many.
     */
    private fun lookAhead(page: ReaderPage) {
        lookAheadJob?.cancel()
        val pagesAhead = page.issue.pages.orEmpty().drop(page.index + 1).take(PAGES_AHEAD)
        // Pages passed on the way here would be searched before this one
        panels.filter { (other, found) -> !found.isCompleted && other !== page && other !in pagesAhead }
            .forEach { (other, found) ->
                found.cancel()
                panels.remove(other)
            }
        lookAheadJob = scope.launch {
            panelsOf(page).await()
            pagesAhead.forEach { panelsOf(it).await() }
        }
    }

    private fun panelsOf(page: ReaderPage): Deferred<List<Panel>> = panels.getOrPut(page) {
        scope.async {
            try {
                // Not to start on every page passed while scrubbing, as a search can't be stopped midway
                delay(SETTLE_MILLIS)
                findPanels(page)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to find the panels of page ${page.number}" }
                emptyList()
            }
        }
    }

    private suspend fun findPanels(page: ReaderPage): List<Panel> {
        page.statusFlow.first { it == Page.State.Ready }
        val streamFn = page.stream ?: return emptyList()
        val image = withContext(Dispatchers.IO) {
            val buffer = streamFn().use { Buffer().readFrom(it) }
            viewer.simplePaged.processPagedImage(page, buffer, viewer is L2RPagerViewer) {}
        }
        if (ImageUtil.isAnimatedAndSupported(image)) return emptyList()
        return detector.detect(image, viewer.paged.page.cropBorders, isRightToLeft = viewer is R2LPagerViewer)
    }
}

private const val PAGES_AHEAD = 3
private const val SETTLE_MILLIS = 150L
