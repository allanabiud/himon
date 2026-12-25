package com.allanabiud.himon.ui.reader.viewer

import android.content.Context
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.AttrRes
import androidx.annotation.CallSuper
import androidx.annotation.StyleRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.core.os.postDelayed
import androidx.core.view.isVisible
import coil3.asDrawable
import coil3.dispose
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.ViewSizeResolver
import com.allanabiud.himon.data.coil.ImageDecoder
import com.allanabiud.himon.data.coil.cropBorders
import com.allanabiud.himon.data.coil.webtoonStrips
import com.allanabiud.himon.ui.reader.panel.Panel
import com.allanabiud.himon.ui.reader.viewer.webtoon.WebtoonStripImageView
import com.allanabiud.himon.util.system.animatorDurationScale
import com.allanabiud.himon.util.view.isVisibleOnScreen
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.EASE_IN_OUT_QUAD
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.EASE_OUT_QUAD
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE
import com.github.chrisbanes.photoview.PhotoView
import okio.BufferedSource
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log2

/**
 * A wrapper view for showing page image.
 *
 * Animated image will be drawn by [PhotoView] while [SubsamplingScaleImageView] will take non-animated image.
 *
 * @param isWebtoon if true, [WebtoonStripImageView] will be used instead of [SubsamplingScaleImageView]
 * and [AppCompatImageView] will be used instead of [PhotoView]
 */
open class ReaderPageImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttrs: Int = 0,
    @StyleRes defStyleRes: Int = 0,
    private val isWebtoon: Boolean = false,
) : FrameLayout(context, attrs, defStyleAttrs, defStyleRes) {

    private var pageView: View? = null

    /**
     * The reader's grayscale and inverted colours for the page image alone, so the transition and error views
     * keep theirs - see [LocalPageColorFilter].
     */
    var pageColorFilter: ColorFilter? = null
        set(value) {
            if (field == value) return
            field = value
            applyPageColorFilter()
        }

    private fun applyPageColorFilter() {
        val filter = pageColorFilter
        when (val view = pageView) {
            is ImageView -> view.colorFilter = filter
            is WebtoonStripImageView -> view.colorFilter = filter
            // Drawn with its own paints: a layer takes the filter instead, as wide as the screen it fills.
            is SubsamplingScaleImageView -> view.setLayerType(
                if (filter == null) LAYER_TYPE_NONE else LAYER_TYPE_HARDWARE,
                filter?.let { Paint().apply { colorFilter = it } },
            )
        }
    }

    private var stripRequest: Disposable? = null

    private var config: Config? = null

    var onImageLoaded: (() -> Unit)? = null
    var onImageLoadError: ((Throwable?) -> Unit)? = null
    var onScaleChanged: ((newScale: Float) -> Unit)? = null
    var onViewClicked: (() -> Unit)? = null

    /**
     * For automatic background. Will be set as background color when [onImageLoaded] is called.
     */
    var pageBackground: Drawable? = null

    private var panelFocus: PanelFocus? = null
    private var panelDimView: PanelDimView? = null
    private var focusWindow: RectF? = null

    /** Where [moveThroughZoomed] is going. */
    private var movingTo: PointF? = null

    /** The most the page can be zoomed when not focused on a panel. */
    private var pageMaxScale = 0F

    @CallSuper
    open fun onImageLoaded() {
        onImageLoaded?.invoke()
        background = pageBackground
        if (panelFocus != null) applyPanelFocus(animate = false)
    }

    @CallSuper
    open fun onImageLoadError(error: Throwable?) {
        onImageLoadError?.invoke(error)
    }

    @CallSuper
    open fun onScaleChanged(newScale: Float) {
        onScaleChanged?.invoke(newScale)
    }

    @CallSuper
    open fun onViewClicked() {
        onViewClicked?.invoke()
    }

    open fun onPageSelected(forward: Boolean) {
        with(pageView as? SubsamplingScaleImageView) {
            if (this == null) return
            if (isReady) {
                landscapeZoom(forward)
            } else {
                setOnImageEventListener(
                    object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                        override fun onReady() {
                            setupZoom(config)
                            landscapeZoom(forward)
                            this@ReaderPageImageView.onImageLoaded()
                        }

                        override fun onImageLoadError(e: Exception) {
                            onImageLoadError(e)
                        }
                    },
                )
            }
        }
    }

    /**
     * The point of the page at [x] and [y] of this view, as fractions of the page. Null when it can't be zoomed.
     */
    fun pointOnPage(x: Float, y: Float): PointF? {
        val view = pageView as? SubsamplingScaleImageView ?: return null
        return view.viewToSourceCoord(x, y)?.let { PointF(it.x / view.sWidth, it.y / view.sHeight) }
    }

    /**
     * Zooms to a panel and dims the rest, now or once the image is loaded. A null [focus] shows the whole page again.
     */
    open fun focusOn(focus: PanelFocus?, animate: Boolean) {
        if (focus == null && panelFocus == null) return
        panelFocus = focus
        applyPanelFocus(animate)
    }

    private fun applyPanelFocus(animate: Boolean) {
        val view = pageView as? SubsamplingScaleImageView ?: return
        if (!view.isReady) return
        val focus = panelFocus

        val scale: Float
        val center: PointF
        val window: RectF?
        if (focus != null) {
            val panel = focus.panel
            val panelShare = 1 - 2 * focus.space
            val widthScale = view.width * panelShare / (panel.width * view.sWidth)
            val heightScale = view.height * panelShare / (panel.height * view.sHeight)
            scale = minOf(widthScale, heightScale, focus.maxPageHeight / view.sHeight).coerceAtLeast(view.minScale)
            center = PointF(
                (panel.left + panel.right) / 2 * view.sWidth,
                (panel.top + panel.bottom) / 2 * view.sHeight,
            )
            if (!focus.isCentered) {
                center.x = center.x.keepInside(view.sWidth, view.width / scale)
                center.y = center.y.keepInside(view.sHeight, view.height / scale)
            }
            val space = focus.space * if (widthScale < heightScale) view.width else view.height
            window = RectF(
                view.width / 2F + (panel.left * view.sWidth - center.x) * scale - space,
                view.height / 2F + (panel.top * view.sHeight - center.y) * scale - space,
                view.width / 2F + (panel.right * view.sWidth - center.x) * scale + space,
                view.height / 2F + (panel.bottom * view.sHeight - center.y) * scale + space,
            )
            view.setPanLimit(
                if (focus.isCentered) {
                    SubsamplingScaleImageView.PAN_LIMIT_CENTER
                } else {
                    SubsamplingScaleImageView.PAN_LIMIT_INSIDE
                },
            )
            // Lowering it below the current scale would make the page jump before it moves
            view.maxScale = maxOf(pageMaxScale, scale, view.scale)
        } else {
            scale = view.minScale
            center = PointF(view.sWidth / 2F, view.sHeight / 2F)
            window = null
        }

        focusWindow = window
        movingTo = null

        val duration = if (animate) (config!!.zoomDuration * view.distanceTo(scale, center)).toInt() else 0
        val animation = if (duration > 1) view.animateScaleAndCenter(scale, center) else null
        if (animation != null) {
            animation
                .withDuration(duration.getSystemScaledDuration().toLong())
                .withEasing(EASE_OUT_QUAD)
                .withInterruptible(false)
                .withOnAnimationEventListener(
                    object : SubsamplingScaleImageView.OnAnimationEventListener {
                        override fun onComplete() = view.resetLimitsWithoutFocus()
                        override fun onInterruptedByUser() = view.resetLimitsWithoutFocus()
                        override fun onInterruptedByNewAnim() = Unit
                    },
                )
                .start()
        } else {
            view.setScaleAndCenter(scale, center)
            view.resetLimitsWithoutFocus()
        }

        val dimView = panelDimView ?: PanelDimView(context).also {
            panelDimView = it
            addView(it, MATCH_PARENT, MATCH_PARENT)
            it.layout(0, 0, width, height)
        }
        dimView.moveTo(window, focus?.dimColor ?: 0, if (animation != null) duration.toLong() else 0)
    }

    /** How long the way to a panel is compared to a usual one, so that a short one doesn't drag on. */
    private fun SubsamplingScaleImageView.distanceTo(scale: Float, center: PointF): Float {
        val current = this.center ?: return 1f
        val shownScale = minOf(scale, this.scale)
        val moved = hypot((center.x - current.x) * shownScale / width, (center.y - current.y) * shownScale / height)
        val zoomed = abs(log2(scale / this.scale))
        return (MIN_DISTANCE + moved / 2 + zoomed / 4).coerceAtMost(MAX_DISTANCE)
    }

    protected val isMovingToPanel: Boolean
        get() = panelDimView?.isMoving == true

    /** This center of the part of a page shown along one side, moved so that the part doesn't reach past the page. */
    private fun Float.keepInside(pageSize: Int, shownSize: Float): Float =
        if (shownSize >= pageSize) pageSize / 2F else coerceIn(shownSize / 2, pageSize - shownSize / 2)

    private fun SubsamplingScaleImageView.resetLimitsWithoutFocus() {
        if (panelFocus != null) return
        setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE)
        maxScale = pageMaxScale
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (panelFocus != null) post { applyPanelFocus(animate = false) }
    }

    private fun SubsamplingScaleImageView.landscapeZoom(forward: Boolean) {
        if (
            panelFocus == null &&
            config != null &&
            config!!.landscapeZoom &&
            config!!.minimumScaleType == SCALE_TYPE_CENTER_INSIDE &&
            sWidth > sHeight &&
            scale == minScale
        ) {
            handler?.postDelayed(500) {
                if (panelFocus != null) return@postDelayed
                val point = when (config!!.zoomStartPosition) {
                    ZoomStartPosition.LEFT -> if (forward) PointF(0F, 0F) else PointF(sWidth.toFloat(), 0F)
                    ZoomStartPosition.RIGHT -> if (forward) PointF(sWidth.toFloat(), 0F) else PointF(0F, 0F)
                    ZoomStartPosition.CENTER -> center
                }

                val targetScale = height.toFloat() / sHeight.toFloat()
                animateScaleAndCenter(targetScale, point)!!
                    .withDuration(500)
                    .withEasing(EASE_IN_OUT_QUAD)
                    .withInterruptible(true)
                    .start()
            }
        }
    }

    fun setImage(drawable: Drawable, config: Config) {
        this.config = config
        if (drawable is Animatable) {
            prepareAnimatedImageView()
            setAnimatedImage(drawable, config)
        } else {
            prepareNonAnimatedImageView()
            setNonAnimatedImage(drawable, config)
        }
    }

    fun setImage(source: BufferedSource, isAnimated: Boolean, config: Config) {
        this.config = config
        if (isAnimated) {
            prepareAnimatedImageView()
            setAnimatedImage(source, config)
        } else if (isWebtoon) {
            prepareStripImageView()
            setStripImage(source, config)
        } else {
            prepareNonAnimatedImageView()
            setNonAnimatedImage(source, config)
        }
    }

    fun recycle() {
        stripRequest?.dispose()
        stripRequest = null
        pageView?.let {
            when (it) {
                is SubsamplingScaleImageView -> it.recycle()
                is AppCompatImageView -> it.dispose()
                is WebtoonStripImageView -> it.recycle()
            }
            it.isVisible = false
        }
    }

    /**
     * Moves to the next part of a page larger than the screen along [path], or to the one before if not [forward].
     * Returns false at the end of the page.
     */
    fun moveThroughZoomed(path: ZoomPath, forward: Boolean): Boolean {
        val view = pageView as? SubsamplingScaleImageView ?: return false
        if (!view.isReady) return false
        // Tapping again on the way there goes on from where it leads
        val center = movingTo ?: view.center ?: return false
        val target = path.move(
            center = Offset(center.x, center.y),
            view = Size(view.width / view.scale, view.height / view.scale),
            page = Size(view.sWidth.toFloat(), view.sHeight.toFloat()),
            forward = forward,
        )
            ?.let { PointF(it.x, it.y) }
            ?: return false
        view.animateCenter(target)!!
            .withEasing(EASE_OUT_QUAD)
            .withDuration(250)
            .withInterruptible(true)
            .withOnAnimationEventListener(
                object : SubsamplingScaleImageView.DefaultOnAnimationEventListener() {
                    override fun onComplete() {
                        movingTo = null
                    }

                    override fun onInterruptedByUser() {
                        movingTo = null
                    }
                },
            )
            .start()
        movingTo = target
        return true
    }

    /**
     * The part of this view that the page takes, or the panel focused on, as fractions. Null while it isn't known.
     */
    fun shownArea(): Rect? {
        if (width == 0 || height == 0) return null
        val area = focusWindow ?: run {
            val view = pageView as? SubsamplingScaleImageView ?: return null
            if (!view.isReady) return null
            val start = view.sourceToViewCoord(0F, 0F) ?: return null
            val end = view.sourceToViewCoord(view.sWidth.toFloat(), view.sHeight.toFloat()) ?: return null
            RectF(start.x, start.y, end.x, end.y)
        }
        return Rect(area.left / width, area.top / height, area.right / width, area.bottom / height)
            .intersect(Rect(0f, 0f, 1f, 1f))
            .takeUnless { it.isEmpty }
    }

    private fun prepareNonAnimatedImageView() {
        if (pageView is SubsamplingScaleImageView) return
        removeView(pageView)

        pageView = SubsamplingScaleImageView(context).apply {
            setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_CENTER)
            setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE)
            setMinimumTileDpi(180)
            setOnStateChangedListener(
                object : SubsamplingScaleImageView.OnStateChangedListener {
                    override fun onScaleChanged(newScale: Float, origin: Int) {
                        this@ReaderPageImageView.onScaleChanged(newScale)
                    }

                    override fun onCenterChanged(newCenter: PointF?, origin: Int) {
                        // Not used
                    }
                },
            )
            setOnClickListener { this@ReaderPageImageView.onViewClicked() }
        }
        addView(pageView, MATCH_PARENT, MATCH_PARENT)
        applyPageColorFilter()
    }

    private fun SubsamplingScaleImageView.setupZoom(config: Config?) {
        // 5x zoom
        maxScale = scale * MAX_ZOOM_SCALE
        pageMaxScale = maxScale
        setDoubleTapZoomScale(scale * 2)

        when (config?.zoomStartPosition) {
            ZoomStartPosition.LEFT -> setScaleAndCenter(scale, PointF(0F, 0F))
            ZoomStartPosition.RIGHT -> setScaleAndCenter(scale, PointF(sWidth.toFloat(), 0F))
            ZoomStartPosition.CENTER -> setScaleAndCenter(scale, center)
            null -> {}
        }
    }

    private fun setNonAnimatedImage(
        data: Any,
        config: Config,
    ) = (pageView as? SubsamplingScaleImageView)?.apply {
        setDoubleTapZoomDuration(config.zoomDuration.getSystemScaledDuration())
        setMinimumScaleType(config.minimumScaleType)
        setMinimumDpi(1) // Just so that very small image will be fit for initial load
        setCropBorders(config.cropBorders)
        setOnImageEventListener(
            object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                override fun onReady() {
                    setupZoom(config)
                    if (isVisibleOnScreen()) landscapeZoom(true)
                    this@ReaderPageImageView.onImageLoaded()
                }

                override fun onImageLoadError(e: Exception) {
                    this@ReaderPageImageView.onImageLoadError(e)
                }
            },
        )

        when (data) {
            is BitmapDrawable -> {
                setImage(ImageSource.bitmap(data.bitmap))
                isVisible = true
            }
            is BufferedSource -> {
                setImage(ImageSource.inputStream(data.inputStream()))
                isVisible = true
            }
            else -> {
                throw IllegalArgumentException("Not implemented for class ${data::class.simpleName}")
            }
        }
    }

    private fun prepareStripImageView() {
        if (pageView is WebtoonStripImageView) return
        removeView(pageView)

        pageView = WebtoonStripImageView(context)
        addView(pageView, MATCH_PARENT, WRAP_CONTENT)
        applyPageColorFilter()
    }

    private fun setStripImage(data: BufferedSource, config: Config) {
        val view = pageView as? WebtoonStripImageView ?: return
        view.onReload = { requestStrips(view, data, config, isReload = true) }
        requestStrips(view, data, config, isReload = false)
    }

    private fun requestStrips(view: WebtoonStripImageView, data: BufferedSource, config: Config, isReload: Boolean) {
        // A recycled view is reused for another page, where a request still running for the old one must not land
        stripRequest?.dispose()
        stripRequest = ImageRequest.Builder(context)
            // Peeking leaves the data whole for decoding again after the strips were freed off screen
            .data(data.peek())
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .target(
                onSuccess = { result ->
                    view.setImage(result as ImageDecoder.StripsImage)
                    if (!isReload) {
                        view.isVisible = true
                        onImageLoaded()
                    }
                },
            )
            .listener(
                onError = { _, result ->
                    onImageLoadError(result.throwable)
                },
            )
            .size(ViewSizeResolver(this))
            .precision(Precision.INEXACT)
            .cropBorders(config.cropBorders)
            .webtoonStrips(true)
            .crossfade(false)
            .build()
            .let(context.imageLoader::enqueue)
    }

    private fun prepareAnimatedImageView() {
        if (pageView is AppCompatImageView) return
        removeView(pageView)

        pageView = if (isWebtoon) {
            AppCompatImageView(context)
        } else {
            PhotoView(context)
        }.apply {
            adjustViewBounds = true

            if (this is PhotoView) {
                setScaleLevels(1F, 2F, MAX_ZOOM_SCALE)
                // Force 2 scale levels on double tap
                setOnDoubleTapListener(
                    object : GestureDetector.SimpleOnGestureListener() {
                        override fun onDoubleTap(e: MotionEvent): Boolean {
                            if (scale > 1F) {
                                setScale(1F, e.x, e.y, true)
                            } else {
                                setScale(2F, e.x, e.y, true)
                            }
                            return true
                        }

                        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                            this@ReaderPageImageView.onViewClicked()
                            return super.onSingleTapConfirmed(e)
                        }
                    },
                )
                setOnScaleChangeListener { _, _, _ ->
                    this@ReaderPageImageView.onScaleChanged(scale)
                }
            }
        }
        addView(pageView, MATCH_PARENT, MATCH_PARENT)
        applyPageColorFilter()
    }

    private fun setAnimatedImage(
        data: Any,
        config: Config,
    ) = (pageView as? AppCompatImageView)?.apply {
        if (this is PhotoView) {
            setZoomTransitionDuration(config.zoomDuration.getSystemScaledDuration())
        }

        val request = ImageRequest.Builder(context)
            .data(data)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .target(
                onSuccess = { result ->
                    val drawable = result.asDrawable(context.resources)
                    setImageDrawable(drawable)
                    (drawable as? Animatable)?.start()
                    isVisible = true
                    this@ReaderPageImageView.onImageLoaded()
                },
            )
            .listener(
                onError = { _, result ->
                    onImageLoadError(result.throwable)
                },
            )
            .crossfade(false)
            .build()
        context.imageLoader.enqueue(request)
    }

    private fun Int.getSystemScaledDuration(): Int {
        return (this * context.animatorDurationScale).toInt().coerceAtLeast(1)
    }

    /**
     * All of the config except [zoomDuration] will only be used for non-animated image.
     */
    data class Config(
        val zoomDuration: Int,
        val minimumScaleType: Int = SCALE_TYPE_CENTER_INSIDE,
        val cropBorders: Boolean = false,
        val zoomStartPosition: ZoomStartPosition = ZoomStartPosition.CENTER,
        val landscapeZoom: Boolean = false,
    )

    /**
     * A panel to zoom to, along with some [space] of the page around it as a fraction of the view. The page isn't
     * zoomed to more than [maxPageHeight].
     */
    data class PanelFocus(
        val panel: Panel,
        val space: Float,
        val isCentered: Boolean,
        val maxPageHeight: Float,
        val dimColor: Int,
    )

    enum class ZoomStartPosition {
        LEFT,
        CENTER,
        RIGHT,
    }
}

private const val MAX_ZOOM_SCALE = 5F
private const val MIN_DISTANCE = 0.7F
private const val MAX_DISTANCE = 1.3F
