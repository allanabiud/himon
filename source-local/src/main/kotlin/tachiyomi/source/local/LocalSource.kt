package tachiyomi.source.local

import android.content.Context
import app.himon.source.Source
import app.himon.source.model.Filter
import app.himon.source.model.Listing
import app.himon.source.model.Page
import app.himon.source.model.SeriesPage
import app.himon.source.model.SeriesUpdate
import app.himon.source.model.SourceIssue
import app.himon.source.model.SourceSeries
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.util.lang.compareToCaseInsensitiveNaturalOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import nl.adaptivity.xmlutil.core.AndroidXmlReader
import nl.adaptivity.xmlutil.serialization.XML
import okhttp3.OkHttpClient
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.storage.nameWithoutExtension
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.core.metadata.comicinfo.COMIC_INFO_FILE
import tachiyomi.core.metadata.comicinfo.ComicInfo
import tachiyomi.core.metadata.comicinfo.copyFromComicInfo
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.source.local.image.LocalCoverManager
import tachiyomi.source.local.io.Archive
import tachiyomi.source.local.io.Format
import tachiyomi.source.local.io.LocalSourceFileSystem
import tachiyomi.source.local.metadata.fillMetadata
import java.io.InputStream
import java.nio.charset.StandardCharsets
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import tachiyomi.domain.source.model.Source as DomainSource

@Inject
@SingleIn(AppScope::class)
class LocalSource(
    private val context: Context,
    private val fileSystem: LocalSourceFileSystem,
    private val coverManager: LocalCoverManager,
    private val xml: XML,
) : Source() {

    override val name: String = context.stringResource(MR.strings.local_source)

    override val id: Long = ID

    override val isPersonalServer: Boolean = true

    override val client: OkHttpClient
        get() = error("The local source has no client")

    private val all = Listing("all", context.stringResource(MR.strings.all))

    private val recent = Listing("recent", context.stringResource(MR.strings.latest))

    override val listings: List<Listing> = listOf(all, recent)

    override suspend fun browse(listing: Listing, page: Int): SeriesPage = withContext(Dispatchers.IO) {
        val directories = getSeriesDirectories()
        if (listing.key == recent.key) {
            val limit = System.currentTimeMillis() - LATEST_THRESHOLD
            directories.filter { it.lastModified() >= limit }.sortedByDescending(UniFile::lastModified)
        } else {
            directories.sortedByName()
        }
            .toSeriesPage()
    }

    override suspend fun getFilters(): List<Filter> = listOf(
        Filter.Sort(
            context.stringResource(MR.strings.local_filter_order_by),
            listOf(context.stringResource(MR.strings.title), context.stringResource(MR.strings.date)),
        ),
    )

    override suspend fun search(query: String, filters: List<Filter>, page: Int): SeriesPage =
        withContext(Dispatchers.IO) {
            val directories = getSeriesDirectories().filter { it.name.orEmpty().contains(query, ignoreCase = true) }
            val sort = filters.firstNotNullOfOrNull { it as? Filter.Sort }
            val sorted = if (sort?.selected == 1) {
                directories.sortedBy(UniFile::lastModified)
            } else {
                directories.sortedByName()
            }
            (if (sort?.isAscending == false) sorted.reversed() else sorted).toSeriesPage()
        }

    private fun getSeriesDirectories(): List<UniFile> = fileSystem.getFilesInBaseDirectory()
        // Filter out files that are hidden and is not a folder
        .filter { it.isDirectory && !it.name.orEmpty().startsWith('.') }
        .distinctBy { it.name }

    private fun List<UniFile>.sortedByName() =
        sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name.orEmpty() })

    private suspend fun List<UniFile>.toSeriesPage(): SeriesPage = coroutineScope {
        val series = map { directory ->
            async {
                val name = directory.name.orEmpty()
                SourceSeries(name, name).apply { cover = coverManager.find(name)?.uri?.toString() }
            }
        }
            .awaitAll()
        SeriesPage(series, false)
    }

    override suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>): SeriesUpdate =
        withContext(Dispatchers.IO) {
            setDetails(series)
            SeriesUpdate(series, getIssues(series))
        }

    private fun setDetails(series: SourceSeries) {
        coverManager.find(series.key)?.let {
            series.cover = it.uri.toString()
        }

        // Augment details based on metadata files
        try {
            val directory = fileSystem.getMangaDirectory(series.key) ?: error("${series.key} is not a valid directory")
            val files = directory.listFiles().orEmpty()

            val comicInfoFile = files.firstOrNull { it.name == COMIC_INFO_FILE }
            val noXmlFile = files.firstOrNull { it.name == ".noxml" }

            when {
                // Top level ComicInfo.xml
                comicInfoFile != null -> {
                    noXmlFile?.delete()
                    series.copyFromComicInfo(parseComicInfo(comicInfoFile.openInputStream()))
                }

                // Copy ComicInfo.xml from an issue's archive to top level if found
                noXmlFile == null -> {
                    val copiedFile = copyComicInfoFileFromChapters(files.filter(Archive::isSupported), directory)
                    if (copiedFile != null) {
                        series.copyFromComicInfo(parseComicInfo(copiedFile.openInputStream()))
                    } else {
                        // Avoid re-scanning
                        directory.createFile(".noxml")
                    }
                }
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Error setting details from local metadata for ${series.title}" }
        }
    }

    private fun <T> getComicInfoForChapter(chapter: UniFile, block: (InputStream) -> T): T? {
        return if (chapter.isDirectory) {
            chapter.findFile(COMIC_INFO_FILE)?.openInputStream()?.use(block)
        } else {
            chapter.archiveReader(context).use { reader ->
                reader.getInputStream(COMIC_INFO_FILE)?.use(block)
            }
        }
    }

    private fun copyComicInfoFileFromChapters(chapterArchives: List<UniFile>, folder: UniFile): UniFile? {
        for (chapter in chapterArchives) {
            val file = getComicInfoForChapter(chapter) f@{ stream ->
                return@f copyComicInfoFile(stream, folder)
            }
            if (file != null) return file
        }
        return null
    }

    private fun copyComicInfoFile(comicInfoFileStream: InputStream, folder: UniFile): UniFile? {
        return folder.createFile(COMIC_INFO_FILE)?.apply {
            openOutputStream().use { outputStream ->
                comicInfoFileStream.use { it.copyTo(outputStream) }
            }
        }
    }

    private fun parseComicInfo(stream: InputStream): ComicInfo {
        return AndroidXmlReader(stream, StandardCharsets.UTF_8.name()).use {
            xml.decodeFromReader<ComicInfo>(it)
        }
    }

    private fun getIssues(series: SourceSeries): List<SourceIssue> {
        val issues = fileSystem.getFilesInMangaDirectory(series.key)
            // Only keep supported formats
            .filterNot { it.name.orEmpty().startsWith('.') }
            .filter { it.isDirectory || Archive.isSupported(it) || it.extension.equals("epub", true) }
            .map { file ->
                val name = if (file.isDirectory) file.name else file.nameWithoutExtension
                SourceIssue("${series.key}/${file.name}", name.orEmpty()).apply {
                    addedAt = Instant.fromEpochMilliseconds(file.lastModified())

                    try {
                        val format = Format.valueOf(file)
                        if (format is Format.Epub) {
                            format.file.epubReader(context).use { it.fillMetadata(series, this) }
                        } else {
                            getComicInfoForChapter(file) { copyFromComicInfo(parseComicInfo(it)) }
                        }
                    } catch (e: Exception) {
                        logcat(LogPriority.ERROR, e) { "Failed to read metadata for ${file.name}" }
                    }
                }
            }
            .sortedWith { a, b -> a.name.compareToCaseInsensitiveNaturalOrder(b.name) }

        // Copy the cover from the first issue found if not available
        if (series.cover.isNullOrBlank()) {
            issues.firstOrNull()?.let { series.cover = createCover(it, series)?.uri?.toString() }
        }

        return issues
    }

    override suspend fun getPages(issue: SourceIssue): List<Page> = throw UnsupportedOperationException("Unused")

    fun getFormat(issueKey: String): Format {
        try {
            val (mangaDirName, chapterName) = issueKey.split('/', limit = 2)
            return fileSystem.getBaseDirectory()
                ?.findFile(mangaDirName)
                ?.findFile(chapterName)
                ?.let(Format.Companion::valueOf)
                ?: throw Exception(context.stringResource(MR.strings.chapter_not_found))
        } catch (e: Format.UnknownFormatException) {
            throw Exception(context.stringResource(MR.strings.local_invalid_format))
        } catch (e: Exception) {
            throw e
        }
    }

    private fun createCover(issue: SourceIssue, series: SourceSeries): UniFile? {
        return try {
            when (val format = getFormat(issue.key)) {
                is Format.Directory -> {
                    val entry = format.file.listFiles()
                        ?.sortedWith { f1, f2 ->
                            f1.name.orEmpty().compareToCaseInsensitiveNaturalOrder(
                                f2.name.orEmpty(),
                            )
                        }
                        ?.find {
                            !it.isDirectory && ImageUtil.isImage(it.name) { it.openInputStream() }
                        }

                    entry?.let { coverManager.update(series.key, it.openInputStream()) }
                }
                is Format.Archive -> {
                    format.file.archiveReader(context).use { reader ->
                        val entry = reader.useEntries { entries ->
                            entries
                                .sortedWith { f1, f2 -> f1.name.compareToCaseInsensitiveNaturalOrder(f2.name) }
                                .find { it.isFile && ImageUtil.isImage(it.name) { reader.getInputStream(it.name)!! } }
                        }

                        entry?.let { coverManager.update(series.key, reader.getInputStream(it.name)!!) }
                    }
                }
                is Format.Epub -> {
                    format.file.epubReader(context).use { epub ->
                        val entry = epub.getImagesFromPages().firstOrNull()

                        entry?.let { coverManager.update(series.key, epub.getInputStream(it)!!) }
                    }
                }
            }
        } catch (e: Throwable) {
            logcat(LogPriority.ERROR, e) { "Error updating cover for ${series.title}" }
            null
        }
    }

    companion object {
        const val ID = 0L
        const val HELP_URL = "https://github.com/allanabiud/himon/wiki/Getting-started#add-comics-from-your-device"

        private val LATEST_THRESHOLD = 7.days.inWholeMilliseconds
    }
}

fun Manga.isLocal(): Boolean = source == LocalSource.ID

fun Source.isLocal(): Boolean = id == LocalSource.ID

fun DomainSource.isLocal(): Boolean = id == LocalSource.ID
