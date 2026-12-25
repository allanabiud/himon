package com.allanabiud.himon.presentation.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.presentation.core.components.material.TabText

/**
 * Any number of tabs as rounded buttons in a row that scrolls, with the selected one filled.
 */
@Composable
fun PillTabs(
    titles: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: (Int) -> Int? = { null },
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    LaunchedEffect(selectedIndex) {
        // Leaves the one before it in reach
        state.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
    }
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        state = state,
        contentPadding = PaddingValues(start = GroupedRows.SidePadding, end = GroupedRows.SidePadding, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(titles.size) { index ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(min = 96.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer else GroupedRows.rowColor,
                    )
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    TabText(text = titles[index], badgeCount = badgeCount(index))
                }
            }
        }
    }
}
