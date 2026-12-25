package com.allanabiud.himon.presentation.more.settings.screen

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.navigation3.runtime.NavKey
import com.allanabiud.himon.core.navigation.AboutRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.core.navigation.Navigator
import com.allanabiud.himon.core.navigation.SettingsSearchRoute
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import com.allanabiud.himon.icons.materialsymbols.rounded.Code
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.Download
import com.allanabiud.himon.icons.materialsymbols.rounded.Explore
import com.allanabiud.himon.icons.materialsymbols.rounded.Info
import com.allanabiud.himon.icons.materialsymbols.rounded.Palette
import com.allanabiud.himon.icons.materialsymbols.rounded.Search
import com.allanabiud.himon.icons.materialsymbols.rounded.Security
import com.allanabiud.himon.icons.materialsymbols.rounded.Storage
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.AppBarActions
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.isTabletUi
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.more.settings.screen.about.getVersionName
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
data object SettingsMainScreen : NavKey {

    @Composable
    private fun getPalerSurface(): Color {
        val surface = MaterialTheme.colorScheme.surface
        val dark = isSystemInDarkTheme()
        return remember(surface, dark) {
            val arr = FloatArray(3)
            ColorUtils.colorToHSL(surface.toArgb(), arr)
            arr[2] = if (dark) {
                arr[2] - 0.05f
            } else {
                arr[2] + 0.02f
            }.coerceIn(0f, 1f)
            Color.hsl(arr[0], arr[1], arr[2])
        }
    }

    @Composable
    fun Content() {
        val navigator = LocalNavigator.current
        val twoPane = isTabletUi()
        val containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface
        val topBarState = rememberTopAppBarState()

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(MR.strings.label_settings),
                    navigateUp = {
                        navigator.popTo { it == SettingsMainScreen }
                        navigator.pop()
                    },
                    actions = {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = MaterialSymbols.Rounded.Search,
                                    onClick = { navigator.navigate(SettingsSearchRoute, twoPane) },
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                val state = rememberLazyListState()
                val detail = if (twoPane) {
                    navigator.routes.takeLastWhile { it != SettingsMainScreen }.firstOrNull()
                } else {
                    null
                }
                if (detail != null) {
                    LaunchedEffect(Unit) {
                        val index = groups.indexOfFirst { group -> group.any { it.screen == detail } }
                        if (index > 0) {
                            state.animateScrollToItem(index)
                            // Lift scroll
                            topBarState.contentOffset = topBarState.heightOffsetLimit
                        }
                    }
                }

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding + PaddingValues(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(GroupedRows.GroupGap),
                ) {
                    items(groups) { group ->
                        SettingsGroup {
                            group.forEach { item ->
                                SettingsRow(
                                    label = stringResource(item.titleRes),
                                    hint = item.formatSubtitle(),
                                    icon = item.icon,
                                    isSelected = item.screen == detail,
                                    onClick = { navigator.navigate(item.screen, twoPane) },
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    private fun Navigator.navigate(screen: NavKey, twoPane: Boolean) {
        if (twoPane) popTo { it == SettingsMainScreen }
        push(screen)
    }

    private data class Item(
        val titleRes: StringResource,
        val subtitleRes: StringResource? = null,
        val formatSubtitle: @Composable () -> String? = { subtitleRes?.let { stringResource(it) } },
        val icon: ImageVector,
        val screen: NavKey,
    )

    private val groups = listOf(
        listOf(
            Item(
                titleRes = MR.strings.pref_category_appearance,
                subtitleRes = MR.strings.pref_appearance_summary,
                icon = MaterialSymbols.Rounded.Palette,
                screen = SettingsAppearanceScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_library,
                subtitleRes = MR.strings.pref_library_summary,
                icon = MaterialSymbols.Rounded.CollectionsBookmark,
                screen = SettingsLibraryScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_reader,
                subtitleRes = MR.strings.pref_reader_summary,
                icon = MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
                screen = SettingsReaderScreen,
            ),
        ),
        listOf(
            Item(
                titleRes = MR.strings.pref_category_downloads,
                subtitleRes = MR.strings.pref_downloads_summary,
                icon = MaterialSymbols.Rounded.Download,
                screen = SettingsDownloadScreen,
            ),
            Item(
                titleRes = MR.strings.browse,
                subtitleRes = MR.strings.pref_browse_summary,
                icon = MaterialSymbols.Rounded.Explore,
                screen = SettingsBrowseScreen,
            ),
            Item(
                titleRes = MR.strings.label_data_storage,
                subtitleRes = MR.strings.pref_backup_summary,
                icon = MaterialSymbols.Rounded.Storage,
                screen = SettingsDataScreen,
            ),
        ),
        listOf(
            Item(
                titleRes = MR.strings.pref_category_security,
                subtitleRes = MR.strings.pref_security_summary,
                icon = MaterialSymbols.Rounded.Security,
                screen = SettingsSecurityScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_advanced,
                subtitleRes = MR.strings.pref_advanced_summary,
                icon = MaterialSymbols.Rounded.Code,
                screen = SettingsAdvancedScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_about,
                formatSubtitle = {
                    "${stringResource(MR.strings.app_name)} ${getVersionName(buildTime = null)}"
                },
                icon = MaterialSymbols.Rounded.Info,
                screen = AboutRoute,
            ),
        ),
    )
}

/**
 * Opens settings at [screen], or at the main screen if null. In two panes, reuses open settings as the list pane and
 * shows Appearance when no [screen] is given.
 */
fun Navigator.openSettings(screen: NavKey? = null, twoPane: Boolean) {
    if (!twoPane) {
        push(screen ?: SettingsMainScreen)
        return
    }
    if (!popTo { it == SettingsMainScreen }) push(SettingsMainScreen)
    push(screen ?: SettingsAppearanceScreen)
}
