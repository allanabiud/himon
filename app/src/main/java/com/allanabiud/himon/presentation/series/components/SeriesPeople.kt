package com.allanabiud.himon.presentation.series.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.series.model.Creator
import com.allanabiud.himon.domain.series.model.names
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.EditNote
import com.allanabiud.himon.icons.materialsymbols.rounded.Group
import com.allanabiud.himon.icons.materialsymbols.rounded.Image
import com.allanabiud.himon.icons.materialsymbols.rounded.InkPen
import com.allanabiud.himon.icons.materialsymbols.rounded.MatchCase
import com.allanabiud.himon.icons.materialsymbols.rounded.Palette
import com.allanabiud.himon.icons.materialsymbols.rounded.Person
import com.allanabiud.himon.icons.materialsymbols.rounded.Translate
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Brush
import com.allanabiud.himon.presentation.components.AdaptiveSheet
import com.allanabiud.himon.presentation.core.components.GroupTitle
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.clickableNoIndication
import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.util.system.copyToClipboard
import dev.icerock.moko.resources.StringResource

/**
 * Rows of names for a series' creators and for its characters and teams. The sheets have the creators' roles.
 */
@Composable
internal fun SeriesPeople(
    creators: List<Creator>,
    characters: List<String>,
    teams: List<String>,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        NameRow(
            icon = MaterialSymbols.Rounded.Person,
            title = MR.strings.creators,
            names = remember(creators) { creators.sortedBy { it.role }.map { it.name }.distinct() },
            groups = CreatorRole.entries.map { NameGroup(it.icon, it.groupTitle, creators.names(it)) },
            onClick = onClick,
        )
        NameRow(
            icon = MaterialSymbols.Rounded.Group,
            title = when {
                teams.isEmpty() -> MR.strings.characters
                characters.isEmpty() -> MR.strings.teams
                else -> MR.strings.characters_and_teams
            },
            names = characters + teams,
            groups = listOf(
                NameGroup(MaterialSymbols.Rounded.Person, MR.strings.characters, characters),
                NameGroup(MaterialSymbols.Rounded.Group, MR.strings.teams, teams),
            ),
            onClick = onClick,
        )
    }
}

private class NameGroup(val icon: ImageVector, val title: StringResource, val names: List<String>)

@Composable
private fun NameRow(
    icon: ImageVector,
    title: StringResource,
    names: List<String>,
    groups: List<NameGroup>,
    onClick: (String) -> Unit,
) {
    if (names.isEmpty()) return
    var isListShown by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.medium)
            .padding(top = MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(MR.strings.names_see_all, names.size),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickableNoIndication { isListShown = true }
                .padding(vertical = MaterialTheme.padding.small),
        )
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        items(names.take(MAX_NAMES)) { TagsChip(text = it, onClick = { onClick(it) }) }
    }

    if (isListShown) {
        NamesSheet(
            groups = groups,
            onClick = {
                isListShown = false
                onClick(it)
            },
            onDismissRequest = { isListShown = false },
        )
    }
}

private const val MAX_NAMES = 12

@Composable
private fun NamesSheet(
    groups: List<NameGroup>,
    onClick: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
            groups.forEach { nameGroup(it, onClick) }
        }
    }
}

private fun LazyListScope.nameGroup(group: NameGroup, onClick: (String) -> Unit) {
    if (group.names.isEmpty()) return
    item {
        Row(
            modifier = Modifier.padding(start = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = group.icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GroupTitle(text = stringResource(group.title))
        }
    }
    itemsIndexed(group.names) { index, name ->
        val context = LocalContext.current
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .groupedRow(index, group.names.size)
                .combinedClickable(
                    onLongClick = { context.copyToClipboard(name, name) },
                    onClick = { onClick(name) },
                )
                .padding(horizontal = MaterialTheme.padding.medium, vertical = 14.dp),
        )
    }
}

private val CreatorRole.icon: ImageVector
    get() = when (this) {
        CreatorRole.WRITER -> MaterialSymbols.Rounded.Person
        CreatorRole.PENCILLER -> MaterialSymbols.RoundedFilled.Brush
        CreatorRole.INKER -> MaterialSymbols.Rounded.InkPen
        CreatorRole.COLORIST -> MaterialSymbols.Rounded.Palette
        CreatorRole.LETTERER -> MaterialSymbols.Rounded.MatchCase
        CreatorRole.COVER_ARTIST -> MaterialSymbols.Rounded.Image
        CreatorRole.EDITOR -> MaterialSymbols.Rounded.EditNote
        CreatorRole.TRANSLATOR -> MaterialSymbols.Rounded.Translate
        CreatorRole.OTHER -> MaterialSymbols.Rounded.Group
    }

private val CreatorRole.groupTitle: StringResource
    get() = when (this) {
        CreatorRole.WRITER -> MR.strings.creators_writers
        CreatorRole.PENCILLER -> MR.strings.creators_pencillers
        CreatorRole.INKER -> MR.strings.creators_inkers
        CreatorRole.COLORIST -> MR.strings.creators_colorists
        CreatorRole.LETTERER -> MR.strings.creators_letterers
        CreatorRole.COVER_ARTIST -> MR.strings.creators_cover_artists
        CreatorRole.EDITOR -> MR.strings.creators_editors
        CreatorRole.TRANSLATOR -> MR.strings.creators_translators
        CreatorRole.OTHER -> MR.strings.creators_others
    }
