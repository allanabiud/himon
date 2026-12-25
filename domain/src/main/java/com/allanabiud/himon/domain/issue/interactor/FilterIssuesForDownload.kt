package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import dev.zacsweers.metro.Inject

/**
 * Interactor responsible for determining which issues of a series should be downloaded.
 *
 * @property getIssuesBySeriesId Interactor for retrieving issues by series ID.
 * @property downloadPreferences User preferences related to issue downloads.
 * @property getCategories Interactor for retrieving categories associated with a series.
 */
@Inject
class FilterIssuesForDownload(
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val downloadPreferences: DownloadPreferences,
    private val getCategories: GetCategories,
) {

    /**
     * Determines which issues of a series should be downloaded based on user preferences.
     *
     * @param series The series for which issues may be downloaded.
     * @param newIssues The list of new issues available for the series.
     * @return A list of issues that should be downloaded
     */
    suspend fun await(series: Series, newIssues: List<Issue>): List<Issue> {
        if (
            newIssues.isEmpty() ||
            !downloadPreferences.downloadNewIssues.get() ||
            !series.shouldDownloadNewIssues()
        ) {
            return emptyList()
        }

        if (!downloadPreferences.downloadNewUnreadIssuesOnly.get()) return newIssues

        val readIssueNumbers = getIssuesBySeriesId.await(series.id)
            .asSequence()
            .filter { it.read && it.isRecognizedNumber }
            .map { it.issueNumber }
            .toSet()

        return newIssues.filterNot { it.issueNumber in readIssueNumbers }
    }

    /**
     * Determines whether new issues should be downloaded for the series based on user preferences and the
     * categories to which the series belongs.
     *
     * @return `true` if issues of the series should be downloaded
     */
    private suspend fun Series.shouldDownloadNewIssues(): Boolean {
        if (!favorite) return false

        val categories = getCategories.await(id).map { it.id }.ifEmpty { listOf(DEFAULT_CATEGORY_ID) }
        val includedCategories = downloadPreferences.downloadNewIssueCategories.get().map { it.toLong() }
        val excludedCategories = downloadPreferences.downloadNewIssueCategoriesExclude.get().map { it.toLong() }

        return when {
            // Default Download from all categories
            includedCategories.isEmpty() && excludedCategories.isEmpty() -> true
            // In excluded category
            categories.any { it in excludedCategories } -> false
            // Included category not selected
            includedCategories.isEmpty() -> true
            // In included category
            else -> categories.any { it in includedCategories }
        }
    }

    companion object {
        private const val DEFAULT_CATEGORY_ID = 0L
    }
}
