package app.himon.presentation.browse.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import app.himon.domain.series.model.Series
import app.himon.i18n.MR
import app.himon.presentation.core.i18n.stringResource

@Composable
fun RemoveSeriesDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    seriesToRemove: Series,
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
            Text(text = stringResource(MR.strings.remove_series, seriesToRemove.title))
        },
    )
}
