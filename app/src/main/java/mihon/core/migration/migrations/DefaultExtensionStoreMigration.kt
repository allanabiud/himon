package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.service.SourcePreferences
import logcat.LogPriority
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import mihon.domain.extension.model.ExtensionStore
import mihon.domain.extension.repository.ExtensionStoreRepository
import tachiyomi.core.common.util.system.logcat

/**
 * Adds Himon's own extension store once, so it stays away if the user removes it.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class DefaultExtensionStoreMigration(
    private val sourcePreferences: SourcePreferences,
    private val repository: ExtensionStoreRepository,
) : Migration {
    // New installs only run the migrations that always run
    override val version: Float = Migration.ALWAYS

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (sourcePreferences.defaultExtensionStoreAdded.get()) return true
        try {
            repository.upsert(HIMON_STORE)
            sourcePreferences.defaultExtensionStoreAdded.set(true)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to add the default extension store" }
        }
        return true
    }
}

/** Has to match the store's index, which replaces it once refreshed. */
private val HIMON_STORE = ExtensionStore(
    indexUrl = "https://raw.githubusercontent.com/allanabiud/himon-extensions/main/store/index.json",
    name = "Himon extensions",
    badgeLabel = "Himon",
    signingKey = "c51367a177543818ceb43b981c3a9371d0023abb652939e90d18e2d929029c00",
    contact = ExtensionStore.Contact(
        website = "https://github.com/allanabiud/himon-extensions",
        discord = null,
    ),
    isLegacy = false,
    extensionListUrl = null,
)
