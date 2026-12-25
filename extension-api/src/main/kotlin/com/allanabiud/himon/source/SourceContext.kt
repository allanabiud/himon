package com.allanabiud.himon.source

import okhttp3.OkHttpClient

/**
 * What Himon provides to sources.
 */
interface SourceContext {

    /** Follows the app's network settings. Derive from it with `newBuilder()` to share its connections. */
    val client: OkHttpClient

    /** The saved settings of the source with [sourceId]. */
    fun settings(sourceId: Long): SettingsStore
}

/**
 * Holds the values of a source's [Setting]s, and anything else it needs to keep.
 */
interface SettingsStore {

    fun getString(key: String): String?

    fun getBoolean(key: String, default: Boolean): Boolean

    /** Removes the value if [value] is null. */
    fun putString(key: String, value: String?)

    fun putBoolean(key: String, value: Boolean)
}
