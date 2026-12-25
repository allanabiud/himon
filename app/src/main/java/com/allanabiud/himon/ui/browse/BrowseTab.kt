package com.allanabiud.himon.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import com.allanabiud.himon.core.navigation.GlobalSearchRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.components.TabbedScreen
import com.allanabiud.himon.ui.browse.migration.sources.migrateSourceTab
import com.allanabiud.himon.ui.browse.source.sourcesTab
import com.allanabiud.himon.ui.home.TopLevelRoute
import com.allanabiud.himon.ui.main.MainActivity

@Composable
fun BrowseTab() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    val tabs = listOf(
        sourcesTab(),
        migrateSourceTab(),
    )

    val state = rememberPagerState { tabs.size }

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = state,
    )

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) {
        navigator.push(GlobalSearchRoute())
    }
}
