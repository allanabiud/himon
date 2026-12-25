package com.allanabiud.himon.presentation.more.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.allanabiud.himon.presentation.core.components.GroupTitle
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.ScrollbarLazyColumn
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.more.settings.screen.SearchableSettings
import com.allanabiud.himon.presentation.more.settings.widget.highlightBackground
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val state = rememberLazyListState()
    val rows = items.toRows()
    val highlightKey = remember { SearchableSettings.highlightKey }
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = rows.indexOfFirst { it.title == highlightKey }
            if (i >= 0) {
                delay(0.5.seconds)
                state.animateScrollToItem(i)
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding + PaddingValues(bottom = 16.dp),
    ) {
        preferenceRows(rows, highlightKey)
    }
}

private fun LazyListScope.preferenceRows(rows: List<PreferenceRow>, highlightKey: String?) {
    items(
        count = rows.size,
        // Not the place in the list, which rows shown and hidden above would change
        key = { rows[it].key },
        contentType = { rows[it].item?.let { item -> item::class } },
    ) {
        val row = rows[it]
        val item = row.item
        if (item == null) {
            GroupTitle(
                text = row.title,
                modifier = Modifier
                    .padding(horizontal = GroupedRows.SidePadding)
                    .highlightBackground(row.title == highlightKey),
            )
            return@items
        }
        Box(
            modifier = Modifier
                .animateItem()
                .then(if (row.count > 0) Modifier.groupedRow(row.index, row.count) else Modifier)
                .highlightBackground(row.title == highlightKey),
        ) {
            PreferenceItem(item)
        }
    }
}

/**
 * A line of the list, either the title of a group or an [item] that is the one at [index] of [count] in its group,
 * where a [count] of 0 leaves it outside of any.
 */
private class PreferenceRow(
    val key: String,
    val title: String,
    val item: Preference.PreferenceItem<*, *>? = null,
    val index: Int = 0,
    val count: Int = 0,
)

private fun List<Preference>.toRows(): List<PreferenceRow> = buildList {
    var ungrouped = mutableListOf<Pair<String, Preference.PreferenceItem<*, *>>>()
    fun addGroup(items: List<Pair<String, Preference.PreferenceItem<*, *>>>) {
        val visible = items.filter { (_, item) -> item.visible }
        val inGroup = visible.filter { (_, item) -> item !is Preference.PreferenceItem.InfoPreference }
        visible.forEach { (key, item) ->
            val index = inGroup.indexOfFirst { it.first == key }
            this += if (index == -1) {
                PreferenceRow(key, item.title, item)
            } else {
                PreferenceRow(key, item.title, item, index, inGroup.size)
            }
        }
    }
    this@toRows.fastForEachIndexed { i, preference ->
        when (preference) {
            is Preference.PreferenceGroup -> {
                addGroup(ungrouped)
                ungrouped = mutableListOf()
                if (!preference.visible) return@fastForEachIndexed
                add(PreferenceRow("$i", preference.title))
                addGroup(preference.preferenceItems.mapIndexed { j, item -> "$i.$j" to item })
            }
            is Preference.PreferenceItem<*, *> -> ungrouped += "$i" to preference
        }
    }
    addGroup(ungrouped)
}
