package eu.kanade.presentation.manga.components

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
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga

/**
 * The issue's cover, or the series' one if it can't be loaded.
 */
@Composable
fun IssueCover(
    manga: Manga,
    chapter: Chapter,
    modifier: Modifier = Modifier,
) {
    // Not keyed on the whole chapter, so reading or bookmarking it doesn't load the cover again
    val thumbnail = remember(chapter.id, chapter.url, chapter.dateUpload, manga.title) {
        IssueThumbnail(chapter = chapter, mangaTitle = manga.title, sourceId = manga.source)
    }
    var failed by remember(thumbnail) { mutableStateOf(false) }
    if (failed) {
        MangaCover.Book(data = manga, modifier = modifier)
    } else {
        val placeholder = remember { ColorPainter(CoverPlaceholderColor) }
        AsyncImage(
            model = thumbnail,
            contentDescription = null,
            modifier = modifier
                .aspectRatio(MangaCover.Book.ratio)
                .clip(MaterialTheme.shapes.extraSmall),
            placeholder = placeholder,
            error = placeholder,
            onError = { failed = true },
            contentScale = ContentScale.Crop,
        )
    }
}
