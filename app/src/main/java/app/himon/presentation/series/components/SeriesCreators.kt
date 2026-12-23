package app.himon.presentation.series.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.himon.domain.series.model.Creator
import app.himon.domain.series.model.names
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.EditNote
import app.himon.icons.materialsymbols.rounded.Group
import app.himon.icons.materialsymbols.rounded.Image
import app.himon.icons.materialsymbols.rounded.InkPen
import app.himon.icons.materialsymbols.rounded.MatchCase
import app.himon.icons.materialsymbols.rounded.Palette
import app.himon.icons.materialsymbols.rounded.Person
import app.himon.icons.materialsymbols.rounded.Translate
import app.himon.icons.materialsymbols.roundedfilled.Brush
import app.himon.presentation.components.AdaptiveSheet
import app.himon.presentation.core.components.ListGroupHeader
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.clickableNoIndication
import app.himon.presentation.core.util.secondaryItemAlpha
import app.himon.source.model.CreatorRole
import app.himon.util.system.copyToClipboard
import dev.icerock.moko.resources.StringResource

/**
 * Names a few writers and artists, as some series have dozens. Everyone is in a sheet.
 */
@Composable
internal fun SeriesCredits(
    creators: List<Creator>,
    onClick: (String) -> Unit,
    horizontalAlignment: Alignment.Horizontal,
) {
    val lines = remember(creators) { getCreditLines(creators) }
    val creatorCount = remember(creators) { creators.distinctBy { it.name }.size }
    var isListShown by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = horizontalAlignment,
    ) {
        if (creators.isEmpty()) {
            Text(
                text = stringResource(MR.strings.unknown_author),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.secondaryItemAlpha(),
            )
        }
        lines.forEach { CreditLine(it, onClick) }
        if (lines.flatMap { it.names }.distinct().size < creatorCount) {
            Text(
                text = stringResource(MR.strings.creators_see_all, creatorCount),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickableNoIndication { isListShown = true },
            )
        }
    }

    if (isListShown) {
        CreatorsSheet(
            creators = creators,
            onClick = {
                isListShown = false
                onClick(it)
            },
            onDismissRequest = { isListShown = false },
        )
    }
}

internal data class CreditLine(val credit: Credit, val names: List<String>)

internal enum class Credit(val label: StringResource) {
    WRITTEN(MR.strings.creators_written_by),
    DRAWN(MR.strings.creators_drawn_by),
    WRITTEN_AND_DRAWN(MR.strings.creators_written_and_drawn_by),
}

internal fun getCreditLines(creators: List<Creator>): List<CreditLine> {
    val writers = creators.names(CreatorRole.WRITER)
    // Not every source tells who did what
    val artists = creators.names(CreatorRole.PENCILLER).ifEmpty { creators.names(CreatorRole.INKER) }
    val lines = when {
        writers.isNotEmpty() && writers == artists -> listOf(CreditLine(Credit.WRITTEN_AND_DRAWN, writers))
        else -> listOf(CreditLine(Credit.WRITTEN, writers), CreditLine(Credit.DRAWN, artists))
    }
    return lines
        .filter { it.names.isNotEmpty() }
        .map { it.copy(names = it.names.take(MAX_NAMES)) }
}

private const val MAX_NAMES = 3

@Composable
private fun CreditLine(
    line: CreditLine,
    onClick: (String) -> Unit,
) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        val label = stringResource(line.credit.label)
        line.credit.icons.forEachIndexed { index, icon ->
            Icon(
                imageVector = icon,
                contentDescription = label.takeIf { index == 0 },
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
                    .secondaryItemAlpha(),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            line.names.forEachIndexed { index, name ->
                Text(
                    text = if (index < line.names.lastIndex) "$name," else name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.clickableNoIndication(
                        onLongClick = { context.copyToClipboard(name, name) },
                        onClick = { onClick(name) },
                    ),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CreatorsSheet(
    creators: List<Creator>,
    onClick: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(contentPadding = PaddingValues(vertical = MaterialTheme.padding.small)) {
            CreatorRole.entries.forEach { creatorGroup(it, creators.names(it), onClick) }
        }
    }
}

private fun LazyListScope.creatorGroup(role: CreatorRole, names: List<String>, onClick: (String) -> Unit) {
    if (names.isEmpty()) return
    item {
        Row(
            modifier = Modifier.padding(start = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = role.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ListGroupHeader(text = stringResource(role.groupTitle))
        }
    }
    items(names) { name ->
        val context = LocalContext.current
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onLongClick = { context.copyToClipboard(name, name) },
                    onClick = { onClick(name) },
                )
                .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        )
    }
}

private val Credit.icons: List<ImageVector>
    get() = when (this) {
        Credit.WRITTEN -> listOf(CreatorRole.WRITER.icon)
        Credit.DRAWN -> listOf(CreatorRole.PENCILLER.icon)
        Credit.WRITTEN_AND_DRAWN -> listOf(CreatorRole.WRITER.icon, CreatorRole.PENCILLER.icon)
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
