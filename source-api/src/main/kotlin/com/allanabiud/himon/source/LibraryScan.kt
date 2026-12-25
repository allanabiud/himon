package com.allanabiud.himon.source

/**
 * A [Source] that can look for comics added to its server's disk.
 */
interface LibraryScan {

    /** Returns once the server is done. Throws an exception with a message for the user if it can't scan. */
    suspend fun scanLibrary()
}
