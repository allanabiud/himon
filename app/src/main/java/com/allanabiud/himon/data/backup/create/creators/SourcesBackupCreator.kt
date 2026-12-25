package com.allanabiud.himon.data.backup.create.creators

import com.allanabiud.himon.data.backup.models.BackupSource
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.source.Source
import dev.zacsweers.metro.Inject

@Inject
class SourcesBackupCreator(
    private val sourceManager: SourceManager,
) {

    suspend operator fun invoke(sourceIds: Set<Long>): List<BackupSource> {
        return sourceIds.map { sourceManager.getOrStub(it).toBackupSource() }
    }
}

private fun Source.toBackupSource() =
    BackupSource(
        name = this.name,
        sourceId = this.id,
    )
