package eu.kanade.tachiyomi.ui.browse.extension.details

import androidx.compose.foundation.lazy.items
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
import app.himon.source.ConnectionCheck
import app.himon.source.Setting
import app.himon.source.SettingsStore
import app.himon.source.Source
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.widget.ListPreferenceWidget
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.util.formattedMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen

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
        ScrollbarLazyColumn(contentPadding = contentPadding) {
            items(source.settings, key = { it.key }) { SettingItem(it, store) }
            if (source is ConnectionCheck) {
                item { ConnectionCheckItem(source) }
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
            TextPreferenceWidget(
                title = setting.title,
                subtitle = setting.summary
                    ?: value.ifEmpty { stringResource(MR.strings.not_set) }
                        .takeUnless { setting.isSecret && value.isNotEmpty() }
                    ?: SECRET_PLACEHOLDER,
                onPreferenceClick = { isEditing = true },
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
            SwitchPreferenceWidget(
                title = setting.title,
                subtitle = setting.summary,
                checked = isOn,
                onCheckedChanged = {
                    isOn = it
                    store.putBoolean(setting.key, it)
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

@Composable
private fun ConnectionCheckItem(source: ConnectionCheck) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checking = stringResource(MR.strings.connection_checking)
    val works = stringResource(MR.strings.connection_works)
    var result by remember { mutableStateOf<String?>(null) }
    TextPreferenceWidget(
        title = stringResource(MR.strings.action_check_connection),
        subtitle = result,
        enabled = result != checking,
        onPreferenceClick = {
            result = checking
            scope.launch {
                result = try {
                    withContext(Dispatchers.IO) { source.checkConnection() }
                    works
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
