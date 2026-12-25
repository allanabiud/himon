package com.allanabiud.himon.data.backup.restore.restorers

import com.allanabiud.himon.data.backup.models.BackupExtensionStore
import com.allanabiud.himon.domain.extension.model.ExtensionStore
import com.allanabiud.himon.domain.extension.repository.ExtensionStoreRepository
import dev.zacsweers.metro.Inject

@Inject
class ExtensionStoreRestorer(
    private val extensionStoreRepository: ExtensionStoreRepository,
) {

    suspend operator fun invoke(
        backupStore: BackupExtensionStore,
    ) {
        extensionStoreRepository.upsert(
            ExtensionStore(
                indexUrl = backupStore.indexUrl,
                name = backupStore.name,
                badgeLabel = backupStore.badgeLabel ?: backupStore.name,
                signingKey = backupStore.signingKey,
                contact = ExtensionStore.Contact(
                    website = backupStore.contactWebsite,
                    discord = backupStore.contactDiscord,
                ),
                extensionListUrl = backupStore.extensionListUrl,
            ),
        )
    }
}
