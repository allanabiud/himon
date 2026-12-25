package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.source.model.SourceSeries
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MetadataTest {

    @Test
    fun `names are listed once`() {
        "Daniel Warren Johnson\nDaniel Warren Johnson\nRus Wooton".toNames() shouldBe
            listOf("Daniel Warren Johnson", "Rus Wooton")
        "\n".toNames() shouldBe emptyList()
        null.toNames() shouldBe emptyList()
    }

    @Test
    fun `dates can be partial`() {
        date("15/1/2020") shouldBe Triple(2020, 1, 15)
        date("0/5/2020") shouldBe Triple(2020, 5, null)
        date("2020") shouldBe Triple(2020, null, null)
        date("") shouldBe null
        date("1/1/0") shouldBe null
    }

    @Test
    fun `formats are recognized however they are written`() {
        listOf("Trade Paperback", "Trade Paper Back", "TPB", "Hardcover", "Omnibus").forEach {
            it.toIssueFormat() shouldBe IssueFormat.COLLECTION
        }
        "Annual".toIssueFormat() shouldBe IssueFormat.ANNUAL
        "One-Shot".toIssueFormat() shouldBe IssueFormat.SPECIAL
        null.toIssueFormat() shouldBe IssueFormat.ISSUE
    }

    @Test
    fun `whoever appears the most comes first`() {
        val series = SourceSeries("/library/1/folder/2", "Absolute Batman")
        series.addMetadata(
            listOf(
                ComicMetadata(20, characters = "Alfred Pennyworth\nBatman", teams = "Court of Owls"),
                ComicMetadata(20, characters = "Batman\nJoker"),
            ),
        )

        series.characters shouldBe listOf("Batman", "Alfred Pennyworth", "Joker")
        series.teams shouldBe listOf("Court of Owls")
    }

    @Test
    fun `a series gathers the details of its comics`() {
        val series = SourceSeries("/library/1/folder/2", "Saga")
        series.addMetadata(
            listOf(
                ComicMetadata(20, writer = "Guest\nVaughan", publisher = "Image", date = "1/3/2012", count = "54"),
                ComicMetadata(20, writer = "Vaughan", penciller = "Staples", date = "1/4/2012", count = "108"),
            ),
        )

        series.creators.map { it.name to it.role } shouldBe listOf(
            "Vaughan" to CreatorRole.WRITER,
            "Guest" to CreatorRole.WRITER,
            "Staples" to CreatorRole.PENCILLER,
        )
        series.publisher shouldBe "Image"
        series.startYear shouldBe 2012
        series.issueCount shouldBe 108
        series.readingDirection shouldBe null
    }

    @Test
    fun `manga opens from right to left`() {
        val series = SourceSeries("/library/1/folder/2", "Akira")
        series.addMetadata(listOf(ComicMetadata(20, manga = true)))
        series.readingDirection shouldBe ReadingDirection.RIGHT_TO_LEFT
    }

    private fun date(text: String) = text.toReleaseDate()?.run { Triple(year, month, day) }
}
