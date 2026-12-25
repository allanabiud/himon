package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TextLayoutTest {

    @Test
    fun `finds each line with a rim around it`() {
        val scores = grid(10..29 to 10..14, 10..29 to 20..24)

        val lines = TextLayout.linesOf(scores, SIZE, SIZE)

        lines shouldHaveSize 2
        lines[0].area.left shouldBe (0.076f plusOrMinus 0.001f)
        lines[0].area.top shouldBe (0.076f plusOrMinus 0.001f)
        lines[0].area.right shouldBe (0.324f plusOrMinus 0.001f)
        lines[0].area.bottom shouldBe (0.174f plusOrMinus 0.001f)
    }

    @Test
    fun `leaves out specks and unlikely lines`() {
        TextLayout.linesOf(grid(10..11 to 10..11), SIZE, SIZE).shouldBeEmpty()
        TextLayout.linesOf(grid(10..29 to 10..14, score = 0.4f), SIZE, SIZE).shouldBeEmpty()
    }

    @Test
    fun `joins the lines of a caption and keeps others apart`() {
        val caption = listOf(Panel(0.1f, 0.1f, 0.3f, 0.11f), Panel(0.12f, 0.112f, 0.3f, 0.122f))
        val other = Panel(0.6f, 0.1f, 0.8f, 0.11f)

        TextLayout.blocksOf(lines(caption + other), emptyList(), RATIO).map { it.area } shouldBe
            listOf(Panel(0.1f, 0.1f, 0.3f, 0.122f), other)
    }

    @Test
    fun `gives balloons the height of their lines`() {
        val balloon = Panel(0.1f, 0.1f, 0.4f, 0.3f)
        val empty = Panel(0.6f, 0.1f, 0.8f, 0.3f)
        val lines = listOf(Panel(0.15f, 0.15f, 0.35f, 0.17f), Panel(0.15f, 0.18f, 0.35f, 0.2f))

        val blocks = TextLayout.blocksOf(lines(lines), listOf(balloon, empty), RATIO)

        blocks.map { it.area } shouldBe listOf(balloon, empty)
        (blocks[0].lineHeight > 0.019f) shouldBe true
        blocks[1].lineHeight shouldBe blocks[0].lineHeight
    }

    @Test
    fun `leaves out short lone words outside balloons`() {
        TextLayout.blocksOf(lines(listOf(Panel(0.1f, 0.1f, 0.13f, 0.12f))), emptyList(), RATIO).shouldBeEmpty()
    }

    @Test
    fun `leaves out lone lines that are hardly sure`() {
        val line = Panel(0.1f, 0.1f, 0.4f, 0.12f)

        TextLayout.blocksOf(lines(listOf(line), score = 0.9f), emptyList(), RATIO).shouldBeEmpty()
        TextLayout.blocksOf(lines(listOf(line)), emptyList(), RATIO).map { it.area } shouldBe listOf(line)
    }

    @Test
    fun `leaves out strokes of a drawing that lie together`() {
        val strokes = listOf(Panel(0.397f, 0.155f, 0.416f, 0.165f), Panel(0.397f, 0.164f, 0.418f, 0.174f))

        TextLayout.blocksOf(lines(strokes, score = 0.77f), emptyList(), 1.3f).shouldBeEmpty()
    }

    @Test
    fun `is only sure of blocks with a likely or long line`() {
        val short = listOf(Panel(0.4f, 0.1f, 0.43f, 0.11f), Panel(0.4f, 0.112f, 0.43f, 0.122f))
        val long = listOf(Panel(0.4f, 0.1f, 0.6f, 0.11f), Panel(0.4f, 0.112f, 0.6f, 0.122f))
        fun isSure(areas: List<Panel>, score: Float) =
            TextLayout.blocksOf(lines(areas, score), emptyList(), 0.65f).single().isSure

        isSure(short, 0.85f) shouldBe false
        isSure(short, 0.95f) shouldBe true
        isSure(long, 0.85f) shouldBe true
    }

    @Test
    fun `counts words side by side as one row`() {
        val words = listOf(
            Panel(0.12f, 0.12f, 0.2f, 0.14f),
            Panel(0.22f, 0.121f, 0.3f, 0.141f),
            Panel(0.12f, 0.15f, 0.3f, 0.17f),
        )

        TextLayout.blocksOf(lines(words), listOf(Panel(0.1f, 0.1f, 0.4f, 0.3f)), RATIO).single().rows shouldBe 2
    }

    @Test
    fun `gives text of about the usual size exactly that`() {
        val areas = listOf(0.01f, 0.012f, 0.014f, 0.06f).mapIndexed { index, height ->
            Panel(0.1f, 0.2f * index, 0.6f, 0.2f * index + height)
        }

        val heights = TextLayout.blocksOf(lines(areas), emptyList(), RATIO).map { it.lineHeight }

        heights.take(3).forEach { it shouldBe (0.012f plusOrMinus 0.0001f) }
        heights[3] shouldBe (0.06f plusOrMinus 0.0001f)
    }

    @Test
    fun `gives a hardly found block the usual size`() {
        val areas = listOf(0.012f, 0.012f, 0.006f).mapIndexed { index, height ->
            Panel(0.1f, 0.2f * index, 0.6f, 0.2f * index + height)
        }

        TextLayout.blocksOf(lines(areas), emptyList(), RATIO)
            .forEach { it.lineHeight shouldBe (0.012f plusOrMinus 0.0001f) }
    }

    @Test
    fun `gives a few words at least the size of small lettering`() {
        val words = listOf(Panel(0.1f, 0.1f, 0.4f, 0.107f))
        val text = List(9) { Panel(0.1f, 0.1f * it, 0.4f, 0.1f * it + 0.007f) }

        TextLayout.blocksOf(lines(words), emptyList(), RATIO).single().lineHeight shouldBe 0.0105f
        TextLayout.blocksOf(lines(text), emptyList(), RATIO)
            .forEach { it.lineHeight shouldBe (0.007f plusOrMinus 0.0001f) }
    }

    private fun lines(areas: List<Panel>, score: Float = 1f) = areas.map { TextLine(it, score) }

    private fun grid(vararg areas: Pair<IntRange, IntRange>, score: Float = 0.9f) =
        FloatArray(SIZE * SIZE) { point ->
            if (areas.any { (columns, rows) -> point % SIZE in columns && point / SIZE in rows }) score else 0f
        }

    private companion object {
        const val SIZE = 100
        const val RATIO = 0.65f
    }
}
