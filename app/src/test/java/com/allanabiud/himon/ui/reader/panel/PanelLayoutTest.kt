package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PanelLayoutTest {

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
    fun `leaves a page with a lone panel whole`() {
        panelsOf(Panel(0f, 0f, 1f, 1f)).shouldBeEmpty()
        panelsOf(Panel(0f, 0f, 1f, 0.58f)).shouldBeEmpty()
        panelsOf(balloons = listOf(Panel(0.1f, 0.1f, 0.2f, 0.2f))).shouldBeEmpty()
    }

    @Test
    fun `chooses the likeliest box of each place`() {
        val left = Panel(0f, 0f, 0.48f, 1f)
        val right = Panel(0.5f, 0f, 0.98f, 1f)
        val inset = Panel(0.6f, 0.1f, 0.9f, 0.3f)

        PanelLayout.choose(
            listOf(
                FoundPanel(Panel(0.01f, 0.01f, 0.47f, 0.98f), 0.7f),
                FoundPanel(left, 0.9f),
                FoundPanel(right, 0.8f),
                FoundPanel(inset, 0.4f),
                FoundPanel(Panel(0.6f, 0.5f, 0.9f, 0.9f), 0.2f),
                FoundPanel(Panel(0.2f, 0.2f, 0.22f, 0.22f), 0.9f),
            ),
        ).map { it.area } shouldBe listOf(left, right, inset)
    }

    @Test
    fun `is less certain the more panels are doubtful`() {
        fun certainty(vararg scores: Float) =
            PanelLayout.certaintyOf(scores.map { FoundPanel(Panel(0f, 0f, 1f, 1f), it) })

        certainty(0.95f, 0.95f, 0.95f, 0.4f) shouldBe Certainty.SURE
        certainty(0.9f, 0.6f, 0.4f, 0.4f) shouldBe Certainty.DOUBTFUL
        certainty(0.6f, 0.4f, 0.4f) shouldBe Certainty.UNCLEAR
        // Shown whole anyway
        certainty(0.4f) shouldBe Certainty.SURE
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
        isBeforeStory(index = 3, pageCount = 160, panelCount = 3) shouldBe false
        isBeforeStory(index = 3, pageCount = 22) shouldBe false
        isBeforeStory(index = 12, pageCount = 400) shouldBe false
    }

    @Test
    fun `reads insets before a picture whose caption comes after them`() {
        // My Adventures with Superman #1, page 7
        val window = Panel(0.062f, 0.014f, 0.197f, 0.274f)
        val boy = Panel(0.211f, 0.097f, 0.434f, 0.369f)
        val snow = Panel(0.036f, 0.023f, 0.964f, 0.386f)
        val static = Panel(0.801f, 0.263f, 0.955f, 0.523f)
        val egg = Panel(0.005f, 0.393f, 0.999f, 0.792f)
        val fist = Panel(0.103f, 0.697f, 0.245f, 0.959f)
        val monster = Panel(0.034f, 0.798f, 0.969f, 0.976f)
        val text = listOf(
            Panel(0.1f, 0.047f, 0.184f, 0.081f),
            Panel(0.249f, 0.108f, 0.408f, 0.144f),
            Panel(0.762f, 0.099f, 0.946f, 0.162f),
            Panel(0.821f, 0.268f, 0.946f, 0.341f),
            Panel(0.112f, 0.5f, 0.236f, 0.561f),
        )
        val order = listOf(window, boy, snow, static, egg, fist, monster)

        PanelLayout.panelsOf(order.reversed(), text, isRightToLeft = false, isSpread = false) shouldBe order
    }

    @Test
    fun `reads an inset after a picture whose caption comes before it`() {
        val picture = Panel(0f, 0f, 1f, 0.5f)
        val inset = Panel(0.7f, 0.02f, 0.98f, 0.2f)
        val below = Panel(0f, 0.52f, 1f, 1f)

        panelsOf(inset, picture, below, balloons = listOf(Panel(0.4f, 0.04f, 0.6f, 0.08f))) shouldBe
            listOf(picture, inset, below)
    }

    @Test
    fun `reads tilted rows one after the other`() = expectOrder(
        // My Adventures with Superman #1, page 21
        Panel(0.042f, 0.023f, 0.965f, 0.381f),
        Panel(0.037f, 0.366f, 0.368f, 0.603f),
        Panel(0.309f, 0.372f, 0.7f, 0.649f),
        Panel(0.627f, 0.385f, 0.964f, 0.698f),
        Panel(0.036f, 0.57f, 0.65f, 0.977f),
        Panel(0.542f, 0.66f, 0.964f, 0.977f),
    )

    @Test
    fun `reads a strip before the picture below that reaches behind it`() = expectOrder(
        // Batman (2023) #1, page 148
        Panel(0f, 0f, 0.996f, 0.422f),
        Panel(0.103f, 0.342f, 0.944f, 0.532f),
        Panel(0.002f, 0.35f, 0.741f, 0.812f),
        Panel(0.637f, 0.598f, 0.916f, 0.823f),
        Panel(0.093f, 0.807f, 0.999f, 0.998f),
    )

    @Test
    fun `reads a strip before the tall panel that starts beside it`() = expectOrder(
        // Batman (2023) #1, page 92
        Panel(0.002f, 0.001f, 0.861f, 0.39f),
        Panel(0.731f, 0.05f, 0.954f, 0.337f),
        Panel(0.307f, 0.335f, 0.952f, 0.481f),
        Panel(0.001f, 0.395f, 0.508f, 0.999f),
        Panel(0.517f, 0.476f, 0.944f, 0.962f),
    )

    @Test
    fun `reads small panels on a picture along with those beside them`() = expectOrder(
        Panel(0.001f, 0f, 0.997f, 0.663f),
        Panel(0.052f, 0.199f, 0.18f, 0.533f),
        Panel(0.261f, 0.305f, 0.399f, 0.64f),
        Panel(0.626f, 0.425f, 0.732f, 0.763f),
        Panel(0.756f, 0.378f, 0.901f, 0.714f),
        Panel(0.001f, 0.672f, 1f, 0.938f),
    )

    @Test
    fun `takes a text box with more picture than text for a panel`() {
        val top = Panel(0f, 0f, 1f, 0.4f)
        val bottom = Panel(0f, 0.42f, 1f, 1f)
        val box = FoundPanel(Panel(0.8f, 0.25f, 0.95f, 0.55f), 0.35f)
        fun panels(textHeight: Float) = PanelLayout.pageOf(
            judged = listOf(FoundPanel(top, 0.9f), FoundPanel(bottom, 0.9f)),
            balloons = emptyList(),
            textBoxes = listOf(box),
            lines = listOf(TextLine(Panel(0.81f, 0.26f, 0.94f, 0.26f + textHeight), 0.9f)),
            artwork = PageArtwork(1, 1) { _, _ -> false },
            isRightToLeft = false,
            ratio = 0.65f,
            isSpread = false,
        ).panels

        panels(textHeight = 0.04f) shouldBe listOf(top, box.area, bottom)
        panels(textHeight = 0.2f).size shouldBe 2
    }

    private fun expectOrder(vararg panels: Panel, isRightToLeft: Boolean = false, isSpread: Boolean = false) {
        PanelLayout.panelsOf(panels.reversed(), emptyList(), isRightToLeft, isSpread) shouldBe panels.toList()
    }

    private fun panelsOf(vararg panels: Panel, balloons: List<Panel> = emptyList()): List<Panel> =
        PanelLayout.panelsOf(panels.toList(), balloons, isRightToLeft = false, isSpread = false)
}
