package com.allanabiud.himon.data.source

import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.network.ProgressListener
import com.allanabiud.himon.network.awaitSuccess
import com.allanabiud.himon.network.newCachelessCallWithProgress
import com.allanabiud.himon.source.Source
import okhttp3.Response

fun Source.isLocalOrStub(): Boolean = isLocal() || this is StubSource

/** Whether it reads from a server. */
fun Source.isOnline(): Boolean = !isLocalOrStub()

/**
 * Loads the image of a page or issue.
 *
 * @param existingSize how much of it is already saved, for sources that can continue from there.
 */
suspend fun Source.fetchImage(imageUrl: String, listener: ProgressListener, existingSize: Long = 0L): Response =
    client.newCachelessCallWithProgress(imageRequest(imageUrl), listener, existingSize).awaitSuccess()
