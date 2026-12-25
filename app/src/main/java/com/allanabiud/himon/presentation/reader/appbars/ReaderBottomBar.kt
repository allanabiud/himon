package com.allanabiud.himon.presentation.reader.appbars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Settings
import com.allanabiud.himon.icons.materialsymbols.rounded.ViewCarousel
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.ui.reader.setting.ReaderMode
import com.allanabiud.himon.ui.reader.setting.ReadingMode

/**
 * Switches how the issue is read, and opens what goes above the bar.
 */
@Composable
fun ReaderBottomBar(
    modes: List<ReaderMode>,
    selectedMode: ReaderMode,
    pagedReadingMode: ReadingMode,
    onSelectMode: (ReaderMode) -> Unit,
    isFilmstripShown: Boolean,
    onToggleFilmstrip: () -> Unit,
    areOptionsShown: Boolean,
    onToggleOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ReaderBarColor,
    ) {
        Row(
            modifier = Modifier
                .height(ReaderBarHeight)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // All three are too wide to share the space with their titles.
            val fillsSpace = modes.size < ReaderMode.entries.size
            Row(
                modifier = Modifier
                    .then(if (fillsSpace) Modifier.weight(1f) else Modifier)
                    .selectableGroup(),
            ) {
                modes.forEach {
                    ModeButton(
                        modifier = if (fillsSpace) Modifier.weight(1f) else Modifier,
                        title = stringResource(it.titleRes),
                        icon = it.icon(pagedReadingMode),
                        isSelected = it == selectedMode,
                        isTitleShown = fillsSpace || it == selectedMode,
                        onClick = { onSelectMode(it) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(28.dp),
                )
                BarToggle(
                    title = stringResource(MR.strings.action_page_previews),
                    icon = MaterialSymbols.Rounded.ViewCarousel,
                    isOn = isFilmstripShown,
                    onClick = onToggleFilmstrip,
                )
                BarToggle(
                    title = stringResource(MR.strings.action_settings),
                    icon = MaterialSymbols.Rounded.Settings,
                    isOn = areOptionsShown,
                    onClick = onToggleOptions,
                )
            }
        }
    }
}

@Composable
private fun ModeButton(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    isTitleShown: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = title },
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = with(MaterialTheme.colorScheme) { if (isSelected) onPrimary else onSurface },
    ) {
        Row(
            modifier = Modifier
                .height(ButtonHeight)
                .widthIn(min = ModeButtonMinWidth)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            AnimatedVisibility(visible = isTitleShown) {
                Text(
                    text = title,
                    modifier = Modifier.padding(start = 8.dp),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun BarToggle(
    title: String,
    icon: ImageVector,
    isOn: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(ButtonHeight)
            .clip(CircleShape)
            .toggleable(value = isOn, role = Role.Switch, onValueChange = { onClick() }),
        color = if (isOn) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = with(MaterialTheme.colorScheme) { if (isOn) onSecondaryContainer else onSurface },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            modifier = Modifier.padding(12.dp),
        )
    }
}

private val ButtonHeight = 48.dp
private val ModeButtonMinWidth = 52.dp
