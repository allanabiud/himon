package com.allanabiud.himon.presentation.reader.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.AlignHorizontalLeft
import com.allanabiud.himon.icons.materialsymbols.rounded.Animation
import com.allanabiud.himon.icons.materialsymbols.rounded.AspectRatio
import com.allanabiud.himon.icons.materialsymbols.rounded.AutoStories
import com.allanabiud.himon.icons.materialsymbols.rounded.Brightness6
import com.allanabiud.himon.icons.materialsymbols.rounded.CenterFocusStrong
import com.allanabiud.himon.icons.materialsymbols.rounded.Contrast
import com.allanabiud.himon.icons.materialsymbols.rounded.Crop
import com.allanabiud.himon.icons.materialsymbols.rounded.CropPortrait
import com.allanabiud.himon.icons.materialsymbols.rounded.DensityMedium
import com.allanabiud.himon.icons.materialsymbols.rounded.FitScreen
import com.allanabiud.himon.icons.materialsymbols.rounded.FlashOn
import com.allanabiud.himon.icons.materialsymbols.rounded.FormatQuote
import com.allanabiud.himon.icons.materialsymbols.rounded.Fullscreen
import com.allanabiud.himon.icons.materialsymbols.rounded.Height
import com.allanabiud.himon.icons.materialsymbols.rounded.LightMode
import com.allanabiud.himon.icons.materialsymbols.rounded.LinearScale
import com.allanabiud.himon.icons.materialsymbols.rounded.MenuBook
import com.allanabiud.himon.icons.materialsymbols.rounded.Mobile
import com.allanabiud.himon.icons.materialsymbols.rounded.Numbers
import com.allanabiud.himon.icons.materialsymbols.rounded.Padding
import com.allanabiud.himon.icons.materialsymbols.rounded.Palette
import com.allanabiud.himon.icons.materialsymbols.rounded.Route
import com.allanabiud.himon.icons.materialsymbols.rounded.SkipNext
import com.allanabiud.himon.icons.materialsymbols.rounded.Speed
import com.allanabiud.himon.icons.materialsymbols.rounded.SwapHoriz
import com.allanabiud.himon.icons.materialsymbols.rounded.TouchApp
import com.allanabiud.himon.icons.materialsymbols.rounded.TouchLong
import com.allanabiud.himon.icons.materialsymbols.rounded.ViewQuilt
import com.allanabiud.himon.icons.materialsymbols.rounded.Visibility
import com.allanabiud.himon.icons.materialsymbols.rounded.VolumeUp
import com.allanabiud.himon.icons.materialsymbols.rounded.WidthNormal
import com.allanabiud.himon.icons.materialsymbols.rounded.ZoomIn
import com.allanabiud.himon.icons.materialsymbols.rounded.ZoomOut
import com.allanabiud.himon.presentation.core.components.IconTab
import com.allanabiud.himon.presentation.core.components.IconTabs
import com.allanabiud.himon.presentation.core.components.PictureChoice
import com.allanabiud.himon.presentation.core.components.PictureColors
import com.allanabiud.himon.presentation.core.components.SliderItem
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.more.settings.Preference
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import com.allanabiud.himon.ui.reader.viewer.GuidedCare
import com.allanabiud.himon.ui.reader.viewer.NavigationSettings
import com.allanabiud.himon.ui.reader.viewer.ViewerNavigation
import com.allanabiud.himon.ui.reader.viewer.ZoomPath
import com.allanabiud.himon.util.system.hasDisplayCutout
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.launch
import java.text.NumberFormat
import com.allanabiud.himon.core.common.preference.Preference as PreferenceData

private typealias Item = Preference.PreferenceItem<out Any, out Any>

/**
 * The tabs that the reader's options are sorted in, both in the reader and in the app's settings.
 */
enum class ReaderOptionsTab(val titleRes: StringResource) {
    READING(MR.strings.reader_options_reading),
    PAGE(MR.strings.reader_options_page),
    SCREEN(MR.strings.reader_options_screen),
    CONTROLS(MR.strings.reader_options_controls),
    ;

    /** Where [reading] is the icon of how the issue is read. */
    fun icon(reading: ImageVector): ImageVector = when (this) {
        READING -> reading
        PAGE -> MaterialSymbols.Rounded.CropPortrait
        SCREEN -> MaterialSymbols.Rounded.LightMode
        CONTROLS -> MaterialSymbols.Rounded.TouchApp
    }
}

@Composable
fun ReaderOptionsTabs(
    readingIcon: ImageVector,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    IconTabs(
        tabs = ReaderOptionsTab.entries.map { IconTab(stringResource(it.titleRes), it.icon(readingIcon)) },
        selectedIndex = pagerState.currentPage,
        onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
        modifier = modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 4.dp),
    )
}

@Composable
internal fun directionOptions(selected: ReadingMode, onSelect: (ReadingMode) -> Unit) = Preference.PreferenceGroup(
    title = stringResource(MR.strings.reading_direction),
    preferenceItems = listOf(
        Preference.PreferenceItem.PicturePreference(
            value = selected,
            choices = listOf(
                PictureChoice(ReadingMode.LEFT_TO_RIGHT, stringResource(MR.strings.direction_left_to_right)) {
                    drawArrow(it.shape, listOf(Offset(0.22f, 0.5f), Offset(0.78f, 0.5f)))
                },
                PictureChoice(ReadingMode.RIGHT_TO_LEFT, stringResource(MR.strings.direction_right_to_left)) {
                    drawArrow(it.shape, listOf(Offset(0.78f, 0.5f), Offset(0.22f, 0.5f)))
                },
                PictureChoice(ReadingMode.VERTICAL, stringResource(MR.strings.direction_top_to_bottom)) {
                    drawArrow(it.shape, listOf(Offset(0.5f, 0.24f), Offset(0.5f, 0.76f)))
                },
            ),
            title = stringResource(MR.strings.reading_direction),
            onValueChanged = { onSelect(it) },
        ),
    ),
)

/**
 * What tapping does on a page larger than the screen, where [isReversed] pages are read from right to left.
 */
@Composable
internal fun zoomedOptions(
    preferences: ReaderPreferences,
    isReversed: Boolean,
): Preference.PreferenceGroup {
    val tapThroughZoomed by preferences.tapThroughZoomed.collectAsState()
    val pathPreference = if (isReversed) preferences.zoomPathRightToLeft else preferences.zoomPath
    val path by pathPreference.collectAsState()
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.zoomed_in_header),
        preferenceItems = listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.tapThroughZoomed,
                title = stringResource(MR.strings.pref_tap_through_zoomed),
                subtitle = stringResource(MR.strings.pref_tap_through_zoomed_summary),
                icon = MaterialSymbols.Rounded.Route,
            ),
            Preference.PreferenceItem.PicturePreference(
                value = path,
                choices = ZoomPath.entries.map { path ->
                    PictureChoice(path, stringResource(path.titleRes)) { drawPath(path, it) }
                },
                title = stringResource(MR.strings.pref_zoom_path),
                visible = tapThroughZoomed,
                onValueChanged = { pathPreference.set(it) },
            ),
            Preference.PreferenceItem.ListPreference(
                preference = preferences.zoomStart,
                entries = ReaderPreferences.ZoomStart.toEntries(firstValue = 1),
                title = stringResource(MR.strings.pref_zoom_start),
                icon = MaterialSymbols.Rounded.AlignHorizontalLeft,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = preferences.doubleTapAnimSpeed,
                entries = mapOf(
                    1 to stringResource(MR.strings.double_tap_anim_speed_0),
                    500 to stringResource(MR.strings.double_tap_anim_speed_normal),
                    250 to stringResource(MR.strings.double_tap_anim_speed_fast),
                ),
                title = stringResource(MR.strings.pref_double_tap_anim_speed),
                icon = MaterialSymbols.Rounded.Speed,
            ),
        ),
    )
}

@Composable
internal fun panelsOptions(preferences: ReaderPreferences): List<Preference> {
    val numberFormat = remember { NumberFormat.getPercentInstance() }
    val moveThroughText by preferences.guidedMoveThroughText.collectAsState()
    val wholePageFirst by preferences.guidedWholePageFirst.collectAsState()
    val wholePageAfter by preferences.guidedWholePageAfter.collectAsState()
    return listOf(
        Preference.PreferenceGroup(
            title = stringResource(MR.strings.panel_by_panel_header),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = preferences.guidedCare,
                    entries = GuidedCare.entries.associateWith { stringResource(it.titleRes) },
                    title = stringResource(MR.strings.pref_guided_care),
                    icon = MaterialSymbols.Rounded.ViewQuilt,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.guidedMoveThroughText,
                    title = stringResource(MR.strings.pref_guided_move_through_text),
                    subtitle = stringResource(MR.strings.pref_guided_move_through_text_summary),
                    icon = MaterialSymbols.Rounded.FormatQuote,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.guidedPanelBeforeText,
                    title = stringResource(MR.strings.pref_guided_panel_before_text),
                    visible = moveThroughText,
                    isNested = true,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.guidedPanelAfterText,
                    title = stringResource(MR.strings.pref_guided_panel_after_text),
                    visible = moveThroughText,
                    isNested = true,
                ),
                Preference.PreferenceItem.ChoicePreference(
                    value = WholePage.entries.first { it.isFirst == wholePageFirst && it.isAfter == wholePageAfter },
                    entries = WholePage.entries.associateWith { stringResource(it.titleRes) },
                    title = stringResource(MR.strings.pref_whole_page),
                    icon = MaterialSymbols.Rounded.FitScreen,
                    onValueChanged = {
                        preferences.guidedWholePageFirst.set(it.isFirst)
                        preferences.guidedWholePageAfter.set(it.isAfter)
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringResource(MR.strings.around_panel_header),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.guidedCenterPanels,
                    title = stringResource(MR.strings.pref_guided_center_panels),
                    icon = MaterialSymbols.Rounded.CenterFocusStrong,
                ),
                Preference.PreferenceItem.SliderPreference(
                    preference = preferences.guidedSpace,
                    valueRange = ReaderPreferences.GUIDED_SPACE_RANGE,
                    title = stringResource(MR.strings.pref_guided_space),
                    valueText = { numberFormat.format(it / 100f) },
                    icon = MaterialSymbols.Rounded.Padding,
                ),
                Preference.PreferenceItem.SliderPreference(
                    preference = preferences.guidedDim,
                    valueRange = ReaderPreferences.GUIDED_DIM_RANGE,
                    steps = ReaderPreferences.GUIDED_DIM_STEPS,
                    title = stringResource(MR.strings.pref_guided_dim),
                    valueText = { numberFormat.format(it / 100f) },
                    icon = MaterialSymbols.Rounded.Brightness6,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = preferences.guidedDimColor,
                    entries = ReaderPreferences.DimColor.entries.associateWith { stringResource(it.titleRes) },
                    title = stringResource(MR.strings.pref_guided_dim_color),
                    icon = MaterialSymbols.Rounded.Palette,
                ),
            ),
        ),
    )
}

/**
 * @param stripMode the mode the strip is read in, null where it isn't chosen here.
 */
@Composable
internal fun scrollOptions(
    preferences: ReaderPreferences,
    stripMode: ReadingMode?,
    onSelectMode: (ReadingMode) -> Unit,
): List<Preference> {
    val numberFormat = remember { NumberFormat.getPercentInstance() }
    val gapsTitle = stringResource(MR.strings.pref_strip_gaps)
    return listOf(
        Preference.PreferenceGroup(
            title = stringResource(MR.strings.webtoon_viewer),
            preferenceItems = listOf(
                Preference.PreferenceItem.CustomPreference(gapsTitle, visible = stripMode != null) {
                    val hasGaps = stripMode == ReadingMode.CONTINUOUS_VERTICAL
                    SwitchItem(
                        label = gapsTitle,
                        icon = MaterialSymbols.Rounded.DensityMedium,
                        checked = hasGaps,
                        onClick = {
                            onSelectMode(if (hasGaps) ReadingMode.WEBTOON else ReadingMode.CONTINUOUS_VERTICAL)
                        },
                    )
                },
                Preference.PreferenceItem.SliderPreference(
                    preference = preferences.webtoonSidePadding,
                    valueRange = ReaderPreferences.let { it.WEBTOON_PADDING_MIN..it.WEBTOON_PADDING_MAX },
                    title = stringResource(MR.strings.pref_webtoon_side_padding),
                    valueText = { numberFormat.format(it / 100f) },
                    icon = MaterialSymbols.Rounded.WidthNormal,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = preferences.readerHideThreshold,
                    entries = mapOf(
                        ReaderPreferences.ReaderHideThreshold.HIGHEST to stringResource(MR.strings.pref_highest),
                        ReaderPreferences.ReaderHideThreshold.HIGH to stringResource(MR.strings.pref_high),
                        ReaderPreferences.ReaderHideThreshold.LOW to stringResource(MR.strings.pref_low),
                        ReaderPreferences.ReaderHideThreshold.LOWEST to stringResource(MR.strings.pref_lowest),
                    ),
                    title = stringResource(MR.strings.pref_hide_threshold),
                    icon = MaterialSymbols.Rounded.Visibility,
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringResource(MR.strings.zoom_header),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.webtoonDoubleTapZoomEnabled,
                    title = stringResource(MR.strings.pref_double_tap_zoom),
                    icon = MaterialSymbols.Rounded.ZoomIn,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.webtoonDisableZoomOut,
                    title = stringResource(MR.strings.pref_webtoon_disable_zoom_out),
                    icon = MaterialSymbols.Rounded.ZoomOut,
                ),
            ),
        ),
    )
}

/**
 * How large the pages are, where [rotation] is the item that rotates them.
 */
@Composable
internal fun pageSizeOptions(preferences: ReaderPreferences, rotation: Item?): Preference.PreferenceGroup {
    val scaleType by preferences.imageScaleType.collectAsState()
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.page_size_header),
        preferenceItems = listOf<Item>(
            Preference.PreferenceItem.ListPreference(
                preference = preferences.imageScaleType,
                entries = ReaderPreferences.ImageScaleType.toEntries(firstValue = 1),
                title = stringResource(MR.strings.pref_image_scale_type),
                icon = MaterialSymbols.Rounded.AspectRatio,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.landscapeZoom,
                title = stringResource(MR.strings.pref_landscape_zoom),
                icon = MaterialSymbols.Rounded.ZoomIn,
                visible = scaleType == ReaderPreferences.ScaleType.FIT_SCREEN.value,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = preferences.pagePairs,
                entries = ReaderPreferences.PagePairs.entries.associateWith { stringResource(it.titleRes) },
                title = stringResource(MR.strings.pref_dual_page_view),
                icon = MaterialSymbols.Rounded.AutoStories,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.cropBorders,
                title = stringResource(MR.strings.pref_crop_borders),
                icon = MaterialSymbols.Rounded.Crop,
            ),
        ) + widePageOptions(
            split = preferences.dualPageSplitPaged,
            splitInvert = preferences.dualPageInvertPaged,
            rotate = preferences.dualPageRotateToFit,
            rotateInvert = preferences.dualPageRotateToFitInvert,
        ) + listOfNotNull(rotation),
    )
}

@Composable
internal fun stripSizeOptions(
    preferences: ReaderPreferences,
    title: String,
    rotation: Item?,
) = Preference.PreferenceGroup(
    title = title,
    preferenceItems = listOf<Item>(
        Preference.PreferenceItem.SwitchPreference(
            preference = preferences.cropBordersWebtoon,
            title = stringResource(MR.strings.pref_crop_borders),
            icon = MaterialSymbols.Rounded.Crop,
        ),
    ) + widePageOptions(
        split = preferences.dualPageSplitWebtoon,
        splitInvert = preferences.dualPageInvertWebtoon,
        rotate = preferences.dualPageRotateToFitWebtoon,
        rotateInvert = preferences.dualPageRotateToFitInvertWebtoon,
    ) + listOfNotNull(rotation),
)

@Composable
private fun widePageOptions(
    split: PreferenceData<Boolean>,
    splitInvert: PreferenceData<Boolean>,
    rotate: PreferenceData<Boolean>,
    rotateInvert: PreferenceData<Boolean>,
): List<Item> {
    val isSplit by split.collectAsState()
    val isRotated by rotate.collectAsState()
    return listOf(
        Preference.PreferenceItem.ChoicePreference(
            value = when {
                isSplit -> WidePages.SPLIT
                isRotated -> WidePages.ROTATE
                else -> WidePages.AS_THEY_ARE
            },
            entries = WidePages.entries.associateWith { stringResource(it.titleRes) },
            title = stringResource(MR.strings.pref_wide_pages),
            icon = MaterialSymbols.Rounded.MenuBook,
            onValueChanged = {
                split.set(it == WidePages.SPLIT)
                rotate.set(it == WidePages.ROTATE)
            },
        ),
        Preference.PreferenceItem.SwitchPreference(
            preference = splitInvert,
            title = stringResource(MR.strings.pref_dual_page_invert),
            subtitle = stringResource(MR.strings.pref_dual_page_invert_summary),
            visible = isSplit,
            isNested = true,
        ),
        Preference.PreferenceItem.SwitchPreference(
            preference = rotateInvert,
            title = stringResource(MR.strings.pref_page_rotate_invert),
            visible = isRotated && !isSplit,
            isNested = true,
        ),
    )
}

@Composable
internal fun screenOptions(preferences: ReaderPreferences): List<Preference> = listOf(
    lightOptions(preferences),
    backgroundOptions(preferences),
    displayOptions(preferences),
)

@Composable
private fun lightOptions(preferences: ReaderPreferences): Preference.PreferenceGroup {
    val isGrayscale by preferences.grayscale.collectAsState()
    val isInverted by preferences.invertedColors.collectAsState()
    val isFiltered by preferences.colorFilter.collectAsState()
    val systemBrightness = stringResource(MR.strings.brightness_system)
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.light_and_color_header),
        preferenceItems = listOf<Item>(
            Preference.PreferenceItem.SliderPreference(
                preference = preferences.brightness,
                valueRange = -75..100,
                steps = 0,
                title = stringResource(MR.strings.pref_brightness),
                valueText = { if (it == 0) systemBrightness else it.toString() },
                icon = MaterialSymbols.Rounded.LightMode,
            ),
            Preference.PreferenceItem.ChoicePreference(
                value = when {
                    isFiltered -> PageColors.CUSTOM
                    isGrayscale -> PageColors.GRAYSCALE
                    isInverted -> PageColors.INVERTED
                    else -> PageColors.NORMAL
                },
                entries = PageColors.entries.associateWith { stringResource(it.titleRes) },
                title = stringResource(MR.strings.pref_colors),
                icon = MaterialSymbols.Rounded.Contrast,
                onValueChanged = {
                    preferences.grayscale.set(it == PageColors.GRAYSCALE)
                    preferences.invertedColors.set(it == PageColors.INVERTED)
                    preferences.colorFilter.set(it == PageColors.CUSTOM)
                },
            ),
        ) + FilterChannel.entries.map { channel ->
            val title = stringResource(channel.titleRes)
            Preference.PreferenceItem.CustomPreference(title, visible = isFiltered) {
                val color by preferences.colorFilterValue.collectAsState()
                SliderItem(
                    value = (color ushr channel.shift) and 0xFF,
                    valueRange = 0..255,
                    steps = 0,
                    label = title,
                    isNested = true,
                    onChange = { value ->
                        preferences.colorFilterValue.getAndSet {
                            (it and (0xFF shl channel.shift).inv()) or (value shl channel.shift)
                        }
                    },
                )
            }
        } + Preference.PreferenceItem.ListPreference(
            preference = preferences.colorFilterMode,
            entries = ReaderPreferences.ColorFilterMode
                .mapIndexed { index, (titleRes, _) -> index to stringResource(titleRes) }
                .toMap(),
            title = stringResource(MR.strings.pref_color_filter_mode),
            visible = isFiltered,
            isNested = true,
        ),
    )
}

@Composable
private fun backgroundOptions(preferences: ReaderPreferences): Preference.PreferenceGroup {
    val theme by preferences.readerTheme.collectAsState()
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.pref_reader_theme),
        preferenceItems = listOf(
            Preference.PreferenceItem.PicturePreference(
                value = theme,
                choices = listOf(
                    PictureChoice(1, stringResource(MR.strings.black_background)) {
                        drawPageOn(Color.Black, it)
                    },
                    PictureChoice(2, stringResource(MR.strings.gray_background)) {
                        drawPageOn(ReaderGray, it)
                    },
                    PictureChoice(0, stringResource(MR.strings.white_background)) {
                        drawPageOn(Color.White, it)
                    },
                    PictureChoice(3, stringResource(MR.strings.automatic_background)) {
                        drawPageOn(ReaderGray, it)
                        clipRect(left = size.width / 2) { drawPageOn(Color.White, it) }
                    },
                ),
                title = stringResource(MR.strings.pref_reader_theme),
                onValueChanged = { preferences.readerTheme.set(it) },
            ),
        ),
    )
}

@Composable
private fun displayOptions(preferences: ReaderPreferences): Preference.PreferenceGroup {
    val isFullscreen by preferences.fullscreen.collectAsState()
    val isFlashing by preferences.flashOnPageChange.collectAsState()
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.pref_category_display),
        preferenceItems = listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.showPageNumber,
                title = stringResource(MR.strings.pref_show_page_number),
                icon = MaterialSymbols.Rounded.Numbers,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.fullscreen,
                title = stringResource(MR.strings.pref_fullscreen),
                icon = MaterialSymbols.Rounded.Fullscreen,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.drawUnderCutout,
                title = stringResource(MR.strings.pref_cutout_short),
                visible = LocalView.current.hasDisplayCutout() && isFullscreen,
                isNested = true,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.keepScreenOn,
                title = stringResource(MR.strings.pref_keep_screen_on),
                icon = MaterialSymbols.Rounded.Mobile,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.flashOnPageChange,
                title = stringResource(MR.strings.pref_flash_page),
                subtitle = stringResource(MR.strings.pref_flash_page_summ),
                icon = MaterialSymbols.Rounded.FlashOn,
            ),
            Preference.PreferenceItem.SliderPreference(
                preference = preferences.flashDurationMillis,
                valueRange = ReaderPreferences.MILLI_CONVERSION.let { it..it * 15 step it },
                title = stringResource(MR.strings.pref_flash_duration),
                valueText = { stringResource(MR.strings.pref_flash_duration_summary, it) },
                visible = isFlashing,
                isNested = true,
            ),
            Preference.PreferenceItem.SliderPreference(
                preference = preferences.flashPageInterval,
                valueRange = 1..10,
                title = stringResource(MR.strings.pref_flash_page_interval),
                valueText = { pluralStringResource(MR.plurals.pref_pages, it, it) },
                visible = isFlashing,
                isNested = true,
            ),
            Preference.PreferenceItem.ListPreference(
                preference = preferences.flashColor,
                entries = mapOf(
                    ReaderPreferences.FlashColor.BLACK to stringResource(MR.strings.pref_flash_style_black),
                    ReaderPreferences.FlashColor.WHITE to stringResource(MR.strings.pref_flash_style_white),
                    ReaderPreferences.FlashColor.WHITE_BLACK to
                        stringResource(MR.strings.pref_flash_style_white_black),
                ),
                title = stringResource(MR.strings.pref_flash_with),
                visible = isFlashing,
                isNested = true,
            ),
        ),
    )
}

/**
 * Where to tap in [readingMode], under a [title] that tells the colors.
 */
@Composable
internal fun tapZoneOptions(
    title: String,
    readingMode: ReadingMode,
    mode: PreferenceData<Int>,
    inverted: PreferenceData<ReaderPreferences.TappingInvertMode>,
): Preference.PreferenceGroup {
    val selected by mode.collectAsState()
    val invertMode by inverted.collectAsState()
    return Preference.PreferenceGroup(
        title = title,
        preferenceItems = listOf(
            Preference.PreferenceItem.PicturePreference(
                value = selected,
                choices = ReaderPreferences.NavigationMode.entries.map { zones ->
                    val navigation = NavigationSettings(zones, invertMode).navigator(readingMode)
                    PictureChoice(zones.value, stringResource(ReaderPreferences.TapZones[zones.value])) {
                        drawTapZones(navigation)
                    }
                },
                title = stringResource(MR.strings.pref_viewer_nav),
                columns = 3,
                onValueChanged = { mode.set(it) },
            ),
            Preference.PreferenceItem.ListPreference(
                preference = inverted,
                entries = ReaderPreferences.TappingInvertMode.entries.associateWith { stringResource(it.titleRes) },
                title = stringResource(MR.strings.pref_read_with_tapping_inverted),
                icon = MaterialSymbols.Rounded.SwapHoriz,
                visible = selected != ReaderPreferences.NavigationMode.DISABLED.value,
            ),
        ),
    )
}

/**
 * @param sliders where the page slider is, by the title of each place it's chosen for.
 */
@Composable
internal fun barOptions(
    preferences: ReaderPreferences,
    sliders: List<Pair<String, PreferenceData<ReaderPreferences.PageSliderPosition>>>,
): Preference.PreferenceGroup {
    val hasVolumeKeys by preferences.readWithVolumeKeys.collectAsState()
    val positions = sliders.map { (_, preference) -> preference.collectAsState().value }
    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.buttons_and_bars_header),
        preferenceItems = sliders.map { (title, preference) ->
            Preference.PreferenceItem.ListPreference(
                preference = preference,
                entries = ReaderPreferences.PageSliderPosition.entries.associateWith { stringResource(it.titleRes) },
                title = title,
                icon = MaterialSymbols.Rounded.LinearScale,
            )
        } + listOf<Item>(
            Preference.PreferenceItem.SliderPreference(
                preference = preferences.verticalNavigatorHeight,
                valueRange = 65..100,
                steps = 6,
                title = stringResource(MR.strings.pref_vertical_navigator_height),
                icon = MaterialSymbols.Rounded.Height,
                visible = positions.any { it != ReaderPreferences.PageSliderPosition.BOTTOM },
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.readWithLongTap,
                title = stringResource(MR.strings.pref_read_with_long_tap),
                icon = MaterialSymbols.Rounded.TouchLong,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.readWithVolumeKeys,
                title = stringResource(MR.strings.pref_read_with_volume_keys),
                icon = MaterialSymbols.Rounded.VolumeUp,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.readWithVolumeKeysInverted,
                title = stringResource(MR.strings.pref_read_with_volume_keys_inverted),
                visible = hasVolumeKeys,
                isNested = true,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.pageTransitions,
                title = stringResource(MR.strings.pref_page_transitions),
                icon = MaterialSymbols.Rounded.Animation,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.alwaysShowIssueTransition,
                title = stringResource(MR.strings.pref_always_show_issue_transition),
                icon = MaterialSymbols.Rounded.SkipNext,
            ),
        ),
    )
}

/** Draws a line through [points], given as fractions of the picture, with a tip at its end. */
private fun DrawScope.drawArrow(color: Color, points: List<Offset>) {
    val scaled = points.map { Offset(it.x * size.width, it.y * size.height) }
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val end = scaled.last()
    val back = (scaled[scaled.lastIndex - 1] - end).let { it / it.getDistance() } * 5.dp.toPx()
    val side = Offset(-back.y, back.x)
    val line = Path().apply {
        moveTo(scaled.first().x, scaled.first().y)
        scaled.drop(1).forEach { lineTo(it.x, it.y) }
        moveTo(end.x + back.x + side.x, end.y + back.y + side.y)
        lineTo(end.x, end.y)
        lineTo(end.x + back.x - side.x, end.y + back.y - side.y)
    }
    drawPath(line, color, style = stroke)
}

private fun DrawScope.drawPath(path: ZoomPath, colors: PictureColors) {
    drawLine(colors.line.copy(alpha = 0.3f), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height))
    drawLine(colors.line.copy(alpha = 0.3f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2))
    // Four parts of a page twice as large as what is shown of it
    val view = Size(0.5f, 0.5f)
    val page = Size(1f, 1f)
    val start = listOf(Offset(0.25f, 0.25f), Offset(0.75f, 0.25f)).first {
        path.move(it, view, page, forward = false) ==
            null
    }
    val parts = generateSequence(start) { path.move(it, view, page, forward = true) }.toList()
    drawArrow(colors.shape, parts)
}

private fun DrawScope.drawPageOn(background: Color, colors: PictureColors) {
    drawRect(background)
    val inset = Offset(size.width * 0.16f, size.height * 0.24f)
    drawRect(colors.shape, inset, Size(size.width - 2 * inset.x, size.height - 2 * inset.y))
}

private fun DrawScope.drawTapZones(navigation: ViewerNavigation) {
    // The first one that is tapped counts, so it goes on top
    navigation.getRegions().asReversed().forEach {
        val color = when (navigation.actionOf(it.type)) {
            ViewerNavigation.Action.FORWARD -> ViewerNavigation.NavigationRegion.NEXT.color
            ViewerNavigation.Action.BACKWARD -> ViewerNavigation.NavigationRegion.PREV.color
            ViewerNavigation.Action.MENU -> return@forEach
        }
        drawRect(
            color = color.copy(alpha = 1f),
            topLeft = Offset(it.rect.left * size.width, it.rect.top * size.height),
            size = Size(it.rect.width * size.width, it.rect.height * size.height),
        )
    }
}

@Composable
private fun List<StringResource>.toEntries(firstValue: Int): Map<Int, String> =
    mapIndexed { index, titleRes -> firstValue + index to stringResource(titleRes) }.toMap()

private enum class WholePage(val titleRes: StringResource, val isFirst: Boolean, val isAfter: Boolean) {
    NEVER(MR.strings.whole_page_never, isFirst = false, isAfter = false),
    FIRST(MR.strings.whole_page_first, isFirst = true, isAfter = false),
    AFTER(MR.strings.whole_page_after, isFirst = false, isAfter = true),
    FIRST_AND_AFTER(MR.strings.whole_page_first_and_after, isFirst = true, isAfter = true),
}

private enum class WidePages(val titleRes: StringResource) {
    AS_THEY_ARE(MR.strings.wide_pages_as_they_are),
    SPLIT(MR.strings.wide_pages_split),
    ROTATE(MR.strings.wide_pages_rotate),
}

private enum class PageColors(val titleRes: StringResource) {
    NORMAL(MR.strings.colors_normal),
    GRAYSCALE(MR.strings.pref_grayscale),
    INVERTED(MR.strings.pref_inverted_colors),
    CUSTOM(MR.strings.pref_custom_color_filter),
}

private enum class FilterChannel(val titleRes: StringResource, val shift: Int) {
    RED(MR.strings.color_filter_r_value, 16),
    GREEN(MR.strings.color_filter_g_value, 8),
    BLUE(MR.strings.color_filter_b_value, 0),
    ALPHA(MR.strings.color_filter_a_value, 24),
}

private val ReaderGray = Color(0xFF202125)
