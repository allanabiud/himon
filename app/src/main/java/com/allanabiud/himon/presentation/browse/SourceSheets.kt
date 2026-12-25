package com.allanabiud.himon.presentation.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Delete
import com.allanabiud.himon.icons.materialsymbols.rounded.Edit
import com.allanabiud.himon.icons.materialsymbols.rounded.Folder
import com.allanabiud.himon.icons.materialsymbols.rounded.Keep
import com.allanabiud.himon.icons.materialsymbols.rounded.Refresh
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Keep
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.browse.components.EditSourceDialog
import com.allanabiud.himon.presentation.components.AdaptiveSheet
import com.allanabiud.himon.presentation.components.imageVector
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.source.SourceSymbol
import dev.icerock.moko.resources.StringResource

@Composable
fun AddSourceSheet(
    onAddServer: (ServerKind) -> Unit,
    onAddFolder: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        SheetContent(title = stringResource(MR.strings.add_source_title)) {
            SettingsGroup(title = stringResource(MR.strings.add_source_servers)) {
                ServerKind.entries.forEach { kind ->
                    SettingsRow(
                        label = kind.title,
                        hint = stringResource(kind.descriptionRes),
                        icon = kind.symbol.imageVector,
                        onClick = { onAddServer(kind) },
                    )
                }
            }
            SettingsGroup(title = stringResource(MR.strings.add_source_device)) {
                SettingsRow(
                    label = stringResource(MR.strings.source_icon_folder),
                    hint = stringResource(MR.strings.add_source_folder_info),
                    icon = MaterialSymbols.Rounded.Folder,
                    onClick = onAddFolder,
                )
            }
        }
    }
}

/**
 * @param onScan null if the source can't look for new comics.
 * @param onEditServer null if it isn't a server.
 */
@Composable
fun SourceOptionsSheet(
    source: Source,
    onTogglePin: () -> Unit,
    onScan: (() -> Unit)?,
    onEditServer: (() -> Unit)?,
    onEditFolder: (String, SourceSymbol) -> Unit,
    onRemove: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    var step by remember { mutableStateOf(OptionsStep.MENU) }
    val closeAfter: (() -> Unit) -> () -> Unit = { action ->
        {
            action()
            onDismissRequest()
        }
    }
    when (step) {
        OptionsStep.MENU -> AdaptiveSheet(onDismissRequest = onDismissRequest) {
            SheetContent(title = source.name, subtitle = source.location) {
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(if (source.isPinned) MR.strings.action_unpin else MR.strings.action_pin),
                        icon = if (source.isPinned) {
                            MaterialSymbols.RoundedFilled.Keep
                        } else {
                            MaterialSymbols.Rounded.Keep
                        },
                        onClick = closeAfter(onTogglePin),
                    )
                    if (onScan != null) {
                        SettingsRow(
                            label = stringResource(MR.strings.action_scan_library),
                            icon = MaterialSymbols.Rounded.Refresh,
                            onClick = closeAfter(onScan),
                        )
                    }
                    // The folder in the storage location can't be changed here
                    if (source.location != null) {
                        SettingsRow(
                            label = stringResource(MR.strings.action_edit),
                            hint = stringResource(
                                if (onEditServer != null) MR.strings.edit_server_info else MR.strings.edit_folder_info,
                            ),
                            icon = MaterialSymbols.Rounded.Edit,
                            onClick = onEditServer?.let(closeAfter) ?: { step = OptionsStep.EDIT },
                        )
                        SettingsRow(
                            label = stringResource(MR.strings.action_remove),
                            hint = stringResource(MR.strings.remove_source_hint),
                            icon = MaterialSymbols.Rounded.Delete,
                            onClick = { step = OptionsStep.REMOVE },
                        )
                    }
                }
            }
        }
        OptionsStep.EDIT -> EditSourceDialog(
            name = source.name,
            icon = source.symbol,
            onEdit = onEditFolder,
            onDismissRequest = onDismissRequest,
        )
        OptionsStep.REMOVE -> AlertDialog(
            onDismissRequest = onDismissRequest,
            title = {
                Text(
                    stringResource(
                        if (source.isLocal()) MR.strings.remove_local_folder else MR.strings.remove_server,
                    ),
                )
            },
            text = {
                Text(
                    if (source.isLocal()) {
                        stringResource(MR.strings.remove_local_folder_info, source.location.orEmpty())
                    } else {
                        stringResource(MR.strings.remove_server_info, source.name)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = closeAfter(onRemove)) {
                    Text(stringResource(MR.strings.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}

private enum class OptionsStep { MENU, EDIT, REMOVE }

private val ServerKind.descriptionRes: StringResource
    get() = when (this) {
        ServerKind.YACREADER -> MR.strings.server_yacreader_info
    }

@Composable
private fun SheetContent(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 26.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                modifier = Modifier.padding(start = 26.dp, end = 26.dp, bottom = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        content()
    }
}
