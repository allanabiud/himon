package com.allanabiud.himon.presentation.more.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.R
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.ui.model.setAppCompatDelegateThemeMode
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.more.settings.widget.AppThemeList
import com.allanabiud.himon.presentation.more.settings.widget.AppThemeModePreferenceWidget
import com.allanabiud.himon.presentation.theme.LocalThemeChanger

internal class ThemeStep : OnboardingStep {

    @Composable
    override fun icon(): Painter = painterResource(R.drawable.ic_himon)

    override val isComplete: Boolean = true

    @Composable
    override fun title(): String = stringResource(MR.strings.onboarding_heading)

    @Composable
    override fun description(): String = stringResource(MR.strings.onboarding_description)

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val changeTheme = LocalThemeChanger.current
        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

        Column {
            OnboardingRowGroup {
                AppThemeModePreferenceWidget(
                    value = themeMode,
                    onItemClick = {
                        changeTheme {
                            themeModePref.set(it)
                            setAppCompatDelegateThemeMode(it)
                        }
                    },
                )
            }
            AppThemeList(
                value = appTheme,
                onItemClick = { changeTheme { appThemePref.set(it) } },
                // Leaves room for the rest of the step, so that it doesn't scroll on most phones
                previewHeight = (windowHeight - 440.dp).coerceIn(200.dp, 300.dp),
                horizontalPadding = MaterialTheme.padding.large,
                modifier = Modifier.padding(top = MaterialTheme.padding.small),
            )
        }
    }
}
