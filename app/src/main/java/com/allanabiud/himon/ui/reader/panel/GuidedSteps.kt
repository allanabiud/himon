package com.allanabiud.himon.ui.reader.panel

import com.allanabiud.himon.ui.reader.viewer.GuidedCare
import com.allanabiud.himon.ui.reader.viewer.GuidedSettings

/**
 * One thing to show of a page: a [part] of a [panel] with text, or all of it. A null [panel] is the whole page.
 */
data class GuidedStep(val panel: Panel?, val part: Panel? = null) {
    /** What to zoom to, where null is the whole page. */
    val area: Panel? get() = part ?: panel
}

/**
 * What to show of a page one after the other in a view of [viewWidth] and [viewHeight] dp. A panel nearly as large as
 * the page counts as the whole page, as moving between the two would only nudge it. A page whose panels may be wrong is
 * shown whole, and one with something left out ends with the whole page.
 */
fun GuidedPage.guidedSteps(settings: GuidedSettings, viewWidth: Float, viewHeight: Float): List<GuidedStep> {
    val isTooUnsure = when (settings.care) {
        GuidedCare.CAREFUL -> certainty != Certainty.SURE
        GuidedCare.BALANCED -> certainty == Certainty.UNCLEAR
        GuidedCare.EVERY_PANEL -> false
    }
    if (isTooUnsure && panels.isNotEmpty()) {
        return copy(panels = emptyList()).guidedSteps(settings, viewWidth, viewHeight)
    }
    val textByPanel = if (panels.isEmpty()) {
        mapOf(null to text)
    } else {
        with(PanelLayout) { text.groupBy { it.area.ownerAmong(panels) } }
    }
    val steps = buildList {
        if (settings.wholePageFirst) add(GuidedStep(null))
        panels.ifEmpty { listOf(null) }.forEach { panel ->
            val shown = panel?.takeIf { it.area < WHOLE_PAGE_AREA }
            val panelShare = if (shown == null) 1f else 1 - 2 * settings.spacePercent / 100f
            val parts = if (settings.moveThroughText) {
                partsOf(shown, textByPanel[panel].orEmpty(), viewWidth, viewHeight, panelShare)
            } else {
                emptyList()
            }
            if (parts.isEmpty() || settings.panelBeforeText) add(GuidedStep(shown))
            parts.mapTo(this) { GuidedStep(shown, it) }
            if (parts.isNotEmpty() && settings.panelAfterText) add(GuidedStep(shown))
        }
        if (settings.wholePageAfter || !showAll) add(GuidedStep(null))
    }
    return steps.filterIndexed { index, step -> index == 0 || step.area != null || steps[index - 1].area != null }
}

/**
 * The most to zoom in a view of [viewWidth] and [viewHeight] dp, as the dp for the height of the page. Small panels
 * filling the view would have huge lettering, with its size jumping from one to the next.
 */
fun GuidedPage.maxZoom(viewWidth: Float, viewHeight: Float): Float {
    val wholePage = minOf(viewWidth / ratio, viewHeight)
    return maxOf(MAX_LINE_HEIGHT / lettering, MAX_PAGE_ZOOM * wholePage)
}

/** Like [maxZoom] for the parts with text, which are shown with some of the picture around them. */
fun GuidedPage.maxTextZoom(viewWidth: Float, viewHeight: Float): Float {
    val wholePage = minOf(viewWidth / ratio, viewHeight)
    return maxOf(TEXT_LINE_HEIGHT / lettering, TEXT_PAGE_ZOOM * wholePage)
}

/**
 * The first step of the panel at a point of the page, or else of the closest one. The smallest wins where panels
 * overlap.
 */
fun List<GuidedStep>.stepAt(x: Float, y: Float): Int = indices
    .filter { this[it].panel != null }
    .minWithOrNull(compareBy({ this[it].panel!!.squaredDistanceTo(x, y) }, { this[it].panel!!.area }))
    ?: indexOfFirst { it.area != null }.coerceAtLeast(0)

/** The step showing what [other] did, which may have been one for a view of another size. */
fun List<GuidedStep>.stepLike(other: GuidedStep): Int {
    val panel = other.panel ?: return 0
    return indexOf(other).takeIf { it >= 0 }
        ?: stepAt((panel.left + panel.right) / 2, (panel.top + panel.bottom) / 2)
}

/**
 * The parts of [panel] with [text], to show it up close. There are none if all of it can be read at once. A null
 * [panel] is the whole page. All of the panel takes up [panelShare] of the view.
 */
private fun GuidedPage.partsOf(
    panel: Panel?,
    text: List<TextBlock>,
    viewWidth: Float,
    viewHeight: Float,
    panelShare: Float,
): List<Panel> {
    val whole = panel ?: Panel(0f, 0f, 1f, 1f)
    // In dp for the height of the page
    val maxTextZoom = maxTextZoom(viewWidth, viewHeight)
    val panelScale = minOf(viewWidth / (whole.width * ratio), viewHeight / whole.height) * panelShare
    // The rest may be a part of the picture, and is still there in the whole panel
    val sureText = text.filter { it.isSure }
    val needsCloseUp = sureText.any {
        val lineHeight = it.lineHeight * panelScale
        when {
            // Often something else taken for a balloon
            it.rows == 0 -> false
            it.rows < 3 -> lineHeight < READABLE_WORDS_HEIGHT
            else -> lineHeight < READABLE_LINE_HEIGHT
        }
    }
    val isLargeWithMuchText = whole.area >= LARGE_AREA &&
        sureText.filter { it.lineHeight * panelScale < LARGE_LINE_HEIGHT }.sumOf { it.rows } >= MANY_ROWS
    if (!needsCloseUp && !isLargeWithMuchText) return emptyList()

    // Going to only some of the text would seem to skip the rest, but sound effects are fine from afar
    val blocks = sureText.filter { it.rows > 0 && it.lineHeight * panelScale < LARGE_LINE_HEIGHT }

    // Some text reaches out of its panel
    fun viewOf(block: TextBlock): Panel {
        val margin = TEXT_MARGIN_ROWS * block.lineHeight
        return block.area.widenBy(margin / ratio, margin, whole.union(block.area))
    }
    // Blocks that can be read together share a view
    val groups = blocks.fold(emptyList<TextBlock>()) { groups, block ->
        val last = groups.lastOrNull() ?: return@fold listOf(block)
        val joined = TextBlock(
            area = last.area.union(block.area),
            lineHeight = minOf(last.lineHeight, block.lineHeight),
            rows = last.rows + block.rows,
        )
        val view = viewOf(joined)
        val scale = maxOf(CLOSE_LINE_HEIGHT / joined.lineHeight, MIN_GAIN * panelScale)
        val fits = view.width * ratio * scale <= viewWidth && view.height * scale <= MAX_TEXT_SHARE * viewHeight
        if (fits) groups.dropLast(1) + joined else groups + block
    }
    return groups.fold(emptyList()) { parts, group ->
        // Little text would be a speck in an empty view, as the zoom is limited
        val part = viewOf(group).widenTo(
            width = MIN_PART_SHARE * viewWidth / (maxTextZoom * ratio),
            height = MIN_PART_SHARE * viewWidth / maxTextZoom / PART_RATIO,
            bounds = whole.union(group.area),
        )
        val partScale = minOf(viewWidth / (part.width * ratio), viewHeight / part.height, maxTextZoom)
        val isShown = parts.any { group.area.isOn(it) }
        if (isShown || partScale < MIN_GAIN * panelScale) parts else parts + part
    }
}

private fun Panel.widenBy(x: Float, y: Float, bounds: Panel) = Panel(
    left = maxOf(left - x, bounds.left),
    top = maxOf(top - y, bounds.top),
    right = minOf(right + x, bounds.right),
    bottom = minOf(bottom + y, bounds.bottom),
)

/** At least [width] and [height] around the middle, or as much of it as there is in [bounds]. */
private fun Panel.widenTo(width: Float, height: Float, bounds: Panel): Panel {
    val x = maxOf(width - this.width, 0f) / 2
    val y = maxOf(height - this.height, 0f) / 2
    return widenBy(x, y, bounds)
}

private fun Panel.squaredDistanceTo(x: Float, y: Float): Float {
    val dx = maxOf(left - x, 0f, x - right)
    val dy = maxOf(top - y, 0f, y - bottom)
    return dx * dx + dy * dy
}

private const val WHOLE_PAGE_AREA = 0.8f

/** In dp: the least that a line of text and a few words need to be read. */
private const val READABLE_LINE_HEIGHT = 5.5f
private const val READABLE_WORDS_HEIGHT = 4.5f

/** In dp: the least for a line of several blocks in a close view, and when one is large from afar. */
private const val CLOSE_LINE_HEIGHT = 9f
private const val LARGE_LINE_HEIGHT = 18f

private const val LARGE_AREA = 0.45f
private const val MANY_ROWS = 9

/** In dp: the lettering of the closest panels, where it isn't that large on the whole page already. */
private const val MAX_LINE_HEIGHT = 20f
private const val MAX_PAGE_ZOOM = 1.8f
private const val TEXT_LINE_HEIGHT = 14f
private const val TEXT_PAGE_ZOOM = 1.5f

private const val MAX_TEXT_SHARE = 0.6f
private const val TEXT_MARGIN_ROWS = 2
private const val MIN_GAIN = 1.25f

/** The least of the view's width that a part takes up, and the shape of the smallest one. */
private const val MIN_PART_SHARE = 0.6f
private const val PART_RATIO = 1.5f
