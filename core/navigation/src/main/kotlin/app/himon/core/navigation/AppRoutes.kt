package app.himon.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data class WebViewRoute(
    val url: String,
    val initialTitle: String? = null,
) : NavKey

@Serializable
data class SeriesNotesRoute(val seriesId: Long) : NavKey

@Serializable
data class SeriesRoute(
    val seriesId: Long,
    val fromSource: Boolean = false,
) : NavKey

@Serializable
data class GlobalSearchRoute(
    val searchQuery: String = "",
    val extensionFilter: String? = null,
) : NavKey

@Serializable
data object UpdatesRoute : NavKey

@Serializable
data object HistoryRoute : NavKey

@Serializable
data class BrowseSourceRoute(
    val sourceId: Long,
    val searchQuery: String? = null,
) : NavKey

@Serializable
data class ExtensionDetailsRoute(val pkgName: String) : NavKey

@Serializable
data object ExtensionFilterRoute : NavKey

@Serializable
data class MigrateSeriesRoute(val sourceId: Long) : NavKey

@Serializable
data class MigrateSearchRoute(val seriesId: Long) : NavKey

@Serializable
data class MigrateSourceSearchRoute(
    val currentSeriesId: Long,
    val sourceId: Long,
    val query: String?,
) : NavKey

@Serializable
data class MigrationConfigRoute(val seriesIds: Collection<Long>) : NavKey {
    constructor(seriesId: Long) : this(listOf(seriesId))
}

@Serializable
data class MigrationListRoute(
    val seriesIds: Collection<Long>,
    val extraSearchQuery: String?,
) : NavKey

@Serializable
data object SourcesFilterRoute : NavKey

@Serializable
data class SourcePreferencesRoute(val sourceId: Long) : NavKey

@Serializable
data object CategoryRoute : NavKey

@Serializable
data object DownloadQueueRoute : NavKey

@Serializable
data class NewUpdateRoute(
    val versionName: String,
    val changelogInfo: String,
    val releaseLink: String,
    val downloadLink: String,
) : NavKey

@Serializable
data object OnboardingRoute : NavKey

@Serializable
data object StatsRoute : NavKey

@Serializable
data object AboutRoute : NavKey

@Serializable
data object AppLanguageRoute : NavKey

@Serializable
data object BackupSchemaRoute : NavKey {
    const val TITLE = "Backup file schema"
}

@Serializable
data object ClearDatabaseRoute : NavKey

@Serializable
data object CreateBackupRoute : NavKey

@Serializable
data object DebugInfoRoute : NavKey

@Serializable
data object ExtensionStoresRoute : NavKey

@Serializable
data object OpenSourceLicensesRoute : NavKey

@Serializable
data class RestoreBackupRoute(val uri: String) : NavKey

@Serializable
data object SettingsSearchRoute : NavKey

@Serializable
data object WorkerInfoRoute : NavKey {
    const val TITLE = "Worker info"
}
