package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Warning
import com.allanabiud.himon.presentation.components.imageVector
import com.allanabiud.himon.presentation.core.components.Badge
import com.allanabiud.himon.presentation.theme.HimonPreviewTheme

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
        else -> Badge(
            imageVector = source.symbol.imageVector,
            color = MaterialTheme.colorScheme.tertiary,
            iconColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@PreviewLightDark
@Composable
private fun BadgePreview() {
    HimonPreviewTheme {
        Column {
            DownloadsBadge(count = 10)
            UnreadBadge(count = 10)
            SourceBadge(
                source = Source(id = 1, lang = "en", name = "Source", isStub = true),
            )
        }
    }
}
