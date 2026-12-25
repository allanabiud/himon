package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.ui.reader.viewer.pager.pagesToLookAhead
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.jupiter.api.Test

class PagesToLookAheadTest {

    private val pages = (0..9).toList()

    @Test
    fun `moving forward looks at the next pages and the one before`() {
        pages.pagesToLookAhead(5, forward = true) shouldContainExactly listOf(6, 4, 7, 8)
    }

    @Test
    fun `moving back looks at the earlier pages and the one after`() {
        pages.pagesToLookAhead(5, forward = false) shouldContainExactly listOf(4, 6, 3, 2)
    }

    @Test
    fun `stays inside the issue`() {
        pages.pagesToLookAhead(0, forward = false) shouldContainExactly listOf(1)
        pages.pagesToLookAhead(9, forward = true) shouldContainExactly listOf(8)
    }
}
