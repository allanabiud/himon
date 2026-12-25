package com.allanabiud.himon.domain.source.service

import com.allanabiud.himon.core.common.preference.Preference
import com.allanabiud.himon.core.common.preference.PreferenceStore
import com.allanabiud.himon.core.common.preference.getEnum
import com.allanabiud.himon.core.common.preference.getLongArray
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.migration.models.MigrationFlag
import com.allanabiud.himon.domain.source.interactor.SetMigrateSorting
import com.allanabiud.himon.domain.source.model.Server
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.json.Json

@Inject
@SingleIn(AppScope::class)
class SourcePreferences(
    preferenceStore: PreferenceStore,
) {

    val sourceDisplayMode: Preference<LibraryDisplayMode> = preferenceStore.getObjectFromString(
        "pref_display_mode_catalogue",
        LibraryDisplayMode.default,
        LibraryDisplayMode.Serializer::serialize,
        LibraryDisplayMode.Serializer::deserialize,
    )

    /** On the page a source opens with. */
    val continueReadingStyle: Preference<ContinueReadingStyle> = preferenceStore.getEnum(
        "source_continue_reading_style",
        ContinueReadingStyle.CARDS,
    )

    val portraitColumns: Preference<Int> = preferenceStore.getInt("pref_source_columns_portrait", 0)

    val landscapeColumns: Preference<Int> = preferenceStore.getInt("pref_source_columns_landscape", 0)

    val pinnedSources: Preference<Set<String>> = preferenceStore.getStringSet("pinned_catalogues", emptySet())

    /** Those that were removed as well. */
    val servers: Preference<List<Server>> = preferenceStore.getObjectFromString(
        key = Preference.appStateKey("servers"),
        defaultValue = emptyList(),
        serializer = { Json.encodeToString(it) },
        deserializer = { Json.decodeFromString(it) },
    )

    val migrationSortingMode: Preference<SetMigrateSorting.Mode> = preferenceStore.getEnum(
        "pref_migration_sorting",
        SetMigrateSorting.Mode.ALPHABETICAL,
    )

    val migrationSortingDirection: Preference<SetMigrateSorting.Direction> = preferenceStore.getEnum(
        "pref_migration_direction",
        SetMigrateSorting.Direction.ASCENDING,
    )

    val hideInLibraryItems: Preference<Boolean> = preferenceStore.getBoolean("browse_hide_in_library_items", false)

    val globalSearchFilterState: Preference<Boolean> = preferenceStore.getBoolean(
        Preference.appStateKey("has_filters_toggle_state"),
        false,
    )

    val migrationSources: Preference<List<Long>> = preferenceStore.getLongArray("migration_sources", emptyList())

    val migrationFlags: Preference<Set<MigrationFlag>> = preferenceStore.getObjectFromInt(
        key = "migration_flags",
        defaultValue = MigrationFlag.entries.toSet(),
        serializer = { MigrationFlag.toBit(it) },
        deserializer = { value: Int -> MigrationFlag.fromBit(value) },
    )

    val migrationDeepSearchMode: Preference<Boolean> = preferenceStore.getBoolean("migration_deep_search", false)

    val migrationPrioritizeByIssues: Preference<Boolean> = preferenceStore.getBoolean(
        "migration_prioritize_by_issues",
        false,
    )

    val migrationHideUnmatched: Preference<Boolean> = preferenceStore.getBoolean("migration_hide_unmatched", false)

    val migrationHideWithoutUpdates: Preference<Boolean> = preferenceStore.getBoolean(
        "migration_hide_without_updates",
        false,
    )
}
