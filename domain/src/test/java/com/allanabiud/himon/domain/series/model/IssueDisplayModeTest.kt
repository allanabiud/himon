package com.allanabiud.himon.domain.series.model

import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class IssueDisplayModeTest {

    @Test
    fun `every display mode is kept without changing other flags`() {
        val otherFlags = Series.ISSUE_LAYOUT_MASK.inv()

        LibraryDisplayMode.values.forEach { mode ->
            val series = Series.create().copy(issueFlags = otherFlags or Series.issueLayoutOf(mode))

            series.issueDisplayMode shouldBe mode
            series.displayMode shouldBe Series.ISSUE_DISPLAY_NUMBER
        }
    }
}
