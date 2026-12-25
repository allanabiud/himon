package com.allanabiud.himon.data.backup.create.creators

import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.PreferenceStore
import com.allanabiud.himon.data.backup.models.BackupPreference
import com.allanabiud.himon.data.backup.models.BackupSourcePreferences
import com.allanabiud.himon.data.backup.models.BooleanPreferenceValue
import com.allanabiud.himon.data.backup.models.FloatPreferenceValue
import com.allanabiud.himon.data.backup.models.IntPreferenceValue
import com.allanabiud.himon.data.backup.models.LongPreferenceValue
import com.allanabiud.himon.data.backup.models.StringPreferenceValue
import com.allanabiud.himon.data.backup.models.StringSetPreferenceValue
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.extension.util.ExtensionSourceContext
import com.allanabiud.himon.source.Setting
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
