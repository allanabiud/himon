package com.allanabiud.himon.ui.reader.viewer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ZoomPathTest {

    private val view = Size(100f, 100f)
    private val page = Size(200f, 200f)

    private val topLeft = Offset(50f, 50f)
    private val topRight = Offset(150f, 50f)
    private val bottomLeft = Offset(50f, 150f)
    private val bottomRight = Offset(150f, 150f)

    private fun ZoomPath.walk(from: Offset, forward: Boolean = true) =
        generateSequence(from) { move(it, view, page, forward) }.toList()

    @Test
    fun `each path goes through the whole page in its order`() {
        ZoomPath.ACROSS_FROM_LEFT.walk(topLeft) shouldBe listOf(topLeft, topRight, bottomLeft, bottomRight)
        ZoomPath.DOWN_FROM_LEFT.walk(topLeft) shouldBe listOf(topLeft, bottomLeft, topRight, bottomRight)
        ZoomPath.ACROSS_FROM_RIGHT.walk(topRight) shouldBe listOf(topRight, topLeft, bottomRight, bottomLeft)
        ZoomPath.DOWN_FROM_RIGHT.walk(topRight) shouldBe listOf(topRight, bottomRight, topLeft, bottomLeft)
    }

    @Test
    fun `going back takes the same path the other way`() {
        ZoomPath.ACROSS_FROM_LEFT.walk(bottomRight, forward = false) shouldBe
            listOf(bottomRight, bottomLeft, topRight, topLeft)
    }

    @Test
    fun `no part of the page is skipped`() {
        val centers = generateSequence(topLeft) {
            ZoomPath.ACROSS_FROM_LEFT.move(it, view, Size(250f, 80f), forward = true)
        }.toList()
        centers.map { it.x } shouldBe listOf(50f, 125f, 200f)
    }

    @Test
    fun `a page that fits is turned at once`() {
        ZoomPath.ACROSS_FROM_LEFT.move(topLeft, view, Size(101f, 90f), forward = true).shouldBeNull()
        ZoomPath.ACROSS_FROM_LEFT.move(topLeft, view, Size(101f, 90f), forward = false).shouldBeNull()
    }
}
