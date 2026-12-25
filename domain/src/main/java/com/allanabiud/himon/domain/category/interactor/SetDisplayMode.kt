package com.allanabiud.himon.domain.category.interactor

import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import dev.zacsweers.metro.Inject

@Inject
class SetDisplayMode(
    private val preferences: LibraryPreferences,
) {

    fun await(display: LibraryDisplayMode) {
        preferences.displayMode.set(display)
    }
}
