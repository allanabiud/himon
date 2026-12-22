package eu.kanade.presentation.series.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.himon.source.model.CreatorRole
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.tachiyomi.util.system.copyToClipboard
import tachiyomi.domain.series.model.Creator
import tachiyomi.domain.series.model.names
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.secondaryItemAlpha

/**
 * Names only the first writer and penciller, as some series have dozens. Everyone else is in a sheet.
 */
@Composable
internal fun SeriesCredits(
    creators: List<Creator>,
    onClick: (String) -> Unit,
    textAlign: TextAlign?,
) {
    val lines = remember(creators) { getCreditLines(creators) }
    var isListShown by rememberSaveable { mutableStateOf(false) }

    if (lines.isEmpty()) {
        Text(
            text = stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.secondaryItemAlpha(),
            textAlign = textAlign,
        )
    }
    lines.forEach { CreditLine(it, onClick, onShowList = { isListShown = true }) }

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

/**
 * @property others how many more names there are to see.
 */
internal data class CreditLine(val label: StringResource, val name: String, val others: Int)

internal fun getCreditLines(creators: List<Creator>): List<CreditLine> {
    val writers = creators.names(CreatorRole.WRITER)
    // Not every source tells who did what
    val artists = creators.names(CreatorRole.PENCILLER).ifEmpty { creators.names(CreatorRole.INKER) }
    val lines = when {
        writers.isNotEmpty() && writers == artists -> listOf(MR.strings.creators_written_and_drawn_by to writers)
        else -> listOf(MR.strings.creators_written_by to writers, MR.strings.creators_drawn_by to artists)
    }
        .filter { (_, names) -> names.isNotEmpty() }
        .map { (label, names) -> CreditLine(label, names.first(), names.size - 1) }
    if (lines.isEmpty() || lines.any { it.others > 0 }) return lines

    // The other roles need a way to be seen too
    val named = lines.map { it.name }
    return lines.dropLast(1) +
        lines.last().copy(others = creators.map { it.name }.distinct().count { it !in named })
}

@Composable
private fun CreditLine(
    line: CreditLine,
    onClick: (String) -> Unit,
    onShowList: () -> Unit,
) {
    val name = line.name
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = stringResource(line.label),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .alignByBaseline()
                .secondaryItemAlpha(),
            maxLines = 1,
        )
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .alignByBaseline()
                .weight(1f, fill = false)
                .clickableNoIndication(
                    onLongClick = { context.copyToClipboard(name, name) },
                    onClick = { onClick(name) },
                ),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
        if (line.others > 0) {
            Text(
                text = stringResource(MR.strings.creators_more, line.others),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .alignByBaseline()
                    .clickableNoIndication(onClick = onShowList)
                    .padding(horizontal = MaterialTheme.padding.extraSmall),
                maxLines = 1,
            )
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
            CreatorRole.entries.forEach { creatorGroup(it.groupTitle, creators.names(it), onClick) }
        }
    }
}

private fun LazyListScope.creatorGroup(title: StringResource, names: List<String>, onClick: (String) -> Unit) {
    if (names.isEmpty()) return
    item { ListGroupHeader(text = stringResource(title)) }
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
