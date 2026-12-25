package com.allanabiud.himon.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import com.allanabiud.himon.R
import com.allanabiud.himon.data.coil.InstalledSourceSymbol

/**
 * The icon of the source's extension, in [color] if the extension has a themed icon.
 *
 * @param fill the part of the height that a themed icon fills, to match the symbols next to it.
 */
@Composable
fun SourceSymbol(
    sourceId: Long,
    color: Color,
    fill: Float,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = InstalledSourceSymbol(sourceId, color.toArgb(), fill),
        contentDescription = null,
        error = painterResource(R.mipmap.ic_default_source),
        modifier = modifier,
    )
}
