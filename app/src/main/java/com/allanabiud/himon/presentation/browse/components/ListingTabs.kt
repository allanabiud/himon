package com.allanabiud.himon.presentation.browse.components

import androidx.compose.runtime.Composable
import com.allanabiud.himon.presentation.core.components.PillTabs
import com.allanabiud.himon.source.model.Listing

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
