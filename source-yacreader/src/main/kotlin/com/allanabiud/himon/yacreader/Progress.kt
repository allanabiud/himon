package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.ReadingState
import com.allanabiud.himon.source.model.SourceIssue
import kotlin.time.Instant

class Progress(private val api: YacReaderApi) {

    suspend fun get(folderPath: String, issues: List<SourceIssue>): List<IssueProgress> {
        val comics = getComics(folderPath)
        return issues.mapNotNull { issue ->
            comics[issue.key]?.let { comic ->
                IssueProgress(
                    issue = issue,
                    state = when {
                        comic.read -> ReadingState.Finished
                        comic.pageIndex > 0 -> ReadingState.OnPage(comic.pageIndex)
                        else -> ReadingState.Unread
                    },
                    readAt = comic.lastTimeOpened.takeIf { it > 0 }?.let { Instant.fromEpochSeconds(it) },
                )
            }
        }
    }

    suspend fun set(folderPath: String, progress: List<IssueProgress>) {
        val comics = getComics(folderPath)
        progress.forEach {
            val path = it.issue.key
            val comic = comics[path] ?: return@forEach
            when (val state = it.state) {
                // The server keeps the page of a comic that's marked as unread but wasn't read to the end
                ReadingState.Unread -> when {
                    comic.read -> api.setRead(path, false)
                    comic.pageIndex > 0 -> api.setPage(path, 0)
                }
                is ReadingState.OnPage -> {
                    // Marking it as unread also resets the page
                    if (comic.read) api.setRead(path, false)
                    api.setPage(path, state.index)
                }
                ReadingState.Finished -> if (!comic.read) api.setRead(path, true)
            }
        }
    }

    private suspend fun getComics(folderPath: String): Map<String, Item> =
        api.getComics(folderPath).associateBy { comicPath(folderPath, it) }
}
