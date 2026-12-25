package com.allanabiud.himon.ui.reader.viewer

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils

/**
 * Dims all of the page below it but a window, which stays in place while the page is zoomed and dragged.
 */
class PanelDimView(context: Context) : View(context) {

    private val window = RectF()
    private var color = Color.TRANSPARENT
    private var animator: ValueAnimator? = null

    val isMoving: Boolean
        get() = animator?.isRunning == true

    /**
     * Moves the window to [target] in step with the page's zoom, or opens it up to the whole view for a null [target].
     */
    fun moveTo(target: RectF?, color: Int, duration: Long) {
        animator?.cancel()
        val whole = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val isClear = Color.alpha(this.color) == 0
        if (isClear) window.set(whole)
        val from = RectF(window)
        val to = target ?: whole
        val fromColor = if (isClear) ColorUtils.setAlphaComponent(color, 0) else this.color
        val toColor = if (target == null) ColorUtils.setAlphaComponent(fromColor, 0) else color
        val colors = ArgbEvaluator()

        fun show(progress: Float) {
            window.set(
                from.left + (to.left - from.left) * progress,
                from.top + (to.top - from.top) * progress,
                from.right + (to.right - from.right) * progress,
                from.bottom + (to.bottom - from.bottom) * progress,
            )
            this.color = colors.evaluate(progress, fromColor, toColor) as Int
            invalidate()
        }

        if (duration == 0L) {
            show(1f)
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            setInterpolator { 1 - (1 - it) * (1 - it) }
            addUpdateListener { show(it.animatedValue as Float) }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.clipOutRect(window)
        canvas.drawColor(color)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.end()
    }
}
