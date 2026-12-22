package eu.kanade.tachiyomi.data.backup

import app.himon.source.model.CreatorRole
import eu.kanade.tachiyomi.data.backup.models.BackupChapter
import eu.kanade.tachiyomi.data.backup.models.BackupCreator
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.ReleaseDate
import tachiyomi.domain.manga.model.Creator

class BackupMangaTest {

    @Test
    fun `the author and artist of older backups become creators`() {
        val manga = BackupManga(source = 1, url = "series", author = "A, B", artist = "C").getMangaImpl()

        manga.creators shouldBe listOf(
            Creator("A", CreatorRole.WRITER),
            Creator("B", CreatorRole.WRITER),
            Creator("C", CreatorRole.PENCILLER),
        )
    }

    @Test
    fun `creators replace the author and artist kept for other apps`() {
        val manga = BackupManga(
            source = 1,
            url = "series",
            author = "A",
            artist = "B, C",
            creators = listOf(BackupCreator("B", "INKER"), BackupCreator("D", "A role of a newer version")),
        ).getMangaImpl()

        manga.creators shouldBe listOf(Creator("B", CreatorRole.INKER))
    }

    @Test
    fun `partial release dates are kept`() {
        BackupChapter(url = "issue", name = "Issue", releaseDate = "2020-05").toChapterImpl().releaseDate shouldBe
            ReleaseDate(2020, 5)
    }
}
