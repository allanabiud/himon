package com.allanabiud.himon.core.metadata.comicinfo

import com.allanabiud.himon.source.model.Creator
import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.source.model.ReleaseDate
import com.allanabiud.himon.source.model.SeriesStatus
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

const val COMIC_INFO_FILE = "ComicInfo.xml"

/**
 * The creators, without the ones a metadata file repeats in the same role.
 */
fun ComicInfo.getCreators(): List<Creator> = buildList {
    addNames(writer?.value, CreatorRole.WRITER)
    addNames(penciller?.value, CreatorRole.PENCILLER)
    addNames(inker?.value, CreatorRole.INKER)
    addNames(colorist?.value, CreatorRole.COLORIST)
    addNames(letterer?.value, CreatorRole.LETTERER)
    addNames(coverArtist?.value, CreatorRole.COVER_ARTIST)
    addNames(editor?.value, CreatorRole.EDITOR)
    addNames(translator?.value, CreatorRole.TRANSLATOR)
}

private fun MutableList<Creator>.addNames(names: String?, role: CreatorRole) {
    names.orEmpty().toNames().mapTo(this) { Creator(it, role) }
}

private fun String.toNames(): List<String> = split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

fun SourceSeries.copyFromComicInfo(comicInfo: ComicInfo) {
    comicInfo.series?.let { title = it.value }
    comicInfo.summary?.let { description = it.value }
    comicInfo.publisher?.let { publisher = it.value.trim().ifEmpty { null } }
    comicInfo.count?.let { issueCount = it.value.takeIf { count -> count > 0 } }
    // The volume is the year the series started, unless it just counts them
    comicInfo.volume?.let { startYear = it.value.takeIf { volume -> volume in 1900..2100 } }
    comicInfo.manga?.let {
        readingDirection = ReadingDirection.RIGHT_TO_LEFT.takeIf { _ -> it.value == "YesAndRightToLeft" }
    }
    comicInfo.getCreators().takeIf { it.isNotEmpty() }?.let { creators = it }
    comicInfo.characters?.let { characters = it.value.toNames() }
    comicInfo.teams?.let { teams = it.value.toNames() }

    listOfNotNull(
        comicInfo.genre?.value,
        comicInfo.tags?.value,
        comicInfo.categories?.value,
    )
        .flatMap { it.split(',') }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .takeIf { it.isNotEmpty() }
        ?.let { genres = it }

    status = ComicInfoPublishingStatus.toSeriesStatus(comicInfo.publishingStatus?.value)
}

fun SourceIssue.copyFromComicInfo(comicInfo: ComicInfo) {
    comicInfo.title?.let { name = it.value }
    comicInfo.number?.let { number = it.value }
    comicInfo.translator?.let { releaseGroup = it.value }
    comicInfo.pageCount?.let { pageCount = it.value.takeIf { count -> count > 0 } }
    format = comicInfo.format?.value.toIssueFormat()

    releaseDate = comicInfo.year?.value?.takeIf { it > 0 }?.let { year ->
        val month = comicInfo.month?.value?.takeIf { it in 1..12 }
        ReleaseDate(year, month, comicInfo.day?.value?.takeIf { month != null && it in 1..31 })
    }
}

/** Recognizes what comic taggers write as the format. */
fun String?.toIssueFormat(): IssueFormat {
    val format = orEmpty().lowercase()
    return when {
        "annual" in format -> IssueFormat.ANNUAL
        collectionFormats.any { it in format } -> IssueFormat.COLLECTION
        specialFormats.any { it in format } -> IssueFormat.SPECIAL
        else -> IssueFormat.ISSUE
    }
}

private val collectionFormats = listOf(
    "trade paper",
    "tpb",
    "hardcover",
    "hard cover",
    "hard-cover",
    "omnibus",
    "graphic novel",
    "box set",
    "compendium",
)
private val specialFormats = listOf("special", "one-shot", "one shot", "oneshot", "preview", "fcbd")

// https://anansi-project.github.io/docs/comicinfo/schemas/v2.0
@Suppress("UNUSED")
@Serializable
@XmlSerialName("ComicInfo", "", "")
data class ComicInfo(
    val title: Title? = null,
    val series: Series? = null,
    val number: Number? = null,
    val count: Count? = null,
    val volume: Volume? = null,
    val summary: Summary? = null,
    val writer: Writer? = null,
    val penciller: Penciller? = null,
    val inker: Inker? = null,
    val colorist: Colorist? = null,
    val letterer: Letterer? = null,
    val coverArtist: CoverArtist? = null,
    val editor: Editor? = null,
    val translator: Translator? = null,
    val publisher: Publisher? = null,
    val genre: Genre? = null,
    val tags: Tags? = null,
    val characters: Characters? = null,
    val teams: Teams? = null,
    val web: Web? = null,
    val pageCount: PageCount? = null,
    val format: Format? = null,
    val manga: Manga? = null,
    val year: Year? = null,
    val month: Month? = null,
    val day: Day? = null,
    val publishingStatus: PublishingStatus? = null,
    val categories: Categories? = null,
    val source: Source? = null,
) {
    @XmlElement(false)
    @XmlSerialName("xmlns:xsd", "", "")
    val xmlSchema: String = "http://www.w3.org/2001/XMLSchema"

    @XmlElement(false)
    @XmlSerialName("xmlns:xsi", "", "")
    val xmlSchemaInstance: String = "http://www.w3.org/2001/XMLSchema-instance"

    @Serializable
    @XmlSerialName("Title", "", "")
    data class Title(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Series", "", "")
    data class Series(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Number", "", "")
    data class Number(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Count", "", "")
    data class Count(@XmlValue(true) val value: Int = -1)

    @Serializable
    @XmlSerialName("Volume", "", "")
    data class Volume(@XmlValue(true) val value: Int = -1)

    @Serializable
    @XmlSerialName("Summary", "", "")
    data class Summary(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Writer", "", "")
    data class Writer(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Penciller", "", "")
    data class Penciller(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Inker", "", "")
    data class Inker(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Colorist", "", "")
    data class Colorist(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Letterer", "", "")
    data class Letterer(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("CoverArtist", "", "")
    data class CoverArtist(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Editor", "", "")
    data class Editor(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Translator", "", "")
    data class Translator(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Publisher", "", "")
    data class Publisher(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Genre", "", "")
    data class Genre(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Characters", "", "")
    data class Characters(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Teams", "", "")
    data class Teams(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Tags", "", "")
    data class Tags(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Web", "", "")
    data class Web(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("PageCount", "", "")
    data class PageCount(@XmlValue(true) val value: Int = -1)

    @Serializable
    @XmlSerialName("Format", "", "")
    data class Format(@XmlValue(true) val value: String = "")

    /** `Yes`, `YesAndRightToLeft`, `No` or `Unknown`. */
    @Serializable
    @XmlSerialName("Manga", "", "")
    data class Manga(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Year", "", "")
    data class Year(@XmlValue(true) val value: Int = -1)

    @Serializable
    @XmlSerialName("Month", "", "")
    data class Month(@XmlValue(true) val value: Int = -1)

    @Serializable
    @XmlSerialName("Day", "", "")
    data class Day(@XmlValue(true) val value: Int = -1)

    // The spec has no good fields for these. The names are the ones other apps read and write.
    @Serializable
    @XmlSerialName("PublishingStatusTachiyomi", "http://www.w3.org/2001/XMLSchema", "ty")
    data class PublishingStatus(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("Categories", "http://www.w3.org/2001/XMLSchema", "ty")
    data class Categories(@XmlValue(true) val value: String = "")

    @Serializable
    @XmlSerialName("SourceMihon", "http://www.w3.org/2001/XMLSchema", "mh")
    data class Source(@XmlValue(true) val value: String = "")
}

enum class ComicInfoPublishingStatus(
    val comicInfoValue: String,
    val seriesStatus: SeriesStatus,
) {
    ONGOING("Ongoing", SeriesStatus.ONGOING),
    COMPLETED("Completed", SeriesStatus.FINISHED),
    PUBLISHING_FINISHED("Publishing finished", SeriesStatus.FINISHED),
    CANCELLED("Cancelled", SeriesStatus.CANCELLED),
    ON_HIATUS("On hiatus", SeriesStatus.ON_HIATUS),
    UNKNOWN("Unknown", SeriesStatus.UNKNOWN),
    ;

    companion object {
        fun toComicInfoValue(status: SeriesStatus): String = entries.first { it.seriesStatus == status }.comicInfoValue

        fun toSeriesStatus(value: String?): SeriesStatus =
            entries.find { it.comicInfoValue == value }?.seriesStatus ?: SeriesStatus.UNKNOWN
    }
}
