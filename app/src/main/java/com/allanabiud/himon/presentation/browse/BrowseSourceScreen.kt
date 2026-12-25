package com.allanabiud.himon.presentation.browse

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
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.domain.source.model.visualName
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Help
import com.allanabiud.himon.icons.materialsymbols.rounded.Public
import com.allanabiud.himon.icons.materialsymbols.rounded.Refresh
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.presentation.browse.components.BrowseSourceComfortableGrid
import com.allanabiud.himon.presentation.browse.components.BrowseSourceCompactGrid
import com.allanabiud.himon.presentation.browse.components.BrowseSourceList
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.screens.EmptyScreenAction
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.source.Source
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
    selection: Set<Long> = emptySet(),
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
        SourceEmptyScreen(
            source = source,
            message = when (errorState) {
                is LoadState.Error -> getErrorMessage(errorState)
                else -> stringResource(MR.strings.no_results_found)
            },
            onRetry = seriesList::refresh,
            onOpenInBrowser = onOpenInBrowser,
            onHelpClick = onHelpClick,
            onLocalSourceHelpClick = onLocalSourceHelpClick,
            modifier = Modifier.padding(contentPadding),
        )

        return
    }

    when (displayMode) {
        LibraryDisplayMode.ComfortableGrid -> {
            BrowseSourceComfortableGrid(
                seriesList = seriesList,
                columns = columns,
                contentPadding = contentPadding,
                selection = selection,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }
        LibraryDisplayMode.List -> {
            BrowseSourceList(
                seriesList = seriesList,
                contentPadding = contentPadding,
                selection = selection,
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
                selection = selection,
                onSeriesClick = onSeriesClick,
                onSeriesLongClick = onSeriesLongClick,
            )
        }
    }
}

@Composable
internal fun SourceEmptyScreen(
    source: Source?,
    message: String,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onHelpClick: () -> Unit,
    onLocalSourceHelpClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyScreen(
        modifier = modifier,
        message = message,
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
                    onClick = onRetry,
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
