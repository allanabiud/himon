package com.allanabiud.himon.presentation.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.presentation.browse.components.GlobalSearchToolbar
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.browse.source.globalsearch.SearchViewModel
import com.allanabiud.himon.ui.browse.source.globalsearch.SourceFilter

@Composable
fun MigrateSearchScreen(
    state: SearchViewModel.State,
    fromSourceId: Long?,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (SourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    getSeries: @Composable (Series) -> State<Series>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Series) -> Unit,
    onLongClickItem: (Series) -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            GlobalSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                hideSourceFilter = true,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        GlobalSearchContent(
            fromSourceId = fromSourceId,
            items = state.filteredItems,
            contentPadding = paddingValues,
            getSeries = getSeries,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }
}
