package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Page
import com.allanabiud.himon.source.model.SeriesPage
import com.allanabiud.himon.source.model.SeriesUpdate
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * A place to read comics from, such as a server.
 *
 * Functions that load something can throw any exception. Its message is shown to the user.
 */
abstract class Source {

    /**
     * Identifies the source in the user's library, so it can never change. Pick a random number.
     */
    abstract val id: Long

    /**
     * Names the folder of its downloads, so changing it makes Himon lose track of them.
     */
    abstract val name: String

    /** An ISO 639-1 code, or `all` if it has several languages or none in particular. */
    open val language: String get() = "all"

    open val symbol: SourceSymbol get() = SourceSymbol.SERVER

    /** What the user can open in a browser, if anything. */
    open val homeUrl: String? get() = null

    /**
     * Used for everything Himon loads from the source, including the images of [imageRequest]. Derived from the app's
     * own, to share its connections.
     */
    abstract val client: OkHttpClient

    /** The ways to browse the source, starting with everything it has. */
    abstract val listings: List<Listing>

    abstract suspend fun getHome(): SourceHome

    /**
     * @param page starts from 1.
     */
    abstract suspend fun browse(listing: Listing, page: Int): SeriesPage

    /**
     * @param query empty if the user only set filters.
     * @param filters the result of [getFilters], with the user's choices.
     * @param page starts from 1.
     * @param within what the user is looking at, if it's a listing. Only a library or a folder in it has to limit the
     * search.
     */
    abstract suspend fun search(
        query: String,
        filters: List<Filter>,
        page: Int,
        within: Listing? = null,
    ): SeriesPage

    open suspend fun getFilters(): List<Filter> = emptyList()

    /**
     * Loads the details of [series] and its issues, in reading order.
     *
     * @param known the issues Himon already has. They can be returned again when loading their details takes a request
     * each.
     */
    abstract suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>): SeriesUpdate

    abstract suspend fun getPages(issue: SourceIssue): List<Page>

    /**
     * Turns the address of a cover or a page into a request. Override it if images need headers, or if their addresses
     * don't include the server's.
     */
    open suspend fun imageRequest(url: String): Request = Request.Builder().url(url).build()

    /** The page of [series] to open in a browser or share. */
    open fun getWebUrl(series: SourceSeries): String? = null

    /** The page of [issue] to open in a browser or share. */
    open fun getWebUrl(issue: SourceIssue): String? = null
}
