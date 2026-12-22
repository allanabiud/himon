package eu.kanade.domain.manga.model

import app.himon.source.model.CreatorRole
import app.himon.source.model.IssueFormat
import app.himon.source.model.ReadingDirection
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.metadata.comicinfo.ComicInfo
import tachiyomi.core.metadata.comicinfo.ComicInfoPublishingStatus
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ReleaseDate
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.names
import tachiyomi.domain.source.model.toSourceSeries

// TODO: move these into the domain model
val Manga.readingMode: Long
    get() = viewerFlags and ReadingMode.MASK.toLong()

val Manga.readerOrientation: Long
    get() = viewerFlags and ReaderOrientation.MASK.toLong()

fun Manga.downloadedFilter(downloadedOnly: Boolean): TriState {
    if (downloadedOnly) return TriState.ENABLED_IS
    return when (downloadedFilterRaw) {
        Manga.CHAPTER_SHOW_DOWNLOADED -> TriState.ENABLED_IS
        Manga.CHAPTER_SHOW_NOT_DOWNLOADED -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
}

fun Manga.chaptersFiltered(downloadedOnly: Boolean): Boolean {
    return unreadFilter != TriState.DISABLED ||
        downloadedFilter(downloadedOnly) != TriState.DISABLED ||
        bookmarkedFilter != TriState.DISABLED
}

fun Manga.hasCustomCover(coverCache: CoverCache): Boolean {
    return coverCache.hasCustomCover(id)
}

/**
 * Creates a ComicInfo instance based on the manga and chapter metadata.
 */
fun getComicInfo(
    manga: Manga,
    chapter: Chapter,
    urls: List<String>,
    categories: List<String>?,
    sourceName: String,
): ComicInfo {
    val date = chapter.releaseDate ?: chapter.dateUpload?.toLocalDateTime(TimeZone.currentSystemDefault())?.date
        ?.let { ReleaseDate(it.year, it.month.number, it.day) }

    fun <T> creators(role: CreatorRole, element: (String) -> T): T? =
        manga.creators.names(role).takeIf { it.isNotEmpty() }?.let { element(it.joinToString()) }

    return ComicInfo(
        title = ComicInfo.Title(chapter.name),
        series = ComicInfo.Series(manga.title),
        number = chapter.printedNumber?.let { ComicInfo.Number(it) }
            ?: chapter.chapterNumber.takeIf { it >= 0 }?.let {
                if ((it.rem(1) == 0.0)) {
                    ComicInfo.Number(it.toInt().toString())
                } else {
                    ComicInfo.Number(it.toString())
                }
            },
        count = manga.issueCount?.let { ComicInfo.Count(it) },
        volume = manga.startYear?.let { ComicInfo.Volume(it) },
        web = urls.takeIf { it.isNotEmpty() }?.let { ComicInfo.Web(it.joinToString(" ")) },
        summary = manga.description?.let { ComicInfo.Summary(it) },
        writer = creators(CreatorRole.WRITER) { ComicInfo.Writer(it) },
        penciller = creators(CreatorRole.PENCILLER) { ComicInfo.Penciller(it) },
        inker = creators(CreatorRole.INKER) { ComicInfo.Inker(it) },
        colorist = creators(CreatorRole.COLORIST) { ComicInfo.Colorist(it) },
        letterer = creators(CreatorRole.LETTERER) { ComicInfo.Letterer(it) },
        coverArtist = creators(CreatorRole.COVER_ARTIST) { ComicInfo.CoverArtist(it) },
        editor = creators(CreatorRole.EDITOR) { ComicInfo.Editor(it) },
        translator = chapter.scanlator?.let { ComicInfo.Translator(it) },
        publisher = manga.publisher?.let { ComicInfo.Publisher(it) },
        genre = manga.genre?.let { ComicInfo.Genre(it.joinToString()) },
        format = when (chapter.format) {
            IssueFormat.ISSUE -> null
            IssueFormat.ANNUAL -> ComicInfo.Format("Annual")
            IssueFormat.SPECIAL -> ComicInfo.Format("Special")
            IssueFormat.COLLECTION -> ComicInfo.Format("Trade Paperback")
        },
        manga = ComicInfo.Manga("YesAndRightToLeft").takeIf {
            manga.readingDirection == ReadingDirection.RIGHT_TO_LEFT
        },
        publishingStatus = ComicInfo.PublishingStatusTachiyomi(
            ComicInfoPublishingStatus.toComicInfoValue(manga.toSourceSeries().status),
        ),
        categories = categories?.let { ComicInfo.CategoriesTachiyomi(it.joinToString()) },
        source = ComicInfo.SourceMihon(sourceName),
        year = date?.let { ComicInfo.Year(it.year) },
        month = date?.month?.let { ComicInfo.Month(it) },
        day = date?.day?.let { ComicInfo.Day(it) },
    )
}
