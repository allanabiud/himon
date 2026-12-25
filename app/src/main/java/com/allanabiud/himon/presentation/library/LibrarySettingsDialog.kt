package com.allanabiud.himon.presentation.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.library.model.LibrarySort
import com.allanabiud.himon.domain.library.model.sort
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Bookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.DoneAll
import com.allanabiud.himon.icons.materialsymbols.rounded.Download
import com.allanabiud.himon.icons.materialsymbols.rounded.DownloadDone
import com.allanabiud.himon.icons.materialsymbols.rounded.Event
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.GridView
import com.allanabiud.himon.icons.materialsymbols.rounded.History
import com.allanabiud.himon.icons.materialsymbols.rounded.Language
import com.allanabiud.himon.icons.materialsymbols.rounded.MarkEmailUnread
import com.allanabiud.himon.icons.materialsymbols.rounded.NewReleases
import com.allanabiud.himon.icons.materialsymbols.rounded.PlayCircle
import com.allanabiud.himon.icons.materialsymbols.rounded.Refresh
import com.allanabiud.himon.icons.materialsymbols.rounded.Shuffle
import com.allanabiud.himon.icons.materialsymbols.rounded.SortByAlpha
import com.allanabiud.himon.icons.materialsymbols.rounded.Storage
import com.allanabiud.himon.icons.materialsymbols.rounded.Tab
import com.allanabiud.himon.icons.materialsymbols.rounded.Tag
import com.allanabiud.himon.icons.materialsymbols.rounded.Update
import com.allanabiud.himon.presentation.components.DisplayModeItems
import com.allanabiud.himon.presentation.components.TabbedDialog
import com.allanabiud.himon.presentation.components.TabbedDialogPage
import com.allanabiud.himon.presentation.components.columnsPreference
import com.allanabiud.himon.presentation.core.components.BaseSortItem
import com.allanabiud.himon.presentation.core.components.IconTab
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SortItem
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.TriStateItem
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.library.components.ContinueReadingStyleItem
import com.allanabiud.himon.ui.library.LibrarySettingsViewModel
import dev.icerock.moko.resources.StringResource

@Composable
fun LibrarySettingsDialog(
    onDismissRequest: () -> Unit,
    viewModel: LibrarySettingsViewModel,
    category: Category?,
) {
    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabs = listOf(
            IconTab(stringResource(MR.strings.action_filter), MaterialSymbols.Rounded.FilterList),
            IconTab(stringResource(MR.strings.action_sort), MaterialSymbols.Rounded.SortByAlpha),
            IconTab(stringResource(MR.strings.action_display), MaterialSymbols.Rounded.GridView),
        ),
    ) { page ->
        TabbedDialogPage {
            when (page) {
                0 -> FilterPage(
                    viewModel = viewModel,
                )
                1 -> SortPage(
                    category = category,
                    viewModel = viewModel,
                )
                2 -> DisplayPage(
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun FilterPage(
    viewModel: LibrarySettingsViewModel,
) {
    val preferences = viewModel.libraryPreferences
    val downloadedOnly by viewModel.preferences.downloadedOnly.collectAsState()

    SettingsGroup(title = stringResource(MR.strings.filter_series_header)) {
        val filterDownloaded by preferences.filterDownloaded.collectAsState()
        TriStateItem(
            label = stringResource(MR.strings.label_downloaded),
            icon = MaterialSymbols.Rounded.DownloadDone,
            state = if (downloadedOnly) TriState.ENABLED_IS else filterDownloaded,
            enabled = !downloadedOnly,
            onChange = preferences.filterDownloaded::set,
        )
        TriStateItem(
            label = stringResource(MR.strings.action_filter_unread),
            icon = MaterialSymbols.Rounded.MarkEmailUnread,
            pref = preferences.filterUnread,
        )
        TriStateItem(
            label = stringResource(MR.strings.label_started),
            icon = MaterialSymbols.Rounded.PlayCircle,
            pref = preferences.filterStarted,
        )
        TriStateItem(
            label = stringResource(MR.strings.action_filter_bookmarked),
            icon = MaterialSymbols.Rounded.Bookmark,
            pref = preferences.filterBookmarked,
        )
        TriStateItem(
            label = stringResource(MR.strings.completed),
            icon = MaterialSymbols.Rounded.DoneAll,
            pref = preferences.filterCompleted,
        )
    }
}

private class SortOption(val titleRes: StringResource, val icon: ImageVector, val type: LibrarySort.Type)

private val SortOptions = listOf(
    SortOption(
        MR.strings.action_sort_alpha,
        MaterialSymbols.Rounded.SortByAlpha,
        LibrarySort.Type.Alphabetical,
    ),
    SortOption(MR.strings.action_sort_total, MaterialSymbols.Rounded.Tag, LibrarySort.Type.TotalIssues),
    SortOption(MR.strings.action_sort_last_read, MaterialSymbols.Rounded.History, LibrarySort.Type.LastRead),
    SortOption(MR.strings.action_sort_last_series_update, MaterialSymbols.Rounded.Update, LibrarySort.Type.LastUpdate),
    SortOption(
        MR.strings.action_sort_unread_count,
        MaterialSymbols.Rounded.MarkEmailUnread,
        LibrarySort.Type.UnreadCount,
    ),
    SortOption(MR.strings.action_sort_latest_issue, MaterialSymbols.Rounded.NewReleases, LibrarySort.Type.LatestIssue),
    SortOption(
        MR.strings.action_sort_issue_fetch_date,
        MaterialSymbols.Rounded.Download,
        LibrarySort.Type.IssueFetchDate,
    ),
    SortOption(MR.strings.action_sort_date_added, MaterialSymbols.Rounded.Event, LibrarySort.Type.DateAdded),
    SortOption(MR.strings.action_sort_random, MaterialSymbols.Rounded.Shuffle, LibrarySort.Type.Random),
)

@Composable
private fun SortPage(
    category: Category?,
    viewModel: LibrarySettingsViewModel,
) {
    val sortingMode = category.sort.type
    val sortDescending = !category.sort.isAscending

    SettingsGroup(title = stringResource(MR.strings.sort_header)) {
        SortOptions.forEach { option ->
            val mode = option.type
            val isSelected = sortingMode == mode
            if (mode == LibrarySort.Type.Random) {
                BaseSortItem(
                    label = stringResource(option.titleRes),
                    icon = option.icon,
                    isSelected = isSelected,
                    orderIcon = MaterialSymbols.Rounded.Refresh,
                    onClick = { viewModel.setSort(category, mode, LibrarySort.Direction.Ascending) },
                )
                return@forEach
            }
            SortItem(
                label = stringResource(option.titleRes),
                icon = option.icon,
                sortDescending = sortDescending.takeIf { isSelected },
                orderDescription = mode.orderDescription(sortDescending)?.let { stringResource(it) },
                onClick = {
                    // Selecting the same one again reverses it
                    val isAscending = if (isSelected) sortDescending else !sortDescending
                    viewModel.setSort(
                        category,
                        mode,
                        if (isAscending) LibrarySort.Direction.Ascending else LibrarySort.Direction.Descending,
                    )
                },
            )
        }
    }
}

private fun LibrarySort.Type.orderDescription(descending: Boolean): StringResource? = when (this) {
    LibrarySort.Type.Alphabetical ->
        if (descending) MR.strings.sort_order_z_to_a else MR.strings.sort_order_a_to_z
    LibrarySort.Type.TotalIssues,
    LibrarySort.Type.UnreadCount,
    ->
        if (descending) MR.strings.sort_order_most_first else MR.strings.sort_order_fewest_first
    LibrarySort.Type.LastRead,
    LibrarySort.Type.LastUpdate,
    LibrarySort.Type.LatestIssue,
    LibrarySort.Type.IssueFetchDate,
    LibrarySort.Type.DateAdded,
    ->
        if (descending) MR.strings.sort_order_newest_first else MR.strings.sort_order_oldest_first
    LibrarySort.Type.Random -> null
}

@Composable
private fun DisplayPage(
    viewModel: LibrarySettingsViewModel,
) {
    val preferences = viewModel.libraryPreferences
    val continueReadingStyle by preferences.continueReadingStyle.collectAsState()
    ContinueReadingStyleItem(
        style = continueReadingStyle,
        onStyleChange = preferences.continueReadingStyle::set,
    )

    val displayMode by preferences.displayMode.collectAsState()
    val columnsPreference = columnsPreference(
        portrait = preferences.portraitColumns,
        landscape = preferences.landscapeColumns,
    )
    val columns by columnsPreference.collectAsState()
    DisplayModeItems(
        displayMode = displayMode,
        onDisplayModeChange = viewModel::setDisplayMode,
        columns = columns,
        onColumnsChange = columnsPreference::set,
    )

    SettingsGroup(title = stringResource(MR.strings.overlay_header)) {
        SwitchItem(
            label = stringResource(MR.strings.action_display_download_badge),
            icon = MaterialSymbols.Rounded.DownloadDone,
            pref = preferences.downloadBadge,
        )
        SwitchItem(
            label = stringResource(MR.strings.action_display_unread_badge),
            icon = MaterialSymbols.Rounded.MarkEmailUnread,
            pref = preferences.unreadBadge,
        )
        SwitchItem(
            label = stringResource(MR.strings.action_display_source_badge),
            icon = MaterialSymbols.Rounded.Storage,
            pref = preferences.sourceBadge,
        )
        SwitchItem(
            label = stringResource(MR.strings.action_display_language_badge),
            icon = MaterialSymbols.Rounded.Language,
            pref = preferences.languageBadge,
        )
        SwitchItem(
            label = stringResource(MR.strings.action_display_show_continue_reading_button),
            icon = MaterialSymbols.Rounded.PlayCircle,
            pref = preferences.showContinueReadingButton,
        )
    }

    SettingsGroup(title = stringResource(MR.strings.tabs_header)) {
        SwitchItem(
            label = stringResource(MR.strings.action_display_show_tabs),
            icon = MaterialSymbols.Rounded.Tab,
            pref = preferences.categoryTabs,
        )
        SwitchItem(
            label = stringResource(MR.strings.action_display_show_number_of_items),
            icon = MaterialSymbols.Rounded.Tag,
            pref = preferences.categoryNumberOfItems,
        )
    }
}
