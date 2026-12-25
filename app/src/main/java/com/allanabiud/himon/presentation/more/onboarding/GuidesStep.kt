package com.allanabiud.himon.presentation.more.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.OpenInNew
import com.allanabiud.himon.icons.materialsymbols.rounded.Book
import com.allanabiud.himon.icons.materialsymbols.rounded.History
import com.allanabiud.himon.icons.materialsymbols.rounded.KeyboardArrowRight
import com.allanabiud.himon.icons.materialsymbols.rounded.LocalLibrary
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.theme.HimonPreviewTheme

internal class GuidesStep(
    private val onRestoreBackup: () -> Unit,
) : OnboardingStep {

    @Composable
    override fun icon(): Painter = rememberVectorPainter(MaterialSymbols.Rounded.LocalLibrary)

    override val isComplete: Boolean = true

    @Composable
    override fun title(): String = stringResource(MR.strings.onboarding_guides_heading)

    @Composable
    override fun description(): String = stringResource(MR.strings.onboarding_guides_description)

    @Composable
    override fun Content() {
        val handler = LocalUriHandler.current

        OnboardingRowGroup {
            OnboardingRow(
                icon = MaterialSymbols.Rounded.Book,
                title = stringResource(MR.strings.getting_started_guide),
                subtitle = stringResource(
                    MR.strings.onboarding_guides_new_user,
                    stringResource(MR.strings.app_name),
                ),
                onClick = { handler.openUri(GETTING_STARTED_URL) },
            ) {
                OnboardingRowIcon(MaterialSymbols.AutoMirroredRounded.OpenInNew)
            }
            OnboardingRow(
                icon = MaterialSymbols.Rounded.History,
                title = stringResource(MR.strings.pref_restore_backup),
                subtitle = stringResource(
                    MR.strings.onboarding_guides_returning_user,
                    stringResource(MR.strings.app_name),
                ),
                onClick = onRestoreBackup,
            ) {
                OnboardingRowIcon(MaterialSymbols.Rounded.KeyboardArrowRight)
            }
        }
    }
}

const val GETTING_STARTED_URL = "https://github.com/allanabiud/himon/wiki/Getting-started"

@PreviewLightDark
@Composable
private fun GuidesStepPreview() {
    HimonPreviewTheme {
        GuidesStep(
            onRestoreBackup = {},
        ).Content()
    }
}
