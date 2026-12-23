package app.himon.ui.reader.panel

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Where a page is drawn on rather than blank, as a grid of cells.
 */
class PageArtwork(
    private val columns: Int,
    private val rows: Int,
    isDrawn: (column: Int, row: Int) -> Boolean,
) {

    private val drawn = Array(rows) { row -> BooleanArray(columns) { column -> isDrawn(column, row) } }

    /**
     * Makes sure that [panels] show all of the artwork but thin strips and scraps. What they leave out becomes a panel
     * when it's large enough for one, or else widens the panel that has to grow the least.
     */
    fun addLeftOut(panels: List<Panel>, isSpread: Boolean): List<Panel> {
        val all = panels.toMutableList()
        val isFree = Array(rows) { BooleanArray(columns) { true } }
        panels.forEach { isFree.clear(it) }

        repeat(MAX_GAPS) {
            val area = largestDrawnArea(isFree) ?: return all
            for (row in area.rows) isFree[row].fill(false, area.columns.first, area.columns.last + 1)

            val gap = area.withoutBlankEdges() ?: return@repeat
            val panel = Panel(
                left = gap.columns.first.toFloat() / columns,
                top = gap.rows.first.toFloat() / rows,
                right = (gap.columns.last + 1f) / columns,
                bottom = (gap.rows.last + 1f) / rows,
            )
            val width = if (isSpread) panel.width * 2 else panel.width
            val size = width * panel.height
            when {
                minOf(width, panel.height) < MIN_SIDE || size < MIN_AREA || gap.drawnShare() < MIN_DRAWN_SHARE -> Unit
                width >= MIN_PANEL_WIDTH && panel.height >= MIN_PANEL_HEIGHT && size >= MIN_PANEL_AREA -> all += panel
                else -> {
                    val closest = all.indices.minBy { all[it].union(panel).area - all[it].area }
                    all[closest] = all[closest].union(panel)
                    isFree.clear(all[closest])
                }
            }
        }
        return all
    }

    private fun Array<BooleanArray>.clear(panel: Panel) {
        val from = floor(panel.left * columns + ROUNDING).toInt().coerceIn(0, columns)
        val to = ceil(panel.right * columns - ROUNDING).toInt().coerceIn(from, columns)
        val top = floor(panel.top * rows + ROUNDING).toInt().coerceIn(0, rows)
        val bottom = ceil(panel.bottom * rows - ROUNDING).toInt().coerceIn(top, rows)
        for (row in top..<bottom) this[row].fill(false, from, to)
    }

    /** The rectangle of free cells with the most drawn ones, or null if none is drawn. */
    private fun largestDrawnArea(isFree: Array<BooleanArray>): Cells? {
        var best: Cells? = null
        var mostDrawn = 0
        for (top in 0..<rows) {
            val isColumnFree = BooleanArray(columns) { true }
            val drawnInColumn = IntArray(columns)
            for (bottom in top..<rows) {
                var start = 0
                var count = 0
                for (column in 0..<columns) {
                    isColumnFree[column] = isColumnFree[column] && isFree[bottom][column]
                    if (drawn[bottom][column]) drawnInColumn[column]++
                    if (isColumnFree[column]) {
                        count += drawnInColumn[column]
                        if (count > mostDrawn) {
                            mostDrawn = count
                            best = Cells(start..column, top..bottom)
                        }
                    } else {
                        start = column + 1
                        count = 0
                    }
                }
            }
        }
        return best
    }

    private fun Cells.withoutBlankEdges(): Cells? {
        val drawnRows = rows.filter { Cells(columns, it..it).drawnShare() > MIN_EDGE_SHARE }
        val drawnColumns = columns.filter { Cells(it..it, rows).drawnShare() > MIN_EDGE_SHARE }
        if (drawnRows.isEmpty() || drawnColumns.isEmpty()) return null
        return Cells(drawnColumns.first()..drawnColumns.last(), drawnRows.first()..drawnRows.last())
    }

    private fun Cells.drawnShare(): Float =
        rows.sumOf { row -> columns.count { drawn[row][it] } }.toFloat() / (rows.count() * columns.count())

    private class Cells(val columns: IntRange, val rows: IntRange)

    private companion object {
        const val MAX_GAPS = 12
        const val MIN_SIDE = 0.05f
        const val MIN_AREA = 0.01f
        const val MIN_DRAWN_SHARE = 0.3f
        const val MIN_EDGE_SHARE = 0.2f
        const val MIN_PANEL_WIDTH = 0.12f
        const val MIN_PANEL_HEIGHT = 0.08f
        const val MIN_PANEL_AREA = 0.03f
        const val ROUNDING = 0.01f
    }
}
