package app.himon.data.backup.create.creators

import app.himon.core.common.preference.Preference
import app.himon.core.common.preference.PreferenceStore
import app.himon.data.backup.models.BackupPreference
import app.himon.data.backup.models.BackupSourcePreferences
import app.himon.data.backup.models.BooleanPreferenceValue
import app.himon.data.backup.models.FloatPreferenceValue
import app.himon.data.backup.models.IntPreferenceValue
import app.himon.data.backup.models.LongPreferenceValue
import app.himon.data.backup.models.StringPreferenceValue
import app.himon.data.backup.models.StringSetPreferenceValue
import app.himon.domain.source.service.SourceManager
import app.himon.extension.util.ExtensionSourceContext
import app.himon.source.Setting
import dev.zacsweers.metro.Inject

@Inject
class PreferenceBackupCreator(
    private val sourceManager: SourceManager,
    private val preferenceStore: PreferenceStore,
    private val extensionSourceContext: ExtensionSourceContext,
) {

    fun createApp(includePrivatePreferences: Boolean): List<BackupPreference> {
        return preferenceStore.getAll().toBackupPreferences()
            .withPrivatePreferences(includePrivatePreferences)
    }

    suspend fun createSource(includePrivatePreferences: Boolean): List<BackupSourcePreferences> {
        return sourceManager.getOnlineSources()
            .map { source ->
                val secrets = source.settings.filter { it is Setting.Text && it.isSecret }.map { it.key }
                BackupSourcePreferences(
                    extensionSourceContext.getPreferencesName(source.id),
                    extensionSourceContext.getPreferences(source.id).all
                        .filterKeys { includePrivatePreferences || it !in secrets }
                        .toBackupPreferences()
                        .withPrivatePreferences(includePrivatePreferences),
                )
            }
            .filter { it.prefs.isNotEmpty() }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, *>.toBackupPreferences(): List<BackupPreference> {
        return this
            .filterKeys { !Preference.isAppState(it) }
            .mapNotNull { (key, value) ->
                when (value) {
                    is Int -> BackupPreference(key, IntPreferenceValue(value))
                    is Long -> BackupPreference(key, LongPreferenceValue(value))
                    is Float -> BackupPreference(key, FloatPreferenceValue(value))
                    is String -> BackupPreference(key, StringPreferenceValue(value))
                    is Boolean -> BackupPreference(key, BooleanPreferenceValue(value))
                    is Set<*> -> (value as? Set<String>)?.let {
                        BackupPreference(key, StringSetPreferenceValue(it))
                    }
                    else -> null
                }
            }
    }

    private fun List<BackupPreference>.withPrivatePreferences(include: Boolean) =
        if (include) {
            this
        } else {
            this.filter { !Preference.isPrivate(it.key) }
        }
}
