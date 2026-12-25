package com.allanabiud.himon.data.backup

import android.net.Uri
import com.allanabiud.himon.data.backup.restore.restorers.getServers
import com.allanabiud.himon.domain.source.service.SourceManager
import dev.zacsweers.metro.Inject

@Inject
class BackupFileValidator(
    private val sourceManager: SourceManager,
    private val backupDecoder: BackupDecoder,
) {

    /**
     * Checks for critical backup file data.
     *
     * @return List of missing sources.
     */
    suspend fun validate(uri: Uri): Results {
        val backup = try {
            backupDecoder.decodeMetadata(uri).backup
        } catch (e: Exception) {
            throw IllegalStateException(e)
        }

        val restoredIds = getServers(backup).map { it.id }
        val sources = backup.backupSources.associate { it.sourceId to it.name }
        val missingSources = sources
            .filterKeys { it !in restoredIds && sourceManager.get(it) == null }
            .map { (id, name) ->
                // Some backups store the id as the name, and sources without a stub were backed up with no name
                if (name.isBlank() || name.toLongOrNull() != null) {
                    sourceManager.getOrStub(id).toString()
                } else {
                    name
                }
            }
            .distinct()
            .sorted()

        return Results(missingSources)
    }

    data class Results(
        val missingSources: List<String>,
    )
}
