package tachiyomi.source.local.metadata

import app.himon.source.model.Creator
import app.himon.source.model.CreatorRole
import app.himon.source.model.ReleaseDate
import app.himon.source.model.SourceIssue
import app.himon.source.model.SourceSeries
import mihon.core.archive.EpubReader

/**
 * Fills series and issue metadata using this epub file's metadata.
 */
fun EpubReader.fillMetadata(series: SourceSeries, issue: SourceIssue) {
    val ref = getPackageHref()
    val doc = getPackageDocument(ref)

    val title = doc.getElementsByTag("dc:title").first()
    val publisher = doc.getElementsByTag("dc:publisher").first()
    val creators = doc.getElementsByTag("dc:creator")
    val description = doc.getElementsByTag("dc:description").first()
    val date = doc.getElementsByTag("dc:date").first()

    if (creators.isNotEmpty()) {
        series.creators = creators.map { Creator(it.text(), CreatorRole.WRITER) }.distinctBy { it.name }
    }
    description?.text()?.let { series.description = it }
    publisher?.text()?.let { series.publisher = it }

    title?.text()?.let { issue.name = it }

    // Starts with a year, and may leave out everything after any part
    date?.text()?.let(dateRegex::find)?.let { match ->
        val (year, month, day) = match.destructured
        issue.releaseDate = ReleaseDate(year.toInt(), month.toIntOrNull(), day.toIntOrNull())
    }
}

private val dateRegex = Regex("""^(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?""")
