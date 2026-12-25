package com.allanabiud.himon.domain.library.service

import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.PreferenceStore
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.preference.getEnum
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.library.model.LibrarySort
import com.allanabiud.himon.domain.series.model.Series
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
class LibraryPreferences(
    private val preferenceStore: PreferenceStore,
) {

    val displayMode: Preference<LibraryDisplayMode> = preferenceStore.getObjectFromString(
        "pref_display_mode_library",
        LibraryDisplayMode.default,
        LibraryDisplayMode.Serializer::serialize,
        LibraryDisplayMode.Serializer::deserialize,
    )

    val sortingMode: Preference<LibrarySort> = preferenceStore.getObjectFromString(
        "library_sorting_mode",
        LibrarySort.default,
        LibrarySort.Serializer::serialize,
        LibrarySort.Serializer::deserialize,
    )

    val randomSortSeed: Preference<Int> = preferenceStore.getInt("library_random_sort_seed", 0)

    val portraitColumns: Preference<Int> = preferenceStore.getInt("pref_library_columns_portrait_key", 0)

    val landscapeColumns: Preference<Int> = preferenceStore.getInt("pref_library_columns_landscape_key", 0)

    val lastUpdatedTimestamp: Preference<Long> = preferenceStore.getLong(
        Preference.appStateKey("library_update_last_timestamp"),
        0L,
    )
    val autoUpdateInterval: Preference<Int> = preferenceStore.getInt("pref_library_update_interval_key", 0)

    val autoUpdateDeviceRestrictions: Preference<Set<String>> = preferenceStore.getStringSet(
        "library_update_restriction",
        setOf(
            DEVICE_ONLY_ON_WIFI,
        ),
    )
    val autoUpdateSeriesRestrictions: Preference<Set<String>> = preferenceStore.getStringSet(
        "library_update_series_restriction",
        setOf(
            SERIES_NON_COMPLETED,
        ),
    )

    val autoUpdateMetadata: Preference<Boolean> = preferenceStore.getBoolean("auto_update_metadata", false)

    val showContinueReadingButton: Preference<Boolean> = preferenceStore.getBoolean(
        "display_continue_reading_button",
        false,
    )

    val continueReadingStyle: Preference<ContinueReadingStyle> = preferenceStore.getEnum(
        "display_continue_reading_style",
        ContinueReadingStyle.CARDS,
    )

    val markDuplicateReadIssueAsRead: Preference<Set<String>> = preferenceStore.getStringSet(
        "mark_duplicate_read_issue_read",
        emptySet(),
    )

    // region Filter

    val filterDownloaded: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_library_downloaded_v2",
        TriState.DISABLED,
    )

    val filterUnread: Preference<TriState> = preferenceStore.getEnum("pref_filter_library_unread_v2", TriState.DISABLED)

    val filterStarted: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_library_started_v2",
        TriState.DISABLED,
    )

    val filterBookmarked: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_library_bookmarked_v2",
        TriState.DISABLED,
    )

    val filterCompleted: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_library_completed_v2",
        TriState.DISABLED,
    )

    // endregion

    // region Badges

    val downloadBadge: Preference<Boolean> = preferenceStore.getBoolean("display_download_badge", false)

    val unreadBadge: Preference<Boolean> = preferenceStore.getBoolean("display_unread_badge", true)

    val sourceBadge: Preference<Boolean> = preferenceStore.getBoolean("display_local_badge", true)

    val languageBadge: Preference<Boolean> = preferenceStore.getBoolean("display_language_badge", false)

    val newShowUpdatesCount: Preference<Boolean> = preferenceStore.getBoolean("library_show_updates_count", true)
    val newUpdatesCount: Preference<Int> = preferenceStore.getInt(
        Preference.appStateKey("library_unseen_updates_count"),
        0,
    )

    // endregion

    // region Category

    val defaultCategory: Preference<Int> = preferenceStore.getInt(DEFAULT_CATEGORY_PREF_KEY, -1)

    val lastUsedCategory: Preference<Int> = preferenceStore.getInt(Preference.appStateKey("last_used_category"), 0)

    val categoryTabs: Preference<Boolean> = preferenceStore.getBoolean("display_category_tabs", true)

    val categoryNumberOfItems: Preference<Boolean> = preferenceStore.getBoolean("display_number_of_items", false)

    val categorizedDisplaySettings: Preference<Boolean> = preferenceStore.getBoolean("categorized_display", false)

    val updateCategories: Preference<Set<String>> = preferenceStore.getStringSet(
        LIBRARY_UPDATE_CATEGORIES_PREF_KEY,
        emptySet(),
    )

    val updateCategoriesExclude: Preference<Set<String>> = preferenceStore.getStringSet(
        LIBRARY_UPDATE_CATEGORIES_EXCLUDE_PREF_KEY,
        emptySet(),
    )

    // endregion

    // region Issue

    val filterIssueByRead: Preference<Long> = preferenceStore.getLong(
        "default_issue_filter_by_read",
        Series.SHOW_ALL,
    )

    val filterIssueByDownloaded: Preference<Long> = preferenceStore.getLong(
        "default_issue_filter_by_downloaded",
        Series.SHOW_ALL,
    )

    val filterIssueByBookmarked: Preference<Long> = preferenceStore.getLong(
        "default_issue_filter_by_bookmarked",
        Series.SHOW_ALL,
    )

    // and upload date
    val sortIssueBySourceOrNumber: Preference<Long> = preferenceStore.getLong(
        "default_issue_sort_by_source_or_number",
        Series.ISSUE_SORTING_NUMBER,
    )

    val displayIssueByNameOrNumber: Preference<Long> = preferenceStore.getLong(
        "default_issue_display_by_name_or_number",
        Series.ISSUE_DISPLAY_NAME,
    )

    val issueLayout: Preference<Long> = preferenceStore.getLong(
        "default_issue_layout",
        Series.ISSUE_LAYOUT_COMFORTABLE_GRID,
    )

    val portraitIssueColumns: Preference<Int> = preferenceStore.getInt("pref_issue_grid_columns", 2)

    val landscapeIssueColumns: Preference<Int> = preferenceStore.getInt("pref_issue_grid_columns_landscape", 0)

    val sortIssueByAscendingOrDescending: Preference<Long> = preferenceStore.getLong(
        "default_issue_sort_by_ascending_or_descending",
        Series.ISSUE_SORT_ASC,
    )

    fun setIssueSettingsDefault(series: Series) {
        filterIssueByRead.set(series.unreadFilterRaw)
        filterIssueByDownloaded.set(series.downloadedFilterRaw)
        filterIssueByBookmarked.set(series.bookmarkedFilterRaw)
        sortIssueBySourceOrNumber.set(series.sorting)
        displayIssueByNameOrNumber.set(series.displayMode)
        issueLayout.set(series.issueLayout)
        sortIssueByAscendingOrDescending.set(
            if (series.sortDescending()) Series.ISSUE_SORT_DESC else Series.ISSUE_SORT_ASC,
        )
    }

    val autoClearIssueCache: Preference<Boolean> = preferenceStore.getBoolean("auto_clear_issue_cache", false)

    val hideMissingIssues: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_hide_missing_issue_indicators",
        false,
    )

    val loadIssueCoversOnlyOverWifi: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_load_issue_covers_only_over_wifi",
        true,
    )
    // endregion

    // region Swipe Actions

    val swipeToStartAction: Preference<IssueSwipeAction> = preferenceStore.getEnum(
        "pref_issue_swipe_end_action",
        IssueSwipeAction.ToggleBookmark,
    )

    val swipeToEndAction: Preference<IssueSwipeAction> = preferenceStore.getEnum(
        "pref_issue_swipe_start_action",
        IssueSwipeAction.ToggleRead,
    )

    val updateSeriesTitles: Preference<Boolean> = preferenceStore.getBoolean("pref_update_library_series_titles", false)

    val disallowNonAsciiFilenames: Preference<Boolean> = preferenceStore.getBoolean(
        "disallow_non_ascii_filenames",
        false,
    )
    val enableIssueNameHash: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_enable_issue_name_hash",
        false,
    )

    // endregion

    enum class IssueSwipeAction {
        ToggleRead,
        ToggleBookmark,
        Download,
        Disabled,
    }

    companion object {
        const val DEVICE_ONLY_ON_WIFI = "wifi"
        const val DEVICE_NETWORK_NOT_METERED = "network_not_metered"
        const val DEVICE_CHARGING = "ac"

        const val SERIES_NON_COMPLETED = "series_ongoing"
        const val SERIES_HAS_UNREAD = "series_fully_read"
        const val SERIES_NON_READ = "series_started"

        const val MARK_DUPLICATE_ISSUE_READ_NEW = "new"
        const val MARK_DUPLICATE_ISSUE_READ_EXISTING = "existing"

        const val DEFAULT_CATEGORY_PREF_KEY = "default_category"
        private const val LIBRARY_UPDATE_CATEGORIES_PREF_KEY = "library_update_categories"
        private const val LIBRARY_UPDATE_CATEGORIES_EXCLUDE_PREF_KEY = "library_update_categories_exclude"
        val categoryPreferenceKeys = setOf(
            DEFAULT_CATEGORY_PREF_KEY,
            LIBRARY_UPDATE_CATEGORIES_PREF_KEY,
            LIBRARY_UPDATE_CATEGORIES_EXCLUDE_PREF_KEY,
        )
    }
}
