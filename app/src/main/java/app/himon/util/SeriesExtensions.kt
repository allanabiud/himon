package app.himon.util

import app.himon.data.cache.CoverCache
import app.himon.domain.series.interactor.UpdateSeries
import app.himon.domain.series.model.Series
import app.himon.local.image.LocalCoverManager
import app.himon.local.isLocal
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
