package app.himon.ui.reader.loader

import android.content.Context
import app.himon.core.archive.archiveReader
import app.himon.core.archive.epubReader
import app.himon.core.common.i18n.stringResource
import app.himon.core.common.storage.extension
import app.himon.core.common.util.system.logcat
import app.himon.data.cache.IssueCache
import app.himon.data.download.DownloadManager
import app.himon.data.download.DownloadProvider
import app.himon.domain.series.model.Series
import app.himon.domain.source.model.StubSource
import app.himon.domain.source.model.visualName
import app.himon.i18n.MR
import app.himon.local.LocalSource
import app.himon.local.io.Format
import app.himon.source.Source
import app.himon.ui.reader.model.ReaderIssue
import com.hippo.unifile.UniFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loader used to retrieve the [PageLoader] for a given issue.
 */
class IssueLoader(
    private val context: Context,
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
    private val issueCache: IssueCache,
    private val appScope: CoroutineScope,
    private val canLoadAhead: () -> Boolean,
    private val series: Series,
    private val source: Source,
    private val openedFile: UniFile? = null,
) {

    /**
     * Assigns the issue's page loader and loads the its pages. Returns immediately if the issue
     * is already loaded.
     */
    suspend fun loadIssue(issue: ReaderIssue) {
        if (issueIsReady(issue)) {
            return
        }

        issue.state = ReaderIssue.State.Loading
        withContext(Dispatchers.IO) {
            logcat { "Loading pages for ${issue.issue.name}" }
            try {
                val loader = getPageLoader(issue)
                issue.pageLoader = loader

                val pages = loader.getPages()
                    .onEach { it.issue = issue }

                if (pages.isEmpty()) {
                    throw Exception(context.stringResource(MR.strings.page_list_empty_error))
                }

                // If the issue is partially read, set the starting page to the last the user read
                // otherwise use the requested page.
                if (!issue.issue.read) {
                    issue.requestedPage = issue.issue.lastPageRead
                }

                issue.state = ReaderIssue.State.Loaded(pages)
            } catch (e: Throwable) {
                issue.state = ReaderIssue.State.Error(e)
                throw e
            }
        }
    }

    /**
     * Checks [issue] to be loaded based on present pages and loader in addition to state.
     */
    private fun issueIsReady(issue: ReaderIssue): Boolean {
        return issue.state is ReaderIssue.State.Loaded && issue.pageLoader != null
    }

    /**
     * Returns the page loader to use for this [issue].
     */
    private suspend fun getPageLoader(issue: ReaderIssue): PageLoader {
        if (openedFile != null) {
            return if (openedFile.extension.equals("epub", ignoreCase = true) || openedFile.type == EPUB_TYPE) {
                EpubPageLoader(openedFile.epubReader(context))
            } else {
                ArchivePageLoader(openedFile.archiveReader(context))
            }
        }

        val dbIssue = issue.issue
        val isDownloaded = downloadManager.isIssueDownloadedOnDisk(
            dbIssue.name,
            dbIssue.scanlator,
            dbIssue.url,
            series.title,
            source,
        )
        return when {
            isDownloaded -> DownloadPageLoader(
                context,
                issue,
                series,
                source,
                downloadManager,
                downloadProvider,
            )
            source is LocalSource -> source.getFormat(issue.issue.url).let { format ->
                when (format) {
                    is Format.Directory -> DirectoryPageLoader(format.file)
                    is Format.Archive -> ArchivePageLoader(format.file.archiveReader(context))
                    is Format.Epub -> EpubPageLoader(format.file.epubReader(context))
                }
            }
            source is StubSource -> error(context.stringResource(MR.strings.source_not_installed, source.visualName))
            else -> HttpPageLoader(issue, source, issueCache, appScope, canLoadAhead)
        }
    }
}

private const val EPUB_TYPE = "application/epub+zip"
