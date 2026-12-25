package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.ConnectionCheck
import com.allanabiud.himon.source.FileDownload
import com.allanabiud.himon.source.FolderBrowsing
import com.allanabiud.himon.source.IssueRating
import com.allanabiud.himon.source.LibraryScan
import com.allanabiud.himon.source.ProgressSync
import com.allanabiud.himon.source.ServerContent
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.SourceSymbol
import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.FolderContent
import com.allanabiud.himon.source.model.HomeItem
import com.allanabiud.himon.source.model.HomeRow
import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Page
import com.allanabiud.himon.source.model.SeriesPage
import com.allanabiud.himon.source.model.SeriesUpdate
import com.allanabiud.himon.source.model.Shelf
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/**
 * A YACReaderLibrary server. Its folders and lists are shown as series and its comics as their issues. A favorite comic
 * is also a series of its own.
 *
 * The keys of both are their API paths without the version, like `/library/1/folder/2` and `/library/1/comic/3`.
 *
 * @param address with its scheme, but no trailing slash.
 * @param sessionPrefix should stay the same, so the server doesn't gather comics left open by earlier runs.
 */
class YacReader(
    override val id: Long,
    override val name: String,
    override val symbol: SourceSymbol,
    private val address: String,
    private val sessionPrefix: String,
    appClient: () -> OkHttpClient,
) : Source(),
    ProgressSync,
    ConnectionCheck,
    LibraryScan,
    IssueRating,
    FolderBrowsing,
    FileDownload {

    override val homeUrl = "$address/webui"

    override val client: OkHttpClient by lazy {
        appClient().newBuilder().addInterceptor(PageInterceptor(sessionPrefix)).build()
    }

    private val api = YacReaderApi(client = { client }, baseUrl = address)
    private val progress = Progress(api)

    override suspend fun checkConnection(): ServerContent {
        val libraries = api.getLibraries()
        return ServerContent(
            libraries = libraries.size,
            comics = libraries.sumOf { library -> api.getFolders(library).sumOf { it.comics.size } },
        )
    }

    override suspend fun scanLibrary() {
        if (!api.startUpdate()) throw IOException("YACReaderLibrary can't update its libraries right now")
        do delay(SCAN_POLL_INTERVAL) while (api.isUpdating())
    }

    override val listings = listOf(
        Listing(ALL, "All"),
        Listing(RECENT, "Recently added"),
        Listing(READING, "Continue reading"),
        Listing(FAVORITES, "Favorites"),
        Listing(LISTS, "Lists"),
    )

    override suspend fun getHome(): SourceHome {
        val contents = api.getLibraries().mapInParallel { library ->
            LibraryContent(
                library = library,
                folders = api.getFolders(library).sortedWith(byTitle),
                reading = api.getReading(library),
                favorites = api.getFavorites(library).size,
                lists = api.getLists(library).toSeries().size,
            )
        }
        val folders = contents.flatMap { it.folders }
        return SourceHome(
            everything = Shelf(listing(ALL), folders.size),
            reading = HomeRow(listing(READING), contents.flatMap { it.getUnfinished() }.sortedByLastOpened()),
            recentlyAdded = HomeRow(
                listing(RECENT),
                folders.map { folder -> folder to folder.comics.maxBy { it.added } }
                    .sortedByDescending { (_, comic) -> comic.added }
                    .take(MAX_RECENT)
                    .map { (folder, comic) -> HomeItem(folder.toSeries(), comic.toIssue(folder.path)) },
            ),
            libraries = contents.filter { it.folders.isNotEmpty() }
                .map { it.folders.toShelf(Listing(it.library.path, it.library.name)) },
            favorites = Shelf(listing(FAVORITES), contents.sumOf { it.favorites }),
            lists = Shelf(listing(LISTS), contents.sumOf { it.lists }),
        )
    }

    private fun listing(key: String) = listings.first { it.key == key }

    private class LibraryContent(
        val library: Library,
        val folders: List<Folder>,
        val reading: List<Item>,
        val favorites: Int,
        val lists: Int,
    ) {
        fun getUnfinished(): List<Pair<Folder, Item>> {
            val foldersById = folders.associateBy { it.id }
            return reading.mapNotNull { comic -> foldersById[comic.parentId]?.let { it to comic } }
        }
    }

    private fun List<Pair<Folder, Item>>.sortedByLastOpened(): List<HomeItem> =
        sortedByDescending { (_, comic) -> comic.lastTimeOpened }
            .map { (folder, comic) -> HomeItem(folder.toSeries(), comic.toIssue(folder.path), comic.pageIndex) }

    private fun List<Folder>.toShelf(listing: Listing) = Shelf(
        listing = listing,
        count = size,
        covers = take(SHELF_COVERS).map { coverPath(it.path, it.comics.first()) },
        hasFolders = levelAt(listing.location).folders.isNotEmpty(),
    )

    /** Of a library or a folder in it, whose key is the library's path followed by the location. */
    private val Listing.location: String
        get() = key.split('/').drop(LIBRARY_PATH_PARTS).joinToString("") { "/$it" }

    private val Listing.isInLibrary: Boolean get() = key.startsWith("/library/")

    private suspend fun getLibrary(listing: Listing): Library? {
        val libraryPath = listing.key.split('/').take(LIBRARY_PATH_PARTS).joinToString("/")
        return api.getLibraries().find { it.path == libraryPath }
    }

    private suspend fun getFoldersIn(listing: Listing): List<Folder> {
        val library = getLibrary(listing) ?: return emptyList()
        return api.getFolders(library).sortedWith(byTitle).under(listing.location)
    }

    override suspend fun getFolder(listing: Listing): FolderContent {
        val level = getFoldersIn(listing).levelAt(listing.location)
        val libraryPath = listing.key.removeSuffix(listing.location)
        return FolderContent(
            folders = level.folders
                .map { (location, folders) ->
                    folders.toShelf(Listing(libraryPath + location, location.substringAfterLast('/')))
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.listing.name }),
            series = level.series.map { it.toSeries() },
        )
    }

    override suspend fun browse(listing: Listing, page: Int): SeriesPage {
        if (listing.isInLibrary) return getFoldersIn(listing).toPage()

        val libraries = api.getLibraries()
        return when (listing.key) {
            READING -> libraries.flatMap { api.getFoldersOf(it, api.getReading(it)) }
                .sortedByDescending { folder -> folder.comics.maxOf { it.lastTimeOpened } }
                .toPage()
            FAVORITES -> SeriesPage(
                libraries.flatMap {
                    getFavorites(it)
                }.sortedWith(bySeriesTitle),
                hasNextPage = false,
            )
            LISTS -> SeriesPage(libraries.flatMap { api.getLists(it) }.toSeries(), hasNextPage = false)
            RECENT -> libraries.flatMap { api.getFolders(it) }
                .sortedByDescending { folder -> folder.comics.maxOf { it.added } }
                .toPage()
            else -> libraries.flatMap { api.getFolders(it) }.sortedWith(byTitle).toPage()
        }
    }

    private suspend fun YacReaderApi.getFoldersOf(library: Library, comics: List<Item>): List<Folder> {
        if (comics.isEmpty()) return emptyList()
        val ids = comics.mapTo(mutableSetOf()) { it.parentId }
        return getFolders(library).filter { it.id in ids }
    }

    private suspend fun getFavorites(library: Library): List<SourceSeries> = api.getFavorites(library).map { comic ->
        SourceSeries(comicPath(library.path, comic), comic.displayNameInList).apply { cover = coverPath(key, comic) }
    }

    /** Empty lists are left out, like empty folders. */
    private suspend fun List<ComicList>.toSeries(): List<SourceSeries> = mapInParallel { list ->
        val first = api.getComics(list.path).firstOrNull() ?: return@mapInParallel null
        SourceSeries(list.path, list.title).apply { cover = coverPath(key, first) }
    }.filterNotNull()

    override suspend fun search(query: String, filters: List<Filter>, page: Int, within: Listing?): SeriesPage {
        val text = query.trim()
        val folders = if (within != null && within.isInLibrary) {
            getLibrary(within)?.let { api.findFolders(it, text) }.orEmpty().under(within.location)
        } else {
            api.getLibraries().flatMap { api.findFolders(it, text) }
        }
        return folders
            .sortedWith(compareByDescending<Folder> { it.matches(text) }.then(byTitle))
            .toPage()
    }

    private suspend fun YacReaderApi.findFolders(library: Library, query: String): List<Folder> {
        val folders = getFolders(library)
        if (query.isEmpty()) return folders
        val found = search(library, query)
        return folders.filter { it.matches(query) || it.id in found }
    }

    private fun Folder.matches(query: String): Boolean =
        title.contains(query, ignoreCase = true) ||
            comics.any { it.series.orEmpty().contains(query, ignoreCase = true) }

    /** The server lists everything at once. */
    private fun List<Folder>.toPage() = SeriesPage(
        series = map { it.toSeries() },
        hasNextPage = false,
    )

    private fun Folder.toSeries() = SourceSeries(path, title).apply { cover = coverPath(key, comics.first()) }

    override suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>): SeriesUpdate {
        val comics = api.getComics(series.key)
        if (comics.isEmpty()) return SeriesUpdate(series, emptyList())

        val metadata = getMetadata(comics.map { comicPath(series.key, it) })
        return SeriesUpdate(
            series = series.apply {
                cover = coverPath(key, comics.first())
                when {
                    isComic(key) -> addComicMetadata(metadata.single())
                    isList(key) -> addListMetadata(metadata)
                    else -> addMetadata(metadata)
                }
            },
            issues = comics.zip(metadata).mapIndexed { index, (comic, details) ->
                if (isList(series.key)) {
                    comic.toListIssue(series.key, details, index)
                } else {
                    comic.toIssue(series.key, details)
                }
            },
        )
    }

    /** The server only gives the dates and creators of one comic at a time. */
    private suspend fun getMetadata(comicPaths: List<String>): List<ComicMetadata> =
        comicPaths.mapInParallel { api.getMetadata(it) }

    private suspend fun <T, R> List<T>.mapInParallel(transform: suspend (T) -> R): List<R> = coroutineScope {
        val requests = Semaphore(MAX_REQUESTS)
        map { async { requests.withPermit { transform(it) } } }.awaitAll()
    }

    override suspend fun getPages(issue: SourceIssue): List<Page> =
        List(api.getMetadata(issue.key).pages) { Page("/v2${issue.key}/page/$it/remote") }

    override suspend fun getFileRequest(issue: SourceIssue): Request? {
        val extension = api.getMetadata(issue.key).fileName.substringAfterLast('.').lowercase()
        if (extension != "cbz" && extension != "zip") return null
        return Request.Builder().url("$address/v3${issue.key}/file").build()
    }

    override suspend fun setRating(issue: SourceIssue, rating: Int?) = api.setRating(issue.key, rating ?: 0)

    /** Images are saved without the address, as it can change. */
    override suspend fun imageRequest(url: String): Request =
        Request.Builder().url(if (url.startsWith('/')) address + url else url).build()

    override suspend fun getProgress(series: SourceSeries, issues: List<SourceIssue>): List<IssueProgress> =
        progress.get(series.key, issues)

    override suspend fun setProgress(series: SourceSeries, progress: List<IssueProgress>) =
        this.progress.set(series.key, progress)

    override fun getWebUrl(series: SourceSeries): String = homeUrl + series.key

    override fun getWebUrl(issue: SourceIssue): String = homeUrl + issue.key

    private companion object {
        const val ALL = "all"
        const val RECENT = "recent"
        const val READING = "reading"
        const val FAVORITES = "favorites"
        const val LISTS = "lists"
        const val MAX_REQUESTS = 4
        const val MAX_RECENT = 20
        const val SHELF_COVERS = 3

        // An empty one, "library" and its id
        const val LIBRARY_PATH_PARTS = 3
        val SCAN_POLL_INTERVAL = 2.seconds

        val byTitle = compareBy(String.CASE_INSENSITIVE_ORDER, Folder::title)
        val bySeriesTitle = compareBy(String.CASE_INSENSITIVE_ORDER, SourceSeries::title)
    }
}
