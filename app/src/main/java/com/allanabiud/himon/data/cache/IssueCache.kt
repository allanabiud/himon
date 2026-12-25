package com.allanabiud.himon.data.cache

import android.content.Context
import android.text.format.Formatter
import com.allanabiud.himon.core.common.cache.TtlDiskCache
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.ui.reader.model.DownloadStream
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import logcat.LogPriority
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/**
 * The page lists and images of issues read online.
 *
 * Page lists expire soon, as sources sign or rotate their image URLs. Images last longer.
 */
@Inject
@SingleIn(AppScope::class)
class IssueCache(
    private val context: Context,
    private val json: Json,
    @AppCoroutineScope scope: CoroutineScope,
) {

    private val root = File(context.cacheDir, "issue_cache")

    // Out of the cache directory, so the system clearing that leaves the indexes
    private val indexes = File(context.noBackupFilesDir, "issue_cache")

    private val pageLists = TtlDiskCache(File(root, "pages"), File(indexes, "pages.index"), 1.hours, scope)

    private val images = TtlDiskCache(File(root, "images"), File(indexes, "images.index"), 1.days, scope)

    init {
        scope.launch {
            pageLists.warmUp()
            images.warmUp()
        }
    }

    suspend fun readableSize(): String = Formatter.formatFileSize(context, pageLists.totalSize() + images.totalSize())

    /**
     * The images of the issue's pages.
     */
    suspend fun getPageList(issue: Issue): List<String>? {
        val input = pageLists.open(issue.key) ?: return null
        return try {
            json.decodeFromString(withContext(Dispatchers.IO) { input.bufferedReader().use { it.readText() } })
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Failed to read page list from cache" }
            pageLists.remove(issue.key)
            null
        }
    }

    suspend fun putPageList(issue: Issue, imageUrls: List<String>) {
        try {
            val value = json.encodeToString(imageUrls).toByteArray()
            pageLists.put(issue.key) { it.write(value) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Failed to put page list to cache" }
        }
    }

    suspend fun isImageInCache(imageUrl: String): Boolean = imageUrl in images

    /**
     * The image's file, or null when it isn't cached.
     */
    suspend fun getImageFile(imageUrl: String): File? = images.get(imageUrl)

    /**
     * Opens the image, or returns null when it isn't cached.
     */
    suspend fun openImage(imageUrl: String): InputStream? = images.open(imageUrl)

    suspend fun removeImage(imageUrl: String) {
        images.remove(imageUrl)
    }

    /**
     * Stores the image [response] holds, and closes it.
     *
     * @param live also receives the bytes as they arrive.
     */
    @Throws(IOException::class)
    suspend fun putImage(imageUrl: String, response: Response, live: DownloadStream? = null): File {
        response.body.use { body ->
            live?.reserve(body.contentLength())
            return images.put(imageUrl) { out ->
                body.source().use { source ->
                    val buffer = ByteArray(1 shl 16)
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        live?.append(buffer, 0, n)
                    }
                }
            }
        }
    }

    /**
     * Removes everything, returning how many entries there were.
     */
    suspend fun clear(): Int = pageLists.clear() + images.clear()

    private val Issue.key: String
        get() = "$seriesId$url"
}
