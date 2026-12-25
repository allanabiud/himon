package com.allanabiud.himon.ui.reader.viewer

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalContext
import com.allanabiud.himon.presentation.reader.ReaderError
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.ui.reader.model.ReaderPage

/**
 * [ReaderError] for a [page] that failed with [error], where Retry asks its loader again.
 */
@Composable
fun ReaderPageError(
    page: ReaderPage,
    error: Throwable?,
    modifier: Modifier = Modifier,
    onButtonPressChange: ((pressed: Boolean) -> Unit)? = null,
) {
    ReaderError(
        message = with(LocalContext.current) { error?.formattedMessage },
        onRetry = { page.issue.pageLoader?.retryPage(page) },
        modifier = modifier,
        onButtonPressChange = onButtonPressChange,
    )
}

/**
 * [ReaderPageError] for the view-based viewers, filling the view, in the theme of its reader-themed [context].
 */
class ReaderPageErrorView(context: Context) : AbstractComposeView(context) {

    private var data by mutableStateOf<Data?>(null)

    fun bind(
        page: ReaderPage,
        error: Throwable?,
        onButtonPressChange: ((pressed: Boolean) -> Unit)? = null,
    ) {
        data = Data(page, error, onButtonPressChange)
    }

    @Composable
    override fun Content() {
        val data = data ?: return
        ReaderThemedContent(context) {
            ReaderPageError(
                page = data.page,
                error = data.error,
                modifier = Modifier.fillMaxSize(),
                onButtonPressChange = data.onButtonPressChange,
            )
        }
    }

    private data class Data(
        val page: ReaderPage,
        val error: Throwable?,
        val onButtonPressChange: ((pressed: Boolean) -> Unit)?,
    )
}
