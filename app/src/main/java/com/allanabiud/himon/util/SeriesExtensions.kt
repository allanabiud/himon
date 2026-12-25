package com.allanabiud.himon.util

import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.local.isLocal
import java.io.InputStream

fun Series.removeCovers(coverCache: CoverCache) {
    if (isLocal()) return
    coverCache.deleteFromCache(this, true)
}

suspend fun Series.editCover(
    localSources: LocalSources,
    stream: InputStream,
    updateSeries: UpdateSeries,
    coverCache: CoverCache,
) {
    if (isLocal()) {
        stream.use { localSources.get(source)?.updateCover(url, it) }
        updateSeries.awaitUpdateCoverLastModified(id)
    } else if (favorite) {
        coverCache.setCustomCoverToCache(this, stream)
        updateSeries.awaitUpdateCoverLastModified(id)
    }
}
