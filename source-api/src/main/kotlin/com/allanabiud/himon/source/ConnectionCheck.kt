package com.allanabiud.himon.source

/**
 * A [Source] on a server, whose address can be tested.
 */
interface ConnectionCheck {

    /** Throws an exception with a message for the user if the server can't be used. */
    suspend fun checkConnection(): ServerContent
}

data class ServerContent(val libraries: Int, val comics: Int)
