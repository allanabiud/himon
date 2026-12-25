package app.himon.ui.reader.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.himon.core.common.preference.Preference
import app.himon.domain.base.BasePreferences
import app.himon.domain.series.model.readingMode
import app.himon.ui.reader.ReaderViewModel
import app.himon.ui.reader.viewer.GuidedSettings
import app.himon.ui.reader.viewer.LongStripSettings
import app.himon.ui.reader.viewer.NavigationSettings
import app.himon.ui.reader.viewer.PagedSettings
import app.himon.ui.reader.viewer.ViewerNavigation
import app.himon.ui.reader.viewer.pager.SimplePagedSettings
import app.himon.ui.reader.viewer.webgpu.WebGpuLongStripSettings
import app.himon.ui.reader.viewer.webgpu.WebGpuPagedSettings
import app.himon.ui.reader.viewer.webgpu.WebGpuSettings
import app.himon.ui.reader.viewer.webtoon.SimpleLongStripSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

/**
 * The reader's settings, each as one value re-read whenever a preference it's made of changes, so the activity and
 * viewers apply a change in one place instead of each preference calling back.
 */
class ReaderSettingsViewModel(
    private val readerViewModel: ReaderViewModel,
    val preferences: ReaderPreferences,
    private val basePreferences: BasePreferences,
) : ViewModel() {

    val seriesFlow = readerViewModel.state
        .map { it.series }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    /**
     * The reading mode the viewer is made for, with the default resolved.
     */
    val readingMode = combine(seriesFlow, preferences.defaultReadingMode.changes()) { _, _ ->
        ReadingMode.fromPreference(readerViewModel.getSeriesReadingMode())
    }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ReadingMode.fromPreference(readerViewModel.getSeriesReadingMode()),
        )

    /**
     * Whether the viewers are the WebGPU ones.
     */
    val isWebGpu = basePreferences.highQualityRenderer

    /**
     * The modes that can be read in, as the WebGPU viewers can't go through panels.
     */
    val readerModes: List<ReaderMode>
        get() = if (isWebGpu.get()) ReaderMode.entries - ReaderMode.PANELS else ReaderMode.entries

    val readerMode = combine(
        readingMode,
        preferences.guidedReading.changes(),
        isWebGpu.changes(),
        ::toReaderMode,
    )
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            toReaderMode(readingMode.value, preferences.guidedReading.get(), isWebGpu.get()),
        )

    /**
     * The mode pages turn in, kept while a long strip is read.
     */
    val pagedReadingMode = readingMode
        .runningFold(ReadingMode.LEFT_TO_RIGHT) { last, new ->
            if (new.type is ReadingMode.ViewerType.Pager) new else last
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReadingMode.LEFT_TO_RIGHT)

    private fun toReaderMode(readingMode: ReadingMode, guidedReading: Boolean, isWebGpu: Boolean) = when {
        readingMode.type is ReadingMode.ViewerType.Webtoon -> ReaderMode.SCROLL
        guidedReading && !isWebGpu -> ReaderMode.PANELS
        else -> ReaderMode.PAGES
    }

    val general = settings(
        preferences.readerTheme,
        preferences.keepScreenOn,
        preferences.grayscale,
        preferences.invertedColors,
        preferences.fullscreen,
        preferences.drawUnderCutout,
        preferences.readWithLongTap,
        preferences.pageTransitions,
        preferences.doubleTapAnimSpeed,
        preferences.readWithVolumeKeys,
        preferences.readWithVolumeKeysInverted,
        preferences.alwaysShowIssueTransition,
        preferences.showNavigationOverlayOnStart,
    ) {
        GeneralSettings(
            theme = ReaderPreferences.ReaderTheme.fromValue(readerTheme.get()),
            keepScreenOn = keepScreenOn.get(),
            grayscale = grayscale.get(),
            invertedColors = invertedColors.get(),
            fullscreen = fullscreen.get(),
            drawUnderCutout = drawUnderCutout.get(),
            longTapEnabled = readWithLongTap.get(),
            usePageTransitions = pageTransitions.get(),
            doubleTapAnimDuration = doubleTapAnimSpeed.get(),
            volumeKeysEnabled = readWithVolumeKeys.get(),
            volumeKeysInverted = readWithVolumeKeysInverted.get(),
            alwaysShowIssueTransition = alwaysShowIssueTransition.get(),
            navigationOverlayOnStart = showNavigationOverlayOnStart.get(),
        )
    }

    /**
     * The custom brightness, 0 for the system's.
     */
    @OptIn(FlowPreview::class)
    val brightness: StateFlow<Int> = preferences.brightness.changes()
        .sample(0.1.seconds)
        .stateIn(viewModelScope, SharingStarted.Eagerly, preferences.brightness.get())

    /**
     * Settings every paged viewer uses.
     */
    val paged = settings(
        preferences.imageScaleType,
        preferences.zoomStart,
        preferences.cropBorders,
        preferences.landscapeZoom,
        preferences.tapThroughZoomed,
        preferences.zoomPath,
        preferences.zoomPathRightToLeft,
        preferences.navigationModePager,
        preferences.pagerNavInverted,
    ) {
        PagedSettings(
            page = PagedSettings.Page(
                imageScaleType = ReaderPreferences.ScaleType.fromValue(imageScaleType.get()),
                zoomStart = ReaderPreferences.ZoomStartType.fromValue(zoomStart.get()),
                cropBorders = cropBorders.get(),
                landscapeZoom = landscapeZoom.get(),
            ),
            tapThroughZoomed = tapThroughZoomed.get(),
            zoomPath = zoomPath.get(),
            zoomPathRightToLeft = zoomPathRightToLeft.get(),
            navigation = NavigationSettings(
                ReaderPreferences.NavigationMode.fromValue(navigationModePager.get()),
                pagerNavInverted.get(),
            ),
        )
    }

    /**
     * Settings of reading panel by panel, which the pager viewers can.
     */
    val guided = settings(
        preferences.guidedReading,
        preferences.guidedCare,
        preferences.guidedSpace,
        preferences.guidedDim,
        preferences.guidedDimColor,
        preferences.guidedCenterPanels,
        preferences.guidedMoveThroughText,
        preferences.guidedPanelBeforeText,
        preferences.guidedPanelAfterText,
        preferences.guidedWholePageFirst,
        preferences.guidedWholePageAfter,
    ) {
        GuidedSettings(
            isEnabled = guidedReading.get(),
            care = guidedCare.get(),
            spacePercent = guidedSpace.get(),
            dimPercent = guidedDim.get(),
            dimColor = guidedDimColor.get().color,
            centerPanels = guidedCenterPanels.get(),
            moveThroughText = guidedMoveThroughText.get(),
            panelBeforeText = guidedPanelBeforeText.get(),
            panelAfterText = guidedPanelAfterText.get(),
            wholePageFirst = guidedWholePageFirst.get(),
            wholePageAfter = guidedWholePageAfter.get(),
        )
    }

    /**
     * Settings every long strip viewer uses.
     */
    val longStrip = settings(
        preferences.cropBordersWebtoon,
        preferences.webtoonDisableZoomOut,
    ) {
        LongStripSettings(
            cropBorders = cropBordersWebtoon.get(),
            zoomOutDisabled = webtoonDisableZoomOut.get(),
        )
    }

    /**
     * Settings only the pager viewers use.
     */
    val simplePaged = settings(
        preferences.dualPageSplitPaged,
        preferences.dualPageInvertPaged,
        preferences.dualPageRotateToFit,
        preferences.dualPageRotateToFitInvert,
    ) {
        SimplePagedSettings(
            dualPageSplit = dualPageSplitPaged.get(),
            dualPageInvert = dualPageInvertPaged.get(),
            dualPageRotateToFit = dualPageRotateToFit.get(),
            dualPageRotateToFitInvert = dualPageRotateToFitInvert.get(),
        )
    }

    /**
     * Settings only the webtoon viewers use.
     */
    val simpleLongStrip = settings(
        preferences.webtoonSidePadding,
        preferences.dualPageSplitWebtoon,
        preferences.dualPageInvertWebtoon,
        preferences.dualPageRotateToFitWebtoon,
        preferences.dualPageRotateToFitInvertWebtoon,
        preferences.webtoonDoubleTapZoomEnabled,
        preferences.navigationModeWebtoon,
        preferences.webtoonNavInverted,
    ) {
        SimpleLongStripSettings(
            page = SimpleLongStripSettings.Page(
                sidePadding = webtoonSidePadding.get(),
                dualPageSplit = dualPageSplitWebtoon.get(),
                dualPageInvert = dualPageInvertWebtoon.get(),
                dualPageRotateToFit = dualPageRotateToFitWebtoon.get(),
                dualPageRotateToFitInvert = dualPageRotateToFitInvertWebtoon.get(),
            ),
            doubleTapZoom = webtoonDoubleTapZoomEnabled.get(),
            navigation = NavigationSettings(
                ReaderPreferences.NavigationMode.fromValue(navigationModeWebtoon.get()),
                webtoonNavInverted.get(),
            ),
        )
    }

    /**
     * Settings only the paged WebGPU viewers use.
     */
    val webgpuPaged = settings(
        preferences.dualPageView,
        preferences.transitionAnimation,
        preferences.transitionAnimationDual,
        preferences.cutoutMode,
        preferences.cutoutModeDual,
        preferences.disableDoubleTapGestures,
        preferences.imageFilters,
        preferences.tileFilters,
        preferences.upscaler,
        preferences.downscaler,
        preferences.fastRenderingOnly,
        preferences.holdUntilFinal,
        preferences.cropInsteadOfZoom,
    ) {
        WebGpuPagedSettings(
            page = WebGpuPagedSettings.Page(
                dualPageView = dualPageView.get(),
                transitionAnimation = transitionAnimation.get(),
                transitionAnimationDual = transitionAnimationDual.get(),
                cutoutMode = cutoutMode.get(),
                cutoutModeDual = cutoutModeDual.get(),
                cropInsteadOfZoom = cropInsteadOfZoom.get(),
            ),
            common = WebGpuSettings(
                doubleTapGesturesDisabled = disableDoubleTapGestures.get(),
                fastRenderingOnly = fastRenderingOnly.get(),
                holdUntilFinal = holdUntilFinal.get(),
                imageFilters = imageFilters.get(),
                tileFilters = tileFilters.get(),
                upscaler = upscaler.get().firstOrNull(),
                downscaler = downscaler.get().firstOrNull(),
            ),
        )
    }

    /**
     * Settings only the long strip WebGPU viewer uses.
     */
    val webgpuLongStrip = settings(
        preferences.continuousMinWidth,
        preferences.continuousGap,
        preferences.disableDoubleTapGestures,
        preferences.imageFilters,
        preferences.tileFilters,
        preferences.upscaler,
        preferences.downscaler,
        preferences.fastRenderingOnly,
        preferences.holdUntilFinal,
    ) {
        WebGpuLongStripSettings(
            page = WebGpuLongStripSettings.Page(
                continuousMinWidth = continuousMinWidth.get(),
                continuousGap = continuousGap.get(),
            ),
            common = WebGpuSettings(
                doubleTapGesturesDisabled = disableDoubleTapGestures.get(),
                fastRenderingOnly = fastRenderingOnly.get(),
                holdUntilFinal = holdUntilFinal.get(),
                imageFilters = imageFilters.get(),
                tileFilters = tileFilters.get(),
                upscaler = upscaler.get().firstOrNull(),
                downscaler = downscaler.get().firstOrNull(),
            ),
        )
    }

    private val viewerMode = MutableStateFlow<ViewerMode?>(null)

    /**
     * Tap zones of the open viewer. Null until a viewer is made.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val navigation: StateFlow<ViewerNavigation?> = viewerMode
        .flatMapLatest { viewerMode ->
            if (viewerMode == null) return@flatMapLatest flowOf(null)

            val usesWebtoonZones = viewerMode.readingMode.type == ReadingMode.ViewerType.Webtoon &&
                !viewerMode.isWebGpu
            val settings = if (usesWebtoonZones) {
                simpleLongStrip.map { it.navigation }
            } else {
                paged.map { it.navigation }
            }
            settings.distinctUntilChanged().map { it.navigator(viewerMode.readingMode) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Called when a viewer is made for [readingMode].
     */
    fun setViewerReadingMode(readingMode: ReadingMode) {
        viewerMode.value = ViewerMode(readingMode, isWebGpu.get())
    }

    fun setReaderMode(mode: ReaderMode) {
        if (mode == readerMode.value) return
        if (mode != ReaderMode.SCROLL) preferences.guidedReading.set(mode == ReaderMode.PANELS)
        val isPaged = readingMode.value.type is ReadingMode.ViewerType.Pager
        when {
            mode == ReaderMode.SCROLL -> {
                val default = readerViewModel.defaultReadingMode
                setReadingMode(default.takeIf { it.type is ReadingMode.ViewerType.Webtoon } ?: ReadingMode.WEBTOON)
            }
            !isPaged -> setReadingMode(pagedReadingMode.value)
        }
    }

    /**
     * Reads the series in [readingMode], which leaves it to follow the default where that is the same.
     */
    fun setReadingMode(readingMode: ReadingMode) {
        val default = readerViewModel.defaultReadingMode
        readerViewModel.setSeriesReadingMode(if (readingMode == default) ReadingMode.DEFAULT else readingMode)
    }

    fun setOrientation(orientation: ReaderOrientation) = readerViewModel.setSeriesOrientationType(orientation)

    /**
     * Whether a viewer must show its tap zones because the reader is new to the user, which it is only once.
     */
    fun takeNavigationOverlayForNewUser(): Boolean {
        val show = preferences.showNavigationOverlayNewUser.get()
        if (show) {
            preferences.showNavigationOverlayNewUser.set(false)
        }
        return show
    }

    /**
     * A value [read] from [sources], kept current as any of them changes. Started eagerly, so a viewer reading it
     * before collecting gets what the preferences hold now.
     */
    private fun <T> settings(vararg sources: Preference<*>, read: ReaderPreferences.() -> T): StateFlow<T> {
        return sources.map { it.changes() }
            .merge()
            .map { preferences.read() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, preferences.read())
    }

    private data class ViewerMode(
        val readingMode: ReadingMode,
        val isWebGpu: Boolean,
    )
}
