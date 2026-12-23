package app.himon.presentation.components

import android.content.res.Configuration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import app.himon.core.common.preference.Preference
import app.himon.domain.library.model.LibraryDisplayMode
import app.himon.i18n.MR
import app.himon.presentation.core.components.SettingsChipRow
import app.himon.presentation.core.components.SliderItem
import app.himon.presentation.core.i18n.stringResource

private const val MAX_COLUMNS = 10

private val displayModes = listOf(
    MR.strings.action_display_grid to LibraryDisplayMode.CompactGrid,
    MR.strings.action_display_comfortable_grid to LibraryDisplayMode.ComfortableGrid,
    MR.strings.action_display_cover_only_grid to LibraryDisplayMode.CoverOnlyGrid,
    MR.strings.action_display_list to LibraryDisplayMode.List,
)

/**
 * The display mode and, for grids, how many [columns] to show, where 0 fits as many as there is room for.
 */
@Composable
fun DisplayModeItems(
    displayMode: LibraryDisplayMode,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
) {
    SettingsChipRow(MR.strings.action_display_mode) {
        displayModes.map { (titleRes, mode) ->
            FilterChip(
                selected = displayMode == mode,
                onClick = { onDisplayModeChange(mode) },
                label = { Text(stringResource(titleRes)) },
            )
        }
    }
    if (displayMode != LibraryDisplayMode.List) {
        SliderItem(
            value = columns,
            valueRange = 0..MAX_COLUMNS,
            label = stringResource(MR.strings.pref_library_columns),
            valueString = if (columns > 0) columns.toString() else stringResource(MR.strings.label_auto),
            onChange = onColumnsChange,
            pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}

@Composable
fun columnsPreference(portrait: Preference<Int>, landscape: Preference<Int>): Preference<Int> =
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) landscape else portrait
