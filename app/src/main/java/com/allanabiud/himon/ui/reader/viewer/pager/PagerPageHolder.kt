package com.allanabiud.himon.ui.reader.viewer.pager

import android.annotation.SuppressLint
import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.viewer.ReaderPageErrorView
import com.allanabiud.himon.ui.reader.viewer.ReaderPageImageView
import com.allanabiud.himon.ui.reader.viewer.ReaderProgressIndicator
import com.allanabiud.himon.ui.reader.viewer.processPagedImage
import com.allanabiud.himon.widget.ViewPagerAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import logcat.LogPriority
import okio.Buffer

/**
 * View of the ViewPager that contains a page of an issue, or two [pages] side by side.
 */
@SuppressLint("ViewConstructor")
class PagerPageHolder(
    readerThemedContext: Context,
    val viewer: PagerViewer,
    override val item: Any,
    val pages: List<ReaderPage>,
) : ReaderPageImageView(readerThemedContext), ViewPagerAdapter.PositionableView {

    /**
     * The page to read first.
     */
    val page: ReaderPage
        get() = pages.first()

    /**
     * Loading progress bar to indicate the current progress.
     */
    private var progressIndicator: ReaderProgressIndicator? = null // = ReaderProgressIndicator(readerThemedContext)

    /**
     * Error layout to show when the image fails to load.
     */
    private var errorLayout: ReaderPageErrorView? = null

    private val scope = MainScope()

    /**
     * Job for loading the page and processing changes to the page's status.
     */
    private var loadJob: Job? = null

    /**
     * Whether the page waits for its panels to be found, shown as loading.
     */
    var isFindingPanels = false
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                initProgressIndicator()
                progressIndicator?.isOverPage = true
                progressIndicator?.show()
            } else if (pages.all { it.status == Page.State.Ready }) {
                progressIndicator?.hide()
            }
        }

    private var isFocusedOnPanel = false

    /**
     * Whether the page was pinched since the last step of guided reading, which leaves dragging to it.
     */
    var isPinched = false
        private set

    private var isDoubleTap = false
    private val doubleTapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                isDoubleTap = viewer.guidedReading.onDoubleTap(this@PagerPageHolder, e.x, e.y)
                return isDoubleTap
            }
        },
    ).apply { setIsLongpressEnabled(false) }

    init {
        pageColorFilter = viewer.pageColorFilter
        loadJob = scope.launch { loadPageAndProcessStatus() }
    }

    /**
     * Called when this view is detached from the window. Unsubscribes any active subscription.
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        loadJob?.cancel()
        loadJob = null
    }

    override fun focusOn(focus: PanelFocus?, animate: Boolean) {
        isFocusedOnPanel = focus != null
        isPinched = false
        super.focusOn(focus, animate)
        viewer.onShownAreaChanged(this)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) isDoubleTap = false
        doubleTapDetector.onTouchEvent(ev)
        if (isDoubleTap) return true

        if (ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN && !isMovingToPanel) isPinched = true
        if (isFocusedOnPanel && !isPinched) {
            when (ev.actionMasked) {
                // A finger swipes through the panels instead of dragging the page
                MotionEvent.ACTION_MOVE -> return true
                MotionEvent.ACTION_UP -> {
                    val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                    return true
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun initProgressIndicator() {
        if (progressIndicator == null) {
            progressIndicator = ReaderProgressIndicator(context).apply {
                // The page's image is added later, which would cover it
                translationZ = 1f
            }
            addView(progressIndicator)
        }
    }

    /**
     * Loads the page and processes changes to the page's status.
     *
     * Returns immediately if the page has no PageLoader.
     * Otherwise, this function does not return. It will continue to process status changes until
     * the Job is cancelled.
     */
    private suspend fun loadPageAndProcessStatus() {
        val loader = page.issue.pageLoader ?: return

        supervisorScope {
            pages.forEach {
                launch(Dispatchers.IO) {
                    loader.loadPage(it)
                }
            }
            combine(pages.map { it.statusFlow }) { states -> states.maxBy(::urgency) }
                .distinctUntilChanged()
                .collectLatest { state ->
                    when (state) {
                        Page.State.Queue -> setQueued()
                        Page.State.DownloadImage -> {
                            setDownloading()
                            combine(pages.map { it.progressFlow }) { it.average().toInt() }.collectLatest { value ->
                                progressIndicator?.setProgress(value)
                            }
                        }
                        Page.State.Ready -> setImage()
                        is Page.State.Error -> setError(state.error)
                    }
                }
        }
    }

    /**
     * How much [state] decides what to show when the pages are in different ones.
     */
    private fun urgency(state: Page.State): Int = when (state) {
        Page.State.Ready -> 0
        Page.State.Queue -> 1
        Page.State.DownloadImage -> 2
        is Page.State.Error -> 3
    }

    /**
     * Called when the page is queued.
     */
    private fun setQueued() {
        initProgressIndicator()
        progressIndicator?.show()
        removeErrorLayout()
    }

    /**
     * Called when the page is downloading.
     */
    private fun setDownloading() {
        initProgressIndicator()
        progressIndicator?.show()
        removeErrorLayout()
    }

    /**
     * Called when the page is ready.
     */
    private suspend fun setImage() {
        progressIndicator?.setProgress(0)

        val streams = pages.map { it.stream ?: return }

        try {
            val images = withContext(Dispatchers.IO) {
                streams.map { stream -> stream().use { Buffer().readFrom(it) } }
            }
            if (pages.size > 1) {
                val pagesAlone = withContext(Dispatchers.Default) {
                    pages.filterIndexed { index, _ -> !ImageUtil.canBePaired(images[index]) }
                }
                if (pagesAlone.isNotEmpty()) {
                    viewer.onPagesAlone(pagesAlone)
                    return
                }
            }
            // Splitting, merging and sampling the background decode the image, which is CPU work
            val (source, isAnimated, background) = withContext(Dispatchers.Default) {
                val source = if (pages.size > 1) {
                    val (left, right) = if (viewer is R2LPagerViewer) images.asReversed() else images
                    pairing.withPermit { ImageUtil.joinSideBySide(left, right) }
                } else {
                    viewer.simplePaged.processPagedImage(page, images.single(), viewer is L2RPagerViewer) {
                        viewer.onPageSplit(page, it)
                    }
                }
                val isAnimated = ImageUtil.isAnimatedAndSupported(source)
                val background = if (!isAnimated && viewer.general.automaticBackground) {
                    ImageUtil.chooseBackground(context, source.peek().inputStream())
                } else {
                    null
                }
                Triple(source, isAnimated, background)
            }
            withContext(Dispatchers.Main) {
                setImage(
                    source,
                    isAnimated,
                    Config(
                        zoomDuration = viewer.general.doubleTapAnimDuration,
                        minimumScaleType = viewer.paged.page.imageScaleType.value,
                        cropBorders = viewer.paged.page.cropBorders,
                        zoomStartPosition = viewer.imageZoomType,
                        landscapeZoom = viewer.paged.page.landscapeZoom && pages.size == 1,
                    ),
                )
                if (!isAnimated) {
                    pageBackground = background
                }
                removeErrorLayout()
            }
        } catch (e: Throwable) {
            logcat(LogPriority.ERROR, e)
            withContext(Dispatchers.Main) {
                setError(e)
            }
        }
    }

    /**
     * Called when the page has an error.
     */
    private fun setError(error: Throwable?) {
        progressIndicator?.hide()
        showErrorLayout(error)
    }

    override fun onImageLoaded() {
        super.onImageLoaded()
        viewer.onShownAreaChanged(this)
        if (!isFindingPanels) progressIndicator?.hide()
    }

    /**
     * Called when an image fails to decode.
     */
    override fun onImageLoadError(error: Throwable?) {
        super.onImageLoadError(error)
        setError(error)
    }

    /**
     * Called when an image is zoomed in/out.
     */
    override fun onScaleChanged(newScale: Float) {
        super.onScaleChanged(newScale)
        viewer.onShownAreaChanged(this)
        // Guided reading zooms by itself after a page is picked from the menu
        if (!isMovingToPanel) viewer.activity.hideMenu()
    }

    private fun showErrorLayout(error: Throwable?) {
        val errorLayout = errorLayout ?: ReaderPageErrorView(context).also {
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            errorLayout = it
        }
        errorLayout.bind(
            page = pages.firstOrNull { it.status is Page.State.Error } ?: page,
            error = error,
            onButtonPressChange = { pressed -> viewer.pager.setGestureDetectorEnabled(!pressed) },
        )
    }

    /**
     * Removes the decode error layout from the holder, if found.
     */
    private fun removeErrorLayout() {
        errorLayout?.let(::removeView)
        errorLayout = null
    }
}

/** Two whole pages take a lot of memory, so only one pair is joined at a time. */
private val pairing = Semaphore(1)
