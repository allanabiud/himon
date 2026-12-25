package com.allanabiud.himon.data.source

import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.domain.source.model.visualName
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.network.ProgressListener
import com.allanabiud.himon.network.awaitSuccess
import com.allanabiud.himon.network.newCachelessCallWithProgress
import com.allanabiud.himon.source.Source
import okhttp3.Response

fun Source.getNameForSeriesInfo(preferences: SourcePreferences): String {
    val enabledLanguages = preferences.enabledLanguages.get()
        .filterNot { it in listOf("all", "other") }
    val hasOneActiveLanguages = enabledLanguages.size == 1
    val isInEnabledLanguages = language in enabledLanguages
    return when {
        // For edge cases where user disables a source they got series of in their library.
        hasOneActiveLanguages && !isInEnabledLanguages -> visualName
        // Hide the language tag when only one language is used.
        hasOneActiveLanguages && isInEnabledLanguages -> name
        else -> visualName
    }
}

fun Source.isLocalOrStub(): Boolean = isLocal() || this is StubSource

/** Whether an installed extension provides it. */
fun Source.isOnline(): Boolean = !isLocalOrStub()

/**
 * Loads the image of a page or issue.
 *
 * @param existingSize how much of it is already saved, for sources that can continue from there.
 */
suspend fun Source.fetchImage(imageUrl: String, listener: ProgressListener, existingSize: Long = 0L): Response =
    client.newCachelessCallWithProgress(imageRequest(imageUrl), listener, existingSize).awaitSuccess()
