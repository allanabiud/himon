package com.allanabiud.himon.ui.reader.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.reader.IssueTransition
import com.allanabiud.himon.presentation.reader.reportPress
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.ReaderIssue

@Composable
fun ReaderTransitionPage(
    transition: IssueTransition,
    downloadState: TransitionDownloadState?,
    onRetry: (ReaderIssue) -> Unit,
    onButtonPressChange: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    statusPadding: PaddingValues = PaddingValues(),
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (downloadState != null) {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall,
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            ) {
                IssueTransition(
                    transition,
                    downloadState.currIssueDownloaded,
                    downloadState.goingToIssueDownloaded,
                )
            }
        }

        val toIssue = transition.to ?: return@Column
        val state by toIssue.stateFlow.collectAsState()
        when (val state = state) {
            is ReaderIssue.State.Loading -> Column(
                modifier = Modifier.padding(statusPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(
                    text = stringResource(MR.strings.transition_pages_loading),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            is ReaderIssue.State.Error -> Column(
                modifier = Modifier.padding(statusPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(MR.strings.transition_pages_error, state.error.message ?: ""),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = { onRetry(toIssue) },
                    modifier = Modifier.reportPress(onButtonPressChange),
                ) {
                    Text(stringResource(MR.strings.action_retry))
                }
            }
            is ReaderIssue.State.Wait, is ReaderIssue.State.Loaded -> {}
        }
    }
}
