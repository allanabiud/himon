package com.allanabiud.himon.presentation.more.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.allanabiud.himon.presentation.core.components.PictureChoices
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.SliderItem
import com.allanabiud.himon.presentation.core.components.SwitchItem
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.presentation.more.settings.widget.EditTextPreferenceWidget
import com.allanabiud.himon.presentation.more.settings.widget.InfoWidget
import com.allanabiud.himon.presentation.more.settings.widget.ListPreferenceWidget
import com.allanabiud.himon.presentation.more.settings.widget.MultiSelectListPreferenceWidget
import kotlinx.coroutines.launch

@Composable
internal fun PreferenceItem(item: Preference.PreferenceItem<*, *>) {
    val scope = rememberCoroutineScope()
    when (item) {
        is Preference.PreferenceItem.SwitchPreference -> {
            val value by item.preference.collectAsState()
            SwitchItem(
                label = item.title,
                hint = item.subtitle,
                icon = item.icon,
                isNested = item.isNested,
                checked = value,
                onClick = {
                    scope.launch {
                        if (item.onValueChanged(!value)) {
                            item.preference.set(!value)
                        }
                    }
                },
            )
        }
        is Preference.PreferenceItem.SliderPreference -> {
            val value by item.preference.collectAsState()
            SliderItem(
                value = value,
                valueRange = item.valueRange,
                steps = item.steps,
                label = item.title,
                hint = item.subtitle,
                icon = item.icon,
                valueString = item.valueText(value),
                isNested = item.isNested,
                onChange = { newValue ->
                    scope.launch {
                        if (item.onValueChanged(newValue)) {
                            item.preference.set(newValue)
                        }
                    }
                },
            )
        }
        is Preference.PreferenceItem.ListPreference<*> -> {
            val value by item.preference.collectAsState()
            ListPreferenceWidget(
                value = value,
                title = item.title,
                subtitle = item.internalSubtitleProvider(value, item.entries),
                icon = item.icon,
                isNested = item.isNested,
                entries = item.entries,
                onValueChange = { newValue ->
                    scope.launch {
                        if (item.internalOnValueChanged(newValue!!)) {
                            item.internalSet(newValue)
                        }
                    }
                },
            )
        }
        is Preference.PreferenceItem.ChoicePreference<*> -> ChoicePreferenceItem(item)
        is Preference.PreferenceItem.PicturePreference<*> -> PicturePreferenceItem(item)
        is Preference.PreferenceItem.MultiSelectListPreference<*> -> {
            val values by item.preference.collectAsState()
            MultiSelectListPreferenceWidget(
                values = values,
                title = item.title,
                subtitle = item.internalSubtitleProvider(values, item.entries),
                icon = item.icon,
                entries = item.entries,
                onValuesChange = { newValues ->
                    scope.launch {
                        if (item.internalOnValueChanged(newValues)) {
                            item.internalSet(newValues)
                        }
                    }
                },
            )
        }
        is Preference.PreferenceItem.TextPreference -> {
            SettingsRow(
                label = item.title,
                hint = item.subtitle,
                icon = item.icon,
                trailing = item.widget,
                below = item.below,
                onClick = item.onClick,
            )
        }
        is Preference.PreferenceItem.EditTextPreference -> {
            val values by item.preference.collectAsState()
            EditTextPreferenceWidget(
                title = item.title,
                subtitle = item.subtitle,
                icon = item.icon,
                value = values,
                onConfirm = {
                    val accepted = item.onValueChanged(it)
                    if (accepted) item.preference.set(it)
                    accepted
                },
            )
        }
        is Preference.PreferenceItem.InfoPreference -> {
            InfoWidget(text = item.title)
        }
        is Preference.PreferenceItem.CustomPreference -> {
            item.content()
        }
    }
}

@Composable
private fun <T> ChoicePreferenceItem(item: Preference.PreferenceItem.ChoicePreference<T>) {
    val scope = rememberCoroutineScope()
    ListPreferenceWidget(
        value = item.value,
        title = item.title,
        subtitle = item.subtitle,
        icon = item.icon,
        entries = item.entries,
        onValueChange = { scope.launch { item.onValueChanged(it) } },
    )
}

@Composable
private fun <T> PicturePreferenceItem(item: Preference.PreferenceItem.PicturePreference<T>) {
    val scope = rememberCoroutineScope()
    PictureChoices(
        choices = item.choices,
        selected = item.value,
        onSelect = { scope.launch { item.onValueChanged(it) } },
        columns = item.columns,
    )
}
