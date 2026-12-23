package app.himon.presentation.more.settings.screen.about

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.himon.R
import app.himon.core.navigation.LocalNavigator
import app.himon.i18n.MR
import app.himon.presentation.components.AppBar
import app.himon.presentation.core.components.material.Scaffold
import app.himon.presentation.core.i18n.stringResource
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode

@Composable
fun OpenSourceLicensesScreen() {
    val navigator = LocalNavigator.current
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.licenses),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        val libraries by produceLibraries(R.raw.aboutlibraries)
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = contentPadding,
            detailMode = LibraryDetailMode.Sheet,
        )
    }
}
