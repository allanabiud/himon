package app.himon.presentation.reader.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.himon.domain.series.model.readerOrientation
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.MobileRotate
import app.himon.presentation.core.components.MenuRowColors
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.more.settings.Preference
import app.himon.presentation.more.settings.PreferenceScreen
import app.himon.presentation.reader.appbars.ReaderBarColor
import app.himon.ui.reader.setting.ReaderMode
import app.himon.ui.reader.setting.ReaderOrientation
import app.himon.ui.reader.setting.ReaderSettingsViewModel
import app.himon.ui.reader.setting.ReadingMode
import app.himon.ui.reader.viewer.webgpu.WebGpuPageOptions

/**
 * The options that apply to how the issue is being read, which change the page beside them at once.
 */
@Composable
fun ReaderOptionsCard(
    viewModel: ReaderSettingsViewModel,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    val mode by viewModel.readerMode.collectAsState()
    val pagedReadingMode by viewModel.pagedReadingMode.collectAsState()
    val isWebGpu by viewModel.isWebGpu.collectAsState()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = ReaderBarColor,
        shadowElevation = 6.dp,
    ) {
        MenuRowColors {
            Column {
                ReaderOptionsTabs(
                    readingIcon = mode.icon(pagedReadingMode),
                    pagerState = pagerState,
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.animateContentSize(),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val tab = ReaderOptionsTab.entries[page]
                    // Each starts at its top
                    key(mode) {
                        if (tab == ReaderOptionsTab.PAGE && isWebGpu) {
                            WebGpuPageOptions(
                                viewModel = viewModel,
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 16.dp),
                            )
                        } else {
                            PreferenceScreen(items = options(viewModel, tab, mode, isWebGpu))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun options(
    viewModel: ReaderSettingsViewModel,
    tab: ReaderOptionsTab,
    mode: ReaderMode,
    isWebGpu: Boolean,
): List<Preference> {
    val preferences = viewModel.preferences
    val readingMode by viewModel.readingMode.collectAsState()
    val isStrip = mode == ReaderMode.SCROLL
    return when (tab) {
        ReaderOptionsTab.READING -> when (mode) {
            ReaderMode.PAGES -> listOf(
                directionOptions(readingMode, viewModel::setReadingMode),
                zoomedOptions(
                    preferences = preferences,
                    isReversed = readingMode == ReadingMode.RIGHT_TO_LEFT,
                    hasPaths = !isWebGpu,
                ),
            )
            ReaderMode.PANELS -> panelsOptions(preferences) + directionOptions(readingMode, viewModel::setReadingMode)
            ReaderMode.SCROLL -> scrollOptions(preferences, readingMode, viewModel::setReadingMode, isWebGpu)
        }
        ReaderOptionsTab.PAGE -> {
            val rotation = seriesRotationOption(viewModel)
            listOf(
                if (isStrip) {
                    stripSizeOptions(preferences, stringResource(MR.strings.page_size_header), rotation)
                } else {
                    pageSizeOptions(preferences, rotation)
                },
            )
        }
        ReaderOptionsTab.SCREEN -> screenOptions(preferences)
        ReaderOptionsTab.CONTROLS -> {
            val hasStripZones = isStrip && !isWebGpu
            listOf(
                tapZoneOptions(
                    title = stringResource(MR.strings.tap_zones_header),
                    readingMode = readingMode,
                    mode = with(preferences) { if (hasStripZones) navigationModeWebtoon else navigationModePager },
                    inverted = with(preferences) { if (hasStripZones) webtoonNavInverted else pagerNavInverted },
                ),
                barOptions(
                    preferences = preferences,
                    sliders = listOf(
                        stringResource(MR.strings.pref_page_slider) to preferences.pageSliderPosition(readingMode),
                    ),
                ),
            )
        }
    }
}

@Composable
internal fun seriesRotationOption(viewModel: ReaderSettingsViewModel): Preference.PreferenceItem<out Any, out Any> {
    val series by viewModel.seriesFlow.collectAsState()
    return Preference.PreferenceItem.ChoicePreference(
        value = ReaderOrientation.fromPreference(series?.readerOrientation?.toInt()),
        entries = ReaderOrientation.entries.associateWith { stringResource(it.stringRes) },
        title = stringResource(MR.strings.rotation_type),
        icon = MaterialSymbols.Rounded.MobileRotate,
        onValueChanged = { viewModel.setOrientation(it) },
    )
}
