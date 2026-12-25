package com.allanabiud.himon.domain.series.model

/**
 * The values are the ones saved in the database and in backups.
 */
object SeriesStatus {
    const val UNKNOWN = 0L
    const val ONGOING = 1L
    const val COMPLETED = 2L
    const val LICENSED = 3L
    const val PUBLISHING_FINISHED = 4L
    const val CANCELLED = 5L
    const val ON_HIATUS = 6L
}
