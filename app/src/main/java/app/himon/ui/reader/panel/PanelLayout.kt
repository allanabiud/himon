package app.himon.ui.reader.panel

/**
 * Turns the boxes a model found on a page into its panels in reading order.
 */
object PanelLayout {

    /**
     * The panels among [candidates] and the [unsure] ones, given with the likeliest first. It's empty for a page to be
     * shown whole. The panels together show all of the [artwork] and the speech
     * [balloons].
     */
    fun panelsOf(
        candidates: List<Panel>,
        unsure: List<Panel>,
        balloons: List<Panel>,
        artwork: PageArtwork,
        isRightToLeft: Boolean,
        isSpread: Boolean,
    ): List<Panel> {
        val panels = separateLowerPanels(addUnsurePanels(removeFalsePanels(candidates), unsure))
        // A lone panel is a full page picture, part of a title page or the only one found
        if (panels.size < 2) return emptyList()
        val ordered = inReadingOrder(artwork.addLeftOut(panels, isSpread), isRightToLeft, isSpread)
        return joinAlike(widenToBalloons(ordered, balloons.map { it.insidePage() }))
    }

    /** Joins panels that follow each other at nearly the same place, which would only nudge the page. */
    private fun joinAlike(panels: List<Panel>): List<Panel> =
        panels.fold(emptyList()) { joined, panel ->
            val last = joined.lastOrNull()
            if (last != null && panel.isSameAs(last)) joined.dropLast(1) + last.union(panel) else joined + panel
        }

    private fun widenToBalloons(panels: List<Panel>, balloons: List<Panel>): List<Panel> {
        val balloonsByOwner = balloons.groupBy { it.ownerAmong(panels) }
        return panels.map { balloonsByOwner[it].orEmpty().fold(it, Panel::union) }
    }

    /**
     * The panel this speech balloon belongs to: the one it's mostly on, or one set into that which it reaches into.
     * Without any, it's the one that has to grow the least to show it.
     */
    private fun Panel.ownerAmong(panels: List<Panel>): Panel {
        val main = panels.maxBy { overlap(it) }
        return panels
            .filter { it == main || (it.area < main.area && it.isOn(main)) }
            .filter { overlap(it) >= MIN_BALLOON_SHARE * area }
            .minByOrNull { it.area }
            ?: panels.minBy { it.union(this).area - it.area }
    }

    private fun removeFalsePanels(candidates: List<Panel>): List<Panel> {
        val distinct = mutableListOf<Panel>()
        candidates
            .map { it.insidePage() }
            .filter { it.width >= MIN_SIDE && it.height >= MIN_SIDE && !it.isEdgeStrip() }
            .forEach { panel -> if (distinct.none { panel.isSameAs(it) }) distinct += panel }

        // A box around panels that were also found on their own
        val panels = distinct.filterNot { panel ->
            val inside = distinct.filter { it.area < panel.area && it.isOn(panel) }
            inside.sumOf { it.area.toDouble() } >= GROUP_SHARE * panel.area
        }

        // A picture filling a spread is often also found as one of its halves
        val hasFullPage = panels.any { it.area > FULL_BLEED_AREA }
        return panels.filterNot { hasFullPage && it.touchedPageEdges() == 3 }
    }

    /** Adds the [unsure] panels that fill a place where [panels] has none, or only a large one they are set into. */
    private fun addUnsurePanels(panels: List<Panel>, unsure: List<Panel>): List<Panel> {
        // Most of them are captions and parts of the picture on a page without other panels
        if (panels.size < 2) return panels
        return unsure
            .map { it.insidePage() }
            .filter { it.area >= MIN_UNSURE_AREA && !it.isEdgeStrip() }
            .fold(panels) { found, panel ->
                val isTaken = found.any {
                    val overlap = panel.overlap(it)
                    panel.isSameAs(it) ||
                        overlap >= 0.5f * it.area ||
                        (it.area < LARGE_AREA && overlap >= 0.4f * panel.area)
                }
                if (isTaken) found else found + panel
            }
    }

    /**
     * Ends each panel above the ones filling its lower part, which are often found with it as one, and drops other
     * slices of a panel.
     */
    private fun separateLowerPanels(panels: List<Panel>): List<Panel> {
        val kept = panels.filterNot { panel ->
            panels.any { panel.isSliceOf(it) && listOf(panel).lowerRowOf(it).isEmpty() }
        }
        return kept.map { panel ->
            val row = kept.lowerRowOf(panel)
            when (row.size) {
                0 -> panel
                1 -> panel.copy(bottom = row.first().top)
                // Shapes between the panels of a row reach further down than their tops
                else -> panel.copy(bottom = row.maxOf { it.top } + ROW_OVERLAP * row.minOf { it.height })
            }
        }
    }

    /** The panels side by side that fill the lower part of [panel], if there are any. */
    private fun List<Panel>.lowerRowOf(panel: Panel): List<Panel> {
        val row = filter {
            it.area < panel.area && it.isOn(panel) &&
                it.height / panel.height in ROW_HEIGHT && it.bottom > panel.bottom - EDGE
        }.sortedBy { it.left }
        return when {
            row.isEmpty() -> row
            row.last().right - row.first().left < ROW_WIDTH * panel.width -> emptyList()
            // A single one at the page's end is rather a part of the picture
            row.size == 1 && (row[0].height < LOWER_HEIGHT * panel.height || row[0].bottom > 1 - STRIP_EDGE) ->
                emptyList()
            row.zipWithNext().any { (a, b) -> a.right - b.left > SPLIT_OVERLAP * minOf(a.width, b.width) } ->
                emptyList()
            else -> row
        }
    }

    private fun Panel.insidePage() =
        Panel(maxOf(0f, left), maxOf(0f, top), minOf(1f, right), minOf(1f, bottom))

    private fun Panel.isSameAs(other: Panel): Boolean {
        val overlap = overlap(other)
        return overlap >= DUPLICATE_OVERLAP * (area + other.area - overlap)
    }

    /** Whether this is a thin strip along the page's edge, which is a picture showing from behind other panels. */
    private fun Panel.isEdgeStrip(): Boolean =
        (height < STRIP_SIDE && (top < STRIP_EDGE || bottom > 1 - STRIP_EDGE)) ||
            (width < STRIP_SIDE && (left < STRIP_EDGE || right > 1 - STRIP_EDGE))

    /** Whether this lies on [other] and is as wide or as tall, unlike a panel set into a larger one. */
    private fun Panel.isSliceOf(other: Panel): Boolean =
        area < other.area && isOn(other) &&
            (width > SLICE_SIDE * other.width || height > SLICE_SIDE * other.height)

    private fun Panel.touchedPageEdges(): Int =
        listOf(left, top, 1 - right, 1 - bottom).count { it < EDGE }

    private fun inReadingOrder(panels: List<Panel>, isRightToLeft: Boolean, isSpread: Boolean): List<Panel> {
        // Panels lying on a larger one are read right before or after it
        val insets = mutableMapOf<Panel, MutableList<Panel>>()
        panels.sortedByDescending { it.area }.forEach { panel ->
            val parent = insets.keys.find { panel.isOn(it) }
            if (parent == null) insets[panel] = mutableListOf() else insets.getValue(parent) += panel
        }

        return sort(insets.keys.toList(), isRightToLeft, isSpread).flatMap { panel ->
            val (before, after) = insets.getValue(panel).partition { it.isAtStartOf(panel, isRightToLeft) }
            sort(before, isRightToLeft) + panel + sort(after, isRightToLeft)
        }
    }

    /** Whether this lies on the top of [other], on the side it's read from, across it or right at its edge. */
    private fun Panel.isAtStartOf(other: Panel, isRightToLeft: Boolean): Boolean {
        val x = ((left + right) / 2 - other.left) / other.width
        val y = ((top + bottom) / 2 - other.top) / other.height
        val isOnStartSide = if (isRightToLeft) x > 0.5f else x < 0.5f
        val isAtEdge = top - other.top < START_EDGE * other.height
        return y < START_HEIGHT && (isOnStartSide || isAtEdge || width > other.width / 2)
    }

    private fun sort(panels: List<Panel>, isRightToLeft: Boolean, isSpread: Boolean = false): List<Panel> {
        if (panels.size < 2) return panels
        val rows = split(panels, { it.top }, { it.bottom })
        // Rows reaching across a spread are only told from two separate pages by how close the gap is to the middle
        val pages = if (isSpread) splitSpread(panels, if (rows != null) MIDDLE else WIDE_MIDDLE) else null
        val groups = pages?.inOrder(isRightToLeft)
            ?: rows?.toList()
            ?: split(panels, { it.left }, { it.right })?.inOrder(isRightToLeft)
            ?: panels.minWith(compareBy({ panel -> panels.count { it.isBefore(panel, isRightToLeft) } }, { it.top }))
                .let { first -> listOf(listOf(first), panels - first) }
        return groups.flatMap { sort(it, isRightToLeft) }
    }

    /** Whether this is read before [other], going by whether they are above or beside each other. */
    private fun Panel.isBefore(other: Panel, isRightToLeft: Boolean): Boolean {
        val sharedWidth = (minOf(right, other.right) - maxOf(left, other.left)) / minOf(width, other.width)
        val sharedHeight = (minOf(bottom, other.bottom) - maxOf(top, other.top)) / minOf(height, other.height)
        return when {
            sharedWidth >= sharedHeight -> top + bottom < other.top + other.bottom
            isRightToLeft -> left + right > other.left + other.right
            else -> left + right < other.left + other.right
        }
    }

    /** The panels of the left and the right page, unless one reaches further than [middle] across the middle. */
    private fun splitSpread(panels: List<Panel>, middle: Float): Pair<List<Panel>, List<Panel>>? {
        val (left, others) = panels.partition { it.right <= 0.5f + middle }
        return if (left.isNotEmpty() && others.isNotEmpty() && others.all { it.left >= 0.5f - middle }) {
            left to others
        } else {
            null
        }
    }

    /** The first two groups of [panels] that a line across the page keeps apart, give or take a small overlap. */
    private fun split(
        panels: List<Panel>,
        start: (Panel) -> Float,
        end: (Panel) -> Float,
    ): Pair<List<Panel>, List<Panel>>? {
        val sorted = panels.sortedBy { start(it) + end(it) }
        return (1..<sorted.size)
            .map { sorted.take(it) to sorted.drop(it) }
            .firstOrNull { (before, after) ->
                before.all { a ->
                    after.all { b ->
                        end(a) - start(b) <= SPLIT_OVERLAP * minOf(end(a) - start(a), end(b) - start(b))
                    }
                }
            }
    }

    private fun Pair<List<Panel>, List<Panel>>.inOrder(isRightToLeft: Boolean): List<List<Panel>> =
        if (isRightToLeft) listOf(second, first) else listOf(first, second)

    private const val MIN_SIDE = 0.03f
    private const val DUPLICATE_OVERLAP = 0.6f
    private const val FULL_BLEED_AREA = 0.9f
    private const val EDGE = 0.03f
    private const val GROUP_SHARE = 0.8f
    private const val STRIP_SIDE = 0.06f
    private const val STRIP_EDGE = 0.02f
    private const val SLICE_SIDE = 0.95f
    private const val LOWER_HEIGHT = 0.3f
    private const val ROW_WIDTH = 0.8f
    private val ROW_HEIGHT = 0.2f..0.7f
    private const val ROW_OVERLAP = 0.2f
    private const val MIN_UNSURE_AREA = 0.025f
    private const val LARGE_AREA = 1 / 3f
    private const val MIN_BALLOON_SHARE = 0.2f
    private const val MIDDLE = 0.02f
    private const val WIDE_MIDDLE = 0.03f
    private const val START_HEIGHT = 1 / 3f
    private const val START_EDGE = 0.1f
    private const val SPLIT_OVERLAP = 0.3f
}
