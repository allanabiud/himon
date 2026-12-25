package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.DownloadProvider
import com.allanabiud.himon.data.issue.IssueSanitizer
import com.allanabiud.himon.domain.issue.interactor.ShouldUpdateDbIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueRemoteUpdate
import com.allanabiud.himon.domain.issue.model.NoIssuesException
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.issue.service.IssueRecognition
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetExcludedScanlators
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.toIssue
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.SourceIssue
import dev.zacsweers.metro.Inject
import java.lang.Long.max
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Inject
class SyncIssuesWithSource(
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
    private val issueRepository: IssueRepository,
    private val shouldUpdateDbIssue: ShouldUpdateDbIssue,
    private val updateSeries: UpdateSeries,
    private val getExcludedScanlators: GetExcludedScanlators,
    private val libraryPreferences: LibraryPreferences,
) {

    /**
     * Method to synchronize db issues with source ones
     *
     * @param sourceIssues the issues from the source, in reading order.
     * @param series the series the issues belong to.
     * @param source the source the series belongs to.
     * @return Newly added issues
     */
    suspend fun await(
        sourceIssues: List<SourceIssue>,
        series: Series,
        source: Source,
    ): List<Issue> {
        if (sourceIssues.isEmpty() && !source.isLocal()) {
            throw NoIssuesException()
        }

        val now = Clock.System.now()

        val remoteIssues = sourceIssues
            .distinctBy { it.key }
            // Kept from the most to the least recent
            .asReversed()
            .mapIndexed { i, issue ->
                issue.toIssue().copy(
                    name = with(IssueSanitizer) { issue.name.sanitize(series.title) },
                    seriesId = series.id,
                    sourceOrder = i.toLong(),
                )
            }

        val dbIssues = issueRepository.getIssueBySeriesId(series.id)
        val dbIssuesByUrl = dbIssues.associateBy { it.url }

        val newIssues = mutableListOf<Issue>()
        val updatedIssues = mutableListOf<IssueRemoteUpdate>()
        val remoteUrls = mutableSetOf<String>()

        // Used to not set upload date of older issues
        // to a higher value than newer issues
        var maxSeenUploadDate: Instant? = null

        // Recognize issue numbers, from the whole list since names alone don't always tell.
        val recognizedIssues = remoteIssues
            .zip(IssueRecognition.parseIssueNumbers(series.title, remoteIssues)) { issue, numbering ->
                issue.copy(issueNumber = numbering.issue?.let(IssueRecognition::toDouble) ?: -1.0)
            }

        for (issue in recognizedIssues) {
            if (!remoteUrls.add(issue.url)) continue

            val dbIssue = dbIssuesByUrl[issue.url]

            if (dbIssue == null) {
                val toAddIssue = if (issue.dateUpload == null) {
                    issue.copy(dateUpload = maxSeenUploadDate ?: now)
                } else {
                    maxSeenUploadDate = listOfNotNull(maxSeenUploadDate, issue.dateUpload).maxOrNull()
                    issue
                }
                newIssues.add(toAddIssue)
            } else {
                if (shouldUpdateDbIssue.await(dbIssue, issue)) {
                    val shouldRenameIssue = downloadProvider.isIssueDirNameChanged(dbIssue, issue) &&
                        downloadManager.isIssueDownloaded(
                            dbIssue.name,
                            dbIssue.scanlator,
                            dbIssue.url,
                            series.title,
                            series.source,
                        )

                    if (shouldRenameIssue) {
                        downloadManager.renameIssue(source, series, dbIssue, issue)
                    }

                    updatedIssues.add(
                        IssueRemoteUpdate(
                            id = dbIssue.id,
                            name = issue.name,
                            issueNumber = issue.issueNumber,
                            printedNumber = issue.printedNumber,
                            format = issue.format,
                            releaseDate = issue.releaseDate,
                            pageCount = issue.pageCount,
                            rating = issue.rating,
                            coverUrl = issue.coverUrl,
                            scanlator = issue.scanlator,
                            sourceOrder = issue.sourceOrder,
                            dateUpload = issue.dateUpload,
                            memo = issue.memo,
                        ),
                    )
                }
            }
        }

        val removedIssues = dbIssues.filterNot { it.url in remoteUrls }

        // The source no longer lists these, so their queued downloads could only fail
        removedIssues.mapNotNull { downloadManager.getQueuedDownloadOrNull(it.id) }
            .takeIf { it.isNotEmpty() }
            ?.let { downloadManager.cancelQueuedDownloads(it) }

        // Return if there's nothing to add, delete, or update to avoid unnecessary db transactions.
        if (newIssues.isEmpty() && removedIssues.isEmpty() && updatedIssues.isEmpty()) {
            return emptyList()
        }

        val changedOrDuplicateReadUrls = mutableSetOf<String>()

        val deletedIssueNumbers = mutableSetOf<Pair<IssueFormat, Double>>()
        val deletedReadIssueNumbers = mutableSetOf<Pair<IssueFormat, Double>>()
        val deletedBookmarkedIssueNumbers = mutableSetOf<Pair<IssueFormat, Double>>()

        val readIssueNumbers = dbIssues
            .asSequence()
            .filter { it.read && it.isRecognizedNumber }
            .map { it.duplicateKey }
            .toSet()

        removedIssues.forEach { issue ->
            if (issue.read) deletedReadIssueNumbers.add(issue.duplicateKey)
            if (issue.bookmark) deletedBookmarkedIssueNumbers.add(issue.duplicateKey)
            deletedIssueNumbers.add(issue.duplicateKey)
        }

        val deletedIssueNumberDateFetchMap = removedIssues.sortedByDescending { it.dateFetch }
            .associate { it.duplicateKey to it.dateFetch }

        val markDuplicateAsRead = libraryPreferences.markDuplicateReadIssueAsRead.get()
            .contains(LibraryPreferences.MARK_DUPLICATE_ISSUE_READ_NEW)

        // Date fetch is set in such a way that the upper ones will have bigger value than the lower ones
        var itemCount = newIssues.size
        val toAdd = newIssues.map { toAddItem ->
            var issue = toAddItem.copy(dateFetch = now + (itemCount--).milliseconds)

            if (issue.duplicateKey in readIssueNumbers && markDuplicateAsRead) {
                changedOrDuplicateReadUrls.add(issue.url)
                issue = issue.copy(read = true)
            }

            if (!issue.isRecognizedNumber || issue.duplicateKey !in deletedIssueNumbers) return@map issue

            issue = issue.copy(
                read = issue.duplicateKey in deletedReadIssueNumbers,
                bookmark = issue.duplicateKey in deletedBookmarkedIssueNumbers,
            )

            // Try to to use the fetch date of the original entry to not pollute 'Updates' tab
            deletedIssueNumberDateFetchMap[issue.duplicateKey]?.let {
                issue = issue.copy(dateFetch = it)
            }

            changedOrDuplicateReadUrls.add(issue.url)

            issue
        }

        val added = issueRepository.updateFromRemote(
            removedIds = removedIssues.map { it.id },
            added = toAdd,
            updated = updatedIssues,
        )

        val excludedScanlators = getExcludedScanlators.await(series.id).toHashSet()

        // Set this series as updated since issues were changed
        // Note that last_update actually represents last time the issue list changed at all
        updateSeries.awaitUpdateLastUpdate(series.id)

        return added.filterNot { it.url in changedOrDuplicateReadUrls || it.scanlator in excludedScanlators }
    }
}
