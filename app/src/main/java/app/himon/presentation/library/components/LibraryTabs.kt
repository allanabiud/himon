package app.himon.presentation.library.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import app.himon.domain.category.model.Category
import app.himon.presentation.category.visualName
import app.himon.presentation.core.components.PillTabs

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
