package app.himon.ui.browse.source

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.himon.core.navigation.BrowseSourceRoute
import app.himon.core.navigation.GlobalSearchRoute
import app.himon.core.navigation.LocalNavigator
import app.himon.core.navigation.SourcesFilterRoute
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.Explore
import app.himon.icons.materialsymbols.rounded.FilterList
import app.himon.icons.materialsymbols.rounded.TravelExplore
import app.himon.presentation.browse.SourceOptionsDialog
import app.himon.presentation.browse.SourcesScreen
import app.himon.presentation.components.AppBar
import app.himon.presentation.components.TabContent
import app.himon.presentation.core.i18n.stringResource
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun sourcesTab(): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<SourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = MR.strings.label_sources,
        icon = MaterialSymbols.Rounded.Explore,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_global_search),
                icon = MaterialSymbols.Rounded.TravelExplore,
                onClick = { navigator.push(GlobalSearchRoute()) },
            ),
            AppBar.Action(
                title = stringResource(MR.strings.action_filter),
                icon = MaterialSymbols.Rounded.FilterList,
                onClick = { navigator.push(SourcesFilterRoute) },
            ),
        ),
        content = { contentPadding, snackbarHostState ->
            SourcesScreen(
                state = state,
                contentPadding = contentPadding,
                onClickItem = { navigator.push(BrowseSourceRoute(it.id)) },
                onClickPin = viewModel::togglePin,
                onLongClickItem = viewModel::showSourceDialog,
            )

            state.dialog?.let { dialog ->
                val source = dialog.source
                SourceOptionsDialog(
                    source = source,
                    onClickPin = {
                        viewModel.togglePin(source)
                        viewModel.closeDialog()
                    },
                    onClickDisable = {
                        viewModel.toggleSource(source)
                        viewModel.closeDialog()
                    },
                    onEdit = { name, icon -> viewModel.edit(source, name, icon) },
                    onDismiss = viewModel::closeDialog,
                )
            }

            val internalErrString = stringResource(MR.strings.internal_error)
            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        SourcesViewModel.Event.FailedFetchingSources -> {
                            launch { snackbarHostState.showSnackbar(internalErrString) }
                        }
                    }
                }
            }
        },
    )
}
