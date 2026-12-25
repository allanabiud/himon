package com.allanabiud.himon.ui.browse.migration.series

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.MigrationConfigRoute
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.ArrowForward
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.FastScrollLazyColumn
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.core.util.shouldExpandFAB
import com.allanabiud.himon.presentation.series.components.BaseSeriesListItem
import com.allanabiud.himon.util.system.toast
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun MigrateSeriesScreen(sourceId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel =
        assistedMetroViewModel<MigrateSeriesViewModel, MigrateSeriesViewModel.Factory> { create(sourceId = sourceId) }

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.isLoading) {
        LoadingScreen()
        return
    }

    BackHandler(enabled = state.selectionMode) {
        viewModel.clearSelection()
    }

    val lazyListState = rememberLazyListState()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = state.source!!.name,
                navigateUp = {
                    if (state.selectionMode) {
                        viewModel.clearSelection()
                    } else {
                        navigator.pop()
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            SmallExtendedFloatingActionButton(
                text = { Text(text = stringResource(MR.strings.migrationConfigScreen_continueButtonText)) },
                icon = {
                    Icon(imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward, contentDescription = null)
                },
                onClick = {
                    val selection = state.selection
                    viewModel.clearSelection()
                    navigator.push(MigrationConfigRoute(selection))
                },
                expanded = lazyListState.shouldExpandFAB(),
                modifier = Modifier.animateFloatingActionButton(
                    visible = state.selectionMode,
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }

        MigrateSeriesContent(
            lazyListState = lazyListState,
            contentPadding = contentPadding,
            state = state,
            onClickItem = viewModel::toggleSelection,
            onClickCover = { navigator.push(SeriesRoute(it.id)) },
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                MigrationSeriesEvent.FailedFetchingFavorites -> {
                    context.toast(MR.strings.internal_error)
                }
            }
        }
    }
}

@Composable
private fun MigrateSeriesContent(
    lazyListState: LazyListState,
    contentPadding: PaddingValues,
    state: MigrateSeriesViewModel.State,
    onClickItem: (Series) -> Unit,
    onClickCover: (Series) -> Unit,
) {
    FastScrollLazyColumn(
        state = lazyListState,
        contentPadding = contentPadding + PaddingValues(vertical = 12.dp),
    ) {
        itemsIndexed(state.titles) { index, series ->
            MigrateSeriesItem(
                series = series,
                modifier = Modifier.groupedRow(
                    index = index,
                    count = state.titles.size,
                    isSelected = series.id in state.selection,
                ),
                onClickItem = onClickItem,
                onClickCover = onClickCover,
            )
        }
    }
}

@Composable
private fun MigrateSeriesItem(
    series: Series,
    onClickItem: (Series) -> Unit,
    onClickCover: (Series) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseSeriesListItem(
        modifier = modifier,
        series = series,
        onClickItem = { onClickItem(series) },
        onClickCover = { onClickCover(series) },
    )
}
