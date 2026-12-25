package com.allanabiud.himon.domain.issue.model

/**
 * When an issue came out. Comics are often only dated by month or year.
 */
data class ReleaseDate(val year: Int, val month: Int? = null, val day: Int? = null) {

    /** Like `2020`, `2020-05` or `2020-05-01`. */
    override fun toString(): String = listOfNotNull(
        year.toString().padStart(4, '0'),
        month?.toString()?.padStart(2, '0'),
        day?.takeIf { month != null }?.toString()?.padStart(2, '0'),
    )
        .joinToString("-")

    companion object {
        fun parse(date: String): ReleaseDate? {
            val parts = date.split('-').map { it.toIntOrNull() ?: return null }
            return ReleaseDate(parts[0], parts.getOrNull(1), parts.getOrNull(2))
        }
    }
}
