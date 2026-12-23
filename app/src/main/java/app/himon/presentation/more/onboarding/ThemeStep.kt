package app.himon.presentation.more.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import app.himon.di.appGraph
import app.himon.domain.ui.model.setAppCompatDelegateThemeMode
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.RocketLaunch
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.more.settings.widget.AppThemeList
import app.himon.presentation.more.settings.widget.AppThemeModePreferenceWidget

internal class ThemeStep : OnboardingStep {

    override val icon: ImageVector = MaterialSymbols.Rounded.RocketLaunch

    override val isComplete: Boolean = true

    @Composable
    override fun title(): String = stringResource(MR.strings.onboarding_heading)

    @Composable
    override fun description(): String = stringResource(MR.strings.onboarding_description)

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

        Column {
            // The widget has its own, narrower padding
            Box(modifier = Modifier.padding(horizontal = MaterialTheme.padding.small)) {
                AppThemeModePreferenceWidget(
                    value = themeMode,
                    onItemClick = {
                        themeModePref.set(it)
                        setAppCompatDelegateThemeMode(it)
                    },
                )
            }
            AppThemeList(
                value = appTheme,
                onItemClick = { appThemePref.set(it) },
                // Leaves room for the rest of the step, so that it doesn't scroll on most phones
                previewHeight = (windowHeight - 440.dp).coerceIn(200.dp, 300.dp),
                horizontalPadding = MaterialTheme.padding.large,
                modifier = Modifier.padding(top = MaterialTheme.padding.small),
            )
        }
    }
}
