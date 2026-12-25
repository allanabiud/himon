package app.himon.domain.storage.service

import app.himon.core.common.preference.Preference
import app.himon.core.common.preference.PreferenceStore
import app.himon.core.common.storage.FolderProvider
import app.himon.domain.source.model.LocalSourceIcon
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

    /** The uris of the folders read as further local sources, with the names given to them, which may be empty. */
    val extraLocalFolders: Preference<Map<String, String>> = preferenceStore.getObjectFromString(
        key = Preference.appStateKey("extra_local_folders"),
        defaultValue = emptyMap(),
        serializer = { Json.encodeToString(it) },
        deserializer = { Json.decodeFromString(it) },
    )

    /** The icons chosen for [extraLocalFolders], by their uris. */
    val extraLocalFolderIcons: Preference<Map<String, LocalSourceIcon>> = preferenceStore.getObjectFromString(
        key = Preference.appStateKey("extra_local_folder_icons"),
        defaultValue = emptyMap(),
        serializer = { Json.encodeToString(it) },
        deserializer = { Json.decodeFromString(it) },
    )
}
