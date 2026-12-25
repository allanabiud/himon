package com.allanabiud.himon.ui.browse.source.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.GridView
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.presentation.components.DisplayModeItems
import com.allanabiud.himon.presentation.components.TabbedDialog
import com.allanabiud.himon.presentation.components.TabbedDialogPage
import com.allanabiud.himon.presentation.components.columnsPreference
import com.allanabiud.himon.presentation.core.components.ChoiceItem
import com.allanabiud.himon.presentation.core.components.ExpandableItem
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.IconTab
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SortItem
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.TextItem
import com.allanabiud.himon.presentation.core.components.TriStateItem
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.Button
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.library.components.ContinueReadingStyleItem
import com.allanabiud.himon.source.model.Filter

/**
 * What to show of a source and how, like the library's own settings.
 */
@Composable
fun SourceSettingsDialog(
    viewModel: BrowseSourceViewModel,
    filters: List<Filter>,
    onDismissRequest: () -> Unit,
    isHome: Boolean = false,
    listsSeries: Boolean = true,
) {
    val filterTab = IconTab(stringResource(MR.strings.action_filter), MaterialSymbols.Rounded.FilterList)
    val displayTab = IconTab(stringResource(MR.strings.action_display), MaterialSymbols.Rounded.GridView)
    val tabs = if (filters.isEmpty()) listOf(displayTab) else listOf(filterTab, displayTab)

    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabs = tabs,
    ) { page ->
        if (tabs[page] == filterTab) {
            FilterPage(
                filters = filters,
                onReset = viewModel::resetFilters,
                onFilter = {
                    viewModel.applyFilters()
                    onDismissRequest()
                },
            )
        } else {
            DisplayPage(viewModel, isHome, listsSeries)
        }
    }
}

@Composable
private fun DisplayPage(viewModel: BrowseSourceViewModel, isHome: Boolean, listsSeries: Boolean) {
    val columnsPreference = columnsPreference(viewModel.portraitColumns, viewModel.landscapeColumns)
    val columns by columnsPreference.collectAsState()

    TabbedDialogPage {
        if (isHome) {
            val style by viewModel.continueReadingStyle.collectAsState()
            ContinueReadingStyleItem(style = style, onStyleChange = viewModel.continueReadingStyle::set)
        }
        if (!listsSeries) return@TabbedDialogPage
        if (viewModel.state.value.source is LocalSource) {
            val order by viewModel.localOrder.collectAsState()
            SettingsGroup(
                title = stringResource(MR.strings.local_filter_order_by),
                modifier = Modifier.padding(bottom = GroupedRows.GroupGap),
            ) {
                listOf(false to MR.strings.title, true to MR.strings.date).forEach { (byDate, name) ->
                    SortItem(
                        label = stringResource(name),
                        sortDescending = order.isDescending.takeIf { order.byDate == byDate },
                        onClick = { viewModel.localOrder.set(order.choose(byDate)) },
                    )
                }
            }
        }
        DisplayModeItems(
            displayMode = viewModel.displayMode,
            onDisplayModeChange = { viewModel.displayMode = it },
            columns = columns,
            onColumnsChange = columnsPreference::set,
        )
        SettingsGroup(modifier = Modifier.padding(top = GroupedRows.GroupGap)) {
            SwitchItem(
                label = stringResource(MR.strings.pref_hide_in_library_items),
                icon = MaterialSymbols.Rounded.CollectionsBookmark,
                pref = viewModel.hideInLibraryItems,
            )
        }
    }
}

@Composable
private fun FilterPage(
    filters: List<Filter>,
    onReset: () -> Unit,
    onFilter: () -> Unit,
) {
    // The filters hold the choices themselves, which Compose can't see changing
    var revision by remember { mutableIntStateOf(0) }

    Column {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            itemsIndexed(filters) { index, filter ->
                Box(modifier = Modifier.groupedRow(index, filters.size)) {
                    FilterItem(filter, revision, onUpdate = { revision++ })
                }
            }
        }
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(MR.strings.action_reset))
            }
            Button(
                onClick = onFilter,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(MR.strings.action_filter))
            }
        }
    }
}

@Composable
private fun FilterItem(filter: Filter, revision: Int, onUpdate: () -> Unit) {
    when (filter) {
        is Filter.Toggle -> {
            SwitchItem(
                label = filter.name,
                checked = filter.isOn,
                onClick = {
                    filter.isOn = !filter.isOn
                    onUpdate()
                },
            )
        }
        is Filter.TriState -> {
            TriStateItem(
                label = filter.name,
                state = when (filter.state) {
                    Filter.TriState.State.IGNORED -> TriState.DISABLED
                    Filter.TriState.State.INCLUDED -> TriState.ENABLED_IS
                    Filter.TriState.State.EXCLUDED -> TriState.ENABLED_NOT
                },
                onChange = {
                    filter.state = when (it) {
                        TriState.DISABLED -> Filter.TriState.State.IGNORED
                        TriState.ENABLED_IS -> Filter.TriState.State.INCLUDED
                        TriState.ENABLED_NOT -> Filter.TriState.State.EXCLUDED
                    }
                    onUpdate()
                },
            )
        }
        is Filter.Text -> {
            TextItem(
                label = filter.name,
                value = filter.text,
            ) {
                filter.text = it
                onUpdate()
            }
        }
        is Filter.Choice -> {
            ChoiceItem(
                label = filter.name,
                options = filter.options.withIndex().associate { (index, option) -> index to option },
                selected = filter.selected,
                onSelect = {
                    filter.selected = it
                    onUpdate()
                },
            )
        }
        is Filter.Sort -> {
            ExpandableItem(
                label = filter.name,
                hint = filter.options.getOrNull(filter.selected),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(GroupedRows.RowGap)) {
                    filter.options.forEachIndexed { index, option ->
                        SortItem(
                            label = option,
                            sortDescending = if (index == filter.selected) !filter.isAscending else null,
                            onClick = {
                                if (index == filter.selected) filter.isAscending = !filter.isAscending
                                filter.selected = index
                                onUpdate()
                            },
                        )
                    }
                }
            }
        }
        is Filter.Group -> {
            ExpandableItem(label = filter.name, hint = null) {
                Column(verticalArrangement = Arrangement.spacedBy(GroupedRows.RowGap)) {
                    filter.filters.forEach { FilterItem(it, revision, onUpdate) }
                }
            }
        }
    }
}
