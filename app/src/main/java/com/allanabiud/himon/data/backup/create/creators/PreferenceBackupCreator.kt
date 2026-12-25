package com.allanabiud.himon.data.backup.create.creators

import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.PreferenceStore
import com.allanabiud.himon.data.backup.models.BackupPreference
import com.allanabiud.himon.data.backup.models.BooleanPreferenceValue
import com.allanabiud.himon.data.backup.models.FloatPreferenceValue
import com.allanabiud.himon.data.backup.models.IntPreferenceValue
import com.allanabiud.himon.data.backup.models.LongPreferenceValue
import com.allanabiud.himon.data.backup.models.StringPreferenceValue
import com.allanabiud.himon.data.backup.models.StringSetPreferenceValue
import dev.zacsweers.metro.Inject

@Inject
class PreferenceBackupCreator(
    private val preferenceStore: PreferenceStore,
) {

    fun createApp(includePrivatePreferences: Boolean): List<BackupPreference> {
        return preferenceStore.getAll().toBackupPreferences()
            .withPrivatePreferences(includePrivatePreferences)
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
