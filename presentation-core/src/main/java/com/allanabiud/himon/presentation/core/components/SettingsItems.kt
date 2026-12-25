package com.allanabiud.himon.presentation.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.preference.toggle
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.ArrowDownward
import com.allanabiud.himon.icons.materialsymbols.rounded.ArrowUpward
import com.allanabiud.himon.icons.materialsymbols.rounded.KeyboardArrowDown
import com.allanabiud.himon.presentation.core.components.material.DISABLED_ALPHA
import com.allanabiud.himon.presentation.core.components.material.Slider
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.collectAsState

/**
 * Settings that belong together, drawn as one rounded group of rows.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.padding(horizontal = GroupedRows.SidePadding)) {
        if (title != null) GroupTitle(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GroupedRows.CornerSize)),
            verticalArrangement = Arrangement.spacedBy(GroupedRows.RowGap),
            content = content,
        )
    }
}

/**
 * The base of every row: its [icon], a [label] with a [hint] below it, and [trailing] at its end.
 *
 * @param isNested whether it depends on the row above it, which is shown by indenting it.
 */
@Composable
fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    hintColor: Color = Color.Unspecified,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    isNested: Boolean = false,
    below: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer else GroupedRows.rowColor,
            )
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = GroupedRows.MinHeight)
            .padding(start = if (isNested) NestedPadding else RowPadding, end = RowPadding)
            .padding(vertical = 10.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IconGap),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = contentColor,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = contentColor,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    color = when {
                        hintColor != Color.Unspecified -> hintColor
                        isSelected -> contentColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            below?.invoke()
        }
        trailing?.invoke()
    }
}

@Composable
fun SwitchItem(
    label: String,
    pref: Preference<Boolean>,
    modifier: Modifier = Modifier,
    hint: String? = null,
    icon: ImageVector? = null,
    isNested: Boolean = false,
) {
    val checked by pref.collectAsState()
    SwitchItem(
        label = label,
        checked = checked,
        onClick = { pref.toggle() },
        modifier = modifier,
        hint = hint,
        icon = icon,
        isNested = isNested,
    )
}

@Composable
fun SwitchItem(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isNested: Boolean = false,
) {
    SettingsRow(
        label = label,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = { onClick() },
        ),
        hint = hint,
        icon = icon,
        enabled = enabled,
        isNested = isNested,
        trailing = { Switch(checked = checked, onCheckedChange = null) },
    )
}

/**
 * A way to sort. The selected one is filled and tells the order, which selecting it again reverses.
 */
@Composable
fun SortItem(
    label: String,
    sortDescending: Boolean?,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    orderDescription: String? = null,
) {
    BaseSortItem(
        label = label,
        icon = icon,
        isSelected = sortDescending != null,
        orderIcon = if (sortDescending == true) {
            MaterialSymbols.Rounded.ArrowDownward
        } else {
            MaterialSymbols.Rounded.ArrowUpward
        },
        orderDescription = orderDescription,
        onClick = onClick,
    )
}

@Composable
fun BaseSortItem(
    label: String,
    icon: ImageVector?,
    isSelected: Boolean,
    orderIcon: ImageVector,
    onClick: () -> Unit,
    orderDescription: String? = null,
) {
    SettingsRow(
        label = label,
        icon = icon,
        isSelected = isSelected,
        onClick = onClick,
        trailing = {
            if (isSelected) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (orderDescription != null) {
                        Text(
                            text = orderDescription,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Icon(
                        imageVector = orderIcon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        },
    )
}

@Composable
fun SliderItem(
    value: Int,
    valueRange: IntProgression,
    label: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    icon: ImageVector? = null,
    steps: Int = with(valueRange) { (last - first) - 1 },
    valueString: String = value.toString(),
    isNested: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GroupedRows.rowColor)
            .padding(start = if (isNested) NestedPadding else RowPadding, end = RowPadding)
            .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(IconGap),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(IconGap)) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = valueString,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Slider(
                value = value,
                onValueChange = f@{
                    if (it == value) return@f
                    onChange(it)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                valueRange = valueRange,
                steps = steps,
            )
        }
    }
}

/**
 * A setting with a few [options], which it opens below itself.
 */
@Composable
fun <T> ChoiceItem(
    label: String,
    options: Map<out T, String>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = options[selected],
    icon: ImageVector? = null,
    isNested: Boolean = false,
) {
    ExpandableItem(label = label, hint = hint, modifier = modifier, icon = icon, isNested = isNested) {
        ChoiceChips(
            options = options,
            isSelected = { it == selected },
            onSelect = onSelect,
            modifier = Modifier.padding(
                start = if (isNested) NestedPadding else RowPadding,
                end = RowPadding,
                bottom = 8.dp,
            ),
        )
    }
}

/**
 * A row that opens [content] below itself.
 */
@Composable
fun ExpandableItem(
    label: String,
    hint: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isNested: Boolean = false,
    content: @Composable () -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.background(GroupedRows.rowColor)) {
        SettingsRow(
            label = label,
            hint = hint,
            hintColor = MaterialTheme.colorScheme.primary,
            icon = icon,
            isNested = isNested,
            onClick = { isExpanded = !isExpanded },
            trailing = {
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(if (isExpanded) 180f else 0f),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            },
        )
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            content()
        }
    }
}

@Composable
private fun <T> ChoiceChips(
    options: Map<out T, String>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = isSelected(value),
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
fun TriStateItem(label: String, pref: Preference<TriState>, icon: ImageVector? = null) {
    val state by pref.collectAsState()
    TriStateItem(label = label, state = state, onChange = pref::set, icon = icon)
}

/**
 * Whether to show only what has something, only what doesn't, or both.
 */
@Composable
fun TriStateItem(
    label: String,
    state: TriState,
    onChange: (TriState) -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    SettingsRow(
        label = label,
        icon = icon,
        enabled = enabled,
        trailing = {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(SegmentHeight / 2)),
                horizontalArrangement = Arrangement.spacedBy(GroupedRows.RowGap),
            ) {
                TriStateSegments.forEach { (segment, titleRes) ->
                    val isSelected = segment == state
                    Box(
                        modifier = Modifier
                            .background(
                                when {
                                    !isSelected -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    segment == TriState.DISABLED -> MaterialTheme.colorScheme.outlineVariant
                                    else -> MaterialTheme.colorScheme.primary
                                },
                            )
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onChange(segment) },
                            )
                            .defaultMinSize(minWidth = 38.dp, minHeight = SegmentHeight)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            color = if (isSelected && segment != TriState.DISABLED) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun TextItem(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .background(GroupedRows.rowColor)
            .padding(start = RowPadding, end = RowPadding, top = 4.dp, bottom = 12.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(text = label) },
        value = value,
        onValueChange = onChange,
        singleLine = true,
    )
}

/**
 * How rows look that are drawn as one rounded group, whether in a column or a lazy list.
 */
object GroupedRows {
    val CornerSize = 20.dp
    val RowGap = 2.dp
    val SidePadding = 12.dp

    /** Between a group and the next one, when it has no title. */
    val GroupGap = 8.dp
    val MinHeight = 56.dp

    val rowColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalGroupedRowColor.current ?: MaterialTheme.colorScheme.groupedRow

    /**
     * The shape of the row at [index] of [count], rounded where the group ends.
     */
    fun shape(index: Int, count: Int): Shape = shape(isFirst = index == 0, isLast = index == count - 1)

    internal fun shape(isFirst: Boolean, isLast: Boolean): Shape = when {
        isFirst && isLast -> SingleShape
        isFirst -> FirstShape
        isLast -> LastShape
        else -> MiddleShape
    }

    private val SingleShape = RoundedCornerShape(CornerSize)
    private val FirstShape = RoundedCornerShape(topStart = CornerSize, topEnd = CornerSize)
    private val LastShape = RoundedCornerShape(bottomStart = CornerSize, bottomEnd = CornerSize)
    private val MiddleShape = RoundedCornerShape(0.dp)
}

/**
 * Draws a row of a lazy list as the one at [index] of [count] in a group.
 */
@Composable
fun Modifier.groupedRow(index: Int, count: Int, isSelected: Boolean = false): Modifier =
    groupedRow(isFirst = index == 0, isLast = index == count - 1, isSelected = isSelected)

/**
 * Draws a row of a lazy list as part of a group that starts and ends as told.
 */
@Composable
fun Modifier.groupedRow(isFirst: Boolean, isLast: Boolean, isSelected: Boolean = false): Modifier = this
    .padding(horizontal = GroupedRows.SidePadding)
    .padding(bottom = if (isLast) 0.dp else GroupedRows.RowGap)
    .clip(GroupedRows.shape(isFirst, isLast))
    .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else GroupedRows.rowColor)

/**
 * The title above a group of rows.
 */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(top = 16.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

private val TriStateSegments = listOf(
    TriState.DISABLED to MR.strings.filter_any,
    TriState.ENABLED_IS to MR.strings.filter_yes,
    TriState.ENABLED_NOT to MR.strings.filter_no,
)

private val RowPadding = 16.dp
private val IconSize = 24.dp
private val IconGap = 16.dp
private val NestedPadding = RowPadding + IconSize + IconGap
private val SegmentHeight = 36.dp
