package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.source.model.SeriesStatus
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import com.allanabiud.himon.source.model.Creator as SourceCreator
import com.allanabiud.himon.source.model.ReleaseDate as SourceReleaseDate

class SourceConversionsTest {

    @Test
    fun `a series keeps its details in the library`() {
        val series = SourceSeries("series/1", "Saga").apply {
            cover = "cover/1"
            publisher = "Image Comics"
            startYear = 2012
            creators = listOf(SourceCreator("Brian K. Vaughan", CreatorRole.WRITER))
            characters = listOf("Alana", "Marko")
            teams = listOf("The Freelancers")
            genres = listOf("Sci-Fi")
            status = SeriesStatus.ON_HIATUS
            issueCount = 108
            readingDirection = ReadingDirection.LEFT_TO_RIGHT
            extra = mapOf("library" to "2")
        }

        val restored = series.toSeries(sourceId = 1).toSourceSeries()

        restored.key shouldBe "series/1"
        restored.title shouldBe "Saga"
        restored.cover shouldBe "cover/1"
        restored.publisher shouldBe "Image Comics"
        restored.startYear shouldBe 2012
        restored.creators.map { it.name to it.role } shouldBe listOf("Brian K. Vaughan" to CreatorRole.WRITER)
        restored.characters shouldBe listOf("Alana", "Marko")
        restored.teams shouldBe listOf("The Freelancers")
        restored.genres shouldBe listOf("Sci-Fi")
        restored.status shouldBe SeriesStatus.ON_HIATUS
        restored.issueCount shouldBe 108
        restored.readingDirection shouldBe ReadingDirection.LEFT_TO_RIGHT
        restored.extra shouldBe mapOf("library" to "2")
    }

    @Test
    fun `an issue keeps its details in the library`() {
        val issue = SourceIssue("issue/1", "Annual 1").apply {
            number = "Annual 1"
            sortNumber = 12.5
            format = IssueFormat.ANNUAL
            releaseDate = SourceReleaseDate(2020, 5)
            pageCount = 40
            rating = 4
            extra = mapOf("hash" to "abc")
        }

        val restored = issue.toIssue().toSourceIssue()

        restored.key shouldBe "issue/1"
        restored.number shouldBe "Annual 1"
        restored.sortNumber shouldBe 12.5
        restored.format shouldBe IssueFormat.ANNUAL
        restored.releaseDate!!.run { Triple(year, month, day) } shouldBe Triple(2020, 5, null)
        restored.pageCount shouldBe 40
        restored.rating shouldBe 4
        restored.extra shouldBe mapOf("hash" to "abc")
    }

    @ParameterizedTest
    @CsvSource("1, 1.0", "#7, 7.0", "½, 0.5", "10½, 10.5", "2.1, 2.1", "Annual 2, -1.0", "-1, -1.0")
    fun `issues are sorted by their printed number`(number: String, expected: Double) {
        SourceIssue("issue", "").also { it.number = number }.toIssue().issueNumber shouldBe expected
    }
}
