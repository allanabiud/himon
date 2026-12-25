package app.himon.presentation.more.onboarding

import android.content.ActivityNotFoundException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import app.himon.di.appGraph
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.automirroredrounded.OpenInNew
import app.himon.icons.materialsymbols.rounded.Check
import app.himon.icons.materialsymbols.rounded.Folder
import app.himon.icons.materialsymbols.rounded.Info
import app.himon.icons.materialsymbols.rounded.KeyboardArrowRight
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.more.settings.screen.SettingsDataScreen
import app.himon.util.system.toast
import kotlinx.coroutines.flow.collectLatest

internal class StorageStep : OnboardingStep {

    private var _isComplete by mutableStateOf(false)

    @Composable
    override fun icon(): Painter = rememberVectorPainter(MaterialSymbols.Rounded.Folder)

    override val isComplete: Boolean
        get() = _isComplete

    @Composable
    override fun title(): String = stringResource(MR.strings.onboarding_storage_heading)

    @Composable
    override fun description(): String =
        stringResource(MR.strings.onboarding_storage_description, stringResource(MR.strings.app_name))

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val handler = LocalUriHandler.current

        val storagePref = remember { context.appGraph.storagePreferences.baseStorageDirectory }
        val pickStorageLocation = SettingsDataScreen.storageLocationPicker(storagePref)

        OnboardingRowGroup {
            OnboardingRow(
                icon = MaterialSymbols.Rounded.Folder,
                title = stringResource(MR.strings.onboarding_storage_action_select),
                subtitle = SettingsDataScreen.storageLocationText(storagePref),
                onClick = {
                    try {
                        pickStorageLocation.launch(null)
                    } catch (e: ActivityNotFoundException) {
                        context.toast(MR.strings.file_picker_error)
                    }
                },
            ) {
                OnboardingRowIcon(
                    if (isComplete) MaterialSymbols.Rounded.Check else MaterialSymbols.Rounded.KeyboardArrowRight,
                )
            }
            OnboardingRow(
                icon = MaterialSymbols.Rounded.Info,
                title = stringResource(MR.strings.onboarding_storage_help_action),
                subtitle = stringResource(MR.strings.onboarding_storage_help_info),
                onClick = { handler.openUri(SettingsDataScreen.HELP_URL) },
            ) {
                OnboardingRowIcon(MaterialSymbols.AutoMirroredRounded.OpenInNew)
            }
        }

        LaunchedEffect(Unit) {
            storagePref.changes()
                .collectLatest { _isComplete = storagePref.isSet() }
        }
    }
}
