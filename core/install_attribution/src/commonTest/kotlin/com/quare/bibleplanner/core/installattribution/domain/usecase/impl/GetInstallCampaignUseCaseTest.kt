package com.quare.bibleplanner.core.installattribution.domain.usecase.impl

import com.quare.bibleplanner.core.installattribution.data.mapper.InstallReferrerParser
import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import com.quare.bibleplanner.core.installattribution.domain.model.InstallReport
import com.quare.bibleplanner.core.installattribution.domain.model.InstallReportOutcome
import com.quare.bibleplanner.core.installattribution.domain.repository.InstallAttributionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class GetInstallCampaignUseCaseTest {
    private val folderCampaign = InstallCampaign(
        source = "download_page",
        name = "getsemani-folder",
    )
    private lateinit var useCase: GetInstallCampaignUseCase
    private lateinit var repository: InMemoryReferrerRepository
    private var storeAnswer: String? = null
    private var storeError: Exception? = null

    @Test
    fun `GIVEN an install from a flyer WHEN getting the campaign THEN returns it and keeps the referrer`() = runTest {
        // Given
        prepareScenario()

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
        assertEquals(
            expected = FOLDER_REFERRER,
            actual = repository.referrer,
        )
    }

    @Test
    fun `GIVEN a kept referrer WHEN the store has another campaign THEN returns the new one`() = runTest {
        // Given
        prepareScenario(keptReferrer = "utm_source=download_page&utm_campaign=another-folder")

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
        assertEquals(
            expected = FOLDER_REFERRER,
            actual = repository.referrer,
        )
    }

    @Test
    fun `GIVEN a kept referrer WHEN the store answers an organic one THEN returns the kept one`() = runTest {
        // Given
        prepareScenario(
            keptReferrer = FOLDER_REFERRER,
            storeReferrer = ORGANIC_REFERRER,
        )

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
        assertEquals(
            expected = FOLDER_REFERRER,
            actual = repository.referrer,
        )
    }

    @Test
    fun `GIVEN a kept referrer the store forgot WHEN getting the campaign THEN still returns it`() = runTest {
        // Given
        prepareScenario(
            keptReferrer = FOLDER_REFERRER,
            storeReferrer = null,
        )

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN an organic install WHEN getting the campaign THEN has none and keeps nothing`() = runTest {
        // Given
        prepareScenario(storeReferrer = ORGANIC_REFERRER)

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
        assertNull(repository.referrer)
    }

    @Test
    fun `GIVEN a store without an answer WHEN getting the campaign THEN has none and keeps nothing`() = runTest {
        // Given
        prepareScenario(storeReferrer = null)

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
        assertNull(repository.referrer)
    }

    @Test
    fun `GIVEN a blank answer of the store WHEN getting the campaign THEN keeps nothing`() = runTest {
        // Given
        prepareScenario(storeReferrer = " ")

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
        assertNull(repository.referrer)
    }

    @Test
    fun `GIVEN a store that had no answer WHEN it answers on the next call THEN returns the campaign`() = runTest {
        // Given
        prepareScenario(storeReferrer = null)
        useCase()
        storeAnswer = FOLDER_REFERRER

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
        assertEquals(
            expected = FOLDER_REFERRER,
            actual = repository.referrer,
        )
    }

    @Test
    fun `GIVEN an install already reported WHEN getting the campaign THEN returns it`() = runTest {
        // Given
        prepareScenario(alreadyReported = true)

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a store that throws WHEN getting the campaign THEN has none and keeps nothing`() = runTest {
        // Given
        prepareScenario(storeFailure = IllegalStateException("boom"))

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
        assertNull(repository.referrer)
    }

    @Test
    fun `GIVEN a kept referrer WHEN the store throws THEN returns the kept one`() = runTest {
        // Given
        prepareScenario(
            keptReferrer = FOLDER_REFERRER,
            storeFailure = IllegalStateException("boom"),
        )

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a kept referrer WHEN the store answers a broken encoding THEN returns the kept one`() = runTest {
        // Given
        prepareScenario(
            keptReferrer = FOLDER_REFERRER,
            storeReferrer = "utm_source=download_page&utm_campaign=%ZZ",
        )

        // When
        val campaign = useCase()

        // Then
        assertEquals(
            expected = folderCampaign,
            actual = campaign,
        )
    }

    @Test
    fun `GIVEN a kept referrer that cannot be read WHEN getting the campaign THEN has none`() = runTest {
        // Given
        prepareScenario(
            storeReferrer = null,
            readError = IllegalStateException("boom"),
        )

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN a referrer that cannot be stored WHEN getting the campaign THEN has none`() = runTest {
        // Given
        prepareScenario(saveError = IllegalStateException("boom"))

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN a referrer with a broken encoding WHEN getting the campaign THEN has none`() = runTest {
        // Given
        prepareScenario(storeReferrer = "utm_source=download_page&utm_campaign=%ZZ")

        // When
        val campaign = useCase()

        // Then
        assertNull(campaign)
    }

    @Test
    fun `GIVEN a store read that is cancelled WHEN getting the campaign THEN propagates the cancellation`() = runTest {
        // Given
        prepareScenario(storeFailure = CancellationException("cancelled"))

        // When
        val result = runCatching { useCase() }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private fun prepareScenario(
        keptReferrer: String? = null,
        storeReferrer: String? = FOLDER_REFERRER,
        alreadyReported: Boolean = false,
        storeFailure: Exception? = null,
        readError: Exception? = null,
        saveError: Exception? = null,
    ) {
        storeAnswer = storeReferrer
        storeError = storeFailure
        repository = InMemoryReferrerRepository(
            referrer = keptReferrer,
            reported = alreadyReported,
            readError = readError,
            saveError = saveError,
        )
        useCase = GetInstallCampaignUseCase(
            repository = repository,
            readInstallReferrer = {
                storeError?.let { throw it }
                storeAnswer
            },
            referrerParser = InstallReferrerParser(),
        )
    }

    private companion object {
        const val FOLDER_REFERRER = "utm_source=download_page&utm_medium=referral&utm_campaign=getsemani-folder"
        const val ORGANIC_REFERRER = "utm_source=google-play&utm_medium=organic"
    }
}

private class InMemoryReferrerRepository(
    var referrer: String?,
    private val reported: Boolean,
    private val readError: Exception?,
    private val saveError: Exception?,
) : InstallAttributionRepository {
    override suspend fun getInstallReferrer(): String? {
        readError?.let { throw it }
        return referrer
    }

    override suspend fun saveInstallReferrer(referrer: String) {
        saveError?.let { throw it }
        this.referrer = referrer
    }

    override suspend fun isInstallReported(): Boolean = reported

    override suspend fun markInstallReported() = error("unused")

    override suspend fun getOrCreateInstallId(): String = error("unused")

    override suspend fun sendInstallReport(report: InstallReport): InstallReportOutcome = error("unused")
}
