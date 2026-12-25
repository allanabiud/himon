package app.himon.presentation.browse.components

import androidx.compose.runtime.Composable
import app.himon.presentation.core.components.PillTabs
import app.himon.source.model.Listing

@Composable
fun ListingTabs(
    listings: List<Listing>,
    selectedIndex: Int,
    onClick: (Int) -> Unit,
) {
    PillTabs(
        titles = listings.map { it.name },
        selectedIndex = selectedIndex,
        onSelect = onClick,
    )
}
