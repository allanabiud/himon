package eu.kanade.presentation.series.components

import app.himon.source.model.CreatorRole
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.series.model.Creator
import tachiyomi.i18n.MR

class SeriesCreatorsTest {

    @Test
    fun `names the first writer and penciller`() {
        getCreditLines(writers("A", "B", "C") + pencillers("D")) shouldBe listOf(
            CreditLine(MR.strings.creators_written_by, "A", others = 2),
            CreditLine(MR.strings.creators_drawn_by, "D", others = 0),
        )
    }

    @Test
    fun `someone who does both is named once`() {
        getCreditLines(writers("A") + pencillers("A")) shouldBe
            listOf(CreditLine(MR.strings.creators_written_and_drawn_by, "A", others = 0))
    }

    @Test
    fun `other roles can be seen without more writers or pencillers`() {
        val others = listOf(
            Creator("A", CreatorRole.INKER),
            Creator("C", CreatorRole.COLORIST),
            Creator("C", CreatorRole.LETTERER),
        )
        getCreditLines(writers("A") + pencillers("B") + others) shouldBe listOf(
            CreditLine(MR.strings.creators_written_by, "A", others = 0),
            CreditLine(MR.strings.creators_drawn_by, "B", others = 1),
        )
    }

    private fun writers(vararg names: String) = names.map { Creator(it, CreatorRole.WRITER) }

    private fun pencillers(vararg names: String) = names.map { Creator(it, CreatorRole.PENCILLER) }
}
