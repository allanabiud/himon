package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.series.model.Creator
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesStatus
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.allanabiud.himon.source.model.Creator as SourceCreator
import com.allanabiud.himon.source.model.ReleaseDate as SourceReleaseDate
import com.allanabiud.himon.source.model.SeriesStatus as SourceSeriesStatus

fun SourceSeries.toSeries(sourceId: Long): Series = Series.create().copy(
    source = sourceId,
    url = key,
    title = title,
    thumbnailUrl = cover,
    description = description,
    publisher = publisher,
    startYear = startYear,
    creators = creators.map { Creator(it.name, it.role) },
    characters = characters,
    teams = teams,
    genre = genres,
    status = status.toSeriesStatus(),
    issueCount = issueCount,
    readingDirection = readingDirection,
    memo = extra.toJsonObject(),
)

fun Series.toSourceSeries(): SourceSeries = SourceSeries(url, title).also {
    it.cover = thumbnailUrl
    it.description = description
    it.publisher = publisher
    it.startYear = startYear
    it.creators = creators.map { creator -> SourceCreator(creator.name, creator.role) }
    it.characters = characters
    it.teams = teams
    it.genres = genre.orEmpty()
    it.status = when (status) {
        SeriesStatus.ONGOING -> SourceSeriesStatus.ONGOING
        SeriesStatus.COMPLETED, SeriesStatus.PUBLISHING_FINISHED -> SourceSeriesStatus.FINISHED
        SeriesStatus.CANCELLED -> SourceSeriesStatus.CANCELLED
        SeriesStatus.ON_HIATUS -> SourceSeriesStatus.ON_HIATUS
        else -> SourceSeriesStatus.UNKNOWN
    }
    it.issueCount = issueCount
    it.readingDirection = readingDirection
    it.extra = memo.toStringMap()
}

fun SourceSeriesStatus.toSeriesStatus(): Long = when (this) {
    SourceSeriesStatus.UNKNOWN -> SeriesStatus.UNKNOWN
    SourceSeriesStatus.ONGOING -> SeriesStatus.ONGOING
    SourceSeriesStatus.FINISHED -> SeriesStatus.COMPLETED
    SourceSeriesStatus.CANCELLED -> SeriesStatus.CANCELLED
    SourceSeriesStatus.ON_HIATUS -> SeriesStatus.ON_HIATUS
}

fun SourceIssue.toIssue(): Issue = Issue.create().copy(
    url = key,
    name = name,
    coverUrl = cover,
    printedNumber = number?.trim()?.ifEmpty { null },
    issueNumber = sortNumber ?: number?.toSortNumber() ?: -1.0,
    format = format,
    releaseDate = releaseDate?.let { ReleaseDate(it.year, it.month, it.day) },
    dateUpload = addedAt,
    pageCount = pageCount,
    rating = rating?.coerceIn(1, 5) ?: 0,
    scanlator = releaseGroup?.trim()?.ifEmpty { null },
    memo = extra.toJsonObject(),
)

fun Issue.toSourceIssue(): SourceIssue = SourceIssue(url, name).also {
    it.cover = coverUrl
    it.number = printedNumber
    it.sortNumber = issueNumber.takeIf { isRecognizedNumber }
    it.format = format
    it.releaseDate = releaseDate?.let { date -> SourceReleaseDate(date.year, date.month, date.day) }
    it.addedAt = dateUpload
    it.pageCount = pageCount
    it.rating = rating.takeIf { rating -> rating > 0 }
    it.releaseGroup = scanlator
    it.extra = memo.toStringMap()
}

private val fractions = mapOf('\u00BC' to 0.25, '\u00BD' to 0.5, '\u00BE' to 0.75)

private fun String.toSortNumber(): Double? {
    val number = trim().removePrefix("#")
    val fraction = number.lastOrNull()?.let(fractions::get) ?: return number.toDoubleOrNull()?.takeIf { it >= 0 }
    val whole = number.dropLast(1)
    return if (whole.isEmpty()) fraction else whole.toIntOrNull()?.let { it + fraction }
}

private fun Map<String, String>.toJsonObject() = JsonObject(mapValues { JsonPrimitive(it.value) })

private fun JsonObject.toStringMap(): Map<String, String> = buildMap {
    this@toStringMap.forEach { (key, value) -> (value as? JsonPrimitive)?.contentOrNull?.let { put(key, it) } }
}
