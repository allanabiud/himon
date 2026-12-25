package com.allanabiud.himon.domain.source.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LocalOrderTest {

    @Test
    fun `choosing the same again turns it around`() {
        LocalOrder.TITLE.choose(byDate = false) shouldBe LocalOrder.TITLE_DESCENDING
        LocalOrder.TITLE_DESCENDING.choose(byDate = false) shouldBe LocalOrder.TITLE
        LocalOrder.NEWEST.choose(byDate = true) shouldBe LocalOrder.OLDEST
    }

    @Test
    fun `dates start with the newest and titles with A`() {
        LocalOrder.TITLE_DESCENDING.choose(byDate = true) shouldBe LocalOrder.NEWEST
        LocalOrder.OLDEST.choose(byDate = false) shouldBe LocalOrder.TITLE
    }
}
