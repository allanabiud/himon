package com.allanabiud.himon.domain.storage.service

import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.PreferenceStore
import com.allanabiud.himon.core.common.preference.getEnum
import com.allanabiud.himon.core.common.storage.FolderProvider
import com.allanabiud.himon.domain.source.model.LocalOrder
import com.allanabiud.himon.source.SourceSymbol
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.json.Json

@Inject
@SingleIn(AppScope::class)
class StoragePreferences(
    folderProvider: FolderProvider,
    preferenceStore: PreferenceStore,
) {

    val baseStorageDirectory: Preference<String> = preferenceStore.getString(
        Preference.appStateKey("storage_dir"),
        folderProvider.path(),
    )

    /** The uris of the folders read as further local sources, with their names. */
    val extraLocalFolders: Preference<Map<String, String>> = preferenceStore.getObjectFromString(
        key = Preference.appStateKey("extra_local_folders"),
        defaultValue = emptyMap(),
        serializer = { Json.encodeToString(it) },
        deserializer = { Json.decodeFromString(it) },
    )

    /** The icons chosen for [extraLocalFolders], by their uris. */
    val extraLocalFolderIcons: Preference<Map<String, SourceSymbol>> = preferenceStore.getObjectFromString(
        key = Preference.appStateKey("extra_local_folder_icons"),
        defaultValue = emptyMap(),
        serializer = { Json.encodeToString(it) },
        deserializer = { Json.decodeFromString(it) },
    )

    val localOrder: Preference<LocalOrder> = preferenceStore.getEnum("local_source_order", LocalOrder.TITLE)
}
