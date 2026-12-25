package com.allanabiud.himon.local

import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * The id of the source for an added [folder], the same one if it's removed and added again.
 *
 * It's negative, which the ids of extensions never are, so that a series is known to be local by its source id alone.
 */
internal fun localFolderId(folder: String): Long {
    val digest = MessageDigest.getInstance("MD5").digest(folder.toByteArray())
    return ByteBuffer.wrap(digest).getLong() or Long.MIN_VALUE
}

/** Where -1 stands for no source. */
internal fun isLocalId(id: Long): Boolean = id == LocalSource.ID || id < -1
