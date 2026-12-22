package mihon.core.migration.migrations

import eu.kanade.domain.source.service.SourcePreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import mihon.core.migration.MigrationContext
import mihon.domain.extension.repository.ExtensionStoreRepository
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore

class DefaultExtensionStoreMigrationTest {

    private val added = InMemoryPreferenceStore().getBoolean("added", false)
    private val preferences = mockk<SourcePreferences> { every { defaultExtensionStoreAdded } returns added }
    private val repository = mockk<ExtensionStoreRepository>(relaxUnitFun = true)
    private val migration = DefaultExtensionStoreMigration(preferences, repository)
    private val context = MigrationContext(dryrun = false, previousVersion = 0)

    @Test
    fun `adds the store only once`() = runTest {
        migration(context)
        migration(context)

        coVerify(exactly = 1) { repository.upsert(any()) }
    }

    @Test
    fun `tries again after a failure`() = runTest {
        coEvery { repository.upsert(any()) } throws IllegalStateException()

        migration(context)

        assertFalse(added.get())
    }
}
