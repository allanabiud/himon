package com.allanabiud.himon.domain.source.model

/** How the local sources sort their series. */
enum class LocalOrder(val byDate: Boolean, val isDescending: Boolean) {
    TITLE(byDate = false, isDescending = false),
    TITLE_DESCENDING(byDate = false, isDescending = true),
    OLDEST(byDate = true, isDescending = false),
    NEWEST(byDate = true, isDescending = true),
    ;

    /** What choosing to sort by date or title leads to, which turns around the order there already is. */
    fun choose(byDate: Boolean): LocalOrder {
        val isDescending = if (byDate == this.byDate) !isDescending else byDate
        return entries.first { it.byDate == byDate && it.isDescending == isDescending }
    }
}
