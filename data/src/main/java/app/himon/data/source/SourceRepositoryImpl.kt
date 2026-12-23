package app.himon.data.source

import app.himon.data.Database
import app.himon.data.subscribeToList
import app.himon.domain.series.interactor.NetworkToLocalSeries
import app.himon.domain.source.model.SourceWithCount
import app.himon.domain.source.model.StubSource
import app.himon.domain.source.repository.SourcePagingSource
import app.himon.domain.source.repository.SourceRepository
import app.himon.domain.source.service.SourceManager
import app.himon.source.Source
import app.himon.source.model.Filter
import app.himon.source.model.Listing
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import app.himon.domain.source.model.Source as DomainSource

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SourceRepositoryImpl(
    private val sourceManager: SourceManager,
    private val database: Database,
    private val networkToLocalSeries: NetworkToLocalSeries,
) : SourceRepository {

    override fun getSources(): Flow<List<DomainSource>> {
        return sourceManager.sources.map { sources ->
            sources.map(::mapSourceToDomainSource)
        }
    }

    override fun getOnlineSources(): Flow<List<DomainSource>> {
        return sourceManager.sources.map { sourceManager.getOnlineSources().map(::mapSourceToDomainSource) }
    }

    override fun getSourcesWithFavoriteCount(): Flow<List<Pair<DomainSource, Long>>> {
        val sourceIdWithFavoriteCountFlow = database.seriesQueries
            .getSourceIdWithFavoriteCount()
            .subscribeToList()
        return combine(sourceIdWithFavoriteCountFlow, sourceManager.sources) { sourceIdWithFavoriteCount, _ ->
            sourceIdWithFavoriteCount
        }
            .map {
                it.map { (sourceId, count) ->
                    val source = sourceManager.getOrStub(sourceId)
                    val domainSource = mapSourceToDomainSource(source).copy(
                        isStub = source is StubSource,
                    )
                    domainSource to count
                }
            }
    }

    override fun getSourcesWithNonLibrarySeries(): Flow<List<SourceWithCount>> {
        return database.seriesQueries
            .getSourceIdsWithNonLibrarySeries()
            .subscribeToList()
            .map { sourceId ->
                sourceId.map { (sourceId, count) ->
                    val source = sourceManager.getOrStub(sourceId)
                    val domainSource = mapSourceToDomainSource(source).copy(
                        isStub = source is StubSource,
                    )
                    SourceWithCount(domainSource, count)
                }
            }
    }

    override fun search(sourceId: Long, query: String, filters: List<Filter>): SourcePagingSource {
        return RemotePagingSource({ sourceManager.getOrStub(sourceId) }, networkToLocalSeries) { source, page ->
            source.search(query, filters, page)
        }
    }

    override fun browse(sourceId: Long, listing: Listing): SourcePagingSource {
        return RemotePagingSource({ sourceManager.getOrStub(sourceId) }, networkToLocalSeries) { source, page ->
            source.browse(listing, page)
        }
    }

    private fun mapSourceToDomainSource(source: Source): DomainSource = DomainSource(
        id = source.id,
        lang = source.language,
        name = source.name,
        isStub = false,
    )
}
