package com.allanabiud.himon.ui.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.navigation.CategoryRoute
import com.allanabiud.himon.core.navigation.GlobalSearchRoute
import com.allanabiud.himon.core.navigation.HistoryRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.MigrationConfigRoute
import com.allanabiud.himon.core.navigation.SeriesRoute
import com.allanabiud.himon.data.library.LibraryUpdateWorker
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Help
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.category.components.ChangeCategoryDialog
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.screens.EmptyScreenAction
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.library.DeleteLibrarySeriesDialog
import com.allanabiud.himon.presentation.library.LibrarySettingsDialog
import com.allanabiud.himon.presentation.library.components.ContinueReadingSection
import com.allanabiud.himon.presentation.library.components.LibraryContent
import com.allanabiud.himon.presentation.library.components.LibraryToolbar
import com.allanabiud.himon.presentation.more.onboarding.GETTING_STARTED_URL
import com.allanabiud.himon.presentation.series.components.DeleteIssuesDialog
import com.allanabiud.himon.presentation.series.components.LibraryBottomActionMenu
import com.allanabiud.himon.presentation.series.components.SeriesBottomActionMenu
import com.allanabiud.himon.ui.home.ShowBottomNavEvent
import com.allanabiud.himon.ui.home.TopLevelRoute
import com.allanabiud.himon.ui.main.MainActivity
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.util.system.workManager
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

@Composable
fun LibraryTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resultBus = LocalResultEventBus.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val viewModel = metroViewModel<LibraryViewModel>()
    val settingsViewModel = metroViewModel<LibrarySettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val onClickRefresh: suspend (Category?) -> Boolean = { category ->
        val started = LibraryUpdateWorker.startNow(context.workManager, category)
        scope.launch {
            val msgRes = when {
                !started -> MR.strings.update_already_running
                category != null -> MR.strings.updating_category
                else -> MR.strings.updating_library
            }
            snackbarHostState.showSnackbar(context.stringResource(msgRes))
        }
        started
    }

    Scaffold(
        topBar = { scrollBehavior ->
            val title = state.getToolbarTitle(
                defaultTitle = stringResource(MR.strings.label_library),
                defaultCategoryTitle = stringResource(MR.strings.label_default),
                page = state.coercedActiveCategoryIndex,
            )
            LibraryToolbar(
                hasActiveFilters = state.hasActiveFilters,
                selectedCount = state.selectedCount,
                title = title,
                onClickUnselectAll = viewModel::clearSelection,
                onClickSelectAll = viewModel::selectAll,
                onClickInvertSelection = viewModel::invertSelection,
                onClickHistory = { navigator.push(HistoryRoute) },
                onClickFilter = viewModel::showSettingsDialog,
                onClickRefresh = { scope.launch { onClickRefresh(state.activeCategory) } },
                onClickGlobalUpdate = { scope.launch { onClickRefresh(null) } },
                onClickOpenRandomSeries = {
                    scope.launch {
                        val randomItem = viewModel.getRandomLibraryItemForCurrentCategory()
                        if (randomItem != null) {
                            navigator.push(SeriesRoute(randomItem.librarySeries.series.id))
                        } else {
                            snackbarHostState.showSnackbar(
                                context.stringResource(MR.strings.information_no_entries_found),
                            )
                        }
                    }
                },
                searchQuery = state.searchQuery,
                onSearchQueryChange = viewModel::search,
                // For scroll overlay when no tab
                scrollBehavior = scrollBehavior.takeIf { !state.showCategoryTabs },
            )
        },
        bottomBar = {
            Box(contentAlignment = Alignment.BottomCenter) {
                LibraryBottomActionMenu(
                    visible = state.selection.isNotEmpty(),
                    onChangeCategoryClicked = viewModel::openChangeCategoryDialog,
                    onMarkAsReadClicked = { viewModel.markReadSelection(true) },
                    onMarkAsUnreadClicked = { viewModel.markReadSelection(false) },
                    onDownloadClicked = viewModel::performDownloadAction
                        .takeIf { state.selectedSeries.fastAll { !it.isLocal() } },
                    onDeleteClicked = viewModel::openDeleteSeriesDialog,
                    onMigrateClicked = {
                        val selection = state.selection
                        viewModel.clearSelection()
                        navigator.push(MigrationConfigRoute(selection))
                    },
                )
                SelectedIssuesMenu(state.selectedIssues, viewModel)
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        when {
            state.isLoading -> {
                LoadingScreen(Modifier.padding(contentPadding))
            }
            state.searchQuery.isNullOrEmpty() && !state.hasActiveFilters && state.isLibraryEmpty -> {
                val handler = LocalUriHandler.current
                EmptyScreen(
                    stringRes = MR.strings.information_empty_library,
                    modifier = Modifier.padding(contentPadding),
                    actions = listOf(
                        EmptyScreenAction(
                            stringRes = MR.strings.getting_started_guide,
                            icon = MaterialSymbols.AutoMirroredRounded.Help,
                            onClick = { handler.openUri(GETTING_STARTED_URL) },
                        ),
                    ),
                )
            }
            else -> {
                LibraryContent(
                    categories = state.displayedCategories,
                    searchQuery = state.searchQuery,
                    selection = state.selection,
                    getContinueReading = { category ->
                        val issues = state.getIssuesToContinue(category)
                        val section: @Composable (Modifier) -> Unit = { modifier ->
                            ContinueReadingSection(
                                issues = issues,
                                style = state.continueReadingStyle,
                                selection = state.selectedIssueIds,
                                onClickIssue = { issue ->
                                    if (state.selectedIssues.isNotEmpty()) {
                                        viewModel.toggleIssueSelection(issue)
                                    } else {
                                        context.startActivity(
                                            ReaderActivity.newIntent(context, issue.seriesId, issue.id),
                                        )
                                    }
                                },
                                onLongClickIssue = { issue ->
                                    viewModel.toggleIssueSelection(issue)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                modifier = modifier,
                            )
                        }
                        section.takeIf { issues.isNotEmpty() }
                    },
                    contentPadding = contentPadding,
                    currentPage = state.coercedActiveCategoryIndex,
                    hasActiveFilters = state.hasActiveFilters,
                    showPageTabs = state.showCategoryTabs || !state.searchQuery.isNullOrEmpty(),
                    onChangeCurrentPage = viewModel::updateActiveCategoryIndex,
                    onClickSeries = { navigator.push(SeriesRoute(it)) },
                    onContinueReadingClicked = { it: LibrarySeries ->
                        scope.launch {
                            val issue = viewModel.getNextUnreadIssue(it.series)
                            if (issue != null) {
                                context.startActivity(
                                    ReaderActivity.newIntent(context, issue.seriesId, issue.id),
                                )
                            } else {
                                snackbarHostState.showSnackbar(context.stringResource(MR.strings.no_next_issue))
                            }
                        }
                        Unit
                    }.takeIf { state.showSeriesContinueButton },
                    onToggleSelection = viewModel::toggleSelection,
                    onToggleRangeSelection = { category, series ->
                        viewModel.toggleRangeSelection(category, series)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onRefresh = { onClickRefresh(state.activeCategory) },
                    onGlobalSearchClicked = {
                        navigator.push(GlobalSearchRoute(viewModel.state.value.searchQuery ?: ""))
                    },
                    getItemCountForCategory = { state.getItemCountForCategory(it) },
                    getDisplayMode = { viewModel.getDisplayMode() },
                    getColumnsForOrientation = { viewModel.getColumnsForOrientation(it) },
                    getItemsForCategory = { state.getItemsForCategory(it) },
                )
            }
        }
    }

    val onDismissRequest = viewModel::closeDialog
    when (val dialog = state.dialog) {
        is LibraryViewModel.Dialog.SettingsSheet -> run {
            LibrarySettingsDialog(
                onDismissRequest = onDismissRequest,
                viewModel = settingsViewModel,
                category = state.activeCategory,
            )
        }
        is LibraryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = {
                    viewModel.clearSelection()
                    navigator.push(CategoryRoute)
                },
                onConfirm = { include, exclude ->
                    viewModel.clearSelection()
                    viewModel.setSeriesCategories(dialog.series, include, exclude)
                },
            )
        }
        is LibraryViewModel.Dialog.DeleteSeries -> {
            DeleteLibrarySeriesDialog(
                containsLocalSeries = dialog.series.any(Series::isLocal),
                onDismissRequest = onDismissRequest,
                onConfirm = { deleteSeries, deleteIssue ->
                    viewModel.removeSeriesList(dialog.series, deleteSeries, deleteIssue)
                    viewModel.clearSelection()
                },
            )
        }
        is LibraryViewModel.Dialog.DeleteIssues -> {
            DeleteIssuesDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.deleteIssues(dialog.issues) },
            )
        }
        null -> {}
    }

    BackHandler(enabled = state.selectionMode || state.searchQuery != null) {
        when {
            state.selectionMode -> viewModel.clearSelection()
            state.searchQuery != null -> viewModel.search(null)
        }
    }

    LaunchedEffect(state.selectionMode, state.dialog) {
        resultBus.sendResult(
            result = ShowBottomNavEvent(!state.selectionMode),
        )
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            (context as? MainActivity)?.ready = true
        }
    }
    // Lets startup be measured up to the library, not just its loading screen
    ReportDrawnWhen { !state.isLoading }

    ResultEffect<LibrarySearchEvent> {
        viewModel.search(it.query)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Library.reselectEventKey) {
        viewModel.showSettingsDialog()
    }
}

/** The actions of the series page for the issues to continue that are selected. */
@Composable
private fun SelectedIssuesMenu(selected: List<LibraryViewModel.SelectedIssue>, viewModel: LibraryViewModel) {
    SeriesBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        onBookmarkClicked = { viewModel.bookmarkSelectedIssues(true) }
            .takeIf { selected.fastAny { !it.issue.bookmark } },
        onRemoveBookmarkClicked = { viewModel.bookmarkSelectedIssues(false) }
            .takeIf { selected.fastAll { it.issue.bookmark } },
        onMarkAsReadClicked = { viewModel.markSelectedIssuesRead(true) },
        onMarkAsUnreadClicked = { viewModel.markSelectedIssuesRead(false) },
        onMarkPreviousAsReadClicked = selected.singleOrNull()?.let { { viewModel.markPreviousIssuesRead(it) } },
        onDownloadClicked = viewModel::downloadSelectedIssues
            .takeIf { selected.fastAny { !it.isDownloaded && !it.series.isLocal() } },
        onDeleteClicked = viewModel::openDeleteIssuesDialog
            .takeIf { selected.fastAny { it.isDownloaded } },
    )
}

data class LibrarySearchEvent(val query: String)
