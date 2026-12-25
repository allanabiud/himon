package com.allanabiud.himon.data.backup

import com.allanabiud.himon.data.backup.models.BackupCreator
import com.allanabiud.himon.data.backup.models.BackupIssue
import com.allanabiud.himon.data.backup.models.BackupSeries
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.series.model.Creator
import com.allanabiud.himon.source.model.CreatorRole
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BackupSeriesTest {

    @Test
    fun `the author and artist of older backups become creators`() {
        val series = BackupSeries(source = 1, url = "series", author = "A, B", artist = "C").getSeriesImpl()

        series.creators shouldBe listOf(
            Creator("A", CreatorRole.WRITER),
            Creator("B", CreatorRole.WRITER),
            Creator("C", CreatorRole.PENCILLER),
        )
    }

    @Test
    fun `creators replace the author and artist kept for other apps`() {
        val series = BackupSeries(
            source = 1,
            url = "series",
            author = "A",
            artist = "B, C",
            creators = listOf(BackupCreator("B", "INKER"), BackupCreator("D", "A role of a newer version")),
        ).getSeriesImpl()

        series.creators shouldBe listOf(Creator("B", CreatorRole.INKER))
    }

    @Test
    fun `partial release dates are kept`() {
        BackupIssue(url = "issue", name = "Issue", releaseDate = "2020-05").toIssueImpl().releaseDate shouldBe
            ReleaseDate(2020, 5)
    }
}
