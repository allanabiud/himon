package com.allanabiud.himon.ui.reader.setting

import com.allanabiud.himon.source.model.ReadingDirection
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReadingModeTest {

    @Test
    fun `the source's direction only changes a default that doesn't suit it`() {
        ReadingMode.LEFT_TO_RIGHT.adaptTo(ReadingDirection.RIGHT_TO_LEFT) shouldBe ReadingMode.RIGHT_TO_LEFT
        ReadingMode.RIGHT_TO_LEFT.adaptTo(ReadingDirection.LEFT_TO_RIGHT) shouldBe ReadingMode.LEFT_TO_RIGHT
        ReadingMode.VERTICAL.adaptTo(ReadingDirection.LEFT_TO_RIGHT) shouldBe ReadingMode.VERTICAL
        ReadingMode.LEFT_TO_RIGHT.adaptTo(ReadingDirection.LONG_STRIP) shouldBe ReadingMode.WEBTOON
        ReadingMode.CONTINUOUS_VERTICAL.adaptTo(ReadingDirection.LONG_STRIP) shouldBe ReadingMode.CONTINUOUS_VERTICAL
        ReadingMode.VERTICAL.adaptTo(null) shouldBe ReadingMode.VERTICAL
    }
}
