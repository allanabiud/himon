package app.himon.ui.webview

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.himon.core.navigation.LocalAssistUrl
import app.himon.core.navigation.WebViewRoute
import app.himon.i18n.MR
import app.himon.presentation.webview.WebViewScreenContent
import app.himon.util.system.WebViewUtil
import app.himon.util.system.toast
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun WebViewScreen(
    route: WebViewRoute,
    onNavigateUp: () -> Unit,
) {
    val setAssistUrl = LocalAssistUrl.current
    val context = LocalContext.current

    if (!remember { WebViewUtil.supportsWebView(context) }) {
        LaunchedEffect(Unit) {
            context.toast(MR.strings.information_webview_required, Toast.LENGTH_LONG)
            onNavigateUp()
        }
        return
    }

    val viewModel = metroViewModel<WebViewViewModel>()

    WebViewScreenContent(
        onNavigateUp = onNavigateUp,
        initialTitle = route.initialTitle,
        url = route.url,
        defaultUserAgentProvider = viewModel::defaultUserAgentProvider,
        onUrlChange = setAssistUrl,
        onShare = { viewModel.shareWebpage(context, it) },
        onOpenInBrowser = { viewModel.openInBrowser(context, it) },
        onClearCookies = viewModel::clearCookies,
    )
}
