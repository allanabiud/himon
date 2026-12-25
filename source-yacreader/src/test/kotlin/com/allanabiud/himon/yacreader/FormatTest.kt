package com.allanabiud.himon.yacreader

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class FormatTest {

    @Test
    fun `issues are named after their number and title`() {
        comic(number = "1", title = "The Zoo").displayName shouldBe "#1 - The Zoo"
        comic(number = "1").displayName shouldBe "#1"
        comic(title = "The Zoo").displayName shouldBe "The Zoo"
        comic().displayName shouldBe "Batman #001 (2025)"
    }

    private fun comic(number: String? = null, title: String? = null) =
        Item(type = "comic", id = "1", fileName = "Batman #001 (2025).cbz", number = number, title = title)
}
