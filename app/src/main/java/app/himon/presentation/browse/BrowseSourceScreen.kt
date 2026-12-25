package app.himon.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import app.himon.core.common.i18n.stringResource
import app.himon.domain.library.model.LibraryDisplayMode
import app.himon.domain.series.model.Series
import app.himon.domain.source.model.StubSource
import app.himon.domain.source.model.visualName
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.automirroredrounded.Help
import app.himon.icons.materialsymbols.rounded.Public
import app.himon.icons.materialsymbols.rounded.Refresh
import app.himon.local.LocalSource
import app.himon.presentation.browse.components.BrowseSourceComfortableGrid
import app.himon.presentation.browse.components.BrowseSourceCompactGrid
import app.himon.presentation.browse.components.BrowseSourceList
import app.himon.presentation.components.AppBar
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.screens.EmptyScreen
import app.himon.presentation.core.screens.EmptyScreenAction
import app.himon.presentation.core.screens.LoadingScreen
import app.himon.presentation.util.formattedMessage
import app.himon.source.Source
import kotlinx.coroutines.flow.StateFlow

@Composable
fun BrowseSourceContent(
    source: Source?,
    seriesList: LazyPagingItems<StateFlow<Series>>,
    columns: GridCells,
    displayMode: LibraryDisplayMode,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    onOpenInBrowser: () -> Unit,
    onHelpClick: () -> Unit,
    onLocalSourceHelpClick: () -> Unit,
    onSeriesClick: (Series) -> Unit,
    onSeriesLongClick: (Series) -> Unit,
) {
    val context = LocalContext.current

    val errorState = seriesList.loadState.refresh.takeIf { it is LoadState.Error }
        ?: seriesList.loadState.append.takeIf { it is LoadState.Error }

    val getErrorMessage: (LoadState.Error) -> String = { state ->
        with(context) { state.error.formattedMessage }
    }

    LaunchedEffect(errorState) {
        if (seriesList.itemCount > 0 && errorState != null && errorState is LoadState.Error) {
            val result = snackbarHostState.showSnackbar(
                message = getErrorMessage(errorState),
                actionLabel = context.stringResource(MR.strings.action_retry),
                duration = SnackbarDuration.Indefinite,
            )
            when (result) {
                SnackbarResult.Dismissed -> snackbarHostState.currentSnackbarData?.dismiss()
                SnackbarResult.ActionPerformed -> seriesList.retry()
            }
        }
    }

    if (seriesList.itemCount == 0 && seriesList.loadState.refresh is LoadState.Loading) {
        LoadingScreen(Modifier.padding(contentPadding))
        return
    }

    if (seriesList.itemCount == 0) {
        EmptyScreen(
            modifier = Modifier.padding(contentPadding),
            message = when (errorState) {
                is LoadState.Error -> getErrorMessage(errorState)
                else -> stringResource(MR.strings.no_results_found)
            },
            actions = if (source is LocalSource) {
                listOf(
                    EmptyScreenAction(
                        stringRes = MR.strings.local_source_help_guide,
                        icon = MaterialSymbols.AutoMirroredRounded.Help,
                        onClick = onLocalSourceHelpClick,
                    ),
                )
            } else {
                listOf(
                    EmptyScreenAction(
                        stringRes = MR.strings.action_retry,
                        icon = MaterialSymbols.Rounded.Refresh,
                        onClick = seriesList::refresh,
                    ),
                    EmptyScreenAction(
                        stringRes = MR.strings.action_open_in_browser,
                        icon = MaterialSymbols.Rounded.Public,
                        onClick = onOpenInBrowser,
                    ),
                    EmptyScreenAction(
                        stringRes = MR.strings.label_help,
                        icon = MaterialSymbols.AutoMirroredRounded.Help,
                        onClick = onHelpClick,
                    ),
                )
            },
        )

        return
    }

    when (displayMode) {
        LibraryDisplayMode.ComfortableGrid -> {
            BrowseSourceComfortableGrid(
                seriesList = seriesList,
                columns = columns,
                contentPadding = contentPadding,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }
        LibraryDisplayMode.List -> {
            BrowseSourceList(
                seriesList = seriesList,
                contentPadding = contentPadding,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }
        LibraryDisplayMode.CompactGrid, LibraryDisplayMode.CoverOnlyGrid -> {
            BrowseSourceCompactGrid(
                seriesList = seriesList,
                columns = columns,
                showTitle = displayMode == LibraryDisplayMode.CompactGrid,
                contentPadding = contentPadding,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }
    }
}

@Composable
internal fun MissingSourceScreen(
    source: StubSource,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = source.name,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        EmptyScreen(
            message = stringResource(MR.strings.source_not_installed, source.visualName),
            modifier = Modifier.padding(paddingValues),
        )
    }
}
