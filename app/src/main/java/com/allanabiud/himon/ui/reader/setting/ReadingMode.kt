package com.allanabiud.himon.ui.reader.setting

import androidx.compose.ui.graphics.vector.ImageVector
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.custommaterialsymbols.CustomMaterialSymbols
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.ReaderLeftToRight
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.ReaderLongStrip
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.ReaderLongStripGaps
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.ReaderRightToLeft
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.ReaderVertical
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.MobileGear
import com.allanabiud.himon.source.model.ReadingDirection
import com.allanabiud.himon.ui.reader.ReaderActivity
import com.allanabiud.himon.ui.reader.viewer.Viewer
import com.allanabiud.himon.ui.reader.viewer.pager.L2RPagerViewer
import com.allanabiud.himon.ui.reader.viewer.pager.R2LPagerViewer
import com.allanabiud.himon.ui.reader.viewer.pager.VerticalPagerViewer
import com.allanabiud.himon.ui.reader.viewer.webtoon.WebtoonViewer
import dev.icerock.moko.resources.StringResource

enum class ReadingMode(
    val stringRes: StringResource,
    val icon: ImageVector,
    val flagValue: Int,
    val direction: Direction? = null,
    val type: ViewerType? = null,
) {
    DEFAULT(MR.strings.label_default, MaterialSymbols.Rounded.MobileGear, 0x00000000),
    LEFT_TO_RIGHT(
        MR.strings.left_to_right_viewer,
        CustomMaterialSymbols.Rounded.ReaderLeftToRight,
        0x00000001,
        Direction.Horizontal,
        ViewerType.Pager,
    ),
    RIGHT_TO_LEFT(
        MR.strings.right_to_left_viewer,
        CustomMaterialSymbols.Rounded.ReaderRightToLeft,
        0x00000002,
        Direction.Horizontal,
        ViewerType.Pager,
    ),
    VERTICAL(
        MR.strings.vertical_viewer,
        CustomMaterialSymbols.Rounded.ReaderVertical,
        0x00000003,
        Direction.Vertical,
        ViewerType.Pager,
    ),
    WEBTOON(
        MR.strings.webtoon_viewer,
        CustomMaterialSymbols.Rounded.ReaderLongStrip,
        0x00000004,
        Direction.Vertical,
        ViewerType.Webtoon,
    ),
    CONTINUOUS_VERTICAL(
        MR.strings.vertical_plus_viewer,
        CustomMaterialSymbols.Rounded.ReaderLongStripGaps,
        0x00000005,
        Direction.Vertical,
        ViewerType.Webtoon,
    ),
    ;

    /** The default mode for a series that is meant to be read in [direction], if its source says so. */
    fun adaptTo(direction: ReadingDirection?): ReadingMode = when (direction) {
        ReadingDirection.RIGHT_TO_LEFT -> RIGHT_TO_LEFT
        ReadingDirection.LONG_STRIP -> if (type is ViewerType.Webtoon) this else WEBTOON
        // Any other mode suits these too
        ReadingDirection.LEFT_TO_RIGHT -> if (this == RIGHT_TO_LEFT) LEFT_TO_RIGHT else this
        null -> this
    }

    companion object {
        const val MASK = 0x00000007

        fun fromPreference(preference: Int?): ReadingMode = entries.find { it.flagValue == preference } ?: DEFAULT

        fun isPagerType(preference: Int): Boolean {
            val mode = fromPreference(preference)
            return mode.type is ViewerType.Pager
        }

        fun toViewer(preference: Int?, activity: ReaderActivity): Viewer {
            return when (fromPreference(preference)) {
                LEFT_TO_RIGHT -> L2RPagerViewer(activity)
                RIGHT_TO_LEFT -> R2LPagerViewer(activity)
                VERTICAL -> VerticalPagerViewer(activity)
                WEBTOON -> WebtoonViewer(activity)
                CONTINUOUS_VERTICAL -> WebtoonViewer(activity, isContinuous = false)
                DEFAULT -> throw IllegalStateException("Preference value must be resolved: $preference")
            }
        }
    }

    sealed interface Direction {
        data object Horizontal : Direction
        data object Vertical : Direction
    }

    sealed interface ViewerType {
        data object Pager : ViewerType
        data object Webtoon : ViewerType
    }
}
