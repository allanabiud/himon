package com.allanabiud.himon.ui.browse.source

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.domain.source.model.normalizeAddress
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.QrCodeScanner
import com.allanabiud.himon.icons.materialsymbols.rounded.Wifi
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.CheckCircle
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Error
import com.allanabiud.himon.presentation.browse.components.IconPicker
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.source.ServerContent
import com.allanabiud.himon.source.SourceSymbol
import com.allanabiud.himon.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.text.NumberFormat

@Composable
fun ServerScreen(kind: ServerKind, serverId: Long?) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val servers = remember { context.appGraph.servers }
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val server = remember { serverId?.let(servers::get) }

    var address by rememberSaveable { mutableStateOf(server?.displayAddress.orEmpty()) }
    var name by rememberSaveable { mutableStateOf(server?.name ?: kind.title) }
    var symbol by rememberSaveable { mutableStateOf(server?.symbol ?: kind.symbol) }
    var check by remember { mutableStateOf<Check?>(null) }
    var checkJob by remember { mutableStateOf<Job?>(null) }

    val normalizedAddress = normalizeAddress(address)
    val isValid = normalizedAddress.toHttpUrlOrNull() != null
    val duplicate = remember(normalizedAddress) {
        servers.getAll().find { it.id != serverId && it.kind == kind && it.address == normalizedAddress }
    }

    fun checkConnection(address: String) {
        checkJob?.cancel()
        check = Check.Running
        checkJob = scope.launch {
            check = try {
                Check.Works(withContext(Dispatchers.IO) { servers.checkConnection(kind, address) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e)
                Check.Failed
            }
        }
    }

    var isScanning by rememberSaveable { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) isScanning = true else context.toast(MR.strings.scan_qr_code_no_camera)
    }
    if (isScanning) {
        QrScannerDialog(
            title = stringResource(MR.strings.scan_qr_code),
            hint = stringResource(MR.strings.scan_qr_code_yacreader_info),
            error = stringResource(MR.strings.scan_qr_code_not_address),
            onScan = { text ->
                val scanned = normalizeAddress(text)
                val isAddress = scanned.toHttpUrlOrNull() != null
                if (isAddress) {
                    isScanning = false
                    address = text.trim()
                    checkConnection(scanned)
                }
                isAddress
            },
            onDismissRequest = { isScanning = false },
        )
    }

    val save: () -> Unit = {
        val finalName = name.trim().ifEmpty { kind.title }
        if (server == null) {
            servers.add(kind, normalizedAddress, finalName, symbol)
        } else {
            servers.save(server.copy(address = normalizedAddress, name = finalName, symbol = symbol))
        }
        navigator.pop()
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(
                    if (server == null) MR.strings.add_server else MR.strings.edit_server,
                    kind.title,
                ),
                navigateUp = navigator::pop,
                scrollBehavior = it,
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(bottom = 16.dp),
        ) {
            SettingsGroup(title = stringResource(MR.strings.server)) {
                RowTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        checkJob?.cancel()
                        check = null
                    },
                    label = stringResource(MR.strings.server_address),
                    placeholder = kind.addressExample,
                    hint = duplicate?.let { stringResource(MR.strings.server_already_added, it.name) }
                        ?: stringResource(MR.strings.server_yacreader_address_info),
                    isError = duplicate != null,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                )
                if (hasCamera) {
                    SettingsRow(
                        label = stringResource(MR.strings.scan_qr_code),
                        hint = stringResource(MR.strings.scan_qr_code_yacreader_info),
                        icon = MaterialSymbols.Rounded.QrCodeScanner,
                        onClick = { cameraPermission.launch(Manifest.permission.CAMERA) },
                    )
                }
                SettingsRow(
                    label = stringResource(MR.strings.action_check_connection),
                    icon = MaterialSymbols.Rounded.Wifi,
                    enabled = isValid && check != Check.Running,
                    onClick = {
                        checkConnection(normalizedAddress)
                    },
                )
                check?.let { CheckResult(it) }
            }
            SettingsGroup(title = stringResource(MR.strings.server_in_himon)) {
                RowTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(MR.strings.name),
                    placeholder = kind.title,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GroupedRows.rowColor)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.server_icon),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    IconPicker(
                        selected = symbol,
                        onSelect = { symbol = it },
                        symbols = listOf(kind.symbol) + ServerSymbols,
                    )
                }
            }
            Button(
                onClick = save,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GroupedRows.SidePadding, vertical = 20.dp)
                    .heightIn(min = 56.dp),
                enabled = isValid && duplicate == null,
            ) {
                Text(stringResource(if (server == null) MR.strings.action_add else MR.strings.action_save))
            }
        }
    }
}

private sealed interface Check {
    data object Running : Check
    data class Works(val content: ServerContent) : Check
    data object Failed : Check
}

@Composable
private fun CheckResult(check: Check) {
    when (check) {
        Check.Running -> SettingsRow(label = stringResource(MR.strings.connection_checking))
        is Check.Works -> {
            val (libraries, comics) = check.content
            val format = NumberFormat.getIntegerInstance()
            SettingsRow(
                label = stringResource(MR.strings.connection_works),
                hint = pluralStringResource(MR.plurals.num_libraries, libraries, format.format(libraries)) +
                    ", " + pluralStringResource(MR.plurals.num_comics, comics, format.format(comics)),
                icon = MaterialSymbols.RoundedFilled.CheckCircle,
            )
        }
        Check.Failed -> SettingsRow(
            label = stringResource(MR.strings.connection_failed),
            hint = stringResource(MR.strings.connection_failed_info),
            icon = MaterialSymbols.RoundedFilled.Error,
        )
    }
}

/** A text field that looks like the other rows of its group. */
@Composable
private fun RowTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    hint: String? = null,
    isError: Boolean = false,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .background(GroupedRows.rowColor)
            .padding(bottom = if (hint != null) 8.dp else 0.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        supportingText = hint?.let { { Text(it) } },
        isError = isError,
        keyboardOptions = keyboardOptions,
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            errorContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

private val ServerKind.addressExample: String
    get() = when (this) {
        ServerKind.YACREADER -> "192.168.1.10:8080"
    }

private val ServerSymbols =
    listOf(SourceSymbol.SERVER, SourceSymbol.HARD_DRIVE, SourceSymbol.COLLECTION, SourceSymbol.STAR)
