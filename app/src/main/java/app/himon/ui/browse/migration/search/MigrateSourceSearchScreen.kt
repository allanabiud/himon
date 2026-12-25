package app.himon.ui.browse.migration.search

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.paging.compose.collectAsLazyPagingItems
import app.himon.core.common.Constants
import app.himon.core.navigation.LocalNavigator
import app.himon.core.navigation.MigrationListRoute
import app.himon.core.navigation.SeriesRoute
import app.himon.domain.series.model.Series
import app.himon.feature.migration.dialog.MigrateSeriesDialog
import app.himon.feature.migration.list.MatchOverrideEvent
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.FilterList
import app.himon.local.LocalSource
import app.himon.presentation.browse.BrowseSourceContent
import app.himon.presentation.components.SearchToolbar
import app.himon.presentation.components.columnsPreference
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.screens.LoadingScreen
import app.himon.presentation.core.util.collectAsLazyPagingItems
import app.himon.presentation.core.util.collectAsState
import app.himon.ui.browse.source.browse.BrowseSourceViewModel
import app.himon.ui.browse.source.browse.SourceSettingsDialog
import app.himon.ui.home.TabEvent
import app.himon.util.system.openInBrowser
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
@Composable
fun MigrateSourceSearchScreen(
    currentSeriesId: Long,
    sourceId: Long,
    query: String?,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current

    val viewModel =
        assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
            create(sourceId = sourceId, searchQuery = query)
        }
    val state by viewModel.state.collectAsState()

    val source = state.source
    if (source == null) {
        LoadingScreen()
        return
    }

    val columns by columnsPreference(viewModel.portraitColumns, viewModel.landscapeColumns).collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = { scrollBehavior ->
            SearchToolbar(
                searchQuery = state.toolbarQuery ?: "",
                onChangeSearchQuery = viewModel::setToolbarQuery,
                onClickCloseSearch = navigator::pop,
                onSearch = viewModel::search,
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            SmallExtendedFloatingActionButton(
                text = { Text(text = stringResource(MR.strings.action_filter)) },
                icon = { Icon(MaterialSymbols.Rounded.FilterList, contentDescription = null) },
                onClick = viewModel::openFilterSheet,
                modifier = Modifier.animateFloatingActionButton(
                    visible = state.filters.isNotEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        val openMigrateDialog: (Series) -> Unit = {
            val migrateListRoute = navigator
                .routes.filterIsInstance<MigrationListRoute>()
                .lastOrNull()

            if (migrateListRoute == null) {
                viewModel.showMigrateDialog(currentSeriesId = currentSeriesId, target = it)
            } else {
                resultEventBus.sendResult(
                    result = MatchOverrideEvent(current = currentSeriesId, target = it.id),
                )
                navigator.popTo { screen -> screen is MigrationListRoute }
            }
        }
        val listing = source.listings.firstOrNull()
        val seriesList = if (state.search == null && listing != null) {
            viewModel.getSeries(listing).collectAsLazyPagingItems()
        } else {
            viewModel.searchResults.collectAsLazyPagingItems()
        }
        BrowseSourceContent(
            source = source,
            seriesList = seriesList,
            columns = if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns),
            displayMode = viewModel.displayMode,
            snackbarHostState = snackbarHostState,
            contentPadding = paddingValues,
            onOpenInBrowser = { source.homeUrl?.let(context::openInBrowser) },
            onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
            onLocalSourceHelpClick = { uriHandler.openUri(LocalSource.HELP_URL) },
            onSeriesClick = openMigrateDialog,
            onSeriesLongClick = { navigator.push(SeriesRoute(it.id, true)) },
        )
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
        is BrowseSourceViewModel.Dialog.Migrate -> {
            MigrateSeriesDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.current] so we show [dialog.target].
                onClickTitle = { navigator.push(SeriesRoute(dialog.target.id)) },
                onDismissRequest = onDismissRequest,
                onComplete = {
                    navigator.popToRoot()
                    resultEventBus.sendResult<TabEvent>(TabEvent.Browse())
                    navigator.push(SeriesRoute(dialog.target.id))
                },
            )
        }
        else -> {}
    }
}
