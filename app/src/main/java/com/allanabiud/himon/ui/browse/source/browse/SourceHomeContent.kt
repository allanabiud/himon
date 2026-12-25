package com.allanabiud.himon.ui.browse.source.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.paging.compose.LazyPagingItems
import com.allanabiud.himon.core.navigation.ShelfRoute
import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.Favorite
import com.allanabiud.himon.icons.materialsymbols.rounded.FormatListNumbered
import com.allanabiud.himon.presentation.browse.components.BrowseSourceComfortableGridItem
import com.allanabiud.himon.presentation.browse.components.BrowseSourceCompactGridItem
import com.allanabiud.himon.presentation.browse.components.FolderRow
import com.allanabiud.himon.presentation.browse.components.HomeHeader
import com.allanabiud.himon.presentation.browse.components.LibraryCard
import com.allanabiud.himon.presentation.browse.components.RecentSeriesItem
import com.allanabiud.himon.presentation.browse.components.ShelfRow
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.material.PullRefresh
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.library.components.CardWidth
import com.allanabiud.himon.presentation.library.components.CommonSeriesItemDefaults
import com.allanabiud.himon.presentation.library.components.IssueCard
import com.allanabiud.himon.presentation.library.components.IssueCoverItem
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Shelf
import com.allanabiud.himon.ui.reader.ReaderActivity
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.StateFlow

/** What a source opens with. The order, names and looks are the same for all of them. */
@Composable
internal fun SourceHomeContent(
    sourceId: Long,
    continueReadingStyle: ContinueReadingStyle,
    everything: @Composable (Listing) -> LazyPagingItems<StateFlow<Series>>,
    columns: GridCells,
    displayMode: LibraryDisplayMode,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    snackbarHostState: SnackbarHostState,
    onOpenShelf: (ShelfRoute) -> Unit,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
    emptyScreen: @Composable (message: String, onRetry: () -> Unit) -> Unit,
) {
    val viewModel = assistedMetroViewModel<SourceHomeViewModel, SourceHomeViewModel.Factory> { create(sourceId) }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Also after reading, which changes what there is to continue
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose {}
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SourceHomeViewModel.Event.OpenIssue -> context.startActivity(
                    ReaderActivity.newIntent(context, event.issue.seriesId, event.issue.id),
                )
                is SourceHomeViewModel.Event.OpenSeries -> onSeriesClick(event.series)
                is SourceHomeViewModel.Event.Failed ->
                    snackbarHostState.showSnackbar(with(context) { event.error.formattedMessage })
            }
        }
    }

    val home = state.home
    val error = state.error
    val retry = { viewModel.load() }
    if (home == null) {
        if (error != null) {
            emptyScreen(with(context) { error.formattedMessage }, retry)
        } else {
            LoadingScreen(Modifier.padding(contentPadding))
        }
        return
    }
    if (home.everything.count == 0) {
        emptyScreen(stringResource(MR.strings.no_results_found), retry)
        return
    }

    val reading = home.reading.ifEmpty { state.history }
    val seriesList = if (home.libraries.isEmpty()) everything(home.everything.listing) else null

    PullRefresh(
        refreshing = state.isRefreshing,
        enabled = true,
        onRefresh = {
            viewModel.load(isManual = true)
            seriesList?.refresh()
        },
        indicatorPadding = contentPadding,
    ) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding +
                PaddingValues(start = GroupedRows.SidePadding, end = GroupedRows.SidePadding, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridVerticalSpacer),
            horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
        ) {
            if (reading.isNotEmpty() && continueReadingStyle != ContinueReadingStyle.HIDDEN) {
                fullWidth("reading") {
                    ReadingRow(
                        issues = reading,
                        style = continueReadingStyle,
                        openingUrl = state.openingUrl,
                        onSeeAll = home.readingListing?.let { { onOpenShelf(it.toRoute()) } },
                        onClick = viewModel::open,
                        onLongClick = { onSeriesClick(it.series) },
                    )
                }
            }
            if (home.recentlyAdded.isNotEmpty()) {
                fullWidth("recent") {
                    Column {
                        HomeHeader(
                            title = stringResource(MR.strings.home_recently_added),
                            onSeeAll = home.recentListing?.let { { onOpenShelf(it.toRoute()) } },
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = GroupedRows.SidePadding),
                            horizontalArrangement = Arrangement.spacedBy(
                                CommonSeriesItemDefaults.GridHorizontalSpacer,
                            ),
                        ) {
                            items(home.recentlyAdded, key = { it.series.id }) { (series, issue) ->
                                RecentSeriesItem(
                                    series = series,
                                    issue = issue,
                                    isSelected = series.id in selection,
                                    onClick = { onSeriesClick(series) },
                                    onLongClick = { onSeriesLongClick(series) },
                                )
                            }
                        }
                    }
                }
            }
            if (seriesList != null) {
                fullWidth("series") { HomeHeader(title = stringResource(MR.strings.home_all_series)) }
                items(count = seriesList.itemCount) { index ->
                    val series by seriesList[index]?.collectAsState() ?: return@items
                    SeriesItem(series, displayMode, series.id in selection, onSeriesClick, onSeriesLongClick)
                }
            } else {
                fullWidth("libraries") {
                    Libraries(home.libraries, sourceId) { onOpenShelf(it.toRoute()) }
                }
                fullWidth("more") {
                    Column {
                        HomeHeader(title = stringResource(MR.strings.label_more))
                        val allSeries = stringResource(MR.strings.home_all_series)
                        SettingsGroup {
                            home.favorites?.let {
                                ShelfRow(
                                    title = stringResource(MR.strings.home_favorites),
                                    count = it.count,
                                    icon = MaterialSymbols.Rounded.Favorite,
                                    onClick = { onOpenShelf(it.toRoute()) },
                                )
                            }
                            home.lists?.let {
                                ShelfRow(
                                    title = stringResource(MR.strings.home_lists),
                                    count = it.count,
                                    icon = MaterialSymbols.Rounded.FormatListNumbered,
                                    onClick = { onOpenShelf(it.toRoute()) },
                                )
                            }
                            ShelfRow(
                                title = allSeries,
                                count = home.everything.count,
                                icon = MaterialSymbols.Rounded.CollectionsBookmark,
                                onClick = { onOpenShelf(ShelfRoute(home.everything.listing.key, allSeries)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One level of a source's folders: the folders in it, then the series. */
@Composable
internal fun SourceFolderContent(
    sourceId: Long,
    shelf: ShelfRoute,
    columns: GridCells,
    displayMode: LibraryDisplayMode,
    hidesLibrarySeries: Boolean,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    onOpenShelf: (ShelfRoute) -> Unit,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
    emptyScreen: @Composable (message: String, onRetry: () -> Unit) -> Unit,
) {
    val viewModel = assistedMetroViewModel<SourceFolderViewModel, SourceFolderViewModel.Factory> {
        create(sourceId, Listing(shelf.key, shelf.name))
    }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val shownSeries = remember(state, hidesLibrarySeries) {
        (state as? SourceFolderViewModel.State.Ready)?.series.orEmpty()
            .filter { !hidesLibrarySeries || !it.value.favorite }
    }

    when (val current = state) {
        SourceFolderViewModel.State.Loading -> LoadingScreen(Modifier.padding(contentPadding))
        is SourceFolderViewModel.State.Failed ->
            emptyScreen(with(context) { current.error.formattedMessage }, viewModel::load)
        is SourceFolderViewModel.State.Ready -> LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(
                start = GroupedRows.SidePadding,
                top = 4.dp,
                end = GroupedRows.SidePadding,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridVerticalSpacer),
            horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
        ) {
            items(
                count = current.folders.size,
                key = { current.folders[it].listing.key },
                span = { GridItemSpan(maxLineSpan) },
            ) { index ->
                val folder = current.folders[index]
                FolderRow(
                    folder = folder,
                    sourceId = sourceId,
                    onClick = { onOpenShelf(folder.toRoute().copy(showsFolders = folder.hasFolders)) },
                )
            }
            items(count = shownSeries.size) { index ->
                val series by shownSeries[index].collectAsState()
                SeriesItem(series, displayMode, series.id in selection, onSeriesClick, onSeriesLongClick)
            }
        }
    }
}

/** Up to the edges of the screen, so rows can scroll past them. */
private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) {
        Box(
            modifier = Modifier.layout { measurable, constraints ->
                val padding = GroupedRows.SidePadding.roundToPx()
                val placeable = measurable.measure(constraints.offset(horizontal = 2 * padding))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-padding, 0) }
            },
        ) {
            content()
        }
    }
}

private fun Listing.toRoute() = ShelfRoute(key, name)

private fun Shelf.toRoute() = listing.toRoute().copy(hasFolders = hasFolders)

@Composable
private fun ReadingRow(
    issues: List<UnfinishedIssue>,
    style: ContinueReadingStyle,
    openingUrl: String?,
    onSeeAll: (() -> Unit)?,
    onClick: (UnfinishedIssue) -> Unit,
    onLongClick: (UnfinishedIssue) -> Unit,
) {
    Column {
        HomeHeader(title = stringResource(MR.strings.continue_reading), onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = GroupedRows.SidePadding),
            horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
        ) {
            items(issues, key = { it.issue.url }) {
                val isOpening = it.issue.url == openingUrl
                if (style == ContinueReadingStyle.COVERS) {
                    IssueCoverItem(
                        unfinished = it,
                        isSelected = false,
                        onClick = { onClick(it) },
                        onLongClick = { onLongClick(it) },
                        isOpening = isOpening,
                    )
                } else {
                    IssueCard(
                        unfinished = it,
                        isSelected = false,
                        onClick = { onClick(it) },
                        onLongClick = { onLongClick(it) },
                        modifier = if (issues.size == 1) Modifier.fillParentMaxWidth() else Modifier.width(CardWidth),
                        isOpening = isOpening,
                    )
                }
            }
        }
    }
}

@Composable
private fun Libraries(libraries: List<Shelf>, sourceId: Long, onClick: (Shelf) -> Unit) {
    Column {
        HomeHeader(title = stringResource(MR.strings.home_libraries))
        Column(
            modifier = Modifier.padding(horizontal = GroupedRows.SidePadding),
            verticalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridVerticalSpacer),
        ) {
            libraries.chunked(LIBRARIES_PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer)) {
                    row.forEach { library ->
                        LibraryCard(
                            library = library,
                            sourceId = sourceId,
                            onClick = { onClick(library) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(LIBRARIES_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SeriesItem(
    series: Series,
    displayMode: LibraryDisplayMode,
    isSelected: Boolean,
    onClick: (Series) -> Unit,
    onLongClick: (Series) -> Unit,
) {
    if (displayMode == LibraryDisplayMode.ComfortableGrid || displayMode == LibraryDisplayMode.List) {
        BrowseSourceComfortableGridItem(series, isSelected, { onClick(series) }, { onLongClick(series) })
    } else {
        BrowseSourceCompactGridItem(
            series = series,
            showTitle = displayMode == LibraryDisplayMode.CompactGrid,
            isSelected = isSelected,
            onClick = { onClick(series) },
            onLongClick = { onLongClick(series) },
        )
    }
}

private const val LIBRARIES_PER_ROW = 2
