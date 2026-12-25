package com.allanabiud.himon.ui.browse.source.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.ResultEffect
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.allanabiud.himon.core.common.Constants
import com.allanabiud.himon.core.navigation.CategoryRoute
import com.allanabiud.himon.core.navigation.LocalAssistUrl
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.core.navigation.SourcePreferencesRoute
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.feature.migration.dialog.MigrateSeriesDialog
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.presentation.browse.BrowseSourceContent
import com.allanabiud.himon.presentation.browse.MissingSourceScreen
import com.allanabiud.himon.presentation.browse.components.BrowseSourceToolbar
import com.allanabiud.himon.presentation.browse.components.ListingTabs
import com.allanabiud.himon.presentation.browse.components.RemoveSeriesDialog
import com.allanabiud.himon.presentation.category.components.ChangeCategoryDialog
import com.allanabiud.himon.presentation.components.columnsPreference
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.collectAsLazyPagingItems
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.series.DuplicateSeriesDialog
import com.allanabiud.himon.util.system.openInBrowser
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun BrowseSourceScreen(
    sourceId: Long,
    searchQuery: String?,
) {
    val viewModel =
        assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
            create(sourceId = sourceId, searchQuery = searchQuery)
        }
    val state by viewModel.state.collectAsState()

    val navigator = LocalNavigator.current
    val setAssistUrl = LocalAssistUrl.current
    val navigateUp: () -> Unit = {
        if (state.canCloseSearch) viewModel.closeSearch() else navigator.pop()
    }

    BackHandler(enabled = state.canCloseSearch, onBack = viewModel::closeSearch)

    val source = state.source
    if (source == null) {
        LoadingScreen()
        return
    }

    if (source is StubSource) {
        MissingSourceScreen(
            source = source,
            navigateUp = navigateUp,
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    val onHelpClick = { uriHandler.openUri(LocalSource.HELP_URL) }
    val onOpenInBrowser: () -> Unit = {
        source.homeUrl?.let(context::openInBrowser)
    }

    LaunchedEffect(source) {
        setAssistUrl(source.homeUrl)
    }

    val columns by columnsPreference(viewModel.portraitColumns, viewModel.landscapeColumns).collectAsState()

    val listings = state.listings
    val pagerState = rememberPagerState { listings.size }
    val isBrowsing = state.search == null && listings.isNotEmpty()

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(Unit) {},
            ) {
                BrowseSourceToolbar(
                    searchQuery = state.toolbarQuery,
                    onSearchQueryChange = viewModel::setToolbarQuery,
                    source = source,
                    hasActiveFilters = state.search?.isFiltered == true,
                    onFilterClick = viewModel::openFilterSheet,
                    navigateUp = navigateUp,
                    onOpenInBrowser = onOpenInBrowser,
                    onHelpClick = onHelpClick,
                    onSettingsClick = { navigator.push(SourcePreferencesRoute(sourceId)) },
                    onSearch = viewModel::search,
                )

                if (isBrowsing && listings.size > 1) {
                    ListingTabs(
                        listings = listings,
                        selectedIndex = pagerState.currentPage,
                        onClick = { scope.launch { pagerState.animateScrollToPage(it) } },
                    )
                } else {
                    HorizontalDivider()
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        val content: @Composable (LazyPagingItems<StateFlow<Series>>) -> Unit = { seriesList ->
            BrowseSourceContent(
                source = source,
                seriesList = seriesList,
                columns = if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns),
                displayMode = viewModel.displayMode,
                snackbarHostState = snackbarHostState,
                contentPadding = paddingValues,
                onOpenInBrowser = onOpenInBrowser,
                onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
                onLocalSourceHelpClick = onHelpClick,
                onSeriesClick = { navigator.push(SeriesRoute(it.id, true)) },
                onSeriesLongClick = { series ->
                    scope.launch(Dispatchers.IO) {
                        val duplicates = viewModel.getDuplicateLibrarySeries(series)
                        when {
                            series.favorite -> viewModel.setDialog(BrowseSourceViewModel.Dialog.RemoveSeries(series))
                            duplicates.isNotEmpty() -> viewModel.setDialog(
                                BrowseSourceViewModel.Dialog.AddDuplicateSeries(series, duplicates),
                            )
                            else -> viewModel.addFavorite(series)
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
            )
        }

        if (isBrowsing) {
            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = pagerState,
                verticalAlignment = Alignment.Top,
                key = { listings[it].key },
            ) { page ->
                content(viewModel.getSeries(listings[page]).collectAsLazyPagingItems())
            }
        } else {
            content(viewModel.searchResults.collectAsLazyPagingItems())
        }
    }

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is BrowseSourceViewModel.Dialog.Filter -> {
            SourceSettingsDialog(
                viewModel = viewModel,
                filters = state.filters,
                onDismissRequest = onDismissRequest,
            )
        }
        is BrowseSourceViewModel.Dialog.AddDuplicateSeries -> {
            DuplicateSeriesDialog(
                duplicates = dialog.duplicates,
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.addFavorite(dialog.series) },
                onOpenSeries = { navigator.push(SeriesRoute(it.id)) },
                onMigrate = { viewModel.setDialog(BrowseSourceViewModel.Dialog.Migrate(dialog.series, it)) },
            )
        }

        is BrowseSourceViewModel.Dialog.Migrate -> {
            MigrateSeriesDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.target] so we show [dialog.current].
                onClickTitle = { navigator.push(SeriesRoute(dialog.current.id)) },
                onDismissRequest = onDismissRequest,
            )
        }
        is BrowseSourceViewModel.Dialog.RemoveSeries -> {
            RemoveSeriesDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = {
                    viewModel.changeSeriesFavorite(dialog.series)
                },
                seriesToRemove = dialog.series,
            )
        }
        is BrowseSourceViewModel.Dialog.ChangeSeriesCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.changeSeriesFavorite(dialog.series)
                    viewModel.moveSeriesToCategories(dialog.series, include)
                },
            )
        }
        else -> {}
    }

    ResultEffect<BrowseSearchEvent> {
        if (it.genre) viewModel.searchGenre(it.query) else viewModel.search(it.query)
    }
}

data class BrowseSearchEvent(val query: String, val genre: Boolean = false)
