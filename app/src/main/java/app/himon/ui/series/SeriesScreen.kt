package app.himon.ui.series

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import app.himon.core.common.util.system.logcat
import app.himon.core.navigation.BrowseSourceRoute
import app.himon.core.navigation.CategoryRoute
import app.himon.core.navigation.GlobalSearchRoute
import app.himon.core.navigation.HomeRoute
import app.himon.core.navigation.LocalAssistUrl
import app.himon.core.navigation.LocalNavigator
import app.himon.core.navigation.MigrationConfigRoute
import app.himon.core.navigation.Navigator
import app.himon.core.navigation.SeriesNotesRoute
import app.himon.core.navigation.SeriesRoute
import app.himon.core.navigation.WebViewRoute
import app.himon.data.source.isLocalOrStub
import app.himon.data.source.isOnline
import app.himon.domain.issue.model.Issue
import app.himon.domain.series.model.Series
import app.himon.domain.source.model.toSourceSeries
import app.himon.feature.migration.dialog.MigrateSeriesDialog
import app.himon.presentation.browse.components.RemoveSeriesDialog
import app.himon.presentation.category.components.ChangeCategoryDialog
import app.himon.presentation.components.columnsPreference
import app.himon.presentation.core.screens.LoadingScreen
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.core.util.isTabletUi
import app.himon.presentation.series.DuplicateSeriesDialog
import app.himon.presentation.series.EditCoverAction
import app.himon.presentation.series.IssueSettingsDialog
import app.himon.presentation.series.SeriesScreen
import app.himon.presentation.series.components.DeleteIssuesDialog
import app.himon.presentation.series.components.IssueRatingsSheet
import app.himon.presentation.series.components.ScanlatorFilterDialog
import app.himon.presentation.series.components.SeriesCoverDialog
import app.himon.source.Source
import app.himon.ui.browse.source.browse.BrowseSearchEvent
import app.himon.ui.home.TabEvent
import app.himon.ui.reader.ReaderActivity
import app.himon.util.system.copyToClipboard
import app.himon.util.system.toShareIntent
import app.himon.util.system.toast
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority

@Composable
fun SeriesScreen(
    seriesId: Long,
    fromSource: Boolean,
) {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val setAssistUrl = LocalAssistUrl.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isTabletUi = isTabletUi()
    val viewModel =
        assistedMetroViewModel<SeriesViewModel, SeriesViewModel.Factory> {
            create(seriesId = seriesId, isFromSource = fromSource)
        }

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state is SeriesViewModel.State.Loading) {
        LoadingScreen()
        return
    }

    val successState = state as SeriesViewModel.State.Success
    val seriesUrl = remember(successState.series.url, successState.source) {
        getSeriesUrl(successState.series, successState.source)
    }

    LaunchedEffect(seriesUrl) {
        if (seriesUrl != null) setAssistUrl(seriesUrl)
    }

    val issueColumnsPreference = columnsPreference(viewModel.portraitIssueColumns, viewModel.landscapeIssueColumns)
    val issueGridColumns by issueColumnsPreference.collectAsState()

    SeriesScreen(
        state = successState,
        snackbarHostState = viewModel.snackbarHostState,
        isTabletUi = isTabletUi(),
        issueGridColumns = issueGridColumns,
        issueSwipeStartAction = viewModel.issueSwipeStartAction,
        issueSwipeEndAction = viewModel.issueSwipeEndAction,
        navigateUp = navigator::pop,
        onIssueClicked = { openIssue(context, it) },
        onDownloadIssue = viewModel::runIssueDownloadActions.takeIf { !successState.source.isLocalOrStub() },
        downloadProgressProvider = viewModel::getDownloadProgress,
        onAddToLibraryClicked = {
            if (successState.series.favorite) {
                viewModel.showRemoveFromLibraryDialog()
            } else {
                viewModel.toggleFavorite()
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        onWebViewClicked = seriesUrl?.let {
            { navigator.push(WebViewRoute(url = it, initialTitle = successState.series.title)) }
        },
        onWebViewLongClicked = seriesUrl?.let { { context.copyToClipboard(it, it) } },
        onTagSearch = { performGenreSearch(navigator, resultEventBus, it, viewModel.source!!) },
        onFilterButtonClicked = viewModel::showSettingsDialog,
        onRefresh = viewModel::fetchAllFromSource,
        onContinueReading = { continueReading(context, viewModel.getNextUnreadIssue()) },
        onSearch = { query, global -> performSearch(navigator, resultEventBus, query, global) },
        onCoverClicked = viewModel::showCoverDialog,
        onShareClicked = seriesUrl?.let { { shareUrl(context, it) } },
        onDownloadActionClicked = viewModel::runDownloadAction.takeIf { !successState.source.isLocalOrStub() },
        onEditCategoryClicked = viewModel::showChangeCategoryDialog.takeIf { successState.series.favorite },
        onMigrateClicked = {
            navigator.push(MigrationConfigRoute(successState.series.id))
        }.takeIf { successState.series.favorite },
        onRatingClicked = viewModel::showRatingsDialog,
        onEditNotesClicked = { navigator.push(SeriesNotesRoute(seriesId = successState.series.id)) },
        onMultiBookmarkClicked = viewModel::bookmarkIssues,
        onMultiMarkAsReadClicked = viewModel::markIssuesRead,
        onMarkPreviousAsReadClicked = viewModel::markPreviousIssueRead,
        onMultiDeleteClicked = viewModel::showDeleteIssueDialog,
        onIssueSwipe = viewModel::issueSwipe,
        onIssueSelected = viewModel::toggleSelection,
        onAllIssueSelected = viewModel::toggleAllSelection,
        onInvertSelection = viewModel::invertSelection,
    )

    var showScanlatorsDialog by remember { mutableStateOf(false) }

    val onDismissRequest = { viewModel.dismissDialog() }
    when (val dialog = successState.dialog) {
        null -> {}
        SeriesViewModel.Dialog.RemoveFromLibrary -> {
            RemoveSeriesDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = {
                    if (successState.series.favorite) viewModel.toggleFavorite()
                },
                seriesToRemove = successState.series,
            )
        }
        is SeriesViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.moveSeriesToCategoriesAndAddToLibrary(dialog.series, include)
                },
            )
        }
        is SeriesViewModel.Dialog.DeleteIssues -> {
            DeleteIssuesDialog(
                onDismissRequest = onDismissRequest,
                onConfirm = {
                    viewModel.toggleAllSelection(false)
                    viewModel.deleteIssues(dialog.issues)
                },
            )
        }

        is SeriesViewModel.Dialog.DuplicateSeries -> {
            DuplicateSeriesDialog(
                duplicates = dialog.duplicates,
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.toggleFavorite(onRemoved = {}, checkDuplicate = false) },
                onOpenSeries = { navigator.push(SeriesRoute(it.id)) },
                onMigrate = { viewModel.showMigrateDialog(it) },
            )
        }

        is SeriesViewModel.Dialog.Migrate -> {
            MigrateSeriesDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.target] so we show [dialog.current].
                onClickTitle = { navigator.push(SeriesRoute(dialog.current.id)) },
                onDismissRequest = onDismissRequest,
            )
        }
        SeriesViewModel.Dialog.SettingsSheet -> IssueSettingsDialog(
            onDismissRequest = onDismissRequest,
            series = successState.series,
            downloadedOnly = successState.downloadedOnly,
            onDownloadFilterChanged = viewModel::setDownloadedFilter,
            onUnreadFilterChanged = viewModel::setUnreadFilter,
            onBookmarkedFilterChanged = viewModel::setBookmarkedFilter,
            onSortModeChanged = viewModel::setSorting,
            onDisplayModeChanged = viewModel::setDisplayMode,
            onIssueDisplayModeChanged = viewModel::setIssueDisplayMode,
            issueGridColumns = issueGridColumns,
            onIssueGridColumnsChanged = issueColumnsPreference::set,
            onSetAsDefault = viewModel::setCurrentSettingsAsDefault,
            onResetToDefault = viewModel::resetToDefaultSettings,
            scanlatorFilterActive = successState.scanlatorFilterActive,
            onScanlatorFilterClicked = { showScanlatorsDialog = true },
        )
        SeriesViewModel.Dialog.Ratings -> IssueRatingsSheet(
            issues = remember(successState.processedIssues) { successState.processedIssues.map { it.issue } },
            onRate = viewModel::rateIssue,
            onDismissRequest = onDismissRequest,
        )
        SeriesViewModel.Dialog.FullCover -> {
            val vm =
                assistedMetroViewModel<SeriesCoverViewModel, SeriesCoverViewModel.Factory> {
                    create(seriesId = seriesId)
                }
            val series by vm.state.collectAsStateWithLifecycle()
            if (series != null) {
                val getContent = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
                    if (it == null) return@rememberLauncherForActivityResult
                    vm.editCover(context, it)
                }
                SeriesCoverDialog(
                    series = series!!,
                    snackbarHostState = vm.snackbarHostState,
                    isCustomCover = remember(series) { vm.hasCustomCover() },
                    onShareClick = { vm.shareCover(context) },
                    onSaveClick = { vm.saveCover(context) },
                    onEditClick = {
                        when (it) {
                            EditCoverAction.EDIT -> getContent.launch("image/*")
                            EditCoverAction.DELETE -> vm.deleteCustomCover(context)
                            EditCoverAction.ADD_TO_LIBRARY -> vm.addToLibraryWarning(context)
                        }
                    },
                    onDismissRequest = onDismissRequest,
                )
            } else {
                LoadingScreen(Modifier.systemBarsPadding())
            }
        }
    }

    if (showScanlatorsDialog) {
        ScanlatorFilterDialog(
            availableScanlators = successState.availableScanlators,
            excludedScanlators = successState.excludedScanlators,
            onDismissRequest = { showScanlatorsDialog = false },
            onConfirm = viewModel::setExcludedScanlators,
        )
    }
}

private fun continueReading(context: Context, unreadIssue: Issue?) {
    if (unreadIssue != null) openIssue(context, unreadIssue)
}

private fun openIssue(context: Context, issue: Issue) {
    context.startActivity(ReaderActivity.newIntent(context, issue.seriesId, issue.id))
}

private fun getSeriesUrl(series: Series, source: Source): String? = try {
    source.getWebUrl(series.toSourceSeries())
} catch (e: Exception) {
    source.logcat(LogPriority.ERROR, e) { "Failed to get the URL of ${series.title}" }
    null
}

private fun shareUrl(context: Context, url: String) {
    try {
        context.startActivity(url.toUri().toShareIntent(context, type = "text/plain"))
    } catch (e: Exception) {
        context.toast(e.message)
    }
}

/**
 * Perform a search using the provided query.
 *
 * @param query the search query to the parent controller
 */
private fun performSearch(
    navigator: Navigator,
    resultEventBus: ResultEventBus,
    query: String,
    global: Boolean,
) {
    if (global) {
        navigator.push(GlobalSearchRoute(query))
        return
    }

    when (navigator.previous) {
        is HomeRoute -> {
            navigator.pop()
            resultEventBus.sendResult<TabEvent>(TabEvent.Library(query = query))
        }
        is BrowseSourceRoute -> {
            navigator.pop()
            resultEventBus.sendResult(BrowseSearchEvent(query))
        }
    }
}

/**
 * Performs a genre search using the provided genre name.
 *
 * @param genreName the search genre to the parent controller
 */
private fun performGenreSearch(
    navigator: Navigator,
    resultEventBus: ResultEventBus,
    genreName: String,
    source: Source,
) {
    if (navigator.previous is BrowseSourceRoute && source.isOnline()) {
        navigator.pop()
        resultEventBus.sendResult(BrowseSearchEvent(genreName, genre = true))
    } else {
        performSearch(navigator, resultEventBus, genreName, global = false)
    }
}
