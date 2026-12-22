package eu.kanade.tachiyomi.data.coil

import coil3.key.Keyer
import coil3.request.Options
import eu.kanade.domain.series.model.hasCustomCover
import eu.kanade.tachiyomi.data.cache.CoverCache
import tachiyomi.domain.series.model.SeriesCover
import tachiyomi.domain.series.model.Series as DomainSeries

class SeriesKeyer(
    private val coverCache: CoverCache,
) : Keyer<DomainSeries> {
    override fun key(data: DomainSeries, options: Options): String {
        return if (data.favorite && data.hasCustomCover(coverCache)) {
            "${data.id};${data.coverLastModified}"
        } else {
            "${data.thumbnailUrl};${data.coverLastModified}"
        }
    }
}

class SeriesCoverKeyer(
    private val coverCache: CoverCache,
) : Keyer<SeriesCover> {
    override fun key(data: SeriesCover, options: Options): String {
        return if (data.isSeriesFavorite && coverCache.hasCustomCover(data.seriesId)) {
            "${data.seriesId};${data.lastModified}"
        } else {
            "${data.url};${data.lastModified}"
        }
    }
}
