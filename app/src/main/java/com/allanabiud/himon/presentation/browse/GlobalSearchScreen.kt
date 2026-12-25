package com.allanabiud.himon.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.presentation.browse.components.GlobalSearchCardRow
import com.allanabiud.himon.presentation.browse.components.GlobalSearchErrorResultItem
import com.allanabiud.himon.presentation.browse.components.GlobalSearchLoadingResultItem
import com.allanabiud.himon.presentation.browse.components.GlobalSearchResultItem
import com.allanabiud.himon.presentation.browse.components.GlobalSearchToolbar
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.browse.source.globalsearch.SearchItemResult
import com.allanabiud.himon.ui.browse.source.globalsearch.SearchViewModel
import com.allanabiud.himon.ui.browse.source.globalsearch.SourceFilter
import com.allanabiud.himon.util.system.LocaleHelper

@Composable
fun GlobalSearchScreen(
    state: SearchViewModel.State,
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
                hideSourceFilter = false,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        GlobalSearchContent(
            items = state.filteredItems,
            contentPadding = paddingValues,
            getSeries = getSeries,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<Source, SearchItemResult>,
    contentPadding: PaddingValues,
    getSeries: @Composable (Series) -> State<Series>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Series) -> Unit,
    onLongClickItem: (Series) -> Unit,
    fromSourceId: Long? = null,
) {
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        items.forEach { (source, result) ->
            item(key = source.id) {
                GlobalSearchResultItem(
                    title = fromSourceId?.let {
                        "▶ ${source.name}".takeIf { source.id == fromSourceId }
                    } ?: source.name,
                    subtitle = LocaleHelper.getLocalizedDisplayName(source.language),
                    onClick = { onClickSource(source) },
                    modifier = Modifier.animateItem(),
                ) {
                    when (result) {
                        SearchItemResult.Loading -> {
                            GlobalSearchLoadingResultItem()
                        }
                        is SearchItemResult.Success -> {
                            GlobalSearchCardRow(
                                titles = result.result,
                                getSeries = getSeries,
                                onClick = onClickItem,
                                onLongClick = onLongClickItem,
                            )
                        }
                        is SearchItemResult.Error -> {
                            GlobalSearchErrorResultItem(message = result.throwable.message)
                        }
                    }
                }
            }
        }
    }
}
