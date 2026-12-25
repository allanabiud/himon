package com.allanabiud.himon.presentation.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.components.imageVector
import com.allanabiud.himon.presentation.components.labelRes
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.source.SourceSymbol

/** Changes how the local source of a folder is shown, where an empty name brings back the usual one. */
@Composable
fun EditSourceDialog(
    name: String,
    icon: SourceSymbol,
    onEdit: (String, SourceSymbol) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val defaultName = stringResource(MR.strings.local_source)
    var value by remember {
        val current = if (name == defaultName) "" else name
        mutableStateOf(TextFieldValue(current, TextRange(0, current.length)))
    }
    var selectedIcon by remember { mutableStateOf(icon) }
    val confirm = {
        onEdit(value.text.trim(), selectedIcon)
        onDismissRequest()
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(MR.strings.action_edit_source)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(MR.strings.name)) },
                    placeholder = { Text(text = defaultName) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    singleLine = true,
                )
                IconPicker(selected = selectedIcon, onSelect = { selectedIcon = it })
            }
        },
        confirmButton = {
            TextButton(onClick = confirm) {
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
fun IconPicker(
    selected: SourceSymbol,
    onSelect: (SourceSymbol) -> Unit,
    symbols: List<SourceSymbol> = FolderSymbols,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        symbols.chunked(ICONS_PER_ROW).forEach { icons ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                icons.forEach { icon ->
                    val isSelected = icon == selected
                    val colors = MaterialTheme.colorScheme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.primary else colors.primaryContainer)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(icon) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon.imageVector,
                            contentDescription = stringResource(icon.labelRes),
                            tint = if (isSelected) colors.onPrimary else colors.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

private const val ICONS_PER_ROW = 5

private val FolderSymbols = SourceSymbol.entries - setOf(SourceSymbol.SERVER, SourceSymbol.YACREADER)
