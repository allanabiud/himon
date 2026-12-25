package com.allanabiud.himon.source.model

/**
 * A series as its source describes it. Lists of series only need what they show, the rest is loaded with the issues.
 *
 * @property key identifies the series within its source, so it can never change. An address or a path, usually.
 */
class SourceSeries(val key: String, var title: String) {

    /** Passed to the source's `imageRequest`. */
    var cover: String? = null

    var description: String? = null

    var publisher: String? = null

    var startYear: Int? = null

    var creators: List<Creator> = emptyList()

    /** Whoever appears the most comes first. Since version 2. */
    var characters: List<String> = emptyList()

    /** Since version 2. */
    var teams: List<String> = emptyList()

    var genres: List<String> = emptyList()

    /** Leave it unknown unless the source really says so. */
    var status: SeriesStatus = SeriesStatus.UNKNOWN

    /** How many issues were published, which can be more than the source has. */
    var issueCount: Int? = null

    /** How it opens unless the user chose something else. */
    var readingDirection: ReadingDirection? = null

    /** Anything the source needs again later. The user doesn't see it. */
    var extra: Map<String, String> = emptyMap()
}

class Creator(val name: String, val role: CreatorRole)

enum class CreatorRole {
    WRITER,
    PENCILLER,
    INKER,
    COLORIST,
    LETTERER,
    COVER_ARTIST,
    EDITOR,
    TRANSLATOR,
    OTHER,
}

enum class SeriesStatus {
    UNKNOWN,
    ONGOING,
    FINISHED,
    CANCELLED,
    ON_HIATUS,
}

enum class ReadingDirection {
    LEFT_TO_RIGHT,
    RIGHT_TO_LEFT,
    LONG_STRIP,
}
