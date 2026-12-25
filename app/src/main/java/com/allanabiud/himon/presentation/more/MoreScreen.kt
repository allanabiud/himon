package com.allanabiud.himon.presentation.more

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.Constants
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Help
import com.allanabiud.himon.icons.materialsymbols.automirroredrounded.Label
import com.allanabiud.himon.icons.materialsymbols.rounded.CloudOff
import com.allanabiud.himon.icons.materialsymbols.rounded.Download
import com.allanabiud.himon.icons.materialsymbols.rounded.Eyeglasses2
import com.allanabiud.himon.icons.materialsymbols.rounded.QueryStats
import com.allanabiud.himon.icons.materialsymbols.rounded.ReleaseAlert
import com.allanabiud.himon.icons.materialsymbols.rounded.Settings
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.ScrollbarLazyColumn
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.ui.more.DownloadQueueState

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    newUpdatesCount: Int,
    onClickUpdates: () -> Unit,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickSettings: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    Scaffold { contentPadding ->
        ScrollbarLazyColumn(contentPadding = contentPadding + PaddingValues(bottom = 16.dp)) {
            item {
                LogoHeader(
                    iconPadding = PaddingValues(vertical = 32.dp),
                )
            }
            item {
                SettingsGroup {
                    SwitchItem(
                        label = stringResource(MR.strings.label_downloaded_only),
                        hint = stringResource(MR.strings.downloaded_only_summary),
                        icon = MaterialSymbols.Rounded.CloudOff,
                        checked = downloadedOnly,
                        onClick = { onDownloadedOnlyChange(!downloadedOnly) },
                    )
                    SwitchItem(
                        label = stringResource(MR.strings.pref_incognito_mode),
                        hint = stringResource(MR.strings.pref_incognito_mode_summary),
                        icon = MaterialSymbols.Rounded.Eyeglasses2,
                        checked = incognitoMode,
                        onClick = { onIncognitoModeChange(!incognitoMode) },
                    )
                }
            }
            item {
                SettingsGroup(modifier = Modifier.padding(top = GroupedRows.GroupGap)) {
                    SettingsRow(
                        label = stringResource(MR.strings.label_recent_updates),
                        hint = if (newUpdatesCount > 0) {
                            pluralStringResource(
                                MR.plurals.notification_issues_generic,
                                count = newUpdatesCount,
                                newUpdatesCount,
                            )
                        } else {
                            null
                        },
                        icon = MaterialSymbols.Rounded.ReleaseAlert,
                        onClick = onClickUpdates,
                    )
                    val downloadQueueState = downloadQueueStateProvider()
                    SettingsRow(
                        label = stringResource(MR.strings.label_download_queue),
                        hint = when (downloadQueueState) {
                            DownloadQueueState.Stopped -> null
                            is DownloadQueueState.Paused -> {
                                val pending = downloadQueueState.pending
                                if (pending == 0) {
                                    stringResource(MR.strings.paused)
                                } else {
                                    "${stringResource(MR.strings.paused)} • ${
                                        pluralStringResource(
                                            MR.plurals.download_queue_summary,
                                            count = pending,
                                            pending,
                                        )
                                    }"
                                }
                            }
                            is DownloadQueueState.Downloading -> {
                                val pending = downloadQueueState.pending
                                pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
                            }
                        },
                        icon = MaterialSymbols.Rounded.Download,
                        onClick = onClickDownloadQueue,
                    )
                    SettingsRow(
                        label = stringResource(MR.strings.categories),
                        icon = MaterialSymbols.AutoMirroredRounded.Label,
                        onClick = onClickCategories,
                    )
                    SettingsRow(
                        label = stringResource(MR.strings.label_stats),
                        icon = MaterialSymbols.Rounded.QueryStats,
                        onClick = onClickStats,
                    )
                }
            }
            item {
                SettingsGroup(modifier = Modifier.padding(top = GroupedRows.GroupGap)) {
                    SettingsRow(
                        label = stringResource(MR.strings.label_settings),
                        icon = MaterialSymbols.Rounded.Settings,
                        onClick = onClickSettings,
                    )
                    SettingsRow(
                        label = stringResource(MR.strings.label_help),
                        icon = MaterialSymbols.AutoMirroredRounded.Help,
                        onClick = { uriHandler.openUri(Constants.URL_HELP) },
                    )
                }
            }
        }
    }
}
