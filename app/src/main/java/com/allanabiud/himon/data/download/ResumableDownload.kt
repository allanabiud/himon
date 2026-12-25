package com.allanabiud.himon.data.download

import com.allanabiud.himon.network.HttpException
import com.allanabiud.himon.network.ProgressListener
import com.allanabiud.himon.network.awaitSuccess
import com.allanabiud.himon.network.newCachelessCallWithProgress
import com.allanabiud.himon.util.storage.saveTo
import com.hippo.unifile.UniFile
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.OutputStream

/**
 * A file that keeps what was downloaded of it.
 */
internal interface PartialDownload {

    val size: Long

    /** The version of the file on the server, or null if it can't be continued. */
    var etag: String?

    fun open(append: Boolean): OutputStream
}

/**
 * Keeps the version in [directory], so the download can be continued after the app is closed.
 */
internal class PartialFile(private val file: UniFile, private val directory: UniFile) : PartialDownload {

    override val size: Long
        get() = file.length()

    override var etag: String?
        get() = directory.findFile(ETAG_FILE)?.openInputStream()?.use { it.readBytes().decodeToString() }
            ?.ifEmpty { null }
        set(value) {
            directory.findFile(ETAG_FILE)?.delete()
            if (value != null) {
                directory.createFile(ETAG_FILE)!!.openOutputStream().use { it.write(value.toByteArray()) }
            }
        }

    override fun open(append: Boolean): OutputStream = file.openOutputStream(append)

    companion object {
        const val ETAG_FILE = "etag.tmp"
    }
}

/**
 * Continues [target] from what it already has, unless the file changed on the server since.
 */
internal suspend fun OkHttpClient.download(
    request: Request,
    target: PartialDownload,
    listener: ProgressListener,
) = coroutineScope {
    val etag = target.etag
    val existingSize = if (etag != null) target.size else 0L
    val call = newCachelessCallWithProgress(
        request.newBuilder().apply { if (existingSize > 0) header("If-Range", etag!!) }.build(),
        listener,
        existingSize,
    )
    // Reading blocks, so a large file would go on downloading after it's paused or removed
    val canceler = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }
    try {
        call.awaitSuccess().use { response ->
            val isContinued = response.code == 206
            // Without a version while the old content is replaced, as the two wouldn't match
            if (!isContinued) target.etag = null
            val output = target.open(append = isContinued)
            if (!isContinued) target.etag = response.header("ETag")
            response.body.source().saveTo(output)
        }
    } catch (e: Exception) {
        // Canceling the call makes it fail like any network error
        ensureActive()
        // Nothing is left to continue from there
        if (e is HttpException && e.code == 416) target.etag = null
        throw e
    } finally {
        canceler.cancel()
    }
}
