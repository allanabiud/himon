package app.himon.presentation.updates

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import app.himon.core.common.preference.TriState
import app.himon.domain.updates.service.UpdatesPreferences
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.automirroredrounded.Label
import app.himon.icons.materialsymbols.rounded.Bookmark
import app.himon.icons.materialsymbols.rounded.DownloadDone
import app.himon.icons.materialsymbols.rounded.FilterList
import app.himon.icons.materialsymbols.rounded.Group
import app.himon.icons.materialsymbols.rounded.MarkEmailUnread
import app.himon.icons.materialsymbols.rounded.PlayCircle
import app.himon.presentation.category.visualName
import app.himon.presentation.components.TabbedDialog
import app.himon.presentation.components.TabbedDialogPage
import app.himon.presentation.core.components.GroupedRows
import app.himon.presentation.core.components.IconTab
import app.himon.presentation.core.components.SettingsGroup
import app.himon.presentation.core.components.SwitchItem
import app.himon.presentation.core.components.TriStateItem
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.screens.LoadingScreen
import app.himon.presentation.core.util.collectAsState
import app.himon.ui.updates.UpdatesSettingsViewModel

@Composable
fun UpdatesFilterDialog(
    onDismissRequest: () -> Unit,
    viewModel: UpdatesSettingsViewModel,
) {
    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabs = listOf(
            IconTab(stringResource(MR.strings.action_filter), MaterialSymbols.Rounded.FilterList),
            IconTab(stringResource(MR.strings.categories), MaterialSymbols.AutoMirroredRounded.Label),
        ),
    ) { page ->
        TabbedDialogPage {
            when (page) {
                0 -> FilterSheet(preferences = viewModel.updatesPreferences)
                1 -> CategoryFilterSheet(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun FilterSheet(preferences: UpdatesPreferences) {
    SettingsGroup(title = stringResource(MR.strings.filter_issues_header)) {
        TriStateItem(
            label = stringResource(MR.strings.label_downloaded),
            icon = MaterialSymbols.Rounded.DownloadDone,
            pref = preferences.filterDownloaded,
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
    }
    SettingsGroup(modifier = Modifier.padding(top = GroupedRows.GroupGap)) {
        SwitchItem(
            label = stringResource(MR.strings.action_filter_excluded_release_groups),
            icon = MaterialSymbols.Rounded.Group,
            pref = preferences.filterExcludedScanlators,
        )
    }
}

@Composable
private fun CategoryFilterSheet(
    viewModel: UpdatesSettingsViewModel,
) {
    Text(
        text = stringResource(MR.strings.pref_filter_update_categories_details),
        modifier = Modifier.padding(start = 26.dp, end = 26.dp, top = 16.dp, bottom = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )

    val allCategories by viewModel.getCategories.subscribe().collectAsState(initial = emptyList())
    if (allCategories.isEmpty()) {
        // since it includes the system category, this should only happen when loading is required
        LoadingScreen(modifier = Modifier.padding(16.dp))
        return
    }

    val excluded by viewModel.updatesPreferences.filterExcludedCategories.collectAsState()
    val included by viewModel.updatesPreferences.filterIncludedCategories.collectAsState()

    SettingsGroup {
        allCategories.fastForEach { category ->
            TriStateItem(
                label = category.visualName,
                state = when (category.id) {
                    in included -> TriState.ENABLED_IS
                    in excluded -> TriState.ENABLED_NOT
                    else -> TriState.DISABLED
                },
                onChange = { viewModel.setCategoryFilter(category, it) },
            )
        }
    }
}
