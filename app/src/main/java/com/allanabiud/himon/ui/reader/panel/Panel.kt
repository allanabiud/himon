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

    /** How alike this and [other] are, from 0 for panels apart to 1 for the same one. */
    fun likeness(other: Panel): Float {
        val overlap = overlap(other)
        return if (overlap > 0) overlap / (area + other.area - overlap) else 0f
    }

    /** Whether nearly all of this panel lies on [other]. */
    fun isOn(other: Panel): Boolean = overlap(other) >= MIN_SHARE_INSIDE * area
}

internal fun panelAround(centerX: Float, centerY: Float, width: Float, height: Float) = Panel(
    left = centerX - width / 2,
    top = centerY - height / 2,
    right = centerX + width / 2,
    bottom = centerY + height / 2,
)

/** What was taken for a panel, and how sure it is from 0 to 1. */
data class FoundPanel(val area: Panel, val score: Float)

private const val MIN_SHARE_INSIDE = 0.8f
