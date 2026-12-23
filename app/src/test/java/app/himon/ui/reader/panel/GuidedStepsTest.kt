package app.himon.ui.reader.panel

import app.himon.ui.reader.viewer.GuidedSettings
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GuidedStepsTest {

    private val large = Panel(0f, 0f, 1f, 0.5f)
    private val inset = Panel(0.6f, 0.1f, 0.9f, 0.3f)
    private val bottom = Panel(0f, 0.6f, 1f, 1f)
    private val panels = listOf(large, inset, bottom)

    @Test
    fun `shows only the panels by default`() {
        panels.guidedSteps(settings()) shouldBe panels
    }

    @Test
    fun `shows the whole page before and after its panels when asked`() {
        panels.guidedSteps(settings(wholePageFirst = true, wholePageAfter = true)) shouldBe
            listOf(null, large, inset, bottom, null)
    }

    @Test
    fun `shows a page without panels whole, once`() {
        emptyList<Panel>().guidedSteps(settings(wholePageFirst = true, wholePageAfter = true)) shouldBe listOf(null)
    }

    @Test
    fun `shows the whole page once instead of a panel nearly as large`() {
        val background = Panel(0f, 0.12f, 1f, 1f)

        listOf(inset, background).guidedSteps(settings(wholePageAfter = true)) shouldBe listOf(inset, null)
        listOf(background, inset).guidedSteps(settings(wholePageFirst = true)) shouldBe listOf(null, inset)
    }

    @Test
    fun `starts from the panel at the point`() {
        val steps = listOf(null) + panels

        steps.stepAt(0.2f, 0.2f) shouldBe 1
        steps.stepAt(0.7f, 0.2f) shouldBe 2
        steps.stepAt(0.5f, 0.57f) shouldBe 3
        listOf(null).stepAt(0.5f, 0.5f) shouldBe 0
    }

    private fun settings(wholePageFirst: Boolean = false, wholePageAfter: Boolean = false) = GuidedSettings(
        isEnabled = true,
        spacePercent = 5,
        dimPercent = 75,
        dimColor = 0,
        centerPanels = true,
        wholePageFirst = wholePageFirst,
        wholePageAfter = wholePageAfter,
    )
}
