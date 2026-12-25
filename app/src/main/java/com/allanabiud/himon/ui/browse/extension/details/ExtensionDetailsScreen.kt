package com.allanabiud.himon.ui.browse.extension.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.SourcePreferencesRoute
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.browse.ExtensionDetailsScreen
import com.allanabiud.himon.presentation.browse.PrivateExtensionUninstallDialog
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.util.system.isPackageInstalled
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
fun ExtensionDetailsScreen(pkgName: String) {
    val viewModel =
        assistedMetroViewModel<ExtensionDetailsViewModel, ExtensionDetailsViewModel.Factory> {
            create(pkgName = pkgName)
        }
    val state by viewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navigator = LocalNavigator.current
    var showUninstallDialog by remember { mutableStateOf(false) }

    when (val state = state) {
        ExtensionDetailsViewModel.State.Loading -> LoadingScreen()
        ExtensionDetailsViewModel.State.Uninstalled -> {
            LaunchedEffect(Unit) { navigator.pop() }
            EmptyScreen(MR.strings.empty_screen)
        }
        is ExtensionDetailsViewModel.State.Success -> {
            ExtensionDetailsScreen(
                navigateUp = navigator::pop,
                state = state,
                onClickSourcePreferences = { navigator.push(SourcePreferencesRoute(it)) },
                onClickEnableAll = { viewModel.toggleSources(true) },
                onClickDisableAll = { viewModel.toggleSources(false) },
                onClickUninstall = {
                    if (context.isPackageInstalled(state.extension.pkgName)) {
                        viewModel.uninstallExtension()
                    } else {
                        showUninstallDialog = true
                    }
                },
                onClickSource = viewModel::toggleSource,
                onClickIncognito = viewModel::toggleIncognito,
            )

            if (showUninstallDialog) {
                PrivateExtensionUninstallDialog(
                    extension = state.extension,
                    onConfirm = viewModel::uninstallExtension,
                    onDismissRequest = {
                        showUninstallDialog = false
                    },
                )
            }
        }
    }
}
