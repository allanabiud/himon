package com.allanabiud.himon.presentation.core.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * One of a few choices told apart by a [picture], drawn on a page as large as the whole draw scope.
 */
@Immutable
class PictureChoice<T>(
    val value: T,
    val label: String,
    val picture: DrawScope.(PictureColors) -> Unit,
)

@Immutable
data class PictureColors(
    val line: Color,
    val shape: Color,
    val accent: Color,
)

/**
 * Lets one of [choices] be picked by its picture, as a row of a settings group.
 */
@Composable
fun <T> PictureChoices(
    choices: List<PictureChoice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = choices.size,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GroupedRows.rowColor)
            .padding(6.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        choices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach {
                    PictureTile(
                        choice = it,
                        isSelected = it.value == selected,
                        onClick = { onSelect(it.value) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun <T> PictureTile(
    choice: PictureChoice<T>,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val colors = PictureColors(
        line = contentColor,
        shape = MaterialTheme.colorScheme.primary,
        accent = MaterialTheme.colorScheme.tertiary,
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 32.dp, height = 42.dp)) {
            val corner = CornerRadius(5.dp.toPx())
            val page = Path().apply { addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), corner)) }
            clipPath(page) { choice.picture(this, colors) }
            drawPath(page, color = colors.line, style = Stroke(1.5.dp.toPx()))
        }
        Text(
            text = choice.label,
            color = contentColor,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
