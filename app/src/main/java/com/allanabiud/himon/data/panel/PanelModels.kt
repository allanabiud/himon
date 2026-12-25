package com.allanabiud.himon.data.panel

import android.content.Context
import androidx.work.WorkInfo
import com.allanabiud.himon.network.GET
import com.allanabiud.himon.network.NetworkHelper
import com.allanabiud.himon.network.awaitSuccess
import com.allanabiud.himon.util.system.workManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.HashingSink
import okio.blackholeSink
import okio.buffer
import okio.source
import java.io.File
import java.io.IOException
import java.util.zip.ZipInputStream
import kotlin.time.Duration

/**
 * The models guided reading finds panels and text with. They're downloaded, as they'd be half the size of the app.
 */
@Inject
@SingleIn(AppScope::class)
class PanelModels(
    private val context: Context,
    private val networkHelper: NetworkHelper,
    private val json: Json,
) {

    private val root = File(context.noBackupFilesDir, "panel_models")

    private val _folder = MutableStateFlow(findFolder())

    /** Where the models are, or null until they're downloaded. */
    val folder: StateFlow<File?> = _folder.asStateFlow()

    val state: Flow<State> = combine(folder, context.workManager.getWorkInfosForUniqueWorkFlow(PanelModelsWorker.TAG)) {
            folder,
            works,
        ->
        val work = works.firstOrNull()
        when {
            work != null && !work.state.isFinished -> State.Downloading(
                percent = work.progress.getInt(PanelModelsWorker.PERCENT, 0),
                isWaiting = work.state != WorkInfo.State.RUNNING,
            )
            folder != null -> State.Ready(folder.name.toInt())
            work?.state == WorkInfo.State.FAILED -> State.Failed
            else -> State.Missing
        }
    }.distinctUntilChanged()

    sealed interface State {
        data object Missing : State

        /** Waiting for a connection or to try again if [isWaiting]. */
        data class Downloading(val percent: Int, val isWaiting: Boolean) : State

        data object Failed : State
        data class Ready(val version: Int) : State
    }

    @Serializable
    class Release(val version: Int, val file: String, val size: Long, val sha256: String)

    /** The newest models this version of the app can use. */
    suspend fun getLatest(): Release = withContext(Dispatchers.IO) {
        networkHelper.client.newCall(GET("$LATEST_URL/$RELEASE_FILE")).awaitSuccess().use {
            json.decodeFromString(it.body.string())
        }
    }

    /** Downloads the newest models, which take the place of those there are once they're complete. */
    suspend fun download(onProgress: suspend (percent: Int) -> Unit) = withContext(Dispatchers.IO) {
        val release = getLatest()
        val target = File(root, release.version.toString())
        if (release.version == folder.value?.name?.toInt()) return@withContext
        root.mkdirs()
        val archive = File(root, release.file.substringAfterLast('/') + ".part")
        val unpacked = File(root, "unpacked").apply { deleteRecursively() }
        try {
            fetch(release, archive, onProgress)
            unpack(archive, unpacked)
            target.deleteRecursively()
            if (!unpacked.renameTo(target)) throw IOException("Couldn't move the models")
        } finally {
            archive.delete()
            unpacked.deleteRecursively()
        }
        _folder.value = target
        root.listFiles().orEmpty().filter { it != target }.forEach { it.deleteRecursively() }
    }

    fun delete() {
        PanelModelsWorker.stop(context)
        _folder.value = null
        root.deleteRecursively()
    }

    private suspend fun fetch(release: Release, archive: File, onProgress: suspend (percent: Int) -> Unit) {
        // It may take longer than other requests are given
        val client = networkHelper.client.newBuilder().callTimeout(Duration.ZERO).cache(null).build()
        client.newCall(GET("$LATEST_URL/${release.file}")).awaitSuccess().use { response ->
            val buffer = ByteArray(BUFFER_SIZE)
            var done = 0L
            var percent = -1
            archive.outputStream().use { output ->
                val input = response.body.byteStream()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    done += count
                    val current = (done * 100 / release.size).toInt()
                    if (current != percent) onProgress(current.also { percent = it })
                }
            }
        }
        if (archive.sha256() != release.sha256) throw IOException("The models didn't arrive complete")
    }

    private fun unpack(archive: File, folder: File) {
        folder.mkdirs()
        ZipInputStream(archive.inputStream().buffered()).use { zip ->
            generateSequence { zip.nextEntry }
                .filter { it.name in FILES }
                .forEach { entry -> File(folder, entry.name).outputStream().use { zip.copyTo(it) } }
        }
        if (!folder.hasModels()) throw IOException("Models are missing in ${archive.name}")
    }

    private fun findFolder(): File? = root.listFiles()
        .orEmpty()
        .filter { it.name.toIntOrNull() != null && it.hasModels() }
        .maxByOrNull { it.name.toInt() }

    private fun File.hasModels() = FILES.all { File(this, it).exists() }

    private fun File.sha256(): String = HashingSink.sha256(blackholeSink()).use { sink ->
        source().buffer().use { it.readAll(sink) }
        sink.hash.hex()
    }

    companion object {
        const val PANELS = "panel_detector.onnx"
        const val BORDERLESS = "borderless_detector.onnx"
        const val TEXT = "text_detector.onnx"
        private val FILES = listOf(PANELS, BORDERLESS, TEXT)

        private const val LATEST_URL = "https://github.com/allanabiud/himon-models/releases/latest/download"

        /** The number goes up with models that need another version of the app, which older ones then don't see. */
        private const val RELEASE_FILE = "models-1.json"
        private const val BUFFER_SIZE = 64 * 1024
    }
}
