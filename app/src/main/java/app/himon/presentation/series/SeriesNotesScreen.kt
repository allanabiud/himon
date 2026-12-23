package app.himon.presentation.series

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.himon.i18n.MR
import app.himon.presentation.components.AppBar
import app.himon.presentation.components.AppBarTitle
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.series.components.SeriesNotesTextArea
import app.himon.ui.series.notes.SeriesNotesViewModel

@Composable
fun SeriesNotesScreen(
    state: SeriesNotesViewModel.State,
    navigateUp: () -> Unit,
    onUpdate: (String) -> Unit,
) {
    Scaffold(
        topBar = { topBarScrollBehavior ->
            AppBar(
                titleContent = {
                    AppBarTitle(
                        title = stringResource(MR.strings.action_edit_notes),
                        subtitle = state.series.title,
                    )
                },
                navigateUp = navigateUp,
                scrollBehavior = topBarScrollBehavior,
            )
        },
    ) { contentPadding ->
        SeriesNotesTextArea(
            state = state,
            onUpdate = onUpdate,
            modifier = Modifier
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .imePadding(),
        )
    }
}
