package com.allanabiud.himon.di

import android.content.Context
import com.allanabiud.himon.App
import com.allanabiud.himon.core.metro.IsDebugBuild
import com.allanabiud.himon.core.security.SecurityPreferences
import com.allanabiud.himon.data.backup.create.BackupCreateWorker
import com.allanabiud.himon.data.backup.restore.BackupRestoreWorker
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.cache.IssueCache
import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.DownloadWorker
import com.allanabiud.himon.data.library.LibraryUpdateWorker
import com.allanabiud.himon.data.library.MetadataUpdateWorker
import com.allanabiud.himon.data.notification.NotificationReceiver
import com.allanabiud.himon.data.panel.PanelModels
import com.allanabiud.himon.data.panel.PanelModelsWorker
import com.allanabiud.himon.data.source.Servers
import com.allanabiud.himon.data.updater.AppUpdateChecker
import com.allanabiud.himon.domain.backup.service.BackupPreferences
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.ResetCategoryFlags
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.issue.service.ReadingProgressWorker
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetFavorites
import com.allanabiud.himon.domain.series.interactor.ResetViewerFlags
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.domain.storage.service.StoragePreferences
import com.allanabiud.himon.domain.ui.UiPreferences
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.network.NetworkHelper
import com.allanabiud.himon.network.NetworkPreferences
import com.allanabiud.himon.ui.base.delegate.SecureActivityDelegateImpl
import com.allanabiud.himon.ui.main.MainActivity
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.util.CrashLogUtil
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import nl.adaptivity.xmlutil.serialization.XML

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [AppBindings::class],
)
interface AppGraph : ViewModelGraph {
    fun inject(app: App)
    fun inject(mainActivity: MainActivity)
    fun inject(readerActivity: ReaderActivity)
    fun inject(libraryUpdateWorker: LibraryUpdateWorker)
    fun inject(metadataUpdateWorker: MetadataUpdateWorker)
    fun inject(backupRestoreWorker: BackupRestoreWorker)
    fun inject(backupCreateWorker: BackupCreateWorker)
    fun inject(downloadWorker: DownloadWorker)
    fun inject(readingProgressWorker: ReadingProgressWorker)
    fun inject(panelModelsWorker: PanelModelsWorker)
    fun inject(notificationReceiver: NotificationReceiver)
    fun inject(notificationReceiver: SecureActivityDelegateImpl)

    val context: Context

    val viewModelFactory: MetroViewModelFactory

    val basePreferences: BasePreferences
    val uiPreferences: UiPreferences
    val readerPreferences: ReaderPreferences
    val networkPreferences: NetworkPreferences
    val libraryPreferences: LibraryPreferences
    val sourcePreferences: SourcePreferences
    val backupPreferences: BackupPreferences
    val storagePreferences: StoragePreferences
    val securityPreferences: SecurityPreferences
    val downloadPreferences: DownloadPreferences

    val crashLogUtil: CrashLogUtil

    val downloadManager: DownloadManager

    val updateChecker: AppUpdateChecker

    val sourceManager: SourceManager
    val localSources: LocalSources
    val servers: Servers
    val issueCache: IssueCache
    val coverCache: CoverCache
    val downloadCache: DownloadCache
    val panelModels: PanelModels

    val json: Json
    val protoBuf: ProtoBuf
    val xml: XML
    val networkHelper: NetworkHelper

    val getFavorites: GetFavorites
    val getCategories: GetCategories
    val resetViewerFlags: ResetViewerFlags
    val resetCategoryFlags: ResetCategoryFlags

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context, @Provides @IsDebugBuild isDebugBuild: Boolean): AppGraph
    }
}
