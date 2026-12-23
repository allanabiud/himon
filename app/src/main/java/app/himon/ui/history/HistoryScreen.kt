package app.himon.ui.history

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.himon.core.common.i18n.stringResource
import app.himon.core.navigation.CategoryRoute
import app.himon.core.navigation.LocalNavigator
import app.himon.core.navigation.SeriesRoute
import app.himon.domain.issue.model.Issue
import app.himon.feature.migration.dialog.MigrateSeriesDialog
import app.himon.i18n.MR
import app.himon.presentation.category.components.ChangeCategoryDialog
import app.himon.presentation.history.HistoryScreen
import app.himon.presentation.history.components.HistoryDeleteAllDialog
import app.himon.presentation.history.components.HistoryDeleteDialog
import app.himon.presentation.series.DuplicateSeriesDialog
import app.himon.ui.main.MainActivity
import app.himon.ui.reader.ReaderActivity
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HistoryScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel = metroViewModel<HistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    HistoryScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        navigateUp = navigator::pop,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onClickCover = { navigator.push(SeriesRoute(it)) },
        onClickResume = viewModel::getNextIssueForSeries,
        onDialogChange = viewModel::setDialog,
        onClickFavorite = viewModel::addFavorite,
    )

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is HistoryViewModel.Dialog.Delete -> {
            HistoryDeleteDialog(
                onDismissRequest = onDismissRequest,
                onDelete = { all ->
                    if (all) {
                        viewModel.removeAllFromHistory(dialog.history.seriesId)
                    } else {
                        viewModel.removeFromHistory(dialog.history)
                    }
                },
            )
        }
        is HistoryViewModel.Dialog.DeleteAll -> {
            HistoryDeleteAllDialog(
                onDismissRequest = onDismissRequest,
                onDelete = viewModel::removeAllHistory,
            )
        }
        is HistoryViewModel.Dialog.DuplicateSeries -> {
            DuplicateSeriesDialog(
                duplicates = dialog.duplicates,
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.addFavorite(dialog.series) },
                onOpenSeries = { navigator.push(SeriesRoute(it.id)) },
                onMigrate = { viewModel.showMigrateDialog(dialog.series, it) },
            )
        }
        is HistoryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.moveSeriesToCategoriesAndAddToLibrary(dialog.series, include)
                },
            )
        }
        is HistoryViewModel.Dialog.Migrate -> {
            MigrateSeriesDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.target] so we show [dialog.current].
                onClickTitle = { navigator.push(SeriesRoute(dialog.current.id)) },
                onDismissRequest = onDismissRequest,
            )
        }
        null -> {}
    }

    LaunchedEffect(state.list) {
        if (state.list != null) {
            (context as? MainActivity)?.ready = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { e ->
            when (e) {
                HistoryViewModel.Event.InternalError ->
                    snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))
                HistoryViewModel.Event.HistoryCleared ->
                    snackbarHostState.showSnackbar(context.stringResource(MR.strings.clear_history_completed))
                is HistoryViewModel.Event.OpenIssue -> openIssue(context, snackbarHostState, e.issue)
            }
        }
    }
}

private suspend fun openIssue(context: Context, snackbarHostState: SnackbarHostState, issue: Issue?) {
    if (issue != null) {
        val intent = ReaderActivity.newIntent(context, issue.seriesId, issue.id)
        context.startActivity(intent)
    } else {
        snackbarHostState.showSnackbar(context.stringResource(MR.strings.no_next_issue))
    }
}
