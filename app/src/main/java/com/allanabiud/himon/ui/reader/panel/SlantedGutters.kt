package com.allanabiud.himon.ui.reader.panel

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Finds the straight gutters that cross panels at a slant, as the model often takes the panels beside one for a single
 * panel. The page is given by the [brightness] of its pixels, row by row.
 */
class SlantedGutters(private val width: Int, private val height: Int, private val brightness: IntArray) {

    private class Point(val x: Float, val y: Float)

    private class BorderPoint(val side: Int, val x: Float, val y: Float)

    private class Cut(val parts: List<List<Point>>, val score: Float)

    /**
     * Replaces the [panels] that are really several ones, for which [isPanel] tells the likely parts.
     */
    fun split(panels: List<Panel>, isPanel: (Panel) -> Boolean = { true }): List<Panel> = panels.flatMap { panel ->
        val others = panels - panel
        val parts = if (panel.area < MIN_AREA) emptyList() else partsOf(panel)
        val areParts = parts.size > 1 &&
            // Lines that only cut off a corner are often part of the picture
            (parts.all { it.spans(panel) } || parts.any { !it.isNearly(panel) && isPanel(it) }) &&
            parts.all { part ->
                minOf(part.width, part.height) >= MIN_PART_SIDE &&
                    // Else it's a corner of the next panel
                    others.none { it.overlap(part) >= part.area / 2 } &&
                    parts.none { it !== part && it.isNearly(part) }
            }
        if (areParts) parts else listOf(panel)
    }

    private fun partsOf(panel: Panel): List<Panel> {
        val left = panel.left * width
        val top = panel.top * height
        val right = panel.right * width - 1
        val bottom = panel.bottom * height - 1
        val shape = listOf(Point(left, top), Point(right, top), Point(right, bottom), Point(left, bottom))
        return listOf(0..MAX_BLACK, MIN_WHITE..255)
            .map { split(shape, it, MAX_CUTS) }
            .maxBy { it.size }
            .map { part ->
                Panel(
                    left = part.minOf { it.x } / width,
                    top = part.minOf { it.y } / height,
                    right = (part.maxOf { it.x } + 1) / width,
                    bottom = (part.maxOf { it.y } + 1) / height,
                )
            }
    }

    private fun split(shape: List<Point>, gutter: IntRange, cuts: Int): List<List<Point>> {
        val cut = (if (cuts > 0) cut(shape, gutter) else null) ?: return listOf(shape)
        return cut.parts.flatMap { split(it, gutter, cuts - 1) }
    }

    /** Cuts [shape] along its clearest gutter. */
    private fun cut(shape: List<Point>, gutter: IntRange): Cut? {
        val border = borderOf(shape)
        var best: Cut? = null
        for (first in border.indices) {
            for (second in first + 1..border.lastIndex) {
                val a = border[first]
                val b = border[second]
                if (a.side == b.side) continue
                val length = lengthOf(b.x - a.x, b.y - a.y)
                val isSlanted = minOf(abs(b.x - a.x), abs(b.y - a.y)) > MIN_SLANT * length
                if (length < MIN_LENGTH * width || !isSlanted) continue
                // Most lines are ruled out by a few of their points
                if (QUICK_SAMPLES.any { shareOn(a, b, 0f, it, gutter) < MIN_QUICK_SHARE }) continue
                // Nor are lines within a black or white area worth a closer look
                if (drawnBeside(a, b, QUICK_SAMPLES.last(), gutter) < MIN_DRAWN / 2) continue
                val share = minOf(
                    shareOn(a, b, -HALF_WIDTH, SAMPLES, gutter),
                    shareOn(a, b, HALF_WIDTH, SAMPLES, gutter),
                )
                if (share < MIN_SHARE) continue
                val drawn = drawnBeside(a, b, SAMPLES, gutter)
                if (drawn < MIN_DRAWN || share + drawn <= (best?.score ?: 0f)) continue
                val start = Point(a.x, a.y)
                val end = Point(b.x, b.y)
                val parts = listOf(
                    listOf(start) + shape.subList(a.side + 1, b.side + 1) + end,
                    listOf(end) + shape.drop(b.side + 1) + shape.take(a.side + 1) + start,
                )
                if (parts.all { areaOf(it) >= MIN_PART_AREA * width * height }) best = Cut(parts, share + drawn)
            }
        }
        return best
    }

    private fun borderOf(shape: List<Point>): List<BorderPoint> = shape.flatMapIndexed { side, start ->
        val end = shape[(side + 1) % shape.size]
        val count = (lengthOf(end.x - start.x, end.y - start.y) / BORDER_STEP).toInt().coerceAtLeast(1)
        List(count) {
            val share = it.toFloat() / count
            BorderPoint(side, start.x + (end.x - start.x) * share, start.y + (end.y - start.y) * share)
        }
    }

    /** How much is drawn along the line from [a] to [b], on the side with less of it. */
    private fun drawnBeside(a: BorderPoint, b: BorderPoint, samples: Int, gutter: IntRange): Float = minOf(
        SIDE_DISTANCES.maxOf { 1 - shareOn(a, b, -it, samples, gutter) },
        SIDE_DISTANCES.maxOf { 1 - shareOn(a, b, it, samples, gutter) },
    )

    /** How much of the line from [a] to [b], moved sideways by [distance], is as bright as a [gutter]. */
    private fun shareOn(a: BorderPoint, b: BorderPoint, distance: Float, samples: Int, gutter: IntRange): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = lengthOf(dx, dy)
        val startX = a.x - dy / length * distance
        val startY = a.y + dx / length * distance
        var count = 0
        for (sample in 0..<samples) {
            val share = LINE_END + (1 - 2 * LINE_END) * sample / (samples - 1)
            val x = (startX + dx * share + 0.5f).toInt().coerceIn(0, width - 1)
            val y = (startY + dy * share + 0.5f).toInt().coerceIn(0, height - 1)
            if (brightness[y * width + x] in gutter) count++
        }
        return count.toFloat() / samples
    }

    // Unlike hypot, this is fast enough for the many lines there are
    private fun lengthOf(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)

    private fun areaOf(shape: List<Point>): Float {
        val twice = shape.indices.sumOf { index ->
            val point = shape[index]
            val next = shape[(index + 1) % shape.size]
            (point.x * next.y - next.x * point.y).toDouble()
        }
        return abs(twice / 2).toFloat()
    }

    /** Whether this goes from one side of [panel] to the other. */
    private fun Panel.spans(panel: Panel): Boolean =
        width >= MIN_SPAN * panel.width || height >= MIN_SPAN * panel.height

    private fun Panel.isNearly(other: Panel): Boolean {
        val overlap = overlap(other)
        return overlap >= MAX_PART_OVERLAP * (area + other.area - overlap)
    }

    private companion object {
        const val MIN_SPAN = 0.95f
        const val MIN_AREA = 0.12f
        const val MIN_PART_AREA = 0.02f
        const val MIN_PART_SIDE = 0.08f
        const val MAX_PART_OVERLAP = 0.6f
        const val MAX_CUTS = 2
        const val MAX_BLACK = 44
        const val MIN_WHITE = 226

        // In pixels
        const val BORDER_STEP = 4f
        const val HALF_WIDTH = 0.7f
        val SIDE_DISTANCES = floatArrayOf(4f, 6f, 8f)

        const val MIN_LENGTH = 0.25f
        const val MIN_SLANT = 0.08f
        const val LINE_END = 0.02f
        val QUICK_SAMPLES = intArrayOf(4, 8, 24)
        const val MIN_QUICK_SHARE = 0.95f
        const val SAMPLES = 120
        const val MIN_SHARE = 0.995f
        const val MIN_DRAWN = 0.35f
    }
}
