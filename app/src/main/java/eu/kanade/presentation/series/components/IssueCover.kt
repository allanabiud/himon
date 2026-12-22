package eu.kanade.presentation.series.components

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.data.coil.IssueThumbnail
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series

/**
 * The issue's cover, or the series' one if it can't be loaded.
 */
@Composable
fun IssueCover(
    series: Series,
    issue: Issue,
    modifier: Modifier = Modifier,
) {
    // Not keyed on the whole issue, so reading or bookmarking it doesn't load the cover again
    val thumbnail = remember(issue.id, issue.url, issue.dateUpload, series.title) {
        IssueThumbnail(issue = issue, seriesTitle = series.title, sourceId = series.source)
    }
    var failed by remember(thumbnail) { mutableStateOf(false) }
    if (failed) {
        SeriesCover.Book(data = series, modifier = modifier)
    } else {
        val placeholder = remember { ColorPainter(CoverPlaceholderColor) }
        AsyncImage(
            model = thumbnail,
            contentDescription = null,
            modifier = modifier
                .aspectRatio(SeriesCover.Book.ratio)
                .clip(MaterialTheme.shapes.extraSmall),
            placeholder = placeholder,
            error = placeholder,
            onError = { failed = true },
            contentScale = ContentScale.Crop,
        )
    }
}
