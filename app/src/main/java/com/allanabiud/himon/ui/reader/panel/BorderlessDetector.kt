package com.allanabiud.himon.ui.reader.panel

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import java.io.File
import kotlin.math.roundToInt

/**
 * Finds panels and speech balloons with a second model, which knows more about panels without borders than that of
 * [PanelDetector]. It's not safe to use from several threads.
 */
class BorderlessDetector(getFile: () -> File) : AutoCloseable {

    private val model = OnnxModel(getFile, SIZE, SIZE)
    private val pixels = IntArray(SIZE * SIZE)
    private val values = FloatArray(SIZE * SIZE * 3)

    /** What was found on a page, along with where it's drawn on. */
    class Result(val panels: List<FoundPanel>, val balloons: List<Panel>, val artwork: PageArtwork)

    fun detect(page: Bitmap): Result {
        val area = fill(page)
        val output = model.run(values).single()
        return Result(
            panels = found(output, PANEL_SCORE, area, MIN_SCORE),
            balloons = found(output, BALLOON_SCORE, area, MIN_BALLOON_SCORE).map { it.area },
            artwork = artwork(area),
        )
    }

    fun load() {
        model.load()
    }

    override fun close() = model.close()

    /** Fits [page] into the model's square input and returns the area it takes there. */
    private fun fill(page: Bitmap): RectF {
        val scale = SIZE.toFloat() / maxOf(page.width, page.height)
        val width = (page.width * scale).roundToInt()
        val height = (page.height * scale).roundToInt()
        val left = ((SIZE - width) / 2).toFloat()
        val top = ((SIZE - height) / 2).toFloat()
        val area = RectF(left, top, left + width, top + height)

        val square = createBitmap(SIZE, SIZE).applyCanvas {
            drawColor(PADDING)
            drawBitmap(page, null, area, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        square.recycle()

        pixels.forEachIndexed { index, color ->
            values[index] = Color.red(color) / 255f
            values[pixels.size + index] = Color.green(color) / 255f
            values[pixels.size * 2 + index] = Color.blue(color) / 255f
        }
        return area
    }

    /** Tells drawn from blank parts of the page in [pixels] by how much the brightness changes there. */
    private fun artwork(area: RectF): PageArtwork {
        val left = area.left.toInt()
        val top = area.top.toInt()
        return PageArtwork(
            columns = (area.width().toInt() / CELL).coerceAtLeast(1),
            rows = (area.height().toInt() / CELL).coerceAtLeast(1),
        ) { column, row ->
            var darkest = 255
            var brightest = 0
            for (y in top + row * CELL..<minOf(top + (row + 1) * CELL, SIZE)) {
                for (x in left + column * CELL..<minOf(left + (column + 1) * CELL, SIZE)) {
                    val brightness = brightnessOf(pixels[y * SIZE + x])
                    darkest = minOf(darkest, brightness)
                    brightest = maxOf(brightest, brightness)
                }
            }
            brightest - darkest > MIN_CONTRAST
        }
    }

    private fun brightnessOf(color: Int): Int =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000

    /** The boxes in the [output], which has a row for each of their values, on a page that takes up [area]. */
    private fun found(output: FloatArray, scoreRow: Int, area: RectF, minScore: Float): List<FoundPanel> {
        fun value(row: Int, box: Int) = output[row * BOXES + box]
        return (0..<BOXES)
            .filter { value(scoreRow, it) >= minScore }
            .map {
                val centerX = (value(0, it) - area.left) / area.width()
                val centerY = (value(1, it) - area.top) / area.height()
                val width = value(2, it) / area.width()
                val height = value(3, it) / area.height()
                FoundPanel(panelAround(centerX, centerY, width, height), value(scoreRow, it))
            }
    }

    private companion object {
        const val SIZE = 640
        const val PANEL_SCORE = 4
        const val BALLOON_SCORE = 5
        const val BOXES = 8400
        const val MIN_SCORE = 0.05f
        const val MIN_BALLOON_SCORE = 0.5f
        const val CELL = 10
        const val MIN_CONTRAST = 30
        val PADDING = Color.rgb(114, 114, 114)
    }
}
