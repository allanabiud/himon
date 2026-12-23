package app.himon.ui.reader.viewer

/**
 * Settings of reading a page panel by panel.
 */
data class GuidedSettings(
    val isEnabled: Boolean,
    val spacePercent: Int,
    val dimPercent: Int,
    val dimColor: Int,
    val centerPanels: Boolean,
    val wholePageFirst: Boolean,
    val wholePageAfter: Boolean,
)
