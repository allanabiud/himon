package com.allanabiud.himon.local

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NumberedNameTest {

    @Test
    fun `the first added folder is the second local source`() {
        numberedName("Local source", emptyList()) shouldBe "Local source 2"
    }

    @Test
    fun `numbers go on after those in use`() {
        numberedName("Local source", listOf("Local source 3", "Local source 2")) shouldBe "Local source 4"
    }

    @Test
    fun `numbers of removed and renamed folders are used again`() {
        numberedName("Local source", listOf("Manga", "Local source 3")) shouldBe "Local source 2"
    }
}
