package com.allanabiud.himon.ui.reader.panel

/**
 * A panel of a page, with its edges as fractions of the page's width and height.
 */
data class Panel(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val area: Float get() = width * height

    fun contains(x: Float, y: Float): Boolean = x in left..right && y in top..bottom

    /** The area this panel shares with [other]. */
    fun overlap(other: Panel): Float {
        val width = minOf(right, other.right) - maxOf(left, other.left)
        val height = minOf(bottom, other.bottom) - maxOf(top, other.top)
        return if (width > 0 && height > 0) width * height else 0f
    }

    /** The smallest panel around both this and [other]. */
    fun union(other: Panel) = Panel(
        left = minOf(left, other.left),
        top = minOf(top, other.top),
        right = maxOf(right, other.right),
        bottom = maxOf(bottom, other.bottom),
    )

    /** Whether nearly all of this panel lies on [other]. */
    fun isOn(other: Panel): Boolean = overlap(other) >= MIN_SHARE_INSIDE * area
}

/** What the model took for a panel, and how sure it is of it from 0 to 1. */
data class FoundPanel(val area: Panel, val score: Float)

private const val MIN_SHARE_INSIDE = 0.8f
