package com.allanabiud.himon.ui.browse.source

import android.content.ActivityNotFoundException
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.navigation.BrowseSourceRoute
import com.allanabiud.himon.core.navigation.GlobalSearchRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.ServerRoute
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Add
import com.allanabiud.himon.icons.materialsymbols.rounded.Explore
import com.allanabiud.himon.icons.materialsymbols.rounded.TravelExplore
import com.allanabiud.himon.presentation.browse.AddSourceSheet
import com.allanabiud.himon.presentation.browse.SourceOptionsSheet
import com.allanabiud.himon.presentation.browse.SourcesScreen
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.TabContent
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.shouldExpandFAB
import com.allanabiud.himon.presentation.more.settings.screen.SettingsDataScreen
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.util.system.toast
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun sourcesTab(): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<SourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val pickFolder = SettingsDataScreen.folderPicker(viewModel::addFolder)

    return TabContent(
        titleRes = MR.strings.label_sources,
        icon = MaterialSymbols.Rounded.Explore,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_global_search),
                icon = MaterialSymbols.Rounded.TravelExplore,
                onClick = { navigator.push(GlobalSearchRoute()) },
            ),
        ),
        floatingActionButton = {
            SmallExtendedFloatingActionButton(
                text = { Text(text = stringResource(MR.strings.action_add_source)) },
                icon = {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Add,
                        contentDescription = stringResource(MR.strings.action_add_source),
                    )
                },
                onClick = viewModel::openAddSheet,
                expanded = listState.shouldExpandFAB(),
            )
        },
        content = { contentPadding, snackbarHostState ->
            SourcesScreen(
                state = state,
                listState = listState,
                contentPadding = contentPadding,
                onClickItem = { navigator.push(BrowseSourceRoute(it.id)) },
                onClickPin = viewModel::togglePin,
                onLongClickItem = viewModel::showSourceDialog,
            )

            when (val dialog = state.dialog) {
                SourcesViewModel.Dialog.Add -> AddSourceSheet(
                    onAddServer = {
                        viewModel.closeDialog()
                        navigator.push(ServerRoute(it.name))
                    },
                    onAddFolder = {
                        viewModel.closeDialog()
                        try {
                            pickFolder.launch(null)
                        } catch (e: ActivityNotFoundException) {
                            context.toast(MR.strings.file_picker_error)
                        }
                    },
                    onDismissRequest = viewModel::closeDialog,
                )
                is SourcesViewModel.Dialog.Options -> {
                    val source = dialog.source
                    SourceOptionsSheet(
                        source = source,
                        onTogglePin = { viewModel.togglePin(source) },
                        onScan = { viewModel.scan(source) }.takeIf { dialog.canScan },
                        onEditServer = viewModel.getServer(source)?.let { server ->
                            { navigator.push(ServerRoute(server.kind.name, server.id)) }
                        },
                        onEditFolder = { name, symbol -> viewModel.editFolder(source, name, symbol) },
                        onRemove = { viewModel.remove(source) },
                        onDismissRequest = viewModel::closeDialog,
                    )
                }
                null -> {}
            }

            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    val message = when (event) {
                        SourcesViewModel.Event.FailedFetchingSources -> context.stringResource(
                            MR.strings.internal_error,
                        )
                        SourcesViewModel.Event.Scanning -> context.stringResource(MR.strings.library_scan_running)
                        SourcesViewModel.Event.Scanned -> context.stringResource(MR.strings.library_scan_done)
                        is SourcesViewModel.Event.Failed -> with(context) { event.error.formattedMessage }
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        },
    )
}
