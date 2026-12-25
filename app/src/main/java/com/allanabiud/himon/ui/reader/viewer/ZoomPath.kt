package com.allanabiud.himon.ui.reader.viewer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.allanabiud.himon.i18n.MR
import dev.icerock.moko.resources.StringResource
import kotlin.math.ceil

/**
 * The way that taps take through a page larger than the screen, before they turn it.
 */
enum class ZoomPath(
    val titleRes: StringResource,
    private val isAcross: Boolean,
    private val isFromLeft: Boolean,
) {
    ACROSS_FROM_LEFT(MR.strings.zoom_path_across_from_left, isAcross = true, isFromLeft = true),
    DOWN_FROM_LEFT(MR.strings.zoom_path_down_from_left, isAcross = false, isFromLeft = true),
    ACROSS_FROM_RIGHT(MR.strings.zoom_path_across_from_right, isAcross = true, isFromLeft = false),
    DOWN_FROM_RIGHT(MR.strings.zoom_path_down_from_right, isAcross = false, isFromLeft = false),
    ;

    /**
     * The center of the part of a [page] that comes after the one around [center], or before it if not [forward],
     * where [view] is the size of the part the screen shows. Null at the end of the page.
     */
    fun move(center: Offset, view: Size, page: Size, forward: Boolean): Offset? {
        val columns = centers(page.width, view.width).let { if (isFromLeft) it else it.asReversed() }
        val rows = centers(page.height, view.height)
        val parts = if (isAcross) {
            rows.flatMap { y -> columns.map { x -> Offset(x, y) } }
        } else {
            columns.flatMap { x -> rows.map { y -> Offset(x, y) } }
        }
        val current = parts.indices.minBy { (parts[it] - center).getDistanceSquared() }
        return parts.getOrNull(if (forward) current + 1 else current - 1)
    }
}

/** Where the parts of [view] length are centered that cover a side of [page] length, spread evenly. */
private fun centers(page: Float, view: Float): List<Float> {
    val count = ceil(page / view - HIDDEN_TOLERANCE).toInt()
    if (count <= 1) return listOf(page / 2)
    val distance = (page - view) / (count - 1)
    return List(count) { view / 2 + distance * it }
}

/** How much of the screen a page may reach past it without being moved for that. */
private const val HIDDEN_TOLERANCE = 0.02f
