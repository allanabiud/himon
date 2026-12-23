package app.himon.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.himon.domain.source.model.Source
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.Folder
import app.himon.icons.materialsymbols.roundedfilled.Warning
import app.himon.local.isLocal
import app.himon.presentation.components.SourceSymbol
import app.himon.presentation.core.components.Badge
import app.himon.presentation.theme.TachiyomiPreviewTheme

/** The part of a badge's height that Material symbols fill. */
private const val SYMBOL_FILL = 0.65f

@Composable
internal fun DownloadsBadge(count: Int) {
    if (count > 0) {
        Badge(
            text = "$count",
            color = MaterialTheme.colorScheme.tertiary,
            textColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@Composable
internal fun UnreadBadge(count: Long) {
    if (count > 0) {
        Badge(text = "$count")
    }
}

@Composable
internal fun SourceBadge(source: Source?) {
    when {
        source == null -> Unit
        source.isStub -> Badge(
            imageVector = MaterialSymbols.RoundedFilled.Warning,
            color = MaterialTheme.colorScheme.error,
            iconColor = MaterialTheme.colorScheme.onError,
        )
        source.isLocal() -> Badge(
            imageVector = MaterialSymbols.Rounded.Folder,
            color = MaterialTheme.colorScheme.tertiary,
            iconColor = MaterialTheme.colorScheme.onTertiary,
        )
        else -> SourceSymbol(
            sourceId = source.id,
            color = MaterialTheme.colorScheme.onTertiary,
            fill = SYMBOL_FILL,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.tertiary)
                .padding(1.dp)
                // As tall as the text of the other badges
                .size(with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() }),
        )
    }
}

@Composable
internal fun LanguageBadge(sourceLanguage: String) {
    if (sourceLanguage.isNotEmpty()) {
        Badge(
            text = sourceLanguage.uppercase(),
            color = MaterialTheme.colorScheme.tertiary,
            textColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@PreviewLightDark
@Composable
private fun BadgePreview() {
    TachiyomiPreviewTheme {
        Column {
            DownloadsBadge(count = 10)
            UnreadBadge(count = 10)
            SourceBadge(
                source = Source(id = 1, lang = "en", name = "Source", isStub = true),
            )
            LanguageBadge(sourceLanguage = "EN")
        }
    }
}
