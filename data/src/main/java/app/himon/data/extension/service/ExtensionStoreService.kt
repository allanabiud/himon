package app.himon.data.extension.service

import app.himon.core.common.util.system.logcat
import app.himon.data.extension.model.NetworkExtensionStore
import app.himon.data.extension.model.toAvailableExtensions
import app.himon.domain.extension.model.ExtensionStore
import app.himon.extension.model.Extension
import app.himon.network.GET
import app.himon.network.NetworkHelper
import app.himon.network.awaitSuccess
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.okio.decodeFromBufferedSource
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import okio.BufferedSource
import okio.buffer
import okio.gzip
import kotlin.coroutines.cancellation.CancellationException

@Inject
@SingleIn(AppScope::class)
class ExtensionStoreService(
    private val network: NetworkHelper,
    private val json: Json,
    private val protoBuf: ProtoBuf,
) {
    suspend fun fetch(indexUrl: String): Result<ExtensionStore> = withContext(Dispatchers.IO) {
        try {
            Result.success(fetchIndex(indexUrl).toExtensionStore(indexUrl))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to add extension store '$indexUrl'" }
            Result.failure(e)
        }
    }

    suspend fun getExtensions(store: ExtensionStore): Result<List<Extension.Available>> = withContext(Dispatchers.IO) {
        try {
            val listUrl = store.extensionListUrl
            val extensions = if (listUrl != null) {
                load<NetworkExtensionStore.ExtensionList>(listUrl)
            } else {
                fetchIndex(store.indexUrl).extensionList!!
            }
            Result.success(extensions.toAvailableExtensions(store))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchIndex(url: String): NetworkExtensionStore = load(url)

    private suspend inline fun <reified T> load(url: String): T {
        val response = network.client.newCall(GET(url)).awaitSuccess()
        return response.body.source().decompressIfGzipped().use { source ->
            when (source.peek().readByte()) {
                // "{..."
                0x7B.toByte() -> json.decodeFromBufferedSource<T>(source)
                else -> protoBuf.decodeFromByteArray<T>(source.readByteArray())
            }
        }
    }

    private fun BufferedSource.decompressIfGzipped(): BufferedSource {
        val isGzip = peek().use { peeked ->
            try {
                peeked.readShort().toInt() == 0x1f8b
            } catch (_: Exception) {
                false
            }
        }

        return if (isGzip) gzip().buffer() else this
    }
}
