package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.Creator
import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.source.model.ReleaseDate
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import kotlin.time.Instant

/**
 * @param comics the details of the comics in the series, in reading order.
 */
internal fun SourceSeries.addMetadata(comics: List<ComicMetadata>) {
    val first = comics.first()
    description = first.synopsis
    publisher = comics.firstNotNullOfOrNull { it.publisher?.ifBlank { null } }
    startYear = first.volume?.toIntOrNull()?.takeIf { it in YEARS }
        ?: comics.mapNotNull { it.date?.toReleaseDate()?.year }.minOrNull()
    // Whoever made most of the series comes first
    creators = comics.flatMap { it.creators.distinct() }.mostFrequentFirst().map { Creator(it.first, it.second) }
    characters = comics.flatMap { it.characters.toNames() }.mostFrequentFirst()
    teams = comics.flatMap { it.teams.toNames() }.mostFrequentFirst()
    genres = comics.flatMap { it.genre.toNames() }.distinct()
    issueCount = comics.mapNotNull { it.count?.toIntOrNull() }.maxOrNull()
    readingDirection = when {
        first.fileType == FILE_TYPE_WEBCOMIC -> ReadingDirection.LONG_STRIP
        first.manga || first.fileType == FILE_TYPE_MANGA || first.fileType == FILE_TYPE_YONKOMA ->
            ReadingDirection.RIGHT_TO_LEFT
        else -> null
    }
}

private fun <T> List<T>.mostFrequentFirst(): List<T> =
    groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }

/** The details of a list, which has none of its own besides the name. */
internal fun SourceSeries.addListMetadata(comics: List<ComicMetadata>) {
    addMetadata(comics)
    description = null
    publisher = comics.mapNotNull { it.publisher?.ifBlank { null } }.distinct().singleOrNull()
    startYear = null
    issueCount = null
}

/** The count is of the series the comic is in. */
internal fun SourceSeries.addComicMetadata(comic: ComicMetadata) {
    addMetadata(listOf(comic))
    issueCount = null
}

/** Numbered by its place in the list, as the comics' own numbers belong to different series. */
internal fun Item.toListIssue(listPath: String, metadata: ComicMetadata, index: Int): SourceIssue =
    toIssue(listPath, metadata).apply {
        name = displayNameInList
        number = null
        sortNumber = index + 1.0
        format = IssueFormat.ISSUE
    }

/** What is known without asking for its metadata. */
internal fun Item.toIssue(folderPath: String): SourceIssue {
    val item = this
    return SourceIssue(comicPath(folderPath, item), displayName).apply {
        cover = coverPath(folderPath, item)
        number = item.number?.ifBlank { null }
        addedAt = added.takeIf { it > 0 }?.let { Instant.fromEpochSeconds(it) }
        pageCount = numPages.takeIf { it > 0 }
    }
}

internal fun Item.toIssue(folderPath: String, metadata: ComicMetadata): SourceIssue {
    return toIssue(folderPath).apply {
        format = metadata.format.toIssueFormat()
        releaseDate = metadata.date?.toReleaseDate()
        rating = metadata.rating.takeIf { it > 0 }
    }
}

private val ComicMetadata.creators: List<Pair<String, CreatorRole>>
    get() = listOf(
        writer to CreatorRole.WRITER,
        penciller to CreatorRole.PENCILLER,
        inker to CreatorRole.INKER,
        colorist to CreatorRole.COLORIST,
        letterer to CreatorRole.LETTERER,
        coverArtist to CreatorRole.COVER_ARTIST,
        editor to CreatorRole.EDITOR,
    ).flatMap { (names, role) -> names.toNames().map { it to role } }

/** The server has one name per line, and repeats those with several roles. */
internal fun String?.toNames(): List<String> =
    orEmpty().split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/** Dates are like `15/1/2020`, or only have a year. */
internal fun String.toReleaseDate(): ReleaseDate? {
    val parts = split('/').map { it.trim().toIntOrNull() }.reversed()
    val year = parts.first()?.takeIf { it in YEARS } ?: return null
    val month = parts.getOrNull(1)?.takeIf { it in 1..12 }
    val day = parts.getOrNull(2)?.takeIf { month != null && it in 1..31 }
    return ReleaseDate(year, month, day)
}

/** The server keeps the format as the comic's metadata has it, which can be anything. */
internal fun String?.toIssueFormat(): IssueFormat {
    val format = orEmpty().lowercase().filter { it.isLetter() }
    return when {
        "annual" in format -> IssueFormat.ANNUAL
        COLLECTIONS.any { it in format } -> IssueFormat.COLLECTION
        SPECIALS.any { it in format } -> IssueFormat.SPECIAL
        else -> IssueFormat.ISSUE
    }
}

private val YEARS = 1800..2200
private val COLLECTIONS =
    listOf("paperback", "tpb", "hardcover", "omnibus", "graphicnovel", "collection", "compendium", "absolute", "deluxe")
private val SPECIALS = listOf("special", "oneshot", "preview", "giantsize", "kingsize")

private const val FILE_TYPE_MANGA = 1
private const val FILE_TYPE_WEBCOMIC = 3
private const val FILE_TYPE_YONKOMA = 4
