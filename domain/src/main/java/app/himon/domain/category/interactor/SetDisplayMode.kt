package app.himon.domain.category.interactor

import app.himon.domain.library.model.LibraryDisplayMode
import app.himon.domain.library.service.LibraryPreferences
import dev.zacsweers.metro.Inject

@Inject
class SetDisplayMode(
    private val preferences: LibraryPreferences,
) {

    fun await(display: LibraryDisplayMode) {
        preferences.displayMode.set(display)
    }
}
