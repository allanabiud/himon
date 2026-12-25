package com.allanabiud.himon.source

/**
 * A [Source] whose settings get a button to look for comics added to the server's disk.
 *
 * Since version 2.
 */
interface LibraryScan {

    /** Returns once the server is done. Throws an exception with a message for the user if it can't scan. */
    suspend fun scanLibrary()
}
