package app.himon.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.himon.feature.migration.config.MigrationConfigScreen
import app.himon.feature.migration.list.MigrationListScreen
import app.himon.presentation.more.settings.screen.SettingsAdvancedScreen
import app.himon.presentation.more.settings.screen.SettingsAppearanceScreen
import app.himon.presentation.more.settings.screen.SettingsBrowseScreen
import app.himon.presentation.more.settings.screen.SettingsDataScreen
import app.himon.presentation.more.settings.screen.SettingsDownloadScreen
import app.himon.presentation.more.settings.screen.SettingsLibraryScreen
import app.himon.presentation.more.settings.screen.SettingsMainScreen
import app.himon.presentation.more.settings.screen.SettingsReaderScreen
import app.himon.presentation.more.settings.screen.SettingsSearchScreen
import app.himon.presentation.more.settings.screen.SettingsSecurityScreen
import app.himon.presentation.more.settings.screen.about.AboutScreen
import app.himon.presentation.more.settings.screen.about.OpenSourceLicensesScreen
import app.himon.presentation.more.settings.screen.advanced.ClearDatabaseScreen
import app.himon.presentation.more.settings.screen.appearance.AppLanguageScreen
import app.himon.presentation.more.settings.screen.browse.ExtensionStoresScreen
import app.himon.presentation.more.settings.screen.data.CreateBackupScreen
import app.himon.presentation.more.settings.screen.data.RestoreBackupScreen
import app.himon.presentation.more.settings.screen.debug.BackupSchemaScreen
import app.himon.presentation.more.settings.screen.debug.DebugInfoScreen
import app.himon.presentation.more.settings.screen.debug.WorkerInfoScreen
import app.himon.ui.browse.extension.ExtensionFilterScreen
import app.himon.ui.browse.extension.details.ExtensionDetailsScreen
import app.himon.ui.browse.extension.details.SourcePreferencesScreen
import app.himon.ui.browse.migration.search.MigrateSearchScreen
import app.himon.ui.browse.migration.search.MigrateSourceSearchScreen
import app.himon.ui.browse.migration.series.MigrateSeriesScreen
import app.himon.ui.browse.source.SourcesFilterScreen
import app.himon.ui.browse.source.browse.BrowseSourceScreen
import app.himon.ui.browse.source.globalsearch.GlobalSearchScreen
import app.himon.ui.category.CategoryScreen
import app.himon.ui.download.DownloadQueueScreen
import app.himon.ui.history.HistoryScreen
import app.himon.ui.home.HomeScreen
import app.himon.ui.more.NewUpdateScreen
import app.himon.ui.more.OnboardingScreen
import app.himon.ui.series.SeriesScreen
import app.himon.ui.series.notes.SeriesNotesScreen
import app.himon.ui.stats.StatsScreen
import app.himon.ui.updates.UpdatesScreen
import app.himon.ui.webview.WebViewScreen

fun EntryProviderScope<NavKey>.appEntries() {
    entry<HomeRoute> {
        HomeScreen()
    }
    entry<WebViewRoute> { route ->
        val navigator = LocalNavigator.current
        LocalAssistContentManager.current.Provide(route) {
            WebViewScreen(route, onNavigateUp = navigator::pop)
        }
    }

    entry<SeriesNotesRoute> { route ->
        SeriesNotesScreen(route.seriesId)
    }
    entry<SeriesRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            SeriesScreen(route.seriesId, route.fromSource)
        }
    }

    entry<GlobalSearchRoute> { route ->
        GlobalSearchScreen(route.searchQuery, route.extensionFilter)
    }

    entry<UpdatesRoute> {
        UpdatesScreen()
    }
    entry<HistoryRoute> {
        HistoryScreen()
    }

    entry<BrowseSourceRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            BrowseSourceScreen(route.sourceId, route.searchQuery)
        }
    }
    entry<ExtensionDetailsRoute> { route ->
        ExtensionDetailsScreen(route.pkgName)
    }
    entry<ExtensionFilterRoute> {
        ExtensionFilterScreen()
    }
    entry<MigrateSeriesRoute> { route ->
        MigrateSeriesScreen(route.sourceId)
    }
    entry<MigrateSearchRoute> { route ->
        MigrateSearchScreen(route.seriesId)
    }
    entry<MigrateSourceSearchRoute> { route ->
        MigrateSourceSearchScreen(route.currentSeriesId, route.sourceId, route.query)
    }
    entry<MigrationConfigRoute> { route ->
        MigrationConfigScreen(route.seriesIds)
    }
    entry<MigrationListRoute> { route ->
        MigrationListScreen(route.seriesIds, route.extraSearchQuery)
    }
    entry<SourcesFilterRoute> {
        SourcesFilterScreen()
    }
    entry<SourcePreferencesRoute> { route ->
        SourcePreferencesScreen(route.sourceId)
    }

    entry<CategoryRoute> {
        CategoryScreen()
    }
    entry<DownloadQueueRoute> {
        DownloadQueueScreen()
    }
    entry<NewUpdateRoute>(metadata = TwoPaneSettingsScene.fullScreen()) { route ->
        NewUpdateScreen(
            versionName = route.versionName,
            changelogInfo = route.changelogInfo,
            releaseLink = route.releaseLink,
            downloadLink = route.downloadLink,
        )
    }
    entry<OnboardingRoute> {
        OnboardingScreen()
    }
    entry<SettingsMainScreen>(metadata = TwoPaneSettingsScene.listPane()) {
        SettingsMainScreen.Content()
    }
    entry<StatsRoute> {
        StatsScreen()
    }

    entry<AboutRoute> {
        AboutScreen()
    }
    entry<AppLanguageRoute> {
        AppLanguageScreen()
    }
    entry<BackupSchemaRoute> {
        BackupSchemaScreen()
    }
    entry<ClearDatabaseRoute> {
        ClearDatabaseScreen()
    }
    entry<CreateBackupRoute> {
        CreateBackupScreen()
    }
    entry<DebugInfoRoute> {
        DebugInfoScreen()
    }
    entry<ExtensionStoresRoute> {
        ExtensionStoresScreen()
    }
    entry<OpenSourceLicensesRoute> {
        OpenSourceLicensesScreen()
    }
    entry<RestoreBackupRoute> { route ->
        RestoreBackupScreen(route.uri)
    }
    entry<SettingsSearchRoute> {
        SettingsSearchScreen()
    }
    entry<WorkerInfoRoute> {
        WorkerInfoScreen()
    }

    entry<SettingsAdvancedScreen> {
        SettingsAdvancedScreen.Content()
    }
    entry<SettingsAppearanceScreen> {
        SettingsAppearanceScreen.Content()
    }
    entry<SettingsBrowseScreen> {
        SettingsBrowseScreen.Content()
    }
    entry<SettingsDataScreen> {
        SettingsDataScreen.Content()
    }
    entry<SettingsDownloadScreen> {
        SettingsDownloadScreen.Content()
    }
    entry<SettingsLibraryScreen> {
        SettingsLibraryScreen.Content()
    }
    entry<SettingsReaderScreen> {
        SettingsReaderScreen.Content()
    }
    entry<SettingsSecurityScreen> {
        SettingsSecurityScreen.Content()
    }
}
