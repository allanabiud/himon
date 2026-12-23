package app.himon.ui.browse.source.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.himon.core.common.preference.TriState
import app.himon.i18n.MR
import app.himon.presentation.components.DisplayModeItems
import app.himon.presentation.components.TabbedDialog
import app.himon.presentation.components.TabbedDialogPaddings
import app.himon.presentation.components.columnsPreference
import app.himon.presentation.core.components.CheckboxItem
import app.himon.presentation.core.components.CollapsibleBox
import app.himon.presentation.core.components.SelectItem
import app.himon.presentation.core.components.SortItem
import app.himon.presentation.core.components.TextItem
import app.himon.presentation.core.components.TriStateItem
import app.himon.presentation.core.components.material.Button
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.source.model.Filter

/**
 * What to show of a source and how, like the library's own settings.
 */
@Composable
fun SourceSettingsDialog(
    viewModel: BrowseSourceViewModel,
    filters: List<Filter>,
    onDismissRequest: () -> Unit,
) {
    val pages = buildList {
        if (filters.isNotEmpty()) add(MR.strings.action_filter)
        add(MR.strings.action_display)
    }

    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabTitles = pages.map { stringResource(it) },
    ) { page ->
        if (pages[page] == MR.strings.action_filter) {
            FilterPage(
                filters = filters,
                onReset = viewModel::resetFilters,
                onFilter = {
                    viewModel.applyFilters()
                    onDismissRequest()
                },
            )
        } else {
            DisplayPage(viewModel)
        }
    }
}

@Composable
private fun DisplayPage(viewModel: BrowseSourceViewModel) {
    val columnsPreference = columnsPreference(viewModel.portraitColumns, viewModel.landscapeColumns)
    val columns by columnsPreference.collectAsState()

    Column(
        modifier = Modifier
            .padding(vertical = TabbedDialogPaddings.Vertical)
            .verticalScroll(rememberScrollState()),
    ) {
        DisplayModeItems(
            displayMode = viewModel.displayMode,
            onDisplayModeChange = { viewModel.displayMode = it },
            columns = columns,
            onColumnsChange = columnsPreference::set,
        )
        CheckboxItem(
            label = stringResource(MR.strings.pref_hide_in_library_items),
            pref = viewModel.hideInLibraryItems,
        )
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

    LazyColumn {
        stickyHeader {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(8.dp),
            ) {
                TextButton(onClick = onReset) {
                    Text(
                        text = stringResource(MR.strings.action_reset),
                        style = LocalTextStyle.current.copy(
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(onClick = onFilter) {
                    Text(stringResource(MR.strings.action_filter))
                }
            }
            HorizontalDivider()
        }

        items(filters) {
            FilterItem(it, revision, onUpdate = { revision++ })
        }
    }
}

@Composable
private fun FilterItem(filter: Filter, revision: Int, onUpdate: () -> Unit) {
    when (filter) {
        is Filter.Toggle -> {
            CheckboxItem(
                label = filter.name,
                checked = filter.isOn,
            ) {
                filter.isOn = !filter.isOn
                onUpdate()
            }
        }
        is Filter.TriState -> {
            TriStateItem(
                label = filter.name,
                state = when (filter.state) {
                    Filter.TriState.State.IGNORED -> TriState.DISABLED
                    Filter.TriState.State.INCLUDED -> TriState.ENABLED_IS
                    Filter.TriState.State.EXCLUDED -> TriState.ENABLED_NOT
                },
            ) {
                filter.state = when (filter.state) {
                    Filter.TriState.State.IGNORED -> Filter.TriState.State.INCLUDED
                    Filter.TriState.State.INCLUDED -> Filter.TriState.State.EXCLUDED
                    Filter.TriState.State.EXCLUDED -> Filter.TriState.State.IGNORED
                }
                onUpdate()
            }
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
            SelectItem(
                label = filter.name,
                options = filter.options.toTypedArray(),
                selectedIndex = filter.selected,
            ) {
                filter.selected = it
                onUpdate()
            }
        }
        is Filter.Sort -> {
            CollapsibleBox(
                heading = filter.name,
            ) {
                Column {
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
            CollapsibleBox(
                heading = filter.name,
            ) {
                Column {
                    filter.filters.forEach { FilterItem(it, revision, onUpdate) }
                }
            }
        }
    }
}
