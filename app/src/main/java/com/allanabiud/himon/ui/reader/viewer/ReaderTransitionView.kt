package com.allanabiud.himon.ui.reader.viewer

import android.content.Context
import android.util.AttributeSet
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AbstractComposeView
import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.ReaderIssue

/**
 * [ReaderTransitionPage] for the view-based viewers, in the theme of its reader-themed [context].
 */
class ReaderTransitionView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    AbstractComposeView(context, attrs) {

    private var data: Data? by mutableStateOf(null)

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    fun bind(
        transition: IssueTransition,
        downloadState: TransitionDownloadState?,
        onRetry: (ReaderIssue) -> Unit,
        onButtonPressChange: (pressed: Boolean) -> Unit = {},
        statusPadding: PaddingValues = PaddingValues(),
    ) {
        data = Data(transition, downloadState, onRetry, onButtonPressChange, statusPadding)
    }

    @Composable
    override fun Content() {
        val data = data ?: return
        LaunchedEffect(data.downloadState) { data.downloadState?.checkDisk() }
        ReaderThemedContent(context) {
            ReaderTransitionPage(
                transition = data.transition,
                downloadState = data.downloadState,
                onRetry = data.onRetry,
                onButtonPressChange = data.onButtonPressChange,
                statusPadding = data.statusPadding,
            )
        }
    }

    private data class Data(
        val transition: IssueTransition,
        val downloadState: TransitionDownloadState?,
        val onRetry: (ReaderIssue) -> Unit,
        val onButtonPressChange: (pressed: Boolean) -> Unit,
        val statusPadding: PaddingValues,
    )
}
