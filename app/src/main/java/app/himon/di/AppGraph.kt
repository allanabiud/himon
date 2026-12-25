package app.himon.di

import android.content.Context
import app.himon.App
import app.himon.core.metro.IsDebugBuild
import app.himon.core.security.PrivacyPreferences
import app.himon.core.security.SecurityPreferences
import app.himon.data.backup.create.BackupCreateWorker
import app.himon.data.backup.restore.BackupRestoreWorker
import app.himon.data.cache.CoverCache
import app.himon.data.cache.IssueCache
import app.himon.data.download.DownloadCache
import app.himon.data.download.DownloadManager
import app.himon.data.download.DownloadWorker
import app.himon.data.library.LibraryUpdateWorker
import app.himon.data.library.MetadataUpdateWorker
import app.himon.data.notification.NotificationReceiver
import app.himon.data.updater.AppUpdateChecker
import app.himon.domain.backup.service.BackupPreferences
import app.himon.domain.base.BasePreferences
import app.himon.domain.category.interactor.GetCategories
import app.himon.domain.category.interactor.ResetCategoryFlags
import app.himon.domain.download.service.DownloadPreferences
import app.himon.domain.extension.interactor.GetExtensionStoreCountAsFlow
import app.himon.domain.extension.interactor.TrustExtension
import app.himon.domain.extension.repository.ExtensionStoreRepository
import app.himon.domain.issue.service.ReadingProgressWorker
import app.himon.domain.library.service.LibraryPreferences
import app.himon.domain.series.interactor.GetFavorites
import app.himon.domain.series.interactor.ResetViewerFlags
import app.himon.domain.source.service.SourceManager
import app.himon.domain.source.service.SourcePreferences
import app.himon.domain.storage.service.StoragePreferences
import app.himon.domain.ui.UiPreferences
import app.himon.extension.ExtensionManager
import app.himon.extension.util.ExtensionInstallActivity
import app.himon.extension.util.ExtensionSourceContext
import app.himon.local.LocalSources
import app.himon.network.NetworkHelper
import app.himon.network.NetworkPreferences
import app.himon.ui.base.delegate.SecureActivityDelegateImpl
import app.himon.ui.main.MainActivity
import app.himon.ui.reader.ReaderActivity
import app.himon.ui.reader.setting.ReaderPreferences
import app.himon.util.CrashLogUtil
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
    fun inject(notificationReceiver: NotificationReceiver)
    fun inject(notificationReceiver: SecureActivityDelegateImpl)
    fun inject(extensionInstallActivity: ExtensionInstallActivity)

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
    val privacyPreferences: PrivacyPreferences
    val securityPreferences: SecurityPreferences
    val downloadPreferences: DownloadPreferences

    val crashLogUtil: CrashLogUtil

    val downloadManager: DownloadManager

    val updateChecker: AppUpdateChecker

    val trustExtension: TrustExtension
    val extensionStoreRepository: ExtensionStoreRepository

    val sourceManager: SourceManager
    val localSources: LocalSources
    val extensionManager: ExtensionManager
    val issueCache: IssueCache
    val coverCache: CoverCache
    val downloadCache: DownloadCache

    val json: Json
    val protoBuf: ProtoBuf
    val xml: XML
    val networkHelper: NetworkHelper
    val extensionSourceContext: ExtensionSourceContext

    val getFavorites: GetFavorites
    val getCategories: GetCategories
    val resetViewerFlags: ResetViewerFlags
    val resetCategoryFlags: ResetCategoryFlags

    val getExtensionStoreCountAsFlow: GetExtensionStoreCountAsFlow

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context, @Provides @IsDebugBuild isDebugBuild: Boolean): AppGraph
    }
}
