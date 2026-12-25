package com.allanabiud.himon.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.allanabiud.himon.core.navigation.BrowseSourceRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.presentation.browse.GlobalSearchScreen
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
fun GlobalSearchScreen(
    searchQuery: String,
    extensionFilter: String?,
) {
    val navigator = LocalNavigator.current

    val viewModel =
        assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
            create(initialQuery = searchQuery, initialExtensionFilter = extensionFilter)
        }
    val state by viewModel.state.collectAsState()
    var showSingleLoadingScreen by remember {
        mutableStateOf(searchQuery.isNotEmpty() && !extensionFilter.isNullOrEmpty() && state.total == 1)
    }

    if (showSingleLoadingScreen) {
        LoadingScreen()

        LaunchedEffect(state.items) {
            when (val result = state.items.values.singleOrNull()) {
                SearchItemResult.Loading -> return@LaunchedEffect
                is SearchItemResult.Success -> {
                    val series = result.result.singleOrNull()
                    if (series != null) {
                        navigator.replace(SeriesRoute(series.id, true))
                    } else {
                        // Backoff to result screen
                        showSingleLoadingScreen = false
                    }
                }
                else -> showSingleLoadingScreen = false
            }
        }
    } else {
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
}
