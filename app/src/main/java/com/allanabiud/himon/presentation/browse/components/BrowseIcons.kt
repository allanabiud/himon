package com.allanabiud.himon.presentation.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Warning
import com.allanabiud.himon.presentation.components.imageVector

@Composable
fun SourceIcon(
    source: Source,
    modifier: Modifier = Modifier,
) {
    if (source.isStub) {
        SymbolBadge(MaterialSymbols.RoundedFilled.Warning, modifier, tint = MaterialTheme.colorScheme.error)
    } else {
        SymbolBadge(source.symbol.imageVector, modifier)
    }
}

/** An icon on a rounded square, as in lists of sources. */
@Composable
fun SymbolBadge(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = imageVector, contentDescription = null, tint = tint)
    }
}
