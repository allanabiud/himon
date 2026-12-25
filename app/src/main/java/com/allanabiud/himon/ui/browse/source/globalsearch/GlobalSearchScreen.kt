package com.allanabiud.himon.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.allanabiud.himon.core.navigation.BrowseSourceRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.presentation.browse.GlobalSearchScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
fun GlobalSearchScreen(
    searchQuery: String,
) {
    val navigator = LocalNavigator.current

    val viewModel =
        assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
            create(initialQuery = searchQuery)
        }
    val state by viewModel.state.collectAsState()

    GlobalSearchScreen(
        state = state,
        navigateUp = navigator::pop,
        onChangeSearchQuery = viewModel::updateSearchQuery,
        onSearch = { viewModel.search() },
        getSeries = { viewModel.getSeries(it) },
        onChangeSearchFilter = viewModel::setSourceFilter,
        onToggleResults = viewModel::toggleFilterResults,
        onClickSource = {
            navigator.push(BrowseSourceRoute(it.id, state.searchQuery))
        },
        onClickItem = { navigator.push(SeriesRoute(it.id, true)) },
        onLongClickItem = { navigator.push(SeriesRoute(it.id, true)) },
    )
}
