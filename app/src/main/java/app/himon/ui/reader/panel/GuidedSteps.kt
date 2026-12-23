package app.himon.ui.reader.panel

import app.himon.ui.reader.viewer.GuidedSettings

/**
 * What to show of a page one after the other, where null is the whole page. A panel nearly as large as the page counts
 * as the whole page, as moving between the two would only nudge it.
 */
fun List<Panel>.guidedSteps(settings: GuidedSettings): List<Panel?> {
    val steps = buildList {
        if (settings.wholePageFirst || this@guidedSteps.isEmpty()) add(null)
        this@guidedSteps.mapTo(this) { panel -> panel.takeIf { it.area < WHOLE_PAGE_AREA } }
        if (settings.wholePageAfter) add(null)
    }
    return steps.filterIndexed { index, step -> index == 0 || step != null || steps[index - 1] != null }
}

/**
 * The step of the panel at a point of the page, or else of the closest one. The smallest wins where panels overlap.
 */
fun List<Panel?>.stepAt(x: Float, y: Float): Int = indices
    .filter { this[it] != null }
    .minWithOrNull(compareBy({ this[it]!!.squaredDistanceTo(x, y) }, { this[it]!!.area }))
    ?: 0

private fun Panel.squaredDistanceTo(x: Float, y: Float): Float {
    val dx = maxOf(left - x, 0f, x - right)
    val dy = maxOf(top - y, 0f, y - bottom)
    return dx * dx + dy * dy
}

private const val WHOLE_PAGE_AREA = 0.8f
