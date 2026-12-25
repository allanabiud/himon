package com.allanabiud.himon.ui.reader.panel

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PageArtworkTest {

    private val top = Panel(0f, 0f, 1f, 0.5f)
    private val left = Panel(0f, 0.5f, 0.5f, 1f)

    @Test
    fun `adds a panel that wasn't found`() {
        val artwork = PageArtwork(20, 20) { _, _ -> true }

        artwork.addLeftOut(listOf(top, left), isSpread = false) shouldBe
            listOf(top, left, Panel(0.5f, 0.5f, 1f, 1f))
    }

    @Test
    fun `leaves blank parts out`() {
        val artwork = PageArtwork(20, 20) { column, row -> row < 10 || column < 10 }

        artwork.addLeftOut(listOf(top, left), isSpread = false) shouldBe listOf(top, left)
    }

    @Test
    fun `leaves out a large part that isn't a panel`() {
        val artwork = PageArtwork(20, 20) { _, _ -> true }

        artwork.addLeftOut(listOf(top, left), isSpread = false) { false } shouldBe listOf(top, left)
    }

    @Test
    fun `tells whether panels leave out a large drawn part`() {
        val artwork = PageArtwork(20, 20) { column, row -> row < 10 || column < 10 }

        artwork.isShownBy(listOf(top), isSpread = false) shouldBe false
        artwork.isShownBy(listOf(top, left), isSpread = false) shouldBe true
    }

    @Test
    fun `leaves thin strips out`() {
        val artwork = PageArtwork(100, 100) { column, row -> row < 50 || column < 53 }

        artwork.addLeftOut(listOf(top, left), isSpread = false) shouldBe listOf(top, left)
    }

    @Test
    fun `widens the closest panel to a small part`() {
        val artwork = PageArtwork(100, 100) { column, row -> row < 50 || column < 57 }

        artwork.addLeftOut(listOf(top, left), isSpread = false) shouldBe listOf(top, left.copy(right = 0.57f))
    }
}
