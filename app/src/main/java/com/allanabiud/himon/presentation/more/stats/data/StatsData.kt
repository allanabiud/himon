package com.allanabiud.himon.presentation.more.stats.data

sealed interface StatsData {

    data class Overview(
        val librarySeriesCount: Int,
        val completedSeriesCount: Int,
        val totalReadDuration: Long,
    ) : StatsData

    data class Titles(
        val globalUpdateItemCount: Int,
        val startedSeriesCount: Int,
        val localSeriesCount: Int,
    ) : StatsData

    data class Issues(
        val totalIssueCount: Int,
        val readIssueCount: Int,
        val downloadCount: Int,
    ) : StatsData
}
