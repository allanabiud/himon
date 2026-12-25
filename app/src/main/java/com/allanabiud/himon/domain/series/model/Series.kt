package com.allanabiud.himon.domain.series.model

import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.metadata.comicinfo.ComicInfo
import com.allanabiud.himon.core.metadata.comicinfo.ComicInfoPublishingStatus
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.names
import com.allanabiud.himon.domain.source.model.toSourceSeries
import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.ui.reader.setting.ReaderOrientation
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

// TODO: move these into the domain model
val Series.readingMode: Long
    get() = viewerFlags and ReadingMode.MASK.toLong()

val Series.readerOrientation: Long
    get() = viewerFlags and ReaderOrientation.MASK.toLong()

fun Series.downloadedFilter(downloadedOnly: Boolean): TriState {
    if (downloadedOnly) return TriState.ENABLED_IS
    return when (downloadedFilterRaw) {
        Series.ISSUE_SHOW_DOWNLOADED -> TriState.ENABLED_IS
        Series.ISSUE_SHOW_NOT_DOWNLOADED -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
}

fun Series.issuesFiltered(downloadedOnly: Boolean): Boolean {
    return unreadFilter != TriState.DISABLED ||
        downloadedFilter(downloadedOnly) != TriState.DISABLED ||
        bookmarkedFilter != TriState.DISABLED
}

fun Series.hasCustomCover(coverCache: CoverCache): Boolean {
    return coverCache.hasCustomCover(id)
}

/**
 * Creates a ComicInfo instance based on the series and issue metadata.
 */
fun getComicInfo(
    series: Series,
    issue: Issue,
    urls: List<String>,
    categories: List<String>?,
    sourceName: String,
): ComicInfo {
    val date = issue.releaseDate ?: issue.dateUpload?.toLocalDateTime(TimeZone.currentSystemDefault())?.date
        ?.let { ReleaseDate(it.year, it.month.number, it.day) }

    fun <T> creators(role: CreatorRole, element: (String) -> T): T? =
        series.creators.names(role).takeIf { it.isNotEmpty() }?.let { element(it.joinToString()) }

    return ComicInfo(
        title = ComicInfo.Title(issue.name),
        series = ComicInfo.Series(series.title),
        number = issue.printedNumber?.let { ComicInfo.Number(it) }
            ?: issue.issueNumber.takeIf { it >= 0 }?.let {
                if ((it.rem(1) == 0.0)) {
                    ComicInfo.Number(it.toInt().toString())
                } else {
                    ComicInfo.Number(it.toString())
                }
            },
        count = series.issueCount?.let { ComicInfo.Count(it) },
        volume = series.startYear?.let { ComicInfo.Volume(it) },
        web = urls.takeIf { it.isNotEmpty() }?.let { ComicInfo.Web(it.joinToString(" ")) },
        summary = series.description?.let { ComicInfo.Summary(it) },
        writer = creators(CreatorRole.WRITER) { ComicInfo.Writer(it) },
        penciller = creators(CreatorRole.PENCILLER) { ComicInfo.Penciller(it) },
        inker = creators(CreatorRole.INKER) { ComicInfo.Inker(it) },
        colorist = creators(CreatorRole.COLORIST) { ComicInfo.Colorist(it) },
        letterer = creators(CreatorRole.LETTERER) { ComicInfo.Letterer(it) },
        coverArtist = creators(CreatorRole.COVER_ARTIST) { ComicInfo.CoverArtist(it) },
        editor = creators(CreatorRole.EDITOR) { ComicInfo.Editor(it) },
        translator = issue.scanlator?.let { ComicInfo.Translator(it) },
        publisher = series.publisher?.let { ComicInfo.Publisher(it) },
        genre = series.genre?.let { ComicInfo.Genre(it.joinToString()) },
        characters = series.characters.takeIf { it.isNotEmpty() }?.let { ComicInfo.Characters(it.joinToString()) },
        teams = series.teams.takeIf { it.isNotEmpty() }?.let { ComicInfo.Teams(it.joinToString()) },
        format = when (issue.format) {
            IssueFormat.ISSUE -> null
            IssueFormat.ANNUAL -> ComicInfo.Format("Annual")
            IssueFormat.SPECIAL -> ComicInfo.Format("Special")
            IssueFormat.COLLECTION -> ComicInfo.Format("Trade Paperback")
        },
        manga = ComicInfo.Manga("YesAndRightToLeft").takeIf {
            series.readingDirection == ReadingDirection.RIGHT_TO_LEFT
        },
        publishingStatus = ComicInfo.PublishingStatus(
            ComicInfoPublishingStatus.toComicInfoValue(series.toSourceSeries().status),
        ),
        categories = categories?.let { ComicInfo.Categories(it.joinToString()) },
        source = ComicInfo.Source(sourceName),
        year = date?.let { ComicInfo.Year(it.year) },
        month = date?.month?.let { ComicInfo.Month(it) },
        day = date?.day?.let { ComicInfo.Day(it) },
    )
}
