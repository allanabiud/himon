package app.himon.presentation.series.components

import app.himon.domain.series.model.Creator
import app.himon.source.model.CreatorRole
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SeriesCreatorsTest {

    @Test
    fun `names up to three people for each credit`() {
        getCreditLines(writers("A", "B", "C", "D") + pencillers("E", "F")) shouldBe listOf(
            CreditLine(Credit.WRITTEN, listOf("A", "B", "C")),
            CreditLine(Credit.DRAWN, listOf("E", "F")),
        )
    }

    @Test
    fun `people who do both are named once`() {
        getCreditLines(writers("A", "B") + pencillers("A", "B")) shouldBe
            listOf(CreditLine(Credit.WRITTEN_AND_DRAWN, listOf("A", "B")))
    }

    @Test
    fun `inkers stand in for unknown pencillers`() {
        getCreditLines(writers("A") + Creator("B", CreatorRole.INKER)) shouldBe listOf(
            CreditLine(Credit.WRITTEN, listOf("A")),
            CreditLine(Credit.DRAWN, listOf("B")),
        )
    }

    private fun writers(vararg names: String) = names.map { Creator(it, CreatorRole.WRITER) }

    private fun pencillers(vararg names: String) = names.map { Creator(it, CreatorRole.PENCILLER) }
}
