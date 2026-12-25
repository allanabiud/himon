package com.allanabiud.himon.ui.reader.viewer.pager

import androidx.core.graphics.ColorUtils
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.panel.GuidedPage
import com.allanabiud.himon.ui.reader.panel.GuidedStep
import com.allanabiud.himon.ui.reader.panel.PanelDetector
import com.allanabiud.himon.ui.reader.panel.guidedSteps
import com.allanabiud.himon.ui.reader.panel.maxTextZoom
import com.allanabiud.himon.ui.reader.panel.maxZoom
import com.allanabiud.himon.ui.reader.panel.stepAt
import com.allanabiud.himon.ui.reader.panel.stepLike
import com.allanabiud.himon.ui.reader.viewer.GuidedSettings
import com.allanabiud.himon.ui.reader.viewer.ReaderPageImageView.PanelFocus
import com.allanabiud.himon.ui.reader.viewer.collectChanges
import com.allanabiud.himon.ui.reader.viewer.processPagedImage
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
 * Reads the pages of a [viewer] panel by panel while its setting is on, except for a page that was double tapped to
 * show it whole. The panels of the page being read and the ones around it are found ahead, so they are usually known by
 * then.
 */
class GuidedReading(
    private val viewer: PagerViewer,
    private val scope: CoroutineScope,
) {

    private val settingsFlow = viewer.activity.settingsViewModel.guided
    private val settings: GuidedSettings
        get() = settingsFlow.value

    private val detector = PanelDetector(viewer.activity.applicationContext) {
        checkNotNull(viewer.activity.panelModels.folder.value) { "The models aren't downloaded" }
    }
    private val panels = WeakHashMap<ReaderPage, Deferred<GuidedPage>>()
    private var lookAheadJob: Job? = null
    private var isMovingForward = true

    var isActive = settings.isEnabled
        private set

    private var page: ReaderPage? = null

    /**
     * What to show of [page] one after the other. Null while its panels are being found.
     */
    private var steps: List<GuidedStep>? = null
    private var step = 0

    /** In px for the height of the page. */
    private var maxZoom = Float.POSITIVE_INFINITY
    private var maxTextZoom = Float.POSITIVE_INFINITY
    private var openJob: Job? = null

    /** What was shown before the screen was rotated, until it's shown again. */
    private var lastShown: GuidedStep? = viewer.activity.viewModel.guidedStep

    /**
     * Whether swiping goes through the panels of the page instead of dragging it away.
     */
    val isSwipeLocked: Boolean
        get() = isActive && page === viewer.currentPage && (steps?.size ?: 0) > 1

    init {
        scope.launch { loadModelsAhead() }
        settingsFlow.collectChanges(scope) { old, new ->
            if (old == null) return@collectChanges
            when {
                !new.isEnabled -> {
                    lookAheadJob?.cancel()
                    if (isActive) showWholePage()
                }
                !old.isEnabled -> {
                    isActive = true
                    page?.let { page ->
                        lookAhead(page)
                        open(page, animate = true) { 0 }
                    }
                }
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
        isMovingForward = forward
        if (!settings.isEnabled) return
        lookAhead(page)
        if (previous !== page) isActive = true
        if (isActive) {
            if (previous != null && previous !== page) lastShown = null
            open(page, animate = false) {
                val lastShown = lastShown
                when {
                    lastShown != null -> it.stepLike(lastShown)
                    isPageBefore -> it.lastIndex
                    else -> 0
                }
            }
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
     * Goes to the panel double tapped on [holder], or from a panel back to the whole page. Returns false to zoom
     * instead, on a page without panels.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun onDoubleTap(holder: PagerPageHolder, x: Float, y: Float): Boolean {
        val page = holder.page
        if (isActive) {
            val steps = steps
            if (page !== this.page || steps == null || steps[step].area != null) {
                showWholePage()
                return true
            }
            if (steps.all { it.area == null }) return false
            val point = holder.pointOnPage(x, y) ?: return false
            step = steps.stepAt(point.x, point.y)
            show(page, animate = true)
            return true
        }
        if (!settings.isEnabled || page !== this.page) return false
        val point = holder.pointOnPage(x, y) ?: return false
        val found = panelsOf(page)
        if (found.isCompleted && stepsOf(found.getCompleted()).all { it.area == null }) return false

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
        CoroutineScope(Dispatchers.Default).launch { detector.close() }
    }

    /** Loads the models right away, or when opening the menu, which is where guided reading is turned on. */
    private suspend fun loadModelsAhead() {
        if (!settings.isEnabled) viewer.activity.viewModel.state.first { it.menuVisible }
        if (viewer.activity.panelModels.folder.value == null) return
        try {
            detector.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to load the models" }
        }
    }

    private fun showWholePage() {
        isActive = false
        viewer.activity.viewModel.guidedStep = null
        lastShown = null
        openJob?.cancel()
        viewer.pageHolders.forEach { it.focusOn(null, animate = it.page === page) }
    }

    private fun open(page: ReaderPage, animate: Boolean, firstStep: (List<GuidedStep>) -> Int) {
        openJob?.cancel()
        steps = null
        openJob = scope.launch(Dispatchers.Main.immediate) {
            val found = panelsOf(page)
            val holder = viewer.getPageHolder(page)
            val isWaiting = !found.isCompleted
            holder?.isFindingPanels = isWaiting
            val steps = try {
                val guidedPage = found.await()
                setMaxZoom(guidedPage)
                stepsOf(guidedPage)
            } finally {
                holder?.isFindingPanels = false
            }
            this@GuidedReading.steps = steps
            step = firstStep(steps)
            lastShown = null
            // The whole page was showing until now
            show(page, animate || isWaiting)
        }
    }

    private fun stepsOf(page: GuidedPage): List<GuidedStep> {
        val density = viewer.pager.resources.displayMetrics.density
        return page.guidedSteps(settings, viewer.pager.width / density, viewer.pager.height / density)
    }

    private fun setMaxZoom(page: GuidedPage) {
        val density = viewer.pager.resources.displayMetrics.density
        val width = viewer.pager.width / density
        val height = viewer.pager.height / density
        maxZoom = page.maxZoom(width, height) * density
        maxTextZoom = page.maxTextZoom(width, height) * density
    }

    private fun show(page: ReaderPage, animate: Boolean) {
        val shown = steps?.getOrNull(step)
        viewer.activity.viewModel.guidedStep = shown
        val focus = shown?.area?.let {
            PanelFocus(
                panel = it,
                // The picture goes on around a part of it
                space = if (shown.part != null) 0f else settings.spacePercent / 100f,
                isCentered = settings.centerPanels,
                maxPageHeight = if (shown.part != null) maxTextZoom else maxZoom,
                dimColor = ColorUtils.setAlphaComponent(settings.dimColor, settings.dimPercent * 255 / 100),
            )
        }
        viewer.getPageHolder(page)?.focusOn(focus, animate)
    }

    /**
     * Finds the panels of [page] and the ones around it, one at a time so the page being read never waits for many.
     */
    private fun lookAhead(page: ReaderPage) {
        lookAheadJob?.cancel()
        val pagesAhead = page.issue.pages.orEmpty().pagesToLookAhead(page.index, isMovingForward)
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

    private fun panelsOf(page: ReaderPage): Deferred<GuidedPage> = panels.getOrPut(page) {
        scope.async {
            try {
                // Not to start on every page passed while scrubbing, as a search can't be stopped midway
                delay(SETTLE_MILLIS)
                findPanels(page)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onPanelsNotFound(page, e)
            } catch (e: OutOfMemoryError) {
                onPanelsNotFound(page, e)
            }
        }
    }

    /** Leaves [page] to be shown whole until it's opened again. */
    private fun onPanelsNotFound(page: ReaderPage, error: Throwable): GuidedPage {
        logcat(LogPriority.ERROR, error) { "Failed to find the panels of page ${page.number}" }
        panels.remove(page)
        return GuidedPage.Unknown
    }

    private suspend fun findPanels(page: ReaderPage): GuidedPage {
        // The cover
        if (page.index == 0) return GuidedPage.Unknown
        page.statusFlow.first { it == Page.State.Ready }
        val streamFn = page.stream ?: return GuidedPage.Unknown
        val image = withContext(Dispatchers.IO) {
            val buffer = streamFn().use { Buffer().readFrom(it) }
            viewer.simplePaged.processPagedImage(page, buffer, viewer is L2RPagerViewer) {}
        }
        if (ImageUtil.isAnimatedAndSupported(image)) return GuidedPage.Unknown
        val found = detector.detect(image, viewer.paged.page.cropBorders, isRightToLeft = viewer is R2LPagerViewer)
        val pageCount = page.issue.pages.orEmpty().size
        return if (found.isBeforeStory(page.index, pageCount)) GuidedPage.Unknown else found
    }
}

/**
 * The pages to read next from the one at [index], closest first. That includes one the other way, for turning around.
 * It comes before the pages further away, as those may take long to load.
 */
internal fun <T> List<T>.pagesToLookAhead(index: Int, forward: Boolean): List<T> {
    val direction = if (forward) 1 else -1
    val ahead = (1..PAGES_AHEAD).map { index + it * direction }
    return (ahead.take(1) + (index - direction) + ahead.drop(1)).mapNotNull(::getOrNull)
}

private const val PAGES_AHEAD = 3
private const val SETTLE_MILLIS = 150L
