package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.presentation.category.visualName
import com.allanabiud.himon.presentation.core.components.PillTabs

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getItemCountForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    PillTabs(
        titles = categories.map { it.visualName },
        selectedIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex),
        onSelect = onTabItemClick,
        badgeCount = { getItemCountForCategory(categories[it]) },
    )
}
