package com.allanabiud.himon.presentation.more.settings.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.ui.model.ThemeMode
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.components.PictureChoice
import com.allanabiud.himon.presentation.core.components.PictureChoices
import com.allanabiud.himon.presentation.core.i18n.stringResource

@Composable
internal fun AppThemeModePreferenceWidget(
    value: ThemeMode,
    onItemClick: (ThemeMode) -> Unit,
) {
    PictureChoices(
        choices = listOf(
            PictureChoice(ThemeMode.SYSTEM, stringResource(MR.strings.theme_system)) {
                drawScreen(DarkBackground, it.shape)
                clipRect(left = size.width / 2) { drawScreen(LightBackground, it.shape) }
            },
            PictureChoice(ThemeMode.LIGHT, stringResource(MR.strings.theme_light)) {
                drawScreen(LightBackground, it.shape)
            },
            PictureChoice(ThemeMode.DARK, stringResource(MR.strings.theme_dark)) {
                drawScreen(DarkBackground, it.shape)
            },
        ),
        selected = value,
        onSelect = onItemClick,
    )
}

/** A small screen of the app: a bar, two covers and a line below them. */
private fun DrawScope.drawScreen(background: Color, color: Color) {
    drawRect(background)
    val margin = 5.dp.toPx()
    val gap = 4.dp.toPx()
    val barHeight = 4.dp.toPx()
    val width = size.width - 2 * margin
    val coverSize = Size((width - gap) / 2, size.height - 2 * margin - 2 * barHeight - 2 * gap)
    val corner = CornerRadius(1.dp.toPx())
    val coverTop = margin + barHeight + gap
    drawRoundRect(color, Offset(margin, margin), Size(width, barHeight), corner)
    drawRoundRect(color, Offset(margin, coverTop), coverSize, corner)
    drawRoundRect(color, Offset(margin + coverSize.width + gap, coverTop), coverSize, corner)
    drawRoundRect(color, Offset(margin, size.height - margin - barHeight), Size(width, barHeight), corner)
}

private val LightBackground = Color(0xFFFEFBFF)
private val DarkBackground = Color(0xFF1B1B1F)
