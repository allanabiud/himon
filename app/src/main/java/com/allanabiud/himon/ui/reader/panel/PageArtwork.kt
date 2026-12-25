package com.allanabiud.himon.ui.reader.panel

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

    /** Whether [panels] leave out nothing large enough to be a panel. */
    fun isShownBy(panels: List<Panel>, isSpread: Boolean): Boolean {
        val isFree = Array(rows) { BooleanArray(columns) { true } }
        panels.forEach { isFree.clear(it) }
        val left = largestDrawnArea(isFree)?.withoutBlankEdges() ?: return true
        val width = left.columns.count().toFloat() / columns * if (isSpread) 2 else 1
        val height = left.rows.count().toFloat() / rows
        return width < MIN_PANEL_WIDTH || height < MIN_PANEL_HEIGHT || width * height < MIN_LARGE_AREA ||
            left.drawnShare() < MIN_LARGE_DRAWN_SHARE
    }

    private fun Array<BooleanArray>.clear(panel: Panel) {
        val cells = panel.cells()
        if (cells.columns.isEmpty()) return
        for (row in cells.rows) this[row].fill(false, cells.columns.first, cells.columns.last + 1)
    }

    private fun Panel.cells(): Cells {
        val from = floor(left * columns + ROUNDING).toInt().coerceIn(0, columns)
        val to = ceil(right * columns - ROUNDING).toInt().coerceIn(from, columns)
        val start = floor(top * rows + ROUNDING).toInt().coerceIn(0, rows)
        val end = ceil(bottom * rows - ROUNDING).toInt().coerceIn(start, rows)
        return Cells(from..<to, start..<end)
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

    private fun Cells.drawnShare(): Float {
        val count = rows.count() * columns.count()
        return rows.sumOf { row -> columns.count { drawn[row][it] } }.toFloat() / count.coerceAtLeast(1)
    }

    private class Cells(val columns: IntRange, val rows: IntRange)

    private companion object {
        const val MIN_EDGE_SHARE = 0.2f
        const val MIN_PANEL_WIDTH = 0.12f
        const val MIN_PANEL_HEIGHT = 0.08f
        const val MIN_LARGE_AREA = 0.06f
        const val MIN_LARGE_DRAWN_SHARE = 0.6f
        const val ROUNDING = 0.01f
    }
}
