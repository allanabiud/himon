package com.allanabiud.himon.ui.reader.panel

import kotlin.math.abs

/**
 * Turns the boxes the models found on a page into its panels and text in reading order.
 */
object PanelLayout {

    /**
     * The page with the panels of [panelsOf] and the text in its [balloons] and other [lines]. A model found the
     * [textBoxes], which are balloons and captions, but also small panels with a caption.
     */
    fun pageOf(
        judged: List<FoundPanel>,
        balloons: List<Panel>,
        textBoxes: List<FoundPanel>,
        lines: List<TextLine>,
        artwork: PageArtwork,
        isRightToLeft: Boolean,
        ratio: Float,
        isSpread: Boolean,
    ): GuidedPage {
        val (captioned, captions) = textBoxes.partition { it.area.isMostlyPicture(lines) }
        val distinctBalloons = (balloons + captions.filter { it.score >= MIN_CAPTION_SCORE }.map { it.area })
            .map { it.insidePage() }
            .fold(emptyList<Panel>()) { distinct, balloon ->
                if (distinct.any { balloon.likeness(it) >= DUPLICATE_LIKENESS }) distinct else distinct + balloon
            }
        val text = TextLayout.blocksOf(lines, distinctBalloons, ratio).associateBy { it.area }
        val lettering = TextLayout.letteringOf(text.values.toList())
        // Sound effects often run across panels
        val readable = distinctBalloons +
            text.values.filter { it.rows > 0 && it.lineHeight <= lettering }.map { it.area }
        // Not on covers and title pages
        val hasPanels = choose(judged).count { it.area.area < PAGE_AREA } > 1
        val chosen = choose(if (hasPanels) judged + captioned else judged)
        val panels = panelsOf(chosen.map { it.area }, readable, isRightToLeft, isSpread)
        val isTextShown = text.values.filter { it.rows > 0 }.all { block -> panels.any { block.area.isMostlyOn(it) } }
        return GuidedPage(
            panels = panels,
            text = sort(text.keys.toList(), isRightToLeft, isSpread).map(text::getValue),
            ratio = ratio,
            lettering = lettering,
            certainty = certaintyOf(chosen),
            showAll = panels.isEmpty() || (artwork.isShownBy(panels, isSpread) && isTextShown),
            hasBalloons = distinctBalloons.isNotEmpty(),
        )
    }

    /** The [judged] boxes that are likely enough to be panels, one for each place. */
    fun choose(judged: List<FoundPanel>): List<FoundPanel> = judged
        .map { it.copy(area = it.area.insidePage()) }
        .filter { it.score >= MIN_SCORE && it.area.width >= MIN_SIDE && it.area.height >= MIN_SIDE }
        .sortedByDescending { it.score }
        .fold(emptyList()) { chosen, panel ->
            if (chosen.any { it.area.likeness(panel.area) >= SAME_LIKENESS }) chosen else chosen + panel
        }

    /** How sure it is that the [chosen] boxes are the page's panels, by how many of them are likely to be wrong. */
    fun certaintyOf(chosen: List<FoundPanel>): Certainty {
        val doubt = if (chosen.size < 2) 0.0 else chosen.sumOf { 1.0 - it.score } / chosen.size
        return when {
            doubt >= UNCLEAR_DOUBT -> Certainty.UNCLEAR
            doubt >= DOUBTFUL_DOUBT -> Certainty.DOUBTFUL
            else -> Certainty.SURE
        }
    }

    /**
     * The [chosen] panels in reading order, showing all of the speech [balloons] and captions. It's empty for a page to
     * be shown whole: a lone panel is a full page picture, part of a title page or the only one found.
     */
    fun panelsOf(
        chosen: List<Panel>,
        balloons: List<Panel>,
        isRightToLeft: Boolean,
        isSpread: Boolean,
    ): List<Panel> {
        if (chosen.size < 2) return emptyList()
        val text = balloons.map { it.insidePage() }
        val ordered = inReadingOrder(chosen, text, isRightToLeft, isSpread)
        return joinAlike(widenToBalloons(ordered, text)).takeIf { it.size > 1 }.orEmpty()
    }

    /** Joins panels that follow each other at nearly the same place, which would only nudge the page. */
    private fun joinAlike(panels: List<Panel>): List<Panel> =
        panels.fold(emptyList()) { joined, panel ->
            val last = joined.lastOrNull()
            if (last != null && panel.likeness(last) >= DUPLICATE_LIKENESS) {
                joined.dropLast(1) + last.union(panel)
            } else {
                joined + panel
            }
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

    private fun Panel.isMostlyPicture(lines: List<TextLine>): Boolean =
        area >= MIN_CAPTIONED_AREA &&
            lines.sumOf { overlap(it.area).toDouble() } < MAX_CAPTION_SHARE * area

    private fun Panel.isMostlyOn(other: Panel): Boolean = overlap(other) >= TEXT_COVER * area

    private fun Panel.insidePage() =
        Panel(maxOf(0f, left), maxOf(0f, top), minOf(1f, right), minOf(1f, bottom))

    private fun inReadingOrder(
        panels: List<Panel>,
        text: List<Panel>,
        isRightToLeft: Boolean,
        isSpread: Boolean,
    ): List<Panel> {
        // Panels lying on a larger one are read right before or after it
        val insets = mutableMapOf<Panel, MutableList<Panel>>()
        panels.sortedByDescending { it.area }.forEach { panel ->
            val parent = insets.keys.find { panel.isOn(it) }
            if (parent == null) insets[panel] = mutableListOf() else insets.getValue(parent) += panel
        }

        val groups = sort(insets.keys.toList(), isRightToLeft, isSpread).map { panel ->
            // Going to a picture filling the page midway would look like leaving the panels
            val ownInsets = insets.getValue(panel)
            val ownText = text.filter { it.isMostlyOn(panel) && it.ownerAmong(panels) == panel }
            // Its own captions tell when a picture is to be read, along with where most of it is still to be seen
            val ownParts = ownText + panel.largestPartBeside(ownInsets)
            val (before, after) = ownInsets.partition { inset ->
                panel.area < PAGE_AREA &&
                    if (ownText.isEmpty()) {
                        inset.isAtStartOf(panel, isRightToLeft)
                    } else {
                        ownParts.all { inset.isBefore(it, isRightToLeft) }
                    }
            }
            Triple(sort(before, isRightToLeft), panel, sort(after, isRightToLeft))
        }
        return groups.foldRight(emptyList()) { (before, panel, after), next ->
            // Panels in a row with an inset are read along with it, unless they are on the other page of a spread
            val isRowShared = after.any { inset ->
                next.any { inset.isInRowWith(it) && it.isBefore(after.last(), isRightToLeft) }
            } && !(isSpread && splitSpread(after + next, WIDE_MIDDLE) != null)
            before + panel + if (isRowShared) sort(after + next, isRightToLeft, isSpread) else after + next
        }
    }

    private fun Panel.isInRowWith(other: Panel): Boolean =
        minOf(bottom, other.bottom) - maxOf(top, other.top) >= MIN_BESIDE * minOf(height, other.height)

    /** The largest part of this that none of the [insets] reach into, or all of it if they leave nothing. */
    private fun Panel.largestPartBeside(insets: List<Panel>): Panel {
        val columns = insets.flatMap { listOf(it.left, it.right) }.filter { it > left && it < right } + left + right
        val rows = insets.flatMap { listOf(it.top, it.bottom) }.filter { it > top && it < bottom } + top + bottom
        return columns.flatMap { start -> columns.filter { it > start }.map { start to it } }
            .flatMap { (start, end) ->
                rows.flatMap { from -> rows.filter { it > from }.map { Panel(start, from, end, it) } }
            }
            .filter { part -> insets.none { it.overlap(part) > 0f } }
            .maxByOrNull { it.area }
            ?: this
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
                // One above the first column is read before it
                ?.takeIf { (first, second) -> second.none { above -> first.all { above.isBefore(it, isRightToLeft) } } }
            ?: panels.minWith(compareBy({ panel -> panels.count { it.isBefore(panel, isRightToLeft) } }, { it.top }))
                .let { first -> listOf(listOf(first), panels - first) }
        return groups.flatMap { sort(it, isRightToLeft) }
    }

    /** Whether this is read before [other], going by whether they are above or beside each other. */
    private fun Panel.isBefore(other: Panel, isRightToLeft: Boolean): Boolean {
        val sharedWidth = (minOf(right, other.right) - maxOf(left, other.left)) / minOf(width, other.width)
        val sharedHeight = (minOf(bottom, other.bottom) - maxOf(top, other.top)) / minOf(height, other.height)
        // Panels overlapping a lot both ways share about as much of either, so how far apart they are tells. Less is
        // enough for one that both starts and ends higher, unlike the small panels beside a tall one.
        val distanceX = abs(left + right - other.left - other.right) / minOf(width, other.width)
        val distanceY = abs(top + bottom - other.top - other.bottom) / minOf(height, other.height)
        val isStaggered = (top - other.top) * (bottom - other.bottom) > 0
        val isAbove = sharedWidth >= sharedHeight || sharedHeight < MIN_BESIDE ||
            (sharedWidth >= (if (isStaggered) MIN_STAGGERED else MIN_BESIDE) && distanceY >= distanceX)
        return when {
            isAbove -> top + bottom < other.top + other.bottom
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
    private const val MIN_SIDE = 0.03f
    private const val MIN_CAPTION_SCORE = 0.5f
    private const val MIN_CAPTIONED_AREA = 0.02f
    private const val MAX_CAPTION_SHARE = 0.2f
    private const val SAME_LIKENESS = 0.5f
    private const val DUPLICATE_LIKENESS = 0.6f
    private const val DOUBTFUL_DOUBT = 0.4f
    private const val UNCLEAR_DOUBT = 0.5f
    private const val PAGE_AREA = 0.8f
    private const val MIN_BESIDE = 0.5f
    private const val MIN_STAGGERED = 0.3f
    private const val TEXT_COVER = 0.9f
    private const val SAME_SHARE = 0.9f
    private const val MIN_BALLOON_SHARE = 0.2f
    private const val MIDDLE = 0.02f
    private const val WIDE_MIDDLE = 0.03f
    private const val START_HEIGHT = 1 / 3f
    private const val START_EDGE = 0.1f
    private const val TALL_INSET = 0.6f
    private const val SIDE_INSET = 0.3f
    private const val SPLIT_OVERLAP = 0.3f
}
