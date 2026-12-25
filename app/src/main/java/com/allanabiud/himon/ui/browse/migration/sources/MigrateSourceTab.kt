package com.allanabiud.himon.ui.browse.migration.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.MigrateSeriesRoute
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Help
import com.allanabiud.himon.icons.materialsymbols.rounded.SwapHoriz
import com.allanabiud.himon.presentation.browse.MigrateSourceScreen
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.TabContent
import com.allanabiud.himon.presentation.core.i18n.stringResource
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun migrateSourceTab(): TabContent {
    val uriHandler = LocalUriHandler.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MigrateSourceViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = MR.strings.label_migration,
        icon = MaterialSymbols.Rounded.SwapHoriz,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.migration_help_guide),
                icon = MaterialSymbols.AutoMirroredRounded.Help,
                onClick = {
                    uriHandler.openUri(
                        "https://github.com/allanabiud/himon/wiki/Help#move-series-to-another-source",
                    )
                },
            ),
        ),
        content = { contentPadding, _ ->
            MigrateSourceScreen(
                state = state,
                contentPadding = contentPadding,
                onClickItem = { source ->
                    navigator.push(MigrateSeriesRoute(source.id))
                },
                onToggleSortingDirection = viewModel::toggleSortingDirection,
                onToggleSortingMode = viewModel::toggleSortingMode,
            )
        },
    )
}
