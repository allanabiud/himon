package com.allanabiud.himon.source.model

import kotlin.time.Instant

/**
 * @property readAt when the progress was made, or null if unknown.
 */
class IssueProgress(val issue: SourceIssue, val state: ReadingState, val readAt: Instant?)

sealed interface ReadingState {

    data object Unread : ReadingState

    /**
     * @property index starts from 0.
     */
    data class OnPage(val index: Int) : ReadingState

    data object Finished : ReadingState
}
