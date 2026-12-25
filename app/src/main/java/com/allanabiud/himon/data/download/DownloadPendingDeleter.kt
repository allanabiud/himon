package com.allanabiud.himon.data.download

import android.content.Context
import androidx.core.content.edit
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Class used to keep a list of issues for future deletion.
 *
 * @param context the application context.
 */
@Inject
@SingleIn(AppScope::class)
class DownloadPendingDeleter(
    context: Context,
    private val json: Json,
) {

    /**
     * Preferences used to store the list of issues to delete.
     */
    private val preferences by lazy { context.getSharedPreferences("issues_to_delete", Context.MODE_PRIVATE) }

    /**
     * Last added issue, used to avoid decoding from the preference too often.
     */
    private var lastAddedEntry: Entry? = null

    /**
     * Adds a list of issues for future deletion.
     *
     * @param issues the issues to be deleted.
     * @param series the series of the issues.
     */
    @Synchronized
    fun addIssues(issues: List<Issue>, series: Series) {
        val lastEntry = lastAddedEntry

        val newEntry = if (lastEntry != null && lastEntry.series.id == series.id) {
            // Append new issues
            val newIssues = lastEntry.issues.addUniqueById(issues)

            // If no issues were added, do nothing
            if (newIssues.size == lastEntry.issues.size) return

            // Last entry matches the series, reuse it to avoid decoding json from preferences
            lastEntry.copy(issues = newIssues)
        } else {
            val existingEntry = preferences.getString(series.id.toString(), null)
            if (existingEntry != null) {
                // Existing entry found on preferences, decode json and add the new issue
                val savedEntry = json.decodeFromString<Entry>(existingEntry)

                // Append new issues
                val newIssues = savedEntry.issues.addUniqueById(issues)

                // If no issues were added, do nothing
                if (newIssues.size == savedEntry.issues.size) return

                savedEntry.copy(issues = newIssues)
            } else {
                // No entry has been found yet, create a new one
                Entry(issues.map { it.toEntry() }, series.toEntry())
            }
        }

        // Save current state
        val json = json.encodeToString(newEntry)
        preferences.edit {
            putString(newEntry.series.id.toString(), json)
        }
        lastAddedEntry = newEntry
    }

    /**
     * Returns the list of issues to be deleted grouped by its series.
     *
     * Note: the returned list of series and issues only contain basic information needed by the
     * downloader, so don't use them for anything else.
     */
    @Synchronized
    fun getPendingIssues(): Map<Series, List<Issue>> {
        val entries = decodeAll()
        preferences.edit {
            clear()
        }
        lastAddedEntry = null

        return entries.associate { (issues, series) ->
            series.toModel() to issues.map { it.toModel() }
        }
    }

    /**
     * Decodes all the issues from preferences.
     */
    private fun decodeAll(): List<Entry> {
        return preferences.all.values.mapNotNull { rawEntry ->
            try {
                (rawEntry as? String)?.let { json.decodeFromString<Entry>(it) }
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Returns a copy of issue entries ensuring no duplicates by issue id.
     */
    private fun List<IssueEntry>.addUniqueById(issues: List<Issue>): List<IssueEntry> {
        val newList = toMutableList()
        for (issue in issues) {
            if (none { it.id == issue.id }) {
                newList.add(issue.toEntry())
            }
        }
        return newList
    }

    /**
     * Returns a series entry from a series model.
     */
    private fun Series.toEntry() = SeriesEntry(id, url, title, source)

    /**
     * Returns an issue entry from an issue model.
     */
    private fun Issue.toEntry() = IssueEntry(id, url, name, scanlator)

    /**
     * Returns a series model from a series entry.
     */
    private fun SeriesEntry.toModel() = Series.create().copy(
        url = url,
        title = title,
        source = source,
        id = id,
    )

    /**
     * Returns an issue model from an issue entry.
     */
    private fun IssueEntry.toModel() = Issue.create().copy(
        id = id,
        url = url,
        name = name,
        scanlator = scanlator,
    )

    /**
     * Class used to save an entry of issues with their series into preferences.
     */
    @Serializable
    private data class Entry(
        val issues: List<IssueEntry>,
        val series: SeriesEntry,
    )

    /**
     * Class used to save an entry for an issue into preferences.
     */
    @Serializable
    private data class IssueEntry(
        val id: Long,
        val url: String,
        val name: String,
        val scanlator: String? = null,
    )

    /**
     * Class used to save an entry for a series into preferences.
     */
    @Serializable
    private data class SeriesEntry(
        val id: Long,
        val url: String,
        val title: String,
        val source: Long,
    )
}
