package com.allanabiud.himon.data.backup.models

import com.allanabiud.himon.domain.source.model.Server
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.source.SourceSymbol
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
data class BackupServer(
    @ProtoNumber(1) val id: Long,
    @ProtoNumber(2) val kind: String,
    @ProtoNumber(3) val address: String,
    @ProtoNumber(4) val name: String,
    @ProtoNumber(5) val symbol: String = "",
) {

    /** Null if this version of the app can't connect to it. */
    fun toServer(): Server? {
        val kind = ServerKind.entries.find { it.name == kind } ?: return null
        return Server(
            id = id,
            kind = kind,
            address = address,
            name = name,
            symbol = SourceSymbol.entries.find { it.name == symbol } ?: kind.symbol,
        )
    }
}

fun Server.toBackup() = BackupServer(id, kind.name, address, name, symbol.name)
