package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SlantedGuttersTest {

    private val top = Panel(0f, 0f, 1f, 0.3f)
    private val lower = Panel(0f, 0.3f, 1f, 1f)

    @Test
    fun `splits a panel along a slanted gutter`() {
        val gutters = page { x, y -> y - x / 4 in 180f..186f }
        val (first, second, third) = gutters.split(listOf(top, lower)).sortedBy { it.top }

        first shouldBe top
        second.top shouldBe (0.3f plusOrMinus 0.01f)
        second.bottom shouldBe (0.78f plusOrMinus 0.02f)
        third.top shouldBe (0.61f plusOrMinus 0.02f)
        third.bottom shouldBe (1f plusOrMinus 0.01f)
    }

    @Test
    fun `keeps panels without a gutter all the way across`() {
        page { _, _ -> false }.split(listOf(top, lower)) shouldBe listOf(top, lower)
        page { x, y -> x < 140 && y - x / 4 in 180f..186f }.split(listOf(top, lower)) shouldBe listOf(top, lower)
    }

    @Test
    fun `cuts a corner off only if it can be a panel`() {
        val gutters = page { x, y -> y + x in 230f..236f }

        gutters.split(listOf(lower)) { false } shouldBe listOf(lower)
        gutters.split(listOf(lower)) { true } shouldHaveSize 2
    }

    @Test
    fun `leaves it to the panels found on both sides already`() {
        val below = Panel(0f, 0.6f, 1f, 1f)

        page { x, y -> y - x / 4 in 180f..186f }.split(listOf(lower, below)) shouldHaveSize 2
    }

    private fun page(isGutter: (Float, Float) -> Boolean) =
        SlantedGutters(
            WIDTH,
            HEIGHT,
            IntArray(WIDTH * HEIGHT) {
                if (isGutter((it % WIDTH).toFloat(), (it / WIDTH).toFloat())) 0 else 128
            },
        )

    private companion object {
        const val WIDTH = 200
        const val HEIGHT = 300
    }
}
