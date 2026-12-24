package app.himon.ui.reader.panel

/**
 * What was found on a page, in reading order, along with its [ratio] of width to height. It has no [panels] when it's
 * to be shown whole. The [lettering] is the height of most lines, as a fraction of the page's. The panels leave a
 * large picture out unless they [showAll].
 */
data class GuidedPage(
    val panels: List<Panel>,
    val text: List<TextBlock>,
    val ratio: Float,
    val lettering: Float = TextLayout.USUAL_LINE_HEIGHT,
    val certainty: Certainty = Certainty.SURE,
    val showAll: Boolean = true,
) {
    companion object {
        /** A page to be shown whole, with nothing known about it. */
        val Unknown = GuidedPage(panels = emptyList(), text = emptyList(), ratio = 1f)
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
