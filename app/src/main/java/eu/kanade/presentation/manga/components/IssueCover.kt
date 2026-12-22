package eu.kanade.presentation.manga.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.data.coil.IssueThumbnail
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga

/**
 * The issue's cover, over the series' one until it loads or if it can't.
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
    Box(modifier = modifier, propagateMinConstraints = true) {
        MangaCover.Book(data = manga)
        AsyncImage(
            model = thumbnail,
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .clip(MaterialTheme.shapes.extraSmall),
            contentScale = ContentScale.Crop,
        )
    }
}
