package com.allanabiud.himon.presentation.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.downloadedFilter
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Bookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.DoneAll
import com.allanabiud.himon.icons.materialsymbols.rounded.DownloadDone
import com.allanabiud.himon.icons.materialsymbols.rounded.Event
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.GridView
import com.allanabiud.himon.icons.materialsymbols.rounded.Group
import com.allanabiud.himon.icons.materialsymbols.rounded.MarkEmailUnread
import com.allanabiud.himon.icons.materialsymbols.rounded.Refresh
import com.allanabiud.himon.icons.materialsymbols.rounded.SortByAlpha
import com.allanabiud.himon.icons.materialsymbols.rounded.Storage
import com.allanabiud.himon.icons.materialsymbols.rounded.Tag
import com.allanabiud.himon.presentation.components.DisplayModeItems
import com.allanabiud.himon.presentation.components.TabbedDialog
import com.allanabiud.himon.presentation.components.TabbedDialogPage
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.IconTab
import com.allanabiud.himon.presentation.core.components.LabeledCheckbox
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.SortItem
import com.allanabiud.himon.presentation.core.components.TriStateItem
import com.allanabiud.himon.presentation.core.i18n.stringResource
import dev.icerock.moko.resources.StringResource

@Composable
fun IssueSettingsDialog(
    onDismissRequest: () -> Unit,
    series: Series? = null,
    downloadedOnly: Boolean,
    onDownloadFilterChanged: (TriState) -> Unit,
    onUnreadFilterChanged: (TriState) -> Unit,
    onBookmarkedFilterChanged: (TriState) -> Unit,
    scanlatorFilterActive: Boolean,
    onScanlatorFilterClicked: (() -> Unit)?,
    onSortModeChanged: (Long) -> Unit,
    onDisplayModeChanged: (Long) -> Unit,
    onIssueDisplayModeChanged: (LibraryDisplayMode) -> Unit,
    issueGridColumns: Int,
    onIssueGridColumnsChanged: (Int) -> Unit,
    onSetAsDefault: (applyToExistingSeries: Boolean) -> Unit,
    onResetToDefault: () -> Unit,
) {
    var showSetAsDefaultDialog by rememberSaveable { mutableStateOf(false) }
    if (showSetAsDefaultDialog) {
        SetAsDefaultDialog(
            onDismissRequest = { showSetAsDefaultDialog = false },
            onConfirmed = onSetAsDefault,
        )
    }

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
                0 -> {
                    FilterPage(
                        downloadFilter = series?.downloadedFilter(downloadedOnly) ?: TriState.DISABLED,
                        onDownloadFilterChanged = onDownloadFilterChanged
                            .takeUnless { downloadedOnly },
                        unreadFilter = series?.unreadFilter ?: TriState.DISABLED,
                        onUnreadFilterChanged = onUnreadFilterChanged,
                        bookmarkedFilter = series?.bookmarkedFilter ?: TriState.DISABLED,
                        onBookmarkedFilterChanged = onBookmarkedFilterChanged,
                        scanlatorFilterActive = scanlatorFilterActive,
                        onScanlatorFilterClicked = onScanlatorFilterClicked,
                    )
                }
                1 -> {
                    SortPage(
                        sortingMode = series?.sorting ?: 0,
                        sortDescending = series?.sortDescending() ?: false,
                        onItemSelected = onSortModeChanged,
                    )
                }
                2 -> {
                    DisplayPage(
                        displayMode = series?.displayMode ?: 0,
                        onItemSelected = onDisplayModeChanged,
                        issueDisplayMode = series?.issueDisplayMode ?: LibraryDisplayMode.List,
                        onIssueDisplayModeSelected = onIssueDisplayModeChanged,
                        gridColumns = issueGridColumns,
                        onGridColumnsSelected = onIssueGridColumnsChanged,
                    )
                }
            }
            SettingsGroup(title = stringResource(MR.strings.issue_settings_header)) {
                SettingsRow(
                    label = stringResource(MR.strings.set_issue_settings_as_default),
                    icon = MaterialSymbols.Rounded.DoneAll,
                    onClick = { showSetAsDefaultDialog = true },
                )
                SettingsRow(
                    label = stringResource(MR.strings.action_reset),
                    icon = MaterialSymbols.Rounded.Refresh,
                    onClick = onResetToDefault,
                )
            }
        }
    }
}

@Composable
private fun FilterPage(
    downloadFilter: TriState,
    onDownloadFilterChanged: ((TriState) -> Unit)?,
    unreadFilter: TriState,
    onUnreadFilterChanged: (TriState) -> Unit,
    bookmarkedFilter: TriState,
    onBookmarkedFilterChanged: (TriState) -> Unit,
    scanlatorFilterActive: Boolean,
    onScanlatorFilterClicked: (() -> Unit)?,
) {
    SettingsGroup(title = stringResource(MR.strings.filter_issues_header)) {
        TriStateItem(
            label = stringResource(MR.strings.label_downloaded),
            icon = MaterialSymbols.Rounded.DownloadDone,
            state = downloadFilter,
            enabled = onDownloadFilterChanged != null,
            onChange = { onDownloadFilterChanged?.invoke(it) },
        )
        TriStateItem(
            label = stringResource(MR.strings.action_filter_unread),
            icon = MaterialSymbols.Rounded.MarkEmailUnread,
            state = unreadFilter,
            onChange = onUnreadFilterChanged,
        )
        TriStateItem(
            label = stringResource(MR.strings.action_filter_bookmarked),
            icon = MaterialSymbols.Rounded.Bookmark,
            state = bookmarkedFilter,
            onChange = onBookmarkedFilterChanged,
        )
    }
    if (onScanlatorFilterClicked != null) {
        SettingsGroup(modifier = Modifier.padding(top = GroupedRows.GroupGap)) {
            SettingsRow(
                label = stringResource(MR.strings.release_group),
                icon = MaterialSymbols.Rounded.Group,
                isSelected = scanlatorFilterActive,
                onClick = onScanlatorFilterClicked,
            )
        }
    }
}

private class SortOption(val titleRes: StringResource, val icon: ImageVector, val mode: Long)

private val SortOptions = listOf(
    SortOption(MR.strings.sort_by_number, MaterialSymbols.Rounded.Tag, Series.ISSUE_SORTING_NUMBER),
    SortOption(MR.strings.sort_by_source, MaterialSymbols.Rounded.Storage, Series.ISSUE_SORTING_SOURCE),
    SortOption(MR.strings.sort_by_upload_date, MaterialSymbols.Rounded.Event, Series.ISSUE_SORTING_UPLOAD_DATE),
    SortOption(MR.strings.action_sort_alpha, MaterialSymbols.Rounded.SortByAlpha, Series.ISSUE_SORTING_ALPHABET),
)

@Composable
private fun SortPage(
    sortingMode: Long,
    sortDescending: Boolean,
    onItemSelected: (Long) -> Unit,
) {
    SettingsGroup(title = stringResource(MR.strings.sort_header)) {
        SortOptions.forEach { option ->
            SortItem(
                label = stringResource(option.titleRes),
                icon = option.icon,
                sortDescending = sortDescending.takeIf { sortingMode == option.mode },
                onClick = { onItemSelected(option.mode) },
                orderDescription = stringResource(sortOrderDescription(option.mode, sortDescending)),
            )
        }
    }
}

private fun sortOrderDescription(sortingMode: Long, descending: Boolean): StringResource = when (sortingMode) {
    Series.ISSUE_SORTING_NUMBER ->
        if (descending) MR.strings.sort_order_last_to_first else MR.strings.sort_order_first_to_last
    // Descending is the order the source lists issues in, which is usually from the newest
    Series.ISSUE_SORTING_SOURCE ->
        if (descending) MR.strings.sort_order_source else MR.strings.sort_order_source_reversed
    Series.ISSUE_SORTING_UPLOAD_DATE ->
        if (descending) MR.strings.sort_order_newest_first else MR.strings.sort_order_oldest_first
    Series.ISSUE_SORTING_ALPHABET ->
        if (descending) MR.strings.sort_order_z_to_a else MR.strings.sort_order_a_to_z
    else -> error("Invalid issue sorting method: $sortingMode")
}

@Composable
private fun DisplayPage(
    displayMode: Long,
    onItemSelected: (Long) -> Unit,
    issueDisplayMode: LibraryDisplayMode,
    onIssueDisplayModeSelected: (LibraryDisplayMode) -> Unit,
    gridColumns: Int,
    onGridColumnsSelected: (Int) -> Unit,
) {
    DisplayModeItems(
        displayMode = issueDisplayMode,
        onDisplayModeChange = onIssueDisplayModeSelected,
        columns = gridColumns,
        onColumnsChange = onGridColumnsSelected,
    )
    if (issueDisplayMode == LibraryDisplayMode.CoverOnlyGrid) return
    SettingsGroup(title = stringResource(MR.strings.issue_names_header)) {
        listOf(
            MR.strings.show_title to Series.ISSUE_DISPLAY_NAME,
            MR.strings.show_issue_number to Series.ISSUE_DISPLAY_NUMBER,
        ).forEach { (titleRes, mode) ->
            SettingsRow(
                label = stringResource(titleRes),
                isSelected = displayMode == mode,
                onClick = { onItemSelected(mode) },
            )
        }
    }
}

@Composable
private fun SetAsDefaultDialog(
    onDismissRequest: () -> Unit,
    onConfirmed: (optionalChecked: Boolean) -> Unit,
) {
    var optionalChecked by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(MR.strings.issue_settings)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = stringResource(MR.strings.confirm_set_issue_settings))

                LabeledCheckbox(
                    label = stringResource(MR.strings.also_set_issue_settings_for_library),
                    checked = optionalChecked,
                    onCheckedChange = { optionalChecked = it },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirmed(optionalChecked)
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
    )
}
