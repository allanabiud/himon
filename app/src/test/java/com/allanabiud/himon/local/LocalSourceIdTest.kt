package com.allanabiud.himon.local

import com.allanabiud.himon.domain.series.model.Series
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LocalSourceIdTest {

    private fun isLocal(source: Long) = Series.create().copy(source = source).isLocal()

    @Test
    fun `series of the storage location and of added folders are local`() {
        isLocal(LocalSource.ID) shouldBe true
        isLocal(Long.MIN_VALUE + 5) shouldBe true
    }

    @Test
    fun `series of extensions and of no source aren't`() {
        isLocal(5) shouldBe false
        isLocal(Long.MAX_VALUE) shouldBe false
        isLocal(-1) shouldBe false
    }
}
