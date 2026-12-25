package com.allanabiud.himon.domain.series.model

import com.allanabiud.himon.domain.common.PartialUpdate
import kotlin.time.Instant

class SeriesUpdate(val id: Long, block: SeriesUpdate.() -> Unit) : PartialUpdate() {
    var favoriteAt: Instant? by field(null)
    var lastUpdate: Instant? by field(null)
    var viewerFlags: Long? by field(null)
    var issueFlags: Long? by field(null)
    var coverLastModified: Instant? by field(null)
    var notes: String? by field(null)

    init {
        block()
    }
}
