package com.allanabiud.himon.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.browse.components.BaseSourceItem
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.FastScrollLazyColumn
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.ui.browse.source.SourcesFilterViewModel
import com.allanabiud.himon.util.system.LocaleHelper

@Composable
fun SourcesFilterScreen(
    navigateUp: () -> Unit,
    state: SourcesFilterViewModel.State.Success,
    onClickLanguage: (String) -> Unit,
    onClickSource: (Source) -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_sources),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.source_filter_empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        SourcesFilterContent(
            contentPadding = contentPadding,
            state = state,
            onClickLanguage = onClickLanguage,
            onClickSource = onClickSource,
        )
    }
}

@Composable
private fun SourcesFilterContent(
    contentPadding: PaddingValues,
    state: SourcesFilterViewModel.State.Success,
    onClickLanguage: (String) -> Unit,
    onClickSource: (Source) -> Unit,
) {
    FastScrollLazyColumn(
        contentPadding = contentPadding + PaddingValues(vertical = 4.dp),
    ) {
        state.items.forEach { (language, sources) ->
            val enabled = language in state.enabledLanguages
            val rowCount = if (enabled) sources.size + 1 else 1
            item(
                key = language,
                contentType = "source-filter-header",
            ) {
                SourcesFilterHeader(
                    modifier = Modifier
                        .animateItem()
                        .padding(top = GroupedRows.GroupGap)
                        .groupedRow(0, rowCount),
                    language = language,
                    enabled = enabled,
                    onClickItem = onClickLanguage,
                )
            }
            if (enabled) {
                itemsIndexed(
                    items = sources,
                    key = { _, source -> "source-filter-${source.id}" },
                    contentType = { _, _ -> "source-filter-item" },
                ) { index, source ->
                    SourcesFilterItem(
                        modifier = Modifier
                            .animateItem()
                            .groupedRow(index + 1, rowCount),
                        source = source,
                        enabled = "${source.id}" !in state.disabledSources,
                        onClickItem = onClickSource,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourcesFilterHeader(
    language: String,
    enabled: Boolean,
    onClickItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SwitchItem(
        modifier = modifier,
        label = LocaleHelper.getSourceDisplayName(language, LocalContext.current),
        checked = enabled,
        onClick = { onClickItem(language) },
    )
}

@Composable
private fun SourcesFilterItem(
    source: Source,
    enabled: Boolean,
    onClickItem: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseSourceItem(
        modifier = modifier,
        source = source,
        showLanguageInContent = false,
        onClickItem = { onClickItem(source) },
        action = {
            Checkbox(checked = enabled, onCheckedChange = null)
        },
    )
}
