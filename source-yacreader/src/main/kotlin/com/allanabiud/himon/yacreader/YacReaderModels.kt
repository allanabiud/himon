package com.allanabiud.himon.yacreader

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class Library(
    val id: Long,
    val name: String,
) {
    val path: String
        get() = "/library/$id"
}

/**
 * A folder, a comic or a list, depending on [type].
 */
@Serializable
class Item(
    val type: String,
    /** Missing comics of a list don't have one. */
    val id: String = "",
    @SerialName("parent_id") val parentId: String = "",
    val path: String = "",
    @SerialName("file_name") val fileName: String = "",
    val hash: String = "",
    val title: String? = null,
    val series: String? = null,
    @SerialName("reading_list_name") val readingListName: String? = null,
    @SerialName("smart_list_name") val smartListName: String? = null,
    @SerialName("label_name") val labelName: String? = null,
    @SerialName("universal_number") val number: String? = null,
    val added: Long = 0,
    @SerialName("current_page") val currentPage: Int = 0,
    @SerialName("num_pages") val numPages: Int = 0,
    val read: Boolean = false,
    @SerialName("last_time_opened") val lastTimeOpened: Long = 0,
) {
    val isComic: Boolean
        get() = type == "comic"

    /** The server counts pages from 1. */
    val pageIndex: Int
        get() = (currentPage - 1).coerceAtLeast(0)
}

/** Everything the server knows about a comic. */
@Serializable
class ComicMetadata(
    @SerialName("num_pages") val pages: Int,
    @SerialName("file_name") val fileName: String = "",
    val rating: Int = 0,
    val writer: String? = null,
    val penciller: String? = null,
    val inker: String? = null,
    val colorist: String? = null,
    val letterer: String? = null,
    @SerialName("cover_artist") val coverArtist: String? = null,
    val editor: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val characters: String? = null,
    val teams: String? = null,
    val synopsis: String? = null,
    val date: String? = null,
    val format: String? = null,
    val volume: String? = null,
    val count: String? = null,
    val manga: Boolean = false,
    @SerialName("file_type") val fileType: Int = 0,
)

@Serializable
class UpdateStatus(val running: Boolean)

/** A folder with comics in it, which Himon shows as a series. */
class Folder(
    val libraryId: Long,
    val id: String,
    val title: String,
    val comics: List<Item>,
) {
    val path: String
        get() = "/library/$libraryId/folder/$id"

    /** Where it is in the library, like `/DC/Batman`. Empty for the library itself. */
    val location: String
        get() = comics.first().path.substringBeforeLast('/', "")
}

/**
 * A reading list, a smart list or a label, which Himon shows as a series.
 *
 * @property path its API path without the version, like `/library/1/reading_list/2`.
 */
class ComicList(
    val path: String,
    val title: String,
)
