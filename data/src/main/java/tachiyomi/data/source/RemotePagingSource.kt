package tachiyomi.data.source

import androidx.paging.PagingState
import app.himon.source.Source
import app.himon.source.model.SeriesPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.toManga
import tachiyomi.domain.source.repository.SourcePagingSource

class RemotePagingSource(
    private val source: suspend () -> Source,
    private val networkToLocalManga: NetworkToLocalManga,
    private val loadPage: suspend (Source, Int) -> SeriesPage,
) : SourcePagingSource() {

    private val seenManga = hashSetOf<String>()

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, Manga> {
        val page = params.key ?: 1

        return try {
            val source = source()
            val seriesPage = withContext(Dispatchers.IO) {
                loadPage(source, page.toInt())
                    .takeIf { it.series.isNotEmpty() }
                    ?: throw NoResultsException()
            }

            val manga = seriesPage.series
                .map { it.toManga(source.id) }
                .filter { seenManga.add(it.url) }
                .let { networkToLocalManga(it) }

            LoadResult.Page(
                data = manga,
                prevKey = null,
                nextKey = if (seriesPage.hasNextPage) page + 1 else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, Manga>): Long? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey ?: anchorPage?.nextKey
        }
    }
}

class NoResultsException : Exception()
