package com.allanabiud.himon.ui.reader

import android.app.assist.AssistContent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.allanabiud.himon.R
import com.allanabiud.himon.core.common.Constants
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.metroGraph
import com.allanabiud.himon.data.notification.NotificationReceiver
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.data.panel.PanelModels
import com.allanabiud.himon.data.source.isOnline
import com.allanabiud.himon.di.AppGraph
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.reader.DisplayRefreshHost
import com.allanabiud.himon.presentation.reader.ReaderContentOverlay
import com.allanabiud.himon.presentation.reader.ReaderNavigationOverlay
import com.allanabiud.himon.presentation.reader.ReaderNavigationOverlayState
import com.allanabiud.himon.presentation.reader.ReaderPageActionsDialog
import com.allanabiud.himon.presentation.reader.ReaderPageFrame
import com.allanabiud.himon.presentation.reader.ReaderPageIndicator
import com.allanabiud.himon.presentation.reader.appbars.ReaderAppBars
import com.allanabiud.himon.presentation.reader.appbars.ReaderBottomBar
import com.allanabiud.himon.presentation.reader.appbars.ReaderTopBar
import com.allanabiud.himon.presentation.reader.components.IssueNavigator
import com.allanabiud.himon.presentation.reader.components.IssueNavigatorType
import com.allanabiud.himon.presentation.reader.components.ReaderFilmstrip
import com.allanabiud.himon.presentation.reader.settings.ReaderOptionsCard
import com.allanabiud.himon.presentation.reader.settings.ReaderOptionsTab
import com.allanabiud.himon.ui.base.activity.BaseActivity
import com.allanabiud.himon.ui.main.MainActivity
import com.allanabiud.himon.ui.reader.ReaderViewModel.SetAsCoverResult.AddToLibraryFirst
import com.allanabiud.himon.ui.reader.ReaderViewModel.SetAsCoverResult.Error
import com.allanabiud.himon.ui.reader.ReaderViewModel.SetAsCoverResult.Success
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues
import com.allanabiud.himon.ui.reader.setting.ReaderMode
import com.allanabiud.himon.ui.reader.setting.ReaderOrientation
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.setting.ReaderSettingsViewModel
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import com.allanabiud.himon.ui.reader.viewer.LocalPageColorFilter
import com.allanabiud.himon.ui.reader.viewer.Viewer
import com.allanabiud.himon.ui.reader.viewer.ViewerNavigation.Action
import com.allanabiud.himon.ui.reader.viewer.ViewerNavigation.NavigationRegion
import com.allanabiud.himon.util.system.openInBrowser
import com.allanabiud.himon.util.system.readerBackgroundColor
import com.allanabiud.himon.util.system.toShareIntent
import com.allanabiud.himon.util.system.toast
import com.allanabiud.himon.util.view.setComposeContent
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import logcat.LogPriority

/** How long a page takes to turn at most. */
private const val PAGE_TURN_MILLIS = 400L

class ReaderActivity : BaseActivity() {

    private val graph: AppGraph by lazy { metroGraph() }

    companion object {
        fun newIntent(context: Context, seriesId: Long?, issueId: Long?): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                putExtra("series", seriesId)
                putExtra("issue", issueId)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }

        /**
         * To read the comic file at [uri] without saving anything about it. The caller must have access to it.
         */
        fun newFileIntent(context: Context, uri: Uri): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                data = uri
                putExtra("file", uri.toString())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    @Inject private lateinit var readerPreferences: ReaderPreferences

    @Inject private lateinit var preferences: BasePreferences

    @Inject lateinit var panelModels: PanelModels

    val viewModel by viewModels<ReaderViewModel> { graph.viewModelFactory }
    val settingsViewModel by viewModels<ReaderSettingsViewModel> {
        viewModelFactory { initializer { ReaderSettingsViewModel(viewModel, readerPreferences, panelModels) } }
    }
    private var assistUrl: String? = null

    private var keepMenuJob: Job? = null
    private var readingModeToast: Toast? = null
    private val displayRefreshHost by lazy { DisplayRefreshHost(readerPreferences) }
    private val navigationOverlayState = ReaderNavigationOverlayState()

    private val windowInsetsController by lazy { WindowInsetsControllerCompat(window, window.decorView) }

    private var isLoadingViewer by mutableStateOf(false)

    /**
     * Viewer used to display the pages (pager, webtoon, ...).
     */
    private val viewerFlow = MutableStateFlow<Viewer?>(null)
    private val viewer: Viewer? inline get() = viewerFlow.value

    var isScrollingThroughPages = false
        private set

    /**
     * Called when the activity is created. Initializes the presenter and configuration.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        graph.inject(this)
        registerSecureActivity(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                R.anim.shared_axis_x_push_enter,
                R.anim.shared_axis_x_push_exit,
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.shared_axis_x_push_enter, R.anim.shared_axis_x_push_exit)
        }

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        super.onCreate(savedInstanceState)

        setComposeContent {
            val state by viewModel.state.collectAsState()
            val general by settingsViewModel.general.collectAsState()
            val showPageNumber by readerPreferences.showPageNumber.collectAsState()
            val flashOnPageChange by readerPreferences.flashOnPageChange.collectAsState()
            val colorOverlayEnabled by readerPreferences.colorFilter.collectAsState()
            val colorOverlay by readerPreferences.colorFilterValue.collectAsState()
            val colorOverlayMode by readerPreferences.colorFilterMode.collectAsState()
            val brightness by settingsViewModel.brightness.collectAsState()
            val navigation = settingsViewModel.navigation.collectAsState().value

            val backgroundColor = remember(general.theme) { Color(baseContext.readerBackgroundColor(general.theme)) }
            val colorOverlayBlendMode = remember(colorOverlayMode) {
                ReaderPreferences.ColorFilterMode.getOrNull(colorOverlayMode)?.second
            }

            LaunchedEffect(brightness) { setWindowBrightness(brightness) }

            val forceNavigationOverlay = remember { settingsViewModel.takeNavigationOverlayForNewUser() }
            LaunchedEffect(navigation) {
                if (navigation == null) return@LaunchedEffect
                val showOnStart = forceNavigationOverlay || settingsViewModel.general.value.navigationOverlayOnStart
                navigationOverlayState.setNavigation(navigation, showOnStart)
            }

            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .onPreviewKeyEvent(::onKeyEvent)
                    .focusRequester(focusRequester)
                    .focusable()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            navigationOverlayState.hide()
                        }
                    }
                    .then(if (general.keepScreenOn) Modifier.keepScreenOn() else Modifier),
            ) {
                val showFilmstrip by readerPreferences.showFilmstrip.collectAsState()
                var freeArea by remember { mutableStateOf(Rect.Zero) }
                ReaderViewer(
                    freeArea = freeArea.takeIf { state.menuVisible && (state.optionsVisible || showFilmstrip) },
                )

                if (isLoadingViewer) {
                    LoadingScreen()
                    // The bars stay while another viewer takes over
                    if (state.viewerIssues != null) AppBars(state = state, onFreeAreaChange = { freeArea = it })
                    return@Box
                }

                ReaderContentOverlay(
                    brightness = brightness,
                    color = colorOverlay.takeIf { colorOverlayEnabled },
                    colorBlendMode = colorOverlayBlendMode,
                )

                if (!state.menuVisible && showPageNumber) {
                    ReaderPageIndicator(
                        currentPage = state.currentPage,
                        totalPages = state.totalPages,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding(),
                    )
                }

                if (flashOnPageChange) {
                    DisplayRefreshHost(hostState = displayRefreshHost)
                }

                ReaderNavigationOverlay(state = navigationOverlayState)

                AppBars(state = state, onFreeAreaChange = { freeArea = it })
            }

            if (state.isLoadingAdjacentIssue) {
                AlertDialog(
                    onDismissRequest = {},
                    confirmButton = {},
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator()
                            Text(stringResource(MR.strings.loading))
                        }
                    },
                )
            }

            val onDismissRequest = viewModel::closeDialog
            when (state.dialog) {
                is ReaderViewModel.Dialog.PageActions -> {
                    ReaderPageActionsDialog(
                        onDismissRequest = onDismissRequest,
                        onSetAsCover = viewModel::setAsCover.takeUnless { viewModel.isOpenedFile },
                        onShare = viewModel::shareImage,
                        onSave = viewModel::saveImage,
                    )
                }
                null -> {}
            }
        }

        if (!viewModel.hasValidArgs) {
            finish()
            return
        }

        NotificationReceiver.dismissNotification(
            this,
            viewModel.seriesId.hashCode(),
            Notifications.ID_NEW_ISSUES,
        )

        setMenuVisibility(viewModel.state.value.menuVisible)

        // Finish when incognito mode is disabled
        preferences.incognitoMode.changes()
            .drop(1)
            .onEach { if (!it) finish() }
            .launchIn(lifecycleScope)

        viewModel.state
            .map { it.initError }
            .distinctUntilChanged()
            .filterNotNull()
            .onEach(::setInitialIssueError)
            .launchIn(lifecycleScope)

        viewModel.state
            .map { it.series }
            .distinctUntilChanged()
            .filterNotNull()
            .onEach { updateViewer() }
            .launchIn(lifecycleScope)

        viewModel.state
            .map { it.viewerIssues }
            .distinctUntilChanged()
            .filterNotNull()
            .onEach(::setIssues)
            .launchIn(lifecycleScope)

        viewModel.eventFlow
            .onEach { event ->
                when (event) {
                    ReaderViewModel.Event.ReloadViewerIssues -> {
                        viewModel.state.value.viewerIssues?.let(::setIssues)
                    }
                    ReaderViewModel.Event.PageChanged -> {
                        displayRefreshHost.flash()
                    }
                    is ReaderViewModel.Event.SetOrientation -> {
                        setOrientation(event.orientation)
                    }
                    is ReaderViewModel.Event.SavedImage -> {
                        onSaveImageResult(event.result)
                    }
                    is ReaderViewModel.Event.ShareImage -> {
                        onShareImageResult(event.uri, event.page)
                    }
                    is ReaderViewModel.Event.CopyImage -> {
                        onCopyImageResult(event.uri)
                    }
                    is ReaderViewModel.Event.SetCoverResult -> {
                        onSetAsCoverResult(event.result)
                    }
                }
            }
            .launchIn(lifecycleScope)
    }

    /**
     * Called when something else is opened while the reader is. It starts over, as it's made for what it was opened with.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        finish()
        startActivity(intent)
    }

    /**
     * Called when the activity is destroyed. Cleans up the viewer and any view.
     */
    override fun onDestroy() {
        super.onDestroy()
        viewer?.destroy()
        readingModeToast?.cancel()
    }

    override fun onPause() {
        viewModel.saveHistory()
        super.onPause()
    }

    /**
     * Set menu visibility again on activity resume to apply immersive mode again if needed.
     * Helps with rotations.
     */
    override fun onResume() {
        super.onResume()
        viewModel.restartReadTimer()
        setMenuVisibility(viewModel.state.value.menuVisible)
    }

    /**
     * Called when the window focus changes. It sets the menu visibility to the last known state
     * to apply immersive mode again if needed.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            setMenuVisibility(viewModel.state.value.menuVisible)
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        assistUrl?.let { outContent.webUri = it.toUri() }
    }

    /**
     * Called when the user clicks the back key or the button on the toolbar. The call is
     * delegated to the presenter.
     */
    override fun finish() {
        viewModel.onActivityFinish()
        super.finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_CLOSE,
                R.anim.shared_axis_x_pop_enter,
                R.anim.shared_axis_x_pop_exit,
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.shared_axis_x_pop_enter, R.anim.shared_axis_x_pop_exit)
        }
    }

    @Composable
    private fun ReaderViewer(freeArea: Rect?) {
        val viewer by viewerFlow.collectAsState()
        val general by settingsViewModel.general.collectAsState()
        val insets = when {
            !general.fullscreen -> WindowInsets.systemBars
            !general.drawUnderCutout -> WindowInsets.displayCutout
            else -> WindowInsets(0)
        }
        val colorFilter = remember(general.grayscale, general.invertedColors) {
            viewerColorFilter(general.grayscale, general.invertedColors)
        }

        // Each viewer filters its page images alone: transition, loading and error pages keep their colours.
        CompositionLocalProvider(LocalPageColorFilter provides colorFilter) {
            key(viewer) {
                viewer?.let { viewer ->
                    ReaderPageFrame(
                        freeArea = freeArea.takeIf { viewer.shownArea != null },
                        shownArea = { viewer.shownArea ?: Rect(Offset.Zero, Size(1f, 1f)) },
                        onTap = ::onViewerTap,
                        onSwipe = ::onFramedPageSwipe,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(insets),
                    ) {
                        viewer.Content(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    /**
     * Handles a key [event] before anything else in the reader. Movement happens on key up.
     */
    private fun onKeyEvent(event: KeyEvent): Boolean {
        val viewer = viewer ?: return false
        val navigation = settingsViewModel.navigation.value ?: return false
        val isUp = event.type == KeyEventType.KeyUp
        val action = when (event.key) {
            Key.VolumeDown, Key.VolumeUp -> {
                val general = settingsViewModel.general.value
                if (!general.volumeKeysEnabled || viewModel.state.value.menuVisible) return false
                if ((event.key == Key.VolumeDown) != general.volumeKeysInverted) Action.FORWARD else Action.BACKWARD
            }
            Key.DirectionRight -> if (event.isCtrlPressed) {
                Action.FORWARD
            } else {
                navigation.actionOf(
                    NavigationRegion.RIGHT,
                )
            }
            Key.DirectionLeft -> if (event.isCtrlPressed) {
                Action.BACKWARD
            } else {
                navigation.actionOf(
                    NavigationRegion.LEFT,
                )
            }
            Key.DirectionDown, Key.PageDown -> Action.FORWARD
            Key.DirectionUp, Key.PageUp -> Action.BACKWARD
            Key.Menu -> Action.MENU
            Key.N -> {
                if (isUp) loadNextIssue()
                return true
            }
            Key.P -> {
                if (isUp) loadPreviousIssue()
                return true
            }
            else -> return false
        }
        if (isUp) {
            when (action) {
                Action.MENU -> toggleMenu()
                Action.FORWARD -> viewer.moveForward()
                Action.BACKWARD -> viewer.moveBackward()
            }
        }
        return true
    }

    /**
     * Called from the viewer when it's tapped at [pos], given as a fraction of its size.
     */
    fun onViewerTap(pos: Offset) {
        if (viewModel.state.value.optionsVisible) {
            viewModel.showOptions(false)
            return
        }
        val action = settingsViewModel.navigation.value?.getAction(pos) ?: Action.MENU
        when (action) {
            Action.MENU -> toggleMenu()
            Action.FORWARD -> viewer?.moveForward()
            Action.BACKWARD -> viewer?.moveBackward()
        }
    }

    /**
     * Turns the page swiped by [distance] while menus make it smaller.
     */
    private fun onFramedPageSwipe(distance: Offset) {
        val navigation = settingsViewModel.navigation.value ?: return
        val action = if (settingsViewModel.readingMode.value.direction == ReadingMode.Direction.Vertical) {
            if (distance.y < 0) Action.FORWARD else Action.BACKWARD
        } else {
            navigation.actionOf(if (distance.x < 0) NavigationRegion.RIGHT else NavigationRegion.LEFT)
        }
        keepingMenu { if (action == Action.FORWARD) viewer?.moveForward() else viewer?.moveBackward() }
    }

    /**
     * Runs [action] without the pages it turns hiding the menu.
     */
    private fun keepingMenu(action: () -> Unit) {
        isScrollingThroughPages = true
        action()
        keepMenuJob?.cancel()
        keepMenuJob = lifecycleScope.launch {
            delay(PAGE_TURN_MILLIS)
            isScrollingThroughPages = false
        }
    }

    @Composable
    private fun AppBars(state: ReaderViewModel.State, onFreeAreaChange: (Rect) -> Unit) {
        val hasUrl = state.source?.isOnline() == true
        val readingMode by settingsViewModel.readingMode.collectAsState()
        val readerMode by settingsViewModel.readerMode.collectAsState()
        val readerModes by settingsViewModel.readerModes.collectAsState()
        val pagedReadingMode by settingsViewModel.pagedReadingMode.collectAsState()
        val showFilmstrip by readerPreferences.showFilmstrip.collectAsState()
        val sliderPreference = remember(readingMode) { readerPreferences.pageSliderPosition(readingMode) }
        val sliderPosition by sliderPreference.collectAsState()
        val verticalNavigatorHeight by readerPreferences.verticalNavigatorHeight.collectAsState()
        val optionsPagerState = rememberPagerState { ReaderOptionsTab.entries.size }

        BackHandler(enabled = state.menuVisible && state.optionsVisible) { viewModel.showOptions(false) }

        val navigatorType = when (sliderPosition) {
            ReaderPreferences.PageSliderPosition.LEFT -> IssueNavigatorType.VERTICAL_LEFT
            ReaderPreferences.PageSliderPosition.RIGHT -> IssueNavigatorType.VERTICAL_RIGHT
            ReaderPreferences.PageSliderPosition.BOTTOM -> if (readingMode == ReadingMode.RIGHT_TO_LEFT) {
                IssueNavigatorType.HORIZONTAL_RTL
            } else {
                IssueNavigatorType.HORIZONTAL_LTR
            }
        }

        ReaderAppBars(
            visible = state.menuVisible,
            areOptionsShown = state.optionsVisible,
            navigatorType = navigatorType,
            onFreeAreaChange = onFreeAreaChange,
            topBar = {
                ReaderTopBar(
                    seriesTitle = state.series?.title,
                    issueTitle = state.currentIssue?.issue?.name.takeUnless { viewModel.isOpenedFile },
                    navigateUp = ::finish,
                    onClickTitle = ::openSeriesScreen.takeUnless { viewModel.isOpenedFile },
                    bookmarked = state.bookmarked,
                    onToggleBookmarked = viewModel::toggleIssueBookmark.takeUnless { viewModel.isOpenedFile },
                    onOpenPageActions = ::openPageActions,
                    onOpenInBrowser = ::openIssueInBrowser.takeIf { hasUrl },
                    onShare = ::shareIssue.takeIf { hasUrl },
                )
            },
            navigator = { modifier ->
                IssueNavigator(
                    type = navigatorType,
                    onNextIssue = ::loadNextIssue,
                    enabledNext = state.viewerIssues?.nextIssue != null,
                    onPreviousIssue = ::loadPreviousIssue,
                    enabledPrevious = state.viewerIssues?.prevIssue != null,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    onPageIndexChange = {
                        isScrollingThroughPages = true
                        moveToPageIndex(it)
                    },
                    onPageIndexChangeFinished = { isScrollingThroughPages = false },
                    modifier = if (navigatorType.isHorizontal()) {
                        modifier
                    } else {
                        modifier.fillMaxHeight(verticalNavigatorHeight / 100f)
                    },
                )
            },
            filmstrip = {
                val pages = state.currentIssue?.pages
                if (showFilmstrip && !pages.isNullOrEmpty()) {
                    // Another issue starts at its own page
                    key(state.currentIssue) {
                        ReaderFilmstrip(
                            pages = pages,
                            currentPage = state.currentPage,
                            isReversed = readingMode == ReadingMode.RIGHT_TO_LEFT,
                            onClickPage = { keepingMenu { moveToPageIndex(it) } },
                        )
                    }
                }
            },
            options = { modifier ->
                ReaderOptionsCard(
                    viewModel = settingsViewModel,
                    pagerState = optionsPagerState,
                    modifier = modifier,
                )
            },
            bottomBar = { modifier ->
                ReaderBottomBar(
                    modes = readerModes,
                    selectedMode = readerMode,
                    pagedReadingMode = pagedReadingMode,
                    onSelectMode = settingsViewModel::setReaderMode,
                    isFilmstripShown = showFilmstrip && !state.optionsVisible,
                    onToggleFilmstrip = {
                        readerPreferences.showFilmstrip.set(!showFilmstrip || state.optionsVisible)
                        viewModel.showOptions(false)
                    },
                    areOptionsShown = state.optionsVisible,
                    onToggleOptions = { viewModel.showOptions(!state.optionsVisible) },
                    modifier = modifier,
                )
            },
        )
    }

    private fun openPageActions() {
        val state = viewModel.state.value
        state.currentIssue?.pages?.getOrNull(state.currentPage - 1)?.let(viewModel::openPageDialog)
    }

    /**
     * Sets the visibility of the menu according to [visible].
     */
    private fun setMenuVisibility(visible: Boolean) {
        viewModel.showMenus(visible)
        if (visible) {
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        } else if (readerPreferences.fullscreen.get()) {
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /**
     * Called from the presenter when a series is ready. Used to instantiate the appropriate viewer.
     */
    private fun updateViewer() {
        val prevViewer = viewer
        val readingMode = viewModel.getSeriesReadingMode()
        settingsViewModel.setViewerReadingMode(ReadingMode.fromPreference(readingMode))
        val newViewer = ReadingMode.toViewer(readingMode, this)

        setOrientation(viewModel.getSeriesOrientation())

        // Destroy previous viewer if there was one
        prevViewer?.destroy()
        viewerFlow.value = newViewer

        // The bars show it too
        if (readerPreferences.showReadingMode.get() && !viewModel.state.value.menuVisible) {
            showReadingModeToast(viewModel.getSeriesReadingMode())
        }

        isLoadingViewer = true
    }

    private fun openSeriesScreen() {
        viewModel.series?.id?.let { id ->
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    action = Constants.SHORTCUT_SERIES
                    putExtra(Constants.SERIES_EXTRA, id)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
            )
        }
    }

    private fun openIssueInBrowser() {
        assistUrl?.let {
            openInBrowser(it.toUri(), forceDefaultBrowser = false)
        }
    }

    private fun shareIssue() {
        assistUrl?.let {
            val intent = it.toUri().toShareIntent(this, type = "text/plain")
            startActivity(intent)
        }
    }

    private fun showReadingModeToast(mode: Int) {
        try {
            readingModeToast?.cancel()
            readingModeToast = toast(ReadingMode.fromPreference(mode).stringRes)
        } catch (_: ArrayIndexOutOfBoundsException) {
            logcat(LogPriority.ERROR) { "Unknown reading mode: $mode" }
        }
    }

    /**
     * Called from the presenter whenever a new [viewerIssues] have been set. It delegates the
     * method to the current viewer, but also set the subtitle on the toolbar, and
     * hides or disables the reader prev/next buttons if there's a prev or next issue
     */
    private fun setIssues(viewerIssues: ViewerIssues) {
        isLoadingViewer = false
        viewer?.setIssues(viewerIssues)

        lifecycleScope.launch(Dispatchers.IO) {
            viewModel.getIssueUrl()?.let { url ->
                assistUrl = url
            }
        }
    }

    /**
     * Called from the presenter if the initial load couldn't load the pages of the issue. In
     * this case the activity is closed and a toast is shown to the user.
     */
    private fun setInitialIssueError(error: Throwable) {
        logcat(LogPriority.ERROR, error)
        finish()
        toast(error.message)
    }

    /**
     * Moves the viewer to the given page [index]. It does nothing if the viewer is null or the
     * page is not found.
     */
    private fun moveToPageIndex(index: Int) {
        val viewer = this.viewer ?: return
        val currentIssue = viewModel.state.value.currentIssue ?: return
        val page = currentIssue.pages?.getOrNull(index) ?: return
        viewer.moveToPage(page)
    }

    /**
     * Tells the presenter to load the next issue and mark it as active. The progress dialog
     * should be automatically shown.
     */
    private fun loadNextIssue() {
        lifecycleScope.launch {
            viewModel.loadNextIssue()
            moveToPageIndex(0)
        }
    }

    /**
     * Tells the presenter to load the previous issue and mark it as active. The progress dialog
     * should be automatically shown.
     */
    private fun loadPreviousIssue() {
        lifecycleScope.launch {
            viewModel.loadPreviousIssue()
            moveToPageIndex(0)
        }
    }

    /**
     * Called from the viewer whenever a [page] is marked as active. It updates the values of the
     * bottom menu and delegates the change to the presenter.
     */
    fun onPageSelected(page: ReaderPage) {
        viewModel.onPageSelected(page)
    }

    /**
     * Called from the viewer whenever a [page] is long clicked. A bottom sheet with a list of
     * actions to perform is shown.
     */
    fun onPageLongTap(page: ReaderPage) {
        viewModel.openPageDialog(page)
    }

    /**
     * Called from the viewer when the given [issue] should be preloaded. It should be called when
     * the viewer is reaching the beginning or end of an issue or the transition page is active.
     */
    fun requestPreloadIssue(issue: ReaderIssue) {
        lifecycleScope.launch(Dispatchers.IO) { viewModel.preload(issue) }
    }

    /**
     * Called from the viewer to toggle the visibility of the menu. It's implemented on the
     * viewer because each one implements its own touch and key events.
     */
    fun toggleMenu() {
        setMenuVisibility(!viewModel.state.value.menuVisible)
    }

    /**
     * Called from the viewer to show the menu.
     */
    fun showMenu() {
        if (!viewModel.state.value.menuVisible) {
            setMenuVisibility(true)
        }
    }

    /**
     * Called from the viewer to hide the menu.
     */
    fun hideMenu() {
        val state = viewModel.state.value
        // The page moves as options change
        if (state.menuVisible && !state.optionsVisible) {
            setMenuVisibility(false)
        }
    }

    /**
     * Called from the presenter when a page is ready to be shared. It shows Android's default
     * sharing tool.
     */
    private fun onShareImageResult(uri: Uri, page: ReaderPage) {
        val series = viewModel.series ?: return
        val issue = page.issue.issue

        val intent = uri.toShareIntent(
            context = applicationContext,
            message = stringResource(MR.strings.share_page_info, series.title, issue.name, page.number),
        )
        startActivity(intent)
    }

    private fun onCopyImageResult(uri: Uri) {
        val clipboardManager = applicationContext.getSystemService<ClipboardManager>() ?: return
        val clipData = ClipData.newUri(applicationContext.contentResolver, "", uri)
        clipboardManager.setPrimaryClip(clipData)
    }

    /**
     * Called from the presenter when a page is saved or fails. It shows a message or logs the
     * event depending on the [result].
     */
    private fun onSaveImageResult(result: ReaderViewModel.SaveImageResult) {
        when (result) {
            is ReaderViewModel.SaveImageResult.Success -> {
                toast(MR.strings.picture_saved)
            }
            is ReaderViewModel.SaveImageResult.Error -> {
                logcat(LogPriority.ERROR, result.error)
            }
        }
    }

    /**
     * Called from the presenter when a page is set as cover or fails. It shows a different message
     * depending on the [result].
     */
    private fun onSetAsCoverResult(result: ReaderViewModel.SetAsCoverResult) {
        toast(
            when (result) {
                Success -> MR.strings.cover_updated
                AddToLibraryFirst -> MR.strings.notification_first_add_to_library
                Error -> MR.strings.notification_cover_update_failed
            },
        )
    }

    /**
     * Forces the user preferred [orientation] on the activity.
     */
    private fun setOrientation(orientation: Int) {
        val newOrientation = ReaderOrientation.fromPreference(orientation)
        if (newOrientation.flag != requestedOrientation) {
            requestedOrientation = newOrientation.flag
        }
    }

    /**
     * Sets the brightness of the screen. Range is [-75, 100].
     * From -75 to -1 the minimum brightness is used, and the overlay darkens further.
     * From 1 to 100 it sets that value as brightness.
     * 0 sets system brightness.
     */
    private fun setWindowBrightness(value: Int) {
        // Calculate and set reader brightness.
        val readerBrightness = when {
            value > 0 -> {
                value / 100f
            }
            value < 0 -> {
                0.01f
            }
            else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = window.attributes.apply { screenBrightness = readerBrightness }
    }
}

private fun viewerColorFilter(grayscale: Boolean, invertedColors: Boolean): ColorFilter? {
    if (!grayscale && !invertedColors) return null
    val matrix = ColorMatrix()
    if (invertedColors) {
        matrix *= ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }
    if (grayscale) {
        matrix *= ColorMatrix().apply { setToSaturation(0f) }
    }
    return ColorFilter.colorMatrix(matrix)
}
