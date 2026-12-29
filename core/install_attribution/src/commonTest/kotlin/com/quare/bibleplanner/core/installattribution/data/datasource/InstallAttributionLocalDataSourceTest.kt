package com.quare.bibleplanner.core.installattribution.data.datasource

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallAttributionLocalDataSourceTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var dataSource: InstallAttributionLocalDataSource

    @Test
    fun `GIVEN a fresh install WHEN reading the reported flag THEN is not reported`() = runTest {
        // Given
        prepareScenario()

        // When
        val reported = dataSource.isReported()

        // Then
        assertFalse(reported)
    }

    @Test
    fun `GIVEN a fresh install WHEN marking it reported THEN is reported`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.markReported()

        // Then
        assertTrue(dataSource.isReported())
    }

    @Test
    fun `GIVEN no install id WHEN reading it twice THEN creates one id and keeps it`() = runTest {
        // Given
        prepareScenario()

        // When
        val first = dataSource.getOrCreateInstallId()
        val second = dataSource.getOrCreateInstallId()

        // Then
        assertTrue(first.isNotBlank())
        assertEquals(
            expected = first,
            actual = second,
        )
    }

    @Test
    fun `GIVEN no install id WHEN two callers read it at once THEN both get the id that stays`() = runTest {
        // Given
        prepareScenario()

        // When
        val installIds = List(2) { async { dataSource.getOrCreateInstallId() } }.awaitAll()

        // Then
        val storedId = dataSource.getOrCreateInstallId()
        assertEquals(
            expected = listOf(storedId, storedId),
            actual = installIds,
        )
    }

    @Test
    fun `GIVEN a fresh install WHEN reading the install referrer THEN there is none`() = runTest {
        // Given
        prepareScenario()

        // When
        val referrer = dataSource.getInstallReferrer()

        // Then
        assertNull(referrer)
    }

    @Test
    fun `GIVEN a fresh install WHEN saving the install referrer THEN keeps it`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.saveInstallReferrer(REFERRER)

        // Then
        assertEquals(
            expected = REFERRER,
            actual = dataSource.getInstallReferrer(),
        )
    }

    @Test
    fun `GIVEN a saved install referrer WHEN the app starts again THEN is still kept`() = runTest {
        // Given
        prepareScenario()
        dataSource.saveInstallReferrer(REFERRER)

        // When
        val referrer = InstallAttributionLocalDataSource(dataStore).getInstallReferrer()

        // Then
        assertEquals(
            expected = REFERRER,
            actual = referrer,
        )
    }

    @Test
    fun `GIVEN a fresh install WHEN saving the install referrer THEN it stays unreported`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.saveInstallReferrer(REFERRER)

        // Then
        assertFalse(dataSource.isReported())
    }

    private fun prepareScenario() {
        dataStore = FakePreferencesDataStore(
            initial = emptyPreferences(),
            beforeWrite = ::yield,
        )
        dataSource = InstallAttributionLocalDataSource(dataStore)
    }

    private companion object {
        const val REFERRER = "utm_source=download_page&utm_medium=referral&utm_campaign=getsemani-folder"
    }
}
