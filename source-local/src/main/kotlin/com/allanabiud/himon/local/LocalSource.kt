package com.allanabiud.himon.local

import android.content.Context
import com.allanabiud.himon.core.archive.archiveReader
import com.allanabiud.himon.core.archive.epubReader
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.storage.extension
import com.allanabiud.himon.core.common.storage.nameWithoutExtension
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metadata.comicinfo.COMIC_INFO_FILE
import com.allanabiud.himon.core.metadata.comicinfo.ComicInfo
import com.allanabiud.himon.core.metadata.comicinfo.copyFromComicInfo
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.LocalOrder
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.image.LocalCoverManager
import com.allanabiud.himon.local.io.Archive
import com.allanabiud.himon.local.io.Format
import com.allanabiud.himon.local.io.LocalSourceFileSystem
import com.allanabiud.himon.local.metadata.fillMetadata
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.SourceSymbol
import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.HomeItem
import com.allanabiud.himon.source.model.HomeRow
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Page
import com.allanabiud.himon.source.model.SeriesPage
import com.allanabiud.himon.source.model.SeriesUpdate
import com.allanabiud.himon.source.model.Shelf
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import com.allanabiud.himon.util.lang.compareToCaseInsensitiveNaturalOrder
import com.hippo.unifile.UniFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import logcat.LogPriority
import nl.adaptivity.xmlutil.core.AndroidXmlReader
import nl.adaptivity.xmlutil.serialization.XML
import okhttp3.OkHttpClient
import java.io.InputStream
import java.nio.charset.StandardCharsets
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import com.allanabiud.himon.domain.source.model.Source as DomainSource

class LocalSource internal constructor(
    private val context: Context,
    private val fileSystem: LocalSourceFileSystem,
    private val coverManager: LocalCoverManager,
    private val xml: XML,
    private val orderPreference: Preference<LocalOrder>,
    override val id: Long,
    name: String,
    /** Of the folder, if it's one that was added to the one in the storage location. */
    val path: String?,
    override val symbol: SourceSymbol,
) : Source() {

    override val name: String = name.ifBlank { context.stringResource(MR.strings.local_source) }

    override val client: OkHttpClient
        get() = error("The local source has no client")

    private val all = Listing("all", context.stringResource(MR.strings.all))

    private val recent = Listing("recent", context.stringResource(MR.strings.latest))

    override val listings: List<Listing> = listOf(all, recent)

    override suspend fun getHome(): SourceHome {
        val recentlyAdded = browse(recent, 1).series.take(MAX_RECENT)
        return SourceHome(
            everything = Shelf(all, withContext(Dispatchers.IO) { getSeriesDirectories().size }),
            recentlyAdded = HomeRow(recent, recentlyAdded.map { HomeItem(it) }),
        )
    }

    override suspend fun browse(listing: Listing, page: Int): SeriesPage = withContext(Dispatchers.IO) {
        val directories = getSeriesDirectories()
        if (listing.key == recent.key) {
            val limit = System.currentTimeMillis() - LATEST_THRESHOLD
            directories.filter { it.lastModified() >= limit }.sortedByDescending(UniFile::lastModified)
        } else {
            directories.inOrder()
        }
            .toSeriesPage()
    }

    override suspend fun search(query: String, filters: List<Filter>, page: Int, within: Listing?): SeriesPage =
        withContext(Dispatchers.IO) {
            getSeriesDirectories()
                .filter { it.name.orEmpty().contains(query, ignoreCase = true) }
                .inOrder()
                .toSeriesPage()
        }

    private fun checkFolder() {
        if (fileSystem.getBaseDirectory() == null) {
            throw Exception(context.stringResource(MR.strings.local_folder_not_found))
        }
    }

    private fun getSeriesDirectories(): List<UniFile> {
        if (path != null) checkFolder()
        return fileSystem.getFilesInBaseDirectory()
            // Filter out files that are hidden and is not a folder
            .filter { it.isDirectory && !it.name.orEmpty().startsWith('.') }
            .distinctBy { it.name }
    }

    private fun List<UniFile>.inOrder(): List<UniFile> {
        val order = orderPreference.get()
        val sorted = if (order.byDate) {
            sortedBy(UniFile::lastModified)
        } else {
            sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name.orEmpty() })
        }
        return if (order.isDescending) sorted.reversed() else sorted
    }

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
            // Its issues would be taken as deleted
            checkFolder()
            setDetails(series)
            SeriesUpdate(series, getIssues(series))
        }

    private fun setDetails(series: SourceSeries) {
        coverManager.find(series.key)?.let {
            series.cover = it.uri.toString()
        }

        // Augment details based on metadata files
        try {
            val directory = fileSystem.getSeriesDirectory(series.key) ?: error("${series.key} is not a valid directory")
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
                    val copiedFile = copyComicInfoFileFromIssues(files.filter(Archive::isSupported), directory)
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

    private fun <T> getComicInfoForIssue(issue: UniFile, block: (InputStream) -> T): T? {
        return if (issue.isDirectory) {
            issue.findFile(COMIC_INFO_FILE)?.openInputStream()?.use(block)
        } else {
            issue.archiveReader(context).use { reader ->
                reader.getInputStream(COMIC_INFO_FILE)?.use(block)
            }
        }
    }

    private fun copyComicInfoFileFromIssues(issueArchives: List<UniFile>, folder: UniFile): UniFile? {
        for (issue in issueArchives) {
            val file = getComicInfoForIssue(issue) f@{ stream ->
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
        val issues = fileSystem.getFilesInSeriesDirectory(series.key)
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
                            getComicInfoForIssue(file) { copyFromComicInfo(parseComicInfo(it)) }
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
            val (seriesDirName, issueName) = issueKey.split('/', limit = 2)
            return fileSystem.getBaseDirectory()
                ?.findFile(seriesDirName)
                ?.findFile(issueName)
                ?.let(Format.Companion::valueOf)
                ?: throw Exception(context.stringResource(MR.strings.issue_not_found))
        } catch (e: Format.UnknownFormatException) {
            throw Exception(context.stringResource(MR.strings.local_invalid_format))
        } catch (e: Exception) {
            throw e
        }
    }

    fun updateCover(seriesKey: String, stream: InputStream) {
        coverManager.update(seriesKey, stream)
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

        private const val MAX_RECENT = 20

        private val LATEST_THRESHOLD = 7.days.inWholeMilliseconds
    }
}

fun Series.isLocal(): Boolean = isLocalId(source)

fun Source.isLocal(): Boolean = isLocalId(id)

fun DomainSource.isLocal(): Boolean = isLocalId(id)
