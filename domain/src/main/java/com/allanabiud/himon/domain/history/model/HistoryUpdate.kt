package com.allanabiud.himon.domain.history.model

import kotlin.time.Instant

data class HistoryUpdate(
    val issueId: Long,
    val readAt: Instant,
    val sessionReadDuration: Long,
)
