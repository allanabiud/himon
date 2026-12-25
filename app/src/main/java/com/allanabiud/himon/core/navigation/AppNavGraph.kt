package com.allanabiud.himon.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.feature.migration.config.MigrationConfigScreen
import com.allanabiud.himon.feature.migration.list.MigrationListScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsAdvancedScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsAppearanceScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsDataScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsDownloadScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsLibraryScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsMainScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsReaderScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsSearchScreen
import com.allanabiud.himon.presentation.more.settings.screen.SettingsSecurityScreen
import com.allanabiud.himon.presentation.more.settings.screen.about.AboutScreen
import com.allanabiud.himon.presentation.more.settings.screen.about.OpenSourceLicensesScreen
import com.allanabiud.himon.presentation.more.settings.screen.advanced.ClearDatabaseScreen
import com.allanabiud.himon.presentation.more.settings.screen.appearance.AppLanguageScreen
import com.allanabiud.himon.presentation.more.settings.screen.data.CreateBackupScreen
import com.allanabiud.himon.presentation.more.settings.screen.data.RestoreBackupScreen
import com.allanabiud.himon.presentation.more.settings.screen.debug.BackupSchemaScreen
import com.allanabiud.himon.presentation.more.settings.screen.debug.DebugInfoScreen
import com.allanabiud.himon.presentation.more.settings.screen.debug.WorkerInfoScreen
import com.allanabiud.himon.ui.browse.migration.search.MigrateSearchScreen
import com.allanabiud.himon.ui.browse.migration.search.MigrateSourceSearchScreen
import com.allanabiud.himon.ui.browse.migration.series.MigrateSeriesScreen
import com.allanabiud.himon.ui.browse.source.ServerScreen
import com.allanabiud.himon.ui.browse.source.browse.BrowseSourceScreen
import com.allanabiud.himon.ui.browse.source.globalsearch.GlobalSearchScreen
import com.allanabiud.himon.ui.category.CategoryScreen
import com.allanabiud.himon.ui.download.DownloadQueueScreen
import com.allanabiud.himon.ui.history.HistoryScreen
import com.allanabiud.himon.ui.home.HomeScreen
import com.allanabiud.himon.ui.more.NewUpdateScreen
import com.allanabiud.himon.ui.more.OnboardingScreen
import com.allanabiud.himon.ui.series.SeriesScreen
import com.allanabiud.himon.ui.series.notes.SeriesNotesScreen
import com.allanabiud.himon.ui.stats.StatsScreen
import com.allanabiud.himon.ui.updates.UpdatesScreen

fun EntryProviderScope<NavKey>.appEntries() {
    entry<HomeRoute> {
        HomeScreen()
    }

    entry<SeriesNotesRoute> { route ->
        SeriesNotesScreen(route.seriesId)
    }
    entry<SeriesRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            SeriesScreen(route.seriesId)
        }
    }

    entry<GlobalSearchRoute> { route ->
        GlobalSearchScreen(route.searchQuery)
    }

    entry<UpdatesRoute> {
        UpdatesScreen()
    }
    entry<HistoryRoute> {
        HistoryScreen()
    }

    entry<BrowseSourceRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            BrowseSourceScreen(route.sourceId, route.searchQuery, route.shelf)
        }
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
    entry<ServerRoute> { route ->
        ServerScreen(ServerKind.valueOf(route.kind), route.serverId)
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
