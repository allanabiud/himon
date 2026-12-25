package app.himon.ui.reader.viewer.webgpu

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.himon.core.common.preference.Preference
import app.himon.core.common.util.system.logcat
import app.himon.domain.series.model.readingMode
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.Add
import app.himon.icons.materialsymbols.rounded.Delete
import app.himon.icons.materialsymbols.rounded.DragHandle
import app.himon.icons.materialsymbols.rounded.KeyboardArrowDown
import app.himon.icons.materialsymbols.rounded.KeyboardArrowUp
import app.himon.icons.materialsymbols.rounded.Refresh
import app.himon.presentation.core.components.ChoiceItem
import app.himon.presentation.core.components.GroupedRows
import app.himon.presentation.core.components.SettingsGroup
import app.himon.presentation.core.components.SettingsRow
import app.himon.presentation.core.components.SliderItem
import app.himon.presentation.core.components.SwitchItem
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.more.settings.PreferenceItem
import app.himon.presentation.reader.settings.seriesRotationOption
import app.himon.ui.reader.setting.ReaderPreferences
import app.himon.ui.reader.setting.ReaderSettingsViewModel
import app.himon.ui.reader.setting.ReadingMode
import ca.mpreg.webgpuviewer.renderer.ImageFilterWgsl
import ca.mpreg.webgpuviewer.renderer.Sampler
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import logcat.LogPriority
import sh.calvin.reorderable.ReorderableColumn
import java.text.NumberFormat
import kotlin.math.roundToInt

/**
 * How the WebGPU viewers show pages.
 */
@Composable
internal fun WebGpuPageOptions(viewModel: ReaderSettingsViewModel, modifier: Modifier = Modifier) {
    val preferences = viewModel.preferences
    val readingMode by viewModel.readingMode.collectAsState()
    val isPaged = readingMode.type is ReadingMode.ViewerType.Pager
    val dualPageView by preferences.dualPageView.collectAsState()
    val configuration = LocalConfiguration.current
    val isDual = isPaged && when (dualPageView) {
        ReaderPreferences.DualPageView.NEVER -> false
        ReaderPreferences.DualPageView.ALWAYS -> true
        ReaderPreferences.DualPageView.WIDE -> configuration.screenWidthDp > configuration.screenHeightDp
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        WebGpuShaders.prune(
            context,
            listOf(
                preferences.imageFilters,
                preferences.tileFilters,
                preferences.upscaler,
                preferences.downscaler,
            ),
        )
    }

    Column(modifier = modifier) {
        SettingsGroup(title = stringResource(MR.strings.page_size_header)) {
            if (isPaged) {
                EnumItem(
                    label = stringResource(MR.strings.pref_dual_page_view),
                    pref = preferences.dualPageView,
                    options = ReaderPreferences.DualPageView.entries.associateWith { stringResource(it.titleRes) },
                )
            }
            when {
                !isPaged -> StripSizeItems(preferences, hasGaps = readingMode == ReadingMode.CONTINUOUS_VERTICAL)
                !isDual -> SinglePageItems(preferences)
            }
            PreferenceItem(seriesRotationOption(viewModel))
            SwitchItem(
                label = stringResource(MR.strings.pref_disable_double_tap_gestures),
                pref = preferences.disableDoubleTapGestures,
            )
            if (isPaged) TransitionItems(preferences, isDual)
        }

        SettingsGroup(title = stringResource(MR.strings.renderer_header)) {
            SwitchItem(
                label = stringResource(MR.strings.pref_fast_rendering_only),
                pref = preferences.fastRenderingOnly,
            )
            val fastRenderingOnly by preferences.fastRenderingOnly.collectAsState()
            if (!fastRenderingOnly) {
                SwitchItem(
                    label = stringResource(MR.strings.pref_hold_until_final),
                    pref = preferences.holdUntilFinal,
                )
                SamplerItem(MR.strings.pref_upscaler, Sampler.CATMULL_ROM_FILE, preferences.upscaler)
                SamplerItem(MR.strings.pref_downscaler, Sampler.BOX_FILE, preferences.downscaler)
            }
        }
        val fastRenderingOnly by preferences.fastRenderingOnly.collectAsState()
        if (!fastRenderingOnly) {
            ShaderList(MR.strings.pref_image_filters, preferences.imageFilters)
            ShaderList(MR.strings.pref_tile_filters, preferences.tileFilters)
        }
    }
}

@Composable
private fun StripSizeItems(preferences: ReaderPreferences, hasGaps: Boolean) {
    val numberFormat = remember { NumberFormat.getPercentInstance() }
    val minWidth by preferences.continuousMinWidth.collectAsState()
    SliderItem(
        value = minWidth,
        valueRange = 1..100,
        label = stringResource(MR.strings.pref_continuous_minwidth),
        valueString = numberFormat.format(minWidth / 100f),
        onChange = preferences.continuousMinWidth::set,
    )
    if (hasGaps) {
        val gap by preferences.continuousGap.collectAsState()
        SliderItem(
            value = gap,
            valueRange = 1..100,
            label = stringResource(MR.strings.pref_continuous_gap),
            valueString = numberFormat.format(gap / 100f),
            onChange = preferences.continuousGap::set,
        )
    }
    SwitchItem(
        label = stringResource(MR.strings.pref_webtoon_disable_zoom_out),
        pref = preferences.webtoonDisableZoomOut,
    )
    SwitchItem(
        label = stringResource(MR.strings.pref_crop_borders),
        pref = preferences.cropBorders,
    )
}

@Composable
private fun SinglePageItems(preferences: ReaderPreferences) {
    EnumItem(
        label = stringResource(MR.strings.pref_image_scale_type),
        pref = preferences.imageScaleType,
        options = ReaderPreferences.ImageScaleTypeWebGpuViewer
            .associate { ReaderPreferences.ImageScaleType.indexOf(it) + 1 to stringResource(it) },
    )
    SwitchItem(
        label = stringResource(MR.strings.pref_crop_borders),
        pref = preferences.cropBorders,
    )
    val cropBorders by preferences.cropBorders.collectAsState()
    if (cropBorders) {
        SwitchItem(
            label = stringResource(MR.strings.pref_crop_instead_of_zoom),
            pref = preferences.cropInsteadOfZoom,
        )
    }
    SwitchItem(
        label = stringResource(MR.strings.pref_landscape_zoom),
        pref = preferences.landscapeZoom,
    )
}

@Composable
private fun TransitionItems(preferences: ReaderPreferences, isDual: Boolean) {
    EnumItem(
        label = stringResource(if (isDual) MR.strings.pref_cutout_mode_dual else MR.strings.pref_cutout_mode),
        pref = if (isDual) preferences.cutoutModeDual else preferences.cutoutMode,
        options = ReaderPreferences.CutoutMode.entries.associateWith { stringResource(it.titleRes) },
    )
    val transitions = if (isDual) {
        ReaderPreferences.TransitionAnimation.entries - ReaderPreferences.TransitionAnimation.FLIP_LEFT -
            ReaderPreferences.TransitionAnimation.FLIP_RIGHT
    } else {
        ReaderPreferences.TransitionAnimation.entries
    }
    EnumItem(
        label = stringResource(
            if (isDual) MR.strings.pref_transition_animation_dual else MR.strings.pref_transition_animation,
        ),
        pref = if (isDual) preferences.transitionAnimationDual else preferences.transitionAnimation,
        options = transitions.associateWith { stringResource(it.titleRes) },
    )
}

@Composable
private fun <T> EnumItem(label: String, pref: Preference<T>, options: Map<T, String>) {
    val selected by pref.collectAsState()
    ChoiceItem(label = label, options = options, selected = selected, onSelect = pref::set)
}

/** Imports into [pref] - see [WebGpuShaders.import]. Shows its own errors. */
@Composable
private fun rememberShaderPicker(pref: Preference<List<WebGpuShader>>, sampler: Boolean): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }

    val pickShader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                WebGpuShaders.import(context, uri, pref, sampler)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e)
                error = e.message ?: e.toString()
            }
        }
    }

    error?.let { message ->
        AlertDialog(
            onDismissRequest = { error = null },
            confirmButton = {
                TextButton(onClick = { error = null }) {
                    Text(stringResource(MR.strings.action_ok))
                }
            },
            title = { Text(stringResource(MR.strings.image_filter_invalid)) },
            text = {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = message,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
        )
    }

    return {
        try {
            pickShader.launch(arrayOf("*/*"))
        } catch (e: ActivityNotFoundException) {
            error = e.message ?: e.toString()
        }
    }
}

@Composable
private fun SamplerItem(labelRes: StringResource, defaultName: String, pref: Preference<List<WebGpuShader>>) {
    val context = LocalContext.current
    val shader = pref.collectAsState().value.firstOrNull()
    val pick = rememberShaderPicker(pref, sampler = true)

    SettingsRow(
        label = stringResource(labelRes),
        hint = shader?.name ?: defaultName,
        hintColor = MaterialTheme.colorScheme.primary,
        onClick = pick,
        trailing = shader?.let {
            {
                IconButton(onClick = { WebGpuShaders.remove(context, pref, it) }) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Delete,
                        contentDescription = stringResource(MR.strings.action_remove),
                    )
                }
            }
        },
    )
}

@Composable
private fun ShaderList(labelRes: StringResource, pref: Preference<List<WebGpuShader>>) {
    val context = LocalContext.current
    val filters by pref.collectAsState()
    val pick = rememberShaderPicker(pref, sampler = false)

    SettingsGroup(title = stringResource(labelRes)) {
        ReorderableColumn(
            list = filters,
            verticalArrangement = Arrangement.spacedBy(GroupedRows.RowGap),
            onSettle = { from, to ->
                // The indices are into the list as drawn, which the preference may have moved past.
                val moved = filters.toMutableList().apply { add(to, removeAt(from)) }
                val current = pref.get()
                val files = current.mapTo(HashSet()) { it.file }
                val kept = moved.filter { it.file in files }
                val keptFiles = kept.mapTo(HashSet()) { it.file }
                pref.set(kept + current.filter { it.file !in keptFiles })
            },
        ) { _, shader, _ ->
            key(shader.file) {
                val params by produceState(emptyList<ImageFilterWgsl.Param>(), shader.file) {
                    value = WebGpuShaders.params(context, shader)
                }
                var expanded by rememberSaveable { mutableStateOf(false) }
                ReorderableItem {
                    Column(modifier = Modifier.background(GroupedRows.rowColor)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = GroupedRows.MinHeight)
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.DragHandle,
                                contentDescription = null,
                                modifier = Modifier.draggableHandle(),
                            )
                            Text(
                                text = shader.name,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = MaterialTheme.padding.medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (params.isNotEmpty()) {
                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(
                                        imageVector = if (expanded) {
                                            MaterialSymbols.Rounded.KeyboardArrowUp
                                        } else {
                                            MaterialSymbols.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = stringResource(MR.strings.shader_parameters),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { WebGpuShaders.remove(context, pref, shader) },
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Delete,
                                    contentDescription = stringResource(MR.strings.action_delete),
                                )
                            }
                        }
                        if (expanded) ShaderParams(pref, shader, params)
                    }
                }
            }
        }
        SettingsRow(
            label = stringResource(MR.strings.action_add_shader),
            icon = MaterialSymbols.Rounded.Add,
            onClick = pick,
        )
    }
}

private const val SLIDER_POSITIONS = 100

@Composable
private fun ShaderParams(
    pref: Preference<List<WebGpuShader>>,
    shader: WebGpuShader,
    params: List<ImageFilterWgsl.Param>,
) {
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 3 } }
    params.forEach { param ->
        key(param.name) {
            val value = shader.values[param.name] ?: param.default
            val integer = param.type != ImageFilterWgsl.ParamType.Float

            // The default is stored as no value, so a later default in the file takes over.
            fun set(new: Float?) = WebGpuShaders.setValue(pref, shader, param.name, new?.takeIf { it != param.default })

            val min = param.minimum
            val max = param.maximum
            val title = "${param.name} (${param.type.name.lowercase()})"
            val meta = if (min != null && max != null) {
                stringResource(
                    MR.strings.shader_param_range,
                    format.format(min),
                    format.format(max),
                    format.format(param.default),
                )
            } else {
                stringResource(MR.strings.shader_param_default, format.format(param.default))
            }
            val subtitle = listOf(param.description, meta).filter { it.isNotEmpty() }.joinToString("\n")

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (min != null && max != null && max > min) {
                    val span = max - min
                    val positions = if (integer && span <= SLIDER_POSITIONS) span.toInt() else SLIDER_POSITIONS
                    val position = ((value - min) / span * positions).roundToInt().coerceIn(0, positions)
                    SliderItem(
                        value = position,
                        valueRange = 0..positions,
                        steps = 0,
                        label = title,
                        hint = subtitle,
                        valueString = format.format(value),
                        onChange = {
                            val new = min + span * it / positions
                            set(if (integer) new.roundToInt().toFloat() else new)
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    var text by remember(value) { mutableStateOf(format.format(value)) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { new ->
                            text = new
                            val parsed = runCatching { format.parse(new)?.toFloat() }.getOrNull()
                            if (parsed != null && parsed.isFinite()) {
                                set(if (integer) parsed.roundToInt().toFloat() else parsed)
                            }
                        },
                        label = { Text(title) },
                        supportingText = { Text(subtitle) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                IconButton(
                    onClick = { set(null) },
                    enabled = param.name in shader.values,
                    modifier = Modifier.padding(end = MaterialTheme.padding.small),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Refresh,
                        contentDescription = stringResource(MR.strings.action_reset),
                    )
                }
            }
        }
    }
}
