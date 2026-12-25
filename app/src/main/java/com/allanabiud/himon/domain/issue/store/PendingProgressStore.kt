package com.allanabiud.himon.domain.issue.store

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

/**
 * The issues whose progress still has to be sent to their source, with the time it was made.
 */
@Inject
@SingleIn(AppScope::class)
class PendingProgressStore(context: Context) {

    private val preferences by lazy { context.getSharedPreferences("progress_queue", Context.MODE_PRIVATE) }

    @Synchronized
    fun add(issueIds: List<Long>, readAt: Instant) {
        preferences.edit {
            issueIds.forEach { putLong(it.toString(), readAt.toEpochMilliseconds()) }
        }
    }

    /**
     * Removes the given entries, except those that got newer progress since they were read from here.
     */
    @Synchronized
    fun remove(entries: Map<Long, Instant>) {
        val current = getAll()
        preferences.edit {
            entries.forEach { (issueId, readAt) ->
                if (current[issueId] == readAt) remove(issueId.toString())
            }
        }
    }

    fun getAll(): Map<Long, Instant> {
        return preferences.all.entries.associate { (issueId, readAt) ->
            issueId.toLong() to Instant.fromEpochMilliseconds(readAt as Long)
        }
    }
}
