package app.himon.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.himon.core.common.preference.Preference
import app.himon.core.common.preference.TriState
import app.himon.core.common.preference.getAndSet
import app.himon.domain.base.BasePreferences
import app.himon.domain.category.interactor.SetDisplayMode
import app.himon.domain.category.interactor.SetSortModeForCategory
import app.himon.domain.category.model.Category
import app.himon.domain.library.model.LibraryDisplayMode
import app.himon.domain.library.model.LibrarySort
import app.himon.domain.library.service.LibraryPreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class LibrarySettingsViewModel(
    val preferences: BasePreferences,
    val libraryPreferences: LibraryPreferences,
    private val setDisplayMode: SetDisplayMode,
    private val setSortModeForCategory: SetSortModeForCategory,
) : ViewModel() {

    fun toggleFilter(preference: (LibraryPreferences) -> Preference<TriState>) {
        preference(libraryPreferences).getAndSet {
            it.next()
        }
    }

    fun setDisplayMode(mode: LibraryDisplayMode) {
        setDisplayMode.await(mode)
    }

    fun setSort(category: Category?, mode: LibrarySort.Type, direction: LibrarySort.Direction) {
        viewModelScope.launch {
            setSortModeForCategory.await(category, mode, direction)
        }
    }
}
