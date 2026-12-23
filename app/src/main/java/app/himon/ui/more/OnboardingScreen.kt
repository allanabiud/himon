package app.himon.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.himon.core.navigation.LocalNavigator
import app.himon.di.appGraph
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.core.util.isTabletUi
import app.himon.presentation.more.onboarding.OnboardingScreen
import app.himon.presentation.more.settings.screen.SearchableSettings
import app.himon.presentation.more.settings.screen.SettingsDataScreen
import app.himon.presentation.more.settings.screen.openSettings

@Composable
fun OnboardingScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isTabletUi = isTabletUi()

    val basePreferences = remember { context.appGraph.basePreferences }
    val shownOnboardingFlow by basePreferences.shownOnboardingFlow.collectAsState()

    val finishOnboarding: () -> Unit = {
        basePreferences.shownOnboardingFlow.set(true)
        navigator.pop()
    }

    val restoreSettingKey = stringResource(SettingsDataScreen.restorePreferenceKeyString)

    BackHandler(enabled = !shownOnboardingFlow) {
        // Prevent exiting if onboarding hasn't been completed
    }

    OnboardingScreen(
        onComplete = finishOnboarding,
        onRestoreBackup = {
            finishOnboarding()
            SearchableSettings.highlightKey = restoreSettingKey
            navigator.openSettings(SettingsDataScreen, isTabletUi)
        },
    )
}
