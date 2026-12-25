package com.allanabiud.himon.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Keep
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Keep
import com.allanabiud.himon.presentation.browse.components.BaseSourceItem
import com.allanabiud.himon.presentation.core.components.GroupTitle
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.ScrollbarLazyColumn
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.SECONDARY_ALPHA
import com.allanabiud.himon.presentation.core.components.material.topSmallPaddingValues
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.ui.browse.source.SourcesViewModel

@Composable
fun SourcesScreen(
    state: SourcesViewModel.State,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
) {
    when {
        state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
        else -> {
            ScrollbarLazyColumn(
                state = listState,
                contentPadding = contentPadding + topSmallPaddingValues,
            ) {
                state.sections.fastForEach { (section, sources) ->
                    item(key = section, contentType = "section") {
                        GroupTitle(
                            text = stringResource(section.titleRes),
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = GroupedRows.SidePadding),
                        )
                    }
                    itemsIndexed(
                        items = sources,
                        key = { _, source -> "source-${source.id}" },
                        contentType = { _, _ -> "source" },
                    ) { index, source ->
                        SourceItem(
                            modifier = Modifier
                                .animateItem()
                                .groupedRow(index, sources.size),
                            source = source,
                            onClickItem = onClickItem,
                            onLongClickItem = onLongClickItem,
                            onClickPin = onClickPin,
                        )
                    }
                }
                if (!state.hasServers) {
                    item(key = "no-servers", contentType = "card") { NoServersCard(Modifier.animateItem()) }
                }
            }
        }
    }
}

@Composable
private fun NoServersCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        GroupTitle(
            text = stringResource(MR.strings.remote_sources),
            modifier = Modifier.padding(horizontal = GroupedRows.SidePadding),
        )
        Column(
            modifier = Modifier
                .groupedRow(index = 0, count = 1)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(MR.strings.no_servers_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(MR.strings.no_servers_info),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SourceItem(
    source: Source,
    onClickItem: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    onClickPin: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseSourceItem(
        modifier = modifier,
        source = source,
        onClickItem = { onClickItem(source) },
        onLongClickItem = { onLongClickItem(source) },
        action = {
            SourcePinButton(
                isPinned = source.isPinned,
                onClick = { onClickPin(source) },
            )
        },
    )
}

@Composable
private fun SourcePinButton(
    isPinned: Boolean,
    onClick: () -> Unit,
) {
    val icon = if (isPinned) MaterialSymbols.RoundedFilled.Keep else MaterialSymbols.Rounded.Keep
    val tint = if (isPinned) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onBackground.copy(
            alpha = SECONDARY_ALPHA,
        )
    }
    val description = if (isPinned) MR.strings.action_unpin else MR.strings.action_pin
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            tint = tint,
            contentDescription = stringResource(description),
        )
    }
}
