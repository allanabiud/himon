package com.allanabiud.himon.presentation.browse.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.GridView
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.AppBarActions
import com.allanabiud.himon.presentation.components.AppBarTitle
import com.allanabiud.himon.presentation.components.SearchToolbar
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.theme.active
import com.allanabiud.himon.source.Source

@Composable
fun BrowseSourceToolbar(
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    source: Source?,
    title: String?,
    subtitle: String?,
    hasFilters: Boolean,
    hasActiveFilters: Boolean,
    onFilterClick: () -> Unit,
    navigateUp: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onHelpClick: () -> Unit,
    onSearch: (String) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    // Avoid capturing unstable source in actions lambda
    val isLocalSource = source is LocalSource
    val hasHomeUrl = source?.homeUrl != null

    SearchToolbar(
        navigateUp = navigateUp,
        titleContent = { AppBarTitle(title = title, subtitle = subtitle) },
        searchQuery = searchQuery,
        onChangeSearchQuery = onSearchQueryChange,
        onSearch = onSearch,
        onClickCloseSearch = navigateUp,
        actions = {
            val filterTint = if (hasActiveFilters) MaterialTheme.colorScheme.active else LocalContentColor.current
            AppBarActions(
                actions = buildList {
                    if (hasFilters) {
                        add(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_filter),
                                icon = MaterialSymbols.Rounded.FilterList,
                                iconTint = filterTint,
                                onClick = onFilterClick,
                            ),
                        )
                    } else {
                        add(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_display),
                                icon = MaterialSymbols.Rounded.GridView,
                                onClick = onFilterClick,
                            ),
                        )
                    }
                    if (isLocalSource) {
                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.label_help),
                                onClick = onHelpClick,
                            ),
                        )
                    } else if (hasHomeUrl) {
                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.action_open_in_browser),
                                onClick = onOpenInBrowser,
                            ),
                        )
                    }
                },
            )
        },
        scrollBehavior = scrollBehavior,
    )
}
