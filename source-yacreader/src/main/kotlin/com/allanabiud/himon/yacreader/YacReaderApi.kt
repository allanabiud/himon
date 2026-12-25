package com.allanabiud.himon.yacreader

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resumeWithException

/**
 * The parts of the YACReaderLibrary server's API that Himon uses. It isn't documented, see `requestmapper.cpp` in
 * https://github.com/YACReader/yacreader. The v3 routes need YACReaderLibrary 10.6 or newer.
 */
class YacReaderApi(
    private val client: () -> OkHttpClient,
    private val baseUrl: String,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        // Some versions send numbers where others send text
        isLenient = true
    }

    suspend fun getLibraries(): List<Library> = json.decodeFromString(get("/v2/libraries"))

    /**
     * Every folder of the library that has comics in it. Takes a single request, whatever the number of folders.
     */
    suspend fun getFolders(library: Library): List<Folder> {
        return json.decodeFromString<List<Item>>(get("/v3/library/${library.id}/folder/$ROOT_FOLDER/info"))
            .filter { it.isComic }
            .groupBy { it.parentId }
            .map { (folderId, comics) ->
                Folder(
                    libraryId = library.id,
                    id = folderId,
                    title = comics.first().path.substringBeforeLast('/').substringAfterLast('/').ifEmpty {
                        library.name
                    },
                    comics = comics,
                )
            }
    }

    /**
     * The comics directly in a folder or a list, in reading order, or the comic itself. A list can have the same comic
     * more than once.
     */
    suspend fun getComics(path: String): List<Item> =
        if (isComic(path)) {
            listOf(json.decodeFromString(get("/v2$path/fullinfo")))
        } else {
            getItems("$path/content").filter { it.isComic }.distinctBy { it.id }
        }

    /** The comics left partway. The server also lists those that were opened but are still on the first page. */
    suspend fun getReading(library: Library): List<Item> =
        getItems("/library/${library.id}/reading").filter { it.pageIndex > 0 }

    suspend fun getFavorites(library: Library): List<Item> =
        getItems("/library/${library.id}/favs").filter { it.isComic }

    suspend fun getLists(library: Library): List<ComicList> {
        val libraryPath = "/library/${library.id}"
        return getLists(libraryPath, "$libraryPath/reading_lists") +
            getLists(libraryPath, "$libraryPath/smart_lists") +
            getLists(libraryPath, "$libraryPath/tags")
    }

    /** Lists can be sorted into folders. */
    private suspend fun getLists(libraryPath: String, path: String): List<ComicList> = getItems(path).flatMap {
        when (it.type) {
            "reading_list" -> listOf(ComicList("$libraryPath/reading_list/${it.id}", it.readingListName.orEmpty()))
            "smart_list" -> listOf(ComicList("$libraryPath/smart_list/${it.id}", it.smartListName.orEmpty()))
            "label" -> listOf(ComicList("$libraryPath/tag/${it.id}", it.labelName.orEmpty()))
            "reading_list_folder", "smart_list_folder" ->
                getLists(libraryPath, "$libraryPath/${it.type}/${it.id}/content")
            else -> emptyList()
        }
    }

    private suspend fun getItems(path: String): List<Item> = json.decodeFromString(get("/v3$path"))

    /**
     * The ids of the folders with comics that match the query, which can be about any of their details, creators and
     * characters included.
     */
    suspend fun search(library: Library, query: String): Set<String> {
        val body = JsonObject(mapOf("query" to JsonPrimitive(query))).toString()
            .toRequestBody("application/json".toMediaType())
        return json.decodeFromString<List<Item>>(request("/v3/library/${library.id}/search", "POST", body))
            .filter { it.isComic }
            .mapTo(mutableSetOf()) { it.parentId }
    }

    suspend fun getMetadata(comicPath: String): ComicMetadata = json.decodeFromString(get("/v2$comicPath/fullinfo"))

    /**
     * Saves the last page read, which also sets when the comic was last opened to now.
     */
    suspend fun setPage(comicPath: String, pageIndex: Int) {
        val body = "currentPage:${pageIndex + 1}".toRequestBody("text/plain".toMediaType())
        request("/v2$comicPath/update", "POST", body)
    }

    /**
     * Marking a comic as unread also resets its page and when it was opened.
     */
    suspend fun setRead(comicPath: String, read: Boolean) {
        request("/v3$comicPath", "PATCH", """{"read":$read}""".toRequestBody("application/json".toMediaType()))
    }

    /**
     * @param rating from 1 to 5, or 0 to remove it.
     */
    suspend fun setRating(comicPath: String, rating: Int) {
        request("/v3$comicPath", "PATCH", """{"rating":$rating}""".toRequestBody("application/json".toMediaType()))
    }

    /**
     * Looks for new comics in every library.
     *
     * @return whether it's running, which it already may have been.
     */
    suspend fun startUpdate(): Boolean {
        val body = ByteArray(0).toRequestBody()
        // The status is the same as when it's not allowed
        return json.decodeFromString<UpdateStatus>(request("/v2/libraries/update", "POST", body, HTTP_CONFLICT)).running
    }

    suspend fun isUpdating(): Boolean = json.decodeFromString<UpdateStatus>(get("/v2/libraries/update/status")).running

    private suspend fun get(path: String): String = request(path, "GET", null)

    /**
     * @param expectedError an error status with an answer worth reading.
     */
    private suspend fun request(
        path: String,
        method: String,
        body: RequestBody?,
        expectedError: Int? = null,
    ): String {
        val request = Request.Builder().url(baseUrl + path).method(method, body).build()
        return client().newCall(request).await().use {
            if (!it.isSuccessful &&
                it.code != expectedError
            ) {
                throw IOException("YACReader answered with HTTP ${it.code}")
            }
            it.body.string()
        }
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    continuation.resume(response) { _, unused, _ -> unused.close() }
                }

                override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)
            },
        )
    }

    companion object {
        const val ROOT_FOLDER = "1"
        private const val HTTP_CONFLICT = 409
    }
}
