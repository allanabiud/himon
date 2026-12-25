package com.allanabiud.himon.ui.browse.extension.details

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.ScrollbarLazyColumn
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.LoadingScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.more.settings.widget.ListPreferenceWidget
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.source.ConnectionCheck
import com.allanabiud.himon.source.LibraryScan
import com.allanabiud.himon.source.Setting
import com.allanabiud.himon.source.SettingsStore
import com.allanabiud.himon.source.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SourcePreferencesScreen(sourceId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    val loaded by produceState<Pair<Source, SettingsStore>?>(initialValue = null) {
        val source = context.appGraph.sourceManager.getOrStub(sourceId)
        value = source to context.appGraph.extensionSourceContext.settings(sourceId)
    }
    val (source, store) = loaded ?: run {
        LoadingScreen()
        return
    }

    Scaffold(
        topBar = {
            AppBar(
                title = source.name,
                navigateUp = navigator::pop,
                scrollBehavior = it,
            )
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(contentPadding = contentPadding + PaddingValues(vertical = 12.dp)) {
            val checks = listOf(source is ConnectionCheck, source is LibraryScan).count { it }
            itemsIndexed(source.settings, key = { _, setting -> setting.key }) { index, setting ->
                Box(modifier = Modifier.groupedRow(index, source.settings.size)) { SettingItem(setting, store) }
            }
            if (source is ConnectionCheck) {
                item {
                    SourceActionItem(
                        modifier = Modifier
                            .padding(top = GroupedRows.GroupGap)
                            .groupedRow(0, checks),
                        title = stringResource(MR.strings.action_check_connection),
                        running = stringResource(MR.strings.connection_checking),
                        done = stringResource(MR.strings.connection_works),
                        action = source::checkConnection,
                    )
                }
            }
            if (source is LibraryScan) {
                item {
                    SourceActionItem(
                        modifier = Modifier
                            .padding(top = if (checks == 1) GroupedRows.GroupGap else 0.dp)
                            .groupedRow(checks - 1, checks),
                        title = stringResource(MR.strings.action_scan_library),
                        running = stringResource(MR.strings.library_scan_running),
                        done = stringResource(MR.strings.library_scan_done),
                        action = source::scanLibrary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingItem(setting: Setting, store: SettingsStore) {
    when (setting) {
        is Setting.Text -> {
            var value by remember { mutableStateOf(store.getString(setting.key).orEmpty()) }
            var isEditing by rememberSaveable { mutableStateOf(false) }
            SettingsRow(
                label = setting.title,
                hint = setting.summary
                    ?: value.ifEmpty { stringResource(MR.strings.not_set) }
                        .takeUnless { setting.isSecret && value.isNotEmpty() }
                    ?: SECRET_PLACEHOLDER,
                onClick = { isEditing = true },
            )
            if (isEditing) {
                TextSettingDialog(
                    setting = setting,
                    value = value,
                    onDismissRequest = { isEditing = false },
                    onConfirm = {
                        value = it.trim()
                        store.putString(setting.key, value.ifEmpty { null })
                    },
                )
            }
        }
        is Setting.Toggle -> {
            var isOn by remember { mutableStateOf(store.getBoolean(setting.key, setting.default)) }
            SwitchItem(
                label = setting.title,
                hint = setting.summary,
                checked = isOn,
                onClick = {
                    isOn = !isOn
                    store.putBoolean(setting.key, isOn)
                },
            )
        }
        is Setting.Choice -> {
            var value by remember { mutableStateOf(store.getString(setting.key) ?: setting.default) }
            ListPreferenceWidget(
                value = value,
                title = setting.title,
                subtitle = setting.summary ?: setting.options[value],
                icon = null,
                entries = setting.options,
                onValueChange = {
                    value = it
                    store.putString(setting.key, it)
                },
            )
        }
    }
}

@Composable
private fun TextSettingDialog(
    setting: Setting.Text,
    value: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val text = rememberTextFieldState(value)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = setting.title) },
        text = {
            if (setting.isSecret) {
                OutlinedSecureTextField(
                    state = text,
                    placeholder = { Text(text = setting.placeholder) },
                    modifier = Modifier.focusRequester(focusRequester),
                )
            } else {
                OutlinedTextField(
                    state = text,
                    placeholder = { Text(text = setting.placeholder) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    modifier = Modifier.focusRequester(focusRequester),
                )
            }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(text.text.toString())
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}

/** A button that shows the outcome of [action] below its title. */
@Composable
private fun SourceActionItem(
    title: String,
    running: String,
    done: String,
    action: suspend () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<String?>(null) }
    SettingsRow(
        modifier = modifier,
        label = title,
        hint = result,
        enabled = result != running,
        onClick = {
            result = running
            scope.launch {
                result = try {
                    withContext(Dispatchers.IO) { action() }
                    done
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    with(context) { e.formattedMessage }
                }
            }
        },
    )
}

private const val SECRET_PLACEHOLDER = "••••••••"
