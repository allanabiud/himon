package app.himon.ui.reader.viewer

import app.himon.ui.reader.setting.ReaderPreferences
import app.himon.ui.reader.setting.ReadingMode
import app.himon.ui.reader.viewer.ReaderPageImageView.ZoomStartPosition
import app.himon.ui.reader.viewer.navigation.DisabledNavigation
import app.himon.ui.reader.viewer.navigation.EdgeNavigation
import app.himon.ui.reader.viewer.navigation.KindlishNavigation
import app.himon.ui.reader.viewer.navigation.LNavigation
import app.himon.ui.reader.viewer.navigation.RightAndLeftNavigation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * A viewer's tap zones, as the preferences store them.
 */
data class NavigationSettings(
    val mode: ReaderPreferences.NavigationMode,
    val inverted: ReaderPreferences.TappingInvertMode,
) {

    fun navigator(readingMode: ReadingMode): ViewerNavigation {
        val isReversed = readingMode == ReadingMode.RIGHT_TO_LEFT
        return when (mode) {
            ReaderPreferences.NavigationMode.DEFAULT ->
                if (readingMode.direction == ReadingMode.Direction.Vertical) {
                    LNavigation(inverted, isReversed)
                } else {
                    RightAndLeftNavigation(inverted, isReversed)
                }
            ReaderPreferences.NavigationMode.L_SHAPED -> LNavigation(inverted, isReversed)
            ReaderPreferences.NavigationMode.KINDLISH -> KindlishNavigation(inverted, isReversed)
            ReaderPreferences.NavigationMode.EDGE -> EdgeNavigation(inverted, isReversed)
            ReaderPreferences.NavigationMode.RIGHT_AND_LEFT -> RightAndLeftNavigation(inverted, isReversed)
            ReaderPreferences.NavigationMode.DISABLED -> DisabledNavigation(inverted, isReversed)
        }
    }
}

/**
 * Where a page starts zoomed for this setting, where [auto] is what automatic means for the viewer.
 */
fun ReaderPreferences.ZoomStartType.position(auto: ZoomStartPosition): ZoomStartPosition {
    return when (this) {
        ReaderPreferences.ZoomStartType.AUTOMATIC -> auto
        ReaderPreferences.ZoomStartType.LEFT -> ZoomStartPosition.LEFT
        ReaderPreferences.ZoomStartType.RIGHT -> ZoomStartPosition.RIGHT
        ReaderPreferences.ZoomStartType.CENTER -> ZoomStartPosition.CENTER
    }
}

/**
 * Runs [action] in [scope] with each value and the one before it, null for the first, so a viewer applies a change
 * in one place by comparing the parts it reacts to.
 */
fun <T : Any> Flow<T>.collectChanges(scope: CoroutineScope, action: (old: T?, new: T) -> Unit) {
    scope.launch {
        var old: T? = null
        collect {
            action(old, it)
            old = it
        }
    }
}
