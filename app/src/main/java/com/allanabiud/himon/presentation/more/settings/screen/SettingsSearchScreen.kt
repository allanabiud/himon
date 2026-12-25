package com.allanabiud.himon.presentation.more.settings.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.allanabiud.himon.core.navigation.LocalBackButtonVisibility
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import com.allanabiud.himon.icons.materialsymbols.rounded.Close
import com.allanabiud.himon.icons.materialsymbols.rounded.Code
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.Download
import com.allanabiud.himon.icons.materialsymbols.rounded.Explore
import com.allanabiud.himon.icons.materialsymbols.rounded.Palette
import com.allanabiud.himon.icons.materialsymbols.rounded.Security
import com.allanabiud.himon.icons.materialsymbols.rounded.Storage
import com.allanabiud.himon.presentation.components.UpIcon
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.screens.EmptyScreen
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.core.util.runOnEnterKeyPressed
import com.allanabiud.himon.presentation.more.settings.Preference
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SettingsSearchScreen() {
    val navigator = LocalNavigator.current
    val softKeyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    // Hide keyboard on change screen
    DisposableEffect(Unit) {
        onDispose {
            softKeyboardController?.hide()
        }
    }

    // Hide keyboard on outside text field is touched
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    // Request text field focus on launch
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    val textFieldState = rememberTextFieldState()
    Scaffold(
        topBar = {
            SettingsSearchBar(
                state = textFieldState,
                focusRequester = focusRequester,
                onDone = focusManager::clearFocus,
                navigateUp = {
                    navigator.pop()
                    Unit
                }.takeIf { LocalBackButtonVisibility.current },
            )
        },
    ) { contentPadding ->
        SearchResult(
            searchKey = { textFieldState.text.toString() },
            listState = listState,
            contentPadding = contentPadding,
        ) { result ->
            SearchableSettings.highlightKey = result.highlightKey
            navigator.replace(result.route)
        }
    }
}

@Composable
private fun SettingsSearchBar(
    state: TextFieldState,
    focusRequester: FocusRequester,
    onDone: () -> Unit,
    navigateUp: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = GroupedRows.SidePadding, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigateUp != null) {
                IconButton(onClick = navigateUp) {
                    UpIcon()
                }
            }
            BasicTextField(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (navigateUp != null) 4.dp else 16.dp)
                    .focusRequester(focusRequester)
                    .runOnEnterKeyPressed(action = onDone),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = { onDone() },
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorator = {
                    if (state.text.isEmpty()) {
                        Text(
                            text = stringResource(MR.strings.action_search_settings),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    it()
                },
            )
            if (state.text.isNotEmpty()) {
                IconButton(onClick = { state.clearText() }) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_reset),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResult(
    searchKey: () -> String,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    onItemClick: (SearchResultItem) -> Unit,
) {
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

    val index = getIndex()
    // The query is read here rather than in composition, so typing doesn't rebuild the index on every key
    val result by produceState<List<SearchResultItem>?>(initialValue = null, index) {
        snapshotFlow(searchKey).collectLatest { searchKey ->
            value = if (searchKey.isEmpty()) null else search(index, searchKey, isLtr)
        }
    }

    Crossfade(
        targetState = result,
        label = "results",
    ) {
        when {
            it == null -> {}
            it.isEmpty() -> {
                EmptyScreen(stringResource(MR.strings.no_results_found))
            }
            else -> {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = contentPadding + PaddingValues(vertical = 12.dp),
                ) {
                    itemsIndexed(
                        items = it,
                        key = { _, item -> item.hashCode() },
                    ) { index, item ->
                        SettingsRow(
                            label = item.title,
                            hint = item.breadcrumbs,
                            icon = item.icon,
                            modifier = Modifier.groupedRow(index, it.size),
                            onClick = { onItemClick(item) },
                        )
                    }
                }
            }
        }
    }
}

private fun search(index: List<SettingsData>, searchKey: String, isLtr: Boolean): List<SearchResultItem> {
    return index.asSequence()
        .flatMap { settingsData ->
            fun result(title: String, categoryTitle: String?) = SearchResultItem(
                route = settingsData.route,
                icon = settingsData.icon,
                title = title,
                breadcrumbs = getLocalizedBreadcrumb(
                    path = settingsData.title,
                    node = categoryTitle,
                    isLtr = isLtr,
                ),
                highlightKey = title,
            )

            fun Preference.PreferenceItem<*, *>.matches(): Boolean {
                // Don't show info preference
                if (this is Preference.PreferenceItem.InfoPreference) return false
                val inTitle = title.contains(searchKey, true)
                val inSummary = subtitle?.contains(searchKey, true) ?: false
                return inTitle || inSummary
            }

            settingsData.contents.asSequence()
                // Only search from enabled prefs and one with valid title
                .filter { it.visible && it.title.isNotBlank() }
                .flatMap { p ->
                    when (p) {
                        is Preference.PreferenceGroup -> {
                            // A matching heading leads to the group itself, not to one of its items
                            val heading = if (p.title.contains(searchKey, true)) {
                                sequenceOf(result(p.title, null))
                            } else {
                                emptySequence()
                            }
                            val items = p.preferenceItems.asSequence()
                                .filter { it.visible && it.title.isNotBlank() && it.matches() }
                                .map { result(it.title, p.title) }
                            heading + items
                        }
                        is Preference.PreferenceItem<*, *> -> {
                            if (p.matches()) sequenceOf(result(p.title, null)) else emptySequence()
                        }
                    }
                }
        }
        .take(10) // Just take top 10 result for quicker result
        .toList()
}

@Composable
@NonRestartableComposable
private fun getIndex() = settingScreens
    .map { (route, icon) ->
        SettingsData(
            title = stringResource(route.getTitleRes()),
            icon = icon,
            route = route,
            contents = route.getPreferences(),
        )
    }

private fun getLocalizedBreadcrumb(path: String, node: String?, isLtr: Boolean): String {
    return if (node == null) {
        path
    } else {
        if (isLtr) {
            // This locale reads left to right.
            "$path > $node"
        } else {
            // This locale reads right to left.
            "$node < $path"
        }
    }
}

private val settingScreens = listOf(
    SettingsAppearanceScreen to MaterialSymbols.Rounded.Palette,
    SettingsLibraryScreen to MaterialSymbols.Rounded.CollectionsBookmark,
    SettingsReaderScreen to MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
    SettingsDownloadScreen to MaterialSymbols.Rounded.Download,
    SettingsBrowseScreen to MaterialSymbols.Rounded.Explore,
    SettingsDataScreen to MaterialSymbols.Rounded.Storage,
    SettingsSecurityScreen to MaterialSymbols.Rounded.Security,
    SettingsAdvancedScreen to MaterialSymbols.Rounded.Code,
)

private data class SettingsData(
    val title: String,
    val icon: ImageVector,
    val route: NavKey,
    val contents: List<Preference>,
)

private data class SearchResultItem(
    val route: NavKey,
    val icon: ImageVector,
    val title: String,
    val breadcrumbs: String,
    val highlightKey: String,
)
