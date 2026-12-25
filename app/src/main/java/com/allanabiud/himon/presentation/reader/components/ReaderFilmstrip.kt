package com.allanabiud.himon.presentation.reader.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Scale
import coil3.toBitmap
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.presentation.reader.appbars.ReaderBarColor
import com.allanabiud.himon.presentation.series.components.CoverPlaceholderColor
import com.allanabiud.himon.ui.reader.model.ReaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

/**
 * Small pictures of the [pages] to go to one of them, starting around the [currentPage], which counts from 1. Pages
 * that aren't loaded yet have only their number.
 */
@Composable
fun ReaderFilmstrip(
    pages: List<ReaderPage>,
    currentPage: Int,
    isReversed: Boolean,
    onClickPage: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentPage - 3).coerceAtLeast(0))
    LaunchedEffect(currentPage, pages.size) {
        val index = currentPage - 1
        if (index !in pages.indices) return@LaunchedEffect
        val layout = listState.layoutInfo
        val itemWidth = layout.visibleItemsInfo.firstOrNull()?.size ?: return@LaunchedEffect
        val center = (layout.viewportSize.width - itemWidth) / 2 - layout.beforeContentPadding
        listState.animateScrollToItem(index, -center)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = ReaderBarColor,
    ) {
        LazyRow(
            state = listState,
            reverseLayout = isReversed,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(pages, key = { index, _ -> index }) { index, page ->
                PagePreview(
                    page = page,
                    isSelected = index == currentPage - 1,
                    onClick = { onClickPage(index) },
                )
            }
        }
    }
}

@Composable
private fun PagePreview(
    page: ReaderPage,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val picture = rememberPreview(page)
    Column(
        modifier = Modifier
            .clip(OuterShape)
            .selectable(selected = isSelected, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .border(
                    width = 3.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = OuterShape,
                )
                .padding(4.dp)
                .size(width = 54.dp, height = 82.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(CoverPlaceholderColor),
        ) {
            if (picture != null) {
                Image(
                    bitmap = picture,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
            Text(
                text = page.number.toString(),
                color = with(MaterialTheme.colorScheme) { if (isSelected) primary else onSurfaceVariant },
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun rememberPreview(page: ReaderPage): ImageBitmap? {
    val context = LocalContext.current
    val picture by produceState(initialValue = context.cachedPreview(page), page) {
        if (value != null) return@produceState
        page.statusFlow.first { it == Page.State.Ready }
        value = context.loadPreview(page)
    }
    return picture
}

private val ReaderPage.previewKey: String
    get() = "page-preview-${issue.issue.id}-$index"

private fun Context.cachedPreview(page: ReaderPage): ImageBitmap? =
    imageLoader.memoryCache?.get(MemoryCache.Key(page.previewKey))?.image?.toBitmap()?.asImageBitmap()

private suspend fun Context.loadPreview(page: ReaderPage): ImageBitmap? {
    // Not to read every page that is only scrolled past
    delay(SETTLE_MILLIS)
    return previewLimit.withPermit {
        withContext(Dispatchers.IO) {
            try {
                val source = page.stream?.invoke()?.source()?.buffer() ?: return@withContext null
                source.use {
                    val request = ImageRequest.Builder(this@loadPreview)
                        .data(source)
                        .memoryCacheKey(page.previewKey)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .size(PREVIEW_WIDTH, PREVIEW_HEIGHT)
                        .scale(Scale.FILL)
                        .build()
                    imageLoader.execute(request).image?.toBitmap()?.asImageBitmap()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The page itself tells what is wrong with it once it's opened
                null
            }
        }
    }
}

private val OuterShape = RoundedCornerShape(10.dp)

private const val PREVIEW_WIDTH = 160
private const val PREVIEW_HEIGHT = 240
private const val SETTLE_MILLIS = 100L

/** Few at once, to leave the page being read its share of the processor. */
private val previewLimit = Semaphore(2)
