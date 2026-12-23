package app.himon.data.backup.create.creators

import app.himon.data.backup.models.BackupExtensionStore
import app.himon.data.backup.models.backupExtensionStoreMapper
import app.himon.domain.extension.interactor.GetExtensionStores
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
