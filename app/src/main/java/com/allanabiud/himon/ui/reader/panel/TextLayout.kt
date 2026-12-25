package com.allanabiud.himon.ui.reader.panel

/**
 * Turns what a model found of a page's text into lines and blocks.
 */
object TextLayout {

    /**
     * The lines of text in a grid of [scores], which tell how likely each point is a part of one.
     */
    fun linesOf(scores: FloatArray, width: Int, height: Int): List<TextLine> {
        val isSeen = BooleanArray(scores.size)
        val queue = IntArray(scores.size)
        val lines = mutableListOf<TextLine>()
        for (start in scores.indices) {
            if (isSeen[start] || scores[start] <= MIN_POINT_SCORE) continue
            var left = width
            var top = height
            var right = 0
            var bottom = 0
            var total = 0f
            var size = 1
            var next = 0
            queue[0] = start
            isSeen[start] = true
            while (next < size) {
                val point = queue[next++]
                val x = point % width
                val y = point / width
                left = minOf(left, x)
                right = maxOf(right, x + 1)
                top = minOf(top, y)
                bottom = maxOf(bottom, y + 1)
                total += scores[point]
                for (otherY in maxOf(y - 1, 0)..minOf(y + 1, height - 1)) {
                    for (otherX in maxOf(x - 1, 0)..minOf(x + 1, width - 1)) {
                        val other = otherY * width + otherX
                        if (!isSeen[other] && scores[other] > MIN_POINT_SCORE) {
                            isSeen[other] = true
                            queue[size++] = other
                        }
                    }
                }
            }
            if (right - left < MIN_LINE_WIDTH || bottom - top < MIN_LINE_HEIGHT) continue
            val score = total / size
            if (score < MIN_LINE_SCORE) continue
            // The model only marks the core of a line
            val rim = LINE_RIM * minOf(right - left, bottom - top)
            val area = Panel(
                left = maxOf(0f, left - rim) / width,
                top = maxOf(0f, top - rim) / height,
                right = minOf(width.toFloat(), right + rim) / width,
                bottom = minOf(height.toFloat(), bottom + rim) / height,
            )
            lines += TextLine(area, score)
        }
        return lines
    }

    /**
     * The speech [balloons] and the blocks that the other [lines] of text on a page of [ratio] form.
     */
    fun blocksOf(lines: List<TextLine>, balloons: List<Panel>, ratio: Float): List<TextBlock> {
        val left = lines.toMutableList()
        val spoken = balloons.map { balloon ->
            val inside = left.filter { it.area.overlap(balloon) > it.area.area / 2 }
            left -= inside.toSet()
            TextBlock(balloon, if (inside.isEmpty()) USUAL_LINE_HEIGHT else inside.lineHeight(), inside.rows())
        }

        val groups = mutableListOf<MutableList<TextLine>>()
        left.sortedBy { it.area.top }.forEach { line ->
            val group = groups.find { group -> group.any { it.area.isNextTo(line.area, ratio) } }
            if (group != null) group += line else groups += mutableListOf(line)
        }
        val others = groups
            .filter { if (it.size > 1) it.bestScore() >= MIN_BLOCK_SCORE else it[0].isSureAlone(ratio) }
            .map { group ->
                TextBlock(
                    area = group.map { it.area }.reduce(Panel::union),
                    lineHeight = group.lineHeight(),
                    rows = group.rows(),
                    isSure = group.bestScore() >= SURE_BLOCK_SCORE || group.any { it.area.isLong(ratio) },
                )
            }
        return withPageLettering(spoken + others)
    }

    /**
     * Gives the blocks with about the usual size of the page's lettering exactly that. It's nearly always the same all
     * over a page, but a block that was hardly found measures as little as half of it.
     */
    private fun withPageLettering(blocks: List<TextBlock>): List<TextBlock> {
        val measured = blocks.filter { it.rows > 0 }
        if (measured.isEmpty()) return blocks
        val middle = measured.map { it.lineHeight }.sorted()[measured.size / 2]
        val alike = measured.filter { it.lineHeight / middle in USUAL_SIZES }
        val average = alike.map { it.lineHeight }.average().toFloat()
        // A few words are too little to go by, and are rather measured too small than being so
        val isMismeasured = alike.sumOf { it.rows } < MIN_SURE_ROWS && average / SMALL_LINE_HEIGHT in MISMEASURED_SIZES
        val usual = if (isMismeasured) maxOf(average, SMALL_LINE_HEIGHT) else average
        return blocks.map {
            if (it.rows == 0 || it.lineHeight / usual in MISMEASURED_SIZES) it.copy(lineHeight = usual) else it
        }
    }

    /** The height of most lines in [blocks]. */
    fun letteringOf(blocks: List<TextBlock>): Float =
        blocks.groupBy { it.lineHeight }.maxByOrNull { (_, alike) -> alike.sumOf { it.rows } }?.key ?: USUAL_LINE_HEIGHT

    /** Lone lines are often signs or patterns taken for text. */
    private fun TextLine.isSureAlone(ratio: Float): Boolean =
        score >= MIN_LONE_SCORE && area.isLong(ratio)

    private fun Panel.isLong(ratio: Float): Boolean = width * ratio >= MIN_LONG_RATIO * height

    private fun List<TextLine>.bestScore(): Float = maxOf { it.score }

    private fun List<TextLine>.lineHeight(): Float {
        val heights = map { it.area.height }.sorted()
        return (heights[(size - 1) / 2] + heights[size / 2]) / 2
    }

    /** Words side by side are often found as lines of their own. */
    private fun List<TextLine>.rows(): Int {
        var rows = 0
        var last = 0f
        map { it.area }.sortedBy { it.top + it.bottom }.forEach { line ->
            val center = (line.top + line.bottom) / 2
            if (rows == 0 || center - last > MIN_ROW_DISTANCE * line.height) {
                rows++
                last = center
            }
        }
        return rows
    }

    private fun Panel.isNextTo(other: Panel, ratio: Float): Boolean {
        val gapX = maxOf(left, other.left) - minOf(right, other.right)
        val gapY = maxOf(top, other.top) - minOf(bottom, other.bottom)
        return maxOf(height, other.height) < MAX_HEIGHT_DIFFERENCE * minOf(height, other.height) &&
            gapY < MAX_LINE_GAP * other.height && gapX < MAX_WORD_GAP * other.height / ratio
    }

    private const val MIN_POINT_SCORE = 0.3f
    private const val MIN_LINE_SCORE = 0.5f
    private const val MIN_LINE_WIDTH = 4
    private const val MIN_LINE_HEIGHT = 3
    private const val LINE_RIM = 0.48f
    const val USUAL_LINE_HEIGHT = 0.012f
    private const val SMALL_LINE_HEIGHT = 0.0105f
    private const val MIN_SURE_ROWS = 9
    private val USUAL_SIZES = 0.6f..1.6f
    private val MISMEASURED_SIZES = 0.45f..1.6f

    /** Strokes of a drawing next to each other are often taken for lines, but hardly ever for sure ones. */
    private const val MIN_BLOCK_SCORE = 0.8f
    private const val SURE_BLOCK_SCORE = 0.9f
    private const val MIN_LONE_SCORE = 0.95f
    private const val MIN_LONG_RATIO = 4f
    private const val MIN_ROW_DISTANCE = 0.6f
    private const val MAX_HEIGHT_DIFFERENCE = 1.8f
    private const val MAX_LINE_GAP = 0.8f
    private const val MAX_WORD_GAP = 0.5f
}
