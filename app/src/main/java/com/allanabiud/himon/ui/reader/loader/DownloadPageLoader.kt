package com.allanabiud.himon.ui.reader.loader

import android.content.Context
import android.net.Uri
import com.allanabiud.himon.core.archive.archiveReader
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.DownloadProvider
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.hippo.unifile.UniFile

/**
 * Loader used to load an issue from the downloaded issues.
 */
internal class DownloadPageLoader(
    private val context: Context,
    private val issue: ReaderIssue,
    private val series: Series,
    private val source: Source,
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
) : PageLoader() {

    private var archivePageLoader: ArchivePageLoader? = null

    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> {
        val dbIssue = issue.issue
        val issuePath = downloadProvider.findIssueDir(
            dbIssue.name,
            dbIssue.scanlator,
            dbIssue.url,
            series.title,
            source,
        )
        return if (issuePath?.isFile == true) {
            getPagesFromArchive(issuePath)
        } else {
            getPagesFromDirectory()
        }
    }

    override fun recycle() {
        super.recycle()
        archivePageLoader?.recycle()
    }

    private suspend fun getPagesFromArchive(file: UniFile): List<ReaderPage> {
        val loader = ArchivePageLoader(file.archiveReader(context)).also { archivePageLoader = it }
        return loader.getPages()
    }

    private suspend fun getPagesFromDirectory(): List<ReaderPage> {
        val pages = downloadManager.buildPageList(source, series, issue.issue)
        return pages.map { page ->
            ReaderPage(page.index) {
                context.contentResolver.openInputStream(page.uri ?: Uri.EMPTY)!!
            }.apply {
                status = Page.State.Ready
            }
        }
    }

    override suspend fun loadPage(page: ReaderPage) {
        archivePageLoader?.loadPage(page)
    }
}
