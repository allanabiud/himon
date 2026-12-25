package com.allanabiud.himon.data.extension.service

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.extension.model.NetworkExtensionStore
import com.allanabiud.himon.data.extension.model.toAvailableExtensions
import com.allanabiud.himon.domain.extension.model.ExtensionStore
import com.allanabiud.himon.extension.model.Extension
import com.allanabiud.himon.network.GET
import com.allanabiud.himon.network.NetworkHelper
import com.allanabiud.himon.network.awaitSuccess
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
