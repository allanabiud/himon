package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.i18n.MR
import dev.icerock.moko.resources.StringResource

/**
 * Settings of reading a page panel by panel.
 */
data class GuidedSettings(
    val isEnabled: Boolean,
    val care: GuidedCare,
    val spacePercent: Int,
    val dimPercent: Int,
    val dimColor: Int,
    val centerPanels: Boolean,
    val moveThroughText: Boolean,
    val panelBeforeText: Boolean,
    val panelAfterText: Boolean,
    val wholePageFirst: Boolean,
    val wholePageAfter: Boolean,
)

/**
 * Which pages to show whole rather than risk focusing on something that isn't a panel.
 */
enum class GuidedCare(val titleRes: StringResource) {
    CAREFUL(MR.strings.guided_care_careful),
    BALANCED(MR.strings.guided_care_balanced),
    EVERY_PANEL(MR.strings.guided_care_every_panel),
}
