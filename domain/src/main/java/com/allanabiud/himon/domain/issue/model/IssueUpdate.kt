package com.allanabiud.himon.domain.issue.model

import com.allanabiud.himon.domain.common.PartialUpdate
import kotlin.time.Instant

class IssueUpdate(val id: Long, block: IssueUpdate.() -> Unit) : PartialUpdate() {
    var read: Boolean? by field(null)
    var bookmark: Boolean? by field(null)
    var lastPageRead: Int? by field(null)
    var pageCount: Int? by field(null)
    var rating: Int? by field(null)
    var dateFetch: Instant? by field(null)

    init {
        block()
    }
}
