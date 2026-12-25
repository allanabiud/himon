package com.allanabiud.himon.presentation.series

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastMap
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.PlayArrow
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.components.relativeDateText
import com.allanabiud.himon.presentation.components.releaseDateText
import com.allanabiud.himon.presentation.core.components.TwoPanelBox
import com.allanabiud.himon.presentation.core.components.VerticalFastScroller
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.PullRefresh
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.shouldExpandFAB
import com.allanabiud.himon.presentation.library.components.CommonSeriesItemDefaults
import com.allanabiud.himon.presentation.series.components.ExpandableSeriesDescription
import com.allanabiud.himon.presentation.series.components.IssueCover
import com.allanabiud.himon.presentation.series.components.IssueDownloadAction
import com.allanabiud.himon.presentation.series.components.IssueGridItem
import com.allanabiud.himon.presentation.series.components.IssueGridRow
import com.allanabiud.himon.presentation.series.components.IssueHeader
import com.allanabiud.himon.presentation.series.components.MissingIssueCountListItem
import com.allanabiud.himon.presentation.series.components.SeriesActionRow
import com.allanabiud.himon.presentation.series.components.SeriesBottomActionMenu
import com.allanabiud.himon.presentation.series.components.SeriesCoverState
import com.allanabiud.himon.presentation.series.components.SeriesInfoBox
import com.allanabiud.himon.presentation.series.components.SeriesIssueListItem
import com.allanabiud.himon.presentation.series.components.SeriesToolbar
import com.allanabiud.himon.presentation.series.components.issueGridColumns
import com.allanabiud.himon.presentation.series.components.toIssueGridRows
import com.allanabiud.himon.presentation.util.formatIssueNumber
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.ui.series.IssueList
import com.allanabiud.himon.ui.series.SeriesViewModel
import com.allanabiud.himon.util.system.copyToClipboard

@Composable
fun SeriesScreen(
    state: SeriesViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    isTabletUi: Boolean,
    issueGridColumns: Int,
    issueSwipeStartAction: LibraryPreferences.IssueSwipeAction,
    issueSwipeEndAction: LibraryPreferences.IssueSwipeAction,
    navigateUp: () -> Unit,
    onIssueClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    downloadProgressProvider: (issueId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onOpenInBrowser: (() -> Unit)?,
    onCopyLink: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For the full cover
    coverState: SeriesCoverState,
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    onRatingClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Issue>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Issue>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Issue) -> Unit,
    onMultiDeleteClicked: (List<Issue>) -> Unit,

    // For issue swipe
    onIssueSwipe: (IssueList.Item, LibraryPreferences.IssueSwipeAction) -> Unit,

    // Issue selection
    onIssueSelected: (IssueList.Item, Boolean, Boolean) -> Unit,
    onAllIssueSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
) {
    val context = LocalContext.current
    val onCopyTagToClipboard: (tag: String) -> Unit = {
        if (it.isNotEmpty()) {
            context.copyToClipboard(it, it)
        }
    }

    val preferredIssueColumns = issueGridColumns.takeIf { it > 0 }

    if (!isTabletUi) {
        SeriesScreenSmallImpl(
            state = state,
            preferredIssueColumns = preferredIssueColumns,
            snackbarHostState = snackbarHostState,
            issueSwipeStartAction = issueSwipeStartAction,
            issueSwipeEndAction = issueSwipeEndAction,
            navigateUp = navigateUp,
            onIssueClicked = onIssueClicked,
            onDownloadIssue = onDownloadIssue,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onOpenInBrowser = onOpenInBrowser,
            onCopyLink = onCopyLink,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueReading = onContinueReading,
            onSearch = onSearch,
            coverState = coverState,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            onRatingClicked = onRatingClicked,
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
            onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onIssueSwipe = onIssueSwipe,
            onIssueSelected = onIssueSelected,
            onAllIssueSelected = onAllIssueSelected,
            onInvertSelection = onInvertSelection,
        )
    } else {
        SeriesScreenLargeImpl(
            state = state,
            preferredIssueColumns = preferredIssueColumns,
            snackbarHostState = snackbarHostState,
            issueSwipeStartAction = issueSwipeStartAction,
            issueSwipeEndAction = issueSwipeEndAction,
            navigateUp = navigateUp,
            onIssueClicked = onIssueClicked,
            onDownloadIssue = onDownloadIssue,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onOpenInBrowser = onOpenInBrowser,
            onCopyLink = onCopyLink,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterButtonClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueReading = onContinueReading,
            onSearch = onSearch,
            coverState = coverState,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            onRatingClicked = onRatingClicked,
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
            onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onIssueSwipe = onIssueSwipe,
            onIssueSelected = onIssueSelected,
            onAllIssueSelected = onAllIssueSelected,
            onInvertSelection = onInvertSelection,
        )
    }
}

@Composable
private fun SeriesScreenSmallImpl(
    state: SeriesViewModel.State.Success,
    preferredIssueColumns: Int?,
    snackbarHostState: SnackbarHostState,
    issueSwipeStartAction: LibraryPreferences.IssueSwipeAction,
    issueSwipeEndAction: LibraryPreferences.IssueSwipeAction,
    navigateUp: () -> Unit,
    onIssueClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    downloadProgressProvider: (issueId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onOpenInBrowser: (() -> Unit)?,
    onCopyLink: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For the full cover
    coverState: SeriesCoverState,
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    onRatingClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Issue>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Issue>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Issue) -> Unit,
    onMultiDeleteClicked: (List<Issue>) -> Unit,

    // For issue swipe
    onIssueSwipe: (IssueList.Item, LibraryPreferences.IssueSwipeAction) -> Unit,

    // Issue selection
    onIssueSelected: (IssueList.Item, Boolean, Boolean) -> Unit,
    onAllIssueSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
) {
    val density = LocalDensity.current
    val issueListState = rememberLazyListState()
    var fittingIssueColumns by remember { mutableIntStateOf(DEFAULT_ISSUE_COLUMNS) }
    val issueColumns = preferredIssueColumns ?: fittingIssueColumns
    val issueRows = remember(state.issueListItems, issueColumns) {
        state.issueListItems.toIssueGridRows(issueColumns)
    }

    val (issues, listItem, isAnySelected) = remember(state) {
        Triple(
            first = state.processedIssues,
            second = state.issueListItems,
            third = state.isAnySelected,
        )
    }

    BackHandler(enabled = isAnySelected) {
        onAllIssueSelected(false)
    }

    Scaffold(
        topBar = {
            val isFirstItemVisible by remember {
                derivedStateOf { issueListState.firstVisibleItemIndex == 0 }
            }
            val isFirstItemScrolled by remember {
                derivedStateOf { issueListState.firstVisibleItemScrollOffset > 0 }
            }
            val titleAlpha by animateFloatAsState(
                if (!isFirstItemVisible) 1f else 0f,
                label = "Top Bar Title",
            )
            val backgroundAlpha by animateFloatAsState(
                if (!isFirstItemVisible || isFirstItemScrolled) 1f else 0f,
                label = "Top Bar Background",
            )
            SeriesToolbar(
                title = state.series.title,
                hasFilters = state.filterActive,
                navigateUp = navigateUp,
                onClickFilter = onFilterClicked,
                onClickShare = onShareClicked,
                onClickDownload = onDownloadActionClicked,
                onClickRefresh = onRefresh,
                onClickEditCategory = onEditCategoryClicked,
                onClickMigrate = onMigrateClicked,
                actionModeCounter = state.selectedIssues.size,
                onCancelActionMode = { onAllIssueSelected(false) },
                onSelectAll = { onAllIssueSelected(true) },
                onInvertSelection = { onInvertSelection() },
                titleAlphaProvider = { titleAlpha },
                backgroundAlphaProvider = { backgroundAlpha },
            )
        },
        bottomBar = {
            SharedSeriesBottomActionMenu(
                selected = state.selectedIssues,
                onMultiBookmarkClicked = onMultiBookmarkClicked,
                onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
                onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
                onDownloadIssue = onDownloadIssue,
                onMultiDeleteClicked = onMultiDeleteClicked,
                fillFraction = 1f,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            val isFABVisible = state.hasUnreadIssues && !isAnySelected
            SmallExtendedFloatingActionButton(
                text = {
                    Text(
                        text = stringResource(
                            if (state.hasStarted) MR.strings.action_resume else MR.strings.action_start,
                        ),
                    )
                },
                icon = { Icon(imageVector = MaterialSymbols.RoundedFilled.PlayArrow, contentDescription = null) },
                onClick = onContinueReading,
                expanded = issueListState.shouldExpandFAB(),
                modifier = Modifier.animateFloatingActionButton(
                    visible = isFABVisible,
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
    ) { contentPadding ->
        val topPadding = contentPadding.calculateTopPadding()

        PullRefresh(
            refreshing = state.isRefreshingData,
            onRefresh = onRefresh,
            enabled = !isAnySelected,
            indicatorPadding = PaddingValues(top = topPadding),
        ) {
            val layoutDirection = LocalLayoutDirection.current
            VerticalFastScroller(
                listState = issueListState,
                topContentPadding = topPadding,
                endContentPadding = contentPadding.calculateEndPadding(layoutDirection),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxHeight()
                        .onSizeChanged {
                            fittingIssueColumns = issueGridColumns(with(density) { it.width.toDp() })
                        },
                    state = issueListState,
                    contentPadding = PaddingValues(
                        start = contentPadding.calculateStartPadding(layoutDirection),
                        end = contentPadding.calculateEndPadding(layoutDirection),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
                ) {
                    item(
                        key = SeriesScreenItem.INFO_BOX,
                        contentType = SeriesScreenItem.INFO_BOX,
                    ) {
                        SeriesInfoBox(
                            isTabletUi = false,
                            appBarPadding = topPadding,
                            series = state.series,
                            source = remember { state.source },
                            sourceName = state.sourceName,
                            isStubSource = remember { state.source is StubSource },
                            issueCount = state.issues.size,
                            unreadCount = state.unreadCount,
                            averageRating = state.averageRating,
                            onRatingClick = onRatingClicked,
                            coverState = coverState,
                            onCoverClick = onCoverClicked,
                            doSearch = onSearch,
                        )
                    }

                    item(
                        key = SeriesScreenItem.ACTION_ROW,
                        contentType = SeriesScreenItem.ACTION_ROW,
                    ) {
                        SeriesActionRow(
                            favorite = state.series.favorite,
                            onAddToLibraryClicked = onAddToLibraryClicked,
                            onOpenInBrowser = onOpenInBrowser,
                            onCopyLink = onCopyLink,
                            onEditCategory = onEditCategoryClicked,
                            onEditNotes = onEditNotesClicked,
                        )
                    }

                    item(
                        key = SeriesScreenItem.DESCRIPTION_WITH_TAG,
                        contentType = SeriesScreenItem.DESCRIPTION_WITH_TAG,
                    ) {
                        ExpandableSeriesDescription(
                            description = state.series.description,
                            creators = state.series.creators,
                            characters = state.series.characters,
                            teams = state.series.teams,
                            tagsProvider = { state.series.genre },
                            notes = state.series.notes,
                            onNameSearch = { onSearch(it, true) },
                            onTagSearch = onTagSearch,
                            onCopyTagToClipboard = onCopyTagToClipboard,
                            onEditNotes = onEditNotesClicked,
                        )
                    }

                    item(
                        key = SeriesScreenItem.ISSUE_HEADER,
                        contentType = SeriesScreenItem.ISSUE_HEADER,
                    ) {
                        IssueHeader(
                            enabled = !isAnySelected,
                            issueCount = issues.size,
                            publishedCount = state.publishedCount,
                            missingIssueCount = state.missingIssueCount,
                            onClick = onFilterClicked,
                        )
                    }

                    sharedIssueItems(
                        series = state.series,
                        issues = listItem,
                        rows = issueRows,
                        columns = issueColumns,
                        isAnyIssueSelected = state.selectedIssues.isNotEmpty(),
                        issueSwipeStartAction = issueSwipeStartAction,
                        issueSwipeEndAction = issueSwipeEndAction,
                        onIssueClicked = onIssueClicked,
                        onDownloadIssue = onDownloadIssue,
                        downloadProgressProvider = downloadProgressProvider,
                        onIssueSelected = onIssueSelected,
                        onIssueSwipe = onIssueSwipe,
                    )
                }
            }
        }
    }
}

@Composable
fun SeriesScreenLargeImpl(
    state: SeriesViewModel.State.Success,
    preferredIssueColumns: Int?,
    snackbarHostState: SnackbarHostState,
    issueSwipeStartAction: LibraryPreferences.IssueSwipeAction,
    issueSwipeEndAction: LibraryPreferences.IssueSwipeAction,
    navigateUp: () -> Unit,
    onIssueClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    downloadProgressProvider: (issueId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onOpenInBrowser: (() -> Unit)?,
    onCopyLink: (() -> Unit)?,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For the full cover
    coverState: SeriesCoverState,
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,
    onRatingClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Issue>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Issue>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Issue) -> Unit,
    onMultiDeleteClicked: (List<Issue>) -> Unit,

    // For swipe actions
    onIssueSwipe: (IssueList.Item, LibraryPreferences.IssueSwipeAction) -> Unit,

    // Issue selection
    onIssueSelected: (IssueList.Item, Boolean, Boolean) -> Unit,
    onAllIssueSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    val (issues, listItem, isAnySelected) = remember(state) {
        Triple(
            first = state.processedIssues,
            second = state.issueListItems,
            third = state.isAnySelected,
        )
    }

    val insetPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues()
    var topBarHeight by remember { mutableIntStateOf(0) }

    val issueListState = rememberLazyListState()
    var fittingIssueColumns by remember { mutableIntStateOf(DEFAULT_ISSUE_COLUMNS) }
    val issueColumns = preferredIssueColumns ?: fittingIssueColumns
    val issueRows = remember(state.issueListItems, issueColumns) {
        state.issueListItems.toIssueGridRows(issueColumns)
    }

    BackHandler(enabled = isAnySelected) {
        onAllIssueSelected(false)
    }

    Scaffold(
        topBar = {
            SeriesToolbar(
                modifier = Modifier.onSizeChanged { topBarHeight = it.height },
                title = state.series.title,
                hasFilters = state.filterActive,
                navigateUp = navigateUp,
                onClickFilter = onFilterButtonClicked,
                onClickShare = onShareClicked,
                onClickDownload = onDownloadActionClicked,
                onClickRefresh = onRefresh,
                onClickEditCategory = onEditCategoryClicked,
                onClickMigrate = onMigrateClicked,
                onCancelActionMode = { onAllIssueSelected(false) },
                actionModeCounter = state.selectedIssues.size,
                onSelectAll = { onAllIssueSelected(true) },
                onInvertSelection = { onInvertSelection() },
                titleAlphaProvider = { 1f },
                backgroundAlphaProvider = { 1f },
            )
        },
        bottomBar = {
            // Aligned by its own modifier: a wrapper would always be laid out, and the scaffold then drops the
            // navigation bar inset under the FAB
            SharedSeriesBottomActionMenu(
                selected = state.selectedIssues,
                onMultiBookmarkClicked = onMultiBookmarkClicked,
                onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
                onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
                onDownloadIssue = onDownloadIssue,
                onMultiDeleteClicked = onMultiDeleteClicked,
                fillFraction = 0.5f,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.End),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            val isFABVisible = state.hasUnreadIssues && !isAnySelected
            SmallExtendedFloatingActionButton(
                text = {
                    Text(
                        text = stringResource(
                            if (state.hasStarted) MR.strings.action_resume else MR.strings.action_start,
                        ),
                    )
                },
                icon = { Icon(imageVector = MaterialSymbols.RoundedFilled.PlayArrow, contentDescription = null) },
                onClick = onContinueReading,
                expanded = issueListState.shouldExpandFAB(),
                modifier = Modifier.animateFloatingActionButton(
                    visible = isFABVisible,
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
    ) { contentPadding ->
        PullRefresh(
            refreshing = state.isRefreshingData,
            onRefresh = onRefresh,
            enabled = !isAnySelected,
            indicatorPadding = PaddingValues(
                start = insetPadding.calculateStartPadding(layoutDirection),
                top = with(density) { topBarHeight.toDp() },
                end = insetPadding.calculateEndPadding(layoutDirection),
            ),
        ) {
            TwoPanelBox(
                modifier = Modifier.padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                ),
                startContent = {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    ) {
                        SeriesInfoBox(
                            isTabletUi = true,
                            appBarPadding = contentPadding.calculateTopPadding(),
                            series = state.series,
                            source = remember { state.source },
                            sourceName = state.sourceName,
                            isStubSource = remember { state.source is StubSource },
                            issueCount = state.issues.size,
                            unreadCount = state.unreadCount,
                            averageRating = state.averageRating,
                            onRatingClick = onRatingClicked,
                            coverState = coverState,
                            onCoverClick = onCoverClicked,
                            doSearch = onSearch,
                        )
                        SeriesActionRow(
                            favorite = state.series.favorite,
                            onAddToLibraryClicked = onAddToLibraryClicked,
                            onOpenInBrowser = onOpenInBrowser,
                            onCopyLink = onCopyLink,
                            onEditCategory = onEditCategoryClicked,
                            onEditNotes = onEditNotesClicked,
                        )
                        ExpandableSeriesDescription(
                            description = state.series.description,
                            creators = state.series.creators,
                            characters = state.series.characters,
                            teams = state.series.teams,
                            tagsProvider = { state.series.genre },
                            notes = state.series.notes,
                            onNameSearch = { onSearch(it, true) },
                            onTagSearch = onTagSearch,
                            onCopyTagToClipboard = onCopyTagToClipboard,
                            onEditNotes = onEditNotesClicked,
                        )
                    }
                },
                endContent = {
                    VerticalFastScroller(
                        listState = issueListState,
                        topContentPadding = contentPadding.calculateTopPadding(),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxHeight()
                                .onSizeChanged {
                                    fittingIssueColumns = issueGridColumns(with(density) { it.width.toDp() })
                                },
                            state = issueListState,
                            contentPadding = PaddingValues(
                                top = contentPadding.calculateTopPadding(),
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                        ) {
                            item(
                                key = SeriesScreenItem.ISSUE_HEADER,
                                contentType = SeriesScreenItem.ISSUE_HEADER,
                            ) {
                                IssueHeader(
                                    enabled = !isAnySelected,
                                    issueCount = issues.size,
                                    publishedCount = state.publishedCount,
                                    missingIssueCount = state.missingIssueCount,
                                    onClick = onFilterButtonClicked,
                                )
                            }

                            sharedIssueItems(
                                series = state.series,
                                issues = listItem,
                                rows = issueRows,
                                columns = issueColumns,
                                isAnyIssueSelected = state.selectedIssues.isNotEmpty(),
                                issueSwipeStartAction = issueSwipeStartAction,
                                issueSwipeEndAction = issueSwipeEndAction,
                                onIssueClicked = onIssueClicked,
                                onDownloadIssue = onDownloadIssue,
                                downloadProgressProvider = downloadProgressProvider,
                                onIssueSelected = onIssueSelected,
                                onIssueSwipe = onIssueSwipe,
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun SharedSeriesBottomActionMenu(
    selected: List<IssueList.Item>,
    onMultiBookmarkClicked: (List<Issue>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Issue>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    onMultiDeleteClicked: (List<Issue>) -> Unit,
    fillFraction: Float,
    modifier: Modifier = Modifier,
) {
    SeriesBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = modifier.fillMaxWidth(fillFraction),
        onBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.issue }, true)
        }.takeIf { selected.fastAny { !it.issue.bookmark } },
        onRemoveBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.issue }, false)
        }.takeIf { selected.fastAll { it.issue.bookmark } },
        onMarkAsReadClicked = {
            onMultiMarkAsReadClicked(selected.fastMap { it.issue }, true)
        }.takeIf { selected.fastAny { !it.issue.read } },
        onMarkAsUnreadClicked = {
            onMultiMarkAsReadClicked(selected.fastMap { it.issue }, false)
        }.takeIf { selected.fastAny { it.issue.read || it.issue.lastPageRead > 0 } },
        onMarkPreviousAsReadClicked = {
            onMarkPreviousAsReadClicked(selected[0].issue)
        }.takeIf { selected.size == 1 },
        onDownloadClicked = {
            onDownloadIssue!!(selected.toList(), IssueDownloadAction.START)
        }.takeIf {
            onDownloadIssue != null && selected.fastAny { it.downloadState != Download.State.DOWNLOADED }
        },
        onDeleteClicked = {
            onMultiDeleteClicked(selected.fastMap { it.issue })
        }.takeIf {
            selected.fastAny { it.downloadState == Download.State.DOWNLOADED }
        },
    )
}

private fun LazyListScope.sharedIssueItems(
    series: Series,
    issues: List<IssueList>,
    rows: List<List<IssueList>>,
    columns: Int,
    isAnyIssueSelected: Boolean,
    issueSwipeStartAction: LibraryPreferences.IssueSwipeAction,
    issueSwipeEndAction: LibraryPreferences.IssueSwipeAction,
    onIssueClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    downloadProgressProvider: (issueId: Long) -> Int,
    onIssueSelected: (IssueList.Item, Boolean, Boolean) -> Unit,
    onIssueSwipe: (IssueList.Item, LibraryPreferences.IssueSwipeAction) -> Unit,
) {
    if (series.issueDisplayMode != LibraryDisplayMode.List) {
        issueGridItems(
            series = series,
            rows = rows,
            columns = columns,
            isAnyIssueSelected = isAnyIssueSelected,
            onIssueClicked = onIssueClicked,
            onDownloadIssue = onDownloadIssue,
            downloadProgressProvider = downloadProgressProvider,
            onIssueSelected = onIssueSelected,
        )
        return
    }

    itemsIndexed(
        items = issues,
        key = { _, item -> item.key },
        contentType = { _, _ -> SeriesScreenItem.ISSUE },
    ) { index, item ->
        val haptic = LocalHapticFeedback.current

        when (item) {
            is IssueList.MissingCount -> {
                MissingIssueCountListItem(count = item.count)
            }
            is IssueList.Item -> {
                SeriesIssueListItem(
                    cover = {
                        IssueCover(
                            series = series,
                            issue = item.issue,
                            modifier = Modifier.height(60.dp),
                        )
                    },
                    title = issueTitle(series, item.issue),
                    date = issueDate(item.issue),
                    readProgress = issueReadProgress(item.issue),
                    scanlator = item.issue.scanlator.takeIf { !it.isNullOrBlank() },
                    read = item.issue.read,
                    bookmark = item.issue.bookmark,
                    selected = item.selected,
                    downloadIndicatorEnabled = !isAnyIssueSelected && !series.isLocal(),
                    downloadStateProvider = { item.downloadState },
                    downloadProgressProvider = { downloadProgressProvider(item.id) },
                    issueSwipeStartAction = issueSwipeStartAction,
                    issueSwipeEndAction = issueSwipeEndAction,
                    onLongClick = {
                        onIssueSelected(item, !item.selected, true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onClick = {
                        onIssueItemClick(
                            issueItem = item,
                            isAnyIssueSelected = isAnyIssueSelected,
                            onToggleSelection = { onIssueSelected(item, !item.selected, false) },
                            onIssueClicked = onIssueClicked,
                        )
                    },
                    onDownloadClick = if (onDownloadIssue != null) {
                        { onDownloadIssue(listOf(item), it) }
                    } else {
                        null
                    },
                    onIssueSwipe = {
                        onIssueSwipe(item, it)
                    },
                    modifier = Modifier.groupedRow(
                        isFirst = issues.getOrNull(index - 1) !is IssueList.Item,
                        isLast = issues.getOrNull(index + 1) !is IssueList.Item,
                    ),
                )
            }
        }
    }
}

private fun LazyListScope.issueGridItems(
    series: Series,
    rows: List<List<IssueList>>,
    columns: Int,
    isAnyIssueSelected: Boolean,
    onIssueClicked: (Issue) -> Unit,
    onDownloadIssue: ((List<IssueList.Item>, IssueDownloadAction) -> Unit)?,
    downloadProgressProvider: (issueId: Long) -> Int,
    onIssueSelected: (IssueList.Item, Boolean, Boolean) -> Unit,
) {
    items(
        items = rows,
        key = { row -> row.first().key },
        contentType = { row -> row.first()::class },
    ) { row ->
        val haptic = LocalHapticFeedback.current

        val missing = row.first() as? IssueList.MissingCount
        if (missing != null) {
            MissingIssueCountListItem(count = missing.count)
            return@items
        }

        IssueGridRow(items = row.filterIsInstance<IssueList.Item>(), columns = columns) { item ->
            IssueGridItem(
                displayMode = series.issueDisplayMode,
                cover = { modifier ->
                    IssueCover(
                        series = series,
                        issue = item.issue,
                        modifier = modifier,
                        shape = CommonSeriesItemDefaults.CoverShape,
                    )
                },
                title = issueTitle(series, item.issue),
                readProgress = issueReadProgress(item.issue),
                read = item.issue.read,
                bookmark = item.issue.bookmark,
                selected = item.selected,
                downloadIndicatorEnabled = !isAnyIssueSelected,
                downloadStateProvider = { item.downloadState },
                downloadProgressProvider = { downloadProgressProvider(item.id) },
                onLongClick = {
                    onIssueSelected(item, !item.selected, true)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onClick = {
                    onIssueItemClick(
                        issueItem = item,
                        isAnyIssueSelected = isAnyIssueSelected,
                        onToggleSelection = { onIssueSelected(item, !item.selected, false) },
                        onIssueClicked = onIssueClicked,
                    )
                },
                onDownloadClick = if (onDownloadIssue != null && !series.isLocal()) {
                    { onDownloadIssue(listOf(item), it) }
                } else {
                    null
                },
            )
        }
    }
}

private val IssueList.key: String
    get() = when (this) {
        is IssueList.MissingCount -> "missing-count-$id"
        is IssueList.Item -> "issue-$id"
    }

@Composable
internal fun issueTitle(series: Series, issue: Issue): String {
    val showNumber = series.displayMode == Series.ISSUE_DISPLAY_NUMBER && issue.format == IssueFormat.ISSUE
    return if (showNumber) {
        stringResource(MR.strings.display_mode_issue, formatIssueNumber(issue))
    } else {
        issue.name
    }
}

@Composable
private fun issueDate(issue: Issue): String =
    issue.releaseDate?.let { releaseDateText(it) } ?: relativeDateText(issue.dateUpload)

@Composable
private fun issueReadProgress(issue: Issue): String? {
    return issue.lastPageRead
        .takeIf { !issue.read && it > 0 }
        ?.let { stringResource(MR.strings.issue_progress, it + 1) }
}

// Until the list is measured
private const val DEFAULT_ISSUE_COLUMNS = 3

private fun onIssueItemClick(
    issueItem: IssueList.Item,
    isAnyIssueSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    onIssueClicked: (Issue) -> Unit,
) {
    when {
        issueItem.selected -> onToggleSelection(false)
        isAnyIssueSelected -> onToggleSelection(true)
        else -> onIssueClicked(issueItem.issue)
    }
}
