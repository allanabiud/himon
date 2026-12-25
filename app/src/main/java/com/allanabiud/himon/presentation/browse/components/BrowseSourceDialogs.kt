package com.allanabiud.himon.presentation.browse.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource

@Composable
fun RemoveSeriesDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    seriesToRemove: List<Series>,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    onConfirm()
                },
            ) {
                Text(text = stringResource(MR.strings.action_remove))
            }
        },
        title = {
            Text(text = stringResource(MR.strings.are_you_sure))
        },
        text = {
            val count = seriesToRemove.size
            Text(
                text = seriesToRemove.singleOrNull()?.let { stringResource(MR.strings.remove_series, it.title) }
                    ?: pluralStringResource(MR.plurals.remove_several_series, count, count),
            )
        },
    )
}
