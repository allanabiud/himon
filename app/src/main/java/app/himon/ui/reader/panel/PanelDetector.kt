package app.himon.ui.reader.panel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import com.davemorrissey.labs.subscaleview.decoder.Decoder
import com.davemorrissey.labs.subscaleview.provider.InputProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.BufferedSource
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

/**
 * Finds the panels of pages with a model that runs on the device, one page at a time.
 */
class PanelDetector(private val context: Context) {

    private val mutex = Mutex()
    private var interpreter: Interpreter? = null

    private val input = ByteBuffer.allocateDirect(SIZE * SIZE * 3 * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
    private val pixels = IntArray(SIZE * SIZE)
    private val output = Array(1) { Array(ROWS) { FloatArray(BOXES) } }

    /**
     * The panels of the page [image] in reading order. It's empty for a page to be shown whole.
     */
    suspend fun detect(
        image: BufferedSource,
        cropBorders: Boolean,
        isRightToLeft: Boolean,
    ): List<Panel> = withContext(Dispatchers.Default) {
        mutex.withLock {
            val page = decode(image, cropBorders)
            val ratio = page.width.toFloat() / page.height
            val area = fill(page)
            ensureActive()
            val interpreter = interpreter ?: createInterpreter().also { interpreter = it }
            interpreter.run(input, output)
            PanelLayout.panelsOf(
                candidates = found(PANEL_SCORE, area, MIN_SCORE..<Float.POSITIVE_INFINITY),
                unsure = found(PANEL_SCORE, area, MIN_UNSURE_SCORE..<MIN_SCORE),
                balloons = found(BALLOON_SCORE, area, MIN_BALLOON_SCORE..<Float.POSITIVE_INFINITY),
                artwork = artwork(area),
                isRightToLeft = isRightToLeft,
                isSpread = ratio > SPREAD_RATIO,
            )
        }
    }

    suspend fun close() = mutex.withLock {
        interpreter?.close()
        interpreter = null
    }

    private fun createInterpreter(): Interpreter {
        val model = context.assets.openFd(MODEL).use { asset ->
            FileInputStream(asset.fileDescriptor).use {
                it.channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.declaredLength)
            }
        }
        return Interpreter(model, Interpreter.Options().setNumThreads(THREADS))
    }

    /** Decodes [image] with the page view's decoder, so its borders are cropped the same. */
    private fun decode(image: BufferedSource, cropBorders: Boolean): Bitmap {
        val decoder = Decoder(cropBorders)
        try {
            val size = decoder.init(
                context,
                object : InputProvider {
                    override fun openStream() = image.peek().inputStream()
                },
            )
            val sampleSize = (maxOf(size.x, size.y) / SIZE).coerceAtLeast(1)
            return decoder.decodeRegion(Rect(0, 0, size.x, size.y), sampleSize)
        } finally {
            decoder.recycle()
        }
    }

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
        page.recycle()
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        square.recycle()

        input.rewind()
        pixels.forEach {
            input.putFloat(Color.red(it) / 255f)
            input.putFloat(Color.green(it) / 255f)
            input.putFloat(Color.blue(it) / 255f)
        }
        input.rewind()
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
                    val color = pixels[y * SIZE + x]
                    val brightness =
                        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000
                    darkest = minOf(darkest, brightness)
                    brightest = maxOf(brightest, brightness)
                }
            }
            brightest - darkest > MIN_CONTRAST
        }
    }

    private fun found(scoreRow: Int, area: RectF, scores: OpenEndRange<Float>): List<Panel> {
        val (centerX, centerY, width, height) = output[0]
        val score = output[0][scoreRow]
        return (0..<BOXES)
            .filter { score[it] in scores }
            .sortedByDescending { score[it] }
            .map {
                Panel(
                    left = (centerX[it] - width[it] / 2 - area.left) / area.width(),
                    top = (centerY[it] - height[it] / 2 - area.top) / area.height(),
                    right = (centerX[it] + width[it] / 2 - area.left) / area.width(),
                    bottom = (centerY[it] + height[it] / 2 - area.top) / area.height(),
                )
            }
    }

    private companion object {
        const val MODEL = "panel_detector.tflite"
        const val SIZE = 640
        const val ROWS = 6
        const val PANEL_SCORE = 4
        const val BALLOON_SCORE = 5
        const val BOXES = 8400
        const val MIN_SCORE = 0.3f
        const val MIN_UNSURE_SCORE = 0.18f
        const val MIN_BALLOON_SCORE = 0.5f
        const val CELL = 10
        const val MIN_CONTRAST = 30
        const val SPREAD_RATIO = 1.2f
        const val THREADS = 4
        val PADDING = Color.rgb(114, 114, 114)
    }
}
