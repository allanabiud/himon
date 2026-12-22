package eu.kanade.tachiyomi.source.model

/**
 * How far a chapter has been read.
 *
 * @param page the index of the last page read, starting from 0.
 * @param read whether the chapter has been finished. If it hasn't and [page] is 0, it's unread.
 * @param readAt when the progress was made, in milliseconds since the epoch, or 0 if unknown.
 */
class ReadingProgress(
    val chapter: SChapter,
    val page: Int,
    val read: Boolean,
    val readAt: Long,
)
