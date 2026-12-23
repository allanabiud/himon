package app.himon.ui.reader.viewer.webtoon

import app.himon.ui.reader.viewer.DualPageSettings
import app.himon.ui.reader.viewer.NavigationSettings

/**
 * Settings only the webtoon viewers use.
 */
data class SimpleLongStripSettings(
    val page: Page,
    val doubleTapZoom: Boolean,
    val navigation: NavigationSettings,
) {

    /**
     * What the pages are made with, so a change remakes them.
     */
    data class Page(
        val sidePadding: Int,
        override val dualPageSplit: Boolean,
        override val dualPageInvert: Boolean,
        override val dualPageRotateToFit: Boolean,
        override val dualPageRotateToFitInvert: Boolean,
    ) : DualPageSettings
}
