package com.allanabiud.himon.data.source

import androidx.paging.PagingState
import com.allanabiud.himon.domain.series.interactor.NetworkToLocalSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.toSeries
import com.allanabiud.himon.domain.source.repository.SourcePagingSource
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.SeriesPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RemotePagingSource(
    private val source: suspend () -> Source,
    private val networkToLocalSeries: NetworkToLocalSeries,
    private val loadPage: suspend (Source, Int) -> SeriesPage,
) : SourcePagingSource() {

    private val seenSeries = hashSetOf<String>()

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, Series> {
        val page = params.key ?: 1

        return try {
            val source = source()
            val seriesPage = withContext(Dispatchers.IO) {
                loadPage(source, page.toInt())
                    .takeIf { it.series.isNotEmpty() }
                    ?: throw NoResultsException()
            }

            val series = seriesPage.series
                .map { it.toSeries(source.id) }
                .filter { seenSeries.add(it.url) }
                .let { networkToLocalSeries(it) }

            LoadResult.Page(
                data = series,
                prevKey = null,
                nextKey = if (seriesPage.hasNextPage) page + 1 else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, Series>): Long? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey ?: anchorPage?.nextKey
        }
    }
}

class NoResultsException : Exception()
