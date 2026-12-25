package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.ui.reader.setting.ReaderPreferences

/**
 * Settings every paged viewer uses.
 */
data class PagedSettings(
    val page: Page,
    val tapThroughZoomed: Boolean,
    val zoomPath: ZoomPath,
    val zoomPathRightToLeft: ZoomPath,
    val navigation: NavigationSettings,
) {

    /**
     * What the pages are made with, so a change remakes them.
     */
    data class Page(
        val imageScaleType: ReaderPreferences.ScaleType,
        val zoomStart: ReaderPreferences.ZoomStartType,
        val cropBorders: Boolean,
        val landscapeZoom: Boolean,
    )
}
