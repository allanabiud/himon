package com.allanabiud.himon.presentation.more.settings.screen.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.data.backup.create.BackupCreateWorker
import com.allanabiud.himon.data.backup.create.BackupCreator
import com.allanabiud.himon.data.backup.create.BackupOptions
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.WarningBanner
import com.allanabiud.himon.presentation.core.components.LazyColumnWithAction
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.util.system.DeviceUtil
import com.allanabiud.himon.util.system.toast
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Composable
fun CreateBackupScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<CreateBackupViewModel>()
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    val chooseBackupDir = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/*"),
    ) {
        if (it != null) {
            context.contentResolver.takePersistableUriPermission(
                it,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            viewModel.createBackup(context, it)
            navigator.pop()
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.pref_create_backup),
                navigateUp = navigator::pop,
                scrollBehavior = it,
            )
        },
    ) { contentPadding ->
        LazyColumnWithAction(
            contentPadding = contentPadding,
            actionLabel = stringResource(MR.strings.action_create),
            actionEnabled = state.options.canCreate(),
            onClickAction = {
                scope.launch {
                    if (!BackupCreateWorker.isManualJobRunning(context)) {
                        try {
                            chooseBackupDir.launch(BackupCreator.getFilename())
                        } catch (_: ActivityNotFoundException) {
                            context.toast(MR.strings.file_picker_error)
                        }
                    } else {
                        context.toast(MR.strings.backup_in_progress)
                    }
                }
            },
        ) {
            if (DeviceUtil.isMiui && DeviceUtil.isMiuiOptimizationDisabled()) {
                item {
                    WarningBanner(MR.strings.restore_miui_warning)
                }
            }

            item {
                SettingsGroup(title = stringResource(MR.strings.label_library)) {
                    Options(BackupOptions.libraryOptions, state, viewModel)
                }
            }

            item {
                SettingsGroup(title = stringResource(MR.strings.label_settings)) {
                    Options(BackupOptions.settingsOptions, state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun Options(
    options: List<BackupOptions.Entry>,
    state: CreateBackupViewModel.State,
    model: CreateBackupViewModel,
) {
    options.forEach { option ->
        val checked = option.getter(state.options)
        SwitchItem(
            label = stringResource(option.label),
            checked = checked,
            onClick = { model.toggle(option.setter, !checked) },
            enabled = option.enabled(state.options),
        )
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class CreateBackupViewModel : ViewModel() {

    val state: StateFlow<CreateBackupViewModel.State>
        field = MutableStateFlow<CreateBackupViewModel.State>(State())

    fun toggle(setter: (BackupOptions, Boolean) -> BackupOptions, enabled: Boolean) {
        state.update {
            it.copy(
                options = setter(it.options, enabled),
            )
        }
    }

    fun createBackup(context: Context, uri: Uri) {
        BackupCreateWorker.startNow(context, uri, state.value.options)
    }

    @Immutable
    data class State(
        val options: BackupOptions = BackupOptions(),
    )
}
