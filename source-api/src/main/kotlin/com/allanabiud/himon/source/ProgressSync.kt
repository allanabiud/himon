package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries

/**
 * A [Source] that keeps the user's reading progress.
 *
 * Himon decides whether its own progress or the source's is newer, so implementations only load and save it.
 */
interface ProgressSync {

    /** Issues the source knows nothing about can be left out. */
    suspend fun getProgress(series: SourceSeries, issues: List<SourceIssue>): List<IssueProgress>

    suspend fun setProgress(series: SourceSeries, progress: List<IssueProgress>)
}
