package app.himon.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.himon.core.navigation.LocalNavigator
import app.himon.i18n.MR
import app.himon.presentation.components.AppBar
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.screens.LoadingScreen
import app.himon.presentation.more.stats.StatsScreenContent
import app.himon.presentation.more.stats.StatsScreenState
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun StatsScreen() {
    val navigator = LocalNavigator.current

    val viewModel = metroViewModel<StatsViewModel>()
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_stats),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (state is StatsScreenState.Loading) {
            LoadingScreen()
            return@Scaffold
        }

        StatsScreenContent(
            state = state as StatsScreenState.Success,
            paddingValues = paddingValues,
        )
    }
}
