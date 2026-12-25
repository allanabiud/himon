package com.allanabiud.himon.ui.reader.panel

import com.allanabiud.himon.ui.reader.viewer.GuidedCare
import com.allanabiud.himon.ui.reader.viewer.GuidedSettings
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GuidedStepsTest {

    private val large = Panel(0f, 0f, 1f, 0.5f)
    private val inset = Panel(0.6f, 0.1f, 0.9f, 0.3f)
    private val bottom = Panel(0f, 0.6f, 1f, 1f)
    private val panels = listOf(large, inset, bottom)

    @Test
    fun `shows only the panels by default`() {
        page(panels).areas() shouldBe panels
    }

    @Test
    fun `shows the whole page before and after its panels when asked`() {
        page(panels).areas(settings(wholePageFirst = true, wholePageAfter = true)) shouldBe
            listOf(null, large, inset, bottom, null)
    }

    @Test
    fun `shows a page without panels whole, once`() {
        page().areas(settings(wholePageFirst = true, wholePageAfter = true)) shouldBe listOf(null)
    }

    @Test
    fun `shows the whole page once instead of a panel nearly as large`() {
        val background = Panel(0f, 0.12f, 1f, 1f)

        page(listOf(inset, background)).areas(settings(wholePageAfter = true)) shouldBe listOf(inset, null)
        page(listOf(background, inset)).areas(settings(wholePageFirst = true)) shouldBe listOf(null, inset)
    }

    @Test
    fun `zooms in on the text of a wide panel before all of it`() {
        val text = listOf(Panel(0.05f, 0.05f, 0.3f, 0.15f), Panel(0.7f, 0.2f, 0.95f, 0.3f))
        val steps = page(listOf(large, bottom), text).steps()

        steps.map { it.panel } shouldBe listOf(large, large, large, bottom)
        steps[2].part shouldBe null
        text.forEachIndexed { index, block ->
            val part = steps[index].part!!
            block.isOn(part) shouldBe true
            (part.area < 3 * block.area) shouldBe true
        }
    }

    @Test
    fun `shows a panel before or after its text as asked`() {
        val page = page(listOf(large, bottom), listOf(Panel(0.4f, 0.1f, 0.6f, 0.2f)))
        val part = page.steps().first().part!!

        page.areas(settings(panelBeforeText = true)) shouldBe listOf(large, part, large, bottom)
        page.areas(settings(panelBeforeText = true, panelAfterText = false)) shouldBe listOf(large, part, bottom)
        page.areas(settings(panelAfterText = false)) shouldBe listOf(part, bottom)
        page(panels).areas(settings(panelAfterText = false)) shouldBe panels
    }

    @Test
    fun `moves through the text of a spread, and shows one without text whole`() {
        val text = listOf(Panel(0.1f, 0.1f, 0.2f, 0.2f), Panel(0.8f, 0.7f, 0.9f, 0.8f))

        page(ratio = 1.3f, text = text).steps() shouldHaveSize 3
        page(ratio = 1.3f).areas() shouldBe listOf(null)
    }

    @Test
    fun `shows balloons that can be read together in one part`() {
        val balloon = Panel(0.05f, 0.05f, 0.25f, 0.15f)
        val near = Panel(0.35f, 0.2f, 0.55f, 0.3f)
        val far = Panel(0.75f, 0.2f, 0.95f, 0.3f)

        page(text = listOf(balloon, near)).steps() shouldHaveSize 2
        page(text = listOf(balloon, far)).steps() shouldHaveSize 3
    }

    @Test
    fun `moves to all of the text once some of it is too small`() {
        val small = TextBlock(Panel(0.7f, 0.2f, 0.95f, 0.3f), lineHeight = 0.01f, rows = 5)
        val readable = TextBlock(Panel(0.05f, 0.05f, 0.3f, 0.15f), lineHeight = 0.018f, rows = 2)
        val effect = TextBlock(Panel(0.05f, 0.3f, 0.5f, 0.45f), lineHeight = 0.06f, rows = 1)
        val steps = GuidedPage(listOf(large, bottom), listOf(readable, effect, small), ratio = 0.65f).steps()

        steps.map { it.panel } shouldBe listOf(large, large, large, bottom)
        readable.area.isOn(steps[0].part!!) shouldBe true
        small.area.isOn(steps[1].part!!) shouldBe true
    }

    @Test
    fun `leaves out what has no text or lies outside the panel`() {
        val balloon = TextBlock(Panel(0.4f, 0.4f, 0.6f, 0.495f), lineHeight = 0.01f, rows = 5)
        val picture = TextBlock(Panel(0.1f, 0.1f, 0.2f, 0.2f), lineHeight = 0.01f, rows = 0)
        val steps = GuidedPage(listOf(large, bottom), listOf(picture, balloon), ratio = 0.65f).steps()

        steps.map { it.panel } shouldBe listOf(large, large, bottom)
        steps.first().part!!.bottom shouldBe large.bottom
    }

    @Test
    fun `doesn't go to what may be a part of the picture`() {
        val text = TextBlock(Panel(0.4f, 0.4f, 0.6f, 0.495f), lineHeight = 0.01f, rows = 5)
        val strokes = TextBlock(Panel(0.1f, 0.1f, 0.13f, 0.12f), lineHeight = 0.01f, rows = 2, isSure = false)

        GuidedPage(emptyList(), listOf(strokes), 1.3f).areas() shouldBe listOf(null)
        GuidedPage(emptyList(), listOf(strokes, text), 1.3f).steps().filter { it.part != null }.single().let {
            text.area.isOn(it.part!!) shouldBe true
        }
    }

    @Test
    fun `shows some of the picture around very little text`() {
        val word = Panel(0.5f, 0.3f, 0.52f, 0.32f)
        val part = page(text = listOf(word), ratio = 1.3f, rows = 2).steps().first().part!!

        word.isOn(part) shouldBe true
        (part.width >= 5 * word.width) shouldBe true
    }

    @Test
    fun `goes closer to a lone balloon`() {
        val steps = page(listOf(large, bottom), listOf(Panel(0.4f, 0.1f, 0.6f, 0.2f))).steps()

        steps.map { it.panel } shouldBe listOf(large, large, bottom)
        (steps.first().part!!.width < 0.6f) shouldBe true
    }

    @Test
    fun `shows panels all at once when their text can be read or isn't any larger up close`() {
        val block = Panel(0.05f, 0.05f, 0.3f, 0.15f)
        val panels = listOf(large, bottom)

        page(panels, listOf(block)).areas(viewWidth = 800f) shouldBe panels
        page(panels, listOf(block), lineHeight = 0.02f).areas() shouldBe panels
        page(panels, listOf(large)).areas() shouldBe panels
        page(panels, listOf(block)).areas(settings(moveThroughText = false)) shouldBe panels
    }

    @Test
    fun `shows few words up close only when they are tiny`() {
        val panels = listOf(large.copy(bottom = 0.4f), bottom)
        val text = listOf(Panel(0.05f, 0.05f, 0.3f, 0.15f))

        page(panels, text, rows = 1).areas() shouldBe panels
        page(panels, text, rows = 1, lineHeight = 0.007f).steps() shouldHaveSize 3
        page(panels, text, rows = 0, lineHeight = 0.007f).areas() shouldBe panels
    }

    @Test
    fun `moves through the text of a large panel with a lot of it, however large the view is`() {
        val text = listOf(Panel(0.05f, 0.05f, 0.3f, 0.15f), Panel(0.7f, 0.05f, 0.95f, 0.15f))
        val small = large.copy(bottom = 0.4f)

        page(listOf(large, bottom), text, lineHeight = 0.013f).steps() shouldHaveSize 4
        page(listOf(large, bottom), text).steps(viewWidth = 800f) shouldHaveSize 4
        page(listOf(large, bottom), text, lineHeight = 0.013f, rows = 3).steps() shouldHaveSize 2
        page(listOf(small, bottom), text, lineHeight = 0.013f).steps() shouldHaveSize 2
    }

    @Test
    fun `zooms in less on text than on small panels`() {
        val page = GuidedPage(panels, emptyList(), ratio = 0.65f, lettering = 0.01f)

        page.maxTextZoom(360f, 800f) shouldBe 1400f
        (page.maxTextZoom(800f, 1280f) < page.maxZoom(800f, 1280f)) shouldBe true
    }

    @Test
    fun `goes on from the same panel in a view of another size`() {
        val steps = listOf(GuidedStep(null)) + panels.map { GuidedStep(it) }

        steps.stepLike(GuidedStep(panels[1])) shouldBe 2
        steps.stepLike(GuidedStep(panels[1], part = panels[1].copy(right = panels[1].left + 0.1f))) shouldBe 2
        steps.stepLike(GuidedStep(null)) shouldBe 0
    }

    @Test
    fun `limits the zoom by the lettering, but always allows some`() {
        val page = GuidedPage(panels, emptyList(), ratio = 0.65f, lettering = 0.01f)

        page.maxZoom(360f, 800f) shouldBe 2000f
        (page.maxZoom(800f, 1280f) > 2200f) shouldBe true
        page.copy(lettering = 0.02f).maxZoom(360f, 800f) shouldBe 1000f
    }

    @Test
    fun `shows a page whole when its panels may be wrong`() {
        val doubtful = page(panels).copy(certainty = Certainty.DOUBTFUL)
        val unclear = page(panels).copy(certainty = Certainty.UNCLEAR)

        doubtful.areas() shouldBe listOf(null)
        doubtful.areas(settings(care = GuidedCare.BALANCED)) shouldBe panels
        unclear.areas(settings(care = GuidedCare.BALANCED)) shouldBe listOf(null)
        unclear.areas(settings(care = GuidedCare.EVERY_PANEL)) shouldBe panels
    }

    @Test
    fun `ends with the whole page when the panels leave something out`() {
        page(panels).copy(showAll = false).areas() shouldBe panels + null
    }

    @Test
    fun `starts from the panel at the point`() {
        val steps = listOf(GuidedStep(null)) + panels.map { GuidedStep(it) }

        steps.stepAt(0.2f, 0.2f) shouldBe 1
        steps.stepAt(0.7f, 0.2f) shouldBe 2
        steps.stepAt(0.5f, 0.57f) shouldBe 3
        listOf(GuidedStep(null)).stepAt(0.5f, 0.5f) shouldBe 0
    }

    @Test
    fun `starts from the first part`() {
        val part = Panel(0f, 0f, 0.5f, 1f)

        listOf(GuidedStep(null), GuidedStep(null, part)).stepAt(0.9f, 0.5f) shouldBe 1
        listOf(GuidedStep(inset), GuidedStep(bottom, part), GuidedStep(bottom)).stepAt(0.9f, 0.9f) shouldBe 1
    }

    private fun page(
        panels: List<Panel> = emptyList(),
        text: List<Panel> = emptyList(),
        ratio: Float = 0.65f,
        lineHeight: Float = 0.01f,
        rows: Int = 5,
    ) = GuidedPage(panels, text.map { TextBlock(it, lineHeight, rows) }, ratio)

    private fun GuidedPage.steps(settings: GuidedSettings = settings(), viewWidth: Float = 360f) =
        guidedSteps(settings, viewWidth, viewHeight = viewWidth * 2.2f)

    private fun GuidedPage.areas(settings: GuidedSettings = settings(), viewWidth: Float = 360f) =
        steps(settings, viewWidth).map { it.area }

    private fun settings(
        care: GuidedCare = GuidedCare.CAREFUL,
        wholePageFirst: Boolean = false,
        wholePageAfter: Boolean = false,
        moveThroughText: Boolean = true,
        panelBeforeText: Boolean = false,
        panelAfterText: Boolean = true,
    ) = GuidedSettings(
        isEnabled = true,
        care = care,
        spacePercent = 5,
        dimPercent = 75,
        dimColor = 0,
        centerPanels = true,
        moveThroughText = moveThroughText,
        panelBeforeText = panelBeforeText,
        panelAfterText = panelAfterText,
        wholePageFirst = wholePageFirst,
        wholePageAfter = wholePageAfter,
    )
}
