package com.allanabiud.himon.ui.reader.panel

import kotlin.math.exp
import kotlin.math.ln

/**
 * Judges how likely each box that the models found on a page is a panel. One model finds panels set into others and
 * slanted ones, the other finds more of those without borders. The weights were fitted to pages marked by hand.
 */
object PanelJudge {

    /**
     * The places where either model found something, with the likeliest first. The boxes are those [found] by the
     * better model where both did, and [alsoFound] by the other one elsewhere.
     */
    fun judge(found: List<FoundPanel>, alsoFound: List<FoundPanel>, ratio: Float): List<FoundPanel> {
        val boxes = mutableListOf<Box>()
        found.sortedByDescending { it.score }.forEach { panel ->
            if (boxes.none { it.area.likeness(panel.area) >= SAME_BOX }) boxes += Box(panel.area, panel.score, 0f)
        }
        alsoFound.sortedByDescending { it.score }.forEach { panel ->
            val closest = boxes.maxByOrNull { it.area.likeness(panel.area) }
            if (closest != null && closest.area.likeness(panel.area) >= SAME_PLACE) {
                closest.otherScore = maxOf(closest.otherScore, panel.score)
            } else {
                boxes += Box(panel.area, 0f, panel.score)
            }
        }
        boxes.forEach { box ->
            if (box.score == 0f) box.score = found.scoreNear(box.area)
            if (box.otherScore == 0f) box.otherScore = alsoFound.scoreNear(box.area)
        }
        return boxes.map { FoundPanel(it.area, it.likelihood(boxes - it, ratio)) }.sortedByDescending { it.score }
    }

    private class Box(val area: Panel, var score: Float, var otherScore: Float) {
        val joinedScore get() = 1 - (1 - score) * (1 - OTHER_SHARE * otherScore)
    }

    private fun List<FoundPanel>.scoreNear(area: Panel): Float =
        maxOfOrNull { panel -> area.likeness(panel.area).let { if (it > SIMILAR_PLACE) it * panel.score else 0f } }
            ?: 0f

    private fun Box.likelihood(others: List<Box>, ratio: Float): Float {
        val covered = others
            .filter { it.area.area < SMALLER * area.area && it.area.isOn(area) && it.joinedScore > 0.5f }
            .sumOf { it.area.overlap(area).toDouble() }.toFloat() / area.area
        val taken = others.maxOfOrNull { other ->
            val share = area.overlap(other.area) / area.area
            val isUnder = other.joinedScore > joinedScore && !area.isOn(other.area)
            other.joinedScore * maxOf(area.likeness(other.area), if (isUnder) share else 0f)
        } ?: 0f
        val sum = BIAS +
            SCORE_WEIGHT * logit(score) +
            OTHER_SCORE_WEIGHT * logit(otherScore) +
            JOINED_SCORE_WEIGHT * logit(joinedScore) +
            AREA_WEIGHT * area.area +
            SIDE_WEIGHT * minOf(area.width * maxOf(ratio, 1f), area.height) +
            COVERED_WEIGHT * minOf(covered, MAX_COVERED) +
            TAKEN_WEIGHT * taken
        return 1 / (1 + exp(-sum))
    }

    private fun logit(score: Float): Float = ln((score + 0.02f) / (1.02f - score))

    private const val SAME_BOX = 0.85f
    private const val SAME_PLACE = 0.75f
    private const val SIMILAR_PLACE = 0.6f
    private const val OTHER_SHARE = 0.7f
    private const val SMALLER = 0.85f
    private const val MAX_COVERED = 1.5f

    private const val BIAS = 0.587f
    private const val SCORE_WEIGHT = 0.422f
    private const val OTHER_SCORE_WEIGHT = 0.318f
    private const val JOINED_SCORE_WEIGHT = 0.399f
    private const val AREA_WEIGHT = -2.151f
    private const val SIDE_WEIGHT = 1.541f
    private const val COVERED_WEIGHT = -0.728f
    private const val TAKEN_WEIGHT = -1.992f
}
