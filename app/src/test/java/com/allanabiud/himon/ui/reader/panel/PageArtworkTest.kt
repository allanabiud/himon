package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PageArtworkTest {

    private val top = Panel(0f, 0f, 1f, 0.5f)
    private val left = Panel(0f, 0.5f, 0.5f, 1f)

    @Test
    fun `tells whether panels leave out a large drawn part`() {
        val artwork = PageArtwork(20, 20) { column, row -> row < 10 || column < 10 }

        artwork.isShownBy(listOf(top), isSpread = false) shouldBe false
        artwork.isShownBy(listOf(top, left), isSpread = false) shouldBe true
    }
}
