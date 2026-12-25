package com.allanabiud.himon.ui.browse.migration.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.result.LocalResultEventBus
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.MigrateSourceSearchRoute
import com.allanabiud.himon.core.navigation.MigrationListRoute
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.feature.migration.dialog.MigrateSeriesDialog
import com.allanabiud.himon.feature.migration.list.MatchOverrideEvent
import com.allanabiud.himon.presentation.browse.MigrateSearchScreen
import com.allanabiud.himon.ui.browse.source.globalsearch.SearchViewModel
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
@Composable
fun MigrateSearchScreen(seriesId: Long) {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current

    val viewModel =
        assistedMetroViewModel<MigrateSearchViewModel, MigrateSearchViewModel.Factory> { create(seriesId = seriesId) }
    val state by viewModel.state.collectAsState()

    MigrateSearchScreen(
        state = state,
        fromSourceId = state.from?.source,
        navigateUp = navigator::pop,
        onChangeSearchQuery = viewModel::updateSearchQuery,
        onSearch = { viewModel.search() },
        getSeries = { viewModel.getSeries(it) },
        onChangeSearchFilter = viewModel::setSourceFilter,
        onToggleResults = viewModel::toggleFilterResults,
        onClickSource = { navigator.push(MigrateSourceSearchRoute(state.from!!.id, it.id, state.searchQuery)) },
        onClickItem = {
            val migrateListRoute = navigator
                .routes.filterIsInstance<MigrationListRoute>()
                .lastOrNull()

            if (migrateListRoute == null) {
                viewModel.setMigrateDialog(seriesId, it)
            } else {
                resultEventBus.sendResult(
                    result = MatchOverrideEvent(current = seriesId, target = it.id),
                )
                navigator.popTo { screen -> screen is MigrationListRoute }
            }
        },
        onLongClickItem = { navigator.push(SeriesRoute(it.id, true)) },
    )

    when (val dialog = state.dialog) {
        is SearchViewModel.Dialog.Migrate -> {
            MigrateSeriesDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.current] so we show [dialog.target].
                onClickTitle = { navigator.push(SeriesRoute(dialog.target.id, true)) },
                onDismissRequest = { viewModel.clearDialog() },
                onComplete = { navigator.replace(SeriesRoute(dialog.target.id)) },
            )
        }
        else -> {}
    }
}
