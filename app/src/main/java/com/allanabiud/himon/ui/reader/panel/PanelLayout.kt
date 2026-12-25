package com.allanabiud.himon.ui.reader.panel

import kotlin.math.abs

/**
 * Turns the boxes the models found on a page into its panels and text in reading order.
 */
object PanelLayout {

    /**
     * The page with the panels of [panelsOf] and the text in its [balloons] and other [lines].
     */
    fun pageOf(
        found: List<FoundPanel>,
        balloons: List<Panel>,
        lines: List<TextLine>,
        artwork: PageArtwork,
        gutters: SlantedGutters,
        isRightToLeft: Boolean,
        ratio: Float,
        isSpread: Boolean,
    ): GuidedPage {
        val distinctBalloons = balloons.map { it.insidePage() }
            .fold(emptyList<Panel>()) { distinct, balloon ->
                if (distinct.any { balloon.isSameAs(it) }) distinct else distinct + balloon
            }
        val text = TextLayout.blocksOf(lines, distinctBalloons, ratio).associateBy { it.area }
        val lettering = TextLayout.letteringOf(text.values.toList())
        // Sound effects often run across panels
        val readable = distinctBalloons +
            text.values.filter { it.rows > 0 && it.lineHeight <= lettering }.map { it.area }
        val panels = panelsOf(found, readable, artwork, gutters, isRightToLeft, isSpread)
        val certainty = certaintyOf(panels, found)
        val isTextShown = text.values.filter { it.rows > 0 }.all { block -> panels.any { block.area.isMostlyOn(it) } }
        val showAll = panels.isEmpty() || (artwork.isShownBy(panels, isSpread) && isTextShown)
        return GuidedPage(
            panels = panels,
            text = sort(text.keys.toList(), isRightToLeft, isSpread).map(text::getValue),
            ratio = ratio,
            lettering = lettering,
            certainty = if (certainty == Certainty.DOUBTFUL && showAll && fitTogether(panels, distinctBalloons)) {
                Certainty.SURE
            } else {
                certainty
            },
            showAll = showAll,
            hasBalloons = distinctBalloons.isNotEmpty(),
        )
    }

    /**
     * How sure it is that [panels] are right. A lone doubtful one mostly is, unlike several of them. Panels that the
     * model didn't find itself come from clear lines and gaps between the others.
     */
    fun certaintyOf(panels: List<Panel>, found: List<FoundPanel>): Certainty {
        // One filling the page is shown like a page without panels
        val scores = panels.filter { it.area < PAGE_AREA }.mapNotNull { panel ->
            found.filter { it.score >= MIN_HINT_SCORE && it.area.isSameAs(panel) }.maxOfOrNull { it.score }
        }
        val doubtful = scores.count { it < SURE_SCORE }
        val veryDoubtful = scores.count { it < DOUBTFUL_SCORE }
        return when {
            doubtful >= MANY_DOUBTFUL -> Certainty.UNCLEAR
            veryDoubtful > 0 && veryDoubtful >= DOUBTFUL_SHARE * panels.size -> Certainty.DOUBTFUL
            else -> Certainty.SURE
        }
    }

    /**
     * Whether [panels] lie beside each other rather than on one another, on a page with [balloons]. Those are rarely
     * wrong when they also show all of the page.
     */
    private fun fitTogether(panels: List<Panel>, balloons: List<Panel>): Boolean =
        balloons.isNotEmpty() && panels.all { panel ->
            panels.none { it != panel && it.overlap(panel) > MAX_FITTING_OVERLAP * minOf(it.area, panel.area) }
        }

    /**
     * The panels among those [found], given with the likeliest first. It's empty for a page to be shown whole. The
     * panels together show all of the [artwork] and the speech [balloons] and captions.
     */
    fun panelsOf(
        found: List<FoundPanel>,
        balloons: List<Panel>,
        artwork: PageArtwork,
        gutters: SlantedGutters,
        isRightToLeft: Boolean,
        isSpread: Boolean,
    ): List<Panel> {
        val text = balloons.map { it.insidePage() }
        val all = found.map { it.copy(area = it.area.insidePage()) }
        val candidates = all.filter { it.score >= MIN_SCORE }
        val sure = all.filter { it.score >= SURE_SCORE }.map { it.area }
        val likely = addUnsurePanels(removeFalsePanels(candidates, text, artwork, isSpread), all, text, artwork)
            .filterNot { isCornerOfPicture(it, all, text) }
        val panels = joinParts(
            separateSides(separateLowerPanels(likely, sure, text), sure),
            candidates.map { it.area },
            sure,
        )
        // A lone panel is a full page picture, part of a title page or the only one found
        if (panels.size < 2) return emptyList()
        val separate = gutters.split(splitBackground(panels, artwork, isSpread)) { part ->
            all.any { it.area.isSameAs(part) }
        }
        val complete = artwork.addLeftOut(separate, isSpread) { panel ->
            text.any { it.isOn(panel) } || all.any { it.area.isSameAs(panel) && it.isLikely(text, all, artwork) }
        }
        val ordered = inReadingOrder(joinStrips(complete, balloons, isSpread), isRightToLeft, isSpread)
        return joinAlike(widenToBalloons(ordered, text))
    }

    /**
     * Replaces a picture filling the page behind several panels with the parts of it between them, as those are panels
     * without borders of their own. A picture with a single such part, or whose parts touch, is one that the others are
     * set into.
     */
    private fun splitBackground(panels: List<Panel>, artwork: PageArtwork, isSpread: Boolean): List<Panel> {
        val background = panels.find { it.area >= PAGE_AREA } ?: return panels
        val others = panels - background
        if (isSpread || others.size < MIN_PANELS_IN_FRONT) return panels
        val parts = artwork.partsLeftOutBy(others, MIN_BACKGROUND_PART)
        val isOnePicture = parts.size < 2 || parts.any { part ->
            val surroundings = Panel(part.left - EDGE, part.top - EDGE, part.right + EDGE, part.bottom + EDGE)
            parts.any { it != part && it.overlap(surroundings) > 0 }
        }
        return if (isOnePicture) panels else others + parts
    }

    /**
     * The parts of a page to search again on their own: panels are often missed on spreads and in very large pictures.
     */
    fun areasToSearchAgain(panels: List<Panel>, isSpread: Boolean): List<Panel> {
        if (isSpread) return listOf(Panel(0f, 0f, 0.5f, 1f), Panel(0.5f, 0f, 1f, 1f))
        return listOfNotNull(panels.maxByOrNull { it.area }?.takeIf { it.area in VERY_LARGE_AREA })
    }

    /** Those of the panels [found] by searching [area] again that [panels] lack. */
    fun missedPanels(found: List<Panel>, area: Panel, panels: List<Panel>, isSpread: Boolean): List<Panel> {
        val pageWidth = if (isSpread) 0.5f else 1f
        return found.map { it.insidePage() }.filter { panel ->
            val isCutBySpread = isSpread && (abs(panel.left - 0.5f) < MIDDLE || abs(panel.right - 0.5f) < MIDDLE)
            !isCutBySpread &&
                panel.width >= MIN_MISSED_SIDE * pageWidth && panel.height >= MIN_MISSED_SIDE &&
                panel.area in MIN_MISSED_AREA * area.area..MAX_MISSED_AREA * area.area &&
                panels.none { panel.isSameAs(it) } &&
                panels.filter { it.area < panel.area * 2 || (!isSpread && it != area) }
                    .sumOf { it.overlap(panel).toDouble() } < MAX_MISSED_OVERLAP * panel.area
        }
    }

    /**
     * Joins thin strips without text to the panel beside them, or drops those lying on others, as they are hardly worth
     * a step of their own.
     */
    private fun joinStrips(panels: List<Panel>, text: List<Panel>, isSpread: Boolean): List<Panel> =
        panels.fold(panels) { left, strip ->
            val others = left - strip
            val width = if (isSpread) strip.width * 2 else strip.width
            when {
                minOf(width, strip.height) >= STRIP_SIDE || others.size < 2 -> left
                text.any { it.overlap(strip) > it.area / 2 } -> left
                others.any { it.overlap(strip) >= strip.area / 2 } -> others
                else -> {
                    val closest = others.minBy { it.union(strip).area - it.area }
                    val joined = closest.union(strip)
                    if (joined.area > MAX_STRIP_GROWTH * closest.area) left else others - closest + joined
                }
            }
        }

    /**
     * Joins two overlapping panels where the model also found one that is hardly larger than both, unless another
     * panel would then lie on it as well or it's [sure] of the smaller one and there are no others.
     */
    private fun joinParts(panels: List<Panel>, candidates: List<Panel>, sure: List<Panel>): List<Panel> {
        for (panel in panels) {
            for (part in panels) {
                if (part == panel || part.area > panel.area) continue
                // The page would be shown whole, without the smaller one ever getting a step
                if (panels.size == 2 && part in sure) continue
                if (part.overlap(panel) < MIN_PART_OVERLAP * part.area || part.isOn(panel)) continue
                val whole = candidates.find {
                    val overlap = it.overlap(panel)
                    (panels - panel - part).none { other -> other.isOn(it) && !other.isOn(panel) } &&
                        overlap >= WHOLE_OVERLAP * (it.area + panel.area - overlap) &&
                        overlap >= WHOLE_COVER * panel.area &&
                        it.overlap(part) >= WHOLE_COVER * part.area
                } ?: continue
                return joinParts(panels - setOf(panel, part) + whole, candidates, sure)
            }
        }
        return panels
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
     * The panel this speech balloon belongs to: the one it's mostly on, the smallest where panels overlap, or one set
     * into that which it reaches into. Without any, it's the one that has to grow the least to show it.
     */
    fun Panel.ownerAmong(panels: List<Panel>): Panel {
        val mostShared = panels.maxOf { overlap(it) }
        val main = panels.filter { overlap(it) >= SAME_SHARE * mostShared }.minBy { it.area }
        return panels
            .filter { it == main || (it.area < main.area && it.isOn(main)) }
            .filter { overlap(it) >= MIN_BALLOON_SHARE * area }
            .minByOrNull { it.area }
            ?: panels.minBy { it.union(this).area - it.area }
    }

    /**
     * Whether this is a panel if the model isn't sure of it. Those with neither [text] nor much [artwork] lie on or
     * beside the surer ones among [found], while parts of a picture often reach over the edge of its panel.
     */
    private fun FoundPanel.isLikely(text: List<Panel>, found: List<FoundPanel>, artwork: PageArtwork): Boolean =
        score >= MIN_TEXTLESS_SCORE ||
            text.any { it.isOn(area) } ||
            artwork.drawnShare(area) >= MIN_DRAWN_SHARE ||
            found.none {
                it.score >= SURE_SCORE && !it.area.isSameAs(area) && it.area.overlap(area) / area.area in EDGE_OVERLAP
            }

    private fun removeFalsePanels(
        candidates: List<FoundPanel>,
        text: List<Panel>,
        artwork: PageArtwork,
        isSpread: Boolean,
    ): List<Panel> {
        val distinct = mutableListOf<Panel>()
        candidates
            .filter { it.isLikely(text, candidates, artwork) }
            .map { it.area }
            .filter { it.width >= MIN_SIDE && it.height >= MIN_SIDE && !it.isEdgeStrip() }
            .forEach { panel -> if (distinct.none { panel.isSameAs(it) }) distinct += panel }

        // A box around panels that were also found on their own
        val panels = distinct.filterNot { panel ->
            val inside = distinct.filter { it.area < panel.area && it.isOn(panel) }
            inside.sumOf { it.area.toDouble() } >= GROUP_SHARE * panel.area
        }

        // A picture filling a spread is often also found as one of its halves
        val hasFullPage = isSpread && panels.any { it.area > FULL_BLEED_AREA }
        return panels.filterNot { hasFullPage && it.area <= FULL_BLEED_AREA && it.touchedPageEdges() == 3 }
    }

    /**
     * Whether an unsure [panel] without [text] is only a corner of a picture the model is very sure of among [found].
     * That picture shows it anyway, and panels set into one are rarely right in its corner without reaching past it,
     * unless it fills the page.
     */
    private fun isCornerOfPicture(panel: Panel, found: List<FoundPanel>, text: List<Panel>): Boolean =
        text.none { it.isOn(panel) } &&
            found.none { it.score >= MIN_CORNER_SCORE && it.area.isSameAs(panel) } &&
            found.any { (picture, score) ->
                score >= VERY_SURE_SCORE && picture.area < FULL_BLEED_AREA && !panel.isSameAs(picture) &&
                    panel.isInCornerOf(picture)
            }

    private fun Panel.isInCornerOf(other: Panel): Boolean {
        val sides = listOf(left - other.left, other.right - right)
        val ends = listOf(top - other.top, other.bottom - bottom)
        return (sides + ends).all { it > -MAX_REACH } && sides.any { it < EDGE } && ends.any { it < EDGE }
    }

    /**
     * Adds the unsure panels among those [found] that fill a place where [panels] has none, or only a large one they
     * are set into. The least sure ones must have [text] on them.
     */
    private fun addUnsurePanels(
        panels: List<Panel>,
        found: List<FoundPanel>,
        text: List<Panel>,
        artwork: PageArtwork,
    ): List<Panel> {
        // Most of them are captions and parts of the picture on a page without other panels
        if (panels.size < 2) return panels
        return found
            .filterIndexed { index, panel -> found.take(index).none { it.area.isSameAs(panel.area) } }
            .filter { (panel, score) ->
                val hasText = text.any { it.isOn(panel) && it.area < panel.area / 2 }
                val owners = panels.filter { panel.isOn(it) }
                val isSmallPart = owners.isNotEmpty() && owners.all { panel.area <= MAX_HINT_SHARE * it.area }
                (score in MIN_UNSURE_SCORE..<MIN_SCORE && FoundPanel(panel, score).isLikely(text, found, artwork)) ||
                    (score in MIN_HINT_SCORE..<MIN_SCORE && hasText && isSmallPart)
            }
            .map { it.area }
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
     * slices of a panel, unless the model is [sure] of them.
     */
    private fun separateLowerPanels(panels: List<Panel>, sure: List<Panel>, text: List<Panel>): List<Panel> {
        val kept = panels.filterNot { panel ->
            panels.any {
                panel.isSliceOf(it) && listOf(panel).lowerRowOf(it, text).isEmpty() &&
                    !(panel in sure && panel.isSideOf(it))
            }
        }
        return kept.map { panel ->
            val row = kept.lowerRowOf(panel, text)
            when (row.size) {
                0 -> panel
                1 -> panel.copy(bottom = row.first().top)
                // Shapes between the panels of a row reach further down than their tops
                else -> panel.copy(bottom = row.maxOf { it.top } + ROW_OVERLAP * row.minOf { it.height })
            }
        }
    }

    /** Ends each panel beside the [sure] ones filling one of its sides, which it's often found with as one. */
    private fun separateSides(panels: List<Panel>, sure: List<Panel>): List<Panel> = panels.mapNotNull { panel ->
        val side = panels.find { it in sure && it.isSideOf(panel) } ?: return@mapNotNull panel
        val rest = if (side.left - panel.left < EDGE) panel.copy(left = side.right) else panel.copy(right = side.left)
        val others = panels - panel - side
        rest.takeIf { others.sumOf { it.overlap(rest).toDouble() } < GROUP_SHARE * rest.area }
    }

    /** Whether this fills one side of [other], from its top to its bottom. */
    private fun Panel.isSideOf(other: Panel): Boolean =
        area < other.area && isOn(other) &&
            height > SLICE_SIDE * other.height && width < MAX_SIDE_WIDTH * other.width &&
            (left - other.left < EDGE || other.right - right < EDGE)

    /** The panels side by side that fill the lower part of [panel], if there are any. */
    private fun List<Panel>.lowerRowOf(panel: Panel, text: List<Panel>): List<Panel> {
        val row = filter {
            it.area < panel.area && it.isOn(panel) &&
                it.height / panel.height in ROW_HEIGHT && it.bottom > panel.bottom - EDGE
        }.sortedBy { it.left }
        return when {
            row.isEmpty() -> row
            row.last().right - row.first().left < ROW_WIDTH * panel.width -> emptyList()
            // A low one or one at the page's end without text is rather a part of the picture
            row.size == 1 && text.none { it.isOn(row[0]) } &&
                (row[0].height < LOWER_HEIGHT * panel.height || row[0].bottom > 1 - STRIP_EDGE) ->
                emptyList()
            row.zipWithNext().any { (a, b) -> a.right - b.left > SPLIT_OVERLAP * minOf(a.width, b.width) } ->
                emptyList()
            else -> row
        }
    }

    private fun Panel.isMostlyOn(other: Panel): Boolean = overlap(other) >= TEXT_COVER * area

    private fun Panel.insidePage() =
        Panel(maxOf(0f, left), maxOf(0f, top), minOf(1f, right), minOf(1f, bottom))

    private fun Panel.isSameAs(other: Panel): Boolean {
        val overlap = overlap(other)
        return overlap >= DUPLICATE_OVERLAP * (area + other.area - overlap)
    }

    /** Whether this is a thin strip along the page's edge, which is a picture showing from behind other panels. */
    private fun Panel.isEdgeStrip(): Boolean =
        (height < EDGE_STRIP_SIDE && (top < STRIP_EDGE || bottom > 1 - STRIP_EDGE)) ||
            (width < EDGE_STRIP_SIDE && (left < STRIP_EDGE || right > 1 - STRIP_EDGE))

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
            // Going to a picture filling the page midway would look like leaving the panels
            val (before, after) = insets.getValue(panel).partition {
                panel.area < PAGE_AREA && it.isAtStartOf(panel, isRightToLeft)
            }
            sort(before, isRightToLeft) + panel + sort(after, isRightToLeft)
        }
    }

    /**
     * Whether this lies on the upper half of [other] on the side it's read from, on its top across it or right at its
     * edge, or takes up most of that side.
     */
    private fun Panel.isAtStartOf(other: Panel, isRightToLeft: Boolean): Boolean {
        val x = ((left + right) / 2 - other.left) / other.width
        val y = ((top + bottom) / 2 - other.top) / other.height
        val isOnStartSide = if (isRightToLeft) x > 0.5f else x < 0.5f
        val isAtEdge = top - other.top < START_EDGE * other.height
        val isBeside = height > TALL_INSET * other.height && if (isRightToLeft) x > 1 - SIDE_INSET else x < SIDE_INSET
        return isBeside || (isOnStartSide && y < 0.5f) ||
            (y < START_HEIGHT && (isAtEdge || width > other.width / 2))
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

    private const val MIN_SCORE = 0.3f
    private const val SURE_SCORE = 0.7f
    private const val DOUBTFUL_SCORE = 0.6f
    private const val DOUBTFUL_SHARE = 0.25f
    private const val MANY_DOUBTFUL = 3
    private const val VERY_SURE_SCORE = 0.85f
    private const val MAX_FITTING_OVERLAP = 0.2f
    private const val MIN_CORNER_SCORE = 0.5f
    private const val MAX_REACH = 0.015f
    private const val MIN_TEXTLESS_SCORE = 0.65f
    private const val MIN_DRAWN_SHARE = 0.6f
    private val EDGE_OVERLAP = 0.05f..0.4f
    private const val MIN_UNSURE_SCORE = 0.18f
    private const val MIN_HINT_SCORE = 0.1f
    private const val MAX_HINT_SHARE = 0.25f
    private const val MIN_SIDE = 0.03f
    private const val DUPLICATE_OVERLAP = 0.6f
    private const val FULL_BLEED_AREA = 0.9f
    private const val PAGE_AREA = 0.8f
    private const val MIN_PANELS_IN_FRONT = 3
    private const val MIN_BACKGROUND_PART = 0.12f
    private const val EDGE = 0.03f
    private const val GROUP_SHARE = 0.8f
    private const val STRIP_SIDE = 0.06f
    private const val EDGE_STRIP_SIDE = 0.065f
    private const val STRIP_EDGE = 0.02f
    private const val SLICE_SIDE = 0.95f
    private const val MAX_SIDE_WIDTH = 0.55f
    private const val LOWER_HEIGHT = 0.3f
    private const val ROW_WIDTH = 0.8f
    private val ROW_HEIGHT = 0.2f..0.7f
    private const val ROW_OVERLAP = 0.2f
    private const val MIN_UNSURE_AREA = 0.025f
    private const val LARGE_AREA = 1 / 3f
    private const val TEXT_COVER = 0.9f
    private const val SAME_SHARE = 0.9f
    private const val MIN_BALLOON_SHARE = 0.2f
    private const val MIDDLE = 0.02f
    private const val WIDE_MIDDLE = 0.03f
    private const val MIN_PART_OVERLAP = 0.1f
    private const val WHOLE_OVERLAP = 0.8f
    private const val WHOLE_COVER = 0.95f
    private const val START_HEIGHT = 1 / 3f
    private const val START_EDGE = 0.1f
    private const val TALL_INSET = 0.6f
    private const val SIDE_INSET = 0.3f
    private const val MAX_STRIP_GROWTH = 1.3f
    private val VERY_LARGE_AREA = 0.45f..0.92f
    private const val MIN_MISSED_SIDE = 0.08f
    private const val MIN_MISSED_AREA = 0.05f
    private const val MAX_MISSED_AREA = 0.75f
    private const val MAX_MISSED_OVERLAP = 0.3f
    private const val SPLIT_OVERLAP = 0.3f
}
