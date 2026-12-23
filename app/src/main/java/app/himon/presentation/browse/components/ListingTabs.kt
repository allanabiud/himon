package app.himon.presentation.browse.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.himon.presentation.core.components.material.TabText
import app.himon.source.model.Listing

@Composable
fun ListingTabs(
    listings: List<Listing>,
    selectedIndex: Int,
    onClick: (Int) -> Unit,
) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        edgePadding = 0.dp,
    ) {
        listings.forEachIndexed { index, listing ->
            Tab(
                selected = selectedIndex == index,
                onClick = { onClick(index) },
                text = { TabText(text = listing.name) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
