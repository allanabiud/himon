package com.allanabiud.himon.data.coil

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import ca.mpreg.imagedecoder.ImageDecoder
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.allanabiud.himon.core.archive.archiveReader
import com.allanabiud.himon.core.archive.epubReader
import com.allanabiud.himon.data.cache.IssueCache
import com.allanabiud.himon.data.download.DownloadProvider
import com.allanabiud.himon.data.source.isOnline
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.source.model.toSourceIssue
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.local.io.Format
import com.allanabiud.himon.network.awaitSuccess
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.reader.loader.ArchivePageLoader
import com.allanabiud.himon.ui.reader.loader.DirectoryPageLoader
import com.allanabiud.himon.ui.reader.loader.EpubPageLoader
import com.allanabiud.himon.ui.reader.loader.PageLoader
import com.allanabiud.himon.util.system.activeNetworkState
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.Buffer
import okio.FileSystem
import java.io.InputStream

/**
 * The cover of an issue, which is its first page.
 */
data class IssueThumbnail(
    val issue: Issue,
    val seriesTitle: String,
    val sourceId: Long,
)

class IssueThumbnailKeyer : Keyer<IssueThumbnail> {
    // The date changes with a local issue's file
    override fun key(data: IssueThumbnail, options: Options): String =
        "issue;${data.issue.seriesId};${data.issue.url};${data.issue.dateUpload}"
}

/**
 * Shrinks an issue's first page to a thumbnail and keeps only that in Coil's [DiskCache], as full pages would soon
 * push everything else out of it.
 */
class IssueThumbnailFetcher(
    private val data: IssueThumbnail,
    private val options: Options,
    private val diskCacheKey: String,
    private val diskCache: DiskCache?,
    private val sourceManager: SourceManager,
    private val downloadProvider: DownloadProvider,
    private val issueCache: IssueCache,
    private val libraryPreferences: LibraryPreferences,
) : Fetcher {

    private val context: Context
        get() = options.context

    override suspend fun fetch(): FetchResult {
        diskCache?.openSnapshot(diskCacheKey)?.let { snapshot ->
            return SourceFetchResult(
                source = ImageSource(
                    file = snapshot.data,
                    fileSystem = FileSystem.SYSTEM,
                    diskCacheKey = diskCacheKey,
                    closeable = snapshot,
                ),
                mimeType = MIME_TYPE,
                dataSource = DataSource.DISK,
            )
        }

        val source = sourceManager.getOrStub(data.sourceId)
        val loader = getLocalPageLoader(source)
        val thumbnail = when {
            loader != null -> try {
                createThumbnail(loader.getPages().first().stream!!())
            } finally {
                loader.recycle()
            }
            source.isOnline() && !canLoadOnline() -> error("Not connected to Wi-Fi")
            source.isOnline() -> onlineRequests.withPermit { createThumbnail(openOnlinePage(source)) }
            else -> error("No pages available")
        }
        writeToDiskCache(thumbnail)

        return SourceFetchResult(
            source = ImageSource(source = thumbnail, fileSystem = FileSystem.SYSTEM),
            mimeType = MIME_TYPE,
            dataSource = if (loader != null) DataSource.DISK else DataSource.NETWORK,
        )
    }

    private fun canLoadOnline(): Boolean =
        !libraryPreferences.loadIssueCoversOnlyOverWifi.get() || context.activeNetworkState().isWifi

    private suspend fun getLocalPageLoader(source: Source): PageLoader? {
        val issue = data.issue
        if (source is LocalSource) {
            return when (val format = source.getFormat(issue.url)) {
                is Format.Directory -> DirectoryPageLoader(format.file)
                is Format.Archive -> ArchivePageLoader(format.file.archiveReader(context))
                is Format.Epub -> EpubPageLoader(format.file.epubReader(context))
            }
        }

        val download = downloadProvider
            .findIssueDir(issue.name, issue.scanlator, issue.url, data.seriesTitle, source)
            ?: return null
        return if (download.isFile) {
            ArchivePageLoader(download.archiveReader(context))
        } else {
            DirectoryPageLoader(download)
        }
    }

    // Goes through the reader's cache, so opening the issue afterwards doesn't download the page again
    private suspend fun openOnlinePage(source: Source): InputStream {
        val issue = data.issue
        issue.coverUrl?.let {
            return source.client.newCall(source.imageRequest(it)).awaitSuccess().body.byteStream()
        }

        val imageUrls = issueCache.getPageList(issue)
            ?: source.getPages(issue.toSourceIssue()).map {
                it.imageUrl
            }.also { issueCache.putPageList(issue, it) }
        val imageUrl = imageUrls.first()
        val file = issueCache.getImageFile(imageUrl)
            ?: issueCache.putImage(imageUrl, source.client.newCall(source.imageRequest(imageUrl)).awaitSuccess())
        return file.inputStream()
    }

    private fun createThumbnail(page: InputStream): Buffer {
        val bitmap = page.use {
            ImageDecoder.open(it).use { decoder ->
                // Only the top of a long strip, which would otherwise be shrunk to nothing or fill the memory
                val height = minOf(decoder.height, decoder.width * MAX_HEIGHT_RATIO)
                val region = Rect(0, 0, decoder.width, height).takeIf { height < decoder.height }
                decoder.decodeToBitmap(region, (decoder.width / THUMBNAIL_WIDTH).coerceAtLeast(1))
            }
        }
        return Buffer().also {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it.outputStream())
            bitmap.recycle()
        }
    }

    private fun writeToDiskCache(thumbnail: Buffer) {
        val editor = diskCache?.openEditor(diskCacheKey) ?: return
        try {
            diskCache.fileSystem.write(editor.data) { writeAll(thumbnail.copy()) }
            editor.commit()
        } catch (e: Exception) {
            editor.abort()
            throw e
        }
    }

    class Factory(
        private val sourceManager: SourceManager,
        private val downloadProviderLazy: Lazy<DownloadProvider>,
        private val issueCacheLazy: Lazy<IssueCache>,
        private val libraryPreferences: LibraryPreferences,
    ) : Fetcher.Factory<IssueThumbnail> {

        override fun create(data: IssueThumbnail, options: Options, imageLoader: ImageLoader): Fetcher {
            return IssueThumbnailFetcher(
                data = data,
                options = options,
                diskCacheKey = imageLoader.components.key(data, options)!!,
                diskCache = imageLoader.diskCache,
                sourceManager = sourceManager,
                downloadProvider = downloadProviderLazy.value,
                issueCache = issueCacheLazy.value,
                libraryPreferences = libraryPreferences,
            )
        }
    }

    private companion object {
        const val MIME_TYPE = "image/jpeg"
        const val THUMBNAIL_WIDTH = 400
        const val MAX_HEIGHT_RATIO = 2
        const val JPEG_QUALITY = 85

        // Each takes a page list and a full page, so scrolling a long series shouldn't flood its source
        val onlineRequests = Semaphore(2)
    }
}
