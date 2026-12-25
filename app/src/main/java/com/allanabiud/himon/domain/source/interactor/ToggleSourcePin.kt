package com.allanabiud.himon.domain.source.interactor

import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.domain.source.service.SourcePreferences
import dev.zacsweers.metro.Inject

@Inject
class ToggleSourcePin(
    private val preferences: SourcePreferences,
) {

    fun await(source: Source) {
        val isPinned = source.id.toString() in preferences.pinnedSources.get()
        preferences.pinnedSources.getAndSet { pinned ->
            if (isPinned) pinned.minus("${source.id}") else pinned.plus("${source.id}")
        }
    }
}
