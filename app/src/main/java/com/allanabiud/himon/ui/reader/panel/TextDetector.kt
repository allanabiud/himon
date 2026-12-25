package com.allanabiud.himon.ui.reader.panel

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import java.io.File

/**
 * Finds the lines of text on pages with a model that runs on the device. It's not safe to use from several threads.
 */
class TextDetector(getFile: () -> File) : AutoCloseable {

    private val model = OnnxModel(getFile, WIDTH, HEIGHT)
    private val pixels = IntArray(WIDTH * HEIGHT)
    private val values = FloatArray(WIDTH * HEIGHT * 3)

    /**
     * The lines of text on [page]. The pages of a spread are searched on their own, as its text would be too small.
     */
    fun detect(page: Bitmap, isSpread: Boolean): List<TextLine> {
        if (!isSpread) return detect(page, Rect(0, 0, page.width, page.height))
        val middle = page.width / 2
        return detect(page, Rect(0, 0, middle, page.height)) +
            detect(page, Rect(middle, 0, page.width, page.height))
    }

    fun load() {
        model.load()
    }

    override fun close() = model.close()

    private fun detect(page: Bitmap, part: Rect): List<TextLine> {
        val scale = minOf(WIDTH.toFloat() / part.width(), HEIGHT.toFloat() / part.height())
        fill(page, part, scale)
        val scores = model.run(values).single()
        return TextLayout.linesOf(scores, WIDTH, HEIGHT).map { (area, score) ->
            val onPage = Panel(
                left = (part.left + area.left * WIDTH / scale) / page.width,
                top = (part.top + area.top * HEIGHT / scale) / page.height,
                right = (part.left + area.right * WIDTH / scale) / page.width,
                bottom = (part.top + area.bottom * HEIGHT / scale) / page.height,
            )
            TextLine(onPage, score)
        }
    }

    /** Fits [part] of [page] into the top left of the model's input. */
    private fun fill(page: Bitmap, part: Rect, scale: Float) {
        val bitmap = createBitmap(WIDTH, HEIGHT).applyCanvas {
            drawColor(Color.WHITE)
            val area = RectF(0f, 0f, part.width() * scale, part.height() * scale)
            drawBitmap(page, part, area, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        bitmap.getPixels(pixels, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
        bitmap.recycle()

        pixels.forEachIndexed { index, color ->
            values[index] = (Color.blue(color) / 255f - 0.485f) / 0.229f
            values[pixels.size + index] = (Color.green(color) / 255f - 0.456f) / 0.224f
            values[pixels.size * 2 + index] = (Color.red(color) / 255f - 0.406f) / 0.225f
        }
    }

    companion object {
        const val WIDTH = 640
        const val HEIGHT = 960
    }
}
