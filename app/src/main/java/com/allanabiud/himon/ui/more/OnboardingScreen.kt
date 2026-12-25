package com.allanabiud.himon.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.core.util.isTabletUi
import com.allanabiud.himon.presentation.more.onboarding.OnboardingScreen
import com.allanabiud.himon.presentation.more.settings.screen.SearchableSettings
import com.allanabiud.himon.presentation.more.settings.screen.SettingsDataScreen
import com.allanabiud.himon.presentation.more.settings.screen.openSettings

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
