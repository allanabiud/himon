package com.allanabiud.himon.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.ViewModule
import com.allanabiud.himon.presentation.core.components.PictureChoice
import com.allanabiud.himon.presentation.core.components.PictureChoices
import com.allanabiud.himon.presentation.core.components.PictureColors
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SliderItem
import com.allanabiud.himon.presentation.core.i18n.stringResource

private const val MAX_COLUMNS = 10

/**
 * Whether to show a grid or a list and, for grids, where the titles go and how many [columns] to show, where 0 fits
 * as many as there is room for.
 */
@Composable
fun DisplayModeItems(
    displayMode: LibraryDisplayMode,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
) {
    val isGrid = displayMode != LibraryDisplayMode.List
    // Choosing the grid again after the list brings back its titles
    val lastGrid = remember { arrayOf<LibraryDisplayMode>(LibraryDisplayMode.CompactGrid) }
    if (isGrid) lastGrid[0] = displayMode

    SettingsGroup(title = stringResource(MR.strings.action_display_mode)) {
        PictureChoices(
            choices = listOf(
                PictureChoice(true, stringResource(MR.strings.display_mode_grid)) { drawCovers(it) },
                PictureChoice(false, stringResource(MR.strings.action_display_list)) { drawList(it) },
            ),
            selected = isGrid,
            onSelect = { if (it != isGrid) onDisplayModeChange(if (it) lastGrid[0] else LibraryDisplayMode.List) },
        )
    }
    if (!isGrid) return

    SettingsGroup(title = stringResource(MR.strings.grid_titles)) {
        PictureChoices(
            choices = listOf(
                PictureChoice(LibraryDisplayMode.CompactGrid, stringResource(MR.strings.grid_titles_on_cover)) {
                    drawCovers(it, titleOffset = (-3).dp.toPx())
                },
                PictureChoice(
                    LibraryDisplayMode.ComfortableGrid,
                    stringResource(MR.strings.grid_titles_below_cover),
                ) {
                    drawCovers(it, titleOffset = 1.5.dp.toPx())
                },
                PictureChoice(LibraryDisplayMode.CoverOnlyGrid, stringResource(MR.strings.grid_titles_hidden)) {
                    drawCovers(it)
                },
            ),
            selected = displayMode,
            onSelect = onDisplayModeChange,
        )
        SliderItem(
            value = columns,
            valueRange = 0..MAX_COLUMNS,
            label = stringResource(MR.strings.pref_library_columns),
            icon = MaterialSymbols.Rounded.ViewModule,
            valueString = if (columns > 0) columns.toString() else stringResource(MR.strings.label_auto),
            onChange = onColumnsChange,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

/** Four covers, with their titles [titleOffset] from the bottom of each when there is one. */
private fun DrawScope.drawCovers(colors: PictureColors, titleOffset: Float? = null) {
    val margin = 5.dp.toPx()
    val gap = 4.dp.toPx()
    val titleHeight = 1.5.dp.toPx()
    val below = if (titleOffset != null && titleOffset > 0) titleOffset + titleHeight else 0f
    val width = (size.width - 2 * margin - gap) / 2
    val height = (size.height - 2 * margin - gap) / 2 - below
    repeat(4) {
        val topLeft = Offset(margin + (it % 2) * (width + gap), margin + (it / 2) * (height + below + gap))
        drawBar(colors.shape, topLeft, Size(width, height))
        if (titleOffset != null) {
            val inset = if (below > 0) 0f else 1.5.dp.toPx()
            drawBar(
                color = colors.accent,
                topLeft = topLeft + Offset(inset, height + titleOffset),
                size = Size(width - 2 * inset, titleHeight),
            )
        }
    }
}

private fun DrawScope.drawList(colors: PictureColors) {
    val margin = 5.dp.toPx()
    val gap = 4.dp.toPx()
    val height = (size.height - 2 * margin - 2 * gap) / 3
    repeat(3) {
        val y = margin + it * (height + gap)
        drawBar(colors.shape, Offset(margin, y), Size(height * 0.7f, height))
        val textX = margin + height * 0.7f + 3.dp.toPx()
        drawBar(
            color = colors.accent,
            topLeft = Offset(textX, y + height / 2 - 1.dp.toPx()),
            size = Size(size.width - margin - textX, 2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawBar(color: Color, topLeft: Offset, size: Size) =
    drawRoundRect(color, topLeft, size, CornerRadius(1.dp.toPx()))

@Composable
fun columnsPreference(portrait: Preference<Int>, landscape: Preference<Int>): Preference<Int> =
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) landscape else portrait
