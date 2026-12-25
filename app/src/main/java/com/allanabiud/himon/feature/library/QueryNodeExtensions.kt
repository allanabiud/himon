package com.allanabiud.himon.feature.library

import com.allanabiud.himon.domain.library.model.search.AndNode
import com.allanabiud.himon.domain.library.model.search.ComparisonField
import com.allanabiud.himon.domain.library.model.search.ComparisonQueryNode
import com.allanabiud.himon.domain.library.model.search.EmptyQueryNode
import com.allanabiud.himon.domain.library.model.search.FieldQueryNode
import com.allanabiud.himon.domain.library.model.search.GeneralQueryNode
import com.allanabiud.himon.domain.library.model.search.NotNode
import com.allanabiud.himon.domain.library.model.search.OrNode
import com.allanabiud.himon.domain.library.model.search.QueryNode
import com.allanabiud.himon.domain.library.model.search.SeriesField
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.ui.library.LibraryItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

fun QueryNode.matches(item: LibraryItem): Boolean {
    return when (this) {
        is AndNode -> children.all { it.matches(item) }
        is OrNode -> children.any { it.matches(item) }
        is NotNode -> !child.matches(item)
        is EmptyQueryNode -> true
        is GeneralQueryNode -> matches(item)
        is FieldQueryNode -> matches(item)
        is ComparisonQueryNode -> matches(item)
    }
}

private fun GeneralQueryNode.matches(item: LibraryItem): Boolean {
    val series = item.librarySeries.series

    // Use when so each added field has to be handled explicitly
    val match = SeriesField.entries.any { field ->
        if (field.fieldOnly) return@any false

        when (field) {
            SeriesField.TITLE -> series.title.contains(value, ignoreCase = true)
            SeriesField.AUTHOR -> series.author?.contains(value, ignoreCase = true) ?: false
            SeriesField.ARTIST -> series.artist?.contains(value, ignoreCase = true) ?: false
            SeriesField.CHARACTER -> series.appearances.any { it.contains(value, ignoreCase = true) }
            SeriesField.DESCRIPTION -> series.description?.contains(value, ignoreCase = true) ?: false
            SeriesField.GENRE -> series.genre?.any { it.contains(value, ignoreCase = true) } ?: false
            SeriesField.SOURCE -> {
                item.sourceName.contains(value, ignoreCase = true) ||
                    (value.equals("local", ignoreCase = true) && series.isLocal())
            }
            SeriesField.NOTES -> series.notes.contains(value, ignoreCase = true)

            // field-only queries; unreachable; added here to make `when` exhaustive
            SeriesField.LANGUAGE, SeriesField.SOURCE_ID -> error("How did we get here?")
        }
    }
    return if (negated) !match else match
}

private fun FieldQueryNode.matches(item: LibraryItem): Boolean {
    val series = item.librarySeries.series

    val match = when (field) {
        SeriesField.GENRE -> {
            if (value.isEmpty()) {
                series.genre.isNullOrEmpty()
            } else {
                series.genre?.any { it.contains(value, ignoreCase = true) } ?: false
            }
        }

        SeriesField.CHARACTER -> {
            if (value.isEmpty()) {
                series.appearances.isEmpty()
            } else {
                series.appearances.any { it.contains(value, ignoreCase = true) }
            }
        }

        SeriesField.SOURCE -> {
            if (value.isEmpty()) {
                item.sourceName.isEmpty()
            } else {
                item.sourceName.contains(value, ignoreCase = true) ||
                    (value.equals("local", ignoreCase = true) && series.isLocal())
            }
        }

        SeriesField.SOURCE_ID -> {
            value.toLongOrNull()?.let { it == series.source } ?: false
        }

        else -> {
            val text = when (field) {
                SeriesField.TITLE -> series.title
                SeriesField.AUTHOR -> series.author
                SeriesField.ARTIST -> series.artist
                SeriesField.DESCRIPTION -> series.description
                SeriesField.NOTES -> series.notes
                SeriesField.LANGUAGE -> item.sourceLanguage

                // unreachable; added here to make `when` exhaustive
                SeriesField.GENRE, SeriesField.CHARACTER, SeriesField.SOURCE, SeriesField.SOURCE_ID ->
                    error("How did we get here?")
            }

            if (value.isEmpty()) {
                text.isNullOrEmpty()
            } else {
                text?.contains(value, ignoreCase = true) ?: false
            }
        }
    }

    return if (negated) !match else match
}

private fun ComparisonQueryNode.matches(item: LibraryItem): Boolean {
    val series = item.librarySeries.series

    fun compareDates(date: Instant, value: String): Boolean? {
        val inputDate = runCatching { LocalDate.parse(value) }.getOrNull() ?: return null
        val seriesDate = date.toLocalDateTime(TimeZone.currentSystemDefault()).date
        return queryComparator.apply(seriesDate, inputDate)
    }

    val match = when (field) {
        ComparisonField.ID -> value.toLongOrNull()?.let { queryComparator.apply(series.id, it) }

        ComparisonField.DATE_ADDED -> series.favoriteAt?.let { compareDates(it, value) }

        ComparisonField.UNREAD -> {
            value.toLongOrNull()?.let {
                queryComparator.apply(item.unreadCount, it)
            }
        }

        ComparisonField.READ -> {
            value.toLongOrNull()?.let {
                queryComparator.apply(item.librarySeries.readCount, it)
            }
        }

        ComparisonField.TOTAL -> {
            value.toLongOrNull()?.let {
                queryComparator.apply(item.librarySeries.totalIssues, it)
            }
        }
    } ?: false

    return if (negated) !match else match
}

private val Series.appearances: List<String>
    get() = characters + teams
