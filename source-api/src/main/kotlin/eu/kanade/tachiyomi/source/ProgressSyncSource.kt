package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.source.model.ReadingProgress
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

/**
 * A source that keeps the user's reading progress, such as a self-hosted server.
 *
 * Only Himon has this interface, so an extension implementing it doesn't load in other apps.
 */
interface ProgressSyncSource : Source {

    /**
     * Returns the progress the source has for the given chapters. Chapters it knows nothing about can be left out.
     *
     * Called when the manga or one of its chapters is opened, so it should take as few requests as possible.
     */
    suspend fun getReadingProgress(manga: SManga, chapters: List<SChapter>): List<ReadingProgress>

    /**
     * Saves the given progress to the source.
     *
     * Progress made offline is sent later, and all of it is sent again if this throws.
     */
    suspend fun updateReadingProgress(manga: SManga, progress: List<ReadingProgress>)
}
