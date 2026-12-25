package com.allanabiud.himon.presentation.more.stats

import androidx.compose.runtime.Immutable
import com.allanabiud.himon.presentation.more.stats.data.StatsData

sealed interface StatsScreenState {
    @Immutable
    data object Loading : StatsScreenState

    @Immutable
    data class Success(
        val overview: StatsData.Overview,
        val titles: StatsData.Titles,
        val issues: StatsData.Issues,
    ) : StatsScreenState
}
