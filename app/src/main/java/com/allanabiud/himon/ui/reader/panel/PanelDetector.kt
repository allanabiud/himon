package com.allanabiud.himon.ui.reader.panel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.core.graphics.scale
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.panel.PanelModels
import com.davemorrissey.labs.subscaleview.decoder.Decoder
import com.davemorrissey.labs.subscaleview.provider.InputProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.BufferedSource
import java.io.File
import kotlin.math.exp
import kotlin.time.TimeSource

/**
 * Finds the panels and text of pages with the models in a folder, which run on the device, one page at a time.
 */
class PanelDetector(private val context: Context, private val getFolder: () -> File) {

    private val mutex = Mutex()
    private val model = OnnxModel({ File(getFolder(), PanelModels.PANELS) }, SIZE, SIZE)
    private val borderlessDetector = BorderlessDetector { File(getFolder(), PanelModels.BORDERLESS) }
    private val textDetector = TextDetector { File(getFolder(), PanelModels.TEXT) }
    private val pixels = IntArray(SIZE * SIZE)
    private val values = FloatArray(SIZE * SIZE * 3)

    /** Loads the models ahead, as they may take longer to load than to search a page. */
    suspend fun load() = withContext(Dispatchers.Default) {
        mutex.withLock {
            val start = TimeSource.Monotonic.markNow()
            listOf(model::load, borderlessDetector::load, textDetector::load).forEach { load ->
                ensureActive()
                load()
            }
            logcat { "Loaded the models in ${start.elapsedNow()}" }
        }
    }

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
            val page = decode(image, cropBorders)
            try {
                val decoded = start.elapsedNow()
                ensureActive()
                fill(page)
                val (boxes, scores) = model.run(values)
                val searched = start.elapsedNow()
                ensureActive()
                val others = borderlessDetector.detect(page)
                val searchedAgain = start.elapsedNow()
                ensureActive()
                val isSpread = page.width > SPREAD_RATIO * page.height
                val lines = textDetector.detect(page, isSpread)
                logcat {
                    "Decoded the page in $decoded, found its panels in ${searched - decoded} and " +
                        "${searchedAgain - searched}, and its text in ${start.elapsedNow() - searchedAgain}"
                }

                val ratio = page.width.toFloat() / page.height
                PanelLayout.pageOf(
                    judged = PanelJudge.judge(found(boxes, scores, PANEL, MIN_SCORE), others.panels, ratio),
                    balloons = others.balloons,
                    textBoxes = found(boxes, scores, TEXT, MIN_TEXT_SCORE),
                    lines = lines,
                    artwork = others.artwork,
                    isRightToLeft = isRightToLeft,
                    ratio = ratio,
                    isSpread = isSpread,
                )
            } finally {
                page.recycle()
            }
        }
    }

    suspend fun close() = mutex.withLock {
        model.close()
        borderlessDetector.close()
        textDetector.close()
    }

    private fun decode(image: BufferedSource, cropBorders: Boolean): Bitmap {
        // The page view's decoder, so the borders are cropped the same
        val decoder = Decoder(cropBorders)
        return try {
            val size = decoder.init(
                context,
                object : InputProvider {
                    override fun openStream() = image.peek().inputStream()
                },
            )
            val pageWidth = if (size.x > SPREAD_RATIO * size.y) size.x / 2 else size.x
            val sampleSize = maxOf(pageWidth / TextDetector.WIDTH, size.y / TextDetector.HEIGHT, 1)
            decoder.decodeRegion(Rect(0, 0, size.x, size.y), sampleSize)
        } finally {
            decoder.recycle()
        }
    }

    /** Stretches [page] to the model's square input, as in its training. */
    private fun fill(page: Bitmap) {
        val square = page.scale(SIZE, SIZE)
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        if (square !== page) square.recycle()

        pixels.forEachIndexed { index, color ->
            values[index] = (Color.red(color) / 255f - 0.485f) / 0.229f
            values[pixels.size + index] = (Color.green(color) / 255f - 0.456f) / 0.224f
            values[pixels.size * 2 + index] = (Color.blue(color) / 255f - 0.406f) / 0.225f
        }
    }

    /** The [boxes] whose [scores] for [kind] are high enough. */
    private fun found(boxes: FloatArray, scores: FloatArray, kind: Int, minScore: Float): List<FoundPanel> =
        (0..<boxes.size / BOX_VALUES).mapNotNull { box ->
            val score = 1 / (1 + exp(-scores[box * KINDS + kind]))
            if (score < minScore) return@mapNotNull null
            val start = box * BOX_VALUES
            FoundPanel(panelAround(boxes[start], boxes[start + 1], boxes[start + 2], boxes[start + 3]), score)
        }

    private companion object {
        const val SIZE = 576
        const val BOX_VALUES = 4
        const val KINDS = 5
        const val PANEL = 1
        const val TEXT = 2
        const val MIN_SCORE = 0.05f
        const val MIN_TEXT_SCORE = 0.3f
        const val SPREAD_RATIO = 1.2f
    }
}
