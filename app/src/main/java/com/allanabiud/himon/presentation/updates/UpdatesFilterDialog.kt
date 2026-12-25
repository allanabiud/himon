package com.allanabiud.himon.presentation.updates

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.domain.updates.service.UpdatesPreferences
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Label
import com.allanabiud.himon.icons.materialsymbols.rounded.Bookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.DownloadDone
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.Group
import com.allanabiud.himon.icons.materialsymbols.rounded.MarkEmailUnread
import com.allanabiud.himon.icons.materialsymbols.rounded.PlayCircle
import com.allanabiud.himon.presentation.category.visualName
import com.allanabiud.himon.presentation.components.TabbedDialog
import com.allanabiud.himon.presentation.components.TabbedDialogPage
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.IconTab
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.TriStateItem
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.ui.updates.UpdatesSettingsViewModel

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
