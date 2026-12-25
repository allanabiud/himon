package com.allanabiud.himon.presentation.library.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.components.PictureChoice
import com.allanabiud.himon.presentation.core.components.PictureChoices
import com.allanabiud.himon.presentation.core.components.PictureColors
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.i18n.stringResource

/** Chooses how the library or a source shows the issues left partway, if at all. */
@Composable
internal fun ContinueReadingStyleItem(
    style: ContinueReadingStyle,
    onStyleChange: (ContinueReadingStyle) -> Unit,
) {
    SettingsGroup(title = stringResource(MR.strings.continue_reading)) {
        PictureChoices(
            choices = ContinueReadingStyle.entries.map { choice ->
                val label = when (choice) {
                    ContinueReadingStyle.COVERS -> MR.strings.continue_reading_covers
                    ContinueReadingStyle.CARDS -> MR.strings.continue_reading_cards
                    ContinueReadingStyle.HIDDEN -> MR.strings.continue_reading_hidden
                }
                PictureChoice(choice, stringResource(label)) { drawLibrary(it, choice) }
            },
            selected = style,
            onSelect = onStyleChange,
        )
    }
}

/** The section above the covers of the library. */
private fun DrawScope.drawLibrary(colors: PictureColors, style: ContinueReadingStyle) {
    val margin = 5.dp.toPx()
    val gap = 3.dp.toPx()
    val width = size.width - 2 * margin
    val sectionHeight = when (style) {
        ContinueReadingStyle.COVERS -> 13.dp.toPx()
        ContinueReadingStyle.CARDS -> 10.dp.toPx()
        ContinueReadingStyle.HIDDEN -> 0f
    }
    when (style) {
        ContinueReadingStyle.COVERS -> {
            val coverWidth = (width - 2 * gap) / 3
            repeat(3) {
                drawPart(
                    colors.accent,
                    Offset(margin + it * (coverWidth + gap), margin),
                    Size(coverWidth, sectionHeight),
                )
            }
        }
        ContinueReadingStyle.CARDS -> {
            val coverWidth = sectionHeight * 0.7f
            val textX = margin + coverWidth + gap
            val textWidth = size.width - margin - textX
            val line = 2.dp.toPx()
            drawPart(colors.accent, Offset(margin, margin), Size(coverWidth, sectionHeight))
            drawPart(colors.accent, Offset(textX, margin + line), Size(textWidth, line))
            drawPart(colors.accent, Offset(textX, margin + 3 * line), Size(textWidth * 0.6f, line))
        }
        ContinueReadingStyle.HIDDEN -> Unit
    }

    val top = if (style == ContinueReadingStyle.HIDDEN) margin else margin + sectionHeight + gap
    val coverWidth = (width - gap) / 2
    val rows = if (style == ContinueReadingStyle.HIDDEN) 2 else 1
    val coverHeight = (size.height - margin - top - (rows - 1) * gap) / rows
    repeat(2 * rows) {
        val topLeft = Offset(margin + (it % 2) * (coverWidth + gap), top + (it / 2) * (coverHeight + gap))
        drawPart(colors.shape, topLeft, Size(coverWidth, coverHeight))
    }
}

private fun DrawScope.drawPart(color: Color, topLeft: Offset, size: Size) =
    drawRoundRect(color, topLeft, size, CornerRadius(1.dp.toPx()))
