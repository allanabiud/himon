package eu.kanade.tachiyomi.data.coil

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
import eu.kanade.domain.chapter.model.toSChapter
import eu.kanade.tachiyomi.data.download.DownloadProvider
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.reader.loader.ArchivePageLoader
import eu.kanade.tachiyomi.ui.reader.loader.DirectoryPageLoader
import eu.kanade.tachiyomi.ui.reader.loader.EpubPageLoader
import eu.kanade.tachiyomi.ui.reader.loader.PageLoader
import eu.kanade.tachiyomi.util.system.activeNetworkState
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import mihon.data.cache.ChapterCache
import okio.Buffer
import okio.FileSystem
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.Format
import java.io.InputStream

/**
 * The cover of an issue, which is its first page.
 */
data class IssueThumbnail(
    val chapter: Chapter,
    val mangaTitle: String,
    val sourceId: Long,
)

class IssueThumbnailKeyer : Keyer<IssueThumbnail> {
    // The date changes with a local issue's file
    override fun key(data: IssueThumbnail, options: Options): String =
        "issue;${data.chapter.mangaId};${data.chapter.url};${data.chapter.dateUpload}"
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
    private val chapterCache: ChapterCache,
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
            source is HttpSource && !canLoadOnline() -> error("Not connected to Wi-Fi")
            source is HttpSource -> onlineRequests.withPermit { createThumbnail(openOnlinePage(source)) }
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
        val chapter = data.chapter
        if (source is LocalSource) {
            return when (val format = source.getFormat(chapter.toSChapter())) {
                is Format.Directory -> DirectoryPageLoader(format.file)
                is Format.Archive -> ArchivePageLoader(format.file.archiveReader(context))
                is Format.Epub -> EpubPageLoader(format.file.epubReader(context))
            }
        }

        val download = downloadProvider
            .findChapterDir(chapter.name, chapter.scanlator, chapter.url, data.mangaTitle, source)
            ?: return null
        return if (download.isFile) {
            ArchivePageLoader(download.archiveReader(context))
        } else {
            DirectoryPageLoader(download)
        }
    }

    // Goes through the reader's cache, so opening the issue afterwards doesn't download the page again
    private suspend fun openOnlinePage(source: HttpSource): InputStream {
        val chapter = data.chapter
        val coverUrl = (chapter.memo[COVER_URL_KEY] as? JsonPrimitive)?.contentOrNull
        if (coverUrl != null) {
            val url = if (coverUrl.startsWith("/")) source.baseUrl + coverUrl else coverUrl
            return source.client.newCall(GET(url, source.headers)).awaitSuccess().body.byteStream()
        }

        val pages = chapterCache.getPageList(chapter)
            ?: source.getPageList(chapter.toSChapter()).also { chapterCache.putPageList(chapter, it) }
        val page = pages.first()
        val imageUrl = page.imageUrl?.ifEmpty { null }
            ?: source.getImageUrl(page).also { page.imageUrl = it }
        val file = chapterCache.getImageFile(imageUrl)
            ?: chapterCache.putImage(imageUrl, source.getImage(page))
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
        private val chapterCacheLazy: Lazy<ChapterCache>,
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
                chapterCache = chapterCacheLazy.value,
                libraryPreferences = libraryPreferences,
            )
        }
    }

    private companion object {
        const val COVER_URL_KEY = "himon.cover_url"
        const val MIME_TYPE = "image/jpeg"
        const val THUMBNAIL_WIDTH = 400
        const val MAX_HEIGHT_RATIO = 2
        const val JPEG_QUALITY = 85

        // Each takes a page list and a full page, so scrolling a long series shouldn't flood its source
        val onlineRequests = Semaphore(2)
    }
}
