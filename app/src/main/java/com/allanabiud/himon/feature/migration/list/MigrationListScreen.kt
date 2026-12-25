package com.allanabiud.himon.feature.migration.list

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.MigrateSearchRoute
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.feature.migration.list.components.MigrationExitDialog
import com.allanabiud.himon.feature.migration.list.components.MigrationProgressDialog
import com.allanabiud.himon.feature.migration.list.components.MigrationSeriesDialog
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.util.system.toast
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
fun MigrationListScreen(
    seriesIds: Collection<Long>,
    extraSearchQuery: String?,
) {
    val navigator = LocalNavigator.current
    val viewModel =
        assistedMetroViewModel<MigrationListViewModel, MigrationListViewModel.Factory> {
            create(seriesIds = seriesIds, extraSearchQuery = extraSearchQuery)
        }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    ResultEffect<MatchOverrideEvent> {
        viewModel.useSeriesForMigration(
            current = it.current,
            target = it.target,
            onMissingIssues = {
                context.toast(MR.strings.migrationListScreen_matchWithoutIssueToast, Toast.LENGTH_LONG)
            },
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.navigateBackEvent.collect {
            navigator.pop()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.migrationFailedEvent.collect {
            context.toast(
                context.stringResource(MR.strings.migrationListScreen_migrationFailedToast, it),
                Toast.LENGTH_LONG,
            )
        }
    }
    MigrationListScreenContent(
        items = state.items,
        migrationComplete = state.migrationComplete,
        finishedCount = state.finishedCount,
        onItemClick = {
            navigator.push(SeriesRoute(it.id, true))
        },
        onSearchManually = { migrationItem ->
            navigator.push(MigrateSearchRoute(migrationItem.series.id))
        },
        onSkip = { viewModel.removeSeries(it) },
        onMigrate = { viewModel.migrateNow(seriesId = it, replace = true) },
        onCopy = { viewModel.migrateNow(seriesId = it, replace = false) },
        openMigrationDialog = viewModel::showMigrateDialog,
    )

    when (val dialog = state.dialog) {
        is MigrationListViewModel.Dialog.Migrate -> {
            MigrationSeriesDialog(
                onDismissRequest = viewModel::dismissDialog,
                copy = dialog.copy,
                totalCount = dialog.totalCount,
                skippedCount = dialog.skippedCount,
                onMigrate = {
                    if (dialog.copy) {
                        viewModel.copySeriesList()
                    } else {
                        viewModel.migrateSeriesList()
                    }
                },
            )
        }
        is MigrationListViewModel.Dialog.Progress -> {
            MigrationProgressDialog(
                progress = dialog.progress,
                exitMigration = viewModel::cancelMigrate,
            )
        }
        MigrationListViewModel.Dialog.Exit -> {
            MigrationExitDialog(
                onDismissRequest = viewModel::dismissDialog,
                exitMigration = navigator::pop,
            )
        }
        null -> Unit
    }

    BackHandler(true) {
        viewModel.showExitDialog()
    }
}

data class MatchOverrideEvent(val current: Long, val target: Long)
