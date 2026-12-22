package tachiyomi.domain.issue.service

import tachiyomi.core.common.util.lang.compareToWithCollator
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series

fun getIssueSort(
    series: Series,
    sortDescending: Boolean = series.sortDescending(),
): (
    Issue,
    Issue,
) -> Int {
    return when (series.sorting) {
        Series.ISSUE_SORTING_SOURCE -> when (sortDescending) {
            true -> { c1, c2 -> c1.sourceOrder.compareTo(c2.sourceOrder) }
            false -> { c1, c2 -> c2.sourceOrder.compareTo(c1.sourceOrder) }
        }
        Series.ISSUE_SORTING_NUMBER -> when (sortDescending) {
            true -> { c1, c2 -> c2.issueNumber.compareTo(c1.issueNumber) }
            false -> { c1, c2 -> c1.issueNumber.compareTo(c2.issueNumber) }
        }
        Series.ISSUE_SORTING_UPLOAD_DATE -> when (sortDescending) {
            true -> { c1, c2 -> compareValues(c2.dateUpload, c1.dateUpload) }
            false -> { c1, c2 -> compareValues(c1.dateUpload, c2.dateUpload) }
        }
        Series.ISSUE_SORTING_ALPHABET -> when (sortDescending) {
            true -> { c1, c2 -> c2.name.compareToWithCollator(c1.name) }
            false -> { c1, c2 -> c1.name.compareToWithCollator(c2.name) }
        }
        else -> throw NotImplementedError("Invalid issue sorting method: ${series.sorting}")
    }
}
