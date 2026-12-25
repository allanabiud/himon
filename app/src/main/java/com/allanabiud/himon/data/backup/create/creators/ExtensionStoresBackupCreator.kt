package com.allanabiud.himon.data.backup.create.creators

import com.allanabiud.himon.data.backup.models.BackupExtensionStore
import com.allanabiud.himon.data.backup.models.backupExtensionStoreMapper
import com.allanabiud.himon.domain.extension.interactor.GetExtensionStores
import dev.zacsweers.metro.Inject

@Inject
class ExtensionStoresBackupCreator(
    private val getExtensionStores: GetExtensionStores,
) {

    suspend operator fun invoke(): List<BackupExtensionStore> {
        return getExtensionStores.get()
            .map(backupExtensionStoreMapper)
    }
}
