package eu.kanade.presentation.manga.components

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
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.tachiyomi.util.system.copyToClipboard
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.secondaryItemAlpha

/**
 * Sources give all names as one text, which finds nothing when searched as a whole.
 */
internal fun String?.toCreators(): List<String> =
    orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/**
 * Names only the first writer and artist, as some series have dozens. The others are in a sheet.
 */
@Composable
internal fun SeriesCredits(
    author: String?,
    artist: String?,
    onClick: (String) -> Unit,
    textAlign: TextAlign?,
) {
    val writers = remember(author) { author.toCreators() }
    val artists = remember(artist) { artist.toCreators() }
    var isListShown by rememberSaveable { mutableStateOf(false) }
    val showList = { isListShown = true }

    when {
        writers.isEmpty() && artists.isEmpty() -> Text(
            text = stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.secondaryItemAlpha(),
            textAlign = textAlign,
        )
        writers == artists -> CreditLine(MR.strings.creators_written_and_drawn_by, writers, onClick, showList)
        else -> {
            CreditLine(MR.strings.creators_written_by, writers, onClick, showList)
            CreditLine(MR.strings.creators_drawn_by, artists, onClick, showList)
        }
    }

    if (isListShown) {
        CreatorsSheet(
            writers = writers,
            artists = artists,
            onClick = {
                isListShown = false
                onClick(it)
            },
            onDismissRequest = { isListShown = false },
        )
    }
}

@Composable
private fun CreditLine(
    label: StringResource,
    names: List<String>,
    onClick: (String) -> Unit,
    onShowList: () -> Unit,
) {
    val name = names.firstOrNull() ?: return
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = stringResource(label),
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
        if (names.size > 1) {
            Text(
                text = stringResource(MR.strings.creators_more, names.size - 1),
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
    writers: List<String>,
    artists: List<String>,
    onClick: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(contentPadding = PaddingValues(vertical = MaterialTheme.padding.small)) {
            creatorGroup(MR.strings.creators_writers, writers, onClick)
            creatorGroup(MR.strings.creators_artists, artists, onClick)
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
