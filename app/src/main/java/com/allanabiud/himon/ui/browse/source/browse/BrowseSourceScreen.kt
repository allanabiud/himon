package com.allanabiud.himon.ui.browse.source.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.allanabiud.himon.core.common.i18n.pluralStringResource
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.navigation.BrowseSourceRoute
import com.allanabiud.himon.core.navigation.CategoryRoute
import com.allanabiud.himon.core.navigation.LocalAssistUrl
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.core.navigation.ShelfRoute
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.feature.migration.dialog.MigrateSeriesDialog
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.presentation.browse.BrowseSourceContent
import com.allanabiud.himon.presentation.browse.MissingSourceScreen
import com.allanabiud.himon.presentation.browse.SourceEmptyScreen
import com.allanabiud.himon.presentation.browse.components.BrowseSourceToolbar
import com.allanabiud.himon.presentation.browse.components.RemoveSeriesDialog
import com.allanabiud.himon.presentation.category.components.ChangeCategoryDialog
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.columnsPreference
import com.allanabiud.himon.presentation.core.components.PillTabs
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.collectAsLazyPagingItems
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.series.DuplicateSeriesDialog
import com.allanabiud.himon.presentation.series.components.SeriesBottomActionMenu
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.util.system.openInBrowser
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.StateFlow

@Composable
fun BrowseSourceScreen(
    sourceId: Long,
    searchQuery: String?,
    shelf: ShelfRoute? = null,
) {
    val viewModel =
        assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
            create(
                sourceId = sourceId,
                searchQuery = searchQuery,
                listing = shelf?.let { Listing(it.key, it.name) },
            )
        }
    val state by viewModel.state.collectAsState()

    val navigator = LocalNavigator.current
    val setAssistUrl = LocalAssistUrl.current
    val navigateUp: () -> Unit = {
        if (state.canCloseSearch) viewModel.closeSearch() else navigator.pop()
    }

    BackHandler(enabled = state.selection.isNotEmpty() || state.canCloseSearch) {
        if (state.selection.isNotEmpty()) viewModel.clearSelection() else viewModel.closeSearch()
    }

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

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(
                when (event) {
                    is BrowseSourceViewModel.Event.Failed -> with(context) { event.error.formattedMessage }
                    is BrowseSourceViewModel.Event.Downloading -> if (event.issueCount == 0) {
                        context.stringResource(MR.strings.already_downloaded)
                    } else {
                        context.pluralStringResource(
                            MR.plurals.downloading_issues,
                            event.issueCount,
                            event.issueCount,
                        )
                    }
                },
            )
        }
    }

    LaunchedEffect(source) {
        setAssistUrl(source.homeUrl)
    }

    val columns by columnsPreference(viewModel.portraitColumns, viewModel.landscapeColumns).collectAsState()

    val hidesLibrarySeries by viewModel.hideInLibraryItems.collectAsState()
    val continueReadingStyle by viewModel.continueReadingStyle.collectAsState()
    val listings = state.listings
    val isBrowsing = state.search == null && listings.isNotEmpty()
    val isHome = isBrowsing && shelf == null
    var showsFolders by rememberSaveable { mutableStateOf(shelf?.showsFolders == true) }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(Unit) {},
            ) {
                if (state.selection.isNotEmpty()) {
                    AppBar(
                        title = null,
                        actionModeCounter = state.selection.size,
                        onCancelActionMode = viewModel::clearSelection,
                    )
                } else {
                    BrowseSourceToolbar(
                        searchQuery = state.toolbarQuery,
                        onSearchQueryChange = viewModel::setToolbarQuery,
                        source = source,
                        title = shelf?.name ?: source.name,
                        subtitle = source.name.takeIf { shelf != null },
                        hasActiveFilters = state.search?.isFiltered == true,
                        hasFilters = state.filters.isNotEmpty(),
                        onFilterClick = viewModel::openFilterSheet,
                        navigateUp = navigateUp,
                        onOpenInBrowser = onOpenInBrowser,
                        onHelpClick = onHelpClick,
                        onSearch = viewModel::search,
                    )
                }

                if (isBrowsing && shelf?.hasFolders == true) {
                    PillTabs(
                        titles = listOf(
                            stringResource(MR.strings.label_titles_section),
                            stringResource(MR.strings.folders),
                        ),
                        selectedIndex = if (showsFolders) 1 else 0,
                        onSelect = { showsFolders = it == 1 },
                    )
                } else if (!isHome) {
                    HorizontalDivider()
                }
            }
        },
        bottomBar = {
            SelectedSeriesMenu(state.selection.values, isLocal = source is LocalSource, viewModel)
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        val onSeriesClick: (Series) -> Unit = {
            if (state.selection.isEmpty()) navigator.push(SeriesRoute(it.id, true)) else viewModel.toggleSelection(it)
        }
        val onSeriesLongClick: (Series) -> Unit = {
            viewModel.toggleSelection(it)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val onOpenShelf: (ShelfRoute) -> Unit = {
            viewModel.clearSelection()
            navigator.push(BrowseSourceRoute(sourceId, shelf = it))
        }
        val gridColumns = if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns)
        val emptyScreen: @Composable (String, () -> Unit) -> Unit = { message, onRetry ->
            SourceEmptyScreen(
                source = source,
                message = message,
                onRetry = onRetry,
                onOpenInBrowser = onOpenInBrowser,
                onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
                onLocalSourceHelpClick = onHelpClick,
                modifier = Modifier.padding(paddingValues),
            )
        }
        val content: @Composable (LazyPagingItems<StateFlow<Series>>) -> Unit = { seriesList ->
            BrowseSourceContent(
                source = source,
                seriesList = seriesList,
                columns = gridColumns,
                displayMode = viewModel.displayMode,
                snackbarHostState = snackbarHostState,
                contentPadding = paddingValues,
                selection = state.selection.keys,
                onOpenInBrowser = onOpenInBrowser,
                onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
                onLocalSourceHelpClick = onHelpClick,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }

        when {
            !isBrowsing -> content(viewModel.searchResults.collectAsLazyPagingItems())
            shelf == null -> SourceHomeContent(
                sourceId = sourceId,
                continueReadingStyle = continueReadingStyle,
                everything = { viewModel.getSeries(it).collectAsLazyPagingItems() },
                columns = gridColumns,
                displayMode = viewModel.displayMode,
                contentPadding = paddingValues,
                selection = state.selection.keys,
                snackbarHostState = snackbarHostState,
                onOpenShelf = onOpenShelf,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
                emptyScreen = emptyScreen,
            )
            showsFolders -> SourceFolderContent(
                sourceId = sourceId,
                shelf = shelf,
                columns = gridColumns,
                displayMode = viewModel.displayMode,
                hidesLibrarySeries = hidesLibrarySeries,
                contentPadding = paddingValues,
                selection = state.selection.keys,
                onOpenShelf = onOpenShelf,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
                emptyScreen = emptyScreen,
            )
            else -> content(viewModel.getSeries(Listing(shelf.key, shelf.name)).collectAsLazyPagingItems())
        }
    }

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is BrowseSourceViewModel.Dialog.Filter -> {
            SourceSettingsDialog(
                viewModel = viewModel,
                filters = state.filters,
                isHome = isHome,
                listsSeries = !isHome || source is LocalSource,
                onDismissRequest = onDismissRequest,
            )
        }
        is BrowseSourceViewModel.Dialog.AddDuplicateSeries -> {
            DuplicateSeriesDialog(
                duplicates = dialog.duplicates,
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.addFavorites(listOf(dialog.series)) },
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
                    dialog.series.forEach(viewModel::changeSeriesFavorite)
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
                    dialog.series.forEach {
                        viewModel.changeSeriesFavorite(it)
                        viewModel.moveSeriesToCategories(it, include)
                    }
                },
            )
        }
        else -> {}
    }

    ResultEffect<BrowseSearchEvent> {
        if (it.genre) viewModel.searchGenre(it.query) else viewModel.search(it.query)
    }
}

@Composable
private fun SelectedSeriesMenu(selected: Collection<Series>, isLocal: Boolean, viewModel: BrowseSourceViewModel) {
    // Keeps its buttons while it slides away
    val lastSelected = remember { arrayOf(selected) }
    if (selected.isNotEmpty()) lastSelected[0] = selected
    val isInLibrary = lastSelected[0].all { it.favorite }

    SeriesBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        onAddToLibraryClicked = viewModel::addSelectionToLibrary.takeUnless { isInLibrary },
        onRemoveFromLibraryClicked = viewModel::openRemoveSelectionDialog.takeIf { isInLibrary },
        onMarkAsReadClicked = { viewModel.markSelectionRead(true) },
        onMarkAsUnreadClicked = { viewModel.markSelectionRead(false) },
        onDownloadClicked = viewModel::downloadSelection.takeUnless { isLocal },
    )
}

data class BrowseSearchEvent(val query: String, val genre: Boolean = false)
