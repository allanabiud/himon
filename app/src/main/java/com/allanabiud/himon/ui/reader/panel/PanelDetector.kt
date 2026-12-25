package com.allanabiud.himon.ui.reader.panel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import com.allanabiud.himon.core.common.util.system.logcat
import com.davemorrissey.labs.subscaleview.decoder.Decoder
import com.davemorrissey.labs.subscaleview.provider.InputProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.BufferedSource
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.time.TimeSource

/**
 * Finds the panels and text of pages with models that run on the device, one page at a time.
 */
class PanelDetector(private val context: Context) {

    private val mutex = Mutex()
    private var interpreter: Interpreter? = null
    private val textDetector = TextDetector(context)

    private val input = ByteBuffer.allocateDirect(SIZE * SIZE * 3 * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
    private val pixels = IntArray(SIZE * SIZE)
    private val values = FloatArray(SIZE * SIZE * 3)
    private val output = Array(1) { Array(ROWS) { FloatArray(BOXES) } }

    /**
     * Finds the panels and text of the page [image].
     */
    suspend fun detect(
        image: BufferedSource,
        cropBorders: Boolean,
        isRightToLeft: Boolean,
    ): GuidedPage = withContext(Dispatchers.Default) {
        mutex.withLock {
            val start = TimeSource.Monotonic.markNow()
            // The page view's decoder, so the borders are cropped the same
            val decoder = Decoder(cropBorders)
            val page: Bitmap
            val isSpread: Boolean
            try {
                val size = decoder.init(
                    context,
                    object : InputProvider {
                        override fun openStream() = image.peek().inputStream()
                    },
                )
                isSpread = size.x > SPREAD_RATIO * size.y
                val pageWidth = if (isSpread) size.x / 2 else size.x
                val sampleSize = maxOf(pageWidth / TextDetector.WIDTH, size.y / TextDetector.HEIGHT, 1)
                page = decoder.decodeRegion(Rect(0, 0, size.x, size.y), sampleSize)
            } finally {
                decoder.recycle()
            }
            val ratio = page.width.toFloat() / page.height
            val whole = Panel(0f, 0f, 1f, 1f)
            val area = fill(page, whole)
            ensureActive()
            val interpreter = interpreter ?: context.loadModel(MODEL).also { interpreter = it }
            val decoded = start.elapsedNow()
            interpreter.run(input, output)
            val searched = start.elapsedNow()
            ensureActive()
            val lines = textDetector.detect(page, isSpread)
            val read = start.elapsedNow()

            val panels = found(PANEL_SCORE, area, whole, MIN_SCORE)
            val balloons = found(BALLOON_SCORE, area, whole, MIN_BALLOON_SCORE).map { it.area }
            val artwork = artwork(area)
            val gutters = gutters(area)
            fun pageOf(found: List<FoundPanel>) = PanelLayout.pageOf(
                found = found,
                balloons = balloons,
                lines = lines,
                artwork = artwork,
                gutters = gutters,
                isRightToLeft = isRightToLeft,
                ratio = ratio,
                isSpread = isSpread,
            )

            val first = pageOf(panels)
            val missed = PanelLayout.areasToSearchAgain(first.panels, isSpread).flatMap { part ->
                ensureActive()
                val partArea = fill(page, part)
                interpreter.run(input, output)
                val found = found(PANEL_SCORE, partArea, part, MIN_MISSED_SCORE).map { it.area }
                PanelLayout.missedPanels(found, part, first.panels, isSpread)
            }
            page.recycle()
            logcat {
                "Decoded the page in $decoded, found its panels in ${searched - decoded}, its text in " +
                    "${read - searched} and ${missed.size} missed panels in ${start.elapsedNow() - read}"
            }
            if (missed.isEmpty()) first else pageOf(panels + missed.map { FoundPanel(it, MIN_MISSED_SCORE) })
        }
    }

    suspend fun close() = mutex.withLock {
        interpreter?.close()
        interpreter = null
        textDetector.close()
    }

    /** Fits a [part] of [page] into the model's square input and returns the area it takes there. */
    private fun fill(page: Bitmap, part: Panel): RectF {
        val source = Rect(
            (part.left * page.width).roundToInt(),
            (part.top * page.height).roundToInt(),
            (part.right * page.width).roundToInt(),
            (part.bottom * page.height).roundToInt(),
        )
        val scale = SIZE.toFloat() / maxOf(source.width(), source.height())
        val width = (source.width() * scale).roundToInt()
        val height = (source.height() * scale).roundToInt()
        val left = ((SIZE - width) / 2).toFloat()
        val top = ((SIZE - height) / 2).toFloat()
        val area = RectF(left, top, left + width, top + height)

        val square = createBitmap(SIZE, SIZE).applyCanvas {
            drawColor(PADDING)
            drawBitmap(page, source, area, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        square.recycle()

        pixels.forEachIndexed { index, color ->
            values[index * 3] = Color.red(color) / 255f
            values[index * 3 + 1] = Color.green(color) / 255f
            values[index * 3 + 2] = Color.blue(color) / 255f
        }
        input.rewind()
        input.asFloatBuffer().put(values)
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

    private fun gutters(area: RectF): SlantedGutters {
        val width = area.width().toInt()
        val height = area.height().toInt()
        val start = area.top.toInt() * SIZE + area.left.toInt()
        val brightness = IntArray(width * height) { brightnessOf(pixels[start + it / width * SIZE + it % width]) }
        return SlantedGutters(width, height, brightness)
    }

    private fun brightnessOf(color: Int): Int =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000

    /** The boxes found on a [part] of the page that takes up [area] of the input, with the likeliest first. */
    private fun found(scoreRow: Int, area: RectF, part: Panel, minScore: Float): List<FoundPanel> {
        val (centerX, centerY, width, height) = output[0]
        val score = output[0][scoreRow]
        return (0..<BOXES)
            .filter { score[it] >= minScore }
            .sortedByDescending { score[it] }
            .map {
                val panel = Panel(
                    left = part.left + (centerX[it] - width[it] / 2 - area.left) / area.width() * part.width,
                    top = part.top + (centerY[it] - height[it] / 2 - area.top) / area.height() * part.height,
                    right = part.left + (centerX[it] + width[it] / 2 - area.left) / area.width() * part.width,
                    bottom = part.top + (centerY[it] + height[it] / 2 - area.top) / area.height() * part.height,
                )
                FoundPanel(panel, score[it])
            }
    }

    private companion object {
        const val MODEL = "panel_detector.tflite"
        const val SIZE = 640
        const val ROWS = 6
        const val PANEL_SCORE = 4
        const val BALLOON_SCORE = 5
        const val BOXES = 8400
        const val MIN_SCORE = 0.05f
        const val MIN_BALLOON_SCORE = 0.5f
        const val MIN_MISSED_SCORE = 0.8f
        const val CELL = 10
        const val MIN_CONTRAST = 30
        const val SPREAD_RATIO = 1.2f
        val PADDING = Color.rgb(114, 114, 114)
    }
}
