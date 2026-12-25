package com.allanabiud.himon.source.model

import kotlin.time.Instant

/**
 * An issue as its source describes it.
 *
 * @property key identifies the issue within its source, so it can never change. An address or a path, usually.
 * @property name names its download, so Himon loses track of the download if it changes.
 */
class SourceIssue(val key: String, var name: String) {

    /** Passed to the source's `imageRequest`. Without it, the first page is used. */
    var cover: String? = null

    /** As printed, like `1`, `½` or `Annual 2`. */
    var number: String? = null

    /** Places the issue among the others. Himon works it out from [number] or [name] if it's null. */
    var sortNumber: Double? = null

    var format: IssueFormat = IssueFormat.ISSUE

    var releaseDate: ReleaseDate? = null

    /** When the source got it. */
    var addedAt: Instant? = null

    var pageCount: Int? = null

    /** The user's own, from 1 to 5. The source has to implement `IssueRating`. Since version 2. */
    var rating: Int? = null

    /** Who made this version, to tell translations of the same issue apart. */
    var releaseGroup: String? = null

    /** Anything the source needs again later. The user doesn't see it. */
    var extra: Map<String, String> = emptyMap()
}

/**
 * Comics are often only dated by month or year.
 *
 * @property month starts from 1.
 */
class ReleaseDate(val year: Int, val month: Int? = null, val day: Int? = null)

enum class IssueFormat {
    ISSUE,
    ANNUAL,
    SPECIAL,

    /** A trade paperback, omnibus or other book that collects several issues. */
    COLLECTION,
}

class SeriesUpdate(val series: SourceSeries, val issues: List<SourceIssue>)

/**
 * @property imageUrl passed to the source's `imageRequest`.
 */
class Page(val imageUrl: String)
