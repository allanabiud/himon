package com.allanabiud.himon.ui.library

import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.Series
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class IssuesToContinueTest {

    private val default = Category(id = Category.UNCATEGORIZED_ID, name = "", order = 0, flags = 0)
    private val comics = Category(id = 1, name = "Comics", order = 1, flags = 0)
    private val manga = Category(id = 2, name = "Manga", order = 2, flags = 0)

    private val inComics = unfinished(id = 10)
    private val inBoth = unfinished(id = 11)
    private val uncategorized = unfinished(id = 12)
    private val outsideLibrary = unfinished(id = 13, favorite = false)

    private val state = LibraryViewModel.State(
        unfinishedIssues = listOf(inComics, inBoth, uncategorized, outsideLibrary),
        libraryData = LibraryViewModel.LibraryData(
            favorites = listOf(
                item(inComics.series, comics),
                item(inBoth.series, comics, manga),
                item(uncategorized.series, default),
            ),
        ),
    )

    @Test
    fun `a category has the issues of its own series`() {
        state.getIssuesToContinue(comics) shouldBe listOf(inComics, inBoth)
        state.getIssuesToContinue(manga) shouldBe listOf(inBoth)
    }

    @Test
    fun `issues of series outside the library are in the default category`() {
        state.getIssuesToContinue(default) shouldBe listOf(uncategorized, outsideLibrary)
    }

    @Test
    fun `search results and filtered series have none`() {
        state.copy(searchQuery = "a").getIssuesToContinue(comics) shouldBe emptyList()
        state.copy(hasActiveFilters = true).getIssuesToContinue(comics) shouldBe emptyList()
    }

    private fun unfinished(id: Long, favorite: Boolean = true) = UnfinishedIssue(
        series = Series.create().copy(id = id, favoriteAt = Instant.fromEpochSeconds(0).takeIf { favorite }),
        issue = Issue.create().copy(id = id, seriesId = id, lastPageRead = 3),
    )

    private fun item(series: Series, vararg categories: Category) = LibraryItem(
        librarySeries = LibrarySeries(
            series = series,
            categories = categories.map { it.id },
            totalIssues = 1,
            readCount = 0,
            bookmarkCount = 0,
            latestUpload = null,
            issueFetchedAt = null,
            lastRead = null,
        ),
        downloadCount = 0,
        unreadCount = 1,
        isLocal = false,
        sourceName = "",
        sourceLanguage = "",
        badges = LibraryItem.Badges(downloadCount = 0, unreadCount = 0, source = null, sourceLanguage = ""),
    )
}
