package eu.kanade.presentation.series

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.series.model.downloadedFilter
import eu.kanade.presentation.components.TabbedDialog
import eu.kanade.presentation.components.TabbedDialogPaddings
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Group
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.series.model.Series
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.RadioItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SortItem
import tachiyomi.presentation.core.components.TriStateItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

@Composable
fun IssueSettingsDialog(
    onDismissRequest: () -> Unit,
    series: Series? = null,
    downloadedOnly: Boolean,
    onDownloadFilterChanged: (TriState) -> Unit,
    onUnreadFilterChanged: (TriState) -> Unit,
    onBookmarkedFilterChanged: (TriState) -> Unit,
    scanlatorFilterActive: Boolean,
    onScanlatorFilterClicked: (() -> Unit),
    onSortModeChanged: (Long) -> Unit,
    onDisplayModeChanged: (Long) -> Unit,
    onIssueLayoutChanged: (Long) -> Unit,
    issueGridColumns: Int,
    issueGridColumnChoices: IntRange,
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
        tabTitles = listOf(
            stringResource(MR.strings.action_filter),
            stringResource(MR.strings.action_sort),
            stringResource(MR.strings.action_display),
        ),
        tabOverflowMenuContent = { closeMenu ->
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.set_chapter_settings_as_default)) },
                onClick = {
                    showSetAsDefaultDialog = true
                    closeMenu()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_reset)) },
                onClick = {
                    onResetToDefault()
                    closeMenu()
                },
            )
        },
    ) { page ->
        Column(
            modifier = Modifier
                .padding(vertical = TabbedDialogPaddings.Vertical)
                .verticalScroll(rememberScrollState()),
        ) {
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
                        issueLayout = series?.issueLayout ?: Series.ISSUE_LAYOUT_LIST,
                        onIssueLayoutSelected = onIssueLayoutChanged,
                        gridColumns = issueGridColumns,
                        gridColumnChoices = issueGridColumnChoices,
                        onGridColumnsSelected = onIssueGridColumnsChanged,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.FilterPage(
    downloadFilter: TriState,
    onDownloadFilterChanged: ((TriState) -> Unit)?,
    unreadFilter: TriState,
    onUnreadFilterChanged: (TriState) -> Unit,
    bookmarkedFilter: TriState,
    onBookmarkedFilterChanged: (TriState) -> Unit,
    scanlatorFilterActive: Boolean,
    onScanlatorFilterClicked: (() -> Unit),
) {
    TriStateItem(
        label = stringResource(MR.strings.label_downloaded),
        state = downloadFilter,
        onClick = onDownloadFilterChanged,
    )
    TriStateItem(
        label = stringResource(MR.strings.action_filter_unread),
        state = unreadFilter,
        onClick = onUnreadFilterChanged,
    )
    TriStateItem(
        label = stringResource(MR.strings.action_filter_bookmarked),
        state = bookmarkedFilter,
        onClick = onBookmarkedFilterChanged,
    )
    ScanlatorFilterItem(
        active = scanlatorFilterActive,
        onClick = onScanlatorFilterClicked,
    )
}

@Composable
fun ScanlatorFilterItem(
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .fillMaxWidth()
            .padding(horizontal = TabbedDialogPaddings.Horizontal, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Group,
            contentDescription = null,
            tint = if (active) {
                MaterialTheme.colorScheme.active
            } else {
                LocalContentColor.current
            },
        )
        Text(
            text = stringResource(MR.strings.scanlator),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ColumnScope.SortPage(
    sortingMode: Long,
    sortDescending: Boolean,
    onItemSelected: (Long) -> Unit,
) {
    listOf(
        MR.strings.sort_by_number to Series.ISSUE_SORTING_NUMBER,
        MR.strings.sort_by_source to Series.ISSUE_SORTING_SOURCE,
        MR.strings.sort_by_upload_date to Series.ISSUE_SORTING_UPLOAD_DATE,
        MR.strings.action_sort_alpha to Series.ISSUE_SORTING_ALPHABET,
    ).map { (titleRes, mode) ->
        val isSelected = sortingMode == mode
        SortItem(
            label = stringResource(titleRes),
            sortDescending = sortDescending.takeIf { isSelected },
            onClick = { onItemSelected(mode) },
            orderDescription = if (isSelected) stringResource(sortOrderDescription(mode, sortDescending)) else null,
        )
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
private fun ColumnScope.DisplayPage(
    displayMode: Long,
    onItemSelected: (Long) -> Unit,
    issueLayout: Long,
    onIssueLayoutSelected: (Long) -> Unit,
    gridColumns: Int,
    gridColumnChoices: IntRange,
    onGridColumnsSelected: (Int) -> Unit,
) {
    SettingsChipRow(MR.strings.action_display_mode) {
        listOf(
            MR.strings.action_display_list to Series.ISSUE_LAYOUT_LIST,
            MR.strings.action_display_issue_grid to Series.ISSUE_LAYOUT_GRID,
        ).map { (titleRes, layout) ->
            FilterChip(
                selected = issueLayout == layout,
                onClick = { onIssueLayoutSelected(layout) },
                label = { Text(stringResource(titleRes)) },
            )
        }
    }
    if (issueLayout == Series.ISSUE_LAYOUT_GRID) {
        SettingsChipRow(MR.strings.pref_library_columns) {
            (listOf(0) + gridColumnChoices).map { columns ->
                FilterChip(
                    selected = gridColumns.coerceAtMost(gridColumnChoices.last) == columns,
                    onClick = { onGridColumnsSelected(columns) },
                    label = { Text(if (columns > 0) "$columns" else stringResource(MR.strings.label_auto)) },
                )
            }
        }
    }
    listOf(
        MR.strings.show_title to Series.ISSUE_DISPLAY_NAME,
        MR.strings.show_chapter_number to Series.ISSUE_DISPLAY_NUMBER,
    ).map { (titleRes, mode) ->
        RadioItem(
            label = stringResource(titleRes),
            selected = displayMode == mode,
            onClick = { onItemSelected(mode) },
        )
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
        title = { Text(text = stringResource(MR.strings.chapter_settings)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = stringResource(MR.strings.confirm_set_chapter_settings))

                LabeledCheckbox(
                    label = stringResource(MR.strings.also_set_chapter_settings_for_library),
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
