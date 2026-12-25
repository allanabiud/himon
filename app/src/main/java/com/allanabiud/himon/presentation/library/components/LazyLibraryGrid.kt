package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.allanabiud.himon.presentation.core.components.FastScrollLazyVerticalGrid
import com.allanabiud.himon.presentation.core.util.plus

@Composable
internal fun LazyLibraryGrid(
    modifier: Modifier = Modifier,
    columns: Int,
    contentPadding: PaddingValues,
    content: LazyGridScope.() -> Unit,
) {
    FastScrollLazyVerticalGrid(
        columns = if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns),
        modifier = modifier,
        contentPadding = contentPadding + PaddingValues(CommonSeriesItemDefaults.GridPadding),
        verticalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridVerticalSpacer),
        horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
        content = content,
    )
}

internal fun LazyGridScope.globalSearchItem(
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    if (!searchQuery.isNullOrEmpty()) {
        item(
            span = { GridItemSpan(maxLineSpan) },
            contentType = { "library_global_search_item" },
        ) {
            GlobalSearchItem(
                searchQuery = searchQuery,
                onClick = onGlobalSearchClicked,
            )
        }
    }
}

internal fun LazyGridScope.continueReadingSection(continueReading: (@Composable (Modifier) -> Unit)?) {
    if (continueReading != null) {
        item(
            span = { GridItemSpan(maxLineSpan) },
            contentType = "library_continue_reading_item",
        ) {
            val padding = CommonSeriesItemDefaults.GridPadding
            continueReading(
                Modifier
                    .ignorePadding(horizontal = padding, top = padding)
                    .padding(bottom = ContinueReadingBottomGap - CommonSeriesItemDefaults.GridVerticalSpacer),
            )
        }
    }
}

/** Draws the first item of a list up to its sides and top, where its content padding would keep it away from them. */
internal fun Modifier.ignorePadding(horizontal: Dp = 0.dp, top: Dp = 0.dp) = layout { measurable, constraints ->
    val x = horizontal.roundToPx()
    val y = top.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * x))
    layout(placeable.width - 2 * x, placeable.height - y) {
        placeable.place(-x, -y)
    }
}
