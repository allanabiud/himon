package com.allanabiud.himon.extension.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.allanabiud.himon.network.NetworkHelper
import com.allanabiud.himon.source.SettingsStore
import com.allanabiud.himon.source.SourceContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import okhttp3.OkHttpClient

@Inject
@SingleIn(AppScope::class)
class ExtensionSourceContext(
    private val context: Context,
    private val network: NetworkHelper,
) : SourceContext {

    override val client: OkHttpClient
        get() = network.client

    override fun settings(sourceId: Long): SettingsStore = SharedSettingsStore(getPreferences(sourceId))

    fun getPreferences(sourceId: Long): SharedPreferences = getPreferences(getPreferencesName(sourceId))

    fun getPreferences(name: String): SharedPreferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun getPreferencesName(sourceId: Long): String = "source_$sourceId"
}

private class SharedSettingsStore(private val preferences: SharedPreferences) : SettingsStore {

    override fun getString(key: String): String? = preferences.getString(key, null)

    override fun getBoolean(key: String, default: Boolean): Boolean = preferences.getBoolean(key, default)

    override fun putString(key: String, value: String?) = preferences.edit { putString(key, value) }

    override fun putBoolean(key: String, value: Boolean) = preferences.edit { putBoolean(key, value) }
}
