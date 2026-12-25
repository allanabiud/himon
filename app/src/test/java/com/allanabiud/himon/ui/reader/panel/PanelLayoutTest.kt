package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PanelLayoutTest {

    private val blank = PageArtwork(1, 1) { _, _ -> false }
    private val noGutters = SlantedGutters(1, 1, IntArray(1))

    @Test
    fun `reads a column of small panels before the tall one beside it`() = expectOrder(
        Panel(0.04f, 0f, 0.46f, 0.26f),
        Panel(0.47f, 0.03f, 0.71f, 0.26f),
        Panel(0.73f, 0.03f, 0.96f, 0.25f),
        Panel(0.05f, 0.26f, 0.96f, 0.45f),
        Panel(0.04f, 0.46f, 0.6f, 0.6f),
        Panel(0.04f, 0.61f, 0.28f, 0.96f),
        Panel(0.3f, 0.6f, 0.59f, 0.71f),
        Panel(0.3f, 0.72f, 0.59f, 0.81f),
        Panel(0.3f, 0.82f, 0.6f, 0.96f),
        Panel(0.61f, 0.46f, 0.97f, 0.96f),
    )

    @Test
    fun `reads overlapping panels in order`() = expectOrder(
        Panel(0.04f, 0.06f, 0.49f, 0.25f),
        Panel(0.36f, 0.04f, 0.96f, 0.41f),
        Panel(0.04f, 0.31f, 0.39f, 0.71f),
        Panel(0.34f, 0.42f, 0.97f, 0.71f),
        Panel(0.04f, 0.72f, 0.32f, 0.95f),
        Panel(0.34f, 0.72f, 0.64f, 0.95f),
        Panel(0.65f, 0.72f, 0.96f, 0.95f),
    )

    @Test
    fun `joins two parts of a picture that was also found whole`() {
        val below = Panel(0.04f, 0.4f, 0.95f, 0.9f)
        val whole = Panel(0f, 0f, 1f, 0.36f)
        val parts = listOf(Panel(0.13f, 0f, 1f, 0.36f), Panel(0f, 0.05f, 0.22f, 0.35f))

        PanelLayout.panelsOf(
            found = (listOf(below) + parts + whole).map { FoundPanel(it, SURE) },
            balloons = emptyList(),
            artwork = blank,
            gutters = noGutters,
            isRightToLeft = false,
            isSpread = false,
        ) shouldBe listOf(whole, below)
    }

    @Test
    fun `keeps a panel at the end of a picture that was found with and without it`() {
        val picture = Panel(0f, 0f, 1f, 0.912f)
        val whole = Panel(0f, 0f, 1f, 0.976f)
        val last = Panel(0.026f, 0.838f, 0.975f, 0.974f)

        panelsOf(picture, whole, last) shouldBe listOf(picture, last)
    }

    @Test
    fun `reads the left page of a spread before the right one`() = expectOrder(
        Panel(0.02f, 0.03f, 0.18f, 0.4f),
        Panel(0.02f, 0.45f, 0.17f, 0.87f),
        Panel(0.18f, 0f, 0.52f, 0.59f),
        Panel(0.17f, 0.55f, 0.32f, 0.96f),
        Panel(0.33f, 0.6f, 0.48f, 1f),
        Panel(0.52f, 0.03f, 0.75f, 0.33f),
        Panel(0.75f, 0.03f, 0.98f, 0.33f),
        Panel(0.52f, 0.34f, 0.97f, 0.55f),
        Panel(0.52f, 0.57f, 0.66f, 0.96f),
        Panel(0.67f, 0.57f, 0.83f, 0.96f),
        Panel(0.84f, 0.57f, 0.98f, 0.97f),
        isSpread = true,
    )

    @Test
    fun `reads rows across a spread when its gap is off the middle`() = expectOrder(
        Panel(0.192f, 0.039f, 0.331f, 0.597f),
        Panel(0.341f, 0.035f, 0.478f, 0.597f),
        Panel(0.474f, 0.019f, 0.632f, 0.559f),
        Panel(0.63f, 0.029f, 0.765f, 0.585f),
        Panel(0.182f, 0.761f, 0.326f, 0.965f),
        Panel(0.338f, 0.758f, 0.479f, 0.965f),
        Panel(0.522f, 0.757f, 0.666f, 0.963f),
        isSpread = true,
    )

    @Test
    fun `reads left before right on a page with slanted panels`() = expectOrder(
        Panel(0.036f, 0f, 0.96f, 0.448f),
        Panel(0.04f, 0.423f, 0.476f, 0.711f),
        Panel(0.479f, 0.378f, 0.955f, 0.521f),
        Panel(0.481f, 0.494f, 0.955f, 0.707f),
        Panel(0.038f, 0.716f, 0.598f, 0.964f),
        Panel(0.612f, 0.716f, 0.951f, 0.964f),
    )

    @Test
    fun `reads left before right below a picture reaching behind both`() = expectOrder(
        Panel(0.054f, 0.036f, 0.971f, 0.309f),
        Panel(0f, 0.329f, 0.353f, 0.424f),
        Panel(0f, 0.31f, 1f, 0.889f),
        Panel(0.057f, 0.734f, 0.773f, 0.951f),
        Panel(0.781f, 0.7f, 0.96f, 0.951f),
    )

    @Test
    fun `drops a strip of a picture showing below other panels`() {
        val picture = Panel(0f, 0.4f, 0.62f, 1f)
        val hands = Panel(0.63f, 0.66f, 0.94f, 0.72f)

        panelsOf(picture, hands, Panel(0.63f, 0.95f, 0.99f, 1f)) shouldBe listOf(picture, hands)
    }

    @Test
    fun `drops a slice of a panel`() {
        val top = Panel(0.04f, 0.32f, 0.96f, 0.53f)
        val bottom = Panel(0f, 0.71f, 1f, 0.99f)

        panelsOf(top, bottom, Panel(0.01f, 0.86f, 1f, 1f)) shouldBe listOf(top, bottom)
    }

    @Test
    fun `reads right to left`() = expectOrder(
        Panel(0.5f, 0f, 1f, 0.4f),
        Panel(0f, 0f, 0.48f, 0.4f),
        Panel(0f, 0.42f, 1f, 1f),
        isRightToLeft = true,
    )

    @Test
    fun `reads a panel after the one it lies on`() = expectOrder(
        Panel(0f, 0f, 1f, 0.5f),
        Panel(0.6f, 0.05f, 0.9f, 0.2f),
        Panel(0f, 0.52f, 1f, 1f),
    )

    @Test
    fun `reads a panel at the start of a larger one first`() = expectOrder(
        Panel(0.08f, 0.02f, 0.27f, 0.2f),
        Panel(0.04f, 0f, 0.96f, 0.63f),
        Panel(0.76f, 0.12f, 1f, 0.23f),
        Panel(0.04f, 0.63f, 0.68f, 0.96f),
    )

    @Test
    fun `reads a panel at the top edge of a larger one first`() = expectOrder(
        Panel(0f, 0f, 0.57f, 0.98f),
        Panel(0.53f, 0.02f, 0.96f, 0.18f),
        Panel(0.61f, 0.12f, 0.86f, 0.25f),
        Panel(0.35f, 0.07f, 1f, 1f),
    )

    @Test
    fun `reads a strip across the top of a larger panel first`() = expectOrder(
        Panel(0.04f, 0.02f, 0.97f, 0.19f),
        Panel(0f, 0.02f, 1f, 0.75f),
        Panel(0.04f, 0.7f, 0.15f, 0.95f),
        Panel(0.16f, 0.59f, 0.75f, 0.95f),
        Panel(0.76f, 0.54f, 0.95f, 0.95f),
    )

    @Test
    fun `leaves a full page picture whole`() {
        val page = Panel(0f, 0f, 1f, 1f)

        panelsOf(page).shouldBeEmpty()
        panelsOf(page, Panel(0f, 0f, 0.44f, 1f), isSpread = true).shouldBeEmpty()
    }

    @Test
    fun `leaves a page with a lone panel whole`() {
        panelsOf(Panel(0f, 0f, 1f, 0.58f)).shouldBeEmpty()
        panelsOf(balloons = listOf(Panel(0.1f, 0.1f, 0.2f, 0.2f))).shouldBeEmpty()
    }

    @Test
    fun `drops duplicates, specks and boxes around other panels`() {
        val left = Panel(0f, 0f, 0.48f, 1f)
        val right = Panel(0.5f, 0f, 0.98f, 1f)

        panelsOf(
            left,
            right,
            Panel(0.01f, 0.01f, 0.47f, 0.98f),
            Panel(0.2f, 0.2f, 0.22f, 0.22f),
            Panel(0f, 0f, 0.98f, 1f),
        ) shouldBe listOf(left, right)
    }

    @Test
    fun `separates two panels also found as one`() {
        val both = Panel(0.03f, 0.02f, 0.98f, 0.49f)
        val lower = Panel(0.07f, 0.29f, 0.98f, 0.49f)
        val bottom = Panel(0.03f, 0.5f, 0.98f, 0.98f)

        panelsOf(both, lower, bottom) shouldBe listOf(both.copy(bottom = 0.29f), lower, bottom)
    }

    @Test
    fun `ends a panel around the whole page at the row below it`() {
        val page = Panel(0f, 0.01f, 1f, 0.98f)
        val left = Panel(0.02f, 0.7f, 0.5f, 0.975f)
        val right = Panel(0.49f, 0.69f, 0.99f, 0.97f)

        val (first, second, third) = panelsOf(page, left, unsure = listOf(right))

        first.bottom.toDouble() shouldBe (0.755 plusOrMinus 0.001)
        listOf(second, third) shouldBe listOf(left, right)
    }

    @Test
    fun `adds an unsure panel reaching into a smaller one`() {
        val top = Panel(0.03f, 0f, 0.99f, 0.86f)
        val middle = Panel(0.07f, 0.57f, 0.9f, 0.86f)
        val bottom = Panel(0f, 0.75f, 1f, 1f)
        val text = Panel(0.2f, 0.6f, 0.4f, 0.65f)

        panelsOf(top, bottom, unsure = listOf(middle), balloons = listOf(text)) shouldBe
            listOf(top.copy(bottom = 0.57f), middle, bottom)
    }

    @Test
    fun `adds an unsure panel set into a large one`() {
        val top = Panel(0f, 0f, 1f, 0.52f)
        val left = Panel(0.03f, 0.47f, 0.46f, 0.67f)
        val bottom = Panel(0.03f, 0.38f, 0.97f, 1f)
        val right = Panel(0.45f, 0.38f, 1f, 0.6f)

        panelsOf(top, bottom, left, unsure = listOf(right)) shouldBe listOf(top, left, right, bottom)
    }

    @Test
    fun `ignores unsure panels on a small one or without other panels`() {
        val left = Panel(0f, 0f, 0.45f, 0.45f)
        val right = Panel(0.5f, 0f, 1f, 0.45f)
        val unsure = listOf(Panel(0f, 0f, 0.2f, 0.2f))

        panelsOf(left, right, unsure = unsure) shouldBe listOf(left, right)
        panelsOf(Panel(0f, 0f, 1f, 1f), unsure = unsure).shouldBeEmpty()
    }

    @Test
    fun `leaves out an unsure corner of a picture`() {
        val top = Panel(0f, 0f, 1f, 0.45f)
        val picture = Panel(0f, 0.5f, 1f, 1f)
        val corner = Panel(0f, 0.8f, 0.78f, 1f)
        val inset = Panel(0.8f, 0.8f, 0.99f, 1f)
        val balloon = Panel(0.2f, 0.85f, 0.3f, 0.9f)

        panelsOf(top, picture, inset, unsure = listOf(corner)) shouldBe listOf(top, picture, inset)
        panelsOf(top, picture, inset, unsure = listOf(corner), balloons = listOf(balloon)).size shouldBe 4
    }

    @Test
    fun `keeps panels in a row below a picture apart from it`() {
        val picture = Panel(0f, 0.19f, 1f, 0.98f)
        val left = Panel(0.06f, 0.77f, 0.5f, 0.97f)
        val right = Panel(0.51f, 0.79f, 0.96f, 0.98f)

        panelsOf(picture, left, right).drop(1) shouldBe listOf(left, right)
    }

    @Test
    fun `widens a panel to its balloons`() {
        val left = Panel(0f, 0f, 0.57f, 0.98f)
        val inset = Panel(0.61f, 0.12f, 0.86f, 0.25f)
        val right = Panel(0.35f, 0.07f, 1f, 1f)
        val ofInset = Panel(0.82f, 0.18f, 0.92f, 0.21f)
        val ofRight = Panel(0.48f, 0.38f, 0.65f, 0.53f)

        panelsOf(left, inset, right, balloons = listOf(ofInset, ofRight)) shouldBe
            listOf(left, inset.copy(right = 0.92f), right)
    }

    @Test
    fun `gives a balloon where panels overlap to the smaller one`() {
        val tall = Panel(0f, 0f, 0.5f, 0.6f)
        val wide = Panel(0.35f, 0.05f, 0.8f, 0.2f)
        val balloon = Panel(0.36f, 0.06f, 0.48f, 0.12f)

        with(PanelLayout) { balloon.ownerAmong(listOf(tall, wide)) } shouldBe wide
    }

    @Test
    fun `joins panels that are nearly the same once widened`() {
        val top = Panel(0f, 0f, 1f, 0.4f)
        val left = Panel(0f, 0.5f, 0.5f, 0.9f)
        val right = Panel(0.2f, 0.5f, 0.7f, 0.9f)
        val balloon = Panel(0f, 0.92f, 0.7f, 0.95f)

        panelsOf(top, left, right, balloons = listOf(balloon)).size shouldBe 2
    }

    @Test
    fun `reads a tall inset at the start before the picture it's on`() = expectOrder(
        Panel(0f, 0f, 1f, 0.4f),
        Panel(0f, 0.43f, 0.3f, 0.98f),
        Panel(0f, 0.42f, 1f, 1f),
    )

    @Test
    fun `joins strips without text to the panel beside them`() {
        val top = Panel(0f, 0f, 1f, 0.4f)
        val strip = Panel(0.05f, 0.42f, 0.09f, 0.9f)
        val bottom = Panel(0.1f, 0.42f, 0.95f, 0.9f)

        panelsOf(top, strip, bottom) shouldBe listOf(top, bottom.copy(left = 0.05f))
        panelsOf(top, strip, bottom, balloons = listOf(Panel(0.05f, 0.5f, 0.09f, 0.6f))) shouldBe
            listOf(top, strip, bottom)
    }

    @Test
    fun `searches spreads and very large pictures again`() {
        val large = Panel(0f, 0f, 1f, 0.6f)
        val small = Panel(0f, 0.6f, 1f, 1f)

        PanelLayout.areasToSearchAgain(listOf(small, large), isSpread = false) shouldBe listOf(large)
        PanelLayout.areasToSearchAgain(listOf(small), isSpread = false).shouldBeEmpty()
        PanelLayout.areasToSearchAgain(emptyList(), isSpread = true) shouldBe
            listOf(Panel(0f, 0f, 0.5f, 1f), Panel(0.5f, 0f, 1f, 1f))
    }

    @Test
    fun `only takes new panels from searching again`() {
        val large = Panel(0f, 0f, 1f, 0.6f)
        val small = Panel(0f, 0.6f, 1f, 1f)
        val missed = Panel(0.1f, 0.4f, 0.9f, 0.58f)
        val found = listOf(missed, large, Panel(0f, 0.5f, 1f, 0.55f), Panel(0f, 0.45f, 1f, 0.9f))

        PanelLayout.missedPanels(found, large, listOf(large, small), isSpread = false) shouldBe listOf(missed)
        // The part of another panel that reaches into the searched one
        val column = Panel(0f, 0f, 0.6f, 1f)
        val row = Panel(0.3f, 0.1f, 1f, 0.35f)
        PanelLayout.missedPanels(listOf(Panel(0.3f, 0.1f, 0.6f, 0.35f)), column, listOf(column, row), isSpread = false)
            .shouldBeEmpty()
        PanelLayout.missedPanels(
            found = listOf(Panel(0.1f, 0f, 0.5f, 0.5f), Panel(0.1f, 0f, 0.4f, 0.5f)),
            area = Panel(0f, 0f, 0.5f, 1f),
            panels = emptyList(),
            isSpread = true,
        ) shouldBe listOf(Panel(0.1f, 0f, 0.4f, 0.5f))
    }

    @Test
    fun `ends a panel beside one filling its side`() {
        val row = Panel(0.05f, 0f, 1f, 0.52f)
        val side = Panel(0.05f, 0f, 0.35f, 0.51f)
        val bottom = Panel(0f, 0.54f, 1f, 1f)

        panelsOf(row, side, bottom) shouldBe listOf(side, row.copy(left = 0.35f), bottom)
    }

    @Test
    fun `drops an unsure panel reaching over the edge of a sure one unless it has text`() {
        val top = Panel(0f, 0f, 1f, 0.5f)
        val right = Panel(0.32f, 0.53f, 1f, 1f)
        val cape = Panel(0f, 0.45f, 0.3f, 1f)
        val text = Panel(0.1f, 0.7f, 0.2f, 0.8f)

        panelsOf(top, right, unsure = listOf(cape), unsureScore = 0.46f) shouldBe listOf(top, right)
        panelsOf(top, right, unsure = listOf(cape), unsureScore = 0.46f, balloons = listOf(text)) shouldBe
            listOf(top, cape, right)
    }

    @Test
    fun `takes a hint of a small panel only with text on it`() {
        val top = Panel(0f, 0f, 1f, 0.6f)
        val bottom = Panel(0f, 0.62f, 1f, 1f)
        val inset = Panel(0.7f, 0.35f, 1f, 0.55f)
        val text = Panel(0.75f, 0.4f, 0.85f, 0.45f)

        panelsOf(top, bottom, unsure = listOf(inset), unsureScore = 0.13f) shouldBe listOf(top, bottom)
        panelsOf(top, bottom, unsure = listOf(inset), unsureScore = 0.13f, balloons = listOf(text)) shouldBe
            listOf(top, inset, bottom)
    }

    @Test
    fun `is less certain the more panels are doubtful`() {
        val panels = (0..<8).map { Panel(it / 8f, 0f, (it + 1) / 8f, 1f) }
        fun certainty(count: Int, score: Float, of: Int = 8) = PanelLayout.certaintyOf(
            panels.take(of),
            panels.take(of).mapIndexed { index, panel -> FoundPanel(panel, if (index < count) score else SURE) },
        )

        certainty(count = 0, score = 0.5f) shouldBe Certainty.SURE
        certainty(count = 1, score = 0.5f) shouldBe Certainty.SURE
        certainty(count = 1, score = 0.5f, of = 4) shouldBe Certainty.DOUBTFUL
        certainty(count = 1, score = 0.65f, of = 4) shouldBe Certainty.SURE
        certainty(count = 3, score = 0.65f) shouldBe Certainty.UNCLEAR
        PanelLayout.certaintyOf(panels, emptyList()) shouldBe Certainty.SURE
    }

    @Test
    fun `is certain of a doubtful panel that fits the others on a page with speech balloons`() {
        val top = Panel(0f, 0f, 1f, 0.6f)
        val left = Panel(0f, 0.6f, 0.7f, 1f)
        val right = Panel(0.7f, 0.6f, 1f, 1f)
        fun certainty(vararg balloons: Panel) = PanelLayout.pageOf(
            found = listOf(FoundPanel(top, SURE), FoundPanel(right, SURE), FoundPanel(left, 0.5f)),
            balloons = balloons.toList(),
            lines = emptyList(),
            artwork = blank,
            gutters = noGutters,
            isRightToLeft = false,
            ratio = 0.65f,
            isSpread = false,
        ).certainty

        certainty(Panel(0.1f, 0.1f, 0.3f, 0.2f)) shouldBe Certainty.SURE
        certainty() shouldBe Certainty.DOUBTFUL
    }

    @Test
    fun `finds the panels without borders between others on a dark page`() {
        val page = Panel(0f, 0f, 1f, 1f)
        val first = Panel(0.05f, 0f, 0.7f, 0.2f)
        val third = Panel(0.15f, 0.45f, 0.8f, 0.55f)
        val fourth = Panel(0.05f, 0.6f, 0.3f, 0.95f)
        val fifth = Panel(0.3f, 0.6f, 0.6f, 0.95f)
        val artwork = PageArtwork(20, 20) { column, row -> row in 4..8 || (row >= 11 && column >= 12) }

        panelsOf(page, first, third, fourth, fifth, artwork = artwork) shouldBe
            listOf(first, Panel(0f, 0.2f, 1f, 0.45f), third, fourth, fifth, Panel(0.6f, 0.55f, 1f, 1f))
    }

    @Test
    fun `starts with a picture filling the page behind other panels`() {
        val page = Panel(0f, 0f, 1f, 1f)
        val top = Panel(0.1f, 0.05f, 0.4f, 0.25f)
        val bottom = Panel(0.1f, 0.7f, 0.9f, 0.9f)

        panelsOf(page, top, bottom) shouldBe listOf(page, top, bottom)
    }

    @Test
    fun `tells pages before the story by their lack of speech balloons`() {
        fun isBeforeStory(index: Int, pageCount: Int, panelCount: Int = 2, hasBalloons: Boolean = false) = GuidedPage(
            panels = List(panelCount) { Panel(0f, it / 10f, 1f, (it + 1) / 10f) },
            text = emptyList(),
            ratio = 0.65f,
            hasBalloons = hasBalloons,
        ).isBeforeStory(index, pageCount)

        isBeforeStory(index = 3, pageCount = 160) shouldBe true
        isBeforeStory(index = 3, pageCount = 160, hasBalloons = true) shouldBe false
        isBeforeStory(index = 3, pageCount = 160, panelCount = 6) shouldBe false
        isBeforeStory(index = 3, pageCount = 22) shouldBe false
        isBeforeStory(index = 12, pageCount = 400) shouldBe false
    }

    private fun expectOrder(vararg panels: Panel, isRightToLeft: Boolean = false, isSpread: Boolean = false) {
        val found = panels.reversed().map { FoundPanel(it, SURE) }
        PanelLayout.panelsOf(found, emptyList(), blank, noGutters, isRightToLeft, isSpread) shouldBe
            panels.toList()
    }

    private fun panelsOf(
        vararg candidates: Panel,
        unsure: List<Panel> = emptyList(),
        balloons: List<Panel> = emptyList(),
        isSpread: Boolean = false,
        unsureScore: Float = 0.2f,
        artwork: PageArtwork = blank,
    ): List<Panel> {
        val found = candidates.map { FoundPanel(it, SURE) } + unsure.map { FoundPanel(it, unsureScore) }
        return PanelLayout.panelsOf(found, balloons, artwork, noGutters, isRightToLeft = false, isSpread)
    }

    private companion object {
        const val SURE = 0.9f
    }
}
