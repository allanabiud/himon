package app.himon.ui.reader.setting

import android.graphics.Color
import android.os.Build
import androidx.compose.ui.graphics.BlendMode
import app.himon.core.common.preference.Preference
import app.himon.core.common.preference.PreferenceStore
import app.himon.core.common.preference.getEnum
import app.himon.i18n.MR
import app.himon.ui.reader.viewer.GuidedCare
import app.himon.ui.reader.viewer.ZoomPath
import app.himon.ui.reader.viewer.webgpu.WebGpuShader
import app.himon.ui.reader.viewer.webgpu.WebGpuShaders
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
class ReaderPreferences(
    preferenceStore: PreferenceStore,
) {

    // region General

    val pageTransitions: Preference<Boolean> = preferenceStore.getBoolean("pref_enable_transitions_key", true)

    val loadAheadOnlyOverWifi: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_reader_load_ahead_only_over_wifi",
        true,
    )

    val flashOnPageChange: Preference<Boolean> = preferenceStore.getBoolean("pref_reader_flash", false)

    val flashDurationMillis: Preference<Int> = preferenceStore.getInt("pref_reader_flash_duration", MILLI_CONVERSION)

    val flashPageInterval: Preference<Int> = preferenceStore.getInt("pref_reader_flash_interval", 1)

    val flashColor: Preference<FlashColor> = preferenceStore.getEnum("pref_reader_flash_mode", FlashColor.BLACK)

    val doubleTapAnimSpeed: Preference<Int> = preferenceStore.getInt("pref_double_tap_anim_speed", 500)

    val showPageNumber: Preference<Boolean> = preferenceStore.getBoolean("pref_show_page_number_key", true)

    val pageSliderPaged: Preference<PageSliderPosition> = preferenceStore.getEnum(
        "reader_page_slider",
        PageSliderPosition.BOTTOM,
    )

    val pageSliderStrip: Preference<PageSliderPosition> = preferenceStore.getEnum(
        "reader_page_slider_strip",
        PageSliderPosition.BOTTOM,
    )

    fun pageSliderPosition(readingMode: ReadingMode): Preference<PageSliderPosition> =
        if (readingMode.type is ReadingMode.ViewerType.Webtoon) pageSliderStrip else pageSliderPaged

    val verticalNavigatorHeight: Preference<Int> = preferenceStore.getInt(
        "pref_vertical_navigator_height",
        65,
    )

    val showReadingMode: Preference<Boolean> = preferenceStore.getBoolean("pref_show_reading_mode", true)

    val fullscreen: Preference<Boolean> = preferenceStore.getBoolean("fullscreen", true)

    val drawUnderCutout: Preference<Boolean> = preferenceStore.getBoolean("cutout_short", true)

    val keepScreenOn: Preference<Boolean> = preferenceStore.getBoolean("pref_keep_screen_on_key", false)

    val defaultReadingMode: Preference<Int> = preferenceStore.getInt(
        "pref_default_reading_mode_key",
        ReadingMode.LEFT_TO_RIGHT.flagValue,
    )

    val defaultOrientationType: Preference<Int> = preferenceStore.getInt(
        "pref_default_orientation_type_key",
        ReaderOrientation.FREE.flagValue,
    )

    val webtoonDoubleTapZoomEnabled: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_enable_double_tap_zoom_webtoon",
        true,
    )

    val imageScaleType: Preference<Int> = preferenceStore.getInt("pref_image_scale_type_key", 1)

    val zoomStart: Preference<Int> = preferenceStore.getInt("pref_zoom_start_key", 1)

    val readerTheme: Preference<Int> = preferenceStore.getInt("pref_reader_theme_key", 1)

    val alwaysShowIssueTransition: Preference<Boolean> = preferenceStore.getBoolean(
        "always_show_issue_transition",
        true,
    )

    val cropBorders: Preference<Boolean> = preferenceStore.getBoolean("crop_borders", false)

    val tapThroughZoomed: Preference<Boolean> = preferenceStore.getBoolean("navigate_pan", true)

    val zoomPath: Preference<ZoomPath> = preferenceStore.getEnum("zoom_path", ZoomPath.ACROSS_FROM_LEFT)

    val zoomPathRightToLeft: Preference<ZoomPath> = preferenceStore.getEnum(
        "zoom_path_right_to_left",
        ZoomPath.ACROSS_FROM_RIGHT,
    )

    val showFilmstrip: Preference<Boolean> = preferenceStore.getBoolean("reader_filmstrip", false)

    val landscapeZoom: Preference<Boolean> = preferenceStore.getBoolean("landscape_zoom", true)

    val cropBordersWebtoon: Preference<Boolean> = preferenceStore.getBoolean("crop_borders_webtoon", false)

    val webtoonSidePadding: Preference<Int> = preferenceStore.getInt("webtoon_side_padding", WEBTOON_PADDING_MIN)

    val readerHideThreshold: Preference<ReaderHideThreshold> = preferenceStore.getEnum(
        "reader_hide_threshold",
        ReaderHideThreshold.LOW,
    )

    val folderPerSeries: Preference<Boolean> = preferenceStore.getBoolean("create_folder_per_series", false)

    val skipRead: Preference<Boolean> = preferenceStore.getBoolean("skip_read", false)

    val skipFiltered: Preference<Boolean> = preferenceStore.getBoolean("skip_filtered", true)

    val skipDupe: Preference<Boolean> = preferenceStore.getBoolean("skip_dupe", false)

    val webtoonDisableZoomOut: Preference<Boolean> = preferenceStore.getBoolean("webtoon_disable_zoom_out", false)

    // endregion

    // region Guided reading

    val guidedReading: Preference<Boolean> = preferenceStore.getBoolean("guided_reading", false)

    val guidedCare: Preference<GuidedCare> = preferenceStore.getEnum("guided_care", GuidedCare.CAREFUL)

    val guidedSpace: Preference<Int> = preferenceStore.getInt("guided_space", 5)

    val guidedDim: Preference<Int> = preferenceStore.getInt("guided_dim", 75)

    val guidedDimColor: Preference<DimColor> = preferenceStore.getEnum("guided_dim_color", DimColor.BLACK)

    val guidedCenterPanels: Preference<Boolean> = preferenceStore.getBoolean("guided_center_panels", true)

    val guidedMoveThroughText: Preference<Boolean> = preferenceStore.getBoolean("guided_move_through_text", false)

    val guidedPanelBeforeText: Preference<Boolean> = preferenceStore.getBoolean("guided_panel_before_text", false)

    val guidedPanelAfterText: Preference<Boolean> = preferenceStore.getBoolean("guided_panel_after_text", true)

    val guidedWholePageFirst: Preference<Boolean> = preferenceStore.getBoolean("guided_whole_page_first", false)

    val guidedWholePageAfter: Preference<Boolean> = preferenceStore.getBoolean("guided_whole_page_after", false)

    // endregion

    // region Split two-page spread

    val dualPageSplitPaged: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_split", false)

    val dualPageInvertPaged: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_invert", false)

    val dualPageSplitWebtoon: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_split_webtoon", false)

    val dualPageInvertWebtoon: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_invert_webtoon", false)

    val dualPageRotateToFit: Preference<Boolean> = preferenceStore.getBoolean("pref_dual_page_rotate", false)

    val dualPageRotateToFitInvert: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert",
        false,
    )

    val dualPageRotateToFitWebtoon: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_webtoon",
        false,
    )

    val dualPageRotateToFitInvertWebtoon: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_dual_page_rotate_invert_webtoon",
        false,
    )

    val dualPageView: Preference<DualPageView> = preferenceStore.getEnum(
        "pref_dual_page_view",
        DualPageView.NEVER,
    )

    // endregion

    // region Color filter

    /**
     * From 1 to 100 sets that brightness, and from -75 to -1 the lowest one with the page darkened. 0 leaves it to the
     * system.
     */
    val brightness: Preference<Int> = preferenceStore.getInt("custom_brightness_value", 0)

    val colorFilter: Preference<Boolean> = preferenceStore.getBoolean("pref_color_filter_key", false)

    val colorFilterValue: Preference<Int> = preferenceStore.getInt("color_filter_value", 0)

    val colorFilterMode: Preference<Int> = preferenceStore.getInt("color_filter_mode", 0)

    val grayscale: Preference<Boolean> = preferenceStore.getBoolean("pref_grayscale", false)

    val invertedColors: Preference<Boolean> = preferenceStore.getBoolean("pref_inverted_colors", false)

    // endregion

    // region Controls

    val readWithLongTap: Preference<Boolean> = preferenceStore.getBoolean("reader_long_tap", true)

    val readWithVolumeKeys: Preference<Boolean> = preferenceStore.getBoolean("reader_volume_keys", false)

    val readWithVolumeKeysInverted: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_volume_keys_inverted",
        false,
    )

    val navigationModePager: Preference<Int> = preferenceStore.getInt("reader_navigation_mode_pager", 0)

    val navigationModeWebtoon: Preference<Int> = preferenceStore.getInt("reader_navigation_mode_webtoon", 0)

    val pagerNavInverted: Preference<TappingInvertMode> = preferenceStore.getEnum(
        "reader_tapping_inverted",
        TappingInvertMode.NONE,
    )

    val webtoonNavInverted: Preference<TappingInvertMode> = preferenceStore.getEnum(
        "reader_tapping_inverted_webtoon",
        TappingInvertMode.NONE,
    )

    val showNavigationOverlayNewUser: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_navigation_overlay_new_user",
        true,
    )

    val showNavigationOverlayOnStart: Preference<Boolean> = preferenceStore.getBoolean(
        "reader_navigation_overlay_on_start",
        false,
    )

    // endregion

    // region WebGpu

    val transitionAnimation: Preference<TransitionAnimation> =
        preferenceStore.getEnum("webgpu_transition_animation", TransitionAnimation.BASIC)

    val transitionAnimationDual: Preference<TransitionAnimation> =
        preferenceStore.getEnum("webgpu_dual_transition_animation", TransitionAnimation.BASIC)

    val cutoutMode: Preference<CutoutMode> = preferenceStore.getEnum("webgpu_cutout_mode", CutoutMode.AVOID)

    val cutoutModeDual: Preference<CutoutMode> = preferenceStore.getEnum("webgpu_dual_cutout_mode", CutoutMode.IGNORE)

    val continuousMinWidth: Preference<Int> = preferenceStore.getInt("webgpu_continuous_minwidth", 100)

    val continuousGap: Preference<Int> = preferenceStore.getInt("webgpu_continuous_gap", 10)

    val fastRenderingOnly: Preference<Boolean> = preferenceStore.getBoolean("webgpu_fast_rendering_only", false)

    val holdUntilFinal: Preference<Boolean> = preferenceStore.getBoolean("webgpu_hold_until_final", false)

    val cropInsteadOfZoom: Preference<Boolean> = preferenceStore.getBoolean("webgpu_crop_instead_of_zoom", false)

    val disableDoubleTapGestures: Preference<Boolean> =
        preferenceStore.getBoolean("webgpu_disable_double_tap_gestures", false)

    /** In run order. */
    val imageFilters: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_image_filters",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** In run order. */
    val tileFilters: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_tile_filters",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** At most one; none for the default. */
    val upscaler: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_upscaler",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    /** At most one; none for the default. */
    val downscaler: Preference<List<WebGpuShader>> = preferenceStore.getObjectFromString(
        "webgpu_downscaler",
        emptyList(),
        WebGpuShaders::serialize,
        WebGpuShaders::deserialize,
    )

    // endregion

    enum class PageSliderPosition(val titleRes: StringResource) {
        BOTTOM(MR.strings.page_slider_bottom),
        LEFT(MR.strings.page_slider_left),
        RIGHT(MR.strings.page_slider_right),
    }

    enum class FlashColor {
        BLACK,
        WHITE,
        WHITE_BLACK,
    }

    enum class DimColor(val titleRes: StringResource, val color: Int) {
        BLACK(MR.strings.black_background, Color.BLACK),
        GRAY(MR.strings.gray_background, Color.GRAY),
        WHITE(MR.strings.white_background, Color.WHITE),
    }

    enum class TappingInvertMode(
        val titleRes: StringResource,
        val shouldInvertHorizontal: Boolean = false,
        val shouldInvertVertical: Boolean = false,
    ) {
        NONE(MR.strings.tapping_inverted_none),
        HORIZONTAL(
            MR.strings.tapping_inverted_horizontal,
            shouldInvertHorizontal = true,
        ),
        VERTICAL(
            MR.strings.tapping_inverted_vertical,
            shouldInvertVertical = true,
        ),
        BOTH(MR.strings.tapping_inverted_both, shouldInvertHorizontal = true, shouldInvertVertical = true),
    }

    /**
     * The [readerTheme] preference, stored as its [value].
     */
    enum class ReaderTheme(val value: Int) {
        WHITE(0),
        BLACK(1),
        GRAY(2),
        AUTOMATIC(3),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: BLACK
        }
    }

    /**
     * The [imageScaleType] preference, stored as its [value], which is also the scale type the image view takes.
     */
    enum class ScaleType(val value: Int) {
        FIT_SCREEN(1),
        STRETCH(2),
        FIT_WIDTH(3),
        FIT_HEIGHT(4),
        ORIGINAL_SIZE(5),
        SMART_FIT(6),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: FIT_SCREEN
        }
    }

    /**
     * The [zoomStart] preference, stored as its [value].
     */
    enum class ZoomStartType(val value: Int) {
        AUTOMATIC(1),
        LEFT(2),
        RIGHT(3),
        CENTER(4),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: CENTER
        }
    }

    /**
     * The [navigationModePager] and [navigationModeWebtoon] preferences, stored as their [value].
     */
    enum class NavigationMode(val value: Int) {
        DEFAULT(0),
        L_SHAPED(1),
        KINDLISH(2),
        EDGE(3),
        RIGHT_AND_LEFT(4),
        DISABLED(5),
        ;

        companion object {
            fun fromValue(value: Int) = entries.find { it.value == value } ?: DEFAULT
        }
    }

    enum class ReaderHideThreshold(val threshold: Int) {
        HIGHEST(5),
        HIGH(13),
        LOW(31),
        LOWEST(47),
    }

    enum class TransitionAnimation(val titleRes: StringResource) {
        BASIC(MR.strings.transition_animation_basic),
        FLIP(MR.strings.transition_animation_flip),
        FLIP_LEFT(MR.strings.transition_animation_flip_left),
        FLIP_RIGHT(
            MR.strings.transition_animation_flip_right,
        ),
        STACK_LEFT(MR.strings.transition_animation_stack_left),
        STACK_RIGHT(MR.strings.transition_animation_stack_right),
        STACK_UP(
            MR.strings.transition_animation_stack_up,
        ),
        STACK_DOWN(MR.strings.transition_animation_stack_down),
        SPHERE(MR.strings.transition_animation_sphere),
        CUBE_INSIDE(
            MR.strings.transition_animation_cube_inside,
        ),
        CUBE_OUTSIDE(MR.strings.transition_animation_cube_outside),
        FADE(MR.strings.transition_animation_fade),
        FADE_WHITE(
            MR.strings.transition_animation_fade_white,
        ),
        NONE(MR.strings.transition_animation_none),
    }

    enum class CutoutMode(val titleRes: StringResource) {
        IGNORE(MR.strings.cutout_mode_ignore),
        AVOID(MR.strings.cutout_mode_avoid),
        SHIFT(MR.strings.cutout_mode_shift),
    }

    enum class DualPageView(val titleRes: StringResource) {
        NEVER(MR.strings.dual_page_view_never),
        ALWAYS(MR.strings.dual_page_view_always),
        WIDE(MR.strings.dual_page_view_wide),
    }

    companion object {
        val GUIDED_SPACE_RANGE = 0..25
        val GUIDED_DIM_RANGE = 0..100

        /** Steps between the ends of [GUIDED_DIM_RANGE], every 5%. */
        const val GUIDED_DIM_STEPS = 19

        const val WEBTOON_PADDING_MIN = 0
        const val WEBTOON_PADDING_MAX = 25

        const val MILLI_CONVERSION = 100

        val TapZones = listOf(
            MR.strings.label_default,
            MR.strings.l_nav,
            MR.strings.kindlish_nav,
            MR.strings.edge_nav,
            MR.strings.right_and_left_nav,
            MR.strings.disabled_nav,
        )

        val ImageScaleType = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_stretch,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
            MR.strings.scale_type_smart_fit,
        )

        val ImageScaleTypeWebGpuViewer = listOf(
            MR.strings.scale_type_fit_screen,
            MR.strings.scale_type_fit_width,
            MR.strings.scale_type_fit_height,
            MR.strings.scale_type_original_size,
        )

        val ZoomStart = listOf(
            MR.strings.zoom_start_automatic,
            MR.strings.zoom_start_left,
            MR.strings.zoom_start_right,
            MR.strings.zoom_start_center,
        )

        val ColorFilterMode = buildList {
            addAll(
                listOf(
                    MR.strings.label_default to BlendMode.SrcOver,
                    MR.strings.filter_mode_multiply to BlendMode.Modulate,
                    MR.strings.filter_mode_screen to BlendMode.Screen,
                ),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                addAll(
                    listOf(
                        MR.strings.filter_mode_overlay to BlendMode.Overlay,
                        MR.strings.filter_mode_lighten to BlendMode.Lighten,
                        MR.strings.filter_mode_darken to BlendMode.Darken,
                    ),
                )
            }
        }
    }
}
