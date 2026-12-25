package com.allanabiud.himon.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.allanabiud.himon.core.navigation.LocalBackButtonVisibility
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.CopyAll
import com.allanabiud.himon.icons.materialsymbols.rounded.DoneAll
import com.allanabiud.himon.icons.materialsymbols.rounded.FilterList
import com.allanabiud.himon.icons.materialsymbols.rounded.Folder
import com.allanabiud.himon.icons.materialsymbols.rounded.Info
import com.allanabiud.himon.icons.materialsymbols.rounded.MobileRotate
import com.allanabiud.himon.icons.materialsymbols.rounded.TouchApp
import com.allanabiud.himon.icons.materialsymbols.rounded.Wifi
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.PictureChoice
import com.allanabiud.himon.presentation.core.components.PictureColors
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.more.settings.Preference
import com.allanabiud.himon.presentation.more.settings.PreferenceScreen
import com.allanabiud.himon.presentation.reader.guidedReadingDownloadGroup
import com.allanabiud.himon.presentation.reader.hasPanelModels
import com.allanabiud.himon.presentation.reader.settings.ReaderOptionsTab
import com.allanabiud.himon.presentation.reader.settings.ReaderOptionsTabs
import com.allanabiud.himon.presentation.reader.settings.barOptions
import com.allanabiud.himon.presentation.reader.settings.directionOptions
import com.allanabiud.himon.presentation.reader.settings.pageSizeOptions
import com.allanabiud.himon.presentation.reader.settings.panelsOptions
import com.allanabiud.himon.presentation.reader.settings.screenOptions
import com.allanabiud.himon.presentation.reader.settings.scrollOptions
import com.allanabiud.himon.presentation.reader.settings.stripSizeOptions
import com.allanabiud.himon.presentation.reader.settings.tapZoneOptions
import com.allanabiud.himon.presentation.reader.settings.zoomedOptions
import com.allanabiud.himon.ui.reader.setting.ReaderMode
import com.allanabiud.himon.ui.reader.setting.ReaderOrientation
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import kotlinx.serialization.Serializable

@Serializable
data object SettingsReaderScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_reader

    @Composable
    override fun getPreferences(): List<Preference> = ReaderOptionsTab.entries.flatMap { getPreferences(it) }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val preferences = rememberReaderPreferences()
        val defaultMode by preferences.defaultReadingMode.collectAsState()

        val highlighted = SearchableSettings.highlightKey?.let { key ->
            ReaderOptionsTab.entries.find { tab -> getPreferences(tab).any { it.isTitled(key) } }
        }
        val pagerState = rememberPagerState(highlighted?.ordinal ?: 0) { ReaderOptionsTab.entries.size }

        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .pointerInput(Unit) {},
                ) {
                    AppBar(
                        title = stringResource(getTitleRes()),
                        navigateUp = {
                            navigator.pop()
                            Unit
                        }.takeIf { LocalBackButtonVisibility.current },
                    )
                    ReaderOptionsTabs(
                        readingIcon = ReadingMode.fromPreference(defaultMode).icon,
                        pagerState = pagerState,
                    )
                }
            },
        ) { contentPadding ->
            HorizontalPager(state = pagerState) { page ->
                PreferenceScreen(
                    items = getPreferences(ReaderOptionsTab.entries[page]),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                )
            }
        }
    }

    @Composable
    private fun getPreferences(tab: ReaderOptionsTab): List<Preference> {
        val preferences = rememberReaderPreferences()
        val defaultMode by preferences.defaultReadingMode.collectAsState()
        val readingMode = ReadingMode.fromPreference(defaultMode)
        val isStrip = readingMode.type is ReadingMode.ViewerType.Webtoon
        val pagedMode = readingMode.takeUnless { isStrip } ?: ReadingMode.LEFT_TO_RIGHT
        val setReadingMode: (ReadingMode) -> Unit = { preferences.defaultReadingMode.set(it.flagValue) }

        return when (tab) {
            ReaderOptionsTab.READING -> buildList {
                add(getDefaultModeGroup(preferences, readingMode, setReadingMode))
                add(guidedReadingDownloadGroup(preferences))
                if (!isStrip) add(directionOptions(readingMode, setReadingMode))
                add(getIssuesGroup(preferences))
                add(zoomedOptions(preferences, isReversed = pagedMode == ReadingMode.RIGHT_TO_LEFT))
                if (hasPanelModels()) addAll(panelsOptions(preferences))
                addAll(scrollOptions(preferences, readingMode.takeIf { isStrip }, setReadingMode))
            }
            ReaderOptionsTab.PAGE -> listOf(
                pageSizeOptions(
                    preferences = preferences,
                    rotation = Preference.PreferenceItem.ListPreference(
                        preference = preferences.defaultOrientationType,
                        entries = ReaderOrientation.entries.drop(1)
                            .associate { it.flagValue to stringResource(it.stringRes) },
                        title = stringResource(MR.strings.pref_rotation_type),
                        icon = MaterialSymbols.Rounded.MobileRotate,
                    ),
                ),
                stripSizeOptions(preferences, stringResource(MR.strings.webtoon_viewer), rotation = null),
            )
            ReaderOptionsTab.SCREEN -> screenOptions(preferences)
            ReaderOptionsTab.CONTROLS -> listOf(
                tapZoneOptions(
                    title = stringResource(MR.strings.tap_zones_header),
                    readingMode = pagedMode,
                    mode = preferences.navigationModePager,
                    inverted = preferences.pagerNavInverted,
                ),
                tapZoneOptions(
                    title = stringResource(MR.strings.tap_zones_strip_header),
                    readingMode = ReadingMode.WEBTOON,
                    mode = preferences.navigationModeWebtoon,
                    inverted = preferences.webtoonNavInverted,
                ),
                barOptions(
                    preferences = preferences,
                    sliders = listOf(
                        stringResource(MR.strings.pref_page_slider) to preferences.pageSliderPaged,
                        stringResource(MR.strings.pref_page_slider_strip) to preferences.pageSliderStrip,
                    ),
                ),
            )
        }
    }

    @Composable
    private fun getDefaultModeGroup(
        preferences: ReaderPreferences,
        readingMode: ReadingMode,
        onSelect: (ReadingMode) -> Unit,
    ): Preference.PreferenceGroup {
        val hasPanels by preferences.guidedReading.collectAsState()
        val isStrip = readingMode.type is ReadingMode.ViewerType.Webtoon
        val title = stringResource(MR.strings.pref_read_by_default_as)
        val modes = ReaderMode.available(hasModels = hasPanelModels())
        return Preference.PreferenceGroup(
            title = title,
            preferenceItems = listOf(
                Preference.PreferenceItem.PicturePreference(
                    value = when {
                        isStrip -> ReaderMode.SCROLL
                        hasPanels && ReaderMode.PANELS in modes -> ReaderMode.PANELS
                        else -> ReaderMode.PAGES
                    },
                    choices = modes.map { mode ->
                        PictureChoice(mode, stringResource(mode.titleRes)) { drawMode(mode, it) }
                    },
                    title = title,
                    onValueChanged = {
                        if (it == ReaderMode.SCROLL) {
                            if (!isStrip) onSelect(ReadingMode.WEBTOON)
                        } else {
                            preferences.guidedReading.set(it == ReaderMode.PANELS)
                            if (isStrip) onSelect(ReadingMode.LEFT_TO_RIGHT)
                        }
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getIssuesGroup(preferences: ReaderPreferences) = Preference.PreferenceGroup(
        title = stringResource(MR.strings.issues),
        preferenceItems = listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.skipRead,
                title = stringResource(MR.strings.pref_skip_read_issues),
                icon = MaterialSymbols.Rounded.DoneAll,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.skipFiltered,
                title = stringResource(MR.strings.pref_skip_filtered_issues),
                icon = MaterialSymbols.Rounded.FilterList,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.skipDupe,
                title = stringResource(MR.strings.pref_skip_dupe_issues),
                icon = MaterialSymbols.Rounded.CopyAll,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.loadAheadOnlyOverWifi,
                title = stringResource(MR.strings.pref_load_ahead_only_over_wifi),
                subtitle = stringResource(MR.strings.pref_load_ahead_only_over_wifi_summary),
                icon = MaterialSymbols.Rounded.Wifi,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.showReadingMode,
                title = stringResource(MR.strings.pref_show_reading_mode),
                subtitle = stringResource(MR.strings.pref_show_reading_mode_summary),
                icon = MaterialSymbols.Rounded.Info,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.showNavigationOverlayOnStart,
                title = stringResource(MR.strings.pref_show_navigation_mode),
                subtitle = stringResource(MR.strings.pref_show_navigation_mode_summary),
                icon = MaterialSymbols.Rounded.TouchApp,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.folderPerSeries,
                title = stringResource(MR.strings.pref_create_folder_per_series),
                subtitle = stringResource(MR.strings.pref_create_folder_per_series_summary),
                icon = MaterialSymbols.Rounded.Folder,
            ),
        ),
    )

    @Composable
    private fun rememberReaderPreferences(): ReaderPreferences {
        val context = LocalContext.current
        return remember { context.appGraph.readerPreferences }
    }
}

private fun Preference.isTitled(title: String): Boolean = this.title == title ||
    (this is Preference.PreferenceGroup && preferenceItems.any { it.title == title })

private fun DrawScope.drawMode(mode: ReaderMode, colors: PictureColors) {
    fun panel(left: Float, top: Float, right: Float, bottom: Float, color: Color = colors.shape) = drawRect(
        color = color,
        topLeft = Offset(left * size.width, top * size.height),
        size = Size((right - left) * size.width, (bottom - top) * size.height),
    )
    when (mode) {
        ReaderMode.PAGES -> {
            panel(0.16f, 0.12f, 0.84f, 0.46f)
            panel(0.16f, 0.52f, 0.47f, 0.88f)
            panel(0.53f, 0.52f, 0.84f, 0.88f)
        }
        ReaderMode.PANELS -> {
            val dimmed = colors.shape.copy(alpha = 0.3f)
            panel(0.16f, 0.12f, 0.84f, 0.46f)
            panel(0.16f, 0.52f, 0.47f, 0.88f, dimmed)
            panel(0.53f, 0.52f, 0.84f, 0.88f, dimmed)
        }
        ReaderMode.SCROLL -> {
            panel(0.16f, 0f, 0.84f, 0.28f)
            panel(0.16f, 0.34f, 0.84f, 0.66f)
            panel(0.16f, 0.72f, 0.84f, 1f)
        }
    }
}
