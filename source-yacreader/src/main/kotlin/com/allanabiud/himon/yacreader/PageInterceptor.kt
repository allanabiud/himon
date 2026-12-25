package com.allanabiud.himon.yacreader

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * Opens a comic in the server before loading its pages, and waits while the server extracts them.
 *
 * The server keeps one comic open per session, in memory and until the session opens another one. Reusing a few
 * sessions lets the reader load the next comic, or a download run, without filling the server's memory.
 */
class PageInterceptor(
    private val sessionPrefix: String,
    private val retryDelayMillis: Long = 250,
    private val timeoutMillis: Long = 60_000,
) : Interceptor {

    /** Session numbers by the comic they have open, from the least to the most recently used. */
    private val sessions = LinkedHashMap<String, Int>(MAX_SESSIONS, 0.75f, true)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val comicUrl = PAGE_URL.find(request.url.toString())?.groupValues?.get(1) ?: return chain.proceed(request)

        val deadline = System.nanoTime() + timeoutMillis * 1_000_000
        var opened = 0
        while (true) {
            val response = chain.proceed(request.withSession(getSession(chain, comicUrl) { opened++ }))
            when (response.code) {
                HTTP_EXTRACTING -> {
                    response.close()
                    if (chain.call().isCanceled()) throw IOException("Canceled")
                    if (System.nanoTime() > deadline) throw IOException("YACReader took too long to open the comic")
                    Thread.sleep(retryDelayMillis)
                }
                // The session was given to another comic, or the server restarted
                HTTP_NOT_FOUND, HTTP_NO_SESSION -> {
                    if (opened >= MAX_OPENS) return response
                    response.close()
                    synchronized(sessions) { sessions.remove(comicUrl) }
                }
                else -> return response
            }
        }
    }

    private fun getSession(chain: Interceptor.Chain, comicUrl: String, onOpen: () -> Unit): Int {
        synchronized(sessions) {
            sessions[comicUrl]?.let { return it }

            onOpen()
            val session = (0 until MAX_SESSIONS).firstOrNull { it !in sessions.values }
                ?: sessions.entries.first().let { (leastRecent, session) ->
                    sessions.remove(leastRecent)
                    session
                }
            val open = Request.Builder().url("$comicUrl/remote").build().withSession(session)
            chain.proceed(open).use {
                if (!it.isSuccessful) throw IOException("YACReader couldn't open the comic (HTTP ${it.code})")
            }
            sessions[comicUrl] = session
            return session
        }
    }

    private fun Request.withSession(session: Int): Request =
        newBuilder().header("X-Request-Id", "$sessionPrefix-$session").build()

    private companion object {
        val PAGE_URL = Regex("""^(.+/v2/library/\d+/comic/\d+)/page/\d+/remote$""")
        const val MAX_SESSIONS = 3
        const val MAX_OPENS = 3
        const val HTTP_NOT_FOUND = 404
        const val HTTP_EXTRACTING = 412
        const val HTTP_NO_SESSION = 424
    }
}
