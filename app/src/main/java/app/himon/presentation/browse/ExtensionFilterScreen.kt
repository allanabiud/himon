package app.himon.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.himon.i18n.MR
import app.himon.presentation.components.AppBar
import app.himon.presentation.core.components.SwitchItem
import app.himon.presentation.core.components.groupedRow
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.screens.EmptyScreen
import app.himon.presentation.core.util.plus
import app.himon.ui.browse.extension.ExtensionFilterState
import app.himon.util.system.LocaleHelper

@Composable
fun ExtensionFilterScreen(
    navigateUp: () -> Unit,
    state: ExtensionFilterState.Success,
    onClickToggle: (String) -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_extensions),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        ExtensionFilterContent(
            contentPadding = contentPadding,
            state = state,
            onClickLang = onClickToggle,
        )
    }
}

@Composable
private fun ExtensionFilterContent(
    contentPadding: PaddingValues,
    state: ExtensionFilterState.Success,
    onClickLang: (String) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = contentPadding + PaddingValues(vertical = 12.dp),
    ) {
        itemsIndexed(state.languages) { index, language ->
            SwitchItem(
                modifier = Modifier
                    .animateItem()
                    .groupedRow(index, state.languages.size),
                label = LocaleHelper.getSourceDisplayName(language, context),
                checked = language in state.enabledLanguages,
                onClick = { onClickLang(language) },
            )
        }
    }
}
