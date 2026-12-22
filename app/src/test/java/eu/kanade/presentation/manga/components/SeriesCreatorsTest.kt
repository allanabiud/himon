package eu.kanade.presentation.manga.components

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SeriesCreatorsTest {

    @Test
    fun `splits names and leaves out empty and repeated ones`() {
        "Scott Snyder, Nick Dragotta,, Scott Snyder ".toCreators() shouldBe listOf("Scott Snyder", "Nick Dragotta")
    }

    @Test
    fun `no text means no names`() {
        null.toCreators() shouldBe emptyList()
        " ".toCreators() shouldBe emptyList()
    }
}
