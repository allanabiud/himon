package eu.kanade.tachiyomi.util

import eu.kanade.domain.series.interactor.UpdateSeries
import eu.kanade.tachiyomi.data.cache.CoverCache
import tachiyomi.domain.series.model.Series
import tachiyomi.source.local.image.LocalCoverManager
import tachiyomi.source.local.isLocal
import java.io.InputStream

fun Series.removeCovers(coverCache: CoverCache) {
    if (isLocal()) return
    coverCache.deleteFromCache(this, true)
}

suspend fun Series.editCover(
    coverManager: LocalCoverManager,
    stream: InputStream,
    updateSeries: UpdateSeries,
    coverCache: CoverCache,
) {
    if (isLocal()) {
        coverManager.update(url, stream)
        updateSeries.awaitUpdateCoverLastModified(id)
    } else if (favorite) {
        coverCache.setCustomCoverToCache(this, stream)
        updateSeries.awaitUpdateCoverLastModified(id)
    }
}
