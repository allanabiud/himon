package tachiyomi.domain.source.model

import app.himon.source.model.SeriesStatus
import app.himon.source.model.SourceIssue
import app.himon.source.model.SourceSeries
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ReleaseDate
import tachiyomi.domain.manga.model.Creator
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaStatus
import app.himon.source.model.Creator as SourceCreator
import app.himon.source.model.ReleaseDate as SourceReleaseDate

fun SourceSeries.toManga(sourceId: Long): Manga = Manga.create().copy(
    source = sourceId,
    url = key,
    title = title,
    thumbnailUrl = cover,
    description = description,
    publisher = publisher,
    startYear = startYear,
    creators = creators.map { Creator(it.name, it.role) },
    genre = genres,
    status = status.toMangaStatus(),
    issueCount = issueCount,
    readingDirection = readingDirection,
    memo = extra.toJsonObject(),
)

fun Manga.toSourceSeries(): SourceSeries = SourceSeries(url, title).also {
    it.cover = thumbnailUrl
    it.description = description
    it.publisher = publisher
    it.startYear = startYear
    it.creators = creators.map { creator -> SourceCreator(creator.name, creator.role) }
    it.genres = genre.orEmpty()
    it.status = when (status) {
        MangaStatus.ONGOING -> SeriesStatus.ONGOING
        MangaStatus.COMPLETED, MangaStatus.PUBLISHING_FINISHED -> SeriesStatus.FINISHED
        MangaStatus.CANCELLED -> SeriesStatus.CANCELLED
        MangaStatus.ON_HIATUS -> SeriesStatus.ON_HIATUS
        else -> SeriesStatus.UNKNOWN
    }
    it.issueCount = issueCount
    it.readingDirection = readingDirection
    it.extra = memo.toStringMap()
}

fun SeriesStatus.toMangaStatus(): Long = when (this) {
    SeriesStatus.UNKNOWN -> MangaStatus.UNKNOWN
    SeriesStatus.ONGOING -> MangaStatus.ONGOING
    SeriesStatus.FINISHED -> MangaStatus.COMPLETED
    SeriesStatus.CANCELLED -> MangaStatus.CANCELLED
    SeriesStatus.ON_HIATUS -> MangaStatus.ON_HIATUS
}

fun SourceIssue.toChapter(): Chapter = Chapter.create().copy(
    url = key,
    name = name,
    coverUrl = cover,
    printedNumber = number?.trim()?.ifEmpty { null },
    chapterNumber = sortNumber ?: number?.toSortNumber() ?: -1.0,
    format = format,
    releaseDate = releaseDate?.let { ReleaseDate(it.year, it.month, it.day) },
    dateUpload = addedAt,
    pageCount = pageCount,
    scanlator = releaseGroup?.trim()?.ifEmpty { null },
    memo = extra.toJsonObject(),
)

fun Chapter.toSourceIssue(): SourceIssue = SourceIssue(url, name).also {
    it.cover = coverUrl
    it.number = printedNumber
    it.sortNumber = chapterNumber.takeIf { isRecognizedNumber }
    it.format = format
    it.releaseDate = releaseDate?.let { date -> SourceReleaseDate(date.year, date.month, date.day) }
    it.addedAt = dateUpload
    it.pageCount = pageCount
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
