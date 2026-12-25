package com.allanabiud.himon.data.backup.restore.restorers

import com.allanabiud.himon.data.backup.models.Backup
import com.allanabiud.himon.data.backup.models.BackupSourcePreferences
import com.allanabiud.himon.data.backup.models.StringPreferenceValue
import com.allanabiud.himon.data.source.Servers
import com.allanabiud.himon.domain.source.model.Server
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.domain.source.model.normalizeAddress
import dev.zacsweers.metro.Inject

@Inject
class ServerRestorer(
    private val servers: Servers,
) {

    operator fun invoke(backup: Backup) {
        getServers(backup).forEach(servers::save)
    }
}

internal fun getServers(backup: Backup): List<Server> =
    backup.backupServers.mapNotNull { it.toServer() } +
        listOfNotNull(backup.backupSourcePreferences.firstNotNullOfOrNull { it.toServer() })

/** Up to version 0.3.0, YACReader was an extension with a single server. */
private fun BackupSourcePreferences.toServer(): Server? {
    if (sourceKey != "source_$YACREADER_EXTENSION_ID") return null
    val address = prefs.find { it.key == "address" }?.value as? StringPreferenceValue ?: return null
    return Server(
        id = YACREADER_EXTENSION_ID,
        kind = ServerKind.YACREADER,
        address = normalizeAddress(address.value).ifEmpty { return null },
        name = ServerKind.YACREADER.title,
        symbol = ServerKind.YACREADER.symbol,
    )
}

private const val YACREADER_EXTENSION_ID = 4409974496344702482
