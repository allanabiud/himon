package eu.kanade.presentation.util

import tachiyomi.domain.chapter.model.Chapter
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

private val formatter = DecimalFormat(
    "#.###",
    DecimalFormatSymbols().apply { decimalSeparator = '.' },
)

fun formatChapterNumber(chapterNumber: Double): String {
    return formatter.format(chapterNumber)
}

/** As printed, or what was made out of the name. */
fun formatIssueNumber(chapter: Chapter): String =
    chapter.printedNumber ?: formatChapterNumber(chapter.chapterNumber)
