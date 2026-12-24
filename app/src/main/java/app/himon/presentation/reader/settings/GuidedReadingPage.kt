package app.himon.presentation.reader.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.himon.i18n.MR
import app.himon.presentation.core.components.CheckboxItem
import app.himon.presentation.core.components.SettingsChipRow
import app.himon.presentation.core.components.SliderItem
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.ui.reader.setting.ReaderPreferences
import app.himon.ui.reader.setting.ReaderSettingsViewModel
import app.himon.ui.reader.viewer.GuidedCare
import java.text.NumberFormat

@Composable
internal fun ColumnScope.GuidedReadingPage(viewModel: ReaderSettingsViewModel) {
    val preferences = viewModel.preferences
    val numberFormat = remember { NumberFormat.getPercentInstance() }

    val guidedReading by preferences.guidedReading.collectAsState()
    SettingsChipRow(MR.strings.pref_guided_double_tap) {
        listOf(
            true to MR.strings.guided_double_tap_focus,
            false to MR.strings.guided_double_tap_zoom,
        ).map { (value, label) ->
            FilterChip(
                selected = guidedReading == value,
                onClick = { preferences.guidedReading.set(value) },
                label = { Text(stringResource(label)) },
            )
        }
    }
    if (!guidedReading) return

    val care by preferences.guidedCare.collectAsState()
    SettingsChipRow(MR.strings.pref_guided_care) {
        GuidedCare.entries.map {
            FilterChip(
                selected = care == it,
                onClick = { preferences.guidedCare.set(it) },
                label = { Text(stringResource(it.titleRes)) },
            )
        }
    }

    val space by preferences.guidedSpace.collectAsState()
    SliderItem(
        value = space,
        valueRange = ReaderPreferences.GUIDED_SPACE_RANGE,
        label = stringResource(MR.strings.pref_guided_space),
        valueString = numberFormat.format(space / 100f),
        onChange = preferences.guidedSpace::set,
        pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )

    val dim by preferences.guidedDim.collectAsState()
    SliderItem(
        value = dim,
        valueRange = ReaderPreferences.GUIDED_DIM_RANGE,
        steps = ReaderPreferences.GUIDED_DIM_STEPS,
        label = stringResource(MR.strings.pref_guided_dim),
        valueString = numberFormat.format(dim / 100f),
        onChange = preferences.guidedDim::set,
        pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )

    val dimColor by preferences.guidedDimColor.collectAsState()
    SettingsChipRow(MR.strings.pref_guided_dim_color) {
        ReaderPreferences.DimColor.entries.map {
            FilterChip(
                selected = dimColor == it,
                onClick = { preferences.guidedDimColor.set(it) },
                label = { Text(stringResource(it.titleRes)) },
            )
        }
    }

    CheckboxItem(
        label = stringResource(MR.strings.pref_guided_center_panels),
        pref = preferences.guidedCenterPanels,
    )
    CheckboxItem(
        label = stringResource(MR.strings.pref_guided_move_through_text),
        pref = preferences.guidedMoveThroughText,
    )
    val moveThroughText by preferences.guidedMoveThroughText.collectAsState()
    if (moveThroughText) {
        CheckboxItem(
            label = stringResource(MR.strings.pref_guided_panel_before_text),
            pref = preferences.guidedPanelBeforeText,
            modifier = Modifier.padding(start = NestedPadding),
        )
        CheckboxItem(
            label = stringResource(MR.strings.pref_guided_panel_after_text),
            pref = preferences.guidedPanelAfterText,
            modifier = Modifier.padding(start = NestedPadding),
        )
    }
    CheckboxItem(
        label = stringResource(MR.strings.pref_guided_whole_page_first),
        pref = preferences.guidedWholePageFirst,
    )
    CheckboxItem(
        label = stringResource(MR.strings.pref_guided_whole_page_after),
        pref = preferences.guidedWholePageAfter,
    )
}

// Puts the checkbox below the label of the one it depends on
private val NestedPadding = 48.dp
