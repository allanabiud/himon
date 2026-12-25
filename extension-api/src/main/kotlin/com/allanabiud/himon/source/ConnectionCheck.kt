package com.allanabiud.himon.source

/**
 * A [Source] whose settings get a button to test them.
 */
interface ConnectionCheck {

    /** Throws an exception with a message for the user if the source can't be used. */
    suspend fun checkConnection()
}
