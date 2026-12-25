package com.allanabiud.himon.data.source

import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.domain.source.model.Server
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.domain.source.model.idFor
import com.allanabiud.himon.domain.source.model.uniqueName
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.network.NetworkHelper
import com.allanabiud.himon.source.ConnectionCheck
import com.allanabiud.himon.source.ServerContent
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.SourceSymbol
import com.allanabiud.himon.yacreader.YacReader
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * The comic servers the user added, and a source for each.
 */
@Inject
@SingleIn(AppScope::class)
class Servers(
    private val sourcePreferences: SourcePreferences,
    private val basePreferences: BasePreferences,
    private val network: NetworkHelper,
) {

    private val sources = ConcurrentHashMap<Server, Source>()

    fun subscribe(): Flow<List<Source>> = sourcePreferences.servers.changes()
        .map { servers -> servers.filterNot { it.isRemoved }.map { sources.getOrPut(it) { createSource(it) } } }

    fun getAll(): List<Server> = sourcePreferences.servers.get().filterNot { it.isRemoved }

    fun get(id: Long): Server? = getAll().find { it.id == id }

    fun add(kind: ServerKind, address: String, name: String, symbol: SourceSymbol) {
        sourcePreferences.servers.getAndSet { servers ->
            servers.put(Server(servers.idFor(kind, address), kind, address, servers.uniqueName(name), symbol))
        }
    }

    /** Replaces the server with the same id, if there is one. */
    fun save(server: Server) {
        sourcePreferences.servers.getAndSet { servers ->
            servers.put(server.copy(name = servers.uniqueName(server.name, server.id)))
        }
    }

    fun remove(id: Long) {
        sourcePreferences.servers.getAndSet { servers ->
            servers.map { if (it.id == id) it.copy(isRemoved = true) else it }
        }
    }

    suspend fun checkConnection(kind: ServerKind, address: String): ServerContent {
        val client = network.client.newBuilder().connectTimeout(CHECK_TIMEOUT).build()
        val source = createSource(Server(id = 0, kind, address, kind.title, kind.symbol)) { client }
        return (source as ConnectionCheck).checkConnection()
    }

    private fun createSource(
        server: Server,
        client: () -> OkHttpClient = {
            network.client
        },
    ): Source = when (server.kind) {
        ServerKind.YACREADER -> YacReader(
            id = server.id,
            name = server.name,
            symbol = server.symbol,
            address = server.address,
            sessionPrefix = "himon-${basePreferences.installationId.get()}-${server.id}",
            appClient = client,
        )
    }

    private fun List<Server>.put(server: Server): List<Server> = filterNot { it.id == server.id } + server

    private companion object {
        val CHECK_TIMEOUT = 8.seconds
    }
}
