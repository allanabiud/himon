package com.allanabiud.himon.presentation.reader

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.panel.PanelModels
import com.allanabiud.himon.data.panel.PanelModels.State
import com.allanabiud.himon.data.panel.PanelModelsWorker
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Close
import com.allanabiud.himon.icons.materialsymbols.rounded.Download
import com.allanabiud.himon.icons.materialsymbols.rounded.ViewQuilt
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.more.settings.Preference
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import kotlinx.coroutines.CancellationException
import logcat.LogPriority

/** The [PanelModels.state], or null until it's known. */
@Composable
private fun rememberPanelModelsState(): State? {
    val models = LocalContext.current.appGraph.panelModels
    val state by models.state.collectAsStateWithLifecycle(initialValue = null)
    return state
}

/** Whether guided reading is downloaded, and so can be offered. */
@Composable
fun hasPanelModels(): Boolean {
    val folder by LocalContext.current.appGraph.panelModels.folder.collectAsStateWithLifecycle()
    return folder != null
}

@Composable
private fun panelModelsText(state: State?): String = when (state) {
    is State.Downloading -> if (state.isWaiting) {
        stringResource(MR.strings.guided_models_waiting)
    } else {
        stringResource(MR.strings.guided_models_downloading, state.percent)
    }
    State.Failed -> stringResource(MR.strings.guided_models_failed)
    is State.Ready -> stringResource(MR.strings.guided_models_ready)
    State.Missing, null -> stringResource(MR.strings.guided_models_info)
}

@Composable
private fun DownloadBar(state: State.Downloading) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
    // Checking and unpacking what arrived comes after the last percent
    if (state.isWaiting || state.percent !in 1..99) {
        LinearProgressIndicator(modifier = modifier)
    } else {
        LinearProgressIndicator(progress = { state.percent / 100f }, modifier = modifier)
    }
}

/** Downloads, updates and removes what guided reading needs. */
@Composable
fun guidedReadingDownloadGroup(preferences: ReaderPreferences): Preference.PreferenceGroup {
    val context = LocalContext.current
    val models = context.appGraph.panelModels
    val state = rememberPanelModelsState()
    val version = (state as? State.Ready)?.version
    val update by produceState<PanelModels.Release?>(initialValue = null, version) {
        value = null
        if (version != null) value = models.findUpdate(version)
    }

    var askToRemove by remember { mutableStateOf(false) }
    if (askToRemove) {
        AlertDialog(
            onDismissRequest = { askToRemove = false },
            title = { Text(stringResource(MR.strings.guided_models_remove)) },
            text = { Text(stringResource(MR.strings.guided_models_remove_info)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askToRemove = false
                        preferences.guidedReading.set(false)
                        models.delete()
                    },
                ) {
                    Text(stringResource(MR.strings.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { askToRemove = false }) { Text(stringResource(MR.strings.action_cancel)) }
            },
        )
    }

    return Preference.PreferenceGroup(
        title = stringResource(MR.strings.guided_reading),
        preferenceItems = listOf(
            Preference.PreferenceItem.TextPreference(
                title = stringResource(
                    if (version == null) MR.strings.guided_models_download else MR.strings.guided_reading,
                ),
                subtitle = update
                    ?.let {
                        stringResource(MR.strings.guided_models_update, Formatter.formatShortFileSize(context, it.size))
                    }
                    ?: panelModelsText(state),
                icon = MaterialSymbols.Rounded.ViewQuilt,
                widget = when {
                    state is State.Downloading -> {
                        {
                            IconButton(onClick = { PanelModelsWorker.stop(context) }) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Close,
                                    contentDescription = stringResource(MR.strings.action_cancel),
                                )
                            }
                        }
                    }
                    version == null || update != null -> {
                        {
                            IconButton(onClick = { PanelModelsWorker.start(context) }) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Download,
                                    contentDescription = stringResource(MR.strings.action_download),
                                )
                            }
                        }
                    }
                    else -> null
                },
                below = (state as? State.Downloading)?.let { { DownloadBar(it) } },
                onClick = {
                    when {
                        state is State.Downloading -> Unit
                        version == null || update != null -> PanelModelsWorker.start(context)
                        else -> askToRemove = true
                    }
                },
            ),
        ),
    )
}

/** Null too when it can't be told, as without a connection. */
private suspend fun PanelModels.findUpdate(version: Int): PanelModels.Release? = try {
    getLatest().takeIf { it.version > version }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    logcat(LogPriority.WARN, e) { "Couldn't look for newer guided reading models" }
    null
}

/** Offers the download to those who read by panels while it was still part of the app. */
@Composable
fun OfferGuidedReadingDownload() {
    val context = LocalContext.current
    val preferences = context.appGraph.readerPreferences
    val state = rememberPanelModelsState()
    var isShown by remember { mutableStateOf(false) }
    var wasOffered by remember { mutableStateOf(false) }
    var hasStarted by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        if (state is State.Ready) isShown = false
        if (state == null || wasOffered) return@LaunchedEffect
        wasOffered = true
        isShown = preferences.guidedReading.get() && (state == State.Missing || state == State.Failed)
    }
    if (!isShown) return

    val downloading = state as? State.Downloading
    AlertDialog(
        onDismissRequest = { isShown = false },
        title = { Text(stringResource(MR.strings.guided_models_download)) },
        text = {
            Column {
                Text(
                    if (downloading != null || (hasStarted && state == State.Failed)) {
                        panelModelsText(state)
                    } else {
                        stringResource(MR.strings.guided_models_needed)
                    },
                )
                downloading?.let { DownloadBar(it) }
            }
        },
        confirmButton = {
            if (downloading != null) {
                TextButton(onClick = { isShown = false }) { Text(stringResource(MR.strings.action_close)) }
            } else {
                TextButton(
                    onClick = {
                        hasStarted = true
                        PanelModelsWorker.start(context)
                    },
                ) {
                    Text(stringResource(MR.strings.action_download))
                }
            }
        },
        dismissButton = {
            if (downloading != null) {
                TextButton(onClick = { PanelModelsWorker.stop(context) }) {
                    Text(stringResource(MR.strings.action_cancel))
                }
            } else {
                TextButton(
                    onClick = {
                        isShown = false
                        preferences.guidedReading.set(false)
                    },
                ) {
                    Text(stringResource(MR.strings.action_not_now))
                }
            }
        },
    )
}
