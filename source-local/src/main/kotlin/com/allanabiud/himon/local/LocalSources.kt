package com.allanabiud.himon.local

import android.content.Context
import androidx.core.net.toUri
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.core.common.storage.displayablePath
import com.allanabiud.himon.domain.storage.service.StorageManager
import com.allanabiud.himon.domain.storage.service.StoragePreferences
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.image.LocalCoverManager
import com.allanabiud.himon.local.io.LocalSourceFileSystem
import com.allanabiud.himon.source.SourceSymbol
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import nl.adaptivity.xmlutil.serialization.XML
import java.util.concurrent.ConcurrentHashMap

/**
 * The local source of the storage location, and one for every folder the user added.
 */
@Inject
@SingleIn(AppScope::class)
class LocalSources(
    private val context: Context,
    private val storageManager: StorageManager,
    private val storagePreferences: StoragePreferences,
    private val xml: XML,
) {

    val main: LocalSource = create(LocalSource.ID, name = "", path = null, SourceSymbol.FOLDER) {
        storageManager.getLocalSourceDirectory()
    }

    private val extra = ConcurrentHashMap<Triple<String, String, SourceSymbol>, LocalSource>()

    init {
        val folders = storagePreferences.extraLocalFolders
        // Added before they were numbered, with the newest first
        if (folders.get().values.any { it.isBlank() }) {
            folders.getAndSet { saved ->
                saved.keys.reversed().fold(saved) { named, folder ->
                    if (named.getValue(folder).isBlank()) named + (folder to numberedName(named)) else named
                }
            }
        }
    }

    fun subscribe(): Flow<List<LocalSource>> = combine(
        storagePreferences.extraLocalFolders.changes(),
        storagePreferences.extraLocalFolderIcons.changes(),
        ::from,
    )

    fun get(id: Long): LocalSource? = from(
        storagePreferences.extraLocalFolders.get(),
        storagePreferences.extraLocalFolderIcons.get(),
    ).find { it.id == id }

    fun add(folder: String) {
        storagePreferences.extraLocalFolders.getAndSet { mapOf(folder to numberedName(it)) + it }
    }

    fun edit(id: Long, name: String, symbol: SourceSymbol) {
        val folder = storagePreferences.extraLocalFolders.get().keys.find { localFolderId(it) == id } ?: return
        edit(folder, name, symbol)
    }

    /** An empty [name] gives the folder a numbered one again. */
    fun edit(folder: String, name: String, symbol: SourceSymbol) {
        storagePreferences.extraLocalFolderIcons.getAndSet { it + (folder to symbol) }
        storagePreferences.extraLocalFolders.getAndSet {
            it + (folder to name.ifBlank { numberedName(it - folder) })
        }
    }

    fun remove(id: Long) {
        storagePreferences.extraLocalFolders.get().keys.find { localFolderId(it) == id }?.let(::remove)
    }

    fun remove(folder: String) {
        storagePreferences.extraLocalFolders.getAndSet { it - folder }
        storagePreferences.extraLocalFolderIcons.getAndSet { it - folder }
    }

    private fun numberedName(folders: Map<String, String>): String =
        numberedName(context.stringResource(MR.strings.local_source), folders.values)

    private fun from(folders: Map<String, String>, icons: Map<String, SourceSymbol>): List<LocalSource> =
        listOf(main) + folders.map { (folder, name) ->
            val symbol = icons[folder] ?: SourceSymbol.FOLDER
            extra.getOrPut(Triple(folder, name, symbol)) {
                create(localFolderId(folder), name, path = getPath(folder), symbol) {
                    // Missing while its SD card is out
                    UniFile.fromUri(context, folder.toUri())?.takeIf { it.exists() }
                }
            }
        }

    private fun getPath(folder: String) = UniFile.fromUri(context, folder.toUri())?.displayablePath ?: folder

    private fun create(
        id: Long,
        name: String,
        path: String?,
        symbol: SourceSymbol,
        getFolder: () -> UniFile?,
    ): LocalSource {
        val fileSystem = LocalSourceFileSystem(getFolder)
        return LocalSource(
            context = context,
            fileSystem = fileSystem,
            coverManager = LocalCoverManager(context, fileSystem),
            xml = xml,
            orderPreference = storagePreferences.localOrder,
            id = id,
            name = name,
            path = path,
            symbol = symbol,
        )
    }
}

/** The [name] with the first number that isn't [taken], from 2 as the source of the storage location is the first. */
fun numberedName(name: String, taken: Collection<String>): String =
    generateSequence(2) { it + 1 }.map { "$name $it" }.first { it !in taken }
