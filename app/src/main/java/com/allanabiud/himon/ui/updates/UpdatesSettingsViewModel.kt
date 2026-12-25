package com.allanabiud.himon.ui.updates

import androidx.lifecycle.ViewModel
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.updates.service.UpdatesPreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class UpdatesSettingsViewModel(
    val updatesPreferences: UpdatesPreferences,
    val getCategories: GetCategories,
) : ViewModel() {

    fun setCategoryFilter(category: Category, state: TriState) {
        updatesPreferences.filterIncludedCategories.getAndSet {
            if (state == TriState.ENABLED_IS) it + category.id else it - category.id
        }
        updatesPreferences.filterExcludedCategories.getAndSet {
            if (state == TriState.ENABLED_NOT) it + category.id else it - category.id
        }
    }
}
