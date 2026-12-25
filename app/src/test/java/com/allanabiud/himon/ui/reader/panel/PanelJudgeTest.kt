package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PanelJudgeTest {

    private val top = Panel(0f, 0f, 1f, 0.45f)
    private val bottom = Panel(0f, 0.5f, 1f, 1f)

    @Test
    fun `is surest of what both models found`() {
        val judged = judge(listOf(top to 0.8f, bottom to 0.8f), listOf(top to 0.8f))

        judged.map { it.area } shouldBe listOf(top, bottom)
        judged[0].score shouldBeGreaterThan judged[1].score
    }

    @Test
    fun `takes a place that both models found once with the first model's edges`() {
        val slightlyOff = Panel(0.01f, 0f, 1f, 0.46f)

        judge(listOf(top to 0.9f), listOf(slightlyOff to 0.95f)).single().area shouldBe top
    }

    @Test
    fun `finds panels that only one of the models is sure of`() {
        val judged = judge(listOf(top to 0.95f), listOf(bottom to 0.9f))

        PanelLayout.choose(judged).map { it.area } shouldBe listOf(top, bottom)
    }

    @Test
    fun `finds a panel set into another`() {
        // The "loud reporter" kind: a corner of a wide panel with a frame of its own
        val inset = Panel(0f, 0f, 0.35f, 0.4f)

        judge(listOf(top to 0.98f, inset to 0.92f, bottom to 0.98f)).single { it.area == inset }
            .score shouldBeGreaterThan 0.5f
    }

    @Test
    fun `doubts a weak box across the edges of sure ones`() {
        val across = Panel(0.2f, 0.3f, 0.8f, 0.7f)

        judge(listOf(top to 0.95f, bottom to 0.95f, across to 0.2f)).single { it.area == across }
            .score shouldBeLessThan 0.3f
    }

    @Test
    fun `doubts a box around panels found on their own`() {
        val left = Panel(0f, 0f, 0.5f, 1f)
        val right = Panel(0.5f, 0f, 1f, 1f)
        val both = Panel(0f, 0f, 1f, 1f)
        val alone = judge(listOf(both to 0.4f)).single().score

        judge(listOf(left to 0.95f, right to 0.95f, both to 0.4f)).single { it.area == both }
            .score shouldBeLessThan alone
    }

    private fun judge(found: List<Pair<Panel, Float>>, alsoFound: List<Pair<Panel, Float>> = emptyList()) =
        PanelJudge.judge(
            found = found.map { FoundPanel(it.first, it.second) },
            alsoFound = alsoFound.map { FoundPanel(it.first, it.second) },
            ratio = 0.65f,
        )
}
