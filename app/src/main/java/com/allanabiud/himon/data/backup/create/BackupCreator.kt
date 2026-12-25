package com.allanabiud.himon.data.backup.create

import android.content.Context
import android.net.Uri
import com.allanabiud.himon.BuildConfig
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.backup.BackupFileValidator
import com.allanabiud.himon.data.backup.BackupWriter
import com.allanabiud.himon.data.backup.create.creators.CategoriesBackupCreator
import com.allanabiud.himon.data.backup.create.creators.ExtensionStoresBackupCreator
import com.allanabiud.himon.data.backup.create.creators.PreferenceBackupCreator
import com.allanabiud.himon.data.backup.create.creators.SeriesBackupCreator
import com.allanabiud.himon.data.backup.create.creators.SourcesBackupCreator
import com.allanabiud.himon.data.backup.models.Backup
import com.allanabiud.himon.data.backup.models.BackupCategory
import com.allanabiud.himon.data.backup.models.BackupExtensionStore
import com.allanabiud.himon.data.backup.models.BackupPreference
import com.allanabiud.himon.data.backup.models.BackupSeries
import com.allanabiud.himon.data.backup.models.BackupSource
import com.allanabiud.himon.data.backup.models.BackupSourcePreferences
import com.allanabiud.himon.domain.backup.service.BackupPreferences
import com.allanabiud.himon.domain.series.interactor.GetFavorites
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import com.allanabiud.himon.i18n.MR
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import okio.buffer
import okio.gzip
import okio.sink
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Clock

@AssistedInject
class BackupCreator(
    @Assisted private val isAutoBackup: Boolean,
    private val context: Context,
    private val parser: ProtoBuf,
    private val getFavorites: GetFavorites,
    private val backupPreferences: BackupPreferences,
    private val seriesRepository: SeriesRepository,
    private val categoriesBackupCreator: CategoriesBackupCreator,
    private val seriesBackupCreator: SeriesBackupCreator,
    private val preferenceBackupCreator: PreferenceBackupCreator,
    private val extensionStoresBackupCreator: ExtensionStoresBackupCreator,
    private val sourcesBackupCreator: SourcesBackupCreator,
    private val backupFileValidator: BackupFileValidator,
) {
    @AssistedFactory
    fun interface Factory {
        fun create(isAutoBackup: Boolean): BackupCreator
    }

    suspend fun backup(uri: Uri, options: BackupOptions): String {
        var file: UniFile? = null
        try {
            file = if (isAutoBackup) {
                // Get dir of file and create
                val dir = UniFile.fromUri(context, uri)

                // Delete older backups
                dir?.listFiles { _, filename -> FILENAME_REGEX.matches(filename) }
                    .orEmpty()
                    .sortedByDescending { it.name }
                    .drop(MAX_AUTO_BACKUPS - 1)
                    .forEach { it.delete() }

                // Create new file to place backup
                dir?.createFile(getFilename())
            } else {
                UniFile.fromUri(context, uri)
            }

            if (file == null || !file.isFile) {
                throw IllegalStateException(context.stringResource(MR.strings.create_backup_file_error))
            }

            val nonFavoriteSeries = if (options.readEntries) {
                seriesRepository.getReadSeriesNotInLibrary()
            } else {
                emptyList()
            }
            val backupSeries = backupSeriesList(getFavorites.await() + nonFavoriteSeries, options)

            file.openOutputStream()
                .also {
                    // Force overwrite old file
                    (it as? FileOutputStream)?.channel?.truncate(0)
                }
                .sink().gzip().buffer().use {
                    val writer = BackupWriter(it, parser)
                    val sourceIds = mutableSetOf<Long>()
                    backupSeries.collect { series ->
                        writer.writeEntry(series)
                        sourceIds += series.source
                    }
                    writer.writeMetadata(
                        Backup(
                            backupSeries = emptyList(),
                            backupCategories = backupCategories(options),
                            backupSources = backupSources(sourceIds),
                            backupPreferences = backupAppPreferences(options),
                            backupExtensionStores = backupExtensionStores(options),
                            backupSourcePreferences = backupSourcePreferences(options),
                        ),
                    )
                    if (writer.isEmpty) {
                        throw IllegalStateException(context.stringResource(MR.strings.empty_backup_error))
                    }
                }
            val fileUri = file.uri

            // Make sure it's a valid backup file
            backupFileValidator.validate(fileUri)

            if (isAutoBackup) {
                backupPreferences.lastAutoBackupTimestamp.set(Clock.System.now().toEpochMilliseconds())
            }

            return fileUri.toString()
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            file?.delete()
            throw e
        }
    }

    private suspend fun backupCategories(options: BackupOptions): List<BackupCategory> {
        if (!options.categories) return emptyList()

        return categoriesBackupCreator()
    }

    private fun backupSeriesList(seriesList: List<Series>, options: BackupOptions): Flow<BackupSeries> {
        if (!options.libraryEntries) return emptyFlow()

        return seriesBackupCreator(seriesList, options)
    }

    private suspend fun backupSources(sourceIds: Set<Long>): List<BackupSource> {
        return sourcesBackupCreator(sourceIds)
    }

    private fun backupAppPreferences(options: BackupOptions): List<BackupPreference> {
        if (!options.appSettings) return emptyList()

        return preferenceBackupCreator.createApp(includePrivatePreferences = options.privateSettings)
    }

    private suspend fun backupExtensionStores(options: BackupOptions): List<BackupExtensionStore> {
        if (!options.extensionStores) return emptyList()

        return extensionStoresBackupCreator()
    }

    private suspend fun backupSourcePreferences(options: BackupOptions): List<BackupSourcePreferences> {
        if (!options.sourceSettings) return emptyList()

        return preferenceBackupCreator.createSource(includePrivatePreferences = options.privateSettings)
    }

    companion object {
        private const val MAX_AUTO_BACKUPS: Int = 4
        private val FILENAME_REGEX = """${BuildConfig.APPLICATION_ID}_\d{4}-\d{2}-\d{2}_\d{2}-\d{2}.tachibk""".toRegex()

        fun getFilename(): String {
            val date = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.ENGLISH).format(Date())
            return "${BuildConfig.APPLICATION_ID}_$date.tachibk"
        }
    }
}
