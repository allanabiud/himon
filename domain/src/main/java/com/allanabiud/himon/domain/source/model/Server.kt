package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.SourceSymbol
import kotlinx.serialization.Serializable
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.random.Random

/**
 * A comic server the user added.
 *
 * @param address see [normalizeAddress].
 * @param name differs from those of the other servers, as it names the folder of its downloads.
 * @param isRemoved it's kept then, so that its series can be opened again once the user adds it back.
 */
@Serializable
data class Server(
    val id: Long,
    val kind: ServerKind,
    val address: String,
    val name: String,
    val symbol: SourceSymbol,
    val isRemoved: Boolean = false,
) {
    val displayAddress: String
        get() = address.removePrefix("http://")
}

/** The names are saved. */
@Serializable
enum class ServerKind(val title: String, val symbol: SourceSymbol) {
    YACREADER("YACReader", SourceSymbol.YACREADER),
}

/**
 * The address with a scheme and without a trailing slash, or empty if there isn't one.
 */
fun normalizeAddress(address: String): String {
    val trimmed = address.trim().trimEnd('/')
    return if (trimmed.isEmpty() || "://" in trimmed) trimmed else "http://$trimmed"
}

/**
 * The id for a server that's added, which is the one it had if it was removed before. On another device it's usually the
 * same as well.
 */
fun List<Server>.idFor(kind: ServerKind, address: String): Long {
    find { it.isRemoved && it.kind == kind && it.address == address }?.let { return it.id }
    // Taken if a server had this address when it was added, and moved to another one
    return hashId("$kind $address").takeIf { id -> none { it.id == id } } ?: Random.nextLong(1, Long.MAX_VALUE)
}

/** Never negative, as the ids of local sources are. */
private fun hashId(text: String): Long {
    val digest = MessageDigest.getInstance("MD5").digest(text.toByteArray())
    return ByteBuffer.wrap(digest).getLong() and Long.MAX_VALUE
}

/** [name], with a number if another server than the one with [id] already has it. */
fun List<Server>.uniqueName(name: String, id: Long? = null): String {
    val taken = filter { !it.isRemoved && it.id != id }.map { it.name.lowercase() }
    return generateSequence(1) { it + 1 }
        .map { if (it == 1) name else "$name $it" }
        .first { it.lowercase() !in taken }
}
