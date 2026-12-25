package com.allanabiud.himon.source.model

/**
 * A list of series to browse, like everything or what was added last.
 */
class Listing(val key: String, val name: String)

class SeriesPage(val series: List<SourceSeries>, val hasNextPage: Boolean)
