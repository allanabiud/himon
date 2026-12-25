package com.allanabiud.himon.ui.reader.panel

/**
 * What was found on a page, in reading order, along with its [ratio] of width to height. It has no [panels] when it's
 * to be shown whole. The [lettering] is the height of most lines, as a fraction of the page's. The panels leave a
 * large picture out unless they [showAll]. It [hasBalloons] if there are any speech balloons.
 */
data class GuidedPage(
    val panels: List<Panel>,
    val text: List<TextBlock>,
    val ratio: Float,
    val lettering: Float = TextLayout.USUAL_LINE_HEIGHT,
    val certainty: Certainty = Certainty.SURE,
    val showAll: Boolean = true,
    val hasBalloons: Boolean = false,
) {
    /**
     * Whether this is likely a title, credits or contents page or a picture before the story, as the page at [index] of
     * an issue with [pageCount]. What looks like panels on those rarely is. Stories may open without speech balloons as
     * well, but then mostly with several panels.
     */
    fun isBeforeStory(index: Int, pageCount: Int): Boolean =
        index < minOf(MAX_PAGES_BEFORE_STORY, pageCount / 10) && !hasBalloons && panels.size < SEVERAL_PANELS

    companion object {
        /** A page to be shown whole, with nothing known about it. */
        val Unknown = GuidedPage(panels = emptyList(), text = emptyList(), ratio = 1f)

        private const val MAX_PAGES_BEFORE_STORY = 12
        private const val SEVERAL_PANELS = 3
    }
}

/**
 * How sure it is that the panels of a page are right, by how sure the model is of each.
 */
enum class Certainty { SURE, DOUBTFUL, UNCLEAR }

/**
 * A line of text and how sure the model is of it.
 */
data class TextLine(val area: Panel, val score: Float)

/**
 * A speech balloon, caption or other piece of text. It has [rows] of text, whose [lineHeight] is a
 * fraction of the page's height. One that isn't sure may be a part of the picture.
 */
data class TextBlock(val area: Panel, val lineHeight: Float, val rows: Int, val isSure: Boolean = true)
