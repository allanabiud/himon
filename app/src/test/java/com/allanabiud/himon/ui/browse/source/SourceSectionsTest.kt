package com.allanabiud.himon.ui.browse.source

import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.ui.browse.source.SourcesViewModel.Section
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SourceSectionsTest {

    private val local = Source(id = LocalSource.ID, lang = "other", name = "Local source", isStub = false)
    private val server = Source(id = 5, lang = "all", name = "Server", isStub = false)

    private fun sections(vararg sources: Source) = SourcesViewModel.State(items = sources.toList()).sections

    @Test
    fun `local sources come before remote ones`() {
        sections(server, local) shouldBe listOf(
            Section.LOCAL to listOf(local),
            Section.REMOTE to listOf(server),
        )
    }

    @Test
    fun `a pinned source is only in the pinned section`() {
        val pinned = local.copy(isPinned = true)
        sections(pinned, server) shouldBe listOf(
            Section.PINNED to listOf(pinned),
            Section.REMOTE to listOf(server),
        )
    }
}
