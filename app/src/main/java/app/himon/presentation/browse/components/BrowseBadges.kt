package app.himon.presentation.browse.components

import androidx.compose.runtime.Composable
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.CollectionsBookmark
import app.himon.presentation.core.components.Badge

@Composable
internal fun InLibraryBadge(enabled: Boolean) {
    if (enabled) {
        Badge(
            imageVector = MaterialSymbols.Rounded.CollectionsBookmark,
        )
    }
}
