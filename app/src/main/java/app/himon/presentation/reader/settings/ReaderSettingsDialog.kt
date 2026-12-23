package app.himon.presentation.reader.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import app.himon.i18n.MR
import app.himon.presentation.components.TabbedDialog
import app.himon.presentation.components.TabbedDialogPaddings
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.ui.reader.setting.ReaderSettingsViewModel
import app.himon.ui.reader.setting.ReadingMode
import dev.icerock.moko.resources.StringResource

@Composable
fun ReaderSettingsDialog(
    onDismissRequest: () -> Unit,
    onShowMenus: () -> Unit,
    onHideMenus: () -> Unit,
    viewModel: ReaderSettingsViewModel,
) {
    val isWebGpu by viewModel.isWebGpu.collectAsState()
    val readingMode by viewModel.readingMode.collectAsState()
    val hasGuidedReading = !isWebGpu && readingMode.type is ReadingMode.ViewerType.Pager
    val tabs = SettingsTab.entries.filter { it != SettingsTab.GUIDED || hasGuidedReading }
    val pagerState = rememberPagerState { tabs.size }

    BoxWithConstraints {
        TabbedDialog(
            modifier = Modifier.heightIn(max = maxHeight * 0.75f),
            onDismissRequest = {
                onDismissRequest()
                onShowMenus()
            },
            tabTitles = tabs.map { stringResource(it.titleRes) },
            pagerState = pagerState,
        ) { page ->
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window

            val currentTab = tabs.getOrNull(pagerState.currentPage)
            LaunchedEffect(currentTab) {
                if (currentTab?.showsPage == true) {
                    window?.setDimAmount(0f)
                    onHideMenus()
                } else {
                    window?.setDimAmount(0.5f)
                    onShowMenus()
                }
            }

            Column(
                modifier = Modifier
                    .padding(vertical = TabbedDialogPaddings.Vertical)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (tabs[page]) {
                    SettingsTab.READING_MODE -> ReadingModePage(viewModel)
                    SettingsTab.GUIDED -> GuidedReadingPage(viewModel)
                    SettingsTab.GENERAL -> GeneralPage(viewModel)
                    SettingsTab.FILTER -> ColorFilterPage(viewModel)
                }
            }
        }
    }
}

/**
 * Tabs of the dialog, where [showsPage] keeps the page visible above it to see each change.
 */
private enum class SettingsTab(val titleRes: StringResource, val showsPage: Boolean = false) {
    READING_MODE(MR.strings.pref_category_reading_mode),
    GUIDED(MR.strings.pref_category_guided, showsPage = true),
    GENERAL(MR.strings.pref_category_general),
    FILTER(MR.strings.custom_filter, showsPage = true),
}
