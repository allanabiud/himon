package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.SourceIssue

/**
 * A [Source] whose issues the user can rate. Their ratings are in [SourceIssue.rating].
 *
 * Since version 2.
 */
interface IssueRating {

    /**
     * @param rating from 1 to 5, or null to remove it.
     */
    suspend fun setRating(issue: SourceIssue, rating: Int?)
}
